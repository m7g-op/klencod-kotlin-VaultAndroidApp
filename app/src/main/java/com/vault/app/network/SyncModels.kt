package com.vault.app.network

import kotlinx.serialization.Serializable

@Serializable
data class EncryptedVaultBlob(
    val schemaVersion: Int = 1,
    val ivBase64: String,
    val ciphertextBase64: String,
    val clientTimestamp: Long
)
