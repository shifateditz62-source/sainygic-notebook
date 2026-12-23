package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.local.AttachmentDao
import com.example.data.local.AttachmentEntity
import com.example.data.local.AttachmentType
import com.example.data.local.FolderDao
import com.example.data.local.FolderEntity
import com.example.data.local.FolderWithCount
import com.example.data.local.NoteDao
import com.example.data.local.NoteEntity
import com.example.data.local.NoteWithDetails
import com.example.data.local.SainygicDatabase
import com.example.data.model.BlockType
import com.example.data.model.FolderIconKey
import com.example.data.model.FontSizeOption
import com.example.data.model.NoteBlock
import com.example.data.model.RichContentSerializer
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class StorageStats(
    val totalBytes: Long,
    val publicNotesCount: Int,
    val quickNotesCount: Int,
    val privateNotesCount: Int,
    val favoriteNotesCount: Int,
    val archivedNotesCount: Int,
    val folderCount: Int,
    val trashCount: Int,
    val attachmentCount: Int
)

class NotebookRepository(
    private val context: Context,
    private val database: SainygicDatabase,
    private val preferences: UserPreferencesRepository
) {
    private val noteDao: NoteDao = database.noteDao()
    private val folderDao: FolderDao = database.folderDao()
    private val attachmentDao: AttachmentDao = database.attachmentDao()

    private val attachmentsRootDir: File
        get() = File(context.filesDir, "attachments").apply { mkdirs() }

    val foldersWithCount: Flow<List<FolderWithCount>> = folderDao.observeFoldersWithCount()
    val activePublicNotes: Flow<List<NoteWithDetails>> = noteDao.observeActivePublicNotes()
    val quickNotes: Flow<List<NoteWithDetails>> = noteDao.observeQuickNotes()
    val privateNotes: Flow<List<NoteWithDetails>> = noteDao.observePrivateNotes()
    val favoriteNotes: Flow<List<NoteWithDetails>> = noteDao.observeFavoriteNotes()
    val archivedNotes: Flow<List<NoteWithDetails>> = noteDao.observeArchivedNotes()
    val trashedNotes: Flow<List<NoteWithDetails>> = noteDao.observeTrashedNotes()
    val allNonTrashedNotes: Flow<List<NoteWithDetails>> = noteDao.observeAllNonTrashedNotes()
    val activePublicNotesCount: Flow<Int> = noteDao.observeActivePublicNotesCount()
    val quickNotesCount: Flow<Int> = noteDao.observeQuickNotesCount()
    val privateNotesCount: Flow<Int> = noteDao.observePrivateNotesCount()
    val favoriteCount: Flow<Int> = noteDao.observeFavoriteCount()
    val archiveCount: Flow<Int> = noteDao.observeArchiveCount()
    val trashCount: Flow<Int> = noteDao.observeTrashCount()

    fun observePublicNotesByFolder(folderId: String): Flow<List<NoteWithDetails>> =
        noteDao.observePublicNotesByFolder(folderId)

    fun observeNoteById(noteId: String): Flow<NoteWithDetails?> =
        noteDao.observeNoteById(noteId)

    suspend fun getNoteByIdSync(noteId: String): NoteWithDetails? =
        noteDao.getNoteByIdSync(noteId)

    suspend fun seedInitialDataIfNeeded() {
        val settings = preferences.getSnapshot()
        if (settings.hasSeeded) return
        val noteCount = noteDao.getTotalNotesCountSync()
        val folderCount = folderDao.getFolderCountSync()
        if (noteCount == 0 && folderCount == 0) {
            val now = System.currentTimeMillis()
            val personalId = UUID.randomUUID().toString()
            val workId = UUID.randomUUID().toString()
            val ideasId = UUID.randomUUID().toString()

            folderDao.insertFolder(
                FolderEntity(
                    id = personalId,
                    name = "Personal",
                    colorHex = "#7C3AED",
                    iconKey = FolderIconKey.PERSONAL.key,
                    createdAt = now,
                    sortOrder = 0
                )
            )
            folderDao.insertFolder(
                FolderEntity(
                    id = workId,
                    name = "Work",
                    colorHex = "#0EA5E9",
                    iconKey = FolderIconKey.WORK.key,
                    createdAt = now + 1,
                    sortOrder = 1
                )
            )
            folderDao.insertFolder(
                FolderEntity(
                    id = ideasId,
                    name = "Ideas",
                    colorHex = "#10B981",
                    iconKey = FolderIconKey.IDEAS.key,
                    createdAt = now + 2,
                    sortOrder = 2
                )
            )
        }
        preferences.markSeeded()
    }

    suspend fun createNewNote(
        folderId: String? = null,
        isQuickNote: Boolean = false,
        isPrivate: Boolean = false
    ): String {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val initialBlocks = listOf(NoteBlock(type = BlockType.PARAGRAPH, text = ""))
        val entity = NoteEntity(
            id = id,
            title = "",
            contentBlocksJson = RichContentSerializer.toJson(initialBlocks),
            plainText = "",
            folderId = if (isPrivate) null else folderId,
            isQuickNote = isQuickNote,
            isPrivate = isPrivate,
            createdAt = now,
            updatedAt = now
        )
        noteDao.insertNote(entity)
        return id
    }

    suspend fun createQuickNoteFromText(
        rawText: String,
        asChecklist: Boolean,
        customTitle: String? = null
    ): String {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val lines = rawText.trim().lines().filter { it.isNotBlank() }
        val blocks = if (lines.isEmpty()) {
            listOf(NoteBlock(type = if (asChecklist) BlockType.CHECKLIST else BlockType.PARAGRAPH, text = rawText.trim()))
        } else {
            lines.map { line ->
                NoteBlock(
                    type = if (asChecklist) BlockType.CHECKLIST else BlockType.PARAGRAPH,
                    text = line.trim()
                )
            }
        }
        val stamp = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(now))
        val derivedTitle = customTitle?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Quick Note • $stamp"

        val entity = NoteEntity(
            id = id,
            title = derivedTitle,
            contentBlocksJson = RichContentSerializer.toJson(blocks),
            plainText = RichContentSerializer.toPlainText(blocks),
            isQuickNote = true,
            createdAt = now,
            updatedAt = now
        )
        noteDao.insertNote(entity)
        return id
    }

    suspend fun saveNoteContent(
        noteId: String,
        title: String,
        blocks: List<NoteBlock>
    ) {
        val existing = noteDao.getNoteByIdSync(noteId)?.note ?: return
        val updated = existing.copy(
            title = title,
            contentBlocksJson = RichContentSerializer.toJson(blocks),
            plainText = RichContentSerializer.toPlainText(blocks),
            updatedAt = System.currentTimeMillis()
        )
        noteDao.updateNote(updated)
    }

    suspend fun updateNoteFlags(
        noteId: String,
        isPinned: Boolean? = null,
        isFavorite: Boolean? = null,
        isArchived: Boolean? = null,
        isPrivate: Boolean? = null,
        isQuickNote: Boolean? = null,
        folderId: String? = null,
        updateFolder: Boolean = false,
        reminderAt: Long? = null,
        updateReminder: Boolean = false
    ) {
        val existing = noteDao.getNoteByIdSync(noteId)?.note ?: return
        val nextPrivate = isPrivate ?: existing.isPrivate
        val updated = existing.copy(
            isPinned = isPinned ?: existing.isPinned,
            isFavorite = isFavorite ?: existing.isFavorite,
            isArchived = if (nextPrivate) false else (isArchived ?: existing.isArchived),
            isPrivate = nextPrivate,
            isQuickNote = isQuickNote ?: existing.isQuickNote,
            folderId = if (nextPrivate) null else if (updateFolder) folderId else existing.folderId,
            reminderAt = if (updateReminder) reminderAt else existing.reminderAt,
            updatedAt = System.currentTimeMillis()
        )
        noteDao.updateNote(updated)
    }

    suspend fun moveNoteToTrash(noteId: String) {
        val existing = noteDao.getNoteByIdSync(noteId)?.note ?: return
        val now = System.currentTimeMillis()
        noteDao.updateNote(
            existing.copy(
                isTrashed = true,
                trashedAt = now,
                isPinned = false,
                reminderAt = null,
                updatedAt = now
            )
        )
    }

    suspend fun restoreNoteFromTrash(noteId: String) {
        val existing = noteDao.getNoteByIdSync(noteId)?.note ?: return
        noteDao.updateNote(
            existing.copy(
                isTrashed = false,
                trashedAt = null,
                isArchived = false,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun permanentlyDeleteNote(noteId: String) {
        val attachments = attachmentDao.getAttachmentsForNoteSync(noteId)
        attachments.forEach { attachment ->
            runCatching { File(attachment.localPath).delete() }
        }
        attachmentDao.deleteAttachmentsForNote(noteId)
        noteDao.deleteNoteById(noteId)
    }

    suspend fun emptyTrash() {
        val trashedIds = noteDao.getTrashedNoteIds()
        trashedIds.forEach { id ->
            val attachments = attachmentDao.getAttachmentsForNoteSync(id)
            attachments.forEach { runCatching { File(it.localPath).delete() } }
            attachmentDao.deleteAttachmentsForNote(id)
        }
        noteDao.emptyTrash()
    }

    suspend fun createFolder(name: String, colorHex: String, iconKey: FolderIconKey): FolderEntity {
        val existingCount = folderDao.getFolderCountSync()
        val folder = FolderEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            colorHex = colorHex,
            iconKey = iconKey.key,
            createdAt = System.currentTimeMillis(),
            sortOrder = existingCount
        )
        folderDao.insertFolder(folder)
        return folder
    }

    suspend fun updateFolder(folderId: String, name: String, colorHex: String, iconKey: FolderIconKey) {
        val existing = folderDao.getFolderById(folderId) ?: return
        folderDao.updateFolder(
            existing.copy(
                name = name.trim(),
                colorHex = colorHex,
                iconKey = iconKey.key
            )
        )
    }

    suspend fun deleteFolder(folderId: String, moveNotesToTrash: Boolean) {
        val now = System.currentTimeMillis()
        if (moveNotesToTrash) {
            noteDao.trashPublicNotesInFolder(folderId, now)
        } else {
            noteDao.unassignFolder(folderId, now)
        }
        folderDao.deleteFolderById(folderId)
    }

    suspend fun addImageAttachment(noteId: String, sourceUri: Uri): Result<AttachmentEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val imagesDir = File(attachmentsRootDir, "images").apply { mkdirs() }
                val id = UUID.randomUUID().toString()
                val destFile = File(imagesDir, "$id.jpg")

                val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                    ?: error("Unable to read selected image")
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    ?: error("Unsupported image format")

                val maxDim = 1600
                val scaled = if (decoded.width > maxDim || decoded.height > maxDim) {
                    val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * ratio).toInt().coerceAtLeast(1),
                        (decoded.height * ratio).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    decoded
                }

                FileOutputStream(destFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 84, out)
                }
                if (scaled !== decoded) decoded.recycle()
                scaled.recycle()

                val entity = AttachmentEntity(
                    id = id,
                    noteId = noteId,
                    type = AttachmentType.IMAGE.name,
                    fileName = queryFileName(sourceUri) ?: "image_$id.jpg",
                    mimeType = "image/jpeg",
                    localPath = destFile.absolutePath,
                    sizeBytes = destFile.length(),
                    createdAt = System.currentTimeMillis()
                )
                attachmentDao.insertAttachment(entity)
                touchNoteUpdated(noteId)
                entity
            }
        }

    suspend fun addFileAttachment(noteId: String, sourceUri: Uri): Result<AttachmentEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val filesDir = File(attachmentsRootDir, "files").apply { mkdirs() }
                val id = UUID.randomUUID().toString()
                val originalName = queryFileName(sourceUri) ?: "document_$id"
                val sanitized = originalName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val destFile = File(filesDir, "${id}_$sanitized")
                val mime = context.contentResolver.getType(sourceUri) ?: "application/octet-stream"

                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Unable to read selected file")

                val entity = AttachmentEntity(
                    id = id,
                    noteId = noteId,
                    type = AttachmentType.FILE.name,
                    fileName = originalName,
                    mimeType = mime,
                    localPath = destFile.absolutePath,
                    sizeBytes = destFile.length(),
                    createdAt = System.currentTimeMillis()
                )
                attachmentDao.insertAttachment(entity)
                touchNoteUpdated(noteId)
                entity
            }
        }

    fun prepareAudioOutputFile(): File {
        val audioDir = File(attachmentsRootDir, "audio").apply { mkdirs() }
        return File(audioDir, "${UUID.randomUUID()}.m4a")
    }

    suspend fun addAudioAttachment(noteId: String, audioFile: File, durationMs: Long): AttachmentEntity {
        val id = audioFile.nameWithoutExtension
        val entity = AttachmentEntity(
            id = id,
            noteId = noteId,
            type = AttachmentType.AUDIO.name,
            fileName = "Voice Memo.m4a",
            mimeType = "audio/mp4",
            localPath = audioFile.absolutePath,
            sizeBytes = audioFile.length(),
            durationMs = durationMs,
            createdAt = System.currentTimeMillis()
        )
        attachmentDao.insertAttachment(entity)
        touchNoteUpdated(noteId)
        return entity
    }

    suspend fun deleteAttachment(attachment: AttachmentEntity) {
        withContext(Dispatchers.IO) {
            runCatching { File(attachment.localPath).delete() }
        }
        attachmentDao.deleteAttachmentById(attachment.id)
        touchNoteUpdated(attachment.noteId)
    }

    private suspend fun touchNoteUpdated(noteId: String) {
        val note = noteDao.getNoteByIdSync(noteId)?.note ?: return
        noteDao.updateNote(note.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun getStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val dbFile = context.getDatabasePath(SainygicDatabase.DB_NAME)
        val dbSize = if (dbFile.exists()) dbFile.length() else 0L
        val attachmentsSize = attachmentsRootDir.walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length() }
        val allNotes = noteDao.getAllNotesSync()
        val folders = folderDao.getAllFoldersSync()
        val attachments = attachmentDao.getAllAttachmentsSync()
        StorageStats(
            totalBytes = dbSize + attachmentsSize,
            publicNotesCount = allNotes.count { !it.isTrashed && !it.isArchived && !it.isPrivate },
            quickNotesCount = allNotes.count { !it.isTrashed && !it.isArchived && !it.isPrivate && it.isQuickNote },
            privateNotesCount = allNotes.count { !it.isTrashed && it.isPrivate },
            favoriteNotesCount = allNotes.count { !it.isTrashed && !it.isPrivate && it.isFavorite },
            archivedNotesCount = allNotes.count { !it.isTrashed && !it.isPrivate && it.isArchived },
            folderCount = folders.size,
            trashCount = allNotes.count { it.isTrashed },
            attachmentCount = attachments.size
        )
    }

    suspend fun clearAllAppData() = withContext(Dispatchers.IO) {
        attachmentsRootDir.listFiles()?.forEach { it.deleteRecursively() }
        attachmentDao.clearAll()
        noteDao.clearAll()
        folderDao.clearAll()
        preferences.clearRecentSearches()
    }

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val folders = folderDao.getAllFoldersSync()
        val notes = noteDao.getAllNotesSync()
        val attachments = attachmentDao.getAllAttachmentsSync()
        val settings = preferences.getSnapshot()

        val root = JSONObject()
        root.put("schemaVersion", 2)
        root.put("app", "Sainygic Notebook")
        root.put("exportedAt", System.currentTimeMillis())

        val settingsObj = JSONObject().apply {
            put("isLightTheme", settings.isLightTheme)
            put("fontSizeOption", settings.fontSizeOption.name)
            put("isHomeGrid", settings.isHomeGrid)
        }
        root.put("settings", settingsObj)

        val foldersArr = JSONArray()
        folders.forEach { f ->
            foldersArr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("colorHex", f.colorHex)
                    put("iconKey", f.iconKey)
                    put("createdAt", f.createdAt)
                    put("sortOrder", f.sortOrder)
                }
            )
        }
        root.put("folders", foldersArr)

        val notesArr = JSONArray()
        notes.forEach { n ->
            notesArr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("contentBlocksJson", n.contentBlocksJson)
                    put("plainText", n.plainText)
                    put("folderId", n.folderId ?: JSONObject.NULL)
                    put("isPinned", n.isPinned)
                    put("isFavorite", n.isFavorite)
                    put("isArchived", n.isArchived)
                    put("isTrashed", n.isTrashed)
                    put("isQuickNote", n.isQuickNote)
                    put("isPrivate", n.isPrivate)
                    put("trashedAt", n.trashedAt ?: JSONObject.NULL)
                    put("reminderAt", n.reminderAt ?: JSONObject.NULL)
                    put("createdAt", n.createdAt)
                    put("updatedAt", n.updatedAt)
                }
            )
        }
        root.put("notes", notesArr)

        val attArr = JSONArray()
        attachments.forEach { a ->
            val file = File(a.localPath)
            val base64Data = if (file.exists() && file.length() <= 15 * 1024 * 1024) {
                Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
            } else {
                ""
            }
            attArr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("noteId", a.noteId)
                    put("type", a.type)
                    put("fileName", a.fileName)
                    put("mimeType", a.mimeType)
                    put("sizeBytes", a.sizeBytes)
                    put("durationMs", a.durationMs)
                    put("createdAt", a.createdAt)
                    put("dataBase64", base64Data)
                }
            )
        }
        root.put("attachments", attArr)

        root.toString(2)
    }

    suspend fun restoreBackupJson(jsonString: String): Result<Pair<Int, Int>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = JSONObject(jsonString)
                val appName = root.optString("app")
                if (appName != "Sainygic Notebook" && !root.has("notes")) {
                    error("Invalid Sainygic Notebook backup file")
                }

                val foldersArr = root.optJSONArray("folders") ?: JSONArray()
                val notesArr = root.optJSONArray("notes") ?: JSONArray()
                val attArr = root.optJSONArray("attachments") ?: JSONArray()

                for (i in 0 until foldersArr.length()) {
                    val fObj = foldersArr.getJSONObject(i)
                    folderDao.insertFolder(
                        FolderEntity(
                            id = fObj.getString("id"),
                            name = fObj.getString("name"),
                            colorHex = fObj.optString("colorHex", "#7C3AED"),
                            iconKey = fObj.optString("iconKey", "personal"),
                            createdAt = fObj.optLong("createdAt", System.currentTimeMillis()),
                            sortOrder = fObj.optInt("sortOrder", i)
                        )
                    )
                }

                for (i in 0 until notesArr.length()) {
                    val nObj = notesArr.getJSONObject(i)
                    val blocksJson = nObj.optString("contentBlocksJson", "[]")
                    val blocks = RichContentSerializer.fromJson(blocksJson)
                    val folderId = if (nObj.isNull("folderId")) null else nObj.optString("folderId")
                    val trashedAt = if (nObj.isNull("trashedAt")) null else nObj.optLong("trashedAt")
                    val reminderAt = if (nObj.isNull("reminderAt")) null else nObj.optLong("reminderAt")
                    noteDao.insertNote(
                        NoteEntity(
                            id = nObj.getString("id"),
                            title = nObj.optString("title", ""),
                            contentBlocksJson = blocksJson,
                            plainText = nObj.optString("plainText", RichContentSerializer.toPlainText(blocks)),
                            folderId = folderId,
                            isPinned = nObj.optBoolean("isPinned", false),
                            isFavorite = nObj.optBoolean("isFavorite", false),
                            isArchived = nObj.optBoolean("isArchived", false),
                            isTrashed = nObj.optBoolean("isTrashed", false),
                            isQuickNote = nObj.optBoolean("isQuickNote", false),
                            isPrivate = nObj.optBoolean("isPrivate", false),
                            trashedAt = trashedAt,
                            reminderAt = reminderAt,
                            createdAt = nObj.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = nObj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }

                for (i in 0 until attArr.length()) {
                    val aObj = attArr.getJSONObject(i)
                    val id = aObj.getString("id")
                    val type = aObj.optString("type", AttachmentType.FILE.name)
                    val fileName = aObj.optString("fileName", "attachment")
                    val base64Data = aObj.optString("dataBase64", "")
                    val subDirName = when (type) {
                        AttachmentType.IMAGE.name -> "images"
                        AttachmentType.AUDIO.name -> "audio"
                        else -> "files"
                    }
                    val subDir = File(attachmentsRootDir, subDirName).apply { mkdirs() }
                    val ext = when (type) {
                        AttachmentType.IMAGE.name -> ".jpg"
                        AttachmentType.AUDIO.name -> ".m4a"
                        else -> "_${fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")}"
                    }
                    val destFile = File(subDir, "$id$ext")
                    if (base64Data.isNotEmpty()) {
                        val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                        FileOutputStream(destFile).use { it.write(bytes) }
                    }
                    if (destFile.exists()) {
                        attachmentDao.insertAttachment(
                            AttachmentEntity(
                                id = id,
                                noteId = aObj.getString("noteId"),
                                type = type,
                                fileName = fileName,
                                mimeType = aObj.optString("mimeType", "application/octet-stream"),
                                localPath = destFile.absolutePath,
                                sizeBytes = destFile.length(),
                                durationMs = aObj.optLong("durationMs", 0L),
                                createdAt = aObj.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }

                root.optJSONObject("settings")?.let { sObj ->
                    if (sObj.has("isLightTheme")) {
                        preferences.setLightTheme(sObj.optBoolean("isLightTheme", false))
                    }
                    if (sObj.has("fontSizeOption")) {
                        val option = runCatching {
                            FontSizeOption.valueOf(sObj.optString("fontSizeOption"))
                        }.getOrDefault(FontSizeOption.MEDIUM)
                        preferences.setFontSize(option)
                    }
                    if (sObj.has("isHomeGrid")) {
                        preferences.setHomeGrid(sObj.optBoolean("isHomeGrid", false))
                    }
                }

                preferences.markSeeded()
                Pair(notesArr.length(), foldersArr.length())
            }
        }

    suspend fun getAllPublicNotesForExport(): List<NoteWithDetails> = withContext(Dispatchers.IO) {
        noteDao.getAllNotesSync()
            .filter { !it.isTrashed && !it.isPrivate }
            .mapNotNull { noteDao.getNoteByIdSync(it.id) }
    }

    private fun queryFileName(uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx != -1 && cursor.moveToFirst()) cursor.getString(nameIdx) else null
        }
    }
}
