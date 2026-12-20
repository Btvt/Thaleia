package com.paper.thaleia.domain

import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException

const val DATA_EXPORT_FORMAT_VERSION = 2

data class ThaleiaExport(
    val formatVersion: Int = DATA_EXPORT_FORMAT_VERSION,
    val exportDate: String,
    val periods: List<Cycle>,
    val dayLogs: List<DayLog>,
    val pauseTracking: Boolean = false,
)

sealed interface ExportDecodeResult {
    data class Success(val export: ThaleiaExport) : ExportDecodeResult
    data object InvalidFile : ExportDecodeResult
    data object UnsupportedVersion : ExportDecodeResult
}

fun encodeDataExport(export: ThaleiaExport): String {
    val json = StringBuilder()
    json.append("{\n")
    json.append("  \"formatVersion\": ").append(export.formatVersion).append(",\n")
    json.append("  \"exportDate\": ").appendJsonString(export.exportDate).append(",\n")
    json.append("  \"periods\": [")
    if (export.periods.isNotEmpty()) {
        json.append('\n')
        export.periods.forEachIndexed { index, cycle ->
            json.append("    {\n")
            json.append("      \"startDate\": ").appendJsonString(cycle.startDate.toString()).append(",\n")
            json.append("      \"endDate\": ")
            if (cycle.endDate == null) {
                json.append("null")
            } else {
                json.appendJsonString(cycle.endDate.toString())
            }
            json.append("\n    }")
            if (index < export.periods.lastIndex) json.append(',')
            json.append('\n')
        }
        json.append("  ")
    }
    json.append("],\n")
    json.append("  \"dayLogs\": [")
    if (export.dayLogs.isNotEmpty()) {
        json.append('\n')
        export.dayLogs.forEachIndexed { index, dayLog ->
            json.append("    {\n")
            json.append("      \"date\": ").appendJsonString(dayLog.date.toString()).append(",\n")
            json.append("      \"symptoms\": [")
            dayLog.symptoms.sortedBy { it.key }.forEachIndexed { symptomIndex, symptom ->
                if (symptomIndex > 0) json.append(", ")
                json.appendJsonString(symptom.key)
            }
            json.append("],\n")
            json.append("      \"flow\": ").appendJsonString(dayLog.flow.key).append(",\n")
            json.append("      \"note\": ")
            if (dayLog.note == null) {
                json.append("null")
            } else {
                json.appendJsonString(dayLog.note)
            }
            json.append("\n    }")
            if (index < export.dayLogs.lastIndex) json.append(',')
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
    
    // Handle backward compatibility - versions 1 and 2 both support pauseTracking
    val pauseTracking = when {
        version >= 2 -> {
            val pauseTrackingValue = root.fields["pauseTracking"]
            when (pauseTrackingValue) {
                null, JsonValue.NullValue -> false
                is JsonValue.BooleanValue -> pauseTrackingValue.value
                else -> return ExportDecodeResult.InvalidFile
            }
        }
        else -> false // Older versions don't have pause tracking
    }
    
    if (version != DATA_EXPORT_FORMAT_VERSION) return ExportDecodeResult.UnsupportedVersion

    return try {
        ExportDecodeResult.Success(decodeBackup(root, pauseTracking))
    } catch (e: InvalidBackupException) {
        ExportDecodeResult.InvalidFile
    }
}

private fun decodeBackup(root: JsonValue.ObjectValue, pauseTracking: Boolean): ThaleiaExport {
    val exportDate = root.requiredString("exportDate")
    try {
        Instant.parse(exportDate)
    } catch (e: DateTimeParseException) {
        throw InvalidBackupException()
    }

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

        val symptomsArray = dayLog.fields["symptoms"] as? JsonValue.ArrayValue
            ?: throw InvalidBackupException()
        val symptoms = symptomsArray.items.mapTo(mutableSetOf()) { symptomValue ->
            val key = (symptomValue as? JsonValue.StringValue)?.value
                ?: throw InvalidBackupException()
            Symptom.fromKey(key)?.takeIf { it.key == key } ?: throw InvalidBackupException()
        }

        val flow = when (val flowValue = dayLog.fields["flow"]) {
            null, JsonValue.NullValue -> FlowLevel.NONE
            is JsonValue.StringValue -> FlowLevel.fromKey(flowValue.value)
                ?.takeIf { it.key == flowValue.value }
                ?: throw InvalidBackupException()
            else -> throw InvalidBackupException()
        }

        val note = when (val noteValue = dayLog.fields["note"]) {
            null, JsonValue.NullValue -> null
            is JsonValue.StringValue -> noteValue.value.also {
                if (it.length > MAX_DAY_LOG_NOTE_LENGTH) throw InvalidBackupException()
            }
            else -> throw InvalidBackupException()
        }

        DayLog(date = date, symptoms = symptoms, flow = flow, note = note)
    }

    return ThaleiaExport(
        formatVersion = DATA_EXPORT_FORMAT_VERSION,
        exportDate = exportDate,
        periods = periods,
        dayLogs = dayLogs,
        pauseTracking = pauseTracking,
    )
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
