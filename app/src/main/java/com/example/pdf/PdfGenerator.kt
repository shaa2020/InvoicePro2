package com.example.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.Invoice
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfGenerator {
    fun generateInvoicePdf(context: Context, invoice: Invoice): File? {
        val pdfDocument = PdfDocument()
        
        // Standard A4 dimensions in PostScript points: 595 x 842
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        // 1. Resolve branding color customizations
        val userBrandColor = when (invoice.senderColorName) {
            "Deep Cosmic" -> Color.rgb(37, 99, 235)
            "Forest Green" -> Color.rgb(5, 150, 105)
            "Sunset Ochre" -> Color.rgb(217, 119, 6)
            "Velvet Rose" -> Color.rgb(236, 72, 153)
            "Royal Indigo" -> Color.rgb(99, 102, 241)
            else -> Color.rgb(87, 83, 78)
        }

        // 2. Overlay theme parameters depending on chosen Template
        val templateId = invoice.templateId
        var primaryColor = Color.rgb(15, 23, 42)
        var secondaryColor = userBrandColor // Inherit customizable branding color
        var lightBgColor = Color.rgb(248, 250, 252)
        var dividerColor = Color.rgb(226, 232, 240)
        var textMainColor = Color.rgb(15, 23, 42)
        var textMutedColor = Color.rgb(100, 116, 139)
        var drawHeaderBanner = false
        var drawTopBand = true
        var drawVintageBorders = false
        var drawGridOverlay = false
        var drawDottedDivider = false
        var blockStyleHeaders = false
        var typefaceFamily = Typeface.SANS_SERIF
        
        when (templateId) {
            "corporate" -> {
                primaryColor = Color.rgb(15, 23, 42) // Slate Slate-900 Navy
                secondaryColor = userBrandColor // Customizable accent color
                lightBgColor = Color.rgb(241, 245, 249)
                drawTopBand = true
            }
            "creative" -> {
                primaryColor = Color.rgb(109, 40, 217) // Purple-700
                secondaryColor = Color.rgb(5, 150, 105) // Emerald-600
                lightBgColor = Color.rgb(253, 244, 255) // Orchid tint
                dividerColor = Color.rgb(240, 171, 252)
                blockStyleHeaders = true
                typefaceFamily = Typeface.DEFAULT
            }
            "minimalist" -> {
                primaryColor = Color.rgb(24, 24, 27) // Dark Zinc-900
                secondaryColor = Color.rgb(113, 113, 122) // Zinc-500
                lightBgColor = Color.rgb(250, 250, 250)
                dividerColor = Color.rgb(244, 244, 245)
                drawTopBand = false
            }
            "tech" -> {
                primaryColor = Color.rgb(9, 9, 11) // Zinc-950 Dark
                secondaryColor = Color.rgb(56, 189, 248) // Electric Cyan sky-400
                lightBgColor = Color.rgb(24, 24, 27) // Zinc-900 Dark Table
                textMainColor = Color.rgb(244, 244, 245)
                textMutedColor = Color.rgb(161, 161, 170)
                dividerColor = Color.rgb(63, 63, 70)
                drawGridOverlay = true
                typefaceFamily = Typeface.MONOSPACE
            }
            "health" -> {
                primaryColor = Color.rgb(6, 78, 59) // Dark Teal-900
                secondaryColor = Color.rgb(16, 185, 129) // Mint emerald-500
                lightBgColor = Color.rgb(240, 253, 250)
                dividerColor = Color.rgb(204, 251, 241)
                typefaceFamily = Typeface.DEFAULT
            }
            "legal" -> {
                primaryColor = Color.rgb(67, 20, 20) // Deep Antique Burgundy
                secondaryColor = Color.rgb(127, 29, 29)
                lightBgColor = Color.rgb(255, 253, 250)
                dividerColor = Color.rgb(0, 0, 0) // Static Solid black double lines
                drawVintageBorders = true
                typefaceFamily = Typeface.SERIF
            }
            "retro" -> {
                primaryColor = Color.rgb(116, 66, 16) // Sepia Brown
                secondaryColor = Color.rgb(194, 120, 3) // Vintage Amber
                lightBgColor = Color.rgb(254, 243, 199) // Styled Old paper
                dividerColor = Color.rgb(180, 83, 9)
                drawDottedDivider = true
                typefaceFamily = Typeface.SERIF
            }
            "sunset" -> {
                primaryColor = Color.rgb(67, 12, 102) // Sunset Indigo Plum
                secondaryColor = Color.rgb(249, 115, 22) // Solar Orange
                lightBgColor = Color.rgb(255, 247, 237)
                dividerColor = Color.rgb(254, 215, 170)
                drawHeaderBanner = true
                drawTopBand = false
            }
        }

        val paint = Paint()
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = textMainColor
        }

        // A. Draw background grid overlay representer (cyber blueprint layout)
        if (drawGridOverlay) {
            paint.color = Color.rgb(20, 30, 45)
            canvas.drawRect(0f, 0f, 595f, 842f, paint)
            // Tech matrix subtle gridlines
            paint.color = Color.rgb(30, 41, 59)
            paint.strokeWidth = 0.5f
            for (currX in 0 until 595 step 40) {
                canvas.drawLine(currX.toFloat(), 0f, currX.toFloat(), 842f, paint)
            }
            for (currY in 0 until 842 step 40) {
                canvas.drawLine(0f, currY.toFloat(), 595f, currY.toFloat(), paint)
            }
        }

        // B. Draw Top brand Accent band
        if (drawTopBand) {
            paint.color = secondaryColor
            canvas.drawRect(0f, 0f, 595f, 15f, paint)
        }

        // C. Draw header colored banner background card
        if (drawHeaderBanner) {
            paint.color = primaryColor
            canvas.drawRect(0f, 0f, 595f, 150f, paint)
        }

        // D. Draw classic Vintage double Borders
        if (drawVintageBorders) {
            paint.color = primaryColor
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.6f
            canvas.drawRect(18f, 18f, 577f, 824f, paint)
            paint.strokeWidth = 0.6f
            canvas.drawRect(22f, 22f, 573f, 820f, paint)
            paint.style = Paint.Style.FILL // revert
        }

        // Formatting Utils
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val currencyFormat = NumberFormat.getCurrencyInstance(Locale.GERMANY).apply {
            currency = java.util.Currency.getInstance("EUR")
        }

        fun drawText(
            text: String, 
            x: Float, 
            y: Float, 
            size: Float, 
            isBold: Boolean = false, 
            color: Int = if (drawHeaderBanner && y < 140f) Color.WHITE else textMainColor, 
            align: Paint.Align = Paint.Align.LEFT
        ) {
            textPaint.textSize = size
            textPaint.color = color
            textPaint.textAlign = align
            textPaint.typeface = if (isBold) {
                Typeface.create(typefaceFamily, Typeface.BOLD)
            } else {
                Typeface.create(typefaceFamily, Typeface.NORMAL)
            }
            canvas.drawText(text, x, y, textPaint)
        }

        fun drawDividerLine(xStart: Float, xEnd: Float, yPos: Float) {
            if (drawDottedDivider) {
                paint.color = dividerColor
                paint.strokeWidth = 2.0f
                var curX = xStart
                while (curX < xEnd) {
                    canvas.drawCircle(curX, yPos, 1.2f, paint)
                    curX += 6f
                }
            } else {
                paint.color = dividerColor
                canvas.drawRect(xStart, yPos, xEnd, yPos + 1.5f, paint)
            }
        }

        // 1. Brand Logo / Company Profile Name (Left Header)
        val startX = 40f
        var currentY = 55f

        // If BlockStyleHeaders is active, background highlighted container for brand
        if (blockStyleHeaders) {
            paint.color = (primaryColor and 0x00FFFFFF) or (30 shl 24) // Alpha 30/255
            canvas.drawRoundRect(startX - 8f, currentY - 20f, startX + 280f, currentY + 12f, 8f, 8f, paint)
        }

        val textTopColor = if (drawHeaderBanner) Color.WHITE else primaryColor
        val subtextTopColor = if (drawHeaderBanner) Color.rgb(238, 242, 255) else textMutedColor

        // Draw Business Details (No visual emoji in branding)
        drawText(invoice.senderName, startX, currentY, 18f, isBold = true, color = textTopColor)
        
        // Render Title "INVOICE" at right side
        val titleColor = if (drawHeaderBanner) secondaryColor else secondaryColor
        drawText("INVOICE", 555f, currentY + 3f, 22f, isBold = true, color = titleColor, align = Paint.Align.RIGHT)
        
        currentY += 22f
        // Draw multi-line address text
        val senderLines = invoice.senderAddress.split("\n")
        senderLines.forEach { line ->
            if (line.trim().isNotEmpty()) {
                drawText(line.trim(), startX, currentY, 9f, color = subtextTopColor)
                currentY += 13f
            }
        }
        
        // Write Tax/Vat identities
        drawText("VAT/Tax ID: ${invoice.senderVatNumber}", startX, currentY, 9f, color = subtextTopColor)
        currentY += 13f
        drawText("Email: ${invoice.senderEmail}  |  Tel: ${invoice.senderPhone}", startX, currentY, 9f, color = subtextTopColor)

        // 2. Invoice Metadata Card (Right Header Positions)
        var metaY = if (drawHeaderBanner) 60f else 80f
        val metaColor = if (drawHeaderBanner) Color.rgb(220, 225, 255) else textMutedColor
        val metaValColor = if (drawHeaderBanner) Color.WHITE else textMainColor

        drawText("Invoice Number:", 420f, metaY, 9.5f, isBold = true, color = metaColor)
        drawText(invoice.invoiceNumber, 555f, metaY, 10f, isBold = true, color = metaValColor, align = Paint.Align.RIGHT)
        
        metaY += 15f
        drawText("Issue Date:", 420f, metaY, 9f, color = metaColor)
        drawText(dateFormat.format(Date(invoice.issueDate)), 555f, metaY, 9.5f, color = metaValColor, align = Paint.Align.RIGHT)
        
        metaY += 15f
        drawText("Due Date:", 420f, metaY, 9f, color = metaColor)
        drawText(dateFormat.format(Date(invoice.dueDate)), 555f, metaY, 9.5f, color = metaValColor, align = Paint.Align.RIGHT)
        
        metaY += 15f
        val statusBgColor = when (invoice.status) {
            "Paid" -> Color.rgb(16, 185, 129) // Emerald-500
            "Draft" -> Color.rgb(156, 163, 175) // Gray-400
            else -> Color.rgb(239, 68, 68) // Red-500 (Unpaid/Overdue)
        }
        drawText("Billing Status:", 420f, metaY, 9.5f, isBold = true, color = metaColor)
        drawText(invoice.status.uppercase(Locale.ROOT), 555f, metaY, 10f, isBold = true, color = statusBgColor, align = Paint.Align.RIGHT)

        // Draw horizontal separating bar
        currentY = maxOf(currentY + 22f, metaY + 15f)
        drawDividerLine(startX, 555f, currentY)

        currentY += 22f

        // 3. Client Billing Account Snapshot (Billed To)
        drawText("BILLED TO ACCT:", startX, currentY, 9.5f, isBold = true, color = secondaryColor)
        currentY += 16f
        
        // Client details snapshot
        drawText(invoice.clientName, startX, currentY, 11f, isBold = true, color = textMainColor)
        currentY += 14f
        
        if (invoice.clientCompanyName.isNotEmpty()) {
            drawText(invoice.clientCompanyName, startX, currentY, 9.5f, color = textMainColor)
            currentY += 13f
        }
        
        val clientAddressLines = invoice.clientAddress.split("\n")
        clientAddressLines.forEach { line ->
            if (line.trim().isNotEmpty()) {
                drawText(line.trim(), startX, currentY, 9f, color = textMutedColor)
                currentY += 12f
            }
        }
        
        if (invoice.clientVatNumber.isNotEmpty()) {
            drawText("Client VAT: ${invoice.clientVatNumber}", startX, currentY, 9f, color = textMutedColor)
            currentY += 12f
        }
        drawText("Region/Country: ${invoice.clientCountry}", startX, currentY, 9f, color = textMutedColor)

        currentY += 30f

        // 4. Products & Services Invoice Items Table Headers
        paint.color = primaryColor
        canvas.drawRect(startX, currentY, 555f, currentY + 22f, paint)
        
        val headerPriceLabel = if (invoice.isTaxInclusive) "Sub (incl)" else "Sub (excl)"
        drawText("Line Items & Descriptions", startX + 8f, currentY + 14f, 9f, isBold = true, color = Color.WHITE)
        drawText("Qty", 320f, currentY + 14f, 9f, isBold = true, color = Color.WHITE, align = Paint.Align.RIGHT)
        drawText("Unit Rate", 400f, currentY + 14f, 9f, isBold = true, color = Color.WHITE, align = Paint.Align.RIGHT)
        drawText("VAT/Taxes %", 475f, currentY + 14f, 9f, isBold = true, color = Color.WHITE, align = Paint.Align.RIGHT)
        drawText(headerPriceLabel, 547f, currentY + 14f, 9f, isBold = true, color = Color.WHITE, align = Paint.Align.RIGHT)

        currentY += 22f

        // 5. Build and draw itemized lists
        var rowColorIdx = 0
        invoice.items.forEach { item ->
            // Zebra listing backgrounds for elegant reading hierarchy
            paint.color = if (rowColorIdx % 2 == 0) Color.WHITE else lightBgColor
            canvas.drawRect(startX, currentY, 555f, currentY + 22f, paint)

            // Dynamic text measurement to prevent description text overlapping with columns
            textPaint.textSize = 8.5f
            textPaint.typeface = Typeface.create(typefaceFamily, Typeface.NORMAL)
            val descWidthLimit = 250f
            val measuredWidths = FloatArray(1)
            val charCount = textPaint.breakText(item.description, true, descWidthLimit, measuredWidths)
            val cleanDesc = if (charCount < item.description.length) {
                if (charCount > 3) {
                    item.description.substring(0, charCount - 3) + "..."
                } else {
                    item.description.take(charCount)
                }
            } else {
                item.description
            }

            // Omit trailing .0 decimals for whole integer quantities
            val cleanQty = if (item.quantity % 1.0 == 0.0) {
                item.quantity.toInt().toString()
            } else {
                String.format(Locale.US, "%.2f", item.quantity)
            }

            drawText(cleanDesc, startX + 8f, currentY + 14f, 8.5f, color = textMainColor)
            drawText(cleanQty, 320f, currentY + 14f, 8.5f, color = textMainColor, align = Paint.Align.RIGHT)
            drawText(currencyFormat.format(item.unitPrice), 400f, currentY + 14f, 8.5f, color = textMainColor, align = Paint.Align.RIGHT)
            
            // Highlight custom multi-tax rates
            val taxLabel = if (invoice.isReverseCharge) {
                "0% (RC)"
            } else if (item.appliedTaxes.isNotEmpty()) {
                item.appliedTaxes.joinToString("+") { "${it.percentage}%" }
            } else {
                "${item.vatRate}%"
            }
            
            val itemRawPrice = if (invoice.isTaxInclusive) {
                item.getGrossPrice(true)
            } else {
                item.getNetPrice(false)
            }

            drawText(taxLabel, 475f, currentY + 14f, 8.5f, color = textMainColor, align = Paint.Align.RIGHT)
            drawText(currencyFormat.format(itemRawPrice), 547f, currentY + 14f, 8.5f, color = textMainColor, align = Paint.Align.RIGHT)

            currentY += 22f
            rowColorIdx++
        }

        // Closing bottom table margin divisor
        drawDividerLine(startX, 555f, currentY)

        currentY += 25f

        // 6. Subtotal and Tax computations
        val labelX = 370f
        val valueX = 547f
        
        if (invoice.isTaxInclusive) {
            drawText("Subtotal (Gross-incl):", labelX, currentY, 9f, color = textMutedColor)
            drawText(currencyFormat.format(invoice.subtotal + invoice.totalVat), valueX, currentY, 9f, color = textMainColor, align = Paint.Align.RIGHT)
            currentY += 15f
            
            if (invoice.discountPercent > 0.0) {
                drawText("Discount (${invoice.discountPercent}%):", labelX, currentY, 9f, color = textMutedColor)
                drawText("-${currencyFormat.format(invoice.discountAmount)}", valueX, currentY, 9f, color = Color.rgb(220, 38, 38), align = Paint.Align.RIGHT)
                currentY += 15f
            }

            drawText("Included Tax Total:", labelX, currentY, 9f, color = textMutedColor)
            drawText("(${currencyFormat.format(invoice.totalVat)})", valueX, currentY, 9f, color = textMainColor, align = Paint.Align.RIGHT)
            currentY += 15f
        } else {
            drawText("Subtotal (Net-excl):", labelX, currentY, 9f, color = textMutedColor)
            drawText(currencyFormat.format(invoice.subtotal), valueX, currentY, 9f, color = textMainColor, align = Paint.Align.RIGHT)
            currentY += 15f
            
            if (invoice.discountPercent > 0.0) {
                drawText("Discount (${invoice.discountPercent}%):", labelX, currentY, 9f, color = textMutedColor)
                drawText("-${currencyFormat.format(invoice.discountAmount)}", valueX, currentY, 9f, color = Color.rgb(220, 38, 38), align = Paint.Align.RIGHT)
                currentY += 15f
            }

            if (invoice.isReverseCharge) {
                drawText("Taxes (Reverse Charged):", labelX, currentY, 9f, color = textMutedColor)
                drawText("0.00 €", valueX, currentY, 9f, isBold = true, color = textMainColor, align = Paint.Align.RIGHT)
                currentY += 15f
            } else {
                drawText("Applied Tax Total:", labelX, currentY, 9f, color = textMutedColor)
                drawText(currencyFormat.format(invoice.totalVat), valueX, currentY, 9f, color = textMainColor, align = Paint.Align.RIGHT)
                currentY += 15f
            }
        }

        // Draw double divider lines for sum total
        drawDividerLine(labelX, 555f, currentY)
        currentY += 14f

        drawText("Total Amount Due:", labelX, currentY, 12f, isBold = true, color = primaryColor)
        drawText(currencyFormat.format(invoice.totalAmount), valueX, currentY, 12f, isBold = true, color = secondaryColor, align = Paint.Align.RIGHT)

        // 7. Secure Payment Instructions (Financial transfer identities)
        currentY += 40f
        drawText("WIRING / PAYMENT INSTRUCTIONS", startX, currentY, 9f, isBold = true, color = secondaryColor)
        currentY += 15f
        drawText("Kindly complete transfer of total due amount using these credentials:", startX, currentY, 8.5f, color = textMutedColor)
        currentY += 13f
        
        if (invoice.senderBankHolder.isNotBlank()) {
            drawText("ACCOUNT HOLDER: ${invoice.senderBankHolder.uppercase()}", startX, currentY, 9f, isBold = true, color = textMainColor)
            currentY += 13f
        }
        drawText("BANK IBAN: ${invoice.senderIban}", startX, currentY, 9f, isBold = true, color = textMainColor)
        currentY += 13f
        drawText("BIC / SWIFT: ${invoice.senderBic}", startX, currentY, 9f, isBold = true, color = textMainColor)
        
        // Invoice Notes if supplied
        if (invoice.notes.isNotEmpty()) {
            currentY += 22f
            drawText("Billing Terms & Footnotes:", startX, currentY, 9f, isBold = true, color = primaryColor)
            currentY += 12f
            
            // Multi-line wrapper for long note structures
            val noteParts = invoice.notes.split("\n")
            noteParts.forEach { noteLine ->
                if (noteLine.trim().isNotEmpty()) {
                    drawText(noteLine.trim(), startX, currentY, 8.5f, color = textMutedColor)
                    currentY += 11f
                }
            }
        }

        // EU cross border reverse-tax directive statement footer card
        if (invoice.isReverseCharge) {
            currentY += 18f
            drawText("EU CROSS-BORDER TAX DIRECTION STATUS:", startX, currentY, 8.5f, isBold = true, color = textMutedColor)
            currentY += 12f
            
            val directiveLine1 = "VAT reverse charge — transaction subject to VAT reverse-charge rules according"
            val directiveLine2 = "to article 194 or 196 of the EU VAT Directive (Local VAT rate effectively set at 0%)."
            
            drawText(directiveLine1, startX, currentY, 7.8f, color = textMutedColor)
            currentY += 10f
            drawText(directiveLine2, startX, currentY, 7.8f, color = textMutedColor)
        }

        // Standard Professional footline
        drawDividerLine(startX, 555f, 800f)
        drawText("InvoicePro Generated Documents. Premium Elegant Accounting.", 297f, 814f, 7.8f, color = textMutedColor, align = Paint.Align.CENTER)

        pdfDocument.finishPage(page)

        // Write document bytes to private responsive application cache
        val cacheFile = File(context.cacheDir, "invoice_${invoice.invoiceNumber}.pdf")
        return try {
            val outputStream = FileOutputStream(cacheFile)
            pdfDocument.writeTo(outputStream)
            pdfDocument.close()
            outputStream.flush()
            outputStream.close()
            cacheFile
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            null
        }
    }
}
