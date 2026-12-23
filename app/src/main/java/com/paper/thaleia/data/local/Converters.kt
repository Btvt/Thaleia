package com.paper.thaleia.data.local

import androidx.room.TypeConverter
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogLabel
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromEpochDay(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun fromLogLabelKeys(value: String?): Set<LogLabel>? =
        value?.split(SEPARATOR)?.mapNotNull(LogLabel::fromKey)?.toSet()

    @TypeConverter
    fun toLogLabelKeys(labels: Set<LogLabel>?): String? =
        labels
            ?.map { it.key }
            ?.distinct()
            ?.sorted()
            ?.joinToString(SEPARATOR)

    @TypeConverter
    fun fromCustomLabelKeys(value: String?): Set<String> =
        value?.split(SEPARATOR)?.filter { it.isNotBlank() }?.toSet().orEmpty()

    @TypeConverter
    fun toCustomLabelKeys(labels: Set<String>): String =
        labels
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
            .joinToString(SEPARATOR)

    @TypeConverter
    fun fromFlowLevel(value: String?): FlowLevel? = FlowLevel.fromKey(value)

    @TypeConverter
    fun toFlowLevel(flow: FlowLevel?): String? =
        flow?.takeUnless { it == FlowLevel.NONE }?.key

    private companion object {
        const val SEPARATOR = ","
    }
}
