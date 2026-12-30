package com.vault.app.domain.model

import kotlinx.serialization.Serializable

enum class AccountCategory(val labelAr: String) {
    SOCIAL("تواصل اجتماعي"),
    EMAIL("بريد إلكتروني"),
    BANKS("بنوك ومالية"),
    GAMES("ألعاب"),
    WORK("عمل ودراسة"),
    OTHER("أخرى");

    companion object {
        fun fromName(name: String): AccountCategory =
            entries.firstOrNull { it.name == name } ?: OTHER
    }
}

@Serializable
data class VaultEntry(
    val id: String,
    val title: String,
    val username: String,
    val password: String,
    val notes: String = "",
    val category: String = AccountCategory.OTHER.name,
    val isFavorite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
