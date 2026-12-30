package com.vault.app.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

class VaultBiometricGate(private val activity: FragmentActivity) {

    fun isAvailable(): Boolean =
        BiometricManager.from(activity)
            .canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS

    fun prompt(
        title: String = "التحقق الحيوي",
        subtitle: String = "استخدم البصمة لفتح الخزنة أو كشف كلمة المرور",
        onVerified: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isAvailable()) {
            onError("البصمة غير متوفرة أو غير مفعلة على هذا الجهاز")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .setNegativeButtonText("كلمة المرور الرئيسية")
            .build()

        val biometric = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onVerified()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errString.toString())
                }
            }
        )
        biometric.authenticate(info)
    }
}
