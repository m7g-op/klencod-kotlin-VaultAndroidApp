package com.vault.app.security

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

class AutoLockManager(
    private val timeoutSecondsProvider: () -> Int,
    private val onLock: () -> Unit
) : DefaultLifecycleObserver {

    private var backgroundedAtMs: Long = 0L

    override fun onStop(owner: LifecycleOwner) {
        backgroundedAtMs = System.currentTimeMillis()
        if (timeoutSecondsProvider() <= 0) {
            onLock()
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        if (backgroundedAtMs == 0L) return
        val elapsedSec = (System.currentTimeMillis() - backgroundedAtMs) / 1000L
        backgroundedAtMs = 0L
        if (elapsedSec >= timeoutSecondsProvider()) {
            onLock()
        }
    }
}
