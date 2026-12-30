package com.vault.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import com.vault.app.security.AutoLockManager
import com.vault.app.security.VaultBiometricGate
import com.vault.app.ui.VaultNavApp
import com.vault.app.ui.VaultViewModel
import com.vault.app.ui.theme.VaultTheme

class MainActivity : FragmentActivity() {

    private lateinit var viewModel: VaultViewModel
    private lateinit var biometricGate: VaultBiometricGate
    private lateinit var autoLockManager: AutoLockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // منع لقطات وتسجيل الشاشة لحماية البيانات الحساسة
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        enableEdgeToEdge()

        viewModel = ViewModelProvider(
            this,
            VaultViewModel.Factory(application)
        )[VaultViewModel::class.java]

        biometricGate = VaultBiometricGate(this)
        autoLockManager = AutoLockManager(
            timeoutSecondsProvider = { viewModel.uiState.value.autoLockSeconds },
            onLock = { viewModel.lockVault() }
        )
        lifecycle.addObserver(autoLockManager)

        setContent {
            val state by viewModel.uiState.collectAsState()
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                VaultTheme(darkTheme = state.darkMode) {
                    VaultNavApp(
                        viewModel = viewModel,
                        biometricGate = biometricGate
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::autoLockManager.isInitialized) {
            lifecycle.removeObserver(autoLockManager)
        }
    }
}