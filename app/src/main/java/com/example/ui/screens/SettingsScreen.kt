package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FontSizeOption
import com.example.data.preferences.UserSettings
import com.example.data.repository.StorageStats
import com.example.ui.components.formatFileSize
import com.example.ui.theme.LocalSainygicColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: UserSettings,
    storageStats: StorageStats?,
    onRefreshStats: () -> Unit,
    onToggleLightTheme: (Boolean) -> Unit,
    onSelectFontSize: (FontSizeOption) -> Unit,
    onVerifyCurrentPin: suspend (String) -> Boolean,
    onSetPin: suspend (String) -> Unit,
    onDisablePin: suspend () -> Unit,
    onVerifyCurrentVaultPin: suspend (String) -> Boolean,
    onSetVaultPin: suspend (pin: String, question: String?, answer: String?) -> Unit,
    onLockAppNow: () -> Unit,
    onExportJsonBackup: (android.net.Uri) -> Unit,
    onRestoreJsonBackup: (android.net.Uri) -> Unit,
    onExportBulkTxt: (android.net.Uri) -> Unit,
    onExportBulkPdf: (android.net.Uri) -> Unit,
    onOpenAdminPanel: () -> Unit
) {
    val extended = LocalSainygicColors.current
    var pinDialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
    var showVaultPinDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshStats()
    }

    val backupDate = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportJsonBackup(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreJsonBackup(uri)
    }

    val bulkTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) onExportBulkTxt(uri)
    }

    val bulkPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onExportBulkPdf(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Admin Panel Shortcut Section
            item {
                SettingsSection(title = "ADMINISTRATION") {
                    SettingsRowItem(
                        icon = Icons.Filled.AdminPanelSettings,
                        title = "Admin Panel",
                        subtitle = "Manage all notes, stats, locks, backups, and reset controls",
                        onClick = onOpenAdminPanel,
                        testTag = "settings_open_admin_panel"
                    )
                }
            }

            // Appearance Section
            item {
                SettingsSection(title = "APPEARANCE") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (settings.isLightTheme) Icons.Filled.WbSunny else Icons.Filled.Brightness2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = if (settings.isLightTheme) "Light Mode" else "OLED Black Mode",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = if (settings.isLightTheme) "High-contrast crisp daylight" else "True #000000 OLED canvas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extended.mutedText
                                )
                            }
                        }
                        Switch(
                            checked = settings.isLightTheme,
                            onCheckedChange = onToggleLightTheme,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("theme_switch")
                        )
                    }

                    HorizontalDivider(color = extended.border)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FormatSize,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("Font Size", style = MaterialTheme.typography.bodyLarge)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FontSizeOption.entries.forEach { option ->
                                val selected = settings.fontSizeOption == option
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectFontSize(option) }
                                        .testTag("font_size_${option.name.lowercase()}"),
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.background,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else extended.border
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                        Text(
                                            text = "${option.label} (${option.baseSp.toInt()}sp)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Security & Privacy Section
            item {
                SettingsSection(title = "SECURITY & PRIVACY") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text("App-Wide PIN Lock", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (settings.isPinEnabled) "Required on app startup" else "Protect entire notebook on launch",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extended.mutedText
                                )
                            }
                        }
                        Switch(
                            checked = settings.isPinEnabled,
                            onCheckedChange = { wantEnable ->
                                pinDialogMode = if (wantEnable) PinDialogMode.ENABLE else PinDialogMode.DISABLE
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("pin_lock_switch")
                        )
                    }

                    if (settings.isPinEnabled) {
                        HorizontalDivider(color = extended.border)
                        SettingsRowItem(
                            icon = Icons.Filled.Password,
                            title = "Change App-Wide PIN",
                            subtitle = "Update your startup 4-digit passcode",
                            onClick = { pinDialogMode = PinDialogMode.CHANGE }
                        )
                        HorizontalDivider(color = extended.border)
                        SettingsRowItem(
                            icon = Icons.Filled.Lock,
                            title = "Lock App Now",
                            subtitle = "Immediately require startup PIN entry",
                            onClick = onLockAppNow
                        )
                    }

                    HorizontalDivider(color = extended.border)
                    SettingsRowItem(
                        icon = Icons.Filled.Shield,
                        title = if (settings.isVaultPinConfigured) "Change Private Vault PIN" else "Set Private Vault PIN",
                        subtitle = if (settings.isVaultPinConfigured) "Update PIN & recovery question for Private Notes"
                        else "Create a 4-digit PIN for your Private Notes Vault",
                        onClick = { showVaultPinDialog = true },
                        testTag = "manage_vault_pin"
                    )
                }
            }

            // Data Backup, Restore & Export
            item {
                SettingsSection(title = "DATA BACKUP, RESTORE & EXPORT") {
                    SettingsRowItem(
                        icon = Icons.Filled.Backup,
                        title = "Full Backup (JSON)",
                        subtitle = "Export Notes, Quick Notes, Private Notes, Folders & Media",
                        onClick = { exportBackupLauncher.launch("sainygic-backup-$backupDate.json") },
                        testTag = "export_json_backup"
                    )
                    HorizontalDivider(color = extended.border)
                    SettingsRowItem(
                        icon = Icons.Filled.Restore,
                        title = "Restore Backup (JSON)",
                        subtitle = "Import and restore a sainygic-backup JSON file",
                        onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        testTag = "restore_json_backup"
                    )
                    HorizontalDivider(color = extended.border)
                    SettingsRowItem(
                        icon = Icons.Filled.Description,
                        title = "Bulk Export Public Notes (.TXT)",
                        subtitle = "Save all public notes as a combined text file",
                        onClick = { bulkTxtLauncher.launch("sainygic-notes-$backupDate.txt") }
                    )
                    HorizontalDivider(color = extended.border)
                    SettingsRowItem(
                        icon = Icons.Filled.PictureAsPdf,
                        title = "Bulk Export Public Notes (.PDF)",
                        subtitle = "Generate a formatted printable PDF document",
                        onClick = { bulkPdfLauncher.launch("sainygic-notes-$backupDate.pdf") }
                    )
                }
            }

            // Storage & About
            item {
                SettingsSection(title = "STORAGE & ABOUT") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Local Database & Media", style = MaterialTheme.typography.bodyLarge)
                            val statsText = if (storageStats != null) {
                                "${formatFileSize(storageStats.totalBytes)} used\n" +
                                    "Public: ${storageStats.publicNotesCount}  •  Quick: ${storageStats.quickNotesCount}  •  Private: ${storageStats.privateNotesCount}\n" +
                                    "Folders: ${storageStats.folderCount}  •  Trash: ${storageStats.trashCount}"
                            } else {
                                "Calculating local storage..."
                            }
                            Text(
                                text = statsText,
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.mutedText
                            )
                        }
                    }

                    HorizontalDivider(color = extended.border)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Sainygic Notebook v1.0.0", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "100% Offline & Local. Your data never leaves your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.mutedText
                            )
                        }
                    }
                }
            }
        }
    }

    pinDialogMode?.let { mode ->
        PinManagementDialog(
            mode = mode,
            onVerifyCurrentPin = onVerifyCurrentPin,
            onSetNewPin = onSetPin,
            onDisablePin = onDisablePin,
            onDismiss = { pinDialogMode = null }
        )
    }

    if (showVaultPinDialog) {
        PrivateVaultPinSetupDialog(
            isChangeMode = settings.isVaultPinConfigured,
            onVerifyCurrentVaultPin = onVerifyCurrentVaultPin,
            onSaveVaultPin = onSetVaultPin,
            onDismiss = { showVaultPinDialog = false }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    val extended = LocalSainygicColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = extended.mutedText
        )
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, extended.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                content()
            }
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val extended = LocalSainygicColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = extended.mutedText)
        }
    }
}
