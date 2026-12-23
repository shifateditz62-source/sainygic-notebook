package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FolderWithCount
import com.example.data.local.NoteWithDetails
import com.example.data.model.FolderIconKey
import com.example.data.preferences.UserSettings
import com.example.data.repository.StorageStats
import com.example.ui.components.FolderEditorDialog
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatNoteDate
import com.example.ui.theme.LocalSainygicColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminNoteScope(val label: String) {
    ACTIVE("Active"),
    QUICK("Quick"),
    ARCHIVED("Archived"),
    TRASH("Trash")
}

@Composable
fun AdminPanelScreen(
    settings: UserSettings,
    storageStats: StorageStats?,
    activeNotes: List<NoteWithDetails>,
    quickNotes: List<NoteWithDetails>,
    archivedNotes: List<NoteWithDetails>,
    trashedNotes: List<NoteWithDetails>,
    folders: List<FolderWithCount>,
    onBack: () -> Unit,
    onRefreshStats: () -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (NoteWithDetails) -> Unit,
    onToggleArchive: (NoteWithDetails) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreFromTrash: (String) -> Unit,
    onPermanentlyDelete: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onCreateFolder: (String, String, FolderIconKey) -> Unit,
    onToggleLightTheme: (Boolean) -> Unit,
    onVerifyCurrentPin: suspend (String) -> Boolean,
    onSetPin: suspend (String) -> Unit,
    onDisablePin: suspend () -> Unit,
    onVerifyCurrentVaultPin: suspend (String) -> Boolean,
    onSetVaultPin: suspend (pin: String, question: String?, answer: String?) -> Unit,
    onOpenPrivateVault: () -> Unit,
    onLockAppNow: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onExportJsonBackup: (Uri) -> Unit,
    onRestoreJsonBackup: (Uri) -> Unit,
    onExportBulkTxt: (Uri) -> Unit,
    onExportBulkPdf: (Uri) -> Unit,
    onClearAllData: () -> Unit
) {
    val extended = LocalSainygicColors.current
    var selectedScope by remember { mutableStateOf(AdminNoteScope.ACTIVE) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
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
    ) { uri -> if (uri != null) onExportJsonBackup(uri) }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onRestoreJsonBackup(uri) }

    val bulkTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri -> if (uri != null) onExportBulkTxt(uri) }

    val bulkPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> if (uri != null) onExportBulkPdf(uri) }

    val scopedNotes = remember(selectedScope, activeNotes, quickNotes, archivedNotes, trashedNotes) {
        when (selectedScope) {
            AdminNoteScope.ACTIVE -> activeNotes
            AdminNoteScope.QUICK -> quickNotes
            AdminNoteScope.ARCHIVED -> archivedNotes
            AdminNoteScope.TRASH -> trashedNotes
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("admin_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Icon(
                imageVector = Icons.Filled.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Admin Panel",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            if (settings.isPinEnabled) {
                TextButton(onClick = onLockAppNow) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Lock", color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Telemetry Overview
            item {
                AdminSectionHeader("WORKSPACE OVERVIEW")
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminMetricCard(
                            label = "Public Notes",
                            value = (storageStats?.publicNotesCount ?: activeNotes.size).toString(),
                            icon = Icons.Filled.Description,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMetricCard(
                            label = "Quick Notes",
                            value = (storageStats?.quickNotesCount ?: quickNotes.size).toString(),
                            icon = Icons.Filled.ElectricBolt,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMetricCard(
                            label = "Private Vault",
                            value = (storageStats?.privateNotesCount ?: 0).toString(),
                            icon = Icons.Filled.Shield,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminMetricCard(
                            label = "Folders",
                            value = (storageStats?.folderCount ?: folders.size).toString(),
                            icon = Icons.Filled.Folder,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMetricCard(
                            label = "Trash",
                            value = (storageStats?.trashCount ?: trashedNotes.size).toString(),
                            icon = Icons.Filled.DeleteOutline,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMetricCard(
                            label = "Storage",
                            value = storageStats?.let { formatFileSize(it.totalBytes) } ?: "...",
                            icon = Icons.Filled.Storage,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Security & System Controls
            item {
                AdminSectionHeader("SECURITY & ACCESS CONTROL")
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, extended.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("App Startup PIN Lock", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (settings.isPinEnabled) "Active (4-digit PIN required on launch)"
                                    else "Disabled",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extended.mutedText
                                )
                            }
                            Switch(
                                checked = settings.isPinEnabled,
                                onCheckedChange = { wantEnable ->
                                    pinDialogMode = if (wantEnable) PinDialogMode.ENABLE else PinDialogMode.DISABLE
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        if (settings.isPinEnabled) {
                            HorizontalDivider(color = extended.border)
                            AdminActionRow(
                                icon = Icons.Filled.Lock,
                                title = "Change App PIN",
                                subtitle = "Update 4-digit startup lock PIN",
                                onClick = { pinDialogMode = PinDialogMode.CHANGE }
                            )
                        }
                        HorizontalDivider(color = extended.border)
                        AdminActionRow(
                            icon = Icons.Filled.Shield,
                            title = if (settings.isVaultPinConfigured) "Manage Private Vault PIN" else "Set Private Vault PIN",
                            subtitle = if (settings.isVaultPinConfigured) "Update PIN or recovery question"
                            else "Protect sensitive notes in Private Vault",
                            onClick = { showVaultPinDialog = true }
                        )
                        HorizontalDivider(color = extended.border)
                        AdminActionRow(
                            icon = Icons.Filled.OpenInNew,
                            title = "Open Private Vault",
                            subtitle = "${storageStats?.privateNotesCount ?: 0} protected notes",
                            onClick = onOpenPrivateVault
                        )
                    }
                }
            }

            // Quick Actions & Maintenance
            item {
                AdminSectionHeader("MAINTENANCE & BACKUP")
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, extended.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Light Theme", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (settings.isLightTheme) "Daylight mode active" else "OLED Black mode active",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extended.mutedText
                                )
                            }
                            Switch(
                                checked = settings.isLightTheme,
                                onCheckedChange = onToggleLightTheme,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        HorizontalDivider(color = extended.border)
                        AdminActionRow(
                            icon = Icons.Filled.CreateNewFolder,
                            title = "Create New Folder",
                            subtitle = "${folders.size} custom folders configured",
                            onClick = { showCreateFolderDialog = true }
                        )
                        HorizontalDivider(color = extended.border)
                        AdminActionRow(
                            icon = Icons.Filled.Backup,
                            title = "Export Full Backup (.JSON)",
                            subtitle = "Notes, folders, and media attachments",
                            onClick = { exportBackupLauncher.launch("sainygic-backup-$backupDate.json") }
                        )
                        HorizontalDivider(color = extended.border)
                        AdminActionRow(
                            icon = Icons.Filled.Restore,
                            title = "Restore Backup (.JSON)",
                            subtitle = "Import notes and folders from backup file",
                            onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) }
                        )
                        HorizontalDivider(color = extended.border)
                        AdminActionRow(
                            icon = Icons.Filled.Description,
                            title = "Bulk Export Public Notes (.TXT)",
                            subtitle = "Export all public notes as plain text",
                            onClick = { bulkTxtLauncher.launch("sainygic-notes-$backupDate.txt") }
                        )
                        HorizontalDivider(color = extended.border)
                        AdminActionRow(
                            icon = Icons.Filled.PictureAsPdf,
                            title = "Bulk Export Public Notes (.PDF)",
                            subtitle = "Generate printable multi-page PDF",
                            onClick = { bulkPdfLauncher.launch("sainygic-notes-$backupDate.pdf") }
                        )
                        HorizontalDivider(color = extended.border)
                        AdminActionRow(
                            icon = Icons.Filled.History,
                            title = "Clear Search History",
                            subtitle = "${settings.recentSearches.size} recent search entries",
                            onClick = onClearSearchHistory
                        )
                        if (trashedNotes.isNotEmpty()) {
                            HorizontalDivider(color = extended.border)
                            AdminActionRow(
                                icon = Icons.Filled.CleaningServices,
                                title = "Empty Trash (${trashedNotes.size})",
                                subtitle = "Permanently remove all trashed notes",
                                tint = extended.danger,
                                onClick = { showEmptyTrashConfirm = true }
                            )
                        }
                        HorizontalDivider(color = extended.border)
                        AdminActionRow(
                            icon = Icons.Filled.DeleteForever,
                            title = "Reset Workspace (Delete All Data)",
                            subtitle = "Remove all notes, folders, and attachments",
                            tint = extended.danger,
                            onClick = { showClearAllConfirm = true }
                        )
                    }
                }
            }

            // Note Manager Section
            item {
                AdminSectionHeader("CONTENT MANAGER")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminNoteScope.entries.forEach { scope ->
                        val selected = selectedScope == scope
                        val count = when (scope) {
                            AdminNoteScope.ACTIVE -> activeNotes.size
                            AdminNoteScope.QUICK -> quickNotes.size
                            AdminNoteScope.ARCHIVED -> archivedNotes.size
                            AdminNoteScope.TRASH -> trashedNotes.size
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedScope = scope },
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else extended.border
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = "${scope.label} ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (scopedNotes.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, extended.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No notes in ${selectedScope.label}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.mutedText,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(scopedNotes, key = { "admin_${selectedScope.name}_${it.note.id}" }) { item ->
                    AdminNoteRowCard(
                        item = item,
                        isTrash = selectedScope == AdminNoteScope.TRASH,
                        onOpen = { onOpenNote(item.note.id) },
                        onTogglePin = { onTogglePin(item) },
                        onToggleArchive = { onToggleArchive(item) },
                        onMoveToTrash = { onMoveToTrash(item.note.id) },
                        onRestore = { onRestoreFromTrash(item.note.id) },
                        onDeleteForever = { onPermanentlyDelete(item.note.id) }
                    )
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        FolderEditorDialog(
            onSave = { name, colorHex, icon -> onCreateFolder(name, colorHex, icon) },
            onDismiss = { showCreateFolderDialog = false }
        )
    }

    if (showEmptyTrashConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Empty Trash?") },
            text = {
                Text(
                    "Permanently delete ${trashedNotes.size} trashed notes and their media attachments?",
                    color = extended.mutedText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEmptyTrash()
                        showEmptyTrashConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = extended.danger)
                ) {
                    Text("Empty Trash")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Reset Entire Workspace?") },
            text = {
                Text(
                    "This permanently deletes all public notes, quick notes, private vault notes, folders, and attachments. Consider exporting a JSON backup first.",
                    color = extended.mutedText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        showClearAllConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = extended.danger)
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) { Text("Cancel") }
            }
        )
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
private fun AdminSectionHeader(title: String) {
    val extended = LocalSainygicColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = extended.mutedText
    )
}

@Composable
private fun AdminMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val extended = LocalSainygicColors.current
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extended.border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = extended.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    val extended = LocalSainygicColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (tint == extended.danger) extended.danger else MaterialTheme.colorScheme.onSurface
            )
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = extended.mutedText)
        }
    }
}

@Composable
private fun AdminNoteRowCard(
    item: NoteWithDetails,
    isTrash: Boolean,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onMoveToTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val extended = LocalSainygicColors.current
    val note = item.note
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extended.border)
    ) {
        Column(
            modifier = Modifier
                .clickable(enabled = !isTrash, onClick = onOpen)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = note.title.ifBlank { "Untitled Note" },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatNoteDate(note.updatedAt)} • ${item.folder?.name ?: if (note.isQuickNote) "Quick Note" else "Unassigned"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.mutedText
                    )
                }
                if (!isTrash) {
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = "Pin",
                            tint = if (note.isPinned) MaterialTheme.colorScheme.primary else extended.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onToggleArchive) {
                        Icon(
                            imageVector = if (note.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                            contentDescription = "Archive toggle",
                            tint = extended.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onMoveToTrash) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Trash",
                            tint = extended.danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (isTrash) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRestore,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Filled.RestoreFromTrash,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore", color = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedButton(
                        onClick = onDeleteForever,
                        border = BorderStroke(1.dp, extended.danger.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Filled.DeleteForever,
                            contentDescription = null,
                            tint = extended.danger,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete", color = extended.danger)
                    }
                }
            }
        }
    }
}
