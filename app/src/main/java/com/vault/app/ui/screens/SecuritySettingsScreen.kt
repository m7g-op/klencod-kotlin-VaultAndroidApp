package com.vault.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vault.app.ui.VaultUiState

@Composable
fun SecuritySettingsScreen(
    state: VaultUiState,
    biometricAvailable: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onAutoLockChange: (Int) -> Unit,
    onClipboardClearChange: (Int) -> Unit,
    onLockNow: () -> Unit,
    onFullWipeLock: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "إعدادات الأمان والمظهر",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("الوضع الداكن (Dark Mode)")
                        Text(
                            "افتراضي ومريح للعين",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = state.darkMode, onCheckedChange = onDarkModeChange)
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("قفل البصمة والتحقق قبل الكشف/النسخ")
                        Text(
                            if (biometricAvailable) "متاح على هذا الجهاز" else "البصمة غير متوفرة حالياً",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.biometricEnabled,
                        onCheckedChange = onBiometricChange,
                        enabled = biometricAvailable
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("القفل التلقائي عند الخروج للخلفية", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "فوري", 30 to "30ث", 60 to "دقيقة", 300 to "5د").forEach { (sec, label) ->
                        FilterChip(
                            selected = state.autoLockSeconds == sec,
                            onClick = { onAutoLockChange(sec) },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("مسح الحافظة تلقائياً بعد النسخ", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15 to "15ث", 30 to "30ث", 60 to "دقيقة").forEach { (sec, label) ->
                        FilterChip(
                            selected = state.clipboardClearSeconds == sec,
                            onClick = { onClipboardClearChange(sec) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("التحكم في الجلسة", fontWeight = FontWeight.SemiBold)
                Button(
                    onClick = onLockNow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("قفل الجلسة الآن (مع السماح بالبصمة)")
                }
                OutlinedButton(
                    onClick = onFullWipeLock,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("إغلاق كامل ومسح المفتاح من الذاكرة")
                }
            }
        }

        Text(
            text = "حماية الشاشة (FLAG_SECURE) مفعلة دائماً لمنع لقطات وتسجيل الشاشة.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
