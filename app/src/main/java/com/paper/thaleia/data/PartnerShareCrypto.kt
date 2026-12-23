package com.paper.thaleia.data

import com.paper.thaleia.domain.PARTNER_SHARE_MAX_QR_CHARS
import com.paper.thaleia.domain.PARTNER_SHARE_PREFIX
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Compresses and encrypts a partner share payload for one QR code.
 * The random key travels in the code so the partner can scan and import in one step.
 * Encryption protects the QR content from casual readers and screenshots, not from
 * someone who captures the code and uses the app to decode it.
 */
object PartnerShareCrypto {
    private const val VERSION: Byte = 1
    private const val KEY_BYTES = 32
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val MAX_PLAIN_BYTES = 64 * 1024
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    /** Returns null when the result does not fit in one QR code. */
    fun encode(plain: String): String? {
        val compressed = gzip(plain.toByteArray(Charsets.UTF_8))
        if (compressed.size > MAX_PLAIN_BYTES) return null
        val random = SecureRandom()
        val key = ByteArray(KEY_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key, "AES"),
            GCMParameterSpec(TAG_BITS, iv),
        )
        val encrypted = cipher.doFinal(compressed)
        val payload = ByteArray(1 + KEY_BYTES + IV_BYTES + encrypted.size)
        payload[0] = VERSION
        key.copyInto(payload, 1)
        iv.copyInto(payload, 1 + KEY_BYTES)
        encrypted.copyInto(payload, 1 + KEY_BYTES + IV_BYTES)
        val content = PARTNER_SHARE_PREFIX + base32Encode(payload)
        return content.takeIf { it.length <= PARTNER_SHARE_MAX_QR_CHARS }
    }

    fun decode(content: String): String? {
        val trimmed = content.trim()
        if (!trimmed.startsWith(PARTNER_SHARE_PREFIX)) return null
        if (trimmed.length > PARTNER_SHARE_MAX_QR_CHARS) return null
        val payload = base32Decode(trimmed.removePrefix(PARTNER_SHARE_PREFIX)) ?: return null
        val headerSize = 1 + KEY_BYTES + IV_BYTES
        if (payload.size <= headerSize || payload[0] != VERSION) return null
        val key = payload.copyOfRange(1, 1 + KEY_BYTES)
        val iv = payload.copyOfRange(1 + KEY_BYTES, headerSize)
        val encrypted = payload.copyOfRange(headerSize, payload.size)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(TAG_BITS, iv),
            )
            val compressed = cipher.doFinal(encrypted)
            val plain = gunzip(compressed) ?: return null
            String(plain, Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun gzip(data: ByteArray): ByteArray {
        val output = ByteArrayOutputStream()
        GZIPOutputStream(output).use { it.write(data) }
        return output.toByteArray()
    }

    private fun gunzip(data: ByteArray): ByteArray? {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        try {
            GZIPInputStream(ByteArrayInputStream(data)).use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    if (output.size() + read > MAX_PLAIN_BYTES) return null
                    output.write(buffer, 0, read)
                }
            }
        } catch (_: Exception) {
            return null
        }
        return output.toByteArray()
    }

    private fun base32Encode(data: ByteArray): String {
        val output = StringBuilder((data.size * 8 + 4) / 5)
        var buffer = 0
        var bitsLeft = 0
        data.forEach { byte ->
            buffer = (buffer shl 8) or (byte.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                output.append(ALPHABET[(buffer shr (bitsLeft - 5)) and 0x1F])
                bitsLeft -= 5
            }
        }
        if (bitsLeft > 0) {
            output.append(ALPHABET[(buffer shl (5 - bitsLeft)) and 0x1F])
        }
        return output.toString()
    }

    private fun base32Decode(text: String): ByteArray? {
        if (text.isEmpty()) return null
        val output = ByteArrayOutputStream(text.length * 5 / 8 + 1)
        var buffer = 0
        var bitsLeft = 0
        text.forEach { char ->
            val value = ALPHABET.indexOf(char)
            if (value < 0) return null
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                output.write((buffer shr (bitsLeft - 8)) and 0xFF)
                bitsLeft -= 8
            }
        }
        return output.toByteArray()
    }
}
