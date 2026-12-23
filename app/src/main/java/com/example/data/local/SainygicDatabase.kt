package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [FolderEntity::class, NoteEntity::class, AttachmentEntity::class],
    version = 2,
    exportSchema = false
)
abstract class SainygicDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun noteDao(): NoteDao
    abstract fun attachmentDao(): AttachmentDao

    companion object {
        const val DB_NAME = "sainygic_notebook.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN isQuickNote INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE notes ADD COLUMN isPrivate INTEGER NOT NULL DEFAULT 0")
                db.execSQL("DROP INDEX IF EXISTS index_notes_isTrashed_isArchived_isPinned_updatedAt")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_notes_isTrashed_isArchived_isPrivate_isPinned_updatedAt " +
                        "ON notes(isTrashed, isArchived, isPrivate, isPinned, updatedAt)"
                )
            }
        }

        fun create(context: Context): SainygicDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                SainygicDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .build()
        }
    }
}
