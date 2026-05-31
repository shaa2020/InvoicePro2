package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class InvoiceRepository(private val db: AppDatabase) {
    val allInvoices: Flow<List<Invoice>> = db.invoiceDao.getAllInvoices()
    val allClients: Flow<List<Client>> = db.clientDao.getAllClients()
    val companyProfile: Flow<CompanyProfile> = db.companyProfileDao.getProfileFlow()
        .map { it ?: CompanyProfile() } // Fallback to safe defaults if not initialized

    // Invoice operations
    suspend fun getInvoiceById(id: Int): Invoice? = db.invoiceDao.getInvoiceById(id)
    suspend fun insertInvoice(invoice: Invoice): Long = db.invoiceDao.insertInvoice(invoice)
    suspend fun deleteInvoice(id: Int) = db.invoiceDao.deleteInvoiceById(id)
    
    // Client operations
    suspend fun getClientById(id: Int): Client? = db.clientDao.getClientById(id)
    suspend fun insertClient(client: Client): Long = db.clientDao.insertClient(client)
    suspend fun deleteClient(id: Int) = db.clientDao.deleteClientById(id)

    // Company profile operations
    suspend fun getCompanyProfileSync(): CompanyProfile = db.companyProfileDao.getProfile() ?: CompanyProfile()
    suspend fun saveCompanyProfile(profile: CompanyProfile) = db.companyProfileDao.insertProfile(profile)

    // Sync helpers
    suspend fun getUnsyncedInvoices(): List<Invoice> = db.invoiceDao.getUnsyncedInvoices()
    suspend fun updateInvoiceSyncStatus(id: Int, status: String) = db.invoiceDao.updateSyncStatus(id, status)
    suspend fun markAllInvoicesSynced() = db.invoiceDao.markAllAsSynced()
}
