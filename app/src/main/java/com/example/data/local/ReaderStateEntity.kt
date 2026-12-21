package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "reader_states")
data class ReaderStateEntity(
    @PrimaryKey val docId: Long,
    val contentSha256: String,
    val lastPage: Int = 0,
    val zoomScale: Float = 1f,
    val colorMode: String = "LIGHT",
    val reflowMode: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface ReaderStateDao {
    @Query("SELECT * FROM reader_states WHERE docId = :docId LIMIT 1")
    suspend fun getForDoc(docId: Long): ReaderStateEntity?

    @Query("SELECT * FROM reader_states WHERE contentSha256 = :sha256 ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getBySha256(sha256: String): ReaderStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: ReaderStateEntity)

    @Query("DELETE FROM reader_states WHERE docId = :docId")
    suspend fun deleteForDoc(docId: Long)
}
