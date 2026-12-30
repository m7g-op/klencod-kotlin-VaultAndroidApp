package com.vault.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.vault.app.ui.VaultUiState

@Composable
fun LockScreen(
    state: VaultUiState,
    biometricAvailable: Boolean,
    onSetup: (email: String, password: String) -> Unit,
    onUnlockPassword: (password: String) -> Unit,
    onUnlockRecovery: (code: String, newPassword: String) -> Unit,
    onBiometricClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var email by remember { mutableStateOf(state.email) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var useRecovery by remember { mutableStateOf(false) }
    var recoveryCode by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = when {
                !state.isInitialized -> "إنشاء خزنة مشفرة"
                useRecovery -> "استعادة الخزنة"
                else -> "خزنة الحسابات"
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = when {
                !state.isInitialized -> "جميع بياناتك تُشفّر محلياً على جهازك قبل أي حفظ أو مزامنة"
                useRecovery -> "أدخل رمز الاسترداد وحدد كلمة مرور رئيسية جديدة"
                else -> "أدخل كلمة المرور الرئيسية لفتح الخزنة"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, bottom = 24.dp)
        )

        if (!state.isInitialized) {
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("البريد الإلكتروني") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }

        if (useRecovery) {
            OutlinedTextField(
                value = recoveryCode,
                onValueChange = { recoveryCode = it },
                label = { Text("رمز الاسترداد (XXXX-XXXX-XXXX-XXXX)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = {
                Text(if (useRecovery) "كلمة المرور الرئيسية الجديدة" else "كلمة المرور الرئيسية")
            },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                when {
                    !state.isInitialized -> onSetup(email, password)
                    useRecovery -> onUnlockRecovery(recoveryCode, password)
                    else -> onUnlockPassword(password)
                }
            },
            enabled = !state.isBusy && password.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (state.isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    when {
                        !state.isInitialized -> "إنشاء الخزنة"
                        useRecovery -> "استعادة وتحديث كلمة المرور"
                        else -> "فتح الخزنة"
                    }
                )
            }
        }

        if (state.isInitialized && !useRecovery && state.biometricEnabled && biometricAvailable) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onBiometricClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Fingerprint, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("الدخول بالبصمة (نفس الجلسة)")
            }
        }

        if (state.isInitialized) {
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = { useRecovery = !useRecovery }) {
                Text(
                    if (useRecovery) "العودة للدخول بكلمة المرور"
                    else "نسيت كلمة المرور الرئيسية؟ استخدام رمز الاسترداد"
                )
            }
        }
    }
}
