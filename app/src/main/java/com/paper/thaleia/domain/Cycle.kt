package com.paper.thaleia.domain

import java.time.LocalDate

data class Cycle(
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
)
