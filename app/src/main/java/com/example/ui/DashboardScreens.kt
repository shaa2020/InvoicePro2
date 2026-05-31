package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.data.sync.SyncState
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContent(
    viewModel: InvoiceViewModel,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val context = LocalContext.current

    Scaffold(
        bottomBar = {
            if (currentScreen == Screen.InvoiceList || 
                currentScreen == Screen.ClientList || 
                currentScreen == Screen.BrandingSettings || 
                currentScreen == Screen.SyncSettings
            ) {
                val accentColor = if (isDarkMode) Color(0xFF0A84FF) else Color(0xFF007AFF)
                val inactiveColor = Color(0xFF8E8E93)
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .height(52.dp)
                        .drawBehind {
                            val strokeWidth = 1f
                            drawLine(
                                color = if (isDarkMode) Color(0xFF38383A) else Color(0xFFD6D6D8),
                                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                                end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                                strokeWidth = strokeWidth
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf(
                        Triple(Screen.InvoiceList, Icons.Rounded.Receipt, "Invoices"),
                        Triple(Screen.ClientList, Icons.Rounded.People, "Clients"),
                        Triple(Screen.BrandingSettings, Icons.Rounded.Business, "Branding"),
                        Triple(Screen.SyncSettings, Icons.Rounded.Sync, "Sync")
                    )
                    
                    tabs.forEach { (screen, icon, label) ->
                        val isSelected = currentScreen == screen
                        val contentColor = if (isSelected) accentColor else inactiveColor
                        
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) {
                                    viewModel.navigateTo(screen)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = contentColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = contentColor,
                                letterSpacing = (-0.1).sp
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val screen = currentScreen) {
                is Screen.InvoiceList -> InvoiceListScreen(viewModel, isDarkMode, onToggleDarkMode)
                is Screen.ClientList -> ClientListScreen(viewModel)
                is Screen.EditInvoice -> EditInvoiceScreen(viewModel, screen.id)
                is Screen.EditClient -> EditClientScreen(viewModel, screen.id)
                is Screen.BrandingSettings -> BrandingSettingsScreen(viewModel)
                is Screen.SyncSettings -> SyncSettingsScreen(viewModel)
            }
        }
    }
}

// --- CURRENCY HELPER ---
fun formatEuro(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale.GERMANY)
    format.currency = Currency.getInstance("EUR")
    return format.format(amount)
}

// --- INVOICE LIST SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceListScreen(
    viewModel: InvoiceViewModel,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit
) {
    val invoices by viewModel.invoices.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    var selectedFilter by remember { mutableStateOf("All") } // All, Draft, Sent, Paid
    var searchQuery by remember { mutableStateOf("") }
    val context = LocalContext.current

    // Computed Stats
    val totalInvoiced = invoices.sumOf { it.totalAmount }
    val totalPaid = invoices.filter { it.status == "Paid" }.sumOf { it.totalAmount }
    val totalPending = invoices.filter { it.status == "Sent" || it.status == "Draft" }.sumOf { it.totalAmount }

    val filteredInvoices = remember(invoices, selectedFilter, searchQuery) {
        val baseList = when (selectedFilter) {
            "Draft" -> invoices.filter { it.status == "Draft" }
            "Sent" -> invoices.filter { it.status == "Sent" }
            "Paid" -> invoices.filter { it.status == "Paid" }
            else -> invoices
        }
        if (searchQuery.trim().isEmpty()) {
            baseList
        } else {
            baseList.filter {
                it.invoiceNumber.contains(searchQuery, ignoreCase = true) ||
                it.clientName.contains(searchQuery, ignoreCase = true) ||
                it.clientCompanyName.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // iOS Large Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Invoices",
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = if (isDarkMode) Color.White else Color.Black,
                    letterSpacing = (-1.0).sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${invoices.size} total items • Active Hub",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF8E8E93)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Style: minimal background iOS system-like round button triggers
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(if (isDarkMode) Color(0xFF2C2C2E) else Color(0xFFE5E5EA), CircleShape)
                        .clip(CircleShape)
                        .clickable { onToggleDarkMode() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle Theme",
                        tint = if (isDarkMode) Color(0xFF0A84FF) else Color(0xFF007AFF),
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(if (isDarkMode) Color(0xFF2C2C2E) else Color(0xFFE5E5EA), CircleShape)
                        .clip(CircleShape)
                        .clickable { viewModel.triggerSyncNow() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = "Sync Now",
                        tint = if (isDarkMode) Color(0xFF0A84FF) else Color(0xFF007AFF),
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(if (isDarkMode) Color(0xFF0A84FF) else Color(0xFF007AFF), CircleShape)
                        .clip(CircleShape)
                        .clickable { viewModel.initInvoiceCreation() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create Invoice",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Sync Status banner
        SyncStatusBar(syncState = syncState, syncManager = viewModel.syncManager)

        Spacer(modifier = Modifier.height(12.dp))

        // iOS Interactive Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            placeholder = { Text("Search by ID, client, or company...", fontSize = 14.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "Clear",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (isDarkMode) Color(0xFF0A84FF) else Color(0xFF007AFF),
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.04f)
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Financial KPI cards - Premium Fintech design
        KPIFinanceRow(totalInvoiced, totalPaid, totalPending)

        Spacer(modifier = Modifier.height(16.dp))

        // Segmented Filter control switcher
        FilterTabsRow(selectedFilter) { selectedFilter = it }

        Spacer(modifier = Modifier.height(12.dp))

        // Invoices list representation
        if (filteredInvoices.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = "No Invoices",
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No Invoices Found",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Create an invoice using the '+' floating button",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredInvoices) { invoice ->
                    InvoiceListItemCard(
                        invoice = invoice,
                        onEdit = { viewModel.loadInvoiceForEditing(invoice.id) },
                        onShare = { viewModel.exportAndShareInvoice(context, invoice) },
                        onDelete = { viewModel.deleteInvoice(invoice.id) },
                        onDuplicate = { viewModel.duplicateInvoice(invoice) },
                        onStatusClick = { viewModel.cycleInvoiceStatus(invoice.id) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { viewModel.initInvoiceCreation() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isDarkMode) Color(0xFF0A84FF) else Color(0xFF007AFF),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Generate Invoice",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp,
                letterSpacing = (-0.1).sp
            )
        }
    }
}

@Composable
fun SyncStatusBar(syncState: SyncState, syncManager: com.example.data.sync.SyncManager) {
    val (statusLabel, statusColor, isSyncing) = when (syncState) {
        is SyncState.Idle -> Triple("Device Hub: Offline-safe", MaterialTheme.colorScheme.secondary, false)
        is SyncState.Syncing -> Triple("Synchronizing devices...", MaterialTheme.colorScheme.tertiary, true)
        is SyncState.Success -> Triple("All devices synced with Hub", Color(0xFF1E88E5), false)
        is SyncState.Error -> Triple("Sync interrupted: Queued offline", MaterialTheme.colorScheme.error, false)
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isSyncing) Icons.Rounded.Sync else Icons.Rounded.CloudDone,
                    contentDescription = "Sync status icon",
                    tint = statusColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = statusLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = statusColor
                )
            }
            if (syncManager.lastSyncTimestamp > 0L) {
                val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
                Text(
                    text = "Refreshed: ${sdf.format(Date(syncManager.lastSyncTimestamp))}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun KPIFinanceRow(totalInvoiced: Double, totalPaid: Double, totalPending: Double) {
    val total = totalPaid + totalPending
    val paidRatio = if (total > 0.01) {
        val r = (totalPaid / total).toFloat()
        if (r.isFinite() && r > 0.001f) r else 0f
    } else 0f
    val pendingRatio = if (total > 0.01) {
        val r = (totalPending / total).toFloat()
        if (r.isFinite() && r > 0.001f) r else 0f
    } else 0f
    val isDarkMode = androidx.compose.foundation.isSystemInDarkTheme()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Total Invoiced Card
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Billing",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatEuro(totalInvoiced),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = (-0.3).sp
                    )
                }
            }

            // Paid Revenue Card
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF0284C7).copy(alpha = 0.08f)
                ),
                border = BorderStroke(1.dp, Color(0xFF0284C7).copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Paid",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0284C7)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatEuro(totalPaid),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Color(0xFF0284C7),
                        letterSpacing = (-0.3).sp
                    )
                }
            }

            // Pending Revenue Card
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFD97706).copy(alpha = 0.08f)
                ),
                border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassEmpty,
                            contentDescription = null,
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Pending",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD97706)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatEuro(totalPending),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Color(0xFFD97706),
                        letterSpacing = (-0.3).sp
                    )
                }
            }
        }

        // Horizontal Stacked payments performance index (Modern Fintech bar chart)
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f)
            ),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PAYMENTS DISTRIBUTION INDEX",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDarkMode) Color.White.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.6f),
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "${(paidRatio * 100).toInt()}% Collected",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF34C759)
                    )
                }

                // Distribution visual stacked bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isDarkMode) Color(0xFF2C2C2E) else Color(0xFFE5E5EA))
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (paidRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(paidRatio)
                                    .background(Color(0xFF34C759))
                            )
                        }
                        if (pendingRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(pendingRatio)
                                    .background(Color(0xFFFF9500))
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).background(Color(0xFF34C759), CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Paid: ${(paidRatio * 100).toInt()}%", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).background(Color(0xFFFF9500), CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pending: ${(pendingRatio * 100).toInt()}%", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun FilterTabsRow(selectedFilter: String, onSelect: (String) -> Unit) {
    val filters = listOf("All", "Draft", "Sent", "Paid")
    val isDarkMode = androidx.compose.foundation.isSystemInDarkTheme()
    
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDarkMode) Color(0xFF1C1C1E) else Color(0xFFEEEEF0)
        ),
        border = null,
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            filters.forEach { filter ->
                val isSelected = selectedFilter == filter
                
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isSelected) {
                                if (isDarkMode) Color(0xFF48484A) else Color(0xFFFFFFFF)
                            } else {
                                Color.Transparent
                            }
                        )
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) { onSelect(filter) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) {
                            if (isDarkMode) Color.White else Color.Black
                        } else {
                            Color(0xFF8E8E93)
                        },
                        letterSpacing = (-0.1).sp
                    )
                }
            }
        }
    }
}

@Composable
fun InvoiceListItemCard(
    invoice: Invoice,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onStatusClick: () -> Unit
) {
    val dateSdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    val isDarkMode = androidx.compose.foundation.isSystemInDarkTheme()
    val statusColor = when (invoice.status) {
        "Paid" -> Color(0xFF34C759) // iOS Active Green
        "Draft" -> Color(0xFF8E8E93) // iOS Neutrals Gray
        else -> Color(0xFFFF9500) // iOS Alert Orange
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 0.5.dp,
            color = if (isDarkMode) Color(0xFF38383A) else Color(0x3C3C434D)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Edge indicator strip (native look)
            Spacer(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.5.dp)
                    .background(statusColor)
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(
                                statusColor.copy(alpha = 0.12f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val initials = if (invoice.clientName.isNotBlank()) {
                            invoice.clientName.trim().split("\\s+".toRegex())
                                .take(2)
                                .map { it.firstOrNull()?.uppercase() ?: "" }
                                .joinToString("")
                        } else {
                            "INV"
                        }
                        Text(
                            text = initials,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = invoice.clientName.ifEmpty { "New Account" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (invoice.syncStatus == "Synced") Icons.Rounded.CloudDone else Icons.Rounded.CloudQueue,
                                contentDescription = "Sync tag",
                                tint = if (invoice.syncStatus == "Synced") Color(0xFF0284C7) else Color(0xFFD97706),
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = invoice.invoiceNumber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = dateSdf.format(Date(invoice.issueDate)),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (invoice.isReverseCharge) {
                                Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = "EU RevCharge",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = formatEuro(invoice.totalAmount),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = (-0.3).sp
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(statusColor.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onStatusClick() }
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = invoice.status.uppercase(),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusColor,
                                letterSpacing = 0.2.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f), CircleShape)
                                .clip(CircleShape)
                                .clickable { onDuplicate() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Duplicate Invoice",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), CircleShape)
                                .clip(CircleShape)
                                .clickable { onShare() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share PDF",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f), CircleShape)
                                .clip(CircleShape)
                                .clickable { onDelete() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete Local",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- CLIENT LIST SCREEN ---
@Composable
fun ClientListScreen(viewModel: InvoiceViewModel) {
    val clients by viewModel.clients.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    val isDarkMode = androidx.compose.foundation.isSystemInDarkTheme()

    val filteredClients = remember(clients, searchQuery) {
        if (searchQuery.trim().isEmpty()) {
            clients
        } else {
            clients.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.companyName.contains(searchQuery, ignoreCase = true) ||
                it.email.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Clients",
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = if (isDarkMode) Color.White else Color.Black,
                    letterSpacing = (-1.0).sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${clients.size} total profiles • Active Hub",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF8E8E93)
                )
            }
            
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(if (isDarkMode) Color(0xFF0A84FF) else Color(0xFF007AFF), CircleShape)
                    .clip(CircleShape)
                    .clickable { viewModel.initClientCreation() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Client",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Client Search Text Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            placeholder = { Text("Search by name, company, or email...", fontSize = 14.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "Clear",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (isDarkMode) Color(0xFF0A84FF) else Color(0xFF007AFF),
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.04f)
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredClients.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.PeopleOutline,
                        contentDescription = "No Customers",
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isNotEmpty()) "No Matching Clients" else "Clients Database Empty",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (searchQuery.isNotEmpty()) "Try refining your search terms" else "Add client profiles to customize tax, location, and metadata details",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredClients) { client ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.loadClientForEditing(client.id) },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            width = 0.5.dp,
                            color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF38383A) else Color(0x3C3C434D)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                               ) {
                                   Icon(
                                       Icons.Rounded.Person,
                                       contentDescription = null,
                                       tint = MaterialTheme.colorScheme.primary,
                                       modifier = Modifier.size(20.dp)
                                   )
                               }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = client.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        text = if (client.companyName.isNotEmpty()) client.companyName else "Individual Profile",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.deleteClient(client.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove Client", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { viewModel.initClientCreation() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0A84FF) else Color(0xFF007AFF),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PersonAdd,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Register Clean Client Profile",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp,
                letterSpacing = (-0.1).sp
            )
        }
    }
}

// --- EDIT CLIENT SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditClientScreen(viewModel: InvoiceViewModel, clientId: Int?) {
    val client by viewModel.editingClient.collectAsState()

    if (client == null) return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // App Header Toolbar actions (Cupertino Style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = { viewModel.navigateTo(Screen.ClientList) },
                contentPadding = PaddingValues(0.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBackIos,
                        contentDescription = "Cancel",
                        tint = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0A84FF) else Color(0xFF007AFF),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Cancel",
                        fontSize = 16.sp,
                        color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0A84FF) else Color(0xFF007AFF)
                    )
                }
            }
            
            Text(
                text = if (clientId == null) "Register Client" else "Client Profile",
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color.White else Color.Black
            )
            
            TextButton(
                onClick = { viewModel.saveClient() },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = "Save",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0A84FF) else Color(0xFF007AFF)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = client!!.name,
                    onValueChange = { nameVal -> viewModel.updateClientForm { it.copy(name = nameVal) } },
                    label = { Text("Full Legal Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = client!!.companyName,
                    onValueChange = { comp -> viewModel.updateClientForm { it.copy(companyName = comp) } },
                    label = { Text("Company Name (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = client!!.email,
                    onValueChange = { em -> viewModel.updateClientForm { it.copy(email = em) } },
                    label = { Text("Billing Email Address") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = client!!.phone,
                    onValueChange = { ph -> viewModel.updateClientForm { it.copy(phone = ph) } },
                    label = { Text("Contact Telephone") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = client!!.vatNumber,
                    onValueChange = { vt -> viewModel.updateClientForm { it.copy(vatNumber = vt) } },
                    label = { Text("EU VAT Number (e.g., DE123456789)") },
                    placeholder = { Text("Required for cross-border VAT exemptions") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = client!!.country,
                    onValueChange = { ct -> viewModel.updateClientForm { it.copy(country = ct) } },
                    label = { Text("Country Selection") },
                    placeholder = { Text("e.g. Netherlands, Germany, France") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = client!!.address,
                    onValueChange = { ad -> viewModel.updateClientForm { it.copy(address = ad) } },
                    label = { Text("Full Mail & Billing Address") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = client!!.notes,
                    onValueChange = { nt -> viewModel.updateClientForm { it.copy(notes = nt) } },
                    label = { Text("Internal Administrative Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// --- EDIT INVOICE SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditInvoiceScreen(viewModel: InvoiceViewModel, invoiceId: Int?) {
    val invoice by viewModel.editingInvoice.collectAsState()
    val clients by viewModel.clients.collectAsState()
    val companyProfile by viewModel.companyProfile.collectAsState()
    val context = LocalContext.current

    if (invoice == null) return

    val profile = companyProfile
    var selectedTaxesForNewItem by remember(profile) {
        mutableStateOf(profile.customTaxRates.filter { it.isDefault })
    }

    // Item line editor state
    var itemDesc by remember { mutableStateOf("") }
    var itemQty by remember { mutableStateOf("1.0") }
    var itemPrice by remember { mutableStateOf("0.0") }
    var itemVat by remember { mutableStateOf("21.0") } // Default Standard European VAT%

    var clientExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // App Header Toolbar actions (Cupertino Style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = { viewModel.navigateTo(Screen.InvoiceList) },
                contentPadding = PaddingValues(0.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBackIos,
                        contentDescription = "Cancel",
                        tint = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0A84FF) else Color(0xFF007AFF),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Cancel",
                        fontSize = 16.sp,
                        color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0A84FF) else Color(0xFF007AFF)
                    )
                }
            }
            
            Text(
                text = "Compose Invoice",
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color.White else Color.Black
            )
            
            TextButton(
                onClick = { viewModel.saveInvoice() },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = "Save",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0A84FF) else Color(0xFF007AFF)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Premium Invoice Design Template Selector Library
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Premium Invoice Style Library",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        
                        Text(
                            text = "Choose a distinct layout/design template for your invoice PDF export. Your brand assets will overlay seamlessly on any selection.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                        )

                        // Scrollable templates options row
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val templatesList = listOf(
                                Triple("corporate", "Corporate Slate", "Professional B2B & Finance"),
                                Triple("creative", "Creative Splash", "Designers, Agency & Arts"),
                                Triple("minimalist", "Minimal Slate", "Clean & Airy Whitespace"),
                                Triple("tech", "Tech Matrix", "SaaS & Developer Ledger"),
                                Triple("health", "Health & Care", "Medics & Wellness clinics"),
                                Triple("legal", "Legal Burgundy", "Lawyers, Traditional Formal"),
                                Triple("retro", "Retro Amber", "Aged Ledger & Artisans"),
                                Triple("sunset", "Sunset Ochre", "Startups & Creative Events")
                            )

                            items(templatesList) { (tid, name, desc) ->
                                val isSelected = invoice!!.templateId == tid
                                Card(
                                    modifier = Modifier
                                        .width(160.dp)
                                        .clickable {
                                            viewModel.updateInvoiceForm { it.copy(templateId = tid) }
                                        },
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(
                                                        color = when (tid) {
                                                            "corporate" -> Color(0xFF1E293B)
                                                            "creative" -> Color(0xFF7C3AED)
                                                            "minimalist" -> Color(0xFF71717A)
                                                            "tech" -> Color(0xFF0EA5E9)
                                                            "health" -> Color(0xFF10B981)
                                                            "legal" -> Color(0xFF7F1D1D)
                                                            "retro" -> Color(0xFFD97706)
                                                            else -> Color(0xFFF97316)
                                                        },
                                                        shape = CircleShape
                                                    )
                                            )
                                            Text(
                                                text = name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = desc,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Form Metadata details (Invoice Number, Date limits)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Invoice Settings", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = invoice!!.invoiceNumber,
                                onValueChange = { nr -> viewModel.updateInvoiceForm { it.copy(invoiceNumber = nr) } },
                                label = { Text("Invoice Ident.") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )

                            // Status dropdown selection
                            var statusExpanded by remember { mutableStateOf(false) }
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = invoice!!.status,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Status") },
                                    trailingIcon = { IconButton(onClick = { statusExpanded = true }) { Icon(Icons.Rounded.ArrowDropDown, null) } },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                DropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
                                    listOf("Draft", "Sent", "Paid").forEach { st ->
                                        DropdownMenuItem(
                                            text = { Text(st) },
                                            onClick = {
                                                viewModel.updateInvoiceForm { it.copy(status = st) }
                                                statusExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Client Picker selection section
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Billed Client Target", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(8.dp))

                        if (clients.isEmpty()) {
                            Text(
                                "No registered clients database found. Please register clients first via navigation menu.",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = invoice!!.clientName.ifEmpty { "Select Client Profile from Database" },
                                    onValueChange = {},
                                    readOnly = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    trailingIcon = { IconButton(onClick = { clientExpanded = true }) { Icon(Icons.Rounded.Search, null) } }
                                )
                                DropdownMenu(
                                    expanded = clientExpanded,
                                    onDismissRequest = { clientExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                ) {
                                    clients.forEach { user ->
                                        DropdownMenuItem(
                                            text = { Text("${user.name} - ${user.companyName}") },
                                            onClick = {
                                                viewModel.assignClientToInvoice(user)
                                                clientExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (invoice!!.clientName.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Destination: ${invoice!!.clientAddress}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Client Country Context: ${invoice!!.clientCountry}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (invoice!!.clientVatNumber.isNotEmpty()) {
                                    Text("Client Registration VAT: ${invoice!!.clientVatNumber}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Products list representation
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Sub-Item Lines & Services", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Render existing lines
                        if (invoice!!.items.isEmpty()) {
                            Text(
                                "No lines added yet. Add at least 1 item line.",
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        } else {
                            invoice!!.items.forEach { data ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(data.description, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                                        
                                        val taxLabelList = if (data.appliedTaxes.isNotEmpty()) {
                                            data.appliedTaxes.joinToString(" + ") { "${it.name} (${it.percentage}%)" }
                                        } else {
                                            "${data.vatRate}% VAT"
                                        }
                                        val qtyStr = if (data.quantity % 1.0 == 0.0) {
                                            data.quantity.toInt().toString()
                                        } else {
                                            data.quantity.toString()
                                        }
                                        Text("$qtyStr x ${formatEuro(data.unitPrice)} ($taxLabelList)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val rowSubtotal = if (invoice!!.isTaxInclusive) {
                                            data.getGrossPrice(true)
                                        } else {
                                            data.getNetPrice(false)
                                        }
                                        Text(formatEuro(rowSubtotal), fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                        IconButton(onClick = { viewModel.removeInvoiceItem(data.id) }) {
                                            Icon(Icons.Rounded.RemoveCircleOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Add Sub-Item Form", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = itemDesc,
                            onValueChange = { itemDesc = it },
                            label = { Text("Line Item Description") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = itemQty,
                                onValueChange = { itemQty = it },
                                label = { Text("Quantity") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = itemPrice,
                                onValueChange = { itemPrice = it },
                                label = { Text("Unit Price (€)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Modern Tax Rate Multi-Chip Selector Row
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Apply Registered Tax Rules (Select one or more):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            profile.customTaxRates.forEach { tax ->
                                val isSelected = selectedTaxesForNewItem.any { it.id == tax.id }
                                Card(
                                    modifier = Modifier
                                        .clickable {
                                            selectedTaxesForNewItem = if (isSelected) {
                                                selectedTaxesForNewItem.filter { it.id != tax.id }
                                            } else {
                                                selectedTaxesForNewItem + tax
                                            }
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "${tax.name} (${tax.percentage}%)",
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (itemDesc.trim().isEmpty()) {
                                    viewModel.showToast("Item description required")
                                    return@Button
                                }
                                val qtyVal = itemQty.toDoubleOrNull() ?: 1.0
                                val priceVal = itemPrice.toDoubleOrNull() ?: 0.0

                                viewModel.addInvoiceItem(
                                    InvoiceItem(
                                        description = itemDesc.trim(),
                                        quantity = qtyVal,
                                        unitPrice = priceVal,
                                        vatRate = 0.0,
                                        appliedTaxes = selectedTaxesForNewItem
                                    )
                                )
                                // Auto reset inputs
                                itemDesc = ""
                                itemQty = "1.0"
                                itemPrice = "0.0"
                                selectedTaxesForNewItem = profile.customTaxRates.filter { it.isDefault }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Text("Append Item Line")
                        }
                    }
                }
            }
                     // Calculations, Discounts, and Inter-EU Tax Settings
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Accounting Rules & Discounts", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(12.dp))

                        // Tax Inclusive Pricing option
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tax-Inclusive Pricing", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                Text("Toggle if unit prices already include taxes (calculates net prices backward).", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = invoice!!.isTaxInclusive,
                                onCheckedChange = { checked ->
                                    viewModel.updateInvoiceForm { it.copy(isTaxInclusive = checked) }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Multi-country intra-community VAT exemption switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("EU Reverse Charge Exemption", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                Text("Applied under EU VAT Directive rules (requires Client VAT ID).", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = invoice!!.isReverseCharge,
                                onCheckedChange = { checked ->
                                    viewModel.updateInvoiceForm { it.copy(isReverseCharge = checked) }
                                }
                            )
                        }

                        if (invoice!!.isReverseCharge) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "Note: Tax rate effectively set to 0.00% matching reverse charge standards. Statutory footnote will be appended automatically.",
                                    fontSize = 10f.sp,
                                    modifier = Modifier.padding(10.dp),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Flat Discount % field
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Discount Override (%):", fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            OutlinedTextField(
                                value = if (invoice!!.discountPercent == 0.0) "" else invoice!!.discountPercent.toString(),
                                onValueChange = { input ->
                                    val pct = input.toDoubleOrNull() ?: 0.0
                                    viewModel.updateInvoiceForm { it.copy(discountPercent = pct) }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(100.dp)
                            )
                        }
                    }
                }
            }

            // Grand Calculations Panel Card (Total visual summary)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Calculated Accounting Breakdown", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(2.dp))

                        if (invoice!!.isTaxInclusive) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Gross Subtotal (Taxes incl.)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatEuro(invoice!!.subtotal + invoice!!.totalVat), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (invoice!!.discountPercent > 0.0) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Volumetric Discount (${invoice!!.discountPercent}%)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("-${formatEuro(invoice!!.discountAmount)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Included Taxes", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("(${formatEuro(invoice!!.totalVat)})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Net Subtotal (Taxes excl.)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatEuro(invoice!!.subtotal), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (invoice!!.discountPercent > 0.0) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Volumetric Discount (${invoice!!.discountPercent}%)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("-${formatEuro(invoice!!.discountAmount)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (invoice!!.isReverseCharge) "EU Reverse Charge Tax" else "Cumulative Taxes (Added)",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(formatEuro(invoice!!.totalVat), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Invoice Net Payable", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                            Text(formatEuro(invoice!!.totalAmount), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // General footnotes/banking notes memo box
            item {
                OutlinedTextField(
                    value = invoice!!.notes,
                    onValueChange = { txt -> viewModel.updateInvoiceForm { it.copy(notes = txt) } },
                    label = { Text("Special invoice terms / Project milestones") },
                    placeholder = { Text("e.g. Terms Net 14. Milestones complete.") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Large Export and Share Instant Button
        Button(
            onClick = { viewModel.exportAndShareInvoice(context, invoice!!) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Rounded.PictureAsPdf, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Export & Share Premium PDF File", fontWeight = FontWeight.Bold)
        }
    }
}

// --- BRANDING SETTINGS SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandingSettingsScreen(viewModel: InvoiceViewModel) {
    val profile by viewModel.companyProfile.collectAsState()

    // Temporary values held in buffers representing details
    var name by remember(profile) { mutableStateOf(profile.name) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var vatNumber by remember(profile) { mutableStateOf(profile.vatNumber) }
    var iban by remember(profile) { mutableStateOf(profile.iban) }
    var bic by remember(profile) { mutableStateOf(profile.bic) }
    var bankHolder by remember(profile) { mutableStateOf(profile.bankHolder) }
    var emoji by remember(profile) { mutableStateOf(profile.brandingEmoji) }
    var colorPair by remember(profile) { mutableStateOf(profile.brandingColorPair) }
    var notes by remember(profile) { mutableStateOf(profile.customNotes) }
    var localTaxRates by remember(profile) { mutableStateOf(profile.customTaxRates) }

    val styles = listOf("🌌 Deep Cosmic", "🍃 Forest Green", "🔥 Sunset Ochre", "🌸 Velvet Rose", "👑 Royal Indigo", "🌑 Minimal Graphite")
    var styleExpanded by remember { mutableStateOf(false) }

    val activeColor = remember(colorPair) {
        when {
            colorPair.contains("Cosmic") -> Color(37, 99, 235) // #2563EB Blue
            colorPair.contains("Green") -> Color(5, 150, 105)   // #059669 Emerald
            colorPair.contains("Ochre") -> Color(217, 119, 6)   // #D97706 Orange/Amber
            colorPair.contains("Rose") -> Color(236, 72, 153)   // #EC4899 Pink
            colorPair.contains("Indigo") -> Color(99, 102, 241) // #6366F1 Indigo
            else -> Color(87, 83, 78)                          // Stone grey
        }
    }

    val paletteDots = remember(colorPair) {
        when {
            colorPair.contains("Cosmic") -> listOf(Color(0xFF2563EB), Color(0xFF1E40AF), Color(0xFFEFF6FF))
            colorPair.contains("Green") -> listOf(Color(0xFF059669), Color(0xFF047857), Color(0xFFECFDF5))
            colorPair.contains("Ochre") -> listOf(Color(0xFFD97706), Color(0xFFB45309), Color(0xFFFFFBEB))
            colorPair.contains("Rose") -> listOf(Color(0xFFEC4899), Color(0xFFBE185D), Color(0xFFFDF2F8))
            colorPair.contains("Indigo") -> listOf(Color(0xFF6366F1), Color(0xFF4338CA), Color(0xFFEEF2FF))
            else -> listOf(Color(0xFF57534E), Color(0xFF44403C), Color(0xFFF5F5F4))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // High-fidelity Sticky Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Branding",
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color.White else Color.Black,
                    letterSpacing = (-1.0).sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Preset company profiles & documents",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF8E8E93)
                )
            }
            
            TextButton(
                onClick = {
                    viewModel.updateCompanyProfile(
                        CompanyProfile(
                            name = name,
                            email = email,
                            phone = phone,
                            address = address,
                            vatNumber = vatNumber,
                            iban = iban,
                            bic = bic,
                            bankHolder = bankHolder,
                            brandingEmoji = "",
                            brandingColorPair = colorPair,
                            customNotes = notes,
                            customTaxRates = localTaxRates
                        )
                    )
                }
            ) {
                Text(
                    text = "Save",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0A84FF) else Color(0xFF007AFF)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // IMMERSIVE PDF LIVE PREVIEW CARD
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "REAL-TIME PDF RENDER PREVIEW",
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                color = activeColor,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "Interactive Letterhead System",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        // Fake paper container mimic
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, activeColor.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Side accent brand boundary accent bar
                                Spacer(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(5.dp)
                                        .background(activeColor)
                                )
                                
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(14.dp)
                                ) {
                                    // Row 1: Logo, Sender info, and invoice header
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .background(activeColor.copy(alpha = 0.12f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Business,
                                                    contentDescription = null,
                                                    tint = activeColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = name.ifBlank { "Unregistered Corp LTD" },
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = if (vatNumber.isNotBlank()) "VAT Reg: $vatNumber" else "No VAT identifier configured",
                                                    fontSize = 9.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "INVOICE",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = activeColor
                                            )
                                            Text(
                                                text = "Draft Mock",
                                                fontSize = 8.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    // Row 2: Client billing address demo & issue timeline
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("BILL TO", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Acme Enterprise Corp", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                            Text("tax-exempt intra-EU account", fontSize = 8.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("DATE ISSUED", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("26 May 2026", fontSize = 9.5.sp)
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(10.dp))
                                    
                                    // Mock line item list containing custom interactive tax rate
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Professional Services (Consulting)", fontSize = 9.5.sp, fontWeight = FontWeight.Medium)
                                            val defaultTax = localTaxRates.firstOrNull { it.isDefault } ?: localTaxRates.firstOrNull() ?: CustomTaxRate(name = "VAT", percentage = 21.0)
                                            Text("1.5 hours @ €180.00 (${defaultTax.name} ${defaultTax.percentage}%)", fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("€270.00", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    
                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    
                                    // Row 3: Live Preview Totals
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            val defaultTax = localTaxRates.firstOrNull { it.isDefault } ?: localTaxRates.firstOrNull() ?: CustomTaxRate(name = "VAT", percentage = 21.0)
                                            val mockTaxAmount = 270.0 * (defaultTax.percentage / 100.0)
                                            Text("Subtotal: €270.00", fontSize = 8.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Included ${defaultTax.name}: €${String.format(Locale.US, "%.2f", mockTaxAmount)}", fontSize = 8.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Payable: €270.00", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = activeColor)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1. BRAND STYLE CONTROLS
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Visual Palette Settings",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        // Style selection colorway select
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = colorPair,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Color Theme Accent") },
                                trailingIcon = {
                                    IconButton(onClick = { styleExpanded = true }) {
                                        Icon(Icons.Rounded.ColorLens, null)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(expanded = styleExpanded, onDismissRequest = { styleExpanded = false }) {
                                styles.forEach { styleName ->
                                    DropdownMenuItem(
                                        text = { Text(styleName) },
                                        onClick = {
                                            colorPair = styleName
                                            styleExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Colors representation preview dots for native UI feel
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Theme Accents:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            paletteDots.forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(color, CircleShape)
                                        .clip(CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = "Applied to PDF lines & totals",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. LEGAL IDENTITY FORM
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Business,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Company Legal Identity",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Company Legal Incorporation Name") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Business, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        OutlinedTextField(
                            value = vatNumber,
                            onValueChange = { vatNumber = it },
                            label = { Text("Company EU VAT Registration ID") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.ReceiptLong, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 3. CONTACT CREDENTIALS FORM
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Billing Public Contacts",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Public Billing Email") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.Mail, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                modifier = Modifier.weight(1.1f)
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Public Contact Phone") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.Phone, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                modifier = Modifier.weight(1.0f)
                            )
                        }
                        
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Company Address (Multi-line layout)") },
                            minLines = 3,
                            maxLines = 5,
                            leadingIcon = { Icon(Icons.Rounded.LocationOn, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 4. SETTLEMENT BANKING CARD
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Settlement Banking Coordinates",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        
                        OutlinedTextField(
                            value = bankHolder,
                            onValueChange = { bankHolder = it },
                            label = { Text("Account Holder / Company name") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Person, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = iban,
                            onValueChange = { iban = it },
                            label = { Text("Corporate Euro IBAN Reference") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.AccountBalance, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        OutlinedTextField(
                            value = bic,
                            onValueChange = { bic = it },
                            label = { Text("Bank SWIFT / BIC identifier") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Language, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 5. GLOBAL DEFAULTS
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notes,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Document Global Footer Defaults",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Default Global Terms & Footer Notes") },
                            placeholder = { Text("e.g. Terms Net-30. Thank you for your continued business!") },
                            minLines = 2,
                            leadingIcon = { Icon(Icons.Rounded.Notes, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 6. TAX RATES STUDIO DESIGNER CARD
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Defined Tax Rates Studio",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        
                        Text(
                            text = "Configure custom named taxes to reference instantly when adding line items in invoices.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                        )
                        
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Render list of custom rates
                        localTaxRates.forEach { tax ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (tax.isDefault) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "Default Star",
                                        tint = if (tax.isDefault) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clickable {
                                                localTaxRates = localTaxRates.map {
                                                    it.copy(isDefault = it.id == tax.id)
                                                }
                                            }
                                            .padding(2.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${tax.name} (${tax.percentage}%)",
                                        fontSize = 13.sp,
                                        fontWeight = if (tax.isDefault) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (tax.isDefault) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "DEFAULT",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                
                                IconButton(
                                    onClick = {
                                        if (localTaxRates.size > 1) {
                                            localTaxRates = localTaxRates.filter { it.id != tax.id }
                                            if (tax.isDefault) {
                                                localTaxRates = localTaxRates.mapIndexed { idx, t -> t.copy(isDefault = idx == 0) }
                                            }
                                        } else {
                                            viewModel.showToast("At least 1 tax rate is required.")
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete Rate",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        }

                        // Add new named rate form
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Add Custom Named Tax Rule",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        var newTaxName by remember { mutableStateOf("") }
                        var newTaxPct by remember { mutableStateOf("") }
                        var newTaxIsDefault by remember { mutableStateOf(false) }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newTaxName,
                                onValueChange = { newTaxName = it },
                                label = { Text("Tax Name (e.g. VAT)", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1.5f)
                            )
                            OutlinedTextField(
                                value = newTaxPct,
                                onValueChange = { newTaxPct = it },
                                label = { Text("Rate %", fontSize = 11.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Checkbox(
                                    checked = newTaxIsDefault,
                                    onCheckedChange = { newTaxIsDefault = it }
                                )
                                Text("Active Default", fontSize = 11.sp)
                            }
                            Button(
                                onClick = {
                                    if (newTaxName.trim().isEmpty()) {
                                        viewModel.showToast("Tax name is required")
                                        return@Button
                                    }
                                    val rateVal = newTaxPct.toDoubleOrNull() ?: 0.0
                                    val newTax = CustomTaxRate(
                                        name = newTaxName.trim(),
                                        percentage = rateVal,
                                        isDefault = newTaxIsDefault
                                    )
                                    val updatedList = if (newTaxIsDefault) {
                                        localTaxRates.map { it.copy(isDefault = false) } + newTax
                                    } else {
                                        localTaxRates + newTax
                                    }
                                    localTaxRates = updatedList
                                    newTaxName = ""
                                    newTaxPct = ""
                                    newTaxIsDefault = false
                                    viewModel.showToast("Tax rule appended to list")
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Add, "Add Tax", modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SECURE MULTI-DEVICE SYNC SETTINGS SCREEN ---
@Composable
fun SyncSettingsScreen(viewModel: InvoiceViewModel) {
    val syncState by viewModel.syncState.collectAsState()
    
    // UI Local buffer controls
    var customUrl by remember { mutableStateOf(viewModel.syncManager.syncServerUrl) }
    var autoSyncOn by remember { mutableStateOf(viewModel.syncManager.autoSyncEnabled) }
    var keyPairing by remember { mutableStateOf(viewModel.syncManager.syncPairingKey) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Sync",
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color.White else Color.Black,
                    letterSpacing = (-1.0).sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Automatic multi-device synchronization",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF8E8E93)
                )
            }
        }

        SyncStatusBar(syncState = syncState, syncManager = viewModel.syncManager)

        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Sync Directives settings", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Sync on Save Mode", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        Text("Instantly attempts connection dispatch when invoice drafts are saved locally.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = autoSyncOn,
                        onCheckedChange = {
                            autoSyncOn = it
                            viewModel.syncManager.autoSyncEnabled = it
                        }
                    )
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                OutlinedTextField(
                    value = keyPairing,
                    onValueChange = {
                        keyPairing = it
                        viewModel.syncManager.syncPairingKey = it
                    },
                    label = { Text("Secure Device pairing key credentials") },
                    trailingIcon = { Icon(Icons.Rounded.Lock, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = customUrl,
                    onValueChange = {
                        customUrl = it
                        viewModel.syncManager.syncServerUrl = it
                    },
                    label = { Text("Target Sync REST URL destination") },
                    trailingIcon = { Icon(Icons.Rounded.Language, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Button(
            onClick = { viewModel.triggerSyncNow() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Rounded.Sync, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Broadcast Offline Updates Now", fontWeight = FontWeight.Bold)
        }
    }
}
