package com.paper.thaleia.domain

import com.paper.thaleia.data.local.DayEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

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
    fun `csv export round trips day entries with quoting and optional columns`() {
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
                    isPeriodDay = false,
                    isPregnancyDay = true,
                    flowLevel = FlowLevel.LIGHT,
                    labels = setOf(LogLabel.CRAMPS, LogLabel.MOOD_CHANGES),
                    customLabels = setOf("energy", "sleep_quality"),
                    note = "comma, quote \" and\nnew line",
                    weightKg = 60.5f,
                ),
            ),
        )

        val csv = encodeDataCsv(export)

        val lines = csv.lines()
        assertTrue(lines[0].startsWith("#thaleia-csv,1,"))
        assertTrue(lines[1].startsWith("date,isPeriodDay,isPregnancyDay,flow,labels,customLabels,note,weightKg"))
        val result = decodeImportedData(csv) as ExportDecodeResult.Success
        assertEquals(export.dayEntries, result.export.dayEntries)
    }

    @Test
    fun `decodeImportedData accepts json and minimal csv`() {
        val jsonExport = ThaleiaExport(
            exportDate = "2025-03-15T10:30:00Z",
            dayEntries = emptyList(),
        )
        assertEquals(
            ExportDecodeResult.Success(jsonExport),
            decodeImportedData(encodeDataExport(jsonExport)),
        )

        val minimalCsv = "date,isPeriodDay\n2025-01-02,true\n2025-01-03,false\n"
        val result = decodeImportedData(minimalCsv) as ExportDecodeResult.Success
        assertEquals(
            listOf(
                DayEntry(date(1, 2), isPeriodDay = true),
                DayEntry(date(1, 3), isPeriodDay = false),
            ),
            result.export.dayEntries,
        )
    }

    @Test
    fun `reproductive events survive json and csv round trips`() {
        val events = listOf(
            ReproductiveEvent(
                id = 0L,
                type = ReproductiveEventType.PREGNANCY_LOSS,
                startDate = date(2, 10),
                endDate = date(2, 12),
                note = "Note, with comma",
            ),
            ReproductiveEvent(
                id = 0L,
                type = ReproductiveEventType.PERIMENOPAUSE,
                startDate = date(3, 1),
            ),
        )
        val export = ThaleiaExport(
            exportDate = "2025-03-15T10:30:00Z",
            dayEntries = listOf(DayEntry(date(1, 1), isPeriodDay = true)),
            reproductiveEvents = events,
        )

        val expectedEvents = normalizeReproductiveEvents(events)
        val json = decodeImportedData(encodeDataExport(export)) as ExportDecodeResult.Success
        assertEquals(expectedEvents, json.export.reproductiveEvents)
        val csv = decodeImportedData(encodeDataCsv(export)) as ExportDecodeResult.Success
        assertEquals(expectedEvents, csv.export.reproductiveEvents)
        assertEquals(export.dayEntries, csv.export.dayEntries)
    }

    @Test
    fun `csv with invalid values is rejected`() {
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeImportedData("date,isPeriodDay\nnot-a-date,true\n"),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeImportedData("date,isPeriodDay\n2025-01-02,yes\n"),
        )
        assertEquals(
            ExportDecodeResult.InvalidFile,
            decodeImportedData("date,isPeriodDay\n2025-01-02,true\n2025-01-02,false\n"),
        )
        assertEquals(ExportDecodeResult.InvalidFile, decodeImportedData("foo,bar\n1,2\n"))
    }

    @Test
    fun `pregnancy mode state logs and appointments round trip in json`() {
        val export = ThaleiaExport(
            exportDate = "2025-03-15T10:30:00Z",
            dayEntries = listOf(
                DayEntry(date = date(1, 1), isPregnancyDay = true),
            ),
            pregnancyState = PregnancyState(
                active = true,
                dueDate = LocalDate.of(2025, 9, 1),
                startDate = LocalDate.of(2024, 11, 25),
                termWeeks = 41,
                startedOn = LocalDate.of(2024, 12, 1),
                previousPauseTracking = true,
                babyName = "Sam",
                autoAdvancePhase = false,
                manualPhaseIndex = 2,
                phaseEndWeeks = listOf(9, 13, 20, 26, 31, 35, 40),
            ),
            pregnancyLogs = listOf(
                PregnancyLogEntry(
                    date = date(1, 2),
                    symptoms = "tired",
                    weightKg = 61.5f,
                    note = "note with \"quotes\"",
                ),
                PregnancyLogEntry(date = date(1, 3), note = "no weight"),
            ),
            pregnancyAppointments = listOf(
                PregnancyAppointment(
                    id = 0L,
                    title = "Echo",
                    date = date(1, 10),
                    time = LocalTime.of(14, 30),
                    reminder = false,
                ),
                PregnancyAppointment(
                    id = 0L,
                    title = "Blood test",
                    date = date(1, 12),
                ),
            ),
        )

        val encoded = encodeDataExport(export)
        val decoded = decodeDataExport(encoded)

        assertTrue(encoded.contains("\"pregnancyState\""))
        assertTrue(encoded.contains("\"pregnancyLogs\""))
        assertTrue(encoded.contains("\"pregnancyAppointments\""))
        assertEquals(ExportDecodeResult.Success(export), decoded)
    }

    @Test
    fun `version seven json without pregnancy mode still decodes`() {
        val json = """
            {
              "formatVersion": 7,
              "exportDate": "2025-03-15T10:30:00Z",
              "dayEntries": [
                {"date": "2025-01-01", "isPeriodDay": false, "isPregnancyDay": true,
                 "flow": null, "labels": [], "customLabels": [], "note": null, "weightKg": null}
              ],
              "pauseTracking": false,
              "reproductiveEvents": []
            }
        """.trimIndent()

        val result = decodeDataExport(json) as ExportDecodeResult.Success

        assertTrue(result.export.dayEntries.single().isPregnancyDay)
        assertEquals(PregnancyState(), result.export.pregnancyState)
        assertTrue(result.export.pregnancyLogs.isEmpty())
        assertTrue(result.export.pregnancyAppointments.isEmpty())
    }

    @Test
    fun `settings and custom labels round trip in json and csv`() {
        val catalog = CustomLogCatalog(
            categories = listOf(CustomCategory("cc_energy", "Energy")),
            labels = listOf(
                CustomLabel("cl_sleep", "Deep sleep", LogCategory.SLEEP.key),
                CustomLabel("cl_walk", "Long walk", "cc_energy"),
            ),
            hiddenBuiltInLabels = setOf(LogLabel.ACNE),
            hiddenCategoryIds = setOf("cc_energy"),
            labelOrder = mapOf(LogCategory.SLEEP.key to listOf("cl_sleep")),
            categoryOrder = listOf(LogCategory.MOOD.key, "cc_energy"),
        )
        val settings = BackupSettings(
            categoryOrder = normalizeCategoryOrder(listOf(LogCategory.MOOD, LogCategory.FLOW)),
            hiddenCategories = setOf(LogCategory.LIBIDO),
            customLogCatalog = catalog,
            cycleDurationSettings = CycleDurationSettings(
                cycleLengthDays = 30,
                periodDurationDays = 5,
                follicularPhaseDays = 10,
                ovulatoryPhaseDays = 3,
                lutealPhaseDays = 12,
            ),
            showCycleDayNumbers = true,
            showFertileWindow = false,
            showPredictions = false,
            manualCyclePhase = CyclePhase.OVULATORY,
        )
        val export = ThaleiaExport(
            exportDate = "2025-03-15T10:30:00Z",
            dayEntries = listOf(
                DayEntry(
                    date = date(1, 1),
                    isPeriodDay = true,
                    isPregnancyDay = false,
                    flowLevel = FlowLevel.MEDIUM,
                    labels = setOf(LogLabel.CRAMPS),
                    customLabels = setOf("cl_sleep", "cl_walk"),
                    note = "note",
                ),
            ),
            pauseTracking = true,
            reproductiveEvents = listOf(
                ReproductiveEvent(
                    id = 0L,
                    type = ReproductiveEventType.PERIMENOPAUSE,
                    startDate = date(2, 1),
                ),
            ),
            pregnancyState = PregnancyState(
                active = true,
                startDate = date(1, 1),
                dueDate = LocalDate.of(2025, 10, 8),
                babyName = "Sam",
            ),
            pregnancyLogs = listOf(PregnancyLogEntry(date = date(1, 2), note = "log")),
            pregnancyAppointments = listOf(
                PregnancyAppointment(
                    id = 0L,
                    title = "Echo",
                    date = date(1, 10),
                    time = LocalTime.of(14, 30),
                ),
            ),
            backupSettings = settings,
        )

        val json = decodeImportedData(encodeDataExport(export)) as ExportDecodeResult.Success
        val csv = decodeImportedData(encodeDataCsv(export)) as ExportDecodeResult.Success

        for (decoded in listOf(json.export, csv.export)) {
            assertEquals(export.backupSettings, decoded.backupSettings)
            assertEquals(export.pregnancyState, decoded.pregnancyState)
            assertEquals(export.pregnancyLogs, decoded.pregnancyLogs)
            assertEquals(export.pregnancyAppointments, decoded.pregnancyAppointments)
            assertEquals(export.dayEntries, decoded.dayEntries)
            assertEquals(export.reproductiveEvents, decoded.reproductiveEvents)
            assertTrue(decoded.pauseTracking)
        }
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
