package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Fts4
@Entity(tableName = "vault_fts")
data class VaultFtsEntity(
    val vaultDocId: Long,
    val fileName: String,
    val folderName: String,
    val extractedText: String
)

@Dao
interface VaultFtsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: VaultFtsEntity)

    @Query("DELETE FROM vault_fts WHERE vaultDocId = :docId")
    suspend fun deleteByDocId(docId: Long)

    @Query("SELECT vaultDocId FROM vault_fts WHERE vault_fts MATCH :matchQuery")
    suspend fun searchDocIds(matchQuery: String): List<Long>
}
