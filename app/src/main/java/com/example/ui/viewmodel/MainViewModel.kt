package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.FolderWithCount
import com.example.data.local.NoteWithDetails
import com.example.data.model.FolderIconKey
import com.example.data.model.FontSizeOption
import com.example.data.preferences.UserSettings
import com.example.data.repository.StorageStats
import com.example.utils.ExportHelper
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class SearchFilterType(val label: String) {
    ALL("All"),
    QUICK_NOTES("Quick Notes"),
    FAVORITES("Favorites Only"),
    WITH_MEDIA("With Media"),
    WITH_REMINDERS("With Reminders")
}

enum class SearchDateFilter(val label: String) {
    ANYTIME("Anytime"),
    TODAY("Today"),
    LAST_7_DAYS("Last 7 Days"),
    LAST_30_DAYS("Last 30 Days")
}

@OptIn(FlowPreview::class)
class MainViewModel(
    application: Application,
    private val container: AppContainer
) : AndroidViewModel(application) {

    private val repo = container.repository
    private val prefs = container.preferences
    private val scheduler = container.reminderScheduler

    val settings: StateFlow<UserSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings()
    )

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _pinGateChecked = MutableStateFlow(false)
    val pinGateChecked: StateFlow<Boolean> = _pinGateChecked.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    val folders: StateFlow<List<FolderWithCount>> = repo.foldersWithCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activeNotes: StateFlow<List<NoteWithDetails>> = repo.activePublicNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val quickNotes: StateFlow<List<NoteWithDetails>> = repo.quickNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val privateNotes: StateFlow<List<NoteWithDetails>> = repo.privateNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val favoriteNotes: StateFlow<List<NoteWithDetails>> = repo.favoriteNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val archivedNotes: StateFlow<List<NoteWithDetails>> = repo.archivedNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val trashedNotes: StateFlow<List<NoteWithDetails>> = repo.trashedNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activeNotesCount: StateFlow<Int> = repo.activePublicNotesCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val quickNotesCount: StateFlow<Int> = repo.quickNotesCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val privateNotesCount: StateFlow<Int> = repo.privateNotesCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val favoriteCount: StateFlow<Int> = repo.favoriteCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val archiveCount: StateFlow<Int> = repo.archiveCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val trashCount: StateFlow<Int> = repo.trashCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    private val _selectedHomeFolderId = MutableStateFlow<String?>(null)
    val selectedHomeFolderId: StateFlow<String?> = _selectedHomeFolderId.asStateFlow()

    // Search State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilterType.ALL)
    val searchFilter: StateFlow<SearchFilterType> = _searchFilter.asStateFlow()

    private val _searchDateFilter = MutableStateFlow(SearchDateFilter.ANYTIME)
    val searchDateFilter: StateFlow<SearchDateFilter> = _searchDateFilter.asStateFlow()

    private val _searchFolderId = MutableStateFlow<String?>(null)
    val searchFolderId: StateFlow<String?> = _searchFolderId.asStateFlow()

    val searchResults: StateFlow<List<NoteWithDetails>> = combine(
        repo.allNonTrashedNotes,
        _searchQuery.debounce(200),
        _searchFilter,
        _searchDateFilter,
        _searchFolderId,
        _isVaultUnlocked
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val notes = args[0] as List<NoteWithDetails>
        val query = args[1] as String
        val filterType = args[2] as SearchFilterType
        val dateFilter = args[3] as SearchDateFilter
        val folderFilterId = args[4] as String?
        val vaultUnlocked = args[5] as Boolean

        val q = query.trim().lowercase()
        val now = System.currentTimeMillis()
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        notes.filter { item ->
            val note = item.note
            val allowedVisibility = !note.isPrivate || vaultUnlocked
            val matchesQuery = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.plainText.lowercase().contains(q) ||
                (item.folder?.name?.lowercase()?.contains(q) == true)

            val matchesFilter = when (filterType) {
                SearchFilterType.ALL -> true
                SearchFilterType.QUICK_NOTES -> note.isQuickNote
                SearchFilterType.FAVORITES -> note.isFavorite
                SearchFilterType.WITH_MEDIA -> item.attachments.isNotEmpty()
                SearchFilterType.WITH_REMINDERS -> note.reminderAt != null
            }

            val matchesFolder = folderFilterId == null || note.folderId == folderFilterId

            val matchesDate = when (dateFilter) {
                SearchDateFilter.ANYTIME -> true
                SearchDateFilter.TODAY -> note.updatedAt >= startOfToday
                SearchDateFilter.LAST_7_DAYS -> note.updatedAt >= now - 7L * 24 * 60 * 60 * 1000
                SearchDateFilter.LAST_30_DAYS -> note.updatedAt >= now - 30L * 24 * 60 * 60 * 1000
            }

            allowedVisibility && matchesQuery && matchesFilter && matchesFolder && matchesDate
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _storageStats = MutableStateFlow<StorageStats?>(null)
    val storageStats: StateFlow<StorageStats?> = _storageStats.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            val snapshot = prefs.settingsFlow.first()
            _isLocked.value = snapshot.isPinEnabled
            _pinGateChecked.value = true
            refreshStorageStats()
        }
    }

    fun emitMessage(message: String) {
        _snackbarMessage.tryEmit(message)
    }

    fun unlock() {
        _isLocked.value = false
    }

    fun lockNow() {
        if (settings.value.isPinEnabled) {
            _isLocked.value = true
        }
        _isVaultUnlocked.value = false
        _isAdminUnlocked.value = false
    }

    fun unlockVault() {
        _isVaultUnlocked.value = true
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
    }

    fun unlockAdmin() {
        _isAdminUnlocked.value = true
    }

    fun lockAdmin() {
        _isAdminUnlocked.value = false
    }

    suspend fun verifyPin(pin: String): Boolean = prefs.verifyPin(pin)

    suspend fun setPin(pin: String) {
        prefs.setPin(pin)
        emitMessage("App-wide 4-digit PIN enabled")
    }

    suspend fun disablePin() {
        prefs.disablePin()
        _isLocked.value = false
        emitMessage("App-wide PIN disabled")
    }

    suspend fun verifyVaultPin(pin: String): Boolean = prefs.verifyVaultPin(pin)

    suspend fun verifyVaultRecoveryAnswer(answer: String): Boolean =
        prefs.verifyVaultRecoveryAnswer(answer)

    suspend fun setVaultPin(pin: String, question: String? = null, answer: String? = null) {
        prefs.setVaultPin(pin, question, answer)
        emitMessage("Private Vault PIN saved")
    }

    suspend fun verifyAdminAccessCode(code: String): Boolean =
        prefs.verifyAdminAccessCode(code)

    suspend fun setAdminAccessCode(code: String) {
        prefs.setAdminAccessCode(code)
        _isAdminUnlocked.value = true
        emitMessage("Admin access code saved")
    }

    suspend fun disableAdminAccessCode() {
        prefs.disableAdminAccessCode()
        _isAdminUnlocked.value = true
        emitMessage("Admin access code removed")
    }

    fun selectHomeFolder(folderId: String?) {
        _selectedHomeFolderId.value = if (_selectedHomeFolderId.value == folderId) null else folderId
    }

    fun toggleHomeLayout() {
        viewModelScope.launch {
            prefs.setHomeGrid(!settings.value.isHomeGrid)
        }
    }

    fun setLightTheme(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setLightTheme(enabled)
        }
    }

    fun setFontSize(option: FontSizeOption) {
        viewModelScope.launch {
            prefs.setFontSize(option)
        }
    }

    suspend fun createNoteAndGetId(
        folderId: String? = null,
        isQuickNote: Boolean = false,
        isPrivate: Boolean = false
    ): String {
        return repo.createNewNote(folderId = folderId, isQuickNote = isQuickNote, isPrivate = isPrivate)
    }

    fun createQuickNote(rawText: String, asChecklist: Boolean, customTitle: String? = null) {
        if (rawText.trim().isEmpty()) return
        viewModelScope.launch {
            repo.createQuickNoteFromText(rawText, asChecklist, customTitle)
            refreshStorageStats()
            emitMessage("Quick Note saved")
        }
    }

    fun togglePin(item: NoteWithDetails) {
        viewModelScope.launch {
            val next = !item.note.isPinned
            repo.updateNoteFlags(item.note.id, isPinned = next)
            emitMessage(if (next) "Pinned" else "Unpinned")
        }
    }

    fun toggleFavorite(item: NoteWithDetails) {
        viewModelScope.launch {
            val next = !item.note.isFavorite
            repo.updateNoteFlags(item.note.id, isFavorite = next)
            emitMessage(if (next) "Added to Favorites" else "Removed from Favorites")
        }
    }

    fun toggleArchive(item: NoteWithDetails) {
        viewModelScope.launch {
            val next = !item.note.isArchived
            repo.updateNoteFlags(
                noteId = item.note.id,
                isArchived = next,
                isPinned = if (next) false else item.note.isPinned
            )
            emitMessage(if (next) "Moved to Archive" else "Restored from Archive")
        }
    }

    fun togglePrivate(item: NoteWithDetails) {
        viewModelScope.launch {
            val next = !item.note.isPrivate
            repo.updateNoteFlags(
                noteId = item.note.id,
                isPrivate = next,
                isPinned = if (next) false else item.note.isPinned
            )
            refreshStorageStats()
            emitMessage(if (next) "Moved to Private Vault" else "Unlocked to public notes")
        }
    }

    fun moveNoteToFolder(noteId: String, folderId: String?) {
        viewModelScope.launch {
            repo.updateNoteFlags(noteId = noteId, folderId = folderId, updateFolder = true)
            emitMessage(if (folderId == null) "Removed from folder" else "Moved to folder")
        }
    }

    fun moveNoteToTrash(noteId: String) {
        viewModelScope.launch {
            scheduler.cancelReminder(noteId)
            repo.moveNoteToTrash(noteId)
            refreshStorageStats()
            emitMessage("Moved to Trash")
        }
    }

    fun restoreNoteFromTrash(noteId: String) {
        viewModelScope.launch {
            repo.restoreNoteFromTrash(noteId)
            refreshStorageStats()
            emitMessage("Note restored")
        }
    }

    fun permanentlyDeleteNote(noteId: String) {
        viewModelScope.launch {
            scheduler.cancelReminder(noteId)
            repo.permanentlyDeleteNote(noteId)
            refreshStorageStats()
            emitMessage("Note permanently deleted")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repo.emptyTrash()
            refreshStorageStats()
            emitMessage("Trash emptied")
        }
    }

    fun createFolder(name: String, colorHex: String, iconKey: FolderIconKey) {
        viewModelScope.launch {
            repo.createFolder(name, colorHex, iconKey)
            refreshStorageStats()
            emitMessage("Folder \"$name\" created")
        }
    }

    fun updateFolder(folderId: String, name: String, colorHex: String, iconKey: FolderIconKey) {
        viewModelScope.launch {
            repo.updateFolder(folderId, name, colorHex, iconKey)
            emitMessage("Folder updated")
        }
    }

    fun deleteFolder(folderId: String, moveNotesToTrash: Boolean) {
        viewModelScope.launch {
            if (_selectedHomeFolderId.value == folderId) _selectedHomeFolderId.value = null
            if (_searchFolderId.value == folderId) _searchFolderId.value = null
            repo.deleteFolder(folderId, moveNotesToTrash)
            refreshStorageStats()
            emitMessage("Folder deleted")
        }
    }

    fun observeFolderNotes(folderId: String) = repo.observePublicNotesByFolder(folderId)

    // Search actions
    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun commitSearchToHistory(q: String) {
        viewModelScope.launch {
            prefs.addRecentSearch(q)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            prefs.clearRecentSearches()
        }
    }

    fun setSearchFilter(filter: SearchFilterType) {
        _searchFilter.value = filter
    }

    fun setSearchDateFilter(filter: SearchDateFilter) {
        _searchDateFilter.value = filter
    }

    fun setSearchFolderFilter(folderId: String?) {
        _searchFolderId.value = if (_searchFolderId.value == folderId) null else folderId
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = repo.getStorageStats()
        }
    }

    fun clearAllAppData() {
        viewModelScope.launch {
            activeNotes.value.forEach { scheduler.cancelReminder(it.note.id) }
            archivedNotes.value.forEach { scheduler.cancelReminder(it.note.id) }
            privateNotes.value.forEach { scheduler.cancelReminder(it.note.id) }
            _selectedHomeFolderId.value = null
            _searchFolderId.value = null
            _searchQuery.value = ""
            repo.clearAllAppData()
            refreshStorageStats()
            emitMessage("All notes, folders, and attachments cleared")
        }
    }

    fun exportFullBackup(uri: Uri) {
        viewModelScope.launch {
            val json = repo.exportFullBackupJson()
            ExportHelper.writeTextToUri(getApplication(), uri, json)
                .onSuccess { emitMessage("Full JSON backup saved") }
                .onFailure { emitMessage("Backup failed: ${it.message}") }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader().readText()
                } ?: error("Cannot read selected backup file")
            }.onSuccess { rawJson ->
                repo.restoreBackupJson(rawJson)
                    .onSuccess { (notesCount, foldersCount) ->
                        refreshStorageStats()
                        emitMessage("Restored $notesCount notes & $foldersCount folders")
                    }
                    .onFailure { emitMessage("Invalid backup: ${it.message}") }
            }.onFailure {
                emitMessage("Could not open file: ${it.message}")
            }
        }
    }

    fun exportBulkTxt(uri: Uri) {
        viewModelScope.launch {
            val notes = repo.getAllPublicNotesForExport()
            val text = ExportHelper.formatBulkNotesAsText(notes)
            ExportHelper.writeTextToUri(getApplication(), uri, text)
                .onSuccess { emitMessage("Exported ${notes.size} public notes as TXT") }
                .onFailure { emitMessage("TXT export failed: ${it.message}") }
        }
    }

    fun exportBulkPdf(uri: Uri) {
        viewModelScope.launch {
            val notes = repo.getAllPublicNotesForExport()
            ExportHelper.writeNotesPdfToUri(getApplication(), uri, notes)
                .onSuccess { emitMessage("Exported ${notes.size} public notes as PDF") }
                .onFailure { emitMessage("PDF export failed: ${it.message}") }
        }
    }

    class Factory(
        private val application: Application,
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(application, container) as T
        }
    }
}
