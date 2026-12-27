package com.paper.thaleia.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class AutoBackupStoreTest {
    private lateinit var directory: File
    private lateinit var store: AutoBackupStore
    private val passphrase = "correct horse battery"

    @Before
    fun setUp() {
        directory = Files.createTempDirectory("thaleia-auto-backup").toFile()
        store = AutoBackupStore(directory)
    }

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun `save then read returns the saved text`() {
        store.save("Myself", "{\"note\":\"hello\"}", passphrase)

        assertTrue(store.hasBackup())
        assertEquals(
            AutoBackupReadResult.Success("{\"note\":\"hello\"}"),
            store.readLatest(passphrase),
        )
    }

    @Test
    fun `a second save keeps only one backup file per profile`() {
        store.save("Myself", "first", passphrase)
        store.save("Myself", "second", passphrase)

        val files = directory.listFiles().orEmpty().filter { it.isFile }
        assertEquals(1, files.size)
        assertEquals(AutoBackupReadResult.Success("second"), store.readLatest(passphrase))
    }

    @Test
    fun `a new save names the backup with the profile name`() {
        store.save("Myself", "fresh", passphrase)

        val names = directory.listFiles().orEmpty().filter { it.isFile }.map { it.name }
        assertEquals(listOf("thaleia-auto-backup-Myself.thaleia"), names)
    }

    @Test
    fun `each profile keeps its own backup`() {
        store.save("Myself", "mine", passphrase)
        store.save("Partner", "theirs", passphrase)

        val names = directory.listFiles().orEmpty().filter { it.isFile }.map { it.name }.sorted()
        assertEquals(
            listOf("thaleia-auto-backup-Myself.thaleia", "thaleia-auto-backup-Partner.thaleia"),
            names,
        )

        store.deleteForProfile("Myself")
        val remaining = directory.listFiles().orEmpty().filter { it.isFile }.map { it.name }
        assertEquals(listOf("thaleia-auto-backup-Partner.thaleia"), remaining)
    }

    @Test
    fun `read without a backup reports missing`() {
        assertFalse(store.hasBackup())
        assertEquals(AutoBackupReadResult.Missing, store.readLatest(passphrase))
    }

    @Test
    fun `wrong passphrase reports unreadable`() {
        store.save("Myself", "secret", passphrase)

        assertEquals(AutoBackupReadResult.Unreadable, store.readLatest("wrong"))
    }

    @Test
    fun `corrupt backup reports unreadable`() {
        store.save("Myself", "secret", passphrase)
        directory.listFiles()!!.single().writeText("not a thaleia backup", Charsets.UTF_8)

        assertEquals(AutoBackupReadResult.Unreadable, store.readLatest(passphrase))
    }

    @Test
    fun `deleteAll removes the backup`() {
        store.save("Myself", "secret", passphrase)
        store.deleteAll()

        assertFalse(store.hasBackup())
        assertEquals(AutoBackupReadResult.Missing, store.readLatest(passphrase))
    }
}
