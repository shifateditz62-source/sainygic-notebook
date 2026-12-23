package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.FolderWithCount
import com.example.data.local.NoteWithDetails
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FolderPickerDialog
import com.example.ui.components.NoteActionsBottomSheet
import com.example.ui.components.NoteCard
import com.example.ui.components.SainygicLogo
import com.example.ui.components.folderIconVector
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalSainygicColors
import java.util.Calendar

@Composable
fun HomeScreen(
    activeNotes: List<NoteWithDetails>,
    folders: List<FolderWithCount>,
    selectedFolderId: String?,
    isGridLayout: Boolean,
    isPinEnabled: Boolean,
    isVaultUnlocked: Boolean,
    quickNotesCount: Int,
    privateNotesCount: Int,
    archiveCount: Int,
    trashCount: Int,
    onSelectFolder: (String?) -> Unit,
    onToggleLayout: () -> Unit,
    onCreateInlineQuickNote: (text: String, asChecklist: Boolean) -> Unit,
    onEmitMessage: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (NoteWithDetails) -> Unit,
    onToggleFavorite: (NoteWithDetails) -> Unit,
    onTogglePrivate: (NoteWithDetails) -> Unit,
    onMoveToFolder: (String, String?) -> Unit,
    onToggleArchive: (NoteWithDetails) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onOpenPrivateVault: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onLockApp: () -> Unit
) {
    val extended = LocalSainygicColors.current
    var showProfileDialog by remember { mutableStateOf(false) }
    var showDrawerMenu by remember { mutableStateOf(false) }
    var actionTargetNote by remember { mutableStateOf<NoteWithDetails?>(null) }
    var folderPickerNote by remember { mutableStateOf<NoteWithDetails?>(null) }

    val filteredNotes = remember(activeNotes, selectedFolderId) {
        if (selectedFolderId == null) activeNotes
        else activeNotes.filter { it.note.folderId == selectedFolderId }
    }
    val pinnedNotes = remember(filteredNotes) { filteredNotes.filter { it.note.isPinned } }
    val recentNotes = remember(filteredNotes) { filteredNotes.filter { !it.note.isPinned } }

    val greetingPrefix = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Sticky Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SainygicLogo(modifier = Modifier.size(28.dp))
                Text(
                    text = "Sainygic Notebook",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenPrivateVault,
                    modifier = Modifier.testTag("home_private_vault_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Private Vault",
                        tint = if (isVaultUnlocked) MaterialTheme.colorScheme.primary else extended.mutedText
                    )
                }

                Box {
                    IconButton(
                        onClick = { showDrawerMenu = true },
                        modifier = Modifier.testTag("home_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Inventory2,
                            contentDescription = "Archive and Trash",
                            tint = extended.mutedText
                        )
                    }
                    DropdownMenu(
                        expanded = showDrawerMenu,
                        onDismissRequest = { showDrawerMenu = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Admin Panel") },
                            leadingIcon = {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                showDrawerMenu = false
                                onOpenAdminPanel()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Archive ($archiveCount)") },
                            leadingIcon = {
                                Icon(Icons.Filled.Archive, contentDescription = null)
                            },
                            onClick = {
                                showDrawerMenu = false
                                onOpenArchive()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Trash ($trashCount)") },
                            leadingIcon = {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                            },
                            onClick = {
                                showDrawerMenu = false
                                onOpenTrash()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Notebook Status") },
                            leadingIcon = {
                                Icon(Icons.Outlined.AccountCircle, contentDescription = null)
                            },
                            onClick = {
                                showDrawerMenu = false
                                showProfileDialog = true
                            }
                        )
                    }
                }

                IconButton(
                    onClick = onOpenAdminPanel,
                    modifier = Modifier.testTag("home_admin_panel_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = "Admin Panel",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (isGridLayout) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 10.dp,
                modifier = Modifier.weight(1f)
            ) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    HomeHeaderContent(
                        greetingPrefix = greetingPrefix,
                        totalNotesCount = activeNotes.size,
                        folders = folders,
                        selectedFolderId = selectedFolderId,
                        isGridLayout = isGridLayout,
                        onSelectFolder = onSelectFolder,
                        onToggleLayout = onToggleLayout,
                        onCreateInlineQuickNote = onCreateInlineQuickNote,
                        onEmitMessage = onEmitMessage
                    )
                }

                if (filteredNotes.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        EmptyStateView(
                            title = if (selectedFolderId != null) "No notes in this folder yet"
                            else "Welcome to Sainygic Notebook",
                            subtitle = if (selectedFolderId != null) "Tap + to create a note in this folder."
                            else "No notes yet. Tap + to capture your thoughts or write a quick note above.",
                            icon = Icons.Outlined.Description
                        )
                    }
                } else {
                    if (pinnedNotes.isNotEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            SectionLabel(title = "Pinned", icon = Icons.Filled.PushPin)
                        }
                        items(pinnedNotes, key = { "pin_${it.note.id}" }) { item ->
                            NoteCard(
                                item = item,
                                onClick = { onOpenNote(item.note.id) },
                                onLongClick = { actionTargetNote = item }
                            )
                        }
                    }
                    if (recentNotes.isNotEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            SectionLabel(title = if (pinnedNotes.isNotEmpty()) "Recent Notes" else "All Notes")
                        }
                        items(recentNotes, key = { it.note.id }) { item ->
                            NoteCard(
                                item = item,
                                onClick = { onOpenNote(item.note.id) },
                                onLongClick = { actionTargetNote = item }
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                item {
                    HomeHeaderContent(
                        greetingPrefix = greetingPrefix,
                        totalNotesCount = activeNotes.size,
                        folders = folders,
                        selectedFolderId = selectedFolderId,
                        isGridLayout = isGridLayout,
                        onSelectFolder = onSelectFolder,
                        onToggleLayout = onToggleLayout,
                        onCreateInlineQuickNote = onCreateInlineQuickNote,
                        onEmitMessage = onEmitMessage
                    )
                }

                if (filteredNotes.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = if (selectedFolderId != null) "No notes in this folder yet"
                            else "Welcome to Sainygic Notebook",
                            subtitle = if (selectedFolderId != null) "Tap + to create a note in this folder."
                            else "No notes yet. Tap + to capture your thoughts or write a quick note above.",
                            icon = Icons.Outlined.Description
                        )
                    }
                } else {
                    if (pinnedNotes.isNotEmpty()) {
                        item {
                            SectionLabel(title = "Pinned", icon = Icons.Filled.PushPin)
                        }
                        items(pinnedNotes, key = { "pin_${it.note.id}" }) { item ->
                            NoteCard(
                                item = item,
                                onClick = { onOpenNote(item.note.id) },
                                onLongClick = { actionTargetNote = item }
                            )
                        }
                    }
                    if (recentNotes.isNotEmpty()) {
                        item {
                            SectionLabel(title = if (pinnedNotes.isNotEmpty()) "Recent Notes" else "All Notes")
                        }
                        items(recentNotes, key = { it.note.id }) { item ->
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
    }

    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Notebook Status", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isPinEnabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = null,
                            tint = if (isPinEnabled) MaterialTheme.colorScheme.primary else extended.mutedText
                        )
                        Text(
                            text = if (isPinEnabled) "App PIN Lock: Enabled" else "App PIN Lock: Disabled",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    Text(
                        text = "Public Notes: ${activeNotes.size}  •  Quick Notes: $quickNotesCount\nPrivate Vault: $privateNotesCount  •  Folders: ${folders.size}\nArchived: $archiveCount  •  Trash: $trashCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extended.mutedText
                    )
                }
            },
            confirmButton = {
                if (isPinEnabled) {
                    Button(
                        onClick = {
                            showProfileDialog = false
                            onLockApp()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Lock Now")
                    }
                } else {
                    TextButton(onClick = { showProfileDialog = false }) {
                        Text("Close")
                    }
                }
            },
            dismissButton = {
                if (isPinEnabled) {
                    TextButton(onClick = { showProfileDialog = false }) {
                        Text("Close")
                    }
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
            folders = folders.map { it.folder },
            currentFolderId = target.note.folderId,
            onSelectFolder = { newFolderId ->
                onMoveToFolder(target.note.id, newFolderId)
            },
            onDismiss = { folderPickerNote = null }
        )
    }
}

@Composable
private fun HomeHeaderContent(
    greetingPrefix: String,
    totalNotesCount: Int,
    folders: List<FolderWithCount>,
    selectedFolderId: String?,
    isGridLayout: Boolean,
    onSelectFolder: (String?) -> Unit,
    onToggleLayout: () -> Unit,
    onCreateInlineQuickNote: (text: String, asChecklist: Boolean) -> Unit,
    onEmitMessage: (String) -> Unit
) {
    val extended = LocalSainygicColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Compact single-line greeting + layout toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$greetingPrefix — $totalNotesCount ${if (totalNotesCount == 1) "Note" else "Notes"}",
                style = MaterialTheme.typography.bodyMedium,
                color = extended.mutedText
            )
            IconButton(
                onClick = onToggleLayout,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("toggle_layout_button")
            ) {
                Icon(
                    imageVector = if (isGridLayout) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                    contentDescription = if (isGridLayout) "Switch to list view" else "Switch to 2-column grid",
                    tint = extended.mutedText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Instant Quick Note Bar
        InlineQuickNoteBar(
            onSave = onCreateInlineQuickNote,
            onEmitMessage = onEmitMessage
        )

        // Folder Overview Strip
        if (folders.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    val allSelected = selectedFolderId == null
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectFolder(null) },
                        color = if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            1.dp,
                            if (allSelected) MaterialTheme.colorScheme.primary else extended.border
                        )
                    ) {
                        Text(
                            text = "All ($totalNotesCount)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (allSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
                items(folders, key = { it.folder.id }) { folderWithCount ->
                    val folder = folderWithCount.folder
                    val selected = selectedFolderId == folder.id
                    val accent = parseHexColor(folder.colorHex)
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectFolder(folder.id) },
                        color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) accent else extended.border
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Icon(
                                imageVector = folderIconVector(folder.iconKey),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${folder.name} (${folderWithCount.noteCount})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineQuickNoteBar(
    onSave: (text: String, asChecklist: Boolean) -> Unit,
    onEmitMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val extended = LocalSainygicColors.current
    val keyboard = LocalSoftwareKeyboardController.current
    var text by remember { mutableStateOf("") }
    var asChecklist by remember { mutableStateOf(false) }
    var isDictating by remember { mutableStateOf(false) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        if (speechRecognizer != null) {
            speechRecognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { isDictating = true }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { isDictating = false }
                override fun onError(error: Int) { isDictating = false }
                override fun onResults(results: Bundle?) {
                    isDictating = false
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        text = if (text.isBlank()) spoken else "$text $spoken"
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        onDispose { runCatching { speechRecognizer?.destroy() } }
    }

    val fallbackSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            text = if (text.isBlank()) spoken else "$text $spoken"
        }
    }

    fun startDictation() {
        if (isDictating) {
            speechRecognizer?.stopListening()
            isDictating = false
            return
        }
        if (speechRecognizer != null) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            }
            speechRecognizer.startListening(intent)
        } else {
            runCatching {
                fallbackSpeechLauncher.launch(
                    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    }
                )
            }.onFailure {
                onEmitMessage("Speech recognition is not available on this device.")
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startDictation()
        else onEmitMessage("Microphone permission is required for voice dictation.")
    }

    fun submitQuickNote() {
        if (text.trim().isNotEmpty()) {
            onSave(text, asChecklist)
            text = ""
            keyboard?.hide()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            1.dp,
            if (asChecklist || isDictating) MaterialTheme.colorScheme.primary else extended.border
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submitQuickNote() }),
                decorationBox = { inner ->
                    Box {
                        if (text.isEmpty()) {
                            Text(
                                text = if (asChecklist) "Quick checklist item..." else "Jot down a quick thought...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extended.mutedText
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .testTag("home_quick_note_input")
            )

            IconButton(
                onClick = { asChecklist = !asChecklist },
                modifier = Modifier.testTag("home_quick_checklist_toggle")
            ) {
                Icon(
                    imageVector = if (asChecklist) Icons.Filled.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                    contentDescription = "Instant Checklist",
                    tint = if (asChecklist) MaterialTheme.colorScheme.primary else extended.mutedText,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) startDictation()
                    else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier.testTag("home_quick_dictate_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Voice Dictation",
                    tint = if (isDictating) MaterialTheme.colorScheme.primary else extended.mutedText,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = { submitQuickNote() },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("home_quick_save_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Save Quick Note",
                    tint = if (text.isNotBlank()) MaterialTheme.colorScheme.primary
                    else extended.mutedText.copy(alpha = 0.45f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val extended = LocalSainygicColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = extended.mutedText
        )
    }
}
