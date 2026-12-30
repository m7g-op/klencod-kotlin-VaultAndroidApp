package com.vault.app.domain.usecase

import java.security.SecureRandom

enum class PasswordStrength(val labelAr: String, val score: Float) {
    WEAK("ضعيفة", 0.25f),
    MEDIUM("متوسطة", 0.5f),
    STRONG("قوية", 0.78f),
    VERY_STRONG("ممتازة", 1.0f)
}

object PasswordGenerator {
    private const val LOWER = "abcdefghjkmnpqrstuvwxyz"
    private const val UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val DIGITS = "23456789"
    private const val SYMBOLS = "!@#$%^&*()-_=+[]{}"
    private val random = SecureRandom()

    fun generate(
        length: Int = 18,
        includeUpper: Boolean = true,
        includeDigits: Boolean = true,
        includeSymbols: Boolean = true
    ): String {
        val pool = buildString {
            append(LOWER)
            if (includeUpper) append(UPPER)
            if (includeDigits) append(DIGITS)
            if (includeSymbols) append(SYMBOLS)
        }
        return buildString(length) {
            if (includeUpper) append(UPPER[random.nextInt(UPPER.length)])
            if (includeDigits) append(DIGITS[random.nextInt(DIGITS.length)])
            if (includeSymbols) append(SYMBOLS[random.nextInt(SYMBOLS.length)])
            while (this.length < length) {
                append(pool[random.nextInt(pool.length)])
            }
        }.toList().shuffled(random).joinToString("")
    }

    fun evaluate(password: String): PasswordStrength {
        if (password.isBlank()) return PasswordStrength.WEAK
        var points = 0
        if (password.length >= 8) points++
        if (password.length >= 12) points++
        if (password.length >= 16) points++
        if (password.any { it.isUpperCase() }) points++
        if (password.any { it.isDigit() }) points++
        if (password.any { !it.isLetterOrDigit() }) points++

        return when {
            points <= 2 -> PasswordStrength.WEAK
            points <= 3 -> PasswordStrength.MEDIUM
            points <= 5 -> PasswordStrength.STRONG
            else -> PasswordStrength.VERY_STRONG
        }
    }
}
