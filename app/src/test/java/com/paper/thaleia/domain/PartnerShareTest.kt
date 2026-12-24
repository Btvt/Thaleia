package com.paper.thaleia.domain

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.paper.thaleia.data.PartnerShareCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PartnerShareTest {
    @Test
    fun encodeDecodeKeepsSelectedCategoriesAndData() {
        val payload = PartnerSharePayload(
            generatedOn = LocalDate.of(2026, 12, 23),
            categories = PartnerShareCategory.entries.toSet(),
            expectedPeriod = LocalDate.of(2027, 1, 3),
            cyclePhase = CyclePhase.LUTEAL,
            cycleDay = 16,
            cyclePhaseDate = LocalDate.of(2026, 12, 23),
            periods = listOf(
                PartnerSharePeriod(LocalDate.of(2026, 10, 23), LocalDate.of(2026, 10, 27)),
                PartnerSharePeriod(LocalDate.of(2026, 11, 21), LocalDate.of(2026, 11, 25)),
            ),
            symptoms = listOf(
                PartnerShareSymptoms(
                    date = LocalDate.of(2026, 12, 23),
                    labels = setOf(LogLabel.CRAMPS, LogLabel.PAIN_3),
                    customLabels = setOf("custom, label"),
                    isPregnancyDay = true,
                ),
            ),
            pregnancyActive = true,
            pregnancyStartDate = LocalDate.of(2026, 10, 1),
            dueDate = LocalDate.of(2027, 7, 9),
            appointments = listOf(
                PartnerShareAppointment(
                    title = "Echo | 2",
                    date = LocalDate.of(2026, 12, 24),
                    time = LocalTime.of(9, 30),
                ),
            ),
            notes = listOf(
                PartnerShareNote(LocalDate.of(2026, 12, 23), "A note with | and = and a café"),
            ),
        )

        val decoded = decodePartnerShare(encodePartnerShare(payload))

        assertEquals(payload, decoded)
    }

    @Test
    fun decodeRejectsInvalidOrEmptyPayload() {
        assertNull(decodePartnerShare("not a partner share"))
        assertNull(decodePartnerShare("THALEIA-PARTNER-1\ngenerated=2026-12-23\ncategories="))
    }

    @Test
    fun qrCodeFitsWithinTheQrCapacity() {
        val qr = PartnerShareCrypto.encode("test payload")
        assertNotNull(qr)
        assertTrue(qr!!.startsWith(PARTNER_SHARE_PREFIX))
        assertTrue(qr.length <= PARTNER_SHARE_MAX_QR_CHARS)
        assertTrue(qr.removePrefix(PARTNER_SHARE_PREFIX).all { it in "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567" })
        assertEquals("test payload", PartnerShareCrypto.decode(qr))
    }

    @Test
    fun qrCodeRejectsInvalidContent() {
        assertNull(PartnerShareCrypto.decode("THS1:not-valid-base32"))
        assertNull(PartnerShareCrypto.decode("plain text"))
    }

    @Test
    fun tooLargePayloadReturnsNull() {
        val random = java.util.Random(42)
        val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val notes = (0 until 90).map { day ->
            PartnerShareNote(
                date = LocalDate.of(2026, 1, 1).plusDays(day.toLong()),
                note = buildString {
                    repeat(MAX_DAY_LOG_NOTE_LENGTH) {
                        append(alphabet[random.nextInt(alphabet.length)])
                    }
                },
            )
        }
        val payload = PartnerSharePayload(
            generatedOn = LocalDate.of(2026, 12, 23),
            categories = setOf(PartnerShareCategory.CUSTOM_NOTES),
            notes = notes,
        )
        assertNull(PartnerShareCrypto.encode(encodePartnerShare(payload)))
    }

    @Test
    fun mergeKeepsLocalDataAndImportsOnlySelectedItems() {
        val localDate = LocalDate.of(2026, 12, 23)
        val earlierDate = LocalDate.of(2026, 12, 22)
        val existing = listOf(
            com.paper.thaleia.data.local.DayEntry(
                date = localDate,
                isPeriodDay = true,
                flowLevel = FlowLevel.HEAVY,
                labels = setOf(LogLabel.HEADACHE),
                note = "my note",
            ),
        )
        val payload = PartnerSharePayload(
            generatedOn = localDate,
            categories = setOf(
                PartnerShareCategory.PERIOD_DATES,
                PartnerShareCategory.SYMPTOMS,
                PartnerShareCategory.CUSTOM_NOTES,
            ),
            periods = listOf(PartnerSharePeriod(earlierDate, localDate)),
            symptoms = listOf(
                PartnerShareSymptoms(
                    date = localDate,
                    labels = setOf(LogLabel.CRAMPS),
                    customLabels = setOf("shared label"),
                    isPregnancyDay = true,
                ),
            ),
            notes = listOf(
                PartnerShareNote(earlierDate, "shared note"),
                PartnerShareNote(localDate, "other note"),
            ),
        )

        val changed = mergePartnerShareEntries(existing, payload).associateBy { it.date }

        val sharedDay = changed[earlierDate]!!
        assertEquals(true, sharedDay.isPeriodDay)
        assertEquals(FlowLevel.MEDIUM, sharedDay.flowLevel)
        assertEquals("shared note", sharedDay.note)

        val keptDay = changed[localDate]!!
        assertEquals(FlowLevel.HEAVY, keptDay.flowLevel)
        assertEquals(setOf(LogLabel.HEADACHE, LogLabel.CRAMPS), keptDay.labels)
        assertEquals(setOf("shared label"), keptDay.customLabels)
        assertEquals(true, keptDay.isPregnancyDay)
        assertEquals("my note", keptDay.note)
    }

    @Test
    fun mergeIgnoresCategoriesThatWereNotShared() {
        val date = LocalDate.of(2026, 12, 23)
        val payload = PartnerSharePayload(
            generatedOn = date,
            categories = setOf(PartnerShareCategory.SYMPTOMS),
            periods = listOf(PartnerSharePeriod(date, date)),
            symptoms = listOf(PartnerShareSymptoms(date, labels = setOf(LogLabel.CALM))),
            notes = listOf(PartnerShareNote(date, "not shared")),
        )

        val changed = mergePartnerShareEntries(emptyList(), payload)

        assertEquals(1, changed.size)
        assertEquals(false, changed.first().isPeriodDay)
        assertEquals(setOf(LogLabel.CALM), changed.first().labels)
        assertNull(changed.first().note)
    }

    @Test
    fun pregnancyDayFlagRoundTripsAndCanShareWithoutLabels() {
        val date = LocalDate.of(2026, 12, 23)
        val payload = PartnerSharePayload(
            generatedOn = date,
            categories = setOf(PartnerShareCategory.SYMPTOMS),
            symptoms = listOf(
                PartnerShareSymptoms(date = date, isPregnancyDay = true),
            ),
        )

        val decoded = decodePartnerShare(encodePartnerShare(payload))
        assertEquals(payload, decoded)
        assertTrue(decoded!!.symptoms.single().isPregnancyDay)

        val changed = mergePartnerShareEntries(
            listOf(com.paper.thaleia.data.local.DayEntry(date = date, isPeriodDay = true)),
            payload,
        ).single()
        assertEquals(true, changed.isPregnancyDay)
        assertEquals(false, changed.isPeriodDay)
    }

    @Test
    fun zxingCanEncodeUpToTheQrLimit() {
        val matrix = QRCodeWriter().encode(
            "A".repeat(PARTNER_SHARE_MAX_QR_CHARS),
            BarcodeFormat.QR_CODE,
            800,
            800,
            mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
            ),
        )
        assertTrue(matrix.width > 0)
    }
}
