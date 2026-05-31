package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

data class CustomTaxRate(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "VAT",
    val percentage: Double = 21.0,
    val isDefault: Boolean = false
)

@Entity(tableName = "company_profile")
data class CompanyProfile(
    @PrimaryKey val id: Int = 1, // Fixed ID for single profile
    val name: String = "My Business LTD",
    val email: String = "billing@mybusiness.eu",
    val phone: String = "+31 20 123 4567",
    val address: String = "Keizersgracht 123\n1016 CJ Amsterdam\nNetherlands",
    val vatNumber: String = "NL847294729B01",
    val iban: String = "NL91 ABNA 0412 3456 78",
    val bic: String = "ABNANL2A",
    val bankHolder: String = "My Business LTD",
    val brandingEmoji: String = "",
    val brandingColorPair: String = "🌌 Deep Cosmic", // Name of the selected style
    val customNotes: String = "Thank you for your business!",
    val customTaxRates: List<CustomTaxRate> = listOf(
        CustomTaxRate("default_vat_high", "VAT (Standard)", 21.0, isDefault = true),
        CustomTaxRate("default_vat_low", "VAT (Reduced)", 9.0),
        CustomTaxRate("default_gst", "GST", 10.0),
        CustomTaxRate("default_sales", "Local Sales Tax", 8.25)
    )
)

@Entity(tableName = "clients")
data class Client(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val companyName: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val vatNumber: String = "", // Crucial for EU B2B cross-border VAT
    val country: String = "Netherlands",
    val notes: String = ""
)

data class InvoiceItem(
    val id: String = UUID.randomUUID().toString(),
    val description: String = "",
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val vatRate: Double = 21.0, // Standard Euro-based VAT defaults (legacy/fallback)
    val appliedTaxes: List<CustomTaxRate> = emptyList() // Custom defined taxes applied to this item
) {
    // Computes tax sum percentage
    val taxPercentageSum: Double
        get() = if (appliedTaxes.isEmpty()) vatRate else appliedTaxes.sumOf { it.percentage }

    // Calculates item total base price depending on whether the unitPrice is tax-inclusive or tax-exclusive
    fun getNetPrice(isTaxInclusive: Boolean): Double {
        val totalRaw = quantity * unitPrice
        return if (isTaxInclusive) {
            totalRaw / (1.0 + taxPercentageSum / 100.0)
        } else {
            totalRaw
        }
    }

    fun getGrossPrice(isTaxInclusive: Boolean): Double {
        val totalRaw = quantity * unitPrice
        return if (isTaxInclusive) {
            totalRaw
        } else {
            totalRaw * (1.0 + taxPercentageSum / 100.0)
        }
    }

    fun getTaxAmount(isTaxInclusive: Boolean): Double {
        return getGrossPrice(isTaxInclusive) - getNetPrice(isTaxInclusive)
    }

    // Modern calculation helpers
    val totalNetPrice: Double
        get() = quantity * unitPrice

    fun calculateVatAmount(isReverseCharge: Boolean): Double {
        if (isReverseCharge) return 0.0
        return totalNetPrice * (vatRate / 100.0)
    }

    fun calculateGrossPrice(isReverseCharge: Boolean): Double {
        return totalNetPrice + calculateVatAmount(isReverseCharge)
    }
}

@Entity(tableName = "invoices")
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val invoiceNumber: String,
    val issueDate: Long = System.currentTimeMillis(),
    val dueDate: Long = System.currentTimeMillis() + (14 * 24 * 60 * 60 * 1000L), // 14 days net
    val clientId: Int = 0,
    
    // Captured client snapshots (prevents modifications to standard Client db from altering historical invoices)
    val clientName: String = "",
    val clientCompanyName: String = "",
    val clientEmail: String = "",
    val clientAddress: String = "",
    val clientVatNumber: String = "",
    val clientCountry: String = "Netherlands",
    
    // Captured business snapshots for historical integrity
    val senderName: String = "",
    val senderAddress: String = "",
    val senderVatNumber: String = "",
    val senderEmail: String = "",
    val senderPhone: String = "",
    val senderIban: String = "",
    val senderBic: String = "",
    val senderBankHolder: String = "",
    val senderBrandingEmoji: String = "",
    val senderColorName: String = "Deep Cosmic",

    // Invoice elements
    val items: List<InvoiceItem> = emptyList(),
    val discountPercent: Double = 0.0,
    val isReverseCharge: Boolean = false, // True if cross-border B2B in EU (VAT rate is effectively 0%, marked with special footnote)
    val currencySymbol: String = "€",
    val notes: String = "",
    val status: String = "Draft", // Draft, Sent, Paid, Overdue
    val syncStatus: String = "Local", // Local, Synced, Syncing, Pending
    val lastModified: Long = System.currentTimeMillis(),
    
    // Advanced fields
    val templateId: String = "corporate", // Selected invoice template
    val isTaxInclusive: Boolean = false, // Tax Inclusive pricing vs Tax Exclusive pricing
    val invoiceTaxRates: List<CustomTaxRate> = emptyList() // Persisted tax rates of this invoice
) {
    // Computed totals under advanced tax model
    val subtotal: Double
        get() = items.sumOf { it.getNetPrice(isTaxInclusive) }

    val discountAmount: Double
        get() = subtotal * (discountPercent / 100.0)

    val discountedSubtotal: Double
        get() = subtotal - discountAmount

    val totalVat: Double
        get() {
            if (isReverseCharge) return 0.0
            val scaleFactor = if (subtotal > 0.0) (discountedSubtotal / subtotal) else 1.0
            return items.sumOf { item ->
                item.getTaxAmount(isTaxInclusive) * scaleFactor
            }
        }

    val totalAmount: Double
        get() = discountedSubtotal + totalVat
}

