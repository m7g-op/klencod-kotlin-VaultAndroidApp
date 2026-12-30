package com.vault.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.vault.app.domain.model.VaultEntry

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val username: String,
    val password: String,
    val notes: String,
    val category: String,
    val isFavorite: Boolean,
    val updatedAt: Long,
    val isDeleted: Boolean
) {
    fun toDomain() = VaultEntry(
        id = id,
        title = title,
        username = username,
        password = password,
        notes = notes,
        category = category,
        isFavorite = isFavorite,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    companion object {
        fun fromDomain(entry: VaultEntry) = VaultEntryEntity(
            id = entry.id,
            title = entry.title,
            username = entry.username,
            password = entry.password,
            notes = entry.notes,
            category = entry.category,
            isFavorite = entry.isFavorite,
            updatedAt = entry.updatedAt,
            isDeleted = entry.isDeleted
        )
    }
}
