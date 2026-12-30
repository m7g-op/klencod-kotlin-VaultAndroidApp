package com.vault.app.security

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedEnvelope(
    val iv: ByteArray,
    val ciphertext: ByteArray
)

object CryptoEngine {
    private const val MAGIC = "VLT1"
    const val SALT_LEN = 16
    const val IV_LEN = 12
    const val DEK_LEN = 32
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val PBKDF2_ROUNDS = 210_000

    private val secureRandom = SecureRandom()

    fun randomBytes(length: Int): ByteArray = ByteArray(length).also(secureRandom::nextBytes)

    fun deriveKek(secret: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret, salt, PBKDF2_ROUNDS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    fun encryptAesGcm(
        plaintext: ByteArray,
        keyBytes: ByteArray,
        aad: ByteArray? = null
    ): EncryptedEnvelope {
        val iv = randomBytes(IV_LEN)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
        if (aad != null) cipher.updateAAD(aad)
        return EncryptedEnvelope(iv = iv, ciphertext = cipher.doFinal(plaintext))
    }

    fun decryptAesGcm(
        envelope: EncryptedEnvelope,
        keyBytes: ByteArray,
        aad: ByteArray? = null
    ): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            GCMParameterSpec(TAG_BITS, envelope.iv)
        )
        if (aad != null) cipher.updateAAD(aad)
        return cipher.doFinal(envelope.ciphertext)
    }

    fun wrapKey(dek: ByteArray, kek: ByteArray): ByteArray {
        val env = encryptAesGcm(dek, kek, MAGIC.toByteArray(Charsets.US_ASCII))
        return env.iv + env.ciphertext
    }

    fun unwrapKey(wrapped: ByteArray, kek: ByteArray): ByteArray {
        require(wrapped.size > IV_LEN + 16) { "بيانات المفتاح غير صالحة" }
        val iv = wrapped.copyOfRange(0, IV_LEN)
        val ct = wrapped.copyOfRange(IV_LEN, wrapped.size)
        return decryptAesGcm(
            EncryptedEnvelope(iv, ct),
            kek,
            MAGIC.toByteArray(Charsets.US_ASCII)
        )
    }

    fun packEncFile(jsonBytes: ByteArray, masterPassword: CharArray): ByteArray {
        val salt = randomBytes(SALT_LEN)
        val kek = deriveKek(masterPassword, salt)
        return try {
            val magicBytes = MAGIC.toByteArray(Charsets.US_ASCII)
            val env = encryptAesGcm(jsonBytes, kek, aad = magicBytes)
            ByteArrayOutputStream().use { out ->
                out.write(magicBytes)
                out.write(salt)
                out.write(env.iv)
                out.write(env.ciphertext)
                out.toByteArray()
            }
        } finally {
            kek.fill(0)
        }
    }

    fun unpackEncFile(fileBytes: ByteArray, masterPassword: CharArray): ByteArray {
        require(fileBytes.size > 4 + SALT_LEN + IV_LEN + 16) { "ملف .enc تالف أو غير مكتمل" }
        val buffer = ByteBuffer.wrap(fileBytes)
        val magicBytes = ByteArray(4).also(buffer::get)
        require(String(magicBytes, Charsets.US_ASCII) == MAGIC) { "صيغة الملف غير مدعومة" }

        val salt = ByteArray(SALT_LEN).also(buffer::get)
        val iv = ByteArray(IV_LEN).also(buffer::get)
        val ct = ByteArray(buffer.remaining()).also(buffer::get)

        val kek = deriveKek(masterPassword, salt)
        return try {
            decryptAesGcm(EncryptedEnvelope(iv, ct), kek, aad = magicBytes)
        } finally {
            kek.fill(0)
        }
    }
}
