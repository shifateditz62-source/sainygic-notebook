package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query(
        """
        SELECT f.*, COUNT(CASE WHEN n.isTrashed = 0 AND n.isArchived = 0 AND n.isPrivate = 0 THEN n.id END) AS noteCount
        FROM folders f
        LEFT JOIN notes n ON f.id = n.folderId
        GROUP BY f.id
        ORDER BY f.sortOrder ASC, f.createdAt ASC
        """
    )
    fun observeFoldersWithCount(): Flow<List<FolderWithCount>>

    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllFoldersSync(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :id LIMIT 1")
    suspend fun getFolderById(id: String): FolderEntity?

    @Query("SELECT COUNT(*) FROM folders")
    suspend fun getFolderCountSync(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity)

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolderById(id: String)

    @Query("DELETE FROM folders")
    suspend fun clearAll()
}

@Dao
interface NoteDao {
    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isTrashed = 0 AND isArchived = 0 AND isPrivate = 0
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observeActivePublicNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE folderId = :folderId AND isTrashed = 0 AND isArchived = 0 AND isPrivate = 0
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observePublicNotesByFolder(folderId: String): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isQuickNote = 1 AND isTrashed = 0 AND isArchived = 0 AND isPrivate = 0
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observeQuickNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isPrivate = 1 AND isTrashed = 0
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observePrivateNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isFavorite = 1 AND isTrashed = 0 AND isPrivate = 0
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observeFavoriteNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isArchived = 1 AND isTrashed = 0 AND isPrivate = 0
        ORDER BY updatedAt DESC
        """
    )
    fun observeArchivedNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isTrashed = 1
        ORDER BY trashedAt DESC, updatedAt DESC
        """
    )
    fun observeTrashedNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isTrashed = 0
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observeAllNonTrashedNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    fun observeNoteById(noteId: String): Flow<NoteWithDetails?>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getNoteByIdSync(noteId: String): NoteWithDetails?

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    suspend fun getAllNotesSync(): List<NoteEntity>

    @Query("SELECT COUNT(*) FROM notes")
    suspend fun getTotalNotesCountSync(): Int

    @Query("SELECT COUNT(*) FROM notes WHERE isTrashed = 0 AND isArchived = 0 AND isPrivate = 0")
    fun observeActivePublicNotesCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notes WHERE isQuickNote = 1 AND isTrashed = 0 AND isArchived = 0 AND isPrivate = 0")
    fun observeQuickNotesCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notes WHERE isPrivate = 1 AND isTrashed = 0")
    fun observePrivateNotesCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notes WHERE isFavorite = 1 AND isTrashed = 0 AND isPrivate = 0")
    fun observeFavoriteCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notes WHERE isArchived = 1 AND isTrashed = 0 AND isPrivate = 0")
    fun observeArchiveCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notes WHERE isTrashed = 1")
    fun observeTrashCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity)

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: String)

    @Query("DELETE FROM notes WHERE isTrashed = 1")
    suspend fun emptyTrash()

    @Query("SELECT id FROM notes WHERE isTrashed = 1")
    suspend fun getTrashedNoteIds(): List<String>

    @Query("UPDATE notes SET folderId = NULL, updatedAt = :now WHERE folderId = :folderId")
    suspend fun unassignFolder(folderId: String, now: Long)

    @Query("UPDATE notes SET isTrashed = 1, trashedAt = :now, folderId = NULL, isPinned = 0, updatedAt = :now WHERE folderId = :folderId AND isTrashed = 0 AND isPrivate = 0")
    suspend fun trashPublicNotesInFolder(folderId: String, now: Long)

    @Query("DELETE FROM notes")
    suspend fun clearAll()
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY createdAt ASC")
    fun observeAttachmentsForNote(noteId: String): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY createdAt ASC")
    suspend fun getAttachmentsForNoteSync(noteId: String): List<AttachmentEntity>

    @Query("SELECT * FROM attachments")
    suspend fun getAllAttachmentsSync(): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: AttachmentEntity)

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun deleteAttachmentById(id: String)

    @Query("DELETE FROM attachments WHERE noteId = :noteId")
    suspend fun deleteAttachmentsForNote(noteId: String)

    @Query("DELETE FROM attachments")
    suspend fun clearAll()
}
