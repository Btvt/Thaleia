package com.paper.thaleia.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

fun LocalDate.toPickerMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun Long.toPickerDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

fun LocalDate.formatForDisplay(locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(this)

/** Date and time for the last automatic backup. */
fun Long.formatDateTimeForDisplay(locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(locale)
        .format(Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()))

fun LocalDate.formatShortForDisplay(locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern("d MMM", locale).format(this)

/** Day-first date used by the pregnancy date fields: DD-MM-YYYY. */
fun LocalDate.formatDdMmYyyy(): String = DateTimeFormatter.ofPattern("dd-MM-uuuu").format(this)

/** Parses a DD-MM-YYYY date and returns null when the text is not a valid date. */
fun parseDdMmYyyy(text: String): LocalDate? =
    runCatching { LocalDate.parse(text.trim(), DateTimeFormatter.ofPattern("dd-MM-uuuu")) }.getOrNull()

/** Accepts the DD-MM-YYYY input format, and ISO dates for older saved values. */
fun parseDateInput(text: String): LocalDate? =
    parseDdMmYyyy(text) ?: runCatching { LocalDate.parse(text.trim()) }.getOrNull()
