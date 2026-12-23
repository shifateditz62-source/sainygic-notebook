package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.AlarmAdd
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.AttachmentEntity
import com.example.data.local.AttachmentType
import com.example.data.model.BlockType
import com.example.data.model.InlineSpan
import com.example.data.model.NoteBlock
import com.example.data.model.RichContentSerializer
import com.example.ui.components.FolderPickerDialog
import com.example.ui.components.formatDuration
import com.example.ui.components.formatFileSize
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalSainygicColors
import com.example.ui.theme.StarAmber
import com.example.ui.viewmodel.NoteEditorViewModel
import com.example.ui.viewmodel.SaveStatus
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private class RichSpanVisualTransformation(
    private val spans: List<InlineSpan>,
    private val isChecked: Boolean,
    private val mutedColor: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val built = buildAnnotatedString {
            append(text.text)
            spans.forEach { sp ->
                val start = sp.start.coerceIn(0, text.text.length)
                val end = sp.end.coerceIn(start, text.text.length)
                if (end > start) {
                    addStyle(
                        SpanStyle(
                            fontWeight = if (sp.bold) FontWeight.Bold else null,
                            fontStyle = if (sp.italic) FontStyle.Italic else null,
                            textDecoration = if (sp.underline) TextDecoration.Underline else null
                        ),
                        start,
                        end
                    )
                }
            }
            if (isChecked && text.text.isNotEmpty()) {
                addStyle(
                    SpanStyle(
                        color = mutedColor,
                        textDecoration = TextDecoration.LineThrough
                    ),
                    0,
                    text.text.length
                )
            }
        }
        return TransformedText(built, OffsetMapping.Identity)
    }
}

@Composable
fun NoteEditorScreen(
    viewModel: NoteEditorViewModel,
    isVaultPinConfigured: Boolean,
    onRequireVaultPinSetup: (() -> Unit) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val extended = LocalSainygicColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    val noteDetails by viewModel.noteDetails.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val title by viewModel.title.collectAsStateWithLifecycle()
    val blocks by viewModel.blocks.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val focusedBlockId by viewModel.focusedBlockId.collectAsStateWithLifecycle()
    val selections by viewModel.selections.collectAsStateWithLifecycle()
    val activeBold by viewModel.activeBold.collectAsStateWithLifecycle()
    val activeItalic by viewModel.activeItalic.collectAsStateWithLifecycle()
    val activeUnderline by viewModel.activeUnderline.collectAsStateWithLifecycle()
    val isRecordingAudio by viewModel.isRecordingAudio.collectAsStateWithLifecycle()
    val recordingElapsedMs by viewModel.recordingElapsedMs.collectAsStateWithLifecycle()
    val playingAttachmentId by viewModel.playingAttachmentId.collectAsStateWithLifecycle()
    val playbackProgress by viewModel.playbackProgress.collectAsStateWithLifecycle()
    val isDictating by viewModel.isDictating.collectAsStateWithLifecycle()
    val pendingFocusBlockId by viewModel.pendingFocusBlockId.collectAsStateWithLifecycle()

    var showFolderPicker by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var previewImageAttachment by remember { mutableStateOf<AttachmentEntity?>(null) }

    val focusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }

    LaunchedEffect(pendingFocusBlockId, blocks) {
        val targetId = pendingFocusBlockId ?: return@LaunchedEffect
        val req = focusRequesters[targetId] ?: return@LaunchedEffect
        kotlinx.coroutines.yield()
        runCatching { req.requestFocus() }
        viewModel.clearPendingFocus()
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val handleExit: () -> Unit = {
        viewModel.flushSave()
        onNavigateBack()
    }

    BackHandler(onBack = handleExit)

    // Launchers
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.attachImage(uri)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.attachFile(uri)
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) viewModel.exportSingleNoteTxt(uri)
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.exportSingleNotePdf(uri)
    }

    // Speech Recognizer setup
    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        if (speechRecognizer != null) {
            speechRecognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    viewModel.setDictating(true)
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    viewModel.setDictating(false)
                }
                override fun onError(error: Int) {
                    viewModel.setDictating(false)
                    viewModel.emitMessage("Speech dictation stopped ($error)")
                }
                override fun onResults(results: Bundle?) {
                    viewModel.setDictating(false)
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull()
                    if (!text.isNullOrBlank()) {
                        viewModel.appendDictatedText(text)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    val fallbackSpeechIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            viewModel.appendDictatedText(spoken)
        }
    }

    var pendingAudioAction by remember { mutableStateOf<String?>(null) }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (pendingAudioAction) {
                "record" -> viewModel.startAudioRecording()
                "dictate" -> {
                    if (speechRecognizer != null) {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                        }
                        speechRecognizer.startListening(intent)
                    } else {
                        runCatching {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            }
                            fallbackSpeechIntentLauncher.launch(intent)
                        }.onFailure {
                            viewModel.emitMessage("Speech recognition is not available on this device.")
                        }
                    }
                }
            }
        } else {
            viewModel.emitMessage("Microphone permission is required for voice notes & dictation.")
        }
        pendingAudioAction = null
    }

    fun requestAudioAction(action: String) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            when (action) {
                "record" -> {
                    if (isRecordingAudio) viewModel.stopAndSaveAudioRecording()
                    else viewModel.startAudioRecording()
                }
                "dictate" -> {
                    if (isDictating) {
                        speechRecognizer?.stopListening()
                        viewModel.setDictating(false)
                    } else if (speechRecognizer != null) {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        }
                        speechRecognizer.startListening(intent)
                    } else {
                        runCatching {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            }
                            fallbackSpeechIntentLauncher.launch(intent)
                        }.onFailure {
                            viewModel.emitMessage("Speech recognition is not available on this device.")
                        }
                    }
                }
            }
        } else {
            pendingAudioAction = action
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun launchReminderPicker() {
        val cal = Calendar.getInstance()
        noteDetails?.note?.reminderAt?.let { cal.timeInMillis = it }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val picked = Calendar.getInstance().apply {
                            set(year, month, day, hour, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        if (picked.timeInMillis <= System.currentTimeMillis()) {
                            viewModel.emitMessage("Please choose a future date & time.")
                        } else {
                            viewModel.setReminder(picked.timeInMillis)
                        }
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    false
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000L
        }.show()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchReminderPicker()
        } else {
            viewModel.emitMessage("Notification permission denied; reminder alert may not appear.")
            launchReminderPicker()
        }
    }

    fun onReminderClick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) launchReminderPicker()
            else notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            launchReminderPicker()
        }
    }

    val note = noteDetails?.note
    val attachments = noteDetails?.attachments ?: emptyList()
    val images = remember(attachments) { attachments.filter { it.type == AttachmentType.IMAGE.name } }
    val audios = remember(attachments) { attachments.filter { it.type == AttachmentType.AUDIO.name } }
    val files = remember(attachments) { attachments.filter { it.type == AttachmentType.FILE.name } }

    val plainText = remember(blocks) { RichContentSerializer.toPlainText(blocks) }
    val wordCount = remember(plainText) {
        if (plainText.isBlank()) 0 else plainText.trim().split(Regex("\\s+")).size
    }
    val charCount = plainText.length
    val focusedBlock = blocks.firstOrNull { it.id == focusedBlockId }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                if (isRecordingAudio) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(extended.danger.copy(alpha = 0.14f))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = extended.danger)
                            Text(
                                text = "Recording ${formatDuration(recordingElapsedMs)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = extended.danger
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { viewModel.cancelAudioRecording() }) {
                                Text("Cancel", color = extended.mutedText)
                            }
                            Button(
                                onClick = { viewModel.stopAndSaveAudioRecording() },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save")
                            }
                        }
                    }
                }

                if (isDictating) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Listening for voice-to-text...",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        TextButton(onClick = {
                            speechRecognizer?.stopListening()
                            viewModel.setDictating(false)
                        }) {
                            Text("Stop")
                        }
                    }
                }

                HorizontalDivider(color = extended.border)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ToolbarToggleButton(
                        active = activeBold,
                        contentDescription = "Bold",
                        onClick = { viewModel.toggleInlineStyle("bold") }
                    ) {
                        Icon(Icons.Filled.FormatBold, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    ToolbarToggleButton(
                        active = activeItalic,
                        contentDescription = "Italic",
                        onClick = { viewModel.toggleInlineStyle("italic") }
                    ) {
                        Icon(Icons.Filled.FormatItalic, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    ToolbarToggleButton(
                        active = activeUnderline,
                        contentDescription = "Underline",
                        onClick = { viewModel.toggleInlineStyle("underline") }
                    ) {
                        Icon(Icons.Filled.FormatUnderlined, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    ToolbarToggleButton(
                        active = focusedBlock?.type == BlockType.H1,
                        contentDescription = "Heading 1",
                        onClick = { viewModel.toggleBlockType(BlockType.H1) }
                    ) {
                        Text("H1", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    ToolbarToggleButton(
                        active = focusedBlock?.type == BlockType.H2,
                        contentDescription = "Heading 2",
                        onClick = { viewModel.toggleBlockType(BlockType.H2) }
                    ) {
                        Text("H2", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                    ToolbarToggleButton(
                        active = focusedBlock?.type == BlockType.BULLET,
                        contentDescription = "Bullet list",
                        onClick = { viewModel.toggleBlockType(BlockType.BULLET) }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    ToolbarToggleButton(
                        active = focusedBlock?.type == BlockType.NUMBERED,
                        contentDescription = "Numbered list",
                        onClick = { viewModel.toggleBlockType(BlockType.NUMBERED) }
                    ) {
                        Icon(Icons.Filled.FormatListNumbered, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    ToolbarToggleButton(
                        active = focusedBlock?.type == BlockType.CHECKLIST,
                        contentDescription = "Checklist",
                        onClick = { viewModel.toggleBlockType(BlockType.CHECKLIST) }
                    ) {
                        Icon(Icons.Filled.CheckBox, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    ToolbarToggleButton(
                        active = false,
                        contentDescription = "Attach image",
                        onClick = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    ToolbarToggleButton(
                        active = false,
                        contentDescription = "Attach file",
                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) }
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    ToolbarToggleButton(
                        active = isRecordingAudio,
                        contentDescription = "Record voice memo",
                        onClick = { requestAudioAction("record") }
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    ToolbarToggleButton(
                        active = isDictating,
                        contentDescription = "Voice to text dictation",
                        onClick = { requestAudioAction("dictate") }
                    ) {
                        Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Editor Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = handleExit,
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Save and go back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                // Folder Selector Pill (hidden/replaced with Private badge when private)
                if (note?.isPrivate == true) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Private",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else {
                    val currentFolder = noteDetails?.folder
                    val folderTint = currentFolder?.let { parseHexColor(it.colorHex) } ?: extended.mutedText
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showFolderPicker = true }
                            .testTag("editor_folder_pill"),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, extended.border)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = folderTint,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = currentFolder?.name ?: "No Folder",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = if (saveStatus == SaveStatus.SAVING) "Saving..." else "Saved",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (saveStatus == SaveStatus.SAVED) MaterialTheme.colorScheme.primary else extended.mutedText,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = { viewModel.togglePin() }) {
                    Icon(
                        imageVector = if (note?.isPinned == true) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = "Pin note",
                        tint = if (note?.isPinned == true) MaterialTheme.colorScheme.primary else extended.mutedText
                    )
                }

                IconButton(onClick = { viewModel.toggleFavorite() }) {
                    Icon(
                        imageVector = if (note?.isFavorite == true) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite note",
                        tint = if (note?.isFavorite == true) StarAmber else extended.mutedText
                    )
                }

                IconButton(
                    onClick = {
                        if (note?.isPrivate != true && !isVaultPinConfigured) {
                            onRequireVaultPinSetup { viewModel.togglePrivate() }
                        } else {
                            viewModel.togglePrivate()
                        }
                    },
                    modifier = Modifier.testTag("editor_private_toggle")
                ) {
                    Icon(
                        imageVector = if (note?.isPrivate == true) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                        contentDescription = if (note?.isPrivate == true) "Unlock from Private" else "Make Private",
                        tint = if (note?.isPrivate == true) MaterialTheme.colorScheme.primary else extended.mutedText
                    )
                }

                IconButton(onClick = { onReminderClick() }) {
                    val hasReminder = note?.reminderAt != null
                    Icon(
                        imageVector = if (hasReminder) Icons.Filled.Alarm else Icons.Outlined.AlarmAdd,
                        contentDescription = "Set reminder",
                        tint = if (hasReminder) MaterialTheme.colorScheme.primary else extended.mutedText
                    )
                }

                Box {
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = extended.mutedText)
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        if (note?.isQuickNote == true) {
                            DropdownMenuItem(
                                text = { Text("Convert to Full Note") },
                                leadingIcon = { Icon(Icons.Filled.NoteAdd, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    viewModel.convertQuickNoteToFull()
                                }
                            )
                        }
                        if (note?.isPrivate != true) {
                            DropdownMenuItem(
                                text = { Text(if (note?.isArchived == true) "Unarchive" else "Archive") },
                                leadingIcon = {
                                    Icon(
                                        if (note?.isArchived == true) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    viewModel.toggleArchive()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Export as .TXT") },
                            leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                val safeName = (title.ifBlank { "note" }).replace(Regex("[^A-Za-z0-9_-]"), "_")
                                exportTxtLauncher.launch("$safeName.txt")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Export as .PDF") },
                            leadingIcon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                val safeName = (title.ifBlank { "note" }).replace(Regex("[^A-Za-z0-9_-]"), "_")
                                exportPdfLauncher.launch("$safeName.pdf")
                            }
                        )
                        if (note?.reminderAt != null) {
                            DropdownMenuItem(
                                text = { Text("Clear Reminder") },
                                leadingIcon = { Icon(Icons.Filled.Alarm, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    viewModel.clearReminder()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Move to Trash", color = extended.danger) },
                            leadingIcon = {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = extended.danger)
                            },
                            onClick = {
                                showMoreMenu = false
                                viewModel.moveToTrash(onNavigateBack)
                            }
                        )
                    }
                }
            }

            // Main scrollable body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Title Input
                BasicTextField(
                    value = title,
                    onValueChange = { viewModel.updateTitle(it) },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { innerTextField ->
                        Box {
                            if (title.isEmpty()) {
                                Text(
                                    text = "Note title",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = extended.mutedText.copy(alpha = 0.6f)
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_title_input")
                )

                // Metadata Row
                val editedText = note?.let {
                    SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(it.updatedAt))
                } ?: ""
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$editedText  •  $wordCount words  •  $charCount chars",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText,
                        modifier = Modifier.weight(1f)
                    )
                    if (note?.isQuickNote == true) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    Icons.Filled.ElectricBolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    "Quick Note",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                if (note?.reminderAt != null) {
                    val formattedReminder = SimpleDateFormat("MMM d 'at' h:mm a", Locale.getDefault())
                        .format(Date(note.reminderAt))
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Filled.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Reminder: $formattedReminder",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                HorizontalDivider(color = extended.border.copy(alpha = 0.6f))

                // Rich Text & Inline Image Blocks
                var numberCounter = 0
                blocks.forEachIndexed { index, block ->
                    if (block.type == BlockType.NUMBERED) numberCounter++ else numberCounter = 0
                    if (block.type == BlockType.IMAGE) {
                        val imgAtt = images.firstOrNull { it.id == block.attachmentId }
                        if (imgAtt != null) {
                            InlineImageBlock(
                                attachment = imgAtt,
                                onPreview = { previewImageAttachment = imgAtt },
                                onDelete = { viewModel.deleteAttachment(imgAtt) },
                                onTapBelow = { viewModel.focusOrCreateBlockBelowImage(block.id) }
                            )
                        }
                    } else {
                        val requester = focusRequesters.getOrPut(block.id) { FocusRequester() }
                        val selection = selections[block.id] ?: TextRange(block.text.length)
                        val prevIsImage = index > 0 && blocks[index - 1].type == BlockType.IMAGE

                        RichBlockRow(
                            block = block,
                            numberIndex = numberCounter,
                            isFirst = index == 0,
                            prevIsImage = prevIsImage,
                            selection = selection,
                            focusRequester = requester,
                            onFocused = { viewModel.onFocusBlock(block.id) },
                            onValueChange = { value ->
                                viewModel.updateBlockTextAndSelection(block.id, value.text, value.selection)
                            },
                            onBackspaceOnEmpty = { viewModel.removeOrMergeEmptyBlock(block.id) },
                            onToggleChecklist = { viewModel.toggleChecklistChecked(block.id) }
                        )
                    }
                }

                // Voice Memos
                if (audios.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "VOICE MEMOS (${audios.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.mutedText
                    )
                    audios.forEach { audio ->
                        val isPlaying = playingAttachmentId == audio.id
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, extended.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = { viewModel.togglePlayAudio(audio) },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = Color.White
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(audio.fileName, style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            formatDuration(audio.durationMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.mutedText
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { if (isPlaying) playbackProgress else 0f },
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = extended.border,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteAttachment(audio) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete voice memo", tint = extended.mutedText)
                                }
                            }
                        }
                    }
                }

                // File Attachments
                if (files.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "FILES (${files.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.mutedText
                    )
                    files.forEach { fileAtt ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, extended.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    runCatching {
                                        val file = File(fileAtt.localPath)
                                        val contentUri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(contentUri, fileAtt.mimeType)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(openIntent)
                                    }.onFailure {
                                        viewModel.emitMessage("No app installed to open ${fileAtt.fileName}")
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fileAtt.fileName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatFileSize(fileAtt.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extended.mutedText
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteAttachment(fileAtt) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove file", tint = extended.mutedText)
                                }
                            }
                        }
                    }
                }

                val bottomInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 140.dp)
                        .clickable(
                            interactionSource = bottomInteraction,
                            indication = null,
                            onClick = { viewModel.focusBottomWritingArea() }
                        )
                )
            }
        }
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            folders = folders,
            currentFolderId = note?.folderId,
            onSelectFolder = { viewModel.assignFolder(it) },
            onDismiss = { showFolderPicker = false }
        )
    }

    previewImageAttachment?.let { img ->
        Dialog(
            onDismissRequest = { previewImageAttachment = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(16.dp)
            ) {
                AsyncImage(
                    model = File(img.localPath),
                    contentDescription = img.fileName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            viewModel.deleteAttachment(img)
                            previewImageAttachment = null
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete image", tint = extended.danger)
                    }
                    IconButton(
                        onClick = { previewImageAttachment = null },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close preview", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineImageBlock(
    attachment: AttachmentEntity,
    onPreview: () -> Unit,
    onDelete: () -> Unit,
    onTapBelow: () -> Unit
) {
    val extended = LocalSainygicColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 140.dp, max = 320.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, extended.border, RoundedCornerShape(12.dp))
                .clickable(onClick = onPreview)
                .testTag("editor_inline_image_${attachment.id}")
        ) {
            AsyncImage(
                model = File(attachment.localPath),
                contentDescription = attachment.fileName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 320.dp)
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.70f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove image",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTapBelow
                )
        )
    }
}

@Composable
private fun RichBlockRow(
    block: NoteBlock,
    numberIndex: Int,
    isFirst: Boolean,
    prevIsImage: Boolean,
    selection: TextRange,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onValueChange: (TextFieldValue) -> Unit,
    onBackspaceOnEmpty: () -> Unit,
    onToggleChecklist: () -> Unit
) {
    val extended = LocalSainygicColors.current
    val textStyle: TextStyle = when (block.type) {
        BlockType.H1 -> MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onBackground)
        BlockType.H2 -> MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onBackground)
        else -> MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground)
    }

    val clampedSelection = TextRange(
        selection.start.coerceIn(0, block.text.length),
        selection.end.coerceIn(0, block.text.length)
    )

    val visualTransformation = remember(block.spans, block.checked, extended.mutedText) {
        RichSpanVisualTransformation(
            spans = block.spans,
            isChecked = block.type == BlockType.CHECKLIST && block.checked,
            mutedColor = extended.mutedText
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 32.dp),
        verticalAlignment = Alignment.Top
    ) {
        when (block.type) {
            BlockType.BULLET -> {
                Text(
                    text = "•",
                    style = textStyle,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp, end = 10.dp)
                )
            }
            BlockType.NUMBERED -> {
                Text(
                    text = "$numberIndex.",
                    style = textStyle,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, end = 8.dp)
                )
            }
            BlockType.CHECKLIST -> {
                Checkbox(
                    checked = block.checked,
                    onCheckedChange = { onToggleChecklist() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary,
                        uncheckedColor = extended.mutedText,
                        checkmarkColor = Color.White
                    ),
                    modifier = Modifier
                        .size(28.dp)
                        .padding(end = 6.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            else -> Unit
        }

        BasicTextField(
            value = TextFieldValue(text = block.text, selection = clampedSelection),
            onValueChange = onValueChange,
            textStyle = textStyle,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            visualTransformation = visualTransformation,
            decorationBox = { inner ->
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (block.text.isEmpty() && block.type == BlockType.PARAGRAPH) {
                        val hint = when {
                            prevIsImage -> "Write below image..."
                            isFirst -> "Start writing..."
                            else -> null
                        }
                        if (hint != null) {
                            Text(
                                text = hint,
                                style = textStyle,
                                color = extended.mutedText.copy(alpha = 0.55f)
                            )
                        }
                    }
                    inner()
                }
            },
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 32.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { if (it.isFocused) onFocused() }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                        keyEvent.key == Key.Backspace &&
                        block.text.isEmpty()
                    ) {
                        onBackspaceOnEmpty()
                        true
                    } else {
                        false
                    }
                }
                .testTag("editor_block_${block.id}")
        )
    }
}

@Composable
private fun ToolbarToggleButton(
    active: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val extended = LocalSainygicColors.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                else Color.Transparent
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides
                if (active) MaterialTheme.colorScheme.primary else extended.mutedText
        ) {
            content()
        }
    }
}
