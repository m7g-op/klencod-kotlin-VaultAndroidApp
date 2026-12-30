package com.vault.app.data.backup

import android.content.Context
import android.net.Uri
import com.vault.app.domain.model.VaultEntry
import com.vault.app.security.CryptoEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object EncryptedBackupManager {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        entries: List<VaultEntry>,
        masterPassword: CharArray
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val rawJson = json.encodeToString(entries).toByteArray(Charsets.UTF_8)
            val packed = CryptoEngine.packEncFile(rawJson, masterPassword)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(packed)
                out.flush()
            } ?: error("تعذّر فتح مسار الحفظ")
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        masterPassword: CharArray
    ): Result<List<VaultEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes()
            } ?: error("تعذّر قراءة ملف النسخة الاحتياطية")
            val rawJson = CryptoEngine.unpackEncFile(bytes, masterPassword)
            json.decodeFromString<List<VaultEntry>>(String(rawJson, Charsets.UTF_8))
        }
    }

    fun encodeEntries(entries: List<VaultEntry>): ByteArray =
        json.encodeToString(entries).toByteArray(Charsets.UTF_8)

    fun decodeEntries(bytes: ByteArray): List<VaultEntry> =
        json.decodeFromString(String(bytes, Charsets.UTF_8))
}
