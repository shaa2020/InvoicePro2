package com.example.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Client
import com.example.data.CompanyProfile
import com.example.data.Invoice
import com.example.data.InvoiceItem
import com.example.data.InvoiceRepository
import com.example.data.sync.SyncManager
import com.example.data.sync.SyncState
import com.example.pdf.PdfGenerator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface Screen {
    object InvoiceList : Screen
    data class EditInvoice(val id: Int?) : Screen
    object ClientList : Screen
    data class EditClient(val id: Int?) : Screen
    object BrandingSettings : Screen
    object SyncSettings : Screen
}

class InvoiceViewModel(private val repository: InvoiceRepository) : ViewModel() {

    val syncManager = SyncManager(repository)

    // Reactive Data Flows
    val invoices: StateFlow<List<Invoice>> = repository.allInvoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clients: StateFlow<List<Client>> = repository.allClients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val companyProfile: StateFlow<CompanyProfile> = repository.companyProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompanyProfile())

    val syncState: StateFlow<SyncState> = syncManager.syncState

    // Navigation and UX Flow
    private val _currentScreen = MutableStateFlow<Screen>(Screen.InvoiceList)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Form Editors local states
    private val _editingInvoice = MutableStateFlow<Invoice?>(null)
    val editingInvoice: StateFlow<Invoice?> = _editingInvoice.asStateFlow()

    private val _editingClient = MutableStateFlow<Client?>(null)
    val editingClient: StateFlow<Client?> = _editingClient.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    fun showToast(message: String) {
        viewModelScope.launch {
            _toastMessage.emit(message)
        }
    }

    // --- Invoice Flow ---
    fun initInvoiceCreation() {
        viewModelScope.launch {
            val count = invoices.value.size
            val simpleDateFormat = SimpleDateFormat("yyyy", Locale.getDefault())
            val year = simpleDateFormat.format(Date())
            // Generate sequence number based on current list count
            val sequence = String.format(Locale.getDefault(), "%04d", count + 1)
            val number = "INV-$year-$sequence"
            
            val company = repository.getCompanyProfileSync()

            _editingInvoice.value = Invoice(
                invoiceNumber = number,
                senderName = company.name,
                senderAddress = company.address,
                senderVatNumber = company.vatNumber,
                senderEmail = company.email,
                senderPhone = company.phone,
                senderIban = company.iban,
                senderBic = company.bic,
                senderBankHolder = company.bankHolder,
                senderBrandingEmoji = "",
                senderColorName = company.brandingColorPair.substringAfter(" ").trim()
            )
            _currentScreen.value = Screen.EditInvoice(null)
        }
    }

    fun loadInvoiceForEditing(id: Int) {
        viewModelScope.launch {
            val invoice = repository.getInvoiceById(id)
            if (invoice != null) {
                _editingInvoice.value = invoice
                _currentScreen.value = Screen.EditInvoice(id)
            } else {
                showToast("Invoice not found")
            }
        }
    }

    fun updateInvoiceForm(updater: (Invoice) -> Invoice) {
        val current = _editingInvoice.value ?: return
        _editingInvoice.value = updater(current)
    }

    // Assigns selected client details into the Invoice Snapshot fields for document integrity
    fun assignClientToInvoice(client: Client) {
        updateInvoiceForm { current ->
            current.copy(
                clientId = client.id,
                clientName = client.name,
                clientCompanyName = client.companyName,
                clientEmail = client.email,
                clientAddress = client.address,
                clientVatNumber = client.vatNumber,
                clientCountry = client.country
            )
        }
    }

    fun addInvoiceItem(item: InvoiceItem) {
        updateInvoiceForm { current ->
            current.copy(
                items = current.items + item,
                lastModified = System.currentTimeMillis()
            )
        }
    }

    fun removeInvoiceItem(itemId: String) {
        updateInvoiceForm { current ->
            current.copy(
                items = current.items.filter { it.id != itemId },
                lastModified = System.currentTimeMillis()
            )
        }
    }

    fun updateInvoiceItem(itemId: String, updater: (InvoiceItem) -> InvoiceItem) {
        updateInvoiceForm { current ->
            current.copy(
                items = current.items.map { if (it.id == itemId) updater(it) else it },
                lastModified = System.currentTimeMillis()
            )
        }
    }

    fun saveInvoice() {
        val invoice = _editingInvoice.value ?: return
        viewModelScope.launch {
            if (invoice.items.isEmpty()) {
                showToast("Cannot save an empty invoice. Add at least 1 item.")
                return@launch
            }
            // If the invoice is newly created or edited, it is marked as Local/Pending sync status
            val savedInvoice = invoice.copy(
                syncStatus = "Local",
                lastModified = System.currentTimeMillis()
            )
            repository.insertInvoice(savedInvoice)
            showToast("Invoice ${invoice.invoiceNumber} Saved Offline")
            _currentScreen.value = Screen.InvoiceList
            _editingInvoice.value = null
            
            // Trigger auto-sync in parallel if enabled
            if (syncManager.autoSyncEnabled) {
                syncManager.performSync()
            }
        }
    }

    fun deleteInvoice(id: Int) {
        viewModelScope.launch {
            repository.deleteInvoice(id)
            showToast("Invoice Deleted Successfully")
        }
    }

    fun cycleInvoiceStatus(invoiceId: Int) {
        viewModelScope.launch {
            val invoice = repository.getInvoiceById(invoiceId) ?: return@launch
            val nextStatus = when (invoice.status) {
                "Draft" -> "Sent"
                "Sent" -> "Paid"
                "Paid" -> "Overdue"
                else -> "Draft"
            }
            val updated = invoice.copy(
                status = nextStatus,
                syncStatus = "Local",
                lastModified = System.currentTimeMillis()
            )
            repository.insertInvoice(updated)
            showToast("Status updated to $nextStatus")
            if (syncManager.autoSyncEnabled) {
                syncManager.performSync()
            }
        }
    }

    fun duplicateInvoice(sourceInvoice: Invoice) {
        viewModelScope.launch {
            val count = invoices.value.size
            val simpleDateFormat = SimpleDateFormat("yyyy", Locale.getDefault())
            val year = simpleDateFormat.format(Date())
            val sequence = String.format(Locale.getDefault(), "%04d", count + 1)
            val newNumber = "INV-$year-$sequence"
            
            val cloned = sourceInvoice.copy(
                id = 0, // Reset to 0 so SQLite generates a new primary key ID
                invoiceNumber = newNumber,
                issueDate = System.currentTimeMillis(),
                dueDate = System.currentTimeMillis() + (14 * 24 * 60 * 60 * 1000L), // 14 days net
                status = "Draft",
                syncStatus = "Local",
                lastModified = System.currentTimeMillis()
            )
            repository.insertInvoice(cloned)
            showToast("Cloned invoice as $newNumber (Draft)")
            if (syncManager.autoSyncEnabled) {
                syncManager.performSync()
            }
        }
    }

    // --- Client Flow ---
    fun initClientCreation() {
        _editingClient.value = Client(name = "")
        _currentScreen.value = Screen.EditClient(null)
    }

    fun loadClientForEditing(id: Int) {
        viewModelScope.launch {
            val client = repository.getClientById(id)
            if (client != null) {
                _editingClient.value = client
                _currentScreen.value = Screen.EditClient(id)
            } else {
                showToast("Client details not found")
            }
        }
    }

    fun updateClientForm(updater: (Client) -> Client) {
        val current = _editingClient.value ?: return
        _editingClient.value = updater(current)
    }

    fun saveClient() {
        val client = _editingClient.value ?: return
        if (client.name.trim().isEmpty()) {
            showToast("Client name is required")
            return
        }
        viewModelScope.launch {
            repository.insertClient(client)
            showToast("Client Details Saved Locally")
            _currentScreen.value = Screen.ClientList
            _editingClient.value = null
        }
    }

    fun deleteClient(id: Int) {
        viewModelScope.launch {
            repository.deleteClient(id)
            showToast("Client Cleared from Storage")
        }
    }

    // --- Company Profile (Branding) ---
    fun updateCompanyProfile(profile: CompanyProfile) {
        viewModelScope.launch {
            repository.saveCompanyProfile(profile)
            showToast("Branding Customizations Applied Successfully")
        }
    }

    // --- PDF Sharing Interface ---
    fun exportAndShareInvoice(context: Context, invoice: Invoice) {
        viewModelScope.launch {
            showToast("Compiling Document PDF...")
            val pdfFile = PdfGenerator.generateInvoicePdf(context, invoice)
            if (pdfFile != null && pdfFile.exists()) {
                try {
                    // Get URI via file provider safely
                    val uri = FileProvider.getUriForFile(
                        context,
                        "com.example.invoiceprovider",
                        pdfFile
                    )
                    
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(shareIntent, "Share Invoice PDF (${invoice.invoiceNumber})")
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(chooser)
                } catch (e: Exception) {
                    showToast("Failed to share PDF: ${e.localizedMessage}")
                }
            } else {
                showToast("Error synthesizing PDF output")
            }
        }
    }

    // --- Sync trigger ---
    fun triggerSyncNow() {
        viewModelScope.launch {
            syncManager.performSync()
            when (val state = syncState.value) {
                is SyncState.Success -> showToast(state.message)
                is SyncState.Error -> showToast(state.error)
                else -> {}
            }
        }
    }
}

// ViewModelFactory
class InvoiceViewModelFactory(private val repository: InvoiceRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(InvoiceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return InvoiceViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
