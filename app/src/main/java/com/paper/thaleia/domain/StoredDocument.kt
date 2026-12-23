package com.paper.thaleia.domain

import java.time.LocalDate

/** A file kept by the user (image, video, PDF, etc.) and linked to an optional date. */
data class StoredDocument(
    val id: Long,
    val name: String,
    val mimeType: String,
    val storedPath: String,
    val date: LocalDate? = null,
    val description: String = "",
)
