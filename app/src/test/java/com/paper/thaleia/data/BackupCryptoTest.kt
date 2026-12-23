package com.paper.thaleia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {
    @Test
    fun encryptThenDecryptReturnsPlainText() {
        val plain = "{\"formatVersion\": 4, \"note\": \"hello\"}"
        val encrypted = BackupCrypto.encrypt(plain, "correct horse".toCharArray())
        assertTrue(BackupCrypto.isEncrypted(encrypted))
        val result = BackupCrypto.decrypt(encrypted, "correct horse".toCharArray())
        assertEquals(BackupCrypto.DecryptResult.Success(plain), result)
    }

    @Test
    fun samePlainTextUsesDifferentSaltAndIv() {
        val first = BackupCrypto.encrypt("data", "passphrase".toCharArray())
        val second = BackupCrypto.encrypt("data", "passphrase".toCharArray())
        assertNotEquals(first, second)
    }

    @Test
    fun wrongPassphraseFails() {
        val encrypted = BackupCrypto.encrypt("secret", "right".toCharArray())
        val result = BackupCrypto.decrypt(encrypted, "wrong".toCharArray())
        assertEquals(BackupCrypto.DecryptResult.WrongPassphrase, result)
    }

    @Test
    fun plainTextIsNotEncrypted() {
        assertFalse(BackupCrypto.isEncrypted("{\"formatVersion\": 4}"))
        assertEquals(
            BackupCrypto.DecryptResult.Invalid,
            BackupCrypto.decrypt("{\"formatVersion\": 4}", "pass".toCharArray()),
        )
    }

    @Test
    fun corruptBodyIsInvalid() {
        val result = BackupCrypto.decrypt("THALEIA-ENC1\nnot-base64!!", "pass".toCharArray())
        assertEquals(BackupCrypto.DecryptResult.Invalid, result)
    }
}
