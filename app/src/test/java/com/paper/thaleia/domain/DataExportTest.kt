package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DataExportTest {

    private fun date(month: Int, day: Int): LocalDate = LocalDate.of(2025, month, day)

    @Test
    fun `round trip preserves periods day logs and export metadata`() {
        val export = ThaleiaExport(
            formatVersion = 1,
            exportDate = "2025-03-15T10:30:00Z",
            periods = listOf(
                Cycle(date(1, 1), date(1, 5)),
                Cycle(date(1, 29), null),
            ),
            dayLogs = listOf(
                DayLog(
                    date = date(1, 2),
                    symptoms = setOf(Symptom.CRAMPS, Symptom.MOOD_CHANGES),
                    flow = FlowLevel.MEDIUM,
                    note = "Fake \"quoted\" line\nwith \\ and unicode \u00E9 \uD83D\uDE00",
                ),
                DayLog(
                    date = date(1, 3),
                    symptoms = setOf(Symptom.NAUSEA),
                    flow = FlowLevel.NONE,
                    note = null,
                ),
            ),
        )

        val encoded = encodeDataExport(export)
        val decoded = decodeDataExport(encoded)

        assertTrue(encoded.contains("\"formatVersion\": 1"))
        assertTrue(encoded.contains("\"exportDate\": \"2025-03-15T10:30:00Z\""))
        assertEquals(ExportDecodeResult.Success(export), decoded)
    }

    @Test
    fun `empty data round trips`() {
        val export = ThaleiaExport(
            exportDate = "2025-03-15T10:30:00Z",
            periods = emptyList(),
            dayLogs = emptyList(),
        )

        assertEquals(
            ExportDecodeResult.Success(export),
            decodeDataExport(encodeDataExport(export)),
        )
    }

    @Test
    fun `invalid json is rejected`() {
        assertEquals(ExportDecodeResult.InvalidFile, decodeDataExport("not json"))
        assertEquals(ExportDecodeResult.InvalidFile, decodeDataExport(""))
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport("{\"formatVersion\":1,\"exportDate\":\"2025-03-15T10:30:00Z\"}"),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                "{\"formatVersion\":1,\"exportDate\":\"2025-03-15T10:30:00Z\",\"periods\":[],\"dayLogs\":[]} trailing",
            ),
        )
    }

    @Test
    fun `unknown format version is reported separately`() {
        val export = ThaleiaExport(
            formatVersion = 2,
            exportDate = "2025-03-15T10:30:00Z",
            periods = emptyList(),
            dayLogs = emptyList(),
        )

        assertEquals(
            ExportDecodeResult.UnsupportedVersion,
            decodeDataExport(encodeDataExport(export)),
        )
    }

    @Test
    fun `invalid content is rejected`() {
        val validPrefix = "{\"formatVersion\":1,\"exportDate\":\"2025-03-15T10:30:00Z\""
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                validPrefix +
                    ",\"periods\":[{\"startDate\":\"2025-03-05\",\"endDate\":\"2025-03-01\"}],\"dayLogs\":[]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                validPrefix +
                    ",\"periods\":[],\"dayLogs\":[{\"date\":\"2025-03-01\",\"symptoms\":[\"unknown\"],\"flow\":\"none\",\"note\":null}]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                validPrefix +
                    ",\"periods\":[],\"dayLogs\":[{\"date\":\"2025-03-01\",\"symptoms\":[],\"flow\":\"very_heavy\",\"note\":null}]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                validPrefix +
                    ",\"periods\":[],\"dayLogs\":[" +
                    "{\"date\":\"2025-03-01\",\"symptoms\":[],\"flow\":\"none\",\"note\":null}," +
                    "{\"date\":\"2025-03-01\",\"symptoms\":[],\"flow\":\"light\",\"note\":null}]}",
            ),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeDataExport(
                "{\"formatVersion\":1,\"exportDate\":\"not-a-date\",\"periods\":[],\"dayLogs\":[]}",
            ),
        )
    }
}
