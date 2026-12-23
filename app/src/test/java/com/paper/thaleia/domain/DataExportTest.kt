package com.paper.thaleia.domain

import com.paper.thaleia.data.local.DayEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DataExportTest {

    private fun date(month: Int, day: Int): LocalDate = LocalDate.of(2025, month, day)

    @Test
    fun `round trip preserves day entries and export metadata`() {
        val export = ThaleiaExport(
            exportDate = "2025-03-15T10:30:00Z",
            dayEntries = listOf(
                DayEntry(
                    date = date(1, 1),
                    isPeriodDay = true,
                    flowLevel = FlowLevel.MEDIUM,
                ),
                DayEntry(
                    date = date(1, 2),
                    isPeriodDay = true,
                    flowLevel = FlowLevel.LIGHT,
                    labels = setOf(LogLabel.CRAMPS, LogLabel.MOOD_CHANGES),
                    note = "Fake \"quoted\" line\nwith \\ and unicode \u00E9 \uD83D\uDE00",
                ),
                DayEntry(
                    date = date(1, 3),
                    isPeriodDay = false,
                    flowLevel = null,
                    labels = setOf(LogLabel.NAUSEA),
                    note = null,
                ),
                DayEntry(
                    date = date(1, 4),
                    isPeriodDay = false,
                    flowLevel = FlowLevel.NONE,
                    labels = emptySet(),
                    note = "fake note",
                ),
            ),
            pauseTracking = true,
        )

        val encoded = encodeDataExport(export)
        val decoded = decodeDataExport(encoded)

        assertTrue(encoded.contains("\"formatVersion\": $DATA_EXPORT_FORMAT_VERSION"))
        assertTrue(encoded.contains("\"labels\""))
        assertTrue(encoded.contains("\"weightKg\""))
        assertTrue(encoded.contains("\"exportDate\": \"2025-03-15T10:30:00Z\""))
        assertTrue(encoded.contains("\"dayEntries\""))
        assertTrue(encoded.contains("\"isPeriodDay\": true"))
        assertFalse(encoded.contains("\"periods\""))
        assertFalse(encoded.contains("\"dayLogs\""))
        assertEquals(ExportDecodeResult.Success(export), decoded)
    }

    @Test
    fun `empty data round trips`() {
        val export = ThaleiaExport(
            exportDate = "2025-03-15T10:30:00Z",
            dayEntries = emptyList(),
        )

        assertEquals(
            ExportDecodeResult.Success(export),
            decodeDataExport(encodeDataExport(export)),
        )
    }

    @Test
    fun `older format versions convert periods and day logs into day entries`() {
        val legacyJson = """
            {
              "formatVersion": 2,
              "exportDate": "2025-03-15T10:30:00Z",
              "periods": [
                {"startDate": "2025-01-01", "endDate": "2025-01-03"},
                {"startDate": "2025-01-10", "endDate": null}
              ],
              "dayLogs": [
                {
                  "date": "2025-01-02",
                  "symptoms": ["cramps"],
                  "flow": "light",
                  "note": "fake note"
                },
                {
                  "date": "2025-01-05",
                  "symptoms": [],
                  "flow": "none",
                  "note": null
                },
                {
                  "date": "2025-01-10",
                  "symptoms": ["headache"],
                  "flow": null,
                  "note": "open period fake note"
                }
              ],
              "pauseTracking": true
            }
        """.trimIndent()

        val result = decodeDataExport(legacyJson)

        assertEquals(
            ExportDecodeResult.Success(
                ThaleiaExport(
                    formatVersion = DATA_EXPORT_FORMAT_VERSION,
                    exportDate = "2025-03-15T10:30:00Z",
                    periods = listOf(
                        Cycle(date(1, 1), date(1, 3)),
                        Cycle(date(1, 10), null),
                    ),
                    dayLogs = listOf(
                        DayLog(
                            date = date(1, 2),
                            labels = setOf(LogLabel.CRAMPS),
                            flow = FlowLevel.LIGHT,
                            note = "fake note",
                        ),
                        DayLog(
                            date = date(1, 5),
                            labels = emptySet(),
                            flow = FlowLevel.NONE,
                            note = null,
                        ),
                        DayLog(
                            date = date(1, 10),
                            labels = setOf(LogLabel.HEADACHE),
                            flow = FlowLevel.NONE,
                            note = "open period fake note",
                        ),
                    ),
                    pauseTracking = true,
                    dayEntries = listOf(
                        DayEntry(
                            date = date(1, 1),
                            isPeriodDay = true,
                            flowLevel = FlowLevel.MEDIUM,
                        ),
                        DayEntry(
                            date = date(1, 2),
                            isPeriodDay = true,
                            flowLevel = FlowLevel.LIGHT,
                            labels = setOf(LogLabel.CRAMPS),
                            note = "fake note",
                        ),
                        DayEntry(
                            date = date(1, 3),
                            isPeriodDay = true,
                            flowLevel = FlowLevel.MEDIUM,
                        ),
                        DayEntry(
                            date = date(1, 5),
                            isPeriodDay = false,
                            flowLevel = null,
                        ),
                        DayEntry(
                            date = date(1, 10),
                            isPeriodDay = true,
                            flowLevel = FlowLevel.MEDIUM,
                            labels = setOf(LogLabel.HEADACHE),
                            note = "open period fake note",
                        ),
                    ),
                ),
            ),
            result,
        )
    }

    @Test
    fun `version one import has no pause state and converts legacy data`() {
        val legacyJson = """
            {
              "formatVersion": 1,
              "exportDate": "2025-03-15T10:30:00Z",
              "periods": [{"startDate": "2025-02-01", "endDate": "2025-02-02"}],
              "dayLogs": []
            }
        """.trimIndent()

        val result = decodeDataExport(legacyJson) as ExportDecodeResult.Success

        assertFalse(result.export.pauseTracking)
        assertEquals(
            listOf(
                DayEntry(date(2, 1), isPeriodDay = true, flowLevel = FlowLevel.MEDIUM),
                DayEntry(date(2, 2), isPeriodDay = true, flowLevel = FlowLevel.MEDIUM),
            ),
            result.export.dayEntries,
        )
    }

    @Test
    fun `invalid json is rejected`() {
        assertEquals(ExportDecodeResult.InvalidFile, decodeDataExport("not json"))
        assertEquals(ExportDecodeResult.InvalidFile, decodeDataExport(""))
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport("{\"formatVersion\":3,\"exportDate\":\"2025-03-15T10:30:00Z\"}"),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                "{\"formatVersion\":3,\"exportDate\":\"2025-03-15T10:30:00Z\",\"dayEntries\":[]} trailing",
            ),
        )
    }

    @Test
    fun `unknown format version is reported separately`() {
        val futureExport = ThaleiaExport(
            formatVersion = DATA_EXPORT_FORMAT_VERSION + 1,
            exportDate = "2025-03-15T10:30:00Z",
            dayEntries = emptyList(),
        )

        assertEquals(
            ExportDecodeResult.UnsupportedVersion,
            decodeDataExport(encodeDataExport(futureExport)),
        )
        assertEquals(
            ExportDecodeResult.UnsupportedVersion,
            decodeDataExport(
                "{\"formatVersion\":0,\"exportDate\":\"2025-03-15T10:30:00Z\",\"dayEntries\":[]}",
            ),
        )
    }

    @Test
    fun `invalid new format content is rejected`() {
        val prefix = "{\"formatVersion\":3,\"exportDate\":\"2025-03-15T10:30:00Z\""
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                prefix +
                    ",\"dayEntries\":[{\"date\":\"not-a-date\",\"isPeriodDay\":true,\"flow\":\"medium\",\"symptoms\":[],\"note\":null}]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                prefix +
                    ",\"dayEntries\":[{\"date\":\"2025-03-01\",\"isPeriodDay\":\"yes\",\"flow\":\"medium\",\"symptoms\":[],\"note\":null}]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                prefix +
                    ",\"dayEntries\":[{\"date\":\"2025-03-01\",\"isPeriodDay\":false,\"flow\":\"very_heavy\",\"symptoms\":[],\"note\":null}]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                prefix +
                    ",\"dayEntries\":[{\"date\":\"2025-03-01\",\"isPeriodDay\":false,\"flow\":null,\"symptoms\":[\"unknown\"],\"note\":null}]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                prefix +
                    ",\"dayEntries\":[{\"date\":\"2025-03-01\",\"isPeriodDay\":false,\"flow\":null,\"symptoms\":[],\"note\":\"${"x".repeat(MAX_DAY_LOG_NOTE_LENGTH + 1)}\"}]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                prefix +
                    ",\"dayEntries\":[" +
                    "{\"date\":\"2025-03-01\",\"isPeriodDay\":true,\"flow\":\"medium\",\"symptoms\":[],\"note\":null}," +
                    "{\"date\":\"2025-03-01\",\"isPeriodDay\":false,\"flow\":null,\"symptoms\":[],\"note\":null}]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                "{\"formatVersion\":3,\"exportDate\":\"not-a-date\",\"dayEntries\":[]}",
            ),
        )
    }

    @Test
    fun `invalid legacy content is rejected`() {
        val prefix = "{\"formatVersion\":2,\"exportDate\":\"2025-03-15T10:30:00Z\""
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                prefix +
                    ",\"periods\":[{\"startDate\":\"2025-03-05\",\"endDate\":\"2025-03-01\"}],\"dayLogs\":[]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                prefix +
                    ",\"periods\":[],\"dayLogs\":[{\"date\":\"2025-03-01\",\"symptoms\":[\"unknown\"],\"flow\":\"none\",\"note\":null}]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                prefix +
                    ",\"periods\":[],\"dayLogs\":[" +
                    "{\"date\":\"2025-03-01\",\"symptoms\":[],\"flow\":\"none\",\"note\":null}," +
                    "{\"date\":\"2025-03-01\",\"symptoms\":[],\"flow\":\"light\",\"note\":null}]}",
            ),
        )
    }
}
