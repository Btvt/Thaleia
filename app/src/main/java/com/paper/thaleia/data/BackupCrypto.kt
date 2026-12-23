package com.paper.thaleia.data

import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based encryption for exported backups.
 * Format: "THALEIA-ENC1" line, then Base64 of salt (16 bytes) + IV (12 bytes) + AES-GCM ciphertext.
 */
object BackupCrypto {
    private const val HEADER = "THALEIA-ENC1"
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val ITERATIONS = 120_000

    sealed interface DecryptResult {
        data class Success(val plain: String) : DecryptResult
        data object WrongPassphrase : DecryptResult
        data object Invalid : DecryptResult
    }

    fun isEncrypted(text: String): Boolean =
        text.startsWith(HEADER)

    fun encrypt(plain: String, passphrase: CharArray): String {
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val payload = salt + iv + ciphertext
        return HEADER + "\n" + Base64.getEncoder().encodeToString(payload)
    }

    fun decrypt(text: String, passphrase: CharArray): DecryptResult {
        if (!isEncrypted(text)) return DecryptResult.Invalid
        val body = text.substringAfter('\n', "").trim()
        if (body.isEmpty()) return DecryptResult.Invalid
        val payload = try {
            Base64.getDecoder().decode(body)
        } catch (_: IllegalArgumentException) {
            return DecryptResult.Invalid
        }
        if (payload.size <= SALT_BYTES + IV_BYTES) return DecryptResult.Invalid
        val salt = payload.copyOfRange(0, SALT_BYTES)
        val iv = payload.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
        val ciphertext = payload.copyOfRange(SALT_BYTES + IV_BYTES, payload.size)
        return try {
            val key = deriveKey(passphrase, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            DecryptResult.Success(String(cipher.doFinal(ciphertext), Charsets.UTF_8))
        } catch (_: GeneralSecurityException) {
            DecryptResult.WrongPassphrase
        }
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase, salt, ITERATIONS, KEY_BITS)
        try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
