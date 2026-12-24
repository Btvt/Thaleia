package com.paper.thaleia.ui.baby

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.paper.thaleia.data.BabyDevelopmentRepository
import com.paper.thaleia.domain.BabyDevelopmentDatabase
import com.paper.thaleia.domain.babyDevelopmentStageId

/** Loads the bundled shared development database once for a screen. */
@Composable
fun rememberBabyDevelopmentDatabase(): BabyDevelopmentDatabase? {
    val context = LocalContext.current
    return remember(context) { BabyDevelopmentRepository.load(context) }
}

/** Active app language from the resources configuration (EN or FR, fallback EN). */
@Composable
fun rememberBabyLanguage(): String {
    val configuration = LocalConfiguration.current
    val locales = configuration.locales
    return if (locales.isEmpty) "en" else locales[0].language
}

/**
 * Current baby stage title from the shared database, for the given gestational week and due
 * date state. Returns null when the database cannot be loaded.
 */
@Composable
fun rememberBabyStageTitle(week: Int, isPastDueDate: Boolean): String? {
    val database = rememberBabyDevelopmentDatabase() ?: return null
    val language = rememberBabyLanguage()
    return database.stage(babyDevelopmentStageId(week, isPastDueDate))?.title?.resolve(language)
}
