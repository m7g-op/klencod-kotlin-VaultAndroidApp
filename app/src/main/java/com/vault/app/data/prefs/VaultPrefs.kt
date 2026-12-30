package com.vault.app.data.prefs

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class VaultPrefs(context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "vault_meta_encrypted",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun isInitialized(): Boolean =
        prefs.contains(KEY_PASSWORD_SALT) && prefs.contains(KEY_WRAPPED_DEK)

    fun saveVaultKeys(
        email: String,
        passwordSalt: ByteArray,
        wrappedDekByPassword: ByteArray,
        recoverySalt: ByteArray,
        wrappedDekByRecovery: ByteArray
    ) {
        prefs.edit()
            .putString(KEY_EMAIL, email)
            .putString(KEY_PASSWORD_SALT, encode(passwordSalt))
            .putString(KEY_WRAPPED_DEK, encode(wrappedDekByPassword))
            .putString(KEY_RECOVERY_SALT, encode(recoverySalt))
            .putString(KEY_RECOVERY_WRAPPED_DEK, encode(wrappedDekByRecovery))
            .apply()
    }

    fun updatePasswordWrap(passwordSalt: ByteArray, wrappedDekByPassword: ByteArray) {
        prefs.edit()
            .putString(KEY_PASSWORD_SALT, encode(passwordSalt))
            .putString(KEY_WRAPPED_DEK, encode(wrappedDekByPassword))
            .apply()
    }

    var email: String
        get() = prefs.getString(KEY_EMAIL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_EMAIL, value).apply()

    fun getPasswordSalt(): ByteArray? = prefs.getString(KEY_PASSWORD_SALT, null)?.let(::decode)
    fun getWrappedDek(): ByteArray? = prefs.getString(KEY_WRAPPED_DEK, null)?.let(::decode)
    fun getRecoverySalt(): ByteArray? = prefs.getString(KEY_RECOVERY_SALT, null)?.let(::decode)
    fun getRecoveryWrappedDek(): ByteArray? = prefs.getString(KEY_RECOVERY_WRAPPED_DEK, null)?.let(::decode)

    var biometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC, false)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC, value).apply()

    var darkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, true)
        set(value) = prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()

    var autoLockSeconds: Int
        get() = prefs.getInt(KEY_AUTOLOCK_SEC, 60)
        set(value) = prefs.edit().putInt(KEY_AUTOLOCK_SEC, value).apply()

    var clipboardClearSeconds: Int
        get() = prefs.getInt(KEY_CLIPBOARD_SEC, 30)
        set(value) = prefs.edit().putInt(KEY_CLIPBOARD_SEC, value).apply()

    var syncBaseUrl: String
        get() = prefs.getString(KEY_SYNC_URL, "http://127.0.0.1:8000/") ?: "http://127.0.0.1:8000/"
        set(value) = prefs.edit().putString(KEY_SYNC_URL, value).apply()

    var syncBearerToken: String
        get() = prefs.getString(KEY_SYNC_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SYNC_TOKEN, value).apply()

    var lastSyncEtag: String?
        get() = prefs.getString(KEY_SYNC_ETAG, null)
        set(value) = prefs.edit().putString(KEY_SYNC_ETAG, value).apply()

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(b64: String): ByteArray = Base64.decode(b64, Base64.NO_WRAP)

    companion object {
        private const val KEY_EMAIL = "email"
        private const val KEY_PASSWORD_SALT = "pw_salt"
        private const val KEY_WRAPPED_DEK = "wrapped_dek"
        private const val KEY_RECOVERY_SALT = "rec_salt"
        private const val KEY_RECOVERY_WRAPPED_DEK = "rec_wrapped_dek"
        private const val KEY_BIOMETRIC = "biometric_enabled"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_AUTOLOCK_SEC = "autolock_sec"
        private const val KEY_CLIPBOARD_SEC = "clipboard_sec"
        private const val KEY_SYNC_URL = "sync_url"
        private const val KEY_SYNC_TOKEN = "sync_token"
        private const val KEY_SYNC_ETAG = "sync_etag"
    }
}
