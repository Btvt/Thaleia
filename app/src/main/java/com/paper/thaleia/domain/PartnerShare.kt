package com.paper.thaleia.domain

import java.net.URLDecoder
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalTime

const val PARTNER_SHARE_VERSION = 1
const val PARTNER_SHARE_PREFIX = "THS1:"
const val PARTNER_SHARE_MAX_QR_CHARS = 4296
const val PARTNER_SHARE_HISTORY_DAYS = 90L
const val PARTNER_SHARE_PERIOD_MONTHS = 12L
const val PARTNER_SHARE_MAX_APPOINTMENTS = 40
const val PARTNER_SHARE_MAX_PERIOD_DAYS = 400

/** Each item is opt-in. No item is shared by default. */
enum class PartnerShareCategory(val key: String) {
    EXPECTED_PERIOD("expected_period"),
    PERIOD_DATES("period_dates"),
    CYCLE_PHASE("cycle_phase"),
    SYMPTOMS("symptoms"),
    PREGNANCY_STATUS("pregnancy_status"),
    DUE_DATE("due_date"),
    APPOINTMENTS("appointments"),
    CUSTOM_NOTES("custom_notes");

    companion object {
        fun fromKey(key: String?): PartnerShareCategory? = entries.firstOrNull { it.key == key }
    }
}

data class PartnerSharePeriod(
    val startDate: LocalDate,
    val endDate: LocalDate,
)

data class PartnerShareSymptoms(
    val date: LocalDate,
    val labels: Set<LogLabel> = emptySet(),
    val customLabels: Set<String> = emptySet(),
    val isPregnancyDay: Boolean = false,
)

data class PartnerShareNote(
    val date: LocalDate,
    val note: String,
)

data class PartnerShareAppointment(
    val title: String,
    val date: LocalDate,
    val time: LocalTime = LocalTime.of(9, 0),
)

data class PartnerSharePayload(
    val generatedOn: LocalDate,
    val categories: Set<PartnerShareCategory> = emptySet(),
    val expectedPeriod: LocalDate? = null,
    val cyclePhase: CyclePhase? = null,
    val cycleDay: Int? = null,
    val cyclePhaseDate: LocalDate? = null,
    val periods: List<PartnerSharePeriod> = emptyList(),
    val symptoms: List<PartnerShareSymptoms> = emptyList(),
    val pregnancyActive: Boolean? = null,
    val pregnancyStartDate: LocalDate? = null,
    val dueDate: LocalDate? = null,
    val appointments: List<PartnerShareAppointment> = emptyList(),
    val notes: List<PartnerShareNote> = emptyList(),
)

fun encodePartnerShare(payload: PartnerSharePayload): String {
    val lines = mutableListOf<String>()
    lines += "THALEIA-PARTNER-$PARTNER_SHARE_VERSION"
    lines += "generated=${payload.generatedOn}"
    lines += "categories=${payload.categories.joinToString(",") { it.key }}"
    if (PartnerShareCategory.EXPECTED_PERIOD in payload.categories) {
        payload.expectedPeriod?.let { lines += "expected=$it" }
    }
    if (PartnerShareCategory.CYCLE_PHASE in payload.categories && payload.cyclePhase != null) {
        val date = payload.cyclePhaseDate ?: payload.generatedOn
        lines += "phase=${payload.cyclePhase.name}|${payload.cycleDay ?: ""}|$date"
    }
    if (PartnerShareCategory.PERIOD_DATES in payload.categories) {
        payload.periods.forEach { period ->
            lines += "period=${period.startDate}|${period.endDate}"
        }
    }
    if (PartnerShareCategory.SYMPTOMS in payload.categories) {
        payload.symptoms.forEach { day ->
            lines += "symptom=${day.date}|" +
                day.labels.joinToString(",") { it.key } + "|" +
                day.customLabels.joinToString(",") { encodeText(it) } +
                if (day.isPregnancyDay) "|p" else ""
        }
    }
    if (PartnerShareCategory.PREGNANCY_STATUS in payload.categories) {
        val active = if (payload.pregnancyActive == true) 1 else 0
        val start = payload.pregnancyStartDate?.toString().orEmpty()
        lines += "pregnancy=$active|$start"
    }
    if (PartnerShareCategory.DUE_DATE in payload.categories) {
        payload.dueDate?.let { lines += "due=$it" }
    }
    if (PartnerShareCategory.APPOINTMENTS in payload.categories) {
        payload.appointments.forEach { appointment ->
            lines += "appointment=${appointment.date}|${appointment.time}|${encodeText(appointment.title)}"
        }
    }
    if (PartnerShareCategory.CUSTOM_NOTES in payload.categories) {
        payload.notes.forEach { note ->
            lines += "note=${note.date}|${encodeText(note.note)}"
        }
    }
    return lines.joinToString("\n")
}

fun decodePartnerShare(text: String): PartnerSharePayload? {
    val lines = text.lines().filter { it.isNotBlank() }
    if (lines.size < 3) return null
    if (lines.first() != "THALEIA-PARTNER-$PARTNER_SHARE_VERSION") return null
    val fields = linkedMapOf<String, MutableList<String>>()
    lines.drop(1).forEach { line ->
        val separator = line.indexOf('=')
        if (separator <= 0) return null
        val key = line.substring(0, separator)
        val value = line.substring(separator + 1)
        fields.getOrPut(key) { mutableListOf() }.add(value)
    }
    val generated = fields["generated"]?.firstOrNull()?.let(::parseDate) ?: return null
    val categories = fields["categories"]?.firstOrNull()
        .orEmpty()
        .split(',')
        .mapNotNull(PartnerShareCategory::fromKey)
        .toSet()
    if (categories.isEmpty()) return null

    val expectedPeriod = if (PartnerShareCategory.EXPECTED_PERIOD in categories) {
        fields["expected"]?.firstOrNull()?.let(::parseDate)
    } else {
        null
    }

    var cyclePhase: CyclePhase? = null
    var cycleDay: Int? = null
    var cyclePhaseDate: LocalDate? = null
    if (PartnerShareCategory.CYCLE_PHASE in categories) {
        fields["phase"]?.firstOrNull()?.split('|')?.takeIf { it.size == 3 }?.let { parts ->
            cyclePhase = runCatching { CyclePhase.valueOf(parts[0]) }.getOrNull()
            cycleDay = parts[1].toIntOrNull()?.takeIf { it in 1..400 }
            cyclePhaseDate = parseDate(parts[2])
        }
    }

    val periods = if (PartnerShareCategory.PERIOD_DATES in categories) {
        fields["period"].orEmpty().mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size != 2) return@mapNotNull null
            val start = parseDate(parts[0]) ?: return@mapNotNull null
            val end = parseDate(parts[1]) ?: return@mapNotNull null
            if (end.isBefore(start)) return@mapNotNull null
            if (end.toEpochDay() - start.toEpochDay() > 90L) return@mapNotNull null
            PartnerSharePeriod(start, end)
        }
            .sortedBy { it.startDate }
            .let { list ->
                var totalDays = 0L
                list.takeWhile { period ->
                    totalDays += period.endDate.toEpochDay() - period.startDate.toEpochDay() + 1
                    totalDays <= PARTNER_SHARE_MAX_PERIOD_DAYS
                }
            }
    } else {
        emptyList()
    }

    val symptoms = if (PartnerShareCategory.SYMPTOMS in categories) {
        fields["symptom"].orEmpty().take(360).mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size != 3 && parts.size != 4) return@mapNotNull null
            val date = parseDate(parts[0]) ?: return@mapNotNull null
            val labels = parts[1].split(',')
                .mapNotNull(LogLabel::fromKey)
                .toSet()
            val customLabels = parts[2].split(',')
                .filter { it.isNotBlank() }
                .mapNotNull(::decodeText)
                .filter { it.isNotBlank() }
                .map { it.take(60) }
                .take(40)
                .toSet()
            PartnerShareSymptoms(date, labels, customLabels, parts.getOrNull(3) == "p")
        }.sortedBy { it.date }
    } else {
        emptyList()
    }

    var pregnancyActive: Boolean? = null
    var pregnancyStartDate: LocalDate? = null
    if (PartnerShareCategory.PREGNANCY_STATUS in categories) {
        fields["pregnancy"]?.firstOrNull()?.split('|')?.let { parts ->
            if (parts.isNotEmpty()) {
                pregnancyActive = when (parts[0]) {
                    "1" -> true
                    "0" -> false
                    else -> null
                }
            }
            pregnancyStartDate = parts.getOrNull(1)?.takeIf { it.isNotBlank() }?.let(::parseDate)
        }
    }

    val dueDate = if (PartnerShareCategory.DUE_DATE in categories) {
        fields["due"]?.firstOrNull()?.let(::parseDate)
    } else {
        null
    }

    val appointments = if (PartnerShareCategory.APPOINTMENTS in categories) {
        fields["appointment"].orEmpty().take(PARTNER_SHARE_MAX_APPOINTMENTS).mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size != 3) return@mapNotNull null
            val date = parseDate(parts[0]) ?: return@mapNotNull null
            val time = runCatching { LocalTime.parse(parts[1]) }.getOrDefault(LocalTime.of(9, 0))
            val title = decodeText(parts[2])?.trim().orEmpty().take(120)
            if (title.isBlank()) return@mapNotNull null
            PartnerShareAppointment(title = title, date = date, time = time)
        }
    } else {
        emptyList()
    }

    val notes = if (PartnerShareCategory.CUSTOM_NOTES in categories) {
        fields["note"].orEmpty().take(360).mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size != 2) return@mapNotNull null
            val date = parseDate(parts[0]) ?: return@mapNotNull null
            val note = decodeText(parts[1])?.trim().orEmpty().take(MAX_DAY_LOG_NOTE_LENGTH)
            if (note.isBlank()) return@mapNotNull null
            PartnerShareNote(date = date, note = note)
        }.sortedBy { it.date }
    } else {
        emptyList()
    }

    return PartnerSharePayload(
        generatedOn = generated,
        categories = categories,
        expectedPeriod = expectedPeriod,
        cyclePhase = cyclePhase,
        cycleDay = cycleDay,
        cyclePhaseDate = cyclePhaseDate,
        periods = periods,
        symptoms = symptoms,
        pregnancyActive = pregnancyActive,
        pregnancyStartDate = pregnancyStartDate,
        dueDate = dueDate,
        appointments = appointments,
        notes = notes,
    )
}

private fun parseDate(value: String): LocalDate? =
    runCatching { LocalDate.parse(value.trim()) }.getOrNull()

private fun encodeText(value: String): String =
    URLEncoder.encode(value, Charsets.UTF_8.name())

private fun decodeText(value: String): String? =
    runCatching { URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrNull()
