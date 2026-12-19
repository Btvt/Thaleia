package com.paper.thaleia.data.local

import androidx.room.TypeConverter
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromEpochDay(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun fromSymptomKeys(value: String?): Set<String>? =
        value?.split(SEPARATOR)?.filter { it.isNotEmpty() }?.toSet()

    @TypeConverter
    fun toSymptomKeys(symptoms: Set<String>?): String? =
        symptoms?.filter { it.isNotEmpty() }?.sorted()?.joinToString(SEPARATOR)?.ifEmpty { null }

    private companion object {
        const val SEPARATOR = ","
    }
}
