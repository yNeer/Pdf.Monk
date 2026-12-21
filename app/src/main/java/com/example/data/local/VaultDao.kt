package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_documents ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VaultEntity>>

    @Query("SELECT * FROM vault_documents ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<VaultEntity>

    @Query("SELECT * FROM vault_documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VaultEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doc: VaultEntity): Long

    @Query("UPDATE vault_documents SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE vault_documents SET fileName = :newName, filePath = :newPath WHERE id = :id")
    suspend fun rename(id: Long, newName: String, newPath: String)

    @Query("UPDATE vault_documents SET folderName = :folderName, filePath = :newPath WHERE id = :id")
    suspend fun moveToFolder(id: Long, folderName: String, newPath: String)

    @Query("UPDATE vault_documents SET sizeBytes = :sizeBytes, pageCount = :pageCount WHERE id = :id")
    suspend fun updateFileStats(id: Long, sizeBytes: Long, pageCount: Int)

    @Query("DELETE FROM vault_documents WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM vault_documents")
    suspend fun clearAll()
}
