package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

object AnnotationKind {
    const val HIGHLIGHT = "HIGHLIGHT"
    const val NOTE = "NOTE"
    const val UNDERLINE = "UNDERLINE"
    const val STRIKETHROUGH = "STRIKETHROUGH"
    const val VOICE = "VOICE"
    const val REPLY = "REPLY"

    /** Format a threaded reply payload stored inside [PdfAnnotationEntity.selectedText]. */
    fun encodeReplyParent(parentId: Long): String = "parent:$parentId"

    /** Extract the parent annotation ID from a reply row, or null if not a reply. */
    fun parseReplyParent(selectedText: String): Long? {
        return if (selectedText.startsWith("parent:")) {
            selectedText.removePrefix("parent:").trim().toLongOrNull()
        } else {
            null
        }
    }
}

@Entity(
    tableName = "pdf_annotations",
    indices = [Index(value = ["documentId", "pageIndex"])]
)
data class PdfAnnotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val pageIndex: Int,
    val kind: String,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float,
    val selectedText: String = "",
    val noteText: String = "",
    val colorArgb: Int = 0xFFFFD54F.toInt(),
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface AnnotationDao {
    @Query("SELECT * FROM pdf_annotations WHERE documentId = :docId ORDER BY pageIndex ASC, createdAt ASC")
    fun observeForDocument(docId: Long): Flow<List<PdfAnnotationEntity>>

    @Query("SELECT * FROM pdf_annotations WHERE documentId = :docId ORDER BY pageIndex ASC, createdAt ASC")
    suspend fun getForDocumentOnce(docId: Long): List<PdfAnnotationEntity>

    @Query("SELECT * FROM pdf_annotations ORDER BY documentId ASC, pageIndex ASC")
    suspend fun getAllOnce(): List<PdfAnnotationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(annotation: PdfAnnotationEntity): Long

    @Query("UPDATE pdf_annotations SET noteText = :noteText, colorArgb = :colorArgb WHERE id = :id")
    suspend fun updateNote(id: Long, noteText: String, colorArgb: Int)

    @Query("DELETE FROM pdf_annotations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM pdf_annotations WHERE documentId = :docId")
    suspend fun deleteForDocument(docId: Long)
}
