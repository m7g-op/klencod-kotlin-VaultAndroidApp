package com.vault.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.vault.app.domain.model.VaultEntry
import com.vault.app.security.VaultBiometricGate
import com.vault.app.ui.screens.*

private enum class VaultTab(val label: String) {
    VAULT("الحسابات"),
    BACKUP("النسخ والمزامنة"),
    SETTINGS("الأمان")
}

@Composable
fun VaultNavApp(
    viewModel: VaultViewModel,
    biometricGate: VaultBiometricGate
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(VaultTab.VAULT) }
    var editingEntry by remember { mutableStateOf<VaultEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        state.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    if (state.generatedRecoveryCode != null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("احفظ رمز الاسترداد الآن") },
            text = {
                Text(
                    "هذا الرمز هو طريقتك الوحيدة لاستعادة الخزنة إذا نسيت كلمة المرور الرئيسية:\n\n" +
                        "${state.generatedRecoveryCode}\n\n" +
                        "اكتبه في مكان آمن خارج الجهاز."
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.dismissRecoveryCodeDialog() }) {
                    Text("حفظته بأمان")
                }
            }
        )
    }

    if (!state.isUnlocked) {
        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
            LockScreen(
                state = state,
                biometricAvailable = biometricGate.isAvailable(),
                onSetup = viewModel::setupVault,
                onUnlockPassword = viewModel::unlockWithPassword,
                onUnlockRecovery = viewModel::unlockWithRecoveryCode,
                onBiometricClick = {
                    biometricGate.prompt(
                        title = "فتح الخزنة",
                        subtitle = "استخدم البصمة للوصول السريع",
                        onVerified = { viewModel.markUnlockedViaBiometricIfSessionPresent() },
                        onError = {}
                    )
                },
                modifier = Modifier.padding(padding)
            )
        }
        return
    }

    if (showEditor) {
        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
            EntryEditorScreen(
                existing = editingEntry,
                onSave = {
                    viewModel.saveEntry(it)
                    showEditor = false
                    editingEntry = null
                },
                onDelete = editingEntry?.let { entry ->
                    {
                        viewModel.deleteEntry(entry.id)
                        showEditor = false
                        editingEntry = null
                    }
                },
                onBack = {
                    showEditor = false
                    editingEntry = null
                },
                modifier = Modifier.padding(padding)
            )
        }
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = activeTab == VaultTab.VAULT,
                    onClick = { activeTab = VaultTab.VAULT },
                    icon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    label = { Text(VaultTab.VAULT.label) }
                )
                NavigationBarItem(
                    selected = activeTab == VaultTab.BACKUP,
                    onClick = { activeTab = VaultTab.BACKUP },
                    icon = { Icon(Icons.Default.CloudSync, contentDescription = null) },
                    label = { Text(VaultTab.BACKUP.label) }
                )
                NavigationBarItem(
                    selected = activeTab == VaultTab.SETTINGS,
                    onClick = { activeTab = VaultTab.SETTINGS },
                    icon = { Icon(Icons.Default.Security, contentDescription = null) },
                    label = { Text(VaultTab.SETTINGS.label) }
                )
            }
        }
    ) { padding ->
        when (activeTab) {
            VaultTab.VAULT -> VaultListScreen(
                state = state,
                biometricGate = biometricGate,
                onSearchChange = viewModel::updateSearch,
                onCategorySelect = viewModel::selectCategory,
                onToggleFavorite = viewModel::toggleFavorite,
                onCopySecret = viewModel::copySecret,
                onAddClick = {
                    editingEntry = null
                    showEditor = true
                },
                onEditClick = { entry ->
                    editingEntry = entry
                    showEditor = true
                },
                modifier = Modifier.padding(padding)
            )
            VaultTab.BACKUP -> BackupSyncScreen(
                state = state,
                onExportEnc = viewModel::exportEncBackup,
                onImportEnc = viewModel::importEncBackup,
                onSaveSyncConfig = viewModel::saveSyncConfig,
                onPushSync = viewModel::pushToSyncServer,
                onPullSync = viewModel::pullFromSyncServer,
                modifier = Modifier.padding(padding)
            )
            VaultTab.SETTINGS -> SecuritySettingsScreen(
                state = state,
                biometricAvailable = biometricGate.isAvailable(),
                onDarkModeChange = viewModel::setDarkMode,
                onBiometricChange = viewModel::setBiometricEnabled,
                onAutoLockChange = viewModel::setAutoLockSeconds,
                onClipboardClearChange = viewModel::setClipboardClearSeconds,
                onLockNow = { viewModel.lockVault(fullWipe = false) },
                onFullWipeLock = { viewModel.lockVault(fullWipe = true) },
                modifier = Modifier.padding(padding)
            )
        }
    }
}
