package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String,
    val iconKey: String,
    val createdAt: Long,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "notes",
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["isTrashed", "isArchived", "isPrivate", "isPinned", "updatedAt"])
    ]
)
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val contentBlocksJson: String,
    val plainText: String,
    val folderId: String? = null,
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val isQuickNote: Boolean = false,
    val isPrivate: Boolean = false,
    val trashedAt: Long? = null,
    val reminderAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)

enum class AttachmentType {
    IMAGE,
    AUDIO,
    FILE
}

@Entity(
    tableName = "attachments",
    indices = [Index(value = ["noteId"])]
)
data class AttachmentEntity(
    @PrimaryKey val id: String,
    val noteId: String,
    val type: String,
    val fileName: String,
    val mimeType: String,
    val localPath: String,
    val sizeBytes: Long,
    val durationMs: Long = 0L,
    val createdAt: Long
)

data class NoteWithDetails(
    @Embedded val note: NoteEntity,
    @Relation(
        parentColumn = "folderId",
        entityColumn = "id"
    )
    val folder: FolderEntity?,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val attachments: List<AttachmentEntity>
)

data class FolderWithCount(
    @Embedded val folder: FolderEntity,
    val noteCount: Int
)
