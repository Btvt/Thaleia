package com.paper.thaleia.domain

import com.paper.thaleia.data.local.DayEntry
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

const val DATA_EXPORT_FORMAT_VERSION = 9
private const val FIRST_DAY_ENTRY_EXPORT_VERSION = 3
private const val FIRST_LABEL_EXPORT_VERSION = 4
private const val FIRST_CUSTOM_LABEL_EXPORT_VERSION = 5
private const val FIRST_PREGNANCY_DAY_EXPORT_VERSION = 6
private const val FIRST_REPRODUCTIVE_EVENTS_EXPORT_VERSION = 7
private const val FIRST_PREGNANCY_MODE_EXPORT_VERSION = 8
private const val FIRST_BACKUP_SETTINGS_EXPORT_VERSION = 9
private const val CSV_META_PREFIX = "#thaleia-csv,1,"

/** Settings that change how the exported days look and calculate on the receiver. */
data class BackupSettings(
    val categoryOrder: List<LogCategory> = DEFAULT_LOG_CATEGORY_ORDER,
    val hiddenCategories: Set<LogCategory> = DEFAULT_HIDDEN_CATEGORIES,
    val customLogCatalog: CustomLogCatalog =
        CustomLogCatalog(hiddenBuiltInLabels = DEFAULT_HIDDEN_BUILT_IN_LABELS),
    val cycleDurationSettings: CycleDurationSettings = CycleDurationSettings(),
    val showCycleDayNumbers: Boolean = false,
    val showFertileWindow: Boolean = true,
    val showPredictions: Boolean = true,
    val manualCyclePhase: CyclePhase? = null,
)

data class ThaleiaExport(
    val formatVersion: Int = DATA_EXPORT_FORMAT_VERSION,
    val exportDate: String,
    val periods: List<Cycle> = emptyList(),
    val dayLogs: List<DayLog> = emptyList(),
    val pauseTracking: Boolean = false,
    val dayEntries: List<DayEntry> = emptyList(),
    val reproductiveEvents: List<ReproductiveEvent> = emptyList(),
    val pregnancyState: PregnancyState = PregnancyState(),
    val pregnancyLogs: List<PregnancyLogEntry> = emptyList(),
    val pregnancyAppointments: List<PregnancyAppointment> = emptyList(),
    val backupSettings: BackupSettings = BackupSettings(),
) {
    val periodCount: Int
        get() = groupPeriodDays(
            dayEntries
                .filter { it.isPeriodDay }
                .mapTo(mutableSetOf()) { it.date },
        ).size

    val dayLogCount: Int
        get() = dayEntries.count { entry ->
            entry.isPregnancyDay ||
            entry.labels.isNotEmpty() ||
                entry.customLabels.isNotEmpty() ||
                entry.note != null ||
                entry.weightKg != null ||
                (entry.flowLevel != null &&
                    entry.flowLevel != FlowLevel.NONE &&
                    !(entry.isPeriodDay && entry.flowLevel == FlowLevel.MEDIUM))
        }
}

sealed interface ExportDecodeResult {
    data class Success(val export: ThaleiaExport) : ExportDecodeResult
    data object InvalidFile : ExportDecodeResult
    data object UnsupportedVersion : ExportDecodeResult
}

fun encodeDataExport(export: ThaleiaExport): String {
    val dayEntries = export.resolvedDayEntries()
    val json = StringBuilder()
    json.append("{\n")
    json.append("  \"formatVersion\": ").append(export.formatVersion).append(",\n")
    json.append("  \"exportDate\": ").appendJsonString(export.exportDate).append(",\n")
    json.append("  \"dayEntries\": [")
    if (dayEntries.isNotEmpty()) {
        json.append('\n')
        dayEntries.forEachIndexed { index, entry ->
            json.append("    {\n")
            json.append("      \"date\": ").appendJsonString(entry.date.toString()).append(",\n")
            json.append("      \"isPeriodDay\": ").append(entry.isPeriodDay).append(",\n")
            json.append("      \"isPregnancyDay\": ").append(entry.isPregnancyDay).append(",\n")
            json.append("      \"flow\": ")
            if (entry.flowLevel == null) {
                json.append("null")
            } else {
                json.appendJsonString(entry.flowLevel.key)
            }
            json.append(",\n")
            json.append("      \"labels\": [")
            entry.labels.sortedBy { it.key }.forEachIndexed { labelIndex, label ->
                if (labelIndex > 0) json.append(", ")
                json.appendJsonString(label.key)
            }
            json.append("],\n")
            json.append("      \"customLabels\": [")
            entry.customLabels.sorted().forEachIndexed { labelIndex, label ->
                if (labelIndex > 0) json.append(", ")
                json.appendJsonString(label)
            }
            json.append("],\n")
            json.append("      \"note\": ")
            if (entry.note == null) {
                json.append("null")
            } else {
                json.appendJsonString(entry.note)
            }
            json.append(",\n")
            json.append("      \"weightKg\": ")
            if (entry.weightKg == null) {
                json.append("null")
            } else {
                json.append(entry.weightKg)
            }
            json.append("\n    }")
            if (index < dayEntries.lastIndex) json.append(',')
            json.append('\n')
        }
        json.append("  ")
    }
    json.append("],\n")
    json.append("  \"pauseTracking\": ").append(export.pauseTracking.toString()).append(",\n")
    json.append("  \"reproductiveEvents\": [")
    if (export.reproductiveEvents.isNotEmpty()) {
        json.append('\n')
        export.reproductiveEvents.forEachIndexed { index, event ->
            json.append("    {\n")
            json.append("      \"type\": ").appendJsonString(event.type.key).append(",\n")
            json.append("      \"startDate\": ").appendJsonString(event.startDate.toString()).append(",\n")
            json.append("      \"endDate\": ")
            if (event.endDate == null) {
                json.append("null")
            } else {
                json.appendJsonString(event.endDate.toString())
            }
            json.append(",\n")
            json.append("      \"note\": ").appendJsonString(event.note).append("\n")
            json.append("    }")
            if (index < export.reproductiveEvents.lastIndex) json.append(',')
            json.append('\n')
        }
        json.append("  ")
    }
    json.append("  ]")
    if (export.formatVersion >= FIRST_PREGNANCY_MODE_EXPORT_VERSION) {
        json.append(",\n")
        appendPregnancyExport(json, export)
    }
    if (export.formatVersion >= FIRST_BACKUP_SETTINGS_EXPORT_VERSION) {
        json.append(",\n")
        appendSettingsExport(json, export.backupSettings)
    }
    json.append("\n}\n")
    return json.toString()
}

private fun appendSettingsExport(json: StringBuilder, settings: BackupSettings) {
    json.append("  \"settings\": {\n")
    json.append("    \"categoryOrder\": [")
    settings.categoryOrder.forEachIndexed { index, category ->
        if (index > 0) json.append(", ")
        json.appendJsonString(category.key)
    }
    json.append("],\n")
    json.append("    \"hiddenCategories\": [")
    settings.hiddenCategories.sortedBy { it.ordinal }.forEachIndexed { index, category ->
        if (index > 0) json.append(", ")
        json.appendJsonString(category.key)
    }
    json.append("],\n")
    json.append("    \"customLogCatalog\": ")
    json.appendJsonString(encodeCustomLogCatalog(settings.customLogCatalog))
    json.append(",\n")
    val durations = settings.cycleDurationSettings
    json.append("    \"cycleDurationSettings\": {\n")
    json.append("      \"cycleLengthDays\": ").append(durations.cycleLengthDays?.toString() ?: "null").append(",\n")
    json.append("      \"periodDurationDays\": ").append(durations.periodDurationDays?.toString() ?: "null").append(",\n")
    json.append("      \"follicularPhaseDays\": ").append(durations.follicularPhaseDays?.toString() ?: "null").append(",\n")
    json.append("      \"ovulatoryPhaseDays\": ").append(durations.ovulatoryPhaseDays?.toString() ?: "null").append(",\n")
    json.append("      \"lutealPhaseDays\": ").append(durations.lutealPhaseDays?.toString() ?: "null").append("\n")
    json.append("    },\n")
    json.append("    \"showCycleDayNumbers\": ").append(settings.showCycleDayNumbers).append(",\n")
    json.append("    \"showFertileWindow\": ").append(settings.showFertileWindow).append(",\n")
    json.append("    \"showPredictions\": ").append(settings.showPredictions).append(",\n")
    json.append("    \"manualCyclePhase\": ")
    json.appendNullableJsonString(settings.manualCyclePhase?.name)
    json.append("\n")
    json.append("  }")
}

private fun appendPregnancyExport(json: StringBuilder, export: ThaleiaExport) {
    val state = export.pregnancyState
    json.append("  \"pregnancyState\": {\n")
    json.append("    \"active\": ").append(state.active).append(",\n")
    json.append("    \"dueDate\": ")
    json.appendNullableJsonString(state.dueDate?.toString())
    json.append(",\n")
    json.append("    \"startDate\": ")
    json.appendNullableJsonString(state.startDate?.toString())
    json.append(",\n")
    json.append("    \"termWeeks\": ").append(state.termWeeks).append(",\n")
    json.append("    \"startedOn\": ")
    json.appendNullableJsonString(state.startedOn?.toString())
    json.append(",\n")
    json.append("    \"endedOn\": ")
    json.appendNullableJsonString(state.endedOn?.toString())
    json.append(",\n")
    json.append("    \"previousPauseTracking\": ").append(state.previousPauseTracking).append(",\n")
    json.append("    \"babyName\": ").appendJsonString(state.babyName).append(",\n")
    json.append("    \"autoAdvancePhase\": ").append(state.autoAdvancePhase).append(",\n")
    json.append("    \"manualPhaseIndex\": ").append(state.manualPhaseIndex).append(",\n")
    json.append("    \"phaseEndWeeks\": [")
    state.phaseEndWeeks.forEachIndexed { index, week ->
        if (index > 0) json.append(", ")
        json.append(week)
    }
    json.append("]\n")
    json.append("  },\n")

    json.append("  \"pregnancyLogs\": [")
    if (export.pregnancyLogs.isNotEmpty()) {
        json.append('\n')
        export.pregnancyLogs.forEachIndexed { index, log ->
            json.append("    {\n")
            json.append("      \"date\": ").appendJsonString(log.date.toString()).append(",\n")
            json.append("      \"symptoms\": ").appendJsonString(log.symptoms).append(",\n")
            json.append("      \"weightKg\": ")
            if (log.weightKg == null) json.append("null") else json.append(log.weightKg)
            json.append(",\n")
            json.append("      \"note\": ").appendJsonString(log.note).append("\n")
            json.append("    }")
            if (index < export.pregnancyLogs.lastIndex) json.append(',')
            json.append('\n')
        }
        json.append("  ")
    }
    json.append("],\n")

    json.append("  \"pregnancyAppointments\": [")
    if (export.pregnancyAppointments.isNotEmpty()) {
        json.append('\n')
        export.pregnancyAppointments.forEachIndexed { index, appointment ->
            json.append("    {\n")
            json.append("      \"title\": ").appendJsonString(appointment.title).append(",\n")
            json.append("      \"date\": ").appendJsonString(appointment.date.toString()).append(",\n")
            json.append("      \"time\": ").appendJsonString(appointment.time.toString()).append(",\n")
            json.append("      \"reminder\": ").append(appointment.reminder).append("\n")
            json.append("    }")
            if (index < export.pregnancyAppointments.lastIndex) json.append(',')
            json.append('\n')
        }
        json.append("  ")
    }
    json.append("]")
}

private const val CSV_HEADER =
    "date,isPeriodDay,isPregnancyDay,flow,labels,customLabels,note,weightKg," +
        "eventType,eventStartDate,eventEndDate,eventNote"

fun encodeDataCsv(export: ThaleiaExport): String {
    val dayEntries = export.resolvedDayEntries()
    val csv = StringBuilder()
    val metaExport = export.copy(
        dayEntries = emptyList(),
        reproductiveEvents = emptyList(),
        periods = emptyList(),
        dayLogs = emptyList(),
    )
    csv.append(CSV_META_PREFIX)
        .append(URLEncoder.encode(encodeDataExport(metaExport), "UTF-8"))
        .append('\n')
    csv.append(CSV_HEADER).append('\n')
    dayEntries.forEach { entry ->
        csv.append(csvField(entry.date.toString())).append(',')
        csv.append(entry.isPeriodDay).append(',')
        csv.append(entry.isPregnancyDay).append(',')
        csv.append(csvField(entry.flowLevel?.key.orEmpty())).append(',')
        csv.append(csvField(entry.labels.sortedBy { it.key }.joinToString(";") { it.key })).append(',')
        csv.append(csvField(entry.customLabels.sorted().joinToString(";"))).append(',')
        csv.append(csvField(entry.note.orEmpty())).append(',')
        csv.append(entry.weightKg?.toString().orEmpty())
        csv.append(",,,,\n")
    }
    export.reproductiveEvents.forEach { event ->
        val fields = listOf(
            "",
            "false",
            "false",
            "",
            "",
            "",
            "",
            "",
            event.type.key,
            event.startDate.toString(),
            event.endDate?.toString().orEmpty(),
            event.note,
        )
        csv.append(fields.joinToString(",") { csvField(it) }).append('\n')
    }
    return csv.toString()
}

fun decodeDataCsv(text: String): ExportDecodeResult {
    val clean = text.removePrefix("\uFEFF")
    var metaText: String? = null
    var bodyStart = 0
    while (bodyStart < clean.length) {
        val lineEnd = clean.indexOf('\n', bodyStart)
        val next = if (lineEnd < 0) clean.length else lineEnd + 1
        val line = clean.substring(bodyStart, if (lineEnd < 0) clean.length else lineEnd).trimEnd('\r')
        if (line.startsWith(CSV_META_PREFIX)) {
            metaText = line.removePrefix(CSV_META_PREFIX)
            bodyStart = next
            continue
        }
        if (line.startsWith("#")) {
            bodyStart = next
            continue
        }
        break
    }
    val meta = metaText?.let { encoded ->
        val json = try {
            URLDecoder.decode(encoded, "UTF-8")
        } catch (_: IllegalArgumentException) {
            return ExportDecodeResult.InvalidFile
        }
        when (val decoded = decodeDataExport(json)) {
            is ExportDecodeResult.Success -> decoded.export
            else -> return ExportDecodeResult.InvalidFile
        }
    }
    val rows = try {
        parseCsvRows(clean.substring(bodyStart))
    } catch (_: InvalidBackupException) {
        return ExportDecodeResult.InvalidFile
    }
    if (rows.isEmpty()) return ExportDecodeResult.InvalidFile
    val header = rows.first().map { it.trim().lowercase() }
    val dateIndex = header.indexOf("date")
    val periodIndex = header.indexOf("isperiodday")
    if (dateIndex < 0 || periodIndex < 0) return ExportDecodeResult.InvalidFile
    val pregnancyIndex = header.indexOf("ispregnancyday")
    val flowIndex = header.indexOf("flow")
    val labelsIndex = header.indexOf("labels")
    val customLabelsIndex = header.indexOf("customlabels")
    val noteIndex = header.indexOf("note")
    val weightIndex = header.indexOf("weightkg")
    val eventTypeIndex = header.indexOf("eventtype")
    val eventStartIndex = header.indexOf("eventstartdate")
    val eventEndIndex = header.indexOf("eventenddate")
    val eventNoteIndex = header.indexOf("eventnote")

    return try {
        val seenDates = mutableSetOf<LocalDate>()
        val dayEntries = mutableListOf<DayEntry>()
        val reproductiveEvents = mutableListOf<ReproductiveEvent>()
        rows.drop(1).filter { row -> row.any { it.isNotBlank() } }.forEach { row ->
            fun value(index: Int): String = row.getOrNull(index)?.trim().orEmpty()
            val eventTypeRaw = if (eventTypeIndex >= 0) value(eventTypeIndex) else ""
            if (eventTypeRaw.isNotEmpty()) {
                val type = ReproductiveEventType.fromKey(eventTypeRaw)
                    ?.takeIf { it.key == eventTypeRaw }
                    ?: throw InvalidBackupException()
                if (eventStartIndex < 0) throw InvalidBackupException()
                val startDate = parseLocalDate(value(eventStartIndex))
                val endRaw = if (eventEndIndex >= 0) value(eventEndIndex) else ""
                val endDate = if (endRaw.isEmpty()) null else parseLocalDate(endRaw)
                if (endDate != null && endDate.isBefore(startDate)) throw InvalidBackupException()
                val eventNote = if (eventNoteIndex >= 0) value(eventNoteIndex) else ""
                if (eventNote.length > MAX_REPRODUCTIVE_EVENT_NOTE_LENGTH) {
                    throw InvalidBackupException()
                }
                reproductiveEvents += ReproductiveEvent(
                    id = 0L,
                    type = type,
                    startDate = startDate,
                    endDate = endDate,
                    note = eventNote,
                )
                return@forEach
            }
            val date = parseLocalDate(value(dateIndex))
            if (!seenDates.add(date)) throw InvalidBackupException()
            val isPeriodDay = parseCsvBoolean(value(periodIndex))
            val isPregnancyDay = if (pregnancyIndex >= 0) {
                parseCsvBoolean(value(pregnancyIndex))
            } else {
                false
            }
            val flowRaw = if (flowIndex >= 0) value(flowIndex) else ""
            val flow = if (flowRaw.isEmpty()) {
                null
            } else {
                FlowLevel.fromKey(flowRaw)?.takeIf { it.key == flowRaw }
                    ?: throw InvalidBackupException()
            }
            val labels = if (labelsIndex >= 0) {
                parseCsvLabels(value(labelsIndex))
            } else {
                emptySet()
            }
            val customLabels = if (customLabelsIndex >= 0) {
                parseCsvCustomLabels(value(customLabelsIndex))
            } else {
                emptySet()
            }
            val note = if (noteIndex >= 0) {
                value(noteIndex).takeIf { it.isNotEmpty() }?.also {
                    if (it.length > MAX_DAY_LOG_NOTE_LENGTH) throw InvalidBackupException()
                }
            } else {
                null
            }
            val weightRaw = if (weightIndex >= 0) value(weightIndex) else ""
            val weightKg = if (weightRaw.isEmpty()) {
                null
            } else {
                val parsed = weightRaw.toFloatOrNull() ?: throw InvalidBackupException()
                normalizeWeightKg(parsed)?.takeIf { it == parsed } ?: throw InvalidBackupException()
            }
            dayEntries += DayEntry(
                date = date,
                isPeriodDay = isPeriodDay,
                isPregnancyDay = isPregnancyDay,
                flowLevel = flow,
                labels = labels,
                note = note,
                weightKg = weightKg,
                customLabels = customLabels,
            )
        }
        ExportDecodeResult.Success(
            ThaleiaExport(
                formatVersion = DATA_EXPORT_FORMAT_VERSION,
                exportDate = meta?.exportDate ?: Instant.now().toString(),
                pauseTracking = meta?.pauseTracking ?: false,
                dayEntries = dayEntries,
                reproductiveEvents = normalizeReproductiveEvents(reproductiveEvents),
                pregnancyState = meta?.pregnancyState ?: PregnancyState(),
                pregnancyLogs = meta?.pregnancyLogs.orEmpty(),
                pregnancyAppointments = meta?.pregnancyAppointments.orEmpty(),
                backupSettings = meta?.backupSettings ?: BackupSettings(),
            ),
        )
    } catch (_: InvalidBackupException) {
        ExportDecodeResult.InvalidFile
    } catch (_: DateTimeParseException) {
        ExportDecodeResult.InvalidFile
    }
}

/** Decodes a JSON backup or a CSV file. */
fun decodeImportedData(text: String): ExportDecodeResult {
    val trimmed = text.trimStart()
    return when {
        trimmed.startsWith("{") -> decodeDataExport(text)
        trimmed.lines().firstOrNull()?.lowercase()?.startsWith("date,") == true -> decodeDataCsv(text)
        else -> decodeDataCsv(text)
    }
}

private fun csvField(value: String): String =
    if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }

private fun parseCsvBoolean(value: String): Boolean = when (value.lowercase()) {
    "true" -> true
    "false" -> false
    else -> throw InvalidBackupException()
}

private fun parseCsvLabels(value: String): Set<LogLabel> =
    value.split(';')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapTo(mutableSetOf()) { key ->
            LogLabel.fromKey(key)?.takeIf { it.key == key } ?: throw InvalidBackupException()
        }

private fun parseCsvCustomLabels(value: String): Set<String> =
    value.split(';')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapTo(mutableSetOf()) { key ->
            if (!CUSTOM_LABEL_KEY_PATTERN.matches(key)) throw InvalidBackupException()
            key
        }

private fun parseCsvRows(text: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val field = StringBuilder()
    var inQuotes = false
    var index = 0
    val clean = text.removePrefix("\uFEFF")
    while (index < clean.length) {
        val char = clean[index]
        if (inQuotes) {
            if (char == '"') {
                if (index + 1 < clean.length && clean[index + 1] == '"') {
                    field.append('"')
                    index++
                } else {
                    inQuotes = false
                }
            } else {
                field.append(char)
            }
        } else {
            when (char) {
                '"' -> inQuotes = true
                ',' -> {
                    row.add(field.toString())
                    field.clear()
                }
                '\r' -> Unit
                '\n' -> {
                    row.add(field.toString())
                    field.clear()
                    rows.add(row)
                    row = mutableListOf()
                }
                else -> field.append(char)
            }
        }
        index++
    }
    if (inQuotes) throw InvalidBackupException()
    if (field.isNotEmpty() || row.isNotEmpty()) {
        row.add(field.toString())
        rows.add(row)
    }
    return rows
}

fun decodeDataExport(text: String): ExportDecodeResult {
    val root = try {
        JsonParser(text).parse()
    } catch (e: JsonParseException) {
        return ExportDecodeResult.InvalidFile
    }
    if (root !is JsonValue.ObjectValue) return ExportDecodeResult.InvalidFile

    val versionValue = root.fields["formatVersion"] as? JsonValue.NumberValue
        ?: return ExportDecodeResult.InvalidFile
    if (!INTEGER_PATTERN.matches(versionValue.raw)) return ExportDecodeResult.InvalidFile
    val version = versionValue.raw.toIntOrNull() ?: return ExportDecodeResult.UnsupportedVersion
    if (version !in 1..DATA_EXPORT_FORMAT_VERSION) return ExportDecodeResult.UnsupportedVersion

    val pauseTracking = when {
        version >= 2 -> {
            val pauseTrackingValue = root.fields["pauseTracking"]
            when (pauseTrackingValue) {
                null, JsonValue.NullValue -> false
                is JsonValue.BooleanValue -> pauseTrackingValue.value
                else -> return ExportDecodeResult.InvalidFile
            }
        }
        else -> false
    }

    return try {
        val export = if (version >= FIRST_DAY_ENTRY_EXPORT_VERSION) {
            decodeDayEntryBackup(root, pauseTracking, version)
        } else {
            val legacy = decodeLegacyBackup(root, pauseTracking)
            legacy.copy(
                dayEntries = convertLegacyToDayEntries(legacy.periods, legacy.dayLogs),
            )
        }
        val withPregnancy = if (version >= FIRST_PREGNANCY_MODE_EXPORT_VERSION) {
            decodePregnancyExport(root).let { (state, logs, appointments) ->
                export.copy(
                    pregnancyState = state,
                    pregnancyLogs = logs,
                    pregnancyAppointments = appointments,
                )
            }
        } else {
            export
        }
        val withSettings = if (version >= FIRST_BACKUP_SETTINGS_EXPORT_VERSION) {
            withPregnancy.copy(backupSettings = parseBackupSettings(root.fields["settings"]))
        } else {
            withPregnancy
        }
        ExportDecodeResult.Success(withSettings)
    } catch (e: InvalidBackupException) {
        ExportDecodeResult.InvalidFile
    }
}

private fun decodeDayEntryBackup(
    root: JsonValue.ObjectValue,
    pauseTracking: Boolean,
    version: Int,
): ThaleiaExport {
    val exportDate = parseExportDate(root)
    val entriesArray = root.fields["dayEntries"] as? JsonValue.ArrayValue
        ?: throw InvalidBackupException()
    val seenDates = mutableSetOf<LocalDate>()
    val dayEntries = entriesArray.items.map { value ->
        val entry = value as? JsonValue.ObjectValue ?: throw InvalidBackupException()
        val date = parseLocalDate(entry.requiredString("date"))
        if (!seenDates.add(date)) throw InvalidBackupException()
        val isPeriodDay = (entry.fields["isPeriodDay"] as? JsonValue.BooleanValue)?.value
            ?: throw InvalidBackupException()
        val flow = when (val flowValue = entry.fields["flow"]) {
            null, JsonValue.NullValue -> null
            is JsonValue.StringValue -> FlowLevel.fromKey(flowValue.value)
                ?.takeIf { it.key == flowValue.value }
                ?: throw InvalidBackupException()
            else -> throw InvalidBackupException()
        }
        val hasLabelsField = version >= FIRST_LABEL_EXPORT_VERSION
        DayEntry(
            date = date,
            isPeriodDay = isPeriodDay,
            isPregnancyDay = if (version >= FIRST_PREGNANCY_DAY_EXPORT_VERSION) {
                (entry.fields["isPregnancyDay"] as? JsonValue.BooleanValue)?.value
                    ?: throw InvalidBackupException()
            } else {
                false
            },
            flowLevel = flow,
            labels = parseLabels(
                entry = entry,
                field = if (hasLabelsField) "labels" else "symptoms",
            ),
            note = parseNote(entry),
            weightKg = if (hasLabelsField) parseWeightKg(entry) else null,
            customLabels = if (version >= FIRST_CUSTOM_LABEL_EXPORT_VERSION) {
                parseCustomLabels(entry)
            } else {
                emptySet()
            },
        )
    }
    return ThaleiaExport(
        formatVersion = DATA_EXPORT_FORMAT_VERSION,
        exportDate = exportDate,
        dayEntries = dayEntries,
        pauseTracking = pauseTracking,
        reproductiveEvents = if (version >= FIRST_REPRODUCTIVE_EVENTS_EXPORT_VERSION) {
            parseReproductiveEvents(root)
        } else {
            emptyList()
        },
    )
}

private fun parseReproductiveEvents(root: JsonValue.ObjectValue): List<ReproductiveEvent> {
    val raw = root.fields["reproductiveEvents"] ?: return emptyList()
    val array = raw as? JsonValue.ArrayValue ?: throw InvalidBackupException()
    return array.items.map { value ->
        val event = value as? JsonValue.ObjectValue ?: throw InvalidBackupException()
        val typeKey = event.requiredString("type")
        val type = ReproductiveEventType.fromKey(typeKey)?.takeIf { it.key == typeKey }
            ?: throw InvalidBackupException()
        val startDate = parseLocalDate(event.requiredString("startDate"))
        val endDate = when (val endValue = event.fields["endDate"]) {
            null, JsonValue.NullValue -> null
            is JsonValue.StringValue -> parseLocalDate(endValue.value)
            else -> throw InvalidBackupException()
        }
        if (endDate != null && endDate.isBefore(startDate)) throw InvalidBackupException()
        val note = when (val noteValue = event.fields["note"]) {
            null, JsonValue.NullValue -> ""
            is JsonValue.StringValue -> noteValue.value.also {
                if (it.length > MAX_REPRODUCTIVE_EVENT_NOTE_LENGTH) throw InvalidBackupException()
            }
            else -> throw InvalidBackupException()
        }
        ReproductiveEvent(
            id = 0L,
            type = type,
            startDate = startDate,
            endDate = endDate,
            note = note,
        )
    }.let(::normalizeReproductiveEvents)
}

private fun decodeLegacyBackup(
    root: JsonValue.ObjectValue,
    pauseTracking: Boolean,
): ThaleiaExport {
    val exportDate = parseExportDate(root)

    val periodsArray = root.fields["periods"] as? JsonValue.ArrayValue
        ?: throw InvalidBackupException()
    val periods = periodsArray.items.map { value ->
        val period = value as? JsonValue.ObjectValue ?: throw InvalidBackupException()
        val startDate = parseLocalDate(period.requiredString("startDate"))
        val endDateValue = period.fields["endDate"]
        val endDate = when (endDateValue) {
            null, JsonValue.NullValue -> null
            is JsonValue.StringValue -> parseLocalDate(endDateValue.value)
            else -> throw InvalidBackupException()
        }
        if (endDate != null && endDate.isBefore(startDate)) throw InvalidBackupException()
        Cycle(startDate = startDate, endDate = endDate)
    }

    val dayLogsArray = root.fields["dayLogs"] as? JsonValue.ArrayValue
        ?: throw InvalidBackupException()
    val seenDates = mutableSetOf<LocalDate>()
    val dayLogs = dayLogsArray.items.map { value ->
        val dayLog = value as? JsonValue.ObjectValue ?: throw InvalidBackupException()
        val date = parseLocalDate(dayLog.requiredString("date"))
        if (!seenDates.add(date)) throw InvalidBackupException()
        val flow = when (val flowValue = dayLog.fields["flow"]) {
            null, JsonValue.NullValue -> FlowLevel.NONE
            is JsonValue.StringValue -> FlowLevel.fromKey(flowValue.value)
                ?.takeIf { it.key == flowValue.value }
                ?: throw InvalidBackupException()
            else -> throw InvalidBackupException()
        }
        DayLog(
            date = date,
            labels = parseLabels(dayLog, "symptoms"),
            flow = flow,
            note = parseNote(dayLog),
        )
    }

    return ThaleiaExport(
        formatVersion = DATA_EXPORT_FORMAT_VERSION,
        exportDate = exportDate,
        periods = periods,
        dayLogs = dayLogs,
        pauseTracking = pauseTracking,
    )
}

private fun parseBackupSettings(value: JsonValue?): BackupSettings {
    if (value == null || value == JsonValue.NullValue) return BackupSettings()
    val obj = value as? JsonValue.ObjectValue ?: throw InvalidBackupException()
    val categoryOrder = obj.optionalStringArray("categoryOrder")
        ?.map { key -> LogCategory.fromKey(key) ?: throw InvalidBackupException() }
        ?.let(::normalizeCategoryOrder)
        ?: DEFAULT_LOG_CATEGORY_ORDER
    val hiddenCategories = obj.optionalStringArray("hiddenCategories")
        ?.map { key -> LogCategory.fromKey(key) ?: throw InvalidBackupException() }
        ?.toSet()
        ?: DEFAULT_HIDDEN_CATEGORIES
    val customCatalog = when (val catalogValue = obj.fields["customLogCatalog"]) {
        null, JsonValue.NullValue -> BackupSettings().customLogCatalog
        is JsonValue.StringValue -> parseCustomLogCatalog(catalogValue.value)
        else -> throw InvalidBackupException()
    }
    val durations = when (val durationsValue = obj.fields["cycleDurationSettings"]) {
        null, JsonValue.NullValue -> CycleDurationSettings()
        is JsonValue.ObjectValue -> CycleDurationSettings(
            cycleLengthDays = durationsValue.optionalNullableInt("cycleLengthDays"),
            periodDurationDays = durationsValue.optionalNullableInt("periodDurationDays"),
            follicularPhaseDays = durationsValue.optionalNullableInt("follicularPhaseDays"),
            ovulatoryPhaseDays = durationsValue.optionalNullableInt("ovulatoryPhaseDays"),
            lutealPhaseDays = durationsValue.optionalNullableInt("lutealPhaseDays"),
        ).sanitized()
        else -> throw InvalidBackupException()
    }
    val manualPhase = when (val phaseValue = obj.fields["manualCyclePhase"]) {
        null, JsonValue.NullValue -> null
        is JsonValue.StringValue -> CyclePhase.entries.firstOrNull { it.name == phaseValue.value }
            ?: throw InvalidBackupException()
        else -> throw InvalidBackupException()
    }
    return BackupSettings(
        categoryOrder = categoryOrder,
        hiddenCategories = hiddenCategories,
        customLogCatalog = customCatalog,
        cycleDurationSettings = durations,
        showCycleDayNumbers = obj.optionalBoolean("showCycleDayNumbers", false),
        showFertileWindow = obj.optionalBoolean("showFertileWindow", true),
        showPredictions = obj.optionalBoolean("showPredictions", true),
        manualCyclePhase = manualPhase,
    )
}

private fun JsonValue.ObjectValue.optionalNullableInt(name: String): Int? =
    when (val value = fields[name]) {
        null, JsonValue.NullValue -> null
        is JsonValue.NumberValue -> value.toInt()
        else -> throw InvalidBackupException()
    }

private fun JsonValue.ObjectValue.optionalStringArray(name: String): List<String>? =
    when (val value = fields[name]) {
        null, JsonValue.NullValue -> null
        is JsonValue.ArrayValue -> value.items.map { item ->
            (item as? JsonValue.StringValue)?.value ?: throw InvalidBackupException()
        }
        else -> throw InvalidBackupException()
    }

private fun decodePregnancyExport(
    root: JsonValue.ObjectValue,
): Triple<PregnancyState, List<PregnancyLogEntry>, List<PregnancyAppointment>> {
    val state = parsePregnancyState(root.fields["pregnancyState"])
    val logs = parsePregnancyLogs(root.fields["pregnancyLogs"])
    val appointments = parsePregnancyAppointments(root.fields["pregnancyAppointments"])
    return Triple(state, logs, appointments)
}

private fun parsePregnancyState(value: JsonValue?): PregnancyState {
    if (value == null || value == JsonValue.NullValue) return PregnancyState()
    val obj = value as? JsonValue.ObjectValue ?: throw InvalidBackupException()
    return PregnancyState(
        active = obj.optionalBoolean("active", false),
        dueDate = obj.optionalDate("dueDate"),
        startDate = obj.optionalDate("startDate"),
        termWeeks = obj.optionalInt("termWeeks", PREGNANCY_TERM_WEEKS_FRANCE),
        startedOn = obj.optionalDate("startedOn"),
        endedOn = obj.optionalDate("endedOn"),
        previousPauseTracking = obj.optionalBoolean("previousPauseTracking", false),
        babyName = obj.optionalString("babyName", ""),
        autoAdvancePhase = obj.optionalBoolean("autoAdvancePhase", true),
        manualPhaseIndex = obj.optionalInt("manualPhaseIndex", 0),
        phaseEndWeeks = parsePhaseEndWeeks(obj.fields["phaseEndWeeks"]),
    )
}

private fun parsePhaseEndWeeks(value: JsonValue?): List<Int> {
    if (value == null || value == JsonValue.NullValue) return DEFAULT_PREGNANCY_PHASE_END_WEEKS
    val array = value as? JsonValue.ArrayValue ?: throw InvalidBackupException()
    return array.items.map { item -> (item as? JsonValue.NumberValue)?.toInt() ?: throw InvalidBackupException() }
}

private fun parsePregnancyLogs(value: JsonValue?): List<PregnancyLogEntry> {
    if (value == null || value == JsonValue.NullValue) return emptyList()
    val array = value as? JsonValue.ArrayValue ?: throw InvalidBackupException()
    return array.items.map { item ->
        val obj = item as? JsonValue.ObjectValue ?: throw InvalidBackupException()
        PregnancyLogEntry(
            date = parseLocalDate(obj.requiredString("date")),
            symptoms = obj.optionalString("symptoms", ""),
            weightKg = when (val weight = obj.fields["weightKg"]) {
                null, JsonValue.NullValue -> null
                is JsonValue.NumberValue -> weight.raw.toFloatOrNull() ?: throw InvalidBackupException()
                else -> throw InvalidBackupException()
            },
            note = obj.optionalString("note", ""),
        )
    }.sortedBy { it.date }
}

private fun parsePregnancyAppointments(value: JsonValue?): List<PregnancyAppointment> {
    if (value == null || value == JsonValue.NullValue) return emptyList()
    val array = value as? JsonValue.ArrayValue ?: throw InvalidBackupException()
    return array.items.map { item ->
        val obj = item as? JsonValue.ObjectValue ?: throw InvalidBackupException()
        val timeText = obj.optionalString("time", "09:00")
        val time = try {
            LocalTime.parse(timeText)
        } catch (_: DateTimeParseException) {
            throw InvalidBackupException()
        }
        PregnancyAppointment(
            id = 0L,
            title = obj.requiredString("title"),
            date = parseLocalDate(obj.requiredString("date")),
            time = time,
            reminder = obj.optionalBoolean("reminder", true),
        )
    }.sortedWith(compareBy({ it.date }, { it.time }))
}

private fun JsonValue.NumberValue.toInt(): Int =
    if (INTEGER_PATTERN.matches(raw)) raw.toIntOrNull() ?: throw InvalidBackupException()
    else throw InvalidBackupException()

private fun JsonValue.ObjectValue.optionalBoolean(name: String, default: Boolean): Boolean =
    when (val value = fields[name]) {
        null, JsonValue.NullValue -> default
        is JsonValue.BooleanValue -> value.value
        else -> throw InvalidBackupException()
    }

private fun JsonValue.ObjectValue.optionalInt(name: String, default: Int): Int =
    when (val value = fields[name]) {
        null, JsonValue.NullValue -> default
        is JsonValue.NumberValue -> value.toInt()
        else -> throw InvalidBackupException()
    }

private fun JsonValue.ObjectValue.optionalString(name: String, default: String): String =
    when (val value = fields[name]) {
        null, JsonValue.NullValue -> default
        is JsonValue.StringValue -> value.value
        else -> throw InvalidBackupException()
    }

private fun JsonValue.ObjectValue.optionalDate(name: String): LocalDate? =
    when (val value = fields[name]) {
        null, JsonValue.NullValue -> null
        is JsonValue.StringValue -> parseLocalDate(value.value)
        else -> throw InvalidBackupException()
    }

private fun parseExportDate(root: JsonValue.ObjectValue): String {
    val exportDate = root.requiredString("exportDate")
    try {
        Instant.parse(exportDate)
    } catch (e: DateTimeParseException) {
        throw InvalidBackupException()
    }
    return exportDate
}

private fun parseLabels(entry: JsonValue.ObjectValue, field: String): Set<LogLabel> {
    val labelsArray = entry.fields[field] as? JsonValue.ArrayValue
        ?: throw InvalidBackupException()
    return labelsArray.items.mapTo(mutableSetOf()) { labelValue ->
        val key = (labelValue as? JsonValue.StringValue)?.value
            ?: throw InvalidBackupException()
        LogLabel.fromKey(key)?.takeIf { it.key == key } ?: throw InvalidBackupException()
    }
}

private fun parseCustomLabels(entry: JsonValue.ObjectValue): Set<String> {
    val labelsArray = entry.fields["customLabels"] as? JsonValue.ArrayValue
        ?: throw InvalidBackupException()
    return labelsArray.items.mapTo(mutableSetOf()) { labelValue ->
        val key = (labelValue as? JsonValue.StringValue)?.value
            ?: throw InvalidBackupException()
        if (!CUSTOM_LABEL_KEY_PATTERN.matches(key)) throw InvalidBackupException()
        key
    }
}

private fun parseWeightKg(entry: JsonValue.ObjectValue): Float? =
    when (val weightValue = entry.fields["weightKg"]) {
        null, JsonValue.NullValue -> null
        is JsonValue.NumberValue -> {
            val parsed = weightValue.raw.toFloatOrNull() ?: throw InvalidBackupException()
            normalizeWeightKg(parsed)?.takeIf { it == parsed } ?: throw InvalidBackupException()
        }
        else -> throw InvalidBackupException()
    }

private fun parseNote(entry: JsonValue.ObjectValue): String? =
    when (val noteValue = entry.fields["note"]) {
        null, JsonValue.NullValue -> null
        is JsonValue.StringValue -> noteValue.value.also {
            if (it.length > MAX_DAY_LOG_NOTE_LENGTH) throw InvalidBackupException()
        }
        else -> throw InvalidBackupException()
    }

private fun parseLocalDate(value: String): LocalDate = try {
    LocalDate.parse(value)
} catch (e: DateTimeParseException) {
    throw InvalidBackupException()
}

private fun JsonValue.ObjectValue.requiredString(name: String): String =
    (fields[name] as? JsonValue.StringValue)?.value ?: throw InvalidBackupException()

private fun StringBuilder.appendNullableJsonString(value: String?) {
    if (value == null) {
        append("null")
    } else {
        appendJsonString(value)
    }
}

private fun StringBuilder.appendJsonString(value: String): StringBuilder {
    append('"')
    for (char in value) {
        when (char) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\b' -> append("\\b")
            '\u000C' -> append("\\f")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (char < ' ') {
                append("\\u")
                append(char.code.toString(16).padStart(4, '0'))
            } else {
                append(char)
            }
        }
    }
    append('"')
    return this
}

private val INTEGER_PATTERN = Regex("-?(0|[1-9][0-9]*)")
private val CUSTOM_LABEL_KEY_PATTERN = Regex("[A-Za-z0-9_-]{1,64}")
private const val MAX_JSON_DEPTH = 64

private class InvalidBackupException : Exception()

private class JsonParseException : Exception()

private sealed interface JsonValue {
    data class ObjectValue(val fields: Map<String, JsonValue>) : JsonValue
    data class ArrayValue(val items: List<JsonValue>) : JsonValue
    data class StringValue(val value: String) : JsonValue
    data class NumberValue(val raw: String) : JsonValue
    data class BooleanValue(val value: Boolean) : JsonValue
    data object NullValue : JsonValue
}

private class JsonParser(private val text: String) {
    private var position = 0

    fun parse(): JsonValue {
        val value = parseValue(0)
        skipWhitespace()
        if (position != text.length) fail()
        return value
    }

    private fun parseValue(depth: Int): JsonValue {
        if (depth > MAX_JSON_DEPTH) fail()
        skipWhitespace()
        if (position >= text.length) fail()
        return when (val char = text[position]) {
            '{' -> parseObject(depth)
            '[' -> parseArray(depth)
            '"' -> JsonValue.StringValue(parseString())
            't' -> {
                expectLiteral("true")
                JsonValue.BooleanValue(true)
            }
            'f' -> {
                expectLiteral("false")
                JsonValue.BooleanValue(false)
            }
            'n' -> {
                expectLiteral("null")
                JsonValue.NullValue
            }
            else -> if (char == '-' || char in '0'..'9') parseNumber() else fail()
        }
    }

    private fun parseObject(depth: Int): JsonValue.ObjectValue {
        expect('{')
        skipWhitespace()
        if (peek() == '}') {
            position++
            return JsonValue.ObjectValue(emptyMap())
        }
        val fields = LinkedHashMap<String, JsonValue>()
        while (true) {
            skipWhitespace()
            if (position >= text.length || text[position] != '"') fail()
            val key = parseString()
            skipWhitespace()
            expect(':')
            val value = parseValue(depth + 1)
            if (fields.put(key, value) != null) fail()
            skipWhitespace()
            when {
                peek() == ',' -> position++
                peek() == '}' -> {
                    position++
                    return JsonValue.ObjectValue(fields)
                }
                else -> fail()
            }
        }
    }

    private fun parseArray(depth: Int): JsonValue.ArrayValue {
        expect('[')
        skipWhitespace()
        if (peek() == ']') {
            position++
            return JsonValue.ArrayValue(emptyList())
        }
        val items = mutableListOf<JsonValue>()
        while (true) {
            items += parseValue(depth + 1)
            skipWhitespace()
            when {
                peek() == ',' -> position++
                peek() == ']' -> {
                    position++
                    return JsonValue.ArrayValue(items)
                }
                else -> fail()
            }
        }
    }

    private fun parseString(): String {
        expect('"')
        val builder = StringBuilder()
        while (position < text.length) {
            val char = text[position++]
            when {
                char == '"' -> return builder.toString()
                char == '\\' -> {
                    if (position >= text.length) fail()
                    when (val escaped = text[position++]) {
                        '"' -> builder.append('"')
                        '\\' -> builder.append('\\')
                        '/' -> builder.append('/')
                        'b' -> builder.append('\b')
                        'f' -> builder.append('\u000C')
                        'n' -> builder.append('\n')
                        'r' -> builder.append('\r')
                        't' -> builder.append('\t')
                        'u' -> {
                            if (position + 4 > text.length) fail()
                            val hex = text.substring(position, position + 4)
                            if (hex.any { it !in '0'..'9' && it.lowercaseChar() !in 'a'..'f' }) fail()
                            builder.append(hex.toInt(16).toChar())
                            position += 4
                        }
                        else -> fail()
                    }
                }
                char < ' ' -> fail()
                else -> builder.append(char)
            }
        }
        fail()
    }

    private fun parseNumber(): JsonValue.NumberValue {
        val start = position
        if (text[position] == '-') position++
        if (position >= text.length) fail()
        when {
            text[position] == '0' -> {
                position++
                if (position < text.length && text[position] in '0'..'9') fail()
            }
            text[position] in '1'..'9' -> {
                while (position < text.length && text[position] in '0'..'9') position++
            }
            else -> fail()
        }
        if (position < text.length && text[position] == '.') {
            position++
            if (position >= text.length || text[position] !in '0'..'9') fail()
            while (position < text.length && text[position] in '0'..'9') position++
        }
        if (position < text.length && (text[position] == 'e' || text[position] == 'E')) {
            position++
            if (position < text.length && (text[position] == '+' || text[position] == '-')) position++
            if (position >= text.length || text[position] !in '0'..'9') fail()
            while (position < text.length && text[position] in '0'..'9') position++
        }
        return JsonValue.NumberValue(text.substring(start, position))
    }

    private fun expectLiteral(literal: String) {
        if (!text.startsWith(literal, position)) fail()
        position += literal.length
    }

    private fun expect(char: Char) {
        if (position >= text.length || text[position] != char) fail()
        position++
    }

    private fun peek(): Char? = if (position < text.length) text[position] else null

    private fun skipWhitespace() {
        while (position < text.length && text[position] in " \t\n\r") position++
    }

    private fun fail(): Nothing = throw JsonParseException()
}
