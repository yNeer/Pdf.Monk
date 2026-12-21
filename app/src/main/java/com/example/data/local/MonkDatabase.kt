package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        VaultEntity::class,
        PdfAnnotationEntity::class,
        ReaderStateEntity::class,
        VaultFtsEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class MonkDatabase : RoomDatabase() {
    abstract fun vaultDao(): VaultDao
    abstract fun annotationDao(): AnnotationDao
    abstract fun readerStateDao(): ReaderStateDao
    abstract fun vaultFtsDao(): VaultFtsDao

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

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reader_states (
                        docId INTEGER PRIMARY KEY NOT NULL,
                        contentSha256 TEXT NOT NULL,
                        lastPage INTEGER NOT NULL DEFAULT 0,
                        zoomScale REAL NOT NULL DEFAULT 1.0,
                        colorMode TEXT NOT NULL DEFAULT 'LIGHT',
                        reflowMode INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE VIRTUAL TABLE IF NOT EXISTS vault_fts USING FTS4(
                        vaultDocId INTEGER NOT NULL,
                        fileName TEXT NOT NULL,
                        folderName TEXT NOT NULL,
                        extractedText TEXT NOT NULL
                    )
                    """.trimIndent()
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
