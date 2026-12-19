package com.paper.thaleia.data.local

import androidx.room.TypeConverter
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.Symptom
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromEpochDay(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun fromSymptomKeys(value: String?): Set<Symptom>? =
        value?.split(SEPARATOR)?.mapNotNull(Symptom::fromKey)?.toSet()

    @TypeConverter
    fun toSymptomKeys(symptoms: Set<Symptom>?): String? =
        symptoms
            ?.map { it.key }
            ?.distinct()
            ?.sorted()
            ?.joinToString(SEPARATOR)
            ?.ifEmpty { null }

    @TypeConverter
    fun fromFlowLevel(value: String?): FlowLevel? = FlowLevel.fromKey(value)

    @TypeConverter
    fun toFlowLevel(flow: FlowLevel?): String? =
        flow?.takeUnless { it == FlowLevel.NONE }?.key

    private companion object {
        const val SEPARATOR = ","
    }
}
