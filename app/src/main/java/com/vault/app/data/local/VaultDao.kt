package com.vault.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_entries WHERE isDeleted = 0 ORDER BY isFavorite DESC, updatedAt DESC")
    fun observeActive(): Flow<List<VaultEntryEntity>>

    @Query("SELECT * FROM vault_entries")
    suspend fun getAllIncludingDeleted(): List<VaultEntryEntity>

    @Upsert
    suspend fun upsert(entry: VaultEntryEntity)

    @Upsert
    suspend fun upsertAll(entries: List<VaultEntryEntity>)

    @Query("UPDATE vault_entries SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)

    @Query("UPDATE vault_entries SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean, updatedAt: Long)
}
