package com.vault.app.security

import java.security.SecureRandom

object RecoveryCodeManager {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()

    /** يولّد مفتاح استرداد مكون من 4 مجموعات (XXXX-XXXX-XXXX-XXXX) لفك تغليف DEK على جهاز جديد */
    fun generateRecoveryCode(): String {
        return (1..4).joinToString("-") {
            buildString(4) {
                repeat(4) {
                    append(ALPHABET[random.nextInt(ALPHABET.length)])
                }
            }
        }
    }

    fun normalize(code: String): String =
        code.uppercase().replace("-", "").replace(" ", "").trim()
}
