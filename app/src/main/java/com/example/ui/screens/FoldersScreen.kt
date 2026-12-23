package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FolderEntity
import com.example.data.local.FolderWithCount
import com.example.data.local.NoteWithDetails
import com.example.data.model.FolderIconKey
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FolderEditorDialog
import com.example.ui.components.FolderPickerDialog
import com.example.ui.components.NoteActionsBottomSheet
import com.example.ui.components.NoteCard
import com.example.ui.components.folderIconVector
import com.example.ui.components.formatNoteDate
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalSainygicColors
import com.example.ui.theme.StarAmber

enum class SystemCollectionType {
    QUICK_NOTES,
    FAVORITES,
    ARCHIVE,
    TRASH
}

@Composable
fun FoldersScreen(
    folders: List<FolderWithCount>,
    quickNotesCount: Int,
    privateNotesCount: Int,
    favoriteCount: Int,
    archiveCount: Int,
    trashCount: Int,
    onOpenFolder: (String) -> Unit,
    onCreateFolder: (String, String, FolderIconKey) -> Unit,
    onUpdateFolder: (String, String, String, FolderIconKey) -> Unit,
    onDeleteFolder: (String, Boolean) -> Unit,
    onOpenPrivateVault: () -> Unit,
    onOpenSystemCollection: (SystemCollectionType) -> Unit
) {
    val extended = LocalSainygicColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var deletingFolder by remember { mutableStateOf<FolderEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Folders",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("new_folder_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CreateNewFolder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Folder", style = MaterialTheme.typography.labelLarge)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (folders.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No custom folders yet",
                        subtitle = "Create folders to organize work, ideas, and personal notes."
                    )
                }
            } else {
                items(folders, key = { it.folder.id }) { item ->
                    FolderCard(
                        folderWithCount = item,
                        onClick = { onOpenFolder(item.folder.id) },
                        onEdit = { editingFolder = item.folder },
                        onDelete = { deletingFolder = item.folder }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "SYSTEM VIEWS",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.mutedText,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            item {
                SystemViewCard(
                    title = "Private Notes Vault",
                    subtitle = "PIN-protected private notes",
                    count = privateNotesCount,
                    icon = Icons.Filled.Shield,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenPrivateVault,
                    testTag = "system_private_vault_card"
                )
            }
            item {
                SystemViewCard(
                    title = "Quick Notes",
                    subtitle = "Fast-captured thoughts & checklists",
                    count = quickNotesCount,
                    icon = Icons.Filled.ElectricBolt,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onOpenSystemCollection(SystemCollectionType.QUICK_NOTES) },
                    testTag = "system_quick_notes_card"
                )
            }
            item {
                SystemViewCard(
                    title = "Favorites",
                    subtitle = "Starred notes across all folders",
                    count = favoriteCount,
                    icon = Icons.Filled.Star,
                    tint = StarAmber,
                    onClick = { onOpenSystemCollection(SystemCollectionType.FAVORITES) },
                    testTag = "system_favorites_card"
                )
            }
            item {
                SystemViewCard(
                    title = "Archive",
                    subtitle = "Notes hidden from Home",
                    count = archiveCount,
                    icon = Icons.Filled.Archive,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onOpenSystemCollection(SystemCollectionType.ARCHIVE) },
                    testTag = "system_archive_card"
                )
            }
            item {
                SystemViewCard(
                    title = "Trash & Recovery",
                    subtitle = "Restore or permanently erase deleted notes",
                    count = trashCount,
                    icon = Icons.Filled.DeleteOutline,
                    tint = extended.danger,
                    onClick = { onOpenSystemCollection(SystemCollectionType.TRASH) },
                    testTag = "system_trash_card"
                )
            }
        }
    }

    if (showCreateDialog) {
        FolderEditorDialog(
            onSave = { name, colorHex, icon -> onCreateFolder(name, colorHex, icon) },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingFolder?.let { folder ->
        FolderEditorDialog(
            initialName = folder.name,
            initialColorHex = folder.colorHex,
            initialIcon = FolderIconKey.fromKey(folder.iconKey),
            isEdit = true,
            onSave = { name, colorHex, icon ->
                onUpdateFolder(folder.id, name, colorHex, icon)
            },
            onDismiss = { editingFolder = null }
        )
    }

    deletingFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { deletingFolder = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete \"${folder.name}\"?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Choose what happens to notes currently inside this folder:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extended.mutedText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFolder(folder.id, false)
                        deletingFolder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Keep Notes")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            onDeleteFolder(folder.id, true)
                            deletingFolder = null
                        }
                    ) {
                        Text("Trash Notes", color = extended.danger)
                    }
                    TextButton(onClick = { deletingFolder = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}

@Composable
private fun FolderCard(
    folderWithCount: FolderWithCount,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = LocalSainygicColors.current
    val folder = folderWithCount.folder
    val accent = parseHexColor(folder.colorHex)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("folder_card_${folder.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extended.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = folderIconVector(folder.iconKey),
                    contentDescription = folder.name,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${folderWithCount.noteCount} ${if (folderWithCount.noteCount == 1) "note" else "notes"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Folder actions",
                        tint = extended.mutedText
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename & Customize") },
                        leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Folder", color = extended.danger) },
                        leadingIcon = {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = extended.danger)
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemViewCard(
    title: String,
    subtitle: String,
    count: Int,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val extended = LocalSainygicColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extended.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = extended.mutedText)
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = extended.mutedText
            )
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = extended.mutedText
            )
        }
    }
}

@Composable
fun PrivateVaultScreen(
    notes: List<NoteWithDetails>,
    onBack: () -> Unit,
    onLockNow: () -> Unit,
    onCreatePrivateNote: () -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (NoteWithDetails) -> Unit,
    onToggleFavorite: (NoteWithDetails) -> Unit,
    onUnlockPrivateNote: (NoteWithDetails) -> Unit,
    onMoveToTrash: (String) -> Unit
) {
    val extended = LocalSainygicColors.current
    var query by remember { mutableStateOf("") }
    var actionTargetNote by remember { mutableStateOf<NoteWithDetails?>(null) }

    val filtered = remember(notes, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) notes
        else notes.filter {
            it.note.title.lowercase().contains(q) || it.note.plainText.lowercase().contains(q)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreatePrivateNote,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("vault_add_private_note_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New private note")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back and lock vault",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Private Vault (${notes.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onLockNow) {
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

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search private notes...") },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extended.border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            if (filtered.isEmpty()) {
                EmptyStateView(
                    title = if (notes.isEmpty()) "Your Private Vault is empty" else "No matching private notes",
                    subtitle = if (notes.isEmpty()) "Tap + to create a PIN-protected private note, or lock any existing note." else null,
                    icon = Icons.Filled.Shield,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.note.id }) { item ->
                        NoteCard(
                            item = item,
                            onClick = { onOpenNote(item.note.id) },
                            onLongClick = { actionTargetNote = item }
                        )
                    }
                }
            }
        }
    }

    actionTargetNote?.let { target ->
        NoteActionsBottomSheet(
            item = target,
            onDismiss = { actionTargetNote = null },
            onTogglePin = { onTogglePin(target) },
            onToggleFavorite = { onToggleFavorite(target) },
            onTogglePrivate = { onUnlockPrivateNote(target) },
            onMoveToFolder = {},
            onToggleArchive = {},
            onMoveToTrash = { onMoveToTrash(target.note.id) }
        )
    }
}

@Composable
fun FolderDetailScreen(
    folder: FolderEntity?,
    notes: List<NoteWithDetails>,
    allFolders: List<FolderEntity>,
    onBack: () -> Unit,
    onOpenNote: (String) -> Unit,
    onCreateNoteInFolder: () -> Unit,
    onUpdateFolder: (String, String, FolderIconKey) -> Unit,
    onTogglePin: (NoteWithDetails) -> Unit,
    onToggleFavorite: (NoteWithDetails) -> Unit,
    onTogglePrivate: (NoteWithDetails) -> Unit,
    onMoveToFolder: (String, String?) -> Unit,
    onToggleArchive: (NoteWithDetails) -> Unit,
    onMoveToTrash: (String) -> Unit
) {
    val extended = LocalSainygicColors.current
    var showEditDialog by remember { mutableStateOf(false) }
    var actionTargetNote by remember { mutableStateOf<NoteWithDetails?>(null) }
    var folderPickerNote by remember { mutableStateOf<NoteWithDetails?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateNoteInFolder,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("folder_detail_add_note_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New note in folder")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (folder != null) {
                    val accent = parseHexColor(folder.colorHex)
                    Icon(
                        imageVector = folderIconVector(folder.iconKey),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = folder?.name ?: "Folder",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (folder != null) {
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit folder", tint = extended.mutedText)
                    }
                }
            }

            if (notes.isEmpty()) {
                EmptyStateView(
                    title = "No notes in this folder",
                    subtitle = "Tap + to create a note directly inside ${folder?.name ?: "this folder"}.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(notes, key = { it.note.id }) { item ->
                        NoteCard(
                            item = item,
                            onClick = { onOpenNote(item.note.id) },
                            onLongClick = { actionTargetNote = item }
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog && folder != null) {
        FolderEditorDialog(
            initialName = folder.name,
            initialColorHex = folder.colorHex,
            initialIcon = FolderIconKey.fromKey(folder.iconKey),
            isEdit = true,
            onSave = { name, colorHex, icon -> onUpdateFolder(name, colorHex, icon) },
            onDismiss = { showEditDialog = false }
        )
    }

    actionTargetNote?.let { target ->
        NoteActionsBottomSheet(
            item = target,
            onDismiss = { actionTargetNote = null },
            onTogglePin = { onTogglePin(target) },
            onToggleFavorite = { onToggleFavorite(target) },
            onTogglePrivate = { onTogglePrivate(target) },
            onMoveToFolder = { folderPickerNote = target },
            onToggleArchive = { onToggleArchive(target) },
            onMoveToTrash = { onMoveToTrash(target.note.id) }
        )
    }

    folderPickerNote?.let { target ->
        FolderPickerDialog(
            folders = allFolders,
            currentFolderId = target.note.folderId,
            onSelectFolder = { newFolderId -> onMoveToFolder(target.note.id, newFolderId) },
            onDismiss = { folderPickerNote = null }
        )
    }
}

@Composable
fun SystemCollectionScreen(
    type: SystemCollectionType,
    notes: List<NoteWithDetails>,
    allFolders: List<FolderEntity>,
    onBack: () -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (NoteWithDetails) -> Unit,
    onToggleFavorite: (NoteWithDetails) -> Unit,
    onTogglePrivate: (NoteWithDetails) -> Unit,
    onMoveToFolder: (String, String?) -> Unit,
    onToggleArchive: (NoteWithDetails) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreFromTrash: (String) -> Unit,
    onPermanentlyDelete: (String) -> Unit,
    onEmptyTrash: () -> Unit
) {
    val extended = LocalSainygicColors.current
    var showEmptyConfirm by remember { mutableStateOf(false) }
    var actionTargetNote by remember { mutableStateOf<NoteWithDetails?>(null) }
    var folderPickerNote by remember { mutableStateOf<NoteWithDetails?>(null) }

    val screenTitle = when (type) {
        SystemCollectionType.QUICK_NOTES -> "Quick Notes"
        SystemCollectionType.FAVORITES -> "Favorites"
        SystemCollectionType.ARCHIVE -> "Archive"
        SystemCollectionType.TRASH -> "Trash"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = screenTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            if (type == SystemCollectionType.TRASH && notes.isNotEmpty()) {
                TextButton(
                    onClick = { showEmptyConfirm = true },
                    modifier = Modifier.testTag("empty_trash_button")
                ) {
                    Text("Empty Trash", color = extended.danger)
                }
            }
        }

        if (notes.isEmpty()) {
            val emptyTitle = when (type) {
                SystemCollectionType.QUICK_NOTES -> "No Quick Notes yet"
                SystemCollectionType.FAVORITES -> "No favorite notes"
                SystemCollectionType.ARCHIVE -> "Archive is empty"
                SystemCollectionType.TRASH -> "Trash is empty"
            }
            EmptyStateView(
                title = emptyTitle,
                icon = when (type) {
                    SystemCollectionType.QUICK_NOTES -> Icons.Filled.ElectricBolt
                    SystemCollectionType.FAVORITES -> Icons.Filled.Star
                    SystemCollectionType.ARCHIVE -> Icons.Filled.Archive
                    SystemCollectionType.TRASH -> Icons.Filled.DeleteOutline
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(notes, key = { it.note.id }) { item ->
                    if (type == SystemCollectionType.TRASH) {
                        TrashedNoteCard(
                            item = item,
                            onRestore = { onRestoreFromTrash(item.note.id) },
                            onDeleteForever = { onPermanentlyDelete(item.note.id) }
                        )
                    } else {
                        NoteCard(
                            item = item,
                            onClick = { onOpenNote(item.note.id) },
                            onLongClick = { actionTargetNote = item }
                        )
                    }
                }
            }
        }
    }

    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Empty Trash?") },
            text = {
                Text(
                    "All ${notes.size} notes in Trash and their attachments will be permanently deleted. This cannot be undone.",
                    color = extended.mutedText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEmptyTrash()
                        showEmptyConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = extended.danger)
                ) {
                    Text("Empty Trash")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    actionTargetNote?.let { target ->
        NoteActionsBottomSheet(
            item = target,
            onDismiss = { actionTargetNote = null },
            onTogglePin = { onTogglePin(target) },
            onToggleFavorite = { onToggleFavorite(target) },
            onTogglePrivate = { onTogglePrivate(target) },
            onMoveToFolder = { folderPickerNote = target },
            onToggleArchive = { onToggleArchive(target) },
            onMoveToTrash = { onMoveToTrash(target.note.id) }
        )
    }

    folderPickerNote?.let { target ->
        FolderPickerDialog(
            folders = allFolders,
            currentFolderId = target.note.folderId,
            onSelectFolder = { newFolderId -> onMoveToFolder(target.note.id, newFolderId) },
            onDismiss = { folderPickerNote = null }
        )
    }
}

@Composable
private fun TrashedNoteCard(
    item: NoteWithDetails,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val extended = LocalSainygicColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extended.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = item.note.title.ifBlank { "Untitled Note" },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.note.plainText.ifBlank { "No additional text" },
                style = MaterialTheme.typography.bodyMedium,
                color = extended.mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Deleted ${formatNoteDate(item.note.trashedAt ?: item.note.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = extended.mutedText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRestore,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestoreFromTrash,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore", color = MaterialTheme.colorScheme.primary)
                }
                OutlinedButton(
                    onClick = onDeleteForever,
                    border = BorderStroke(1.dp, extended.danger.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteForever,
                        contentDescription = null,
                        tint = extended.danger,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete", color = extended.danger)
                }
            }
        }
    }
}
