package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [VaultEntity::class, PdfAnnotationEntity::class], version = 3, exportSchema = false)
abstract class MonkDatabase : RoomDatabase() {
    abstract fun vaultDao(): VaultDao
    abstract fun annotationDao(): AnnotationDao

    companion object {
        @Volatile
        private var INSTANCE: MonkDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE vault_documents ADD COLUMN folderName TEXT NOT NULL DEFAULT 'General'"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pdf_annotations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        documentId INTEGER NOT NULL,
                        pageIndex INTEGER NOT NULL,
                        kind TEXT NOT NULL,
                        normLeft REAL NOT NULL,
                        normTop REAL NOT NULL,
                        normRight REAL NOT NULL,
                        normBottom REAL NOT NULL,
                        selectedText TEXT NOT NULL DEFAULT '',
                        noteText TEXT NOT NULL DEFAULT '',
                        colorArgb INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_pdf_annotations_documentId_pageIndex ON pdf_annotations(documentId, pageIndex)"
                )
            }
        }

        fun getInstance(context: Context): MonkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MonkDatabase::class.java,
                    "pdf_monk_vault.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
