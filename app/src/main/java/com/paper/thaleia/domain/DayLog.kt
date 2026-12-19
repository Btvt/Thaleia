package com.paper.thaleia.domain

import java.time.LocalDate

data class DayLog(
    val date: LocalDate,
    val symptoms: Set<String> = emptySet(),
    val note: String? = null,
)
