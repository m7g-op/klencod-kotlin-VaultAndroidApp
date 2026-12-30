package com.vault.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.vault.app.ui.VaultUiState

@Composable
fun BackupSyncScreen(
    state: VaultUiState,
    onExportEnc: (Uri, String) -> Unit,
    onImportEnc: (Uri, String) -> Unit,
    onSaveSyncConfig: (baseUrl: String, token: String) -> Unit,
    onPushSync: () -> Unit,
    onPullSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    var backupPassword by remember { mutableStateOf("") }
    var baseUrl by remember(state.syncBaseUrl) { mutableStateOf(state.syncBaseUrl) }
    var token by remember(state.syncBearerToken) { mutableStateOf(state.syncBearerToken) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null && backupPassword.isNotBlank()) {
            onExportEnc(uri, backupPassword)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && backupPassword.isNotBlank()) {
            onImportEnc(uri, backupPassword)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "النسخ الاحتياطي والمزامنة",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "نسخة احتياطية مشفرة (.enc)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "احفظ جميع حساباتك في ملف واحد مشفر بـ AES-256-GCM لنقله يدوياً إلى أي جهاز جديد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = backupPassword,
                    onValueChange = { backupPassword = it },
                    label = { Text("كلمة مرور التصدير/الاستيراد") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { exportLauncher.launch("vault_backup.enc") },
                        enabled = !state.isBusy && backupPassword.length >= 6,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("تصدير .enc")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        enabled = !state.isBusy && backupPassword.length >= 6,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("استيراد .enc")
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "مزامنة Zero-Knowledge API",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "تُشفّر البيانات بالكامل على جهازك قبل الرفع. يمكنك ضبط رابط Termux للتجربة المحلية أو استضافة HTTPS لاحقاً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("رابط الخادم (Base URL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text("رمز المصادقة (Bearer Token)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = { onSaveSyncConfig(baseUrl, token) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حفظ إعدادات الخادم")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onPushSync,
                        enabled = !state.isBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("رفع مشفر")
                    }
                    OutlinedButton(
                        onClick = onPullSync,
                        enabled = !state.isBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("جلب ودمج")
                    }
                }
            }
        }
    }
}
