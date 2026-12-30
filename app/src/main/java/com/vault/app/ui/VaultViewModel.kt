package com.vault.app.ui

import android.app.Application
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vault.app.data.backup.EncryptedBackupManager
import com.vault.app.data.local.VaultDatabase
import com.vault.app.data.local.VaultEntryEntity
import com.vault.app.data.prefs.VaultPrefs
import com.vault.app.domain.model.VaultEntry
import com.vault.app.network.EncryptedVaultBlob
import com.vault.app.network.SyncClientFactory
import com.vault.app.security.CryptoEngine
import com.vault.app.security.EncryptedEnvelope
import com.vault.app.security.RecoveryCodeManager
import com.vault.app.security.SecureClipboardManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class VaultUiState(
    val isInitialized: Boolean = false,
    val isUnlocked: Boolean = false,
    val email: String = "",
    val entries: List<VaultEntry> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val darkMode: Boolean = true,
    val biometricEnabled: Boolean = false,
    val autoLockSeconds: Int = 60,
    val clipboardClearSeconds: Int = 30,
    val syncBaseUrl: String = "http://127.0.0.1:8000/",
    val syncBearerToken: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false,
    val generatedRecoveryCode: String? = null
) {
    val filteredEntries: List<VaultEntry>
        get() = entries.filter { entry ->
            val matchCategory = selectedCategory == null || entry.category == selectedCategory
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                entry.title.contains(q, ignoreCase = true) ||
                entry.username.contains(q, ignoreCase = true) ||
                entry.notes.contains(q, ignoreCase = true)
            matchCategory && matchQuery
        }
}

class VaultViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = VaultPrefs(app)
    private val (syncApi, baseUrlInterceptor) = SyncClientFactory.create(prefs.syncBaseUrl)

    private var db: VaultDatabase? = null
    private var observeJob: Job? = null
    private var activeDek: ByteArray? = null

    private val _uiState = MutableStateFlow(
        VaultUiState(
            isInitialized = prefs.isInitialized(),
            email = prefs.email,
            darkMode = prefs.darkMode,
            biometricEnabled = prefs.biometricEnabled,
            autoLockSeconds = prefs.autoLockSeconds,
            clipboardClearSeconds = prefs.clipboardClearSeconds,
            syncBaseUrl = prefs.syncBaseUrl,
            syncBearerToken = prefs.syncBearerToken
        )
    )
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun dismissRecoveryCodeDialog() {
        _uiState.update { it.copy(generatedRecoveryCode = null) }
    }

    fun setupVault(email: String, masterPassword: String) {
        if (masterPassword.length < 8) {
            _uiState.update { it.copy(errorMessage = "كلمة المرور الرئيسية يجب أن تكون 8 أحرف على الأقل") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching {
                withContext(Dispatchers.Default) {
                    val dek = CryptoEngine.randomBytes(CryptoEngine.DEK_LEN)
                    val pwSalt = CryptoEngine.randomBytes(CryptoEngine.SALT_LEN)
                    val pwKek = CryptoEngine.deriveKek(masterPassword.toCharArray(), pwSalt)
                    val wrappedByPw = CryptoEngine.wrapKey(dek, pwKek)
                    pwKek.fill(0)

                    val recoveryCode = RecoveryCodeManager.generateRecoveryCode()
                    val recSalt = CryptoEngine.randomBytes(CryptoEngine.SALT_LEN)
                    val recKek = CryptoEngine.deriveKek(
                        RecoveryCodeManager.normalize(recoveryCode).toCharArray(),
                        recSalt
                    )
                    val wrappedByRec = CryptoEngine.wrapKey(dek, recKek)
                    recKek.fill(0)

                    prefs.saveVaultKeys(email.trim(), pwSalt, wrappedByPw, recSalt, wrappedByRec)
                    dek to recoveryCode
                }
            }.onSuccess { (dek, recoveryCode) ->
                openDatabaseWithDek(dek)
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isInitialized = true,
                        isUnlocked = true,
                        email = email.trim(),
                        generatedRecoveryCode = recoveryCode,
                        statusMessage = "تم إنشاء الخزنة المشفرة بنجاح"
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "فشل إنشاء الخزنة") }
            }
        }
    }

    fun unlockWithPassword(masterPassword: String) {
        val salt = prefs.getPasswordSalt()
        val wrapped = prefs.getWrappedDek()
        if (salt == null || wrapped == null) {
            _uiState.update { it.copy(errorMessage = "لم يتم تهيئة الخزنة بعد") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching {
                withContext(Dispatchers.Default) {
                    val kek = CryptoEngine.deriveKek(masterPassword.toCharArray(), salt)
                    try {
                        CryptoEngine.unwrapKey(wrapped, kek)
                    } finally {
                        kek.fill(0)
                    }
                }
            }.onSuccess { dek ->
                openDatabaseWithDek(dek)
                _uiState.update { it.copy(isBusy = false, isUnlocked = true) }
            }.onFailure {
                _uiState.update { it.copy(isBusy = false, errorMessage = "كلمة المرور الرئيسية غير صحيحة") }
            }
        }
    }

    fun unlockWithRecoveryCode(recoveryCode: String, newMasterPassword: String) {
        if (newMasterPassword.length < 8) {
            _uiState.update { it.copy(errorMessage = "كلمة المرور الجديدة يجب أن تكون 8 أحرف على الأقل") }
            return
        }
        val recSalt = prefs.getRecoverySalt()
        val recWrapped = prefs.getRecoveryWrappedDek()
        if (recSalt == null || recWrapped == null) {
            _uiState.update { it.copy(errorMessage = "لا يوجد مفتاح استرداد محفوظ على هذا الجهاز") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching {
                withContext(Dispatchers.Default) {
                    val recKek = CryptoEngine.deriveKek(
                        RecoveryCodeManager.normalize(recoveryCode).toCharArray(),
                        recSalt
                    )
                    val dek = try {
                        CryptoEngine.unwrapKey(recWrapped, recKek)
                    } finally {
                        recKek.fill(0)
                    }
                    val newSalt = CryptoEngine.randomBytes(CryptoEngine.SALT_LEN)
                    val newKek = CryptoEngine.deriveKek(newMasterPassword.toCharArray(), newSalt)
                    val newWrapped = CryptoEngine.wrapKey(dek, newKek)
                    newKek.fill(0)
                    prefs.updatePasswordWrap(newSalt, newWrapped)
                    dek
                }
            }.onSuccess { dek ->
                openDatabaseWithDek(dek)
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isUnlocked = true,
                        statusMessage = "تمت استعادة الخزنة وتحديث كلمة المرور الرئيسية"
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isBusy = false, errorMessage = "رمز الاسترداد غير صحيح") }
            }
        }
    }

    fun markUnlockedViaBiometricIfSessionPresent() {
        if (activeDek != null) {
            _uiState.update { it.copy(isUnlocked = true, errorMessage = null) }
        } else {
            _uiState.update { it.copy(errorMessage = "يرجى إدخال كلمة المرور الرئيسية أول مرة بعد تشغيل التطبيق") }
        }
    }

    private fun openDatabaseWithDek(dek: ByteArray) {
        observeJob?.cancel()
        db?.close()
        activeDek?.fill(0)

        activeDek = dek
        val database = VaultDatabase.open(getApplication(), dek)
        db = database
        observeJob = viewModelScope.launch {
            database.vaultDao().observeActive().collect { rows ->
                _uiState.update { it.copy(entries = rows.map(VaultEntryEntity::toDomain)) }
            }
        }
    }

    fun lockVault(fullWipe: Boolean = false) {
        if (fullWipe) {
            observeJob?.cancel()
            db?.close()
            db = null
            activeDek?.fill(0)
            activeDek = null
            _uiState.update { it.copy(isUnlocked = false, entries = emptyList()) }
        } else {
            _uiState.update { it.copy(isUnlocked = false) }
        }
    }

    fun updateSearch(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: String?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun saveEntry(entry: VaultEntry) {
        val dao = db?.vaultDao() ?: return
        viewModelScope.launch {
            val normalized = entry.copy(
                id = entry.id.ifBlank { UUID.randomUUID().toString() },
                updatedAt = System.currentTimeMillis(),
                isDeleted = false
            )
            dao.upsert(VaultEntryEntity.fromDomain(normalized))
            _uiState.update { it.copy(statusMessage = "تم حفظ الحساب بنجاح") }
        }
    }

    fun deleteEntry(id: String) {
        val dao = db?.vaultDao() ?: return
        viewModelScope.launch {
            dao.softDelete(id, System.currentTimeMillis())
            _uiState.update { it.copy(statusMessage = "تم حذف الحساب") }
        }
    }

    fun toggleFavorite(entry: VaultEntry) {
        val dao = db?.vaultDao() ?: return
        viewModelScope.launch {
            dao.setFavorite(entry.id, !entry.isFavorite, System.currentTimeMillis())
        }
    }

    fun copySecret(label: String, value: String) {
        SecureClipboardManager.copySensitive(
            context = getApplication(),
            label = label,
            secretText = value,
            scope = viewModelScope,
            clearAfterSeconds = _uiState.value.clipboardClearSeconds
        )
        _uiState.update {
            it.copy(statusMessage = "تم النسخ — سيتم المسح تلقائياً بعد ${it.clipboardClearSeconds} ثانية")
        }
    }

    fun exportEncBackup(uri: Uri, masterPassword: String) {
        val dao = db?.vaultDao() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val all = dao.getAllIncludingDeleted().map(VaultEntryEntity::toDomain)
            val result = EncryptedBackupManager.exportToUri(
                getApplication(),
                uri,
                all,
                masterPassword.toCharArray()
            )
            result.onSuccess {
                _uiState.update { it.copy(isBusy = false, statusMessage = "تم تصدير النسخة الاحتياطية .enc بنجاح") }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "فشل التصدير") }
            }
        }
    }

    fun importEncBackup(uri: Uri, masterPassword: String) {
        val dao = db?.vaultDao() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = EncryptedBackupManager.importFromUri(
                getApplication(),
                uri,
                masterPassword.toCharArray()
            )
            result.onSuccess { imported ->
                mergeEntries(dao, imported)
                _uiState.update { it.copy(isBusy = false, statusMessage = "تم استيراد ودمج ${imported.size} سجل بنجاح") }
            }.onFailure {
                _uiState.update { it.copy(isBusy = false, errorMessage = "تعذّر فك التشفير — تحقق من كلمة المرور أو سلامة الملف") }
            }
        }
    }

    fun saveSyncConfig(baseUrl: String, token: String) {
        val normalized = if (baseUrl.endsWith("/")) baseUrl.trim() else "${baseUrl.trim()}/"
        prefs.syncBaseUrl = normalized
        prefs.syncBearerToken = token.trim()
        baseUrlInterceptor.currentBaseUrl = normalized
        _uiState.update {
            it.copy(
                syncBaseUrl = normalized,
                syncBearerToken = token.trim(),
                statusMessage = "تم حفظ إعدادات المزامنة"
            )
        }
    }

    fun pushToSyncServer() {
        val dek = activeDek ?: return
        val dao = db?.vaultDao() ?: return
        val token = _uiState.value.syncBearerToken.trim()
        if (token.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "أدخل رمز المزامنة (Bearer Token) أولاً") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching {
                val all = dao.getAllIncludingDeleted().map(VaultEntryEntity::toDomain)
                val raw = EncryptedBackupManager.encodeEntries(all)
                val env = CryptoEngine.encryptAesGcm(raw, dek)
                val blob = EncryptedVaultBlob(
                    schemaVersion = 1,
                    ivBase64 = Base64.encodeToString(env.iv, Base64.NO_WRAP),
                    ciphertextBase64 = Base64.encodeToString(env.ciphertext, Base64.NO_WRAP),
                    clientTimestamp = System.currentTimeMillis()
                )
                baseUrlInterceptor.currentBaseUrl = _uiState.value.syncBaseUrl
                val res = syncApi.pushVault(
                    bearer = "Bearer $token",
                    expectedEtag = prefs.lastSyncEtag,
                    payload = blob
                )
                when {
                    res.isSuccessful -> {
                        val newEtag = res.headers()["ETag"]
                        if (newEtag != null) prefs.lastSyncEtag = newEtag
                        "تم رفع النسخة المشفرة إلى الخادم بنجاح"
                    }
                    res.code() == 412 -> error("تعارض نسخة (412): اسحب التحديثات من الخادم أولاً ثم أعد الرفع")
                    else -> error("خطأ من الخادم: ${res.code()}")
                }
            }.onSuccess { msg ->
                _uiState.update { it.copy(isBusy = false, statusMessage = msg) }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "فشل الرفع إلى الخادم") }
            }
        }
    }

    fun pullFromSyncServer() {
        val dek = activeDek ?: return
        val dao = db?.vaultDao() ?: return
        val token = _uiState.value.syncBearerToken.trim()
        if (token.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "أدخل رمز المزامنة (Bearer Token) أولاً") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching {
                baseUrlInterceptor.currentBaseUrl = _uiState.value.syncBaseUrl
                val res = syncApi.pullVault(
                    bearer = "Bearer $token",
                    knownEtag = prefs.lastSyncEtag
                )
                when {
                    res.code() == 304 -> "الخزنة محدثة بالفعل (لا توجد تغييرات جديدة)"
                    res.code() == 404 -> "لا توجد نسخة مرفوعة على الخادم بعد"
                    res.isSuccessful -> {
                        val body = res.body() ?: error("استجابة فارغة من الخادم")
                        val env = EncryptedEnvelope(
                            iv = Base64.decode(body.ivBase64, Base64.NO_WRAP),
                            ciphertext = Base64.decode(body.ciphertextBase64, Base64.NO_WRAP)
                        )
                        val decrypted = CryptoEngine.decryptAesGcm(env, dek)
                        val remoteEntries = EncryptedBackupManager.decodeEntries(decrypted)
                        mergeEntries(dao, remoteEntries)
                        res.headers()["ETag"]?.let { prefs.lastSyncEtag = it }
                        "تم جلب ودمج ${remoteEntries.size} سجل مشفّر بنجاح"
                    }
                    else -> error("خطأ من الخادم: ${res.code()}")
                }
            }.onSuccess { msg ->
                _uiState.update { it.copy(isBusy = false, statusMessage = msg) }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "فشل الجلب من الخادم") }
            }
        }
    }

    private suspend fun mergeEntries(
        dao: com.vault.app.data.local.VaultDao,
        incoming: List<VaultEntry>
    ) {
        val localMap = dao.getAllIncludingDeleted().associateBy { it.id }.toMutableMap()
        incoming.forEach { remote ->
            val current = localMap[remote.id]
            if (current == null || remote.updatedAt >= current.updatedAt) {
                localMap[remote.id] = VaultEntryEntity.fromDomain(remote)
            }
        }
        dao.upsertAll(localMap.values.toList())
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.darkMode = enabled
        _uiState.update { it.copy(darkMode = enabled) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.biometricEnabled = enabled
        _uiState.update { it.copy(biometricEnabled = enabled) }
    }

    fun setAutoLockSeconds(seconds: Int) {
        prefs.autoLockSeconds = seconds
        _uiState.update { it.copy(autoLockSeconds = seconds) }
    }

    fun setClipboardClearSeconds(seconds: Int) {
        prefs.clipboardClearSeconds = seconds
        _uiState.update { it.copy(clipboardClearSeconds = seconds) }
    }

    override fun onCleared() {
        super.onCleared()
        activeDek?.fill(0)
        db?.close()
    }

    class Factory(private val app: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = VaultViewModel(app) as T
    }
}
