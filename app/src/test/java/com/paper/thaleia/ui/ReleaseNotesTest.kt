package com.paper.thaleia.ui

import com.paper.thaleia.R
import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseNotesTest {
    @Test
    fun `update from 0_3_0 shows only the current release`() {
        val notes = releaseNotesForUpdate("0.4.0-debug", "0.3.0-debug")

        assertEquals(listOf("0.4.0"), notes.map { it.version })
        assertEquals(R.string.whats_new_body, notes.first().bodyRes)
    }

    @Test
    fun `update from 0_2_0 shows every version between old and new`() {
        val notes = releaseNotesForUpdate("0.3.1", "0.2.0")

        assertEquals(listOf("0.3.1", "0.3.0", "0.2.1"), notes.map { it.version })
        assertEquals(R.string.whats_new_body_030, notes[1].bodyRes)
        assertEquals(R.string.whats_new_body_021, notes[2].bodyRes)
    }

    @Test
    fun `unknown previous version shows all releases up to the current one`() {
        val notes = releaseNotesForUpdate("0.4.0", null)

        assertEquals(
            listOf("0.4.0", "0.3.0", "0.2.1", "0.2.0", "0.1.0", "0.0.1"),
            notes.map { it.version },
        )
    }

    @Test
    fun `current release replaces the matching old release entry`() {
        val notes = releaseNotesForUpdate("0.3.0", "0.2.1")

        assertEquals(listOf("0.3.0"), notes.map { it.version })
        assertEquals(R.string.whats_new_body, notes.first().bodyRes)
    }
}
