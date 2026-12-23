package com.paper.thaleia.domain

import com.paper.thaleia.data.local.DayEntry
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException

const val DATA_EXPORT_FORMAT_VERSION = 6
private const val FIRST_DAY_ENTRY_EXPORT_VERSION = 3
private const val FIRST_LABEL_EXPORT_VERSION = 4
private const val FIRST_CUSTOM_LABEL_EXPORT_VERSION = 5
private const val FIRST_PREGNANCY_DAY_EXPORT_VERSION = 6

data class ThaleiaExport(
    val formatVersion: Int = DATA_EXPORT_FORMAT_VERSION,
    val exportDate: String,
    val periods: List<Cycle> = emptyList(),
    val dayLogs: List<DayLog> = emptyList(),
    val pauseTracking: Boolean = false,
    val dayEntries: List<DayEntry> = emptyList(),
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
    json.append("  \"pauseTracking\": ").append(export.pauseTracking.toString()).append("\n")
    json.append("}\n")
    return json.toString()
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
        ExportDecodeResult.Success(export)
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
    )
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
