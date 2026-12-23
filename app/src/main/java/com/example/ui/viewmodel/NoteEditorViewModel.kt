package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.AttachmentEntity
import com.example.data.local.AttachmentType
import com.example.data.local.FolderEntity
import com.example.data.local.NoteWithDetails
import com.example.data.model.BlockType
import com.example.data.model.InlineSpan
import com.example.data.model.NoteBlock
import com.example.data.model.RichContentSerializer
import com.example.utils.AudioPlayerHelper
import com.example.utils.AudioRecorderHelper
import com.example.utils.ExportHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class SaveStatus {
    SAVED,
    SAVING
}

class NoteEditorViewModel(
    application: Application,
    private val container: AppContainer,
    val noteId: String
) : AndroidViewModel(application) {

    private val repo = container.repository
    private val scheduler = container.reminderScheduler
    private val audioRecorder = AudioRecorderHelper(application)
    private val audioPlayer = AudioPlayerHelper()

    val folders: StateFlow<List<FolderEntity>> = repo.foldersWithCount
        .map { list -> list.map { it.folder } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _noteDetails = MutableStateFlow<NoteWithDetails?>(null)
    val noteDetails: StateFlow<NoteWithDetails?> = _noteDetails.asStateFlow()

    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _blocks = MutableStateFlow<List<NoteBlock>>(listOf(NoteBlock()))
    val blocks: StateFlow<List<NoteBlock>> = _blocks.asStateFlow()

    private val _saveStatus = MutableStateFlow(SaveStatus.SAVED)
    val saveStatus: StateFlow<SaveStatus> = _saveStatus.asStateFlow()

    private val _focusedBlockId = MutableStateFlow<String?>(null)
    val focusedBlockId: StateFlow<String?> = _focusedBlockId.asStateFlow()

    private val _selections = MutableStateFlow<Map<String, TextRange>>(emptyMap())
    val selections: StateFlow<Map<String, TextRange>> = _selections.asStateFlow()

    private val _activeBold = MutableStateFlow(false)
    val activeBold: StateFlow<Boolean> = _activeBold.asStateFlow()

    private val _activeItalic = MutableStateFlow(false)
    val activeItalic: StateFlow<Boolean> = _activeItalic.asStateFlow()

    private val _activeUnderline = MutableStateFlow(false)
    val activeUnderline: StateFlow<Boolean> = _activeUnderline.asStateFlow()

    private val _isRecordingAudio = MutableStateFlow(false)
    val isRecordingAudio: StateFlow<Boolean> = _isRecordingAudio.asStateFlow()

    private val _recordingElapsedMs = MutableStateFlow(0L)
    val recordingElapsedMs: StateFlow<Long> = _recordingElapsedMs.asStateFlow()

    private val _playingAttachmentId = MutableStateFlow<String?>(null)
    val playingAttachmentId: StateFlow<String?> = _playingAttachmentId.asStateFlow()

    private val _playbackProgress = MutableStateFlow(0f)
    val playbackProgress: StateFlow<Float> = _playbackProgress.asStateFlow()

    private val _isDictating = MutableStateFlow(false)
    val isDictating: StateFlow<Boolean> = _isDictating.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    private val _pendingFocusBlockId = MutableStateFlow<String?>(null)
    val pendingFocusBlockId: StateFlow<String?> = _pendingFocusBlockId.asStateFlow()

    private var initialLoaded = false
    private var autoSaveJob: Job? = null
    private var recordingTimerJob: Job? = null
    private var playbackProgressJob: Job? = null

    init {
        viewModelScope.launch {
            repo.observeNoteById(noteId).collect { details ->
                _noteDetails.value = details
                if (!initialLoaded && details != null) {
                    initialLoaded = true
                    _title.value = details.note.title
                    val parsed = RichContentSerializer.fromJson(details.note.contentBlocksJson).toMutableList()
                    val referencedImageIds = parsed
                        .filter { it.type == BlockType.IMAGE && it.attachmentId.isNotEmpty() }
                        .map { it.attachmentId }
                        .toSet()
                    val missingImages = details.attachments.filter {
                        it.type == AttachmentType.IMAGE.name && it.id !in referencedImageIds
                    }
                    missingImages.forEach { att ->
                        parsed.add(NoteBlock(type = BlockType.IMAGE, attachmentId = att.id))
                    }
                    if (parsed.isEmpty() || parsed.last().type == BlockType.IMAGE) {
                        parsed.add(NoteBlock(type = BlockType.PARAGRAPH, text = ""))
                    }
                    _blocks.value = parsed
                    _focusedBlockId.value = parsed.lastOrNull { it.type != BlockType.IMAGE }?.id
                        ?: parsed.firstOrNull()?.id
                }
            }
        }
    }

    fun clearPendingFocus() {
        _pendingFocusBlockId.value = null
    }

    fun onFocusBlock(blockId: String) {
        _focusedBlockId.value = blockId
    }

    fun updateTitle(newTitle: String) {
        _title.value = newTitle
        scheduleAutoSave()
    }

    fun updateBlockTextAndSelection(
        blockId: String,
        newText: String,
        newSelection: TextRange
    ) {
        val currentList = _blocks.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == blockId }
        if (idx == -1) return
        val block = currentList[idx]
        val oldText = block.text

        val enterIndex = newText.indexOf('\n')
        if (enterIndex != -1 && newText != oldText) {
            val before = newText.substring(0, enterIndex)
            val after = newText.substring(enterIndex + 1)

            if (before.isEmpty() && after.isEmpty() && block.type in setOf(
                    BlockType.BULLET,
                    BlockType.NUMBERED,
                    BlockType.CHECKLIST
                )
            ) {
                currentList[idx] = block.copy(type = BlockType.PARAGRAPH, text = "", spans = emptyList())
                _blocks.value = currentList
                _selections.value = _selections.value + (blockId to TextRange(0))
                scheduleAutoSave()
                return
            }

            val beforeSpans = block.spans.mapNotNull { span ->
                val s = span.start.coerceAtMost(before.length)
                val e = span.end.coerceAtMost(before.length)
                if (e > s) span.copy(start = s, end = e) else null
            }
            val nextType = when (block.type) {
                BlockType.BULLET, BlockType.NUMBERED, BlockType.CHECKLIST -> block.type
                BlockType.H1, BlockType.H2, BlockType.PARAGRAPH, BlockType.IMAGE -> BlockType.PARAGRAPH
            }
            val newBlockId = UUID.randomUUID().toString()
            currentList[idx] = block.copy(text = before, spans = beforeSpans)
            currentList.add(
                idx + 1,
                NoteBlock(id = newBlockId, type = nextType, text = after)
            )
            _blocks.value = currentList
            _focusedBlockId.value = newBlockId
            _selections.value = _selections.value + (newBlockId to TextRange(0))
            _pendingFocusBlockId.value = newBlockId
            scheduleAutoSave()
            return
        }

        val updatedSpans = if (newText != oldText) {
            adjustSpansForEdit(
                oldText = oldText,
                newText = newText,
                oldSpans = block.spans,
                activeBold = _activeBold.value,
                activeItalic = _activeItalic.value,
                activeUnderline = _activeUnderline.value
            )
        } else {
            block.spans
        }

        if (newText != oldText) {
            currentList[idx] = block.copy(text = newText, spans = updatedSpans)
            _blocks.value = currentList
            scheduleAutoSave()
        }
        _selections.value = _selections.value + (blockId to newSelection)
    }

    fun removeOrMergeEmptyBlock(blockId: String) {
        val currentList = _blocks.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == blockId }
        if (idx <= 0) return
        val block = currentList[idx]
        if (block.type == BlockType.IMAGE) return
        if (block.type != BlockType.PARAGRAPH) {
            currentList[idx] = block.copy(type = BlockType.PARAGRAPH)
            _blocks.value = currentList
            scheduleAutoSave()
            return
        }
        val prevBlock = currentList[idx - 1]
        if (prevBlock.type == BlockType.IMAGE) {
            // Keep the writable paragraph below an image so Backspace never jumps focus above the image.
            return
        }
        if (block.text.isEmpty() && currentList.size > 1) {
            currentList.removeAt(idx)
            _blocks.value = currentList
            _focusedBlockId.value = prevBlock.id
            _selections.value = _selections.value + (prevBlock.id to TextRange(prevBlock.text.length))
            _pendingFocusBlockId.value = prevBlock.id
            scheduleAutoSave()
        }
    }

    fun toggleChecklistChecked(blockId: String) {
        val currentList = _blocks.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == blockId }
        if (idx == -1) return
        val block = currentList[idx]
        if (block.type == BlockType.IMAGE) return
        currentList[idx] = block.copy(checked = !block.checked)
        _blocks.value = currentList
        scheduleAutoSave(immediate = true)
    }

    fun toggleBlockType(targetType: BlockType) {
        if (targetType == BlockType.IMAGE) return
        val targetId = _focusedBlockId.value
            ?: _blocks.value.lastOrNull { it.type != BlockType.IMAGE }?.id
            ?: return
        val currentList = _blocks.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == targetId }
        if (idx == -1) return
        val block = currentList[idx]
        if (block.type == BlockType.IMAGE) return
        val nextType = if (block.type == targetType) BlockType.PARAGRAPH else targetType
        currentList[idx] = block.copy(type = nextType)
        _blocks.value = currentList
        scheduleAutoSave(immediate = true)
    }

    fun toggleInlineStyle(styleType: String) {
        val targetId = _focusedBlockId.value
            ?: _blocks.value.firstOrNull { it.type != BlockType.IMAGE }?.id
        val block = targetId?.let { id -> _blocks.value.firstOrNull { it.id == id && it.type != BlockType.IMAGE } }
        val selection = targetId?.let { _selections.value[it] }

        if (block != null && selection != null && !selection.collapsed) {
            val start = selection.min.coerceIn(0, block.text.length)
            val end = selection.max.coerceIn(start, block.text.length)
            if (end > start) {
                val updatedSpans = applyStyleToRange(block.spans, start, end, styleType)
                val list = _blocks.value.toMutableList()
                val idx = list.indexOfFirst { it.id == block.id }
                if (idx != -1) {
                    list[idx] = block.copy(spans = updatedSpans)
                    _blocks.value = list
                    scheduleAutoSave(immediate = true)
                }
                return
            }
        }

        when (styleType) {
            "bold" -> _activeBold.value = !_activeBold.value
            "italic" -> _activeItalic.value = !_activeItalic.value
            "underline" -> _activeUnderline.value = !_activeUnderline.value
        }
    }

    fun appendDictatedText(spoken: String) {
        val clean = spoken.trim()
        if (clean.isEmpty()) return
        val currentList = _blocks.value.toMutableList()
        val targetId = _focusedBlockId.value?.takeIf { id ->
            currentList.any { it.id == id && it.type != BlockType.IMAGE }
        } ?: currentList.lastOrNull { it.type != BlockType.IMAGE }?.id
        val idx = if (targetId != null) currentList.indexOfFirst { it.id == targetId } else -1
        if (idx == -1) {
            val newBlock = NoteBlock(type = BlockType.PARAGRAPH, text = clean)
            currentList.add(newBlock)
            _blocks.value = currentList
            _focusedBlockId.value = newBlock.id
            _selections.value = _selections.value + (newBlock.id to TextRange(clean.length))
            _pendingFocusBlockId.value = newBlock.id
            scheduleAutoSave()
            return
        }
        val block = currentList[idx]
        val separator = if (block.text.isEmpty() || block.text.endsWith(" ")) "" else " "
        val updatedText = block.text + separator + clean
        currentList[idx] = block.copy(text = updatedText)
        _blocks.value = currentList
        _selections.value = _selections.value + (block.id to TextRange(updatedText.length))
        scheduleAutoSave()
    }

    fun focusBottomWritingArea() {
        val currentList = _blocks.value.toMutableList()
        val lastBlock = currentList.lastOrNull()
        if (lastBlock == null || lastBlock.type == BlockType.IMAGE) {
            val newBlock = NoteBlock(type = BlockType.PARAGRAPH, text = "")
            currentList.add(newBlock)
            _blocks.value = currentList
            _focusedBlockId.value = newBlock.id
            _selections.value = _selections.value + (newBlock.id to TextRange(0))
            _pendingFocusBlockId.value = newBlock.id
            scheduleAutoSave()
        } else {
            _focusedBlockId.value = lastBlock.id
            _selections.value = _selections.value + (lastBlock.id to TextRange(lastBlock.text.length))
            _pendingFocusBlockId.value = lastBlock.id
        }
    }

    fun focusOrCreateBlockBelowImage(imageBlockId: String) {
        val currentList = _blocks.value.toMutableList()
        val imgIdx = currentList.indexOfFirst { it.id == imageBlockId }
        if (imgIdx == -1) {
            focusBottomWritingArea()
            return
        }
        val next = currentList.getOrNull(imgIdx + 1)
        if (next != null && next.type != BlockType.IMAGE) {
            _focusedBlockId.value = next.id
            _selections.value = _selections.value + (next.id to TextRange(next.text.length))
            _pendingFocusBlockId.value = next.id
        } else {
            val newBlock = NoteBlock(type = BlockType.PARAGRAPH, text = "")
            currentList.add(imgIdx + 1, newBlock)
            _blocks.value = currentList
            _focusedBlockId.value = newBlock.id
            _selections.value = _selections.value + (newBlock.id to TextRange(0))
            _pendingFocusBlockId.value = newBlock.id
            scheduleAutoSave()
        }
    }

    fun setDictating(active: Boolean) {
        _isDictating.value = active
    }

    private fun scheduleAutoSave(immediate: Boolean = false) {
        _saveStatus.value = SaveStatus.SAVING
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            if (!immediate) delay(300L)
            persistNow()
        }
    }

    fun flushSave() {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            persistNow()
        }
    }

    private suspend fun persistNow() {
        repo.saveNoteContent(noteId, _title.value, _blocks.value)
        _saveStatus.value = SaveStatus.SAVED
    }

    fun togglePin() {
        val current = _noteDetails.value?.note ?: return
        viewModelScope.launch { repo.updateNoteFlags(noteId, isPinned = !current.isPinned) }
    }

    fun toggleFavorite() {
        val current = _noteDetails.value?.note ?: return
        viewModelScope.launch { repo.updateNoteFlags(noteId, isFavorite = !current.isFavorite) }
    }

    fun toggleArchive() {
        val current = _noteDetails.value?.note ?: return
        viewModelScope.launch {
            val next = !current.isArchived
            repo.updateNoteFlags(
                noteId = noteId,
                isArchived = next,
                isPinned = if (next) false else current.isPinned
            )
            _snackbarMessage.tryEmit(if (next) "Note archived" else "Note unarchived")
        }
    }

    fun togglePrivate() {
        val current = _noteDetails.value?.note ?: return
        viewModelScope.launch {
            val next = !current.isPrivate
            repo.updateNoteFlags(
                noteId = noteId,
                isPrivate = next,
                isPinned = if (next) false else current.isPinned
            )
            _snackbarMessage.tryEmit(if (next) "Moved to Private Vault" else "Removed from Private Vault")
        }
    }

    fun convertQuickNoteToFull() {
        val current = _noteDetails.value?.note ?: return
        if (!current.isQuickNote) return
        viewModelScope.launch {
            repo.updateNoteFlags(noteId = noteId, isQuickNote = false)
            _snackbarMessage.tryEmit("Converted to Full Note")
        }
    }

    fun assignFolder(folderId: String?) {
        viewModelScope.launch {
            repo.updateNoteFlags(noteId, folderId = folderId, updateFolder = true)
        }
    }

    fun setReminder(triggerAtMillis: Long) {
        val noteTitle = _title.value.ifBlank { "Untitled Note" }
        viewModelScope.launch {
            repo.updateNoteFlags(noteId, reminderAt = triggerAtMillis, updateReminder = true)
            scheduler.scheduleReminder(noteId, noteTitle, triggerAtMillis)
            _snackbarMessage.tryEmit("Reminder scheduled")
        }
    }

    fun clearReminder() {
        viewModelScope.launch {
            scheduler.cancelReminder(noteId)
            repo.updateNoteFlags(noteId, reminderAt = null, updateReminder = true)
            _snackbarMessage.tryEmit("Reminder cleared")
        }
    }

    fun moveToTrash(onDone: () -> Unit) {
        viewModelScope.launch {
            autoSaveJob?.cancel()
            scheduler.cancelReminder(noteId)
            repo.moveNoteToTrash(noteId)
            onDone()
        }
    }

    fun attachImage(uri: Uri) {
        viewModelScope.launch {
            repo.addImageAttachment(noteId, uri)
                .onSuccess { entity ->
                    val currentList = _blocks.value.toMutableList()
                    val focusedIdx = _focusedBlockId.value?.let { fid ->
                        currentList.indexOfFirst { it.id == fid }
                    }?.takeIf { it >= 0 } ?: currentList.lastIndex.coerceAtLeast(0)

                    val imageBlock = NoteBlock(
                        type = BlockType.IMAGE,
                        attachmentId = entity.id
                    )

                    val belowBlock: NoteBlock
                    if (currentList.isEmpty()) {
                        belowBlock = NoteBlock(type = BlockType.PARAGRAPH, text = "")
                        currentList.add(imageBlock)
                        currentList.add(belowBlock)
                    } else {
                        val focusedBlock = currentList[focusedIdx]
                        val cursorPos = (_selections.value[focusedBlock.id]?.start ?: focusedBlock.text.length)
                            .coerceIn(0, focusedBlock.text.length)

                        if (focusedBlock.type == BlockType.PARAGRAPH && focusedBlock.text.isEmpty()) {
                            // Insert image at current empty slot and place a fresh writable paragraph right below it.
                            currentList.add(focusedIdx, imageBlock)
                            belowBlock = focusedBlock
                        } else if (focusedBlock.type != BlockType.IMAGE &&
                            cursorPos > 0 &&
                            cursorPos < focusedBlock.text.length
                        ) {
                            // Split text around cursor so content after cursor moves below the inserted image.
                            val beforeText = focusedBlock.text.substring(0, cursorPos)
                            val afterText = focusedBlock.text.substring(cursorPos)
                            val beforeSpans = focusedBlock.spans.mapNotNull { sp ->
                                val s = sp.start.coerceAtMost(beforeText.length)
                                val e = sp.end.coerceAtMost(beforeText.length)
                                if (e > s) sp.copy(start = s, end = e) else null
                            }
                            val afterSpans = focusedBlock.spans.mapNotNull { sp ->
                                val s = (sp.start - cursorPos).coerceIn(0, afterText.length)
                                val e = (sp.end - cursorPos).coerceIn(s, afterText.length)
                                if (e > s) sp.copy(start = s, end = e) else null
                            }
                            currentList[focusedIdx] = focusedBlock.copy(text = beforeText, spans = beforeSpans)
                            belowBlock = NoteBlock(
                                type = BlockType.PARAGRAPH,
                                text = afterText,
                                spans = afterSpans
                            )
                            currentList.add(focusedIdx + 1, imageBlock)
                            currentList.add(focusedIdx + 2, belowBlock)
                        } else {
                            val insertAt = focusedIdx + 1
                            currentList.add(insertAt, imageBlock)
                            val existingNext = currentList.getOrNull(insertAt + 1)
                            if (existingNext != null && existingNext.type != BlockType.IMAGE) {
                                belowBlock = existingNext
                            } else {
                                belowBlock = NoteBlock(type = BlockType.PARAGRAPH, text = "")
                                currentList.add(insertAt + 1, belowBlock)
                            }
                        }
                    }

                    _blocks.value = currentList
                    _focusedBlockId.value = belowBlock.id
                    _selections.value = _selections.value + (belowBlock.id to TextRange(0))
                    _pendingFocusBlockId.value = belowBlock.id
                    persistNow()
                    _snackbarMessage.tryEmit("Image added — tap below to keep writing")
                }
                .onFailure { _snackbarMessage.tryEmit("Image failed: ${it.message}") }
        }
    }

    fun attachFile(uri: Uri) {
        viewModelScope.launch {
            repo.addFileAttachment(noteId, uri)
                .onSuccess { _snackbarMessage.tryEmit("Attached ${it.fileName}") }
                .onFailure { _snackbarMessage.tryEmit("File attach failed: ${it.message}") }
        }
    }

    fun startAudioRecording() {
        val file = repo.prepareAudioOutputFile()
        audioRecorder.startRecording(file)
            .onSuccess {
                _isRecordingAudio.value = true
                _recordingElapsedMs.value = 0L
                recordingTimerJob?.cancel()
                recordingTimerJob = viewModelScope.launch {
                    val start = System.currentTimeMillis()
                    while (_isRecordingAudio.value) {
                        _recordingElapsedMs.value = System.currentTimeMillis() - start
                        delay(200L)
                    }
                }
            }
            .onFailure { _snackbarMessage.tryEmit("Microphone error: ${it.message}") }
    }

    fun stopAndSaveAudioRecording() {
        _isRecordingAudio.value = false
        recordingTimerJob?.cancel()
        val result = audioRecorder.stopRecording()
        if (result != null) {
            val (file, durationMs) = result
            viewModelScope.launch {
                repo.addAudioAttachment(noteId, file, durationMs)
                _snackbarMessage.tryEmit("Voice memo saved")
            }
        } else {
            _snackbarMessage.tryEmit("Recording too short")
        }
    }

    fun cancelAudioRecording() {
        _isRecordingAudio.value = false
        recordingTimerJob?.cancel()
        audioRecorder.cancelRecording()
    }

    fun togglePlayAudio(attachment: AttachmentEntity) {
        if (_playingAttachmentId.value == attachment.id) {
            stopAudioPlayback()
            return
        }
        audioPlayer.play(
            attachmentId = attachment.id,
            filePath = attachment.localPath,
            onCompletion = {
                _playingAttachmentId.value = null
                _playbackProgress.value = 0f
                playbackProgressJob?.cancel()
            },
            onError = { msg ->
                _playingAttachmentId.value = null
                _snackbarMessage.tryEmit(msg)
            }
        )
        _playingAttachmentId.value = attachment.id
        playbackProgressJob?.cancel()
        playbackProgressJob = viewModelScope.launch {
            while (_playingAttachmentId.value == attachment.id) {
                val dur = audioPlayer.getDurationMs().coerceAtLeast(1)
                val pos = audioPlayer.getCurrentPositionMs()
                _playbackProgress.value = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                delay(150L)
            }
        }
    }

    private fun stopAudioPlayback() {
        audioPlayer.stop()
        playbackProgressJob?.cancel()
        _playingAttachmentId.value = null
        _playbackProgress.value = 0f
    }

    fun deleteAttachment(attachment: AttachmentEntity) {
        if (_playingAttachmentId.value == attachment.id) stopAudioPlayback()
        viewModelScope.launch {
            if (attachment.type == AttachmentType.IMAGE.name) {
                val updated = _blocks.value.filterNot {
                    it.type == BlockType.IMAGE && it.attachmentId == attachment.id
                }.toMutableList()
                if (updated.isEmpty() || updated.last().type == BlockType.IMAGE) {
                    updated.add(NoteBlock(type = BlockType.PARAGRAPH, text = ""))
                }
                _blocks.value = updated
                if (_focusedBlockId.value == null || updated.none { it.id == _focusedBlockId.value }) {
                    val fallback = updated.lastOrNull { it.type != BlockType.IMAGE } ?: updated.last()
                    _focusedBlockId.value = fallback.id
                }
                persistNow()
            }
            repo.deleteAttachment(attachment)
            _snackbarMessage.tryEmit("Attachment removed")
        }
    }

    fun exportSingleNoteTxt(uri: Uri) {
        viewModelScope.launch {
            persistNow()
            val details = repo.getNoteByIdSync(noteId) ?: return@launch
            val content = ExportHelper.formatNoteAsText(details)
            ExportHelper.writeTextToUri(getApplication(), uri, content)
                .onSuccess { _snackbarMessage.tryEmit("Exported as TXT") }
                .onFailure { _snackbarMessage.tryEmit("Export failed: ${it.message}") }
        }
    }

    fun exportSingleNotePdf(uri: Uri) {
        viewModelScope.launch {
            persistNow()
            val details = repo.getNoteByIdSync(noteId) ?: return@launch
            ExportHelper.writeNotesPdfToUri(getApplication(), uri, listOf(details))
                .onSuccess { _snackbarMessage.tryEmit("Exported as PDF") }
                .onFailure { _snackbarMessage.tryEmit("PDF export failed: ${it.message}") }
        }
    }

    fun emitMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.cancelRecording()
        audioPlayer.stop()
    }

    private fun adjustSpansForEdit(
        oldText: String,
        newText: String,
        oldSpans: List<InlineSpan>,
        activeBold: Boolean,
        activeItalic: Boolean,
        activeUnderline: Boolean
    ): List<InlineSpan> {
        var prefix = 0
        val minLen = minOf(oldText.length, newText.length)
        while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++

        var oldSuffix = oldText.length
        var newSuffix = newText.length
        while (oldSuffix > prefix && newSuffix > prefix && oldText[oldSuffix - 1] == newText[newSuffix - 1]) {
            oldSuffix--
            newSuffix--
        }

        val removedLen = oldSuffix - prefix
        val addedLen = newSuffix - prefix
        val delta = addedLen - removedLen

        val result = mutableListOf<InlineSpan>()
        oldSpans.forEach { span ->
            val s = when {
                span.start <= prefix -> span.start
                span.start >= oldSuffix -> (span.start + delta).coerceAtLeast(prefix)
                else -> prefix
            }
            val e = when {
                span.end < prefix -> span.end
                span.end >= oldSuffix -> (span.end + delta).coerceAtLeast(prefix)
                else -> prefix
            }
            val cs = s.coerceIn(0, newText.length)
            val ce = e.coerceIn(cs, newText.length)
            if (ce > cs) result.add(span.copy(start = cs, end = ce))
        }

        if (addedLen > 0 && (activeBold || activeItalic || activeUnderline)) {
            result.add(
                InlineSpan(
                    start = prefix,
                    end = (prefix + addedLen).coerceAtMost(newText.length),
                    bold = activeBold,
                    italic = activeItalic,
                    underline = activeUnderline
                )
            )
        }
        return result
    }

    private fun applyStyleToRange(
        spans: List<InlineSpan>,
        start: Int,
        end: Int,
        styleType: String
    ): List<InlineSpan> {
        val overlapping = spans.filter { it.start < end && it.end > start }
        val alreadyStyled = when (styleType) {
            "bold" -> overlapping.any { it.bold && it.start <= start && it.end >= end }
            "italic" -> overlapping.any { it.italic && it.start <= start && it.end >= end }
            "underline" -> overlapping.any { it.underline && it.start <= start && it.end >= end }
            else -> false
        }

        val updated = spans.toMutableList()
        if (alreadyStyled) {
            val rebuilt = mutableListOf<InlineSpan>()
            updated.forEach { sp ->
                if (sp.end <= start || sp.start >= end) {
                    rebuilt.add(sp)
                } else {
                    if (sp.start < start) rebuilt.add(sp.copy(end = start))
                    val mid = sp.copy(
                        start = maxOf(sp.start, start),
                        end = minOf(sp.end, end),
                        bold = if (styleType == "bold") false else sp.bold,
                        italic = if (styleType == "italic") false else sp.italic,
                        underline = if (styleType == "underline") false else sp.underline
                    )
                    if (mid.bold || mid.italic || mid.underline) rebuilt.add(mid)
                    if (sp.end > end) rebuilt.add(sp.copy(start = end))
                }
            }
            return rebuilt
        } else {
            updated.add(
                InlineSpan(
                    start = start,
                    end = end,
                    bold = styleType == "bold",
                    italic = styleType == "italic",
                    underline = styleType == "underline"
                )
            )
            return updated
        }
    }

    class Factory(
        private val application: Application,
        private val container: AppContainer,
        private val noteId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return NoteEditorViewModel(application, container, noteId) as T
        }
    }
}
