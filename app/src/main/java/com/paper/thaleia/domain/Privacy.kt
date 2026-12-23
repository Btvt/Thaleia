package com.paper.thaleia.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

const val MIN_PIN_LENGTH = 4
const val MAX_PIN_LENGTH = 6
const val PIN_HASH_ITERATIONS = 120_000

enum class AutoLockTimeout(val key: String, val delayMillis: Long) {
    IMMEDIATELY("immediately", 0L),
    ONE_MINUTE("1m", 60_000L),
    FIVE_MINUTES("5m", 300_000L),
    FIFTEEN_MINUTES("15m", 900_000L);

    companion object {
        fun fromKey(key: String?): AutoLockTimeout =
            entries.firstOrNull { it.key == key } ?: ONE_MINUTE
    }
}

data class PrivacySettings(
    val appLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val pinHash: String? = null,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.ONE_MINUTE,
    val disableScreenshots: Boolean = false,
) {
    val hasPin: Boolean
        get() = !pinHash.isNullOrBlank()

    val canLock: Boolean
        get() = biometricEnabled || hasPin

    val isLockActive: Boolean
        get() = appLockEnabled && canLock
}

fun isValidPin(pin: String): Boolean =
    pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH && pin.all { it.isDigit() }

fun createPinHash(pin: String, random: SecureRandom = SecureRandom()): String {
    val salt = ByteArray(16).also(random::nextBytes)
    val hash = derivePinHash(pin, salt)
    val encoder = Base64.getEncoder()
    return encoder.encodeToString(salt) + ":" + encoder.encodeToString(hash)
}

fun verifyPin(pin: String, stored: String): Boolean {
    val parts = stored.split(':')
    if (parts.size != 2) return false
    return try {
        val decoder = Base64.getDecoder()
        val salt = decoder.decode(parts[0])
        val expected = decoder.decode(parts[1])
        MessageDigest.isEqual(expected, derivePinHash(pin, salt))
    } catch (_: IllegalArgumentException) {
        false
    }
}

private fun derivePinHash(pin: String, salt: ByteArray): ByteArray =
    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(
            PBEKeySpec(pin.toCharArray(), salt, PIN_HASH_ITERATIONS, 256),
        )
        .encoded
