package com.example.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.BusinessEntity
import com.example.ui.components.BizTrackCard
import com.example.ui.components.ConfirmationDialog
import com.example.ui.viewmodel.SettingsUiState
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onUpdateProfile: (String, String, String, String, String, () -> Unit) -> Unit,
    onUpdateCurrency: (String, String) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSetupOrChangePin: (String?, String, () -> Unit) -> Unit,
    onDisablePin: (String, () -> Unit) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    onRunInventoryAudit: () -> Unit,
    onClearMessages: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showProfileDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let(onExportBackup)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val msg = state.statusMessage ?: state.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearMessages()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SettingsRowCard(
                    icon = Icons.Filled.Business,
                    title = "Business Profile",
                    subtitle = state.business?.let { "${it.businessName} • ${it.businessType}" } ?: "Update store info",
                    onClick = { showProfileDialog = true },
                    modifier = Modifier.testTag("settings_business_profile")
                )
            }

            item {
                SettingsRowCard(
                    icon = Icons.Filled.Lock,
                    title = "PIN Security",
                    subtitle = if (state.business?.pinEnabled == true) "Local salted PIN lock enabled" else "PIN lock is disabled",
                    onClick = { showPinDialog = true },
                    modifier = Modifier.testTag("settings_pin")
                )
            }

            item {
                SettingsRowCard(
                    icon = Icons.Filled.CurrencyExchange,
                    title = "Currency Settings",
                    subtitle = "Display: ${state.business?.currencySymbol ?: "₦"} (${state.business?.currencyCode ?: "NGN"}) • Stored in integer kobo",
                    onClick = { showCurrencyDialog = true },
                    modifier = Modifier.testTag("settings_currency")
                )
            }

            item {
                BizTrackCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Dark Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Switch between light and deep forest dark mode",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = state.preferences.darkThemeEnabled,
                            onCheckedChange = onToggleDarkTheme
                        )
                    }
                }
            }

            item {
                SettingsRowCard(
                    icon = Icons.Filled.Backup,
                    title = "Export Offline Backup (JSON)",
                    subtitle = if (state.preferences.lastBackupMillis > 0L) {
                        "Last backup: ${DateUtils.formatDateTime(state.preferences.lastBackupMillis)}"
                    } else {
                        "Save a complete copy of all shop records to your device"
                    },
                    onClick = {
                        val fileName = "BizTrackNG_Backup_${DateUtils.receiptDateStamp()}.json"
                        exportLauncher.launch(fileName)
                    },
                    modifier = Modifier.testTag("settings_export_backup")
                )
            }

            item {
                SettingsRowCard(
                    icon = Icons.Filled.Restore,
                    title = "Restore from Backup",
                    subtitle = "Import a previously exported BizTrack NG JSON backup",
                    onClick = {
                        restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    modifier = Modifier.testTag("settings_restore_backup")
                )
            }

            item {
                SettingsRowCard(
                    icon = Icons.Filled.Sync,
                    title = "Run Offline Stock & Debt Audit",
                    subtitle = if (state.preferences.lastAuditMillis > 0L) {
                        "Last check: ${DateUtils.formatDateTime(state.preferences.lastAuditMillis)} (${state.preferences.lastLowStockAlertCount} low stock)"
                    } else {
                        "Check low-stock thresholds and customer debt balances"
                    },
                    onClick = onRunInventoryAudit
                )
            }

            item {
                SettingsRowCard(
                    icon = Icons.Filled.Info,
                    title = "About BizTrack NG",
                    subtitle = "Version 1.0 • 100% Offline-First Nigerian Retail Ledger",
                    onClick = { showAboutDialog = true }
                )
            }
        }
    }

    if (showProfileDialog && state.business != null) {
        EditBusinessProfileDialog(
            business = state.business,
            externalError = state.errorMessage,
            onDismiss = { showProfileDialog = false },
            onSave = { name, owner, phone, addr, type ->
                onUpdateProfile(name, owner, phone, addr, type) {
                    showProfileDialog = false
                }
            }
        )
    }

    if (showPinDialog) {
        PinManagementDialog(
            pinEnabled = state.business?.pinEnabled == true,
            externalError = state.errorMessage,
            onDismiss = { showPinDialog = false },
            onUpdatePin = { current, newPin ->
                onSetupOrChangePin(current, newPin) { showPinDialog = false }
            },
            onDisablePin = { current ->
                onDisablePin(current) { showPinDialog = false }
            }
        )
    }

    if (showCurrencyDialog) {
        CurrencySettingsDialog(
            currentSymbol = state.business?.currencySymbol ?: "₦",
            onDismiss = { showCurrencyDialog = false },
            onSelect = { symbol, code ->
                onUpdateCurrency(symbol, code)
                showCurrencyDialog = false
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About BizTrack NG", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "BizTrack NG is an offline-first business management application built for Nigerian provision stores, mini-marts, and retail shop owners.\n\n" +
                        "• Business Management Made Simple.\n" +
                        "• All sales, inventory, COGS, operating expenses, and customer credit records are stored securely on your device in SQLite (integer kobo precision)."
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }

    pendingRestoreUri?.let { uri ->
        ConfirmationDialog(
            title = "Restore Backup?",
            message = "Restoring a backup will replace your current local database records with the contents of the selected backup file.",
            confirmLabel = "Restore Now",
            isDestructive = true,
            onConfirm = {
                onRestoreBackup(uri)
                pendingRestoreUri = null
            },
            onDismiss = { pendingRestoreUri = null }
        )
    }
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BizTrackCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EditBusinessProfileDialog(
    business: BusinessEntity,
    externalError: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(business.businessName) }
    var owner by remember { mutableStateOf(business.ownerName) }
    var phone by remember { mutableStateOf(business.phoneNumber) }
    var address by remember { mutableStateOf(business.address) }
    var type by remember { mutableStateOf(business.businessType) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Business Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Business Name") }, singleLine = true)
                OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("Owner's Name") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, maxLines = 2)
                OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text("Business Type") }, singleLine = true)
                val err = localError ?: externalError
                if (!err.isNullOrBlank()) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank() || owner.isBlank() || phone.isBlank() || address.isBlank()) {
                    localError = "All profile fields are required."
                } else {
                    onSave(name, owner, phone, address, type)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PinManagementDialog(
    pinEnabled: Boolean,
    externalError: String?,
    onDismiss: () -> Unit,
    onUpdatePin: (currentPin: String?, newPin: String) -> Unit,
    onDisablePin: (currentPin: String) -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (pinEnabled) "Manage Security PIN" else "Enable Security PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (pinEnabled) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { currentPin = it.filter(Char::isDigit).take(6); localError = null },
                        label = { Text("Current PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter(Char::isDigit).take(6); localError = null },
                    label = { Text("New PIN (4-6 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it.filter(Char::isDigit).take(6); localError = null },
                    label = { Text("Confirm New PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                val err = localError ?: externalError
                if (!err.isNullOrBlank()) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    pinEnabled && currentPin.length < 4 -> localError = "Enter your current PIN."
                    newPin.length !in 4..6 -> localError = "New PIN must be 4 to 6 digits."
                    newPin != confirmPin -> localError = "New PINs do not match."
                    else -> onUpdatePin(if (pinEnabled) currentPin else null, newPin)
                }
            }) { Text("Save PIN") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pinEnabled) {
                    OutlinedButton(onClick = {
                        if (currentPin.length < 4) localError = "Enter current PIN to disable lock."
                        else onDisablePin(currentPin)
                    }) {
                        Text("Disable")
                    }
                }
                OutlinedButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
private fun CurrencySettingsDialog(
    currentSymbol: String,
    onDismiss: () -> Unit,
    onSelect: (symbol: String, code: String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Currency Display Format") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "All monetary values are stored internally as exact integer kobo (₦1 = 100 kobo). Choose how currency is prefixed:",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = currentSymbol == "₦",
                        onClick = { onSelect("₦", "NGN") },
                        label = { Text("₦ (Naira Symbol)") }
                    )
                    FilterChip(
                        selected = currentSymbol == "NGN ",
                        onClick = { onSelect("NGN ", "NGN") },
                        label = { Text("NGN (Code)") }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}
