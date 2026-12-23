package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ReproductiveEventTest {

    private fun date(month: Int, day: Int): LocalDate = LocalDate.of(2025, month, day)

    @Test
    fun `events are sorted newest first and invalid ranges are removed`() {
        val events = listOf(
            ReproductiveEvent(1, ReproductiveEventType.PERIOD, date(1, 1)),
            ReproductiveEvent(2, ReproductiveEventType.PREGNANCY_LOSS, date(3, 4), date(3, 1)),
            ReproductiveEvent(3, ReproductiveEventType.PREGNANCY, date(2, 1), date(2, 28)),
            ReproductiveEvent(4, ReproductiveEventType.MENOPAUSE, date(3, 4)),
        )

        val normalized = normalizeReproductiveEvents(events)

        assertEquals(listOf(4L, 3L, 1L), normalized.map { it.id })
    }

    @Test
    fun `all stage types survive key round trip`() {
        ReproductiveEventType.entries.forEach { type ->
            assertEquals(type, ReproductiveEventType.fromKey(type.key))
        }
        assertEquals(null, ReproductiveEventType.fromKey("unknown"))
    }

    @Test
    fun `note length limit is defined`() {
        assertEquals(300, MAX_REPRODUCTIVE_EVENT_NOTE_LENGTH)
    }
}
