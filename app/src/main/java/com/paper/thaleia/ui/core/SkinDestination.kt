package com.paper.thaleia.ui.core

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.paper.thaleia.R

/** Semantic destinations are shared by every skin. Routes can differ visually, never functionally. */
enum class SkinDestination(val routeKey: String) {
    HOME("home"),
    CALENDAR("calendar"),
    STATISTICS("statistics"),
    SETTINGS("settings"),
    APPEARANCE("appearance"),
    NOTIFICATIONS("notifications"),
    HELP("help"),
    CYCLE_PHASES("cycle_phases"),
    DAY_EDIT("dayEdit");

    val isPrimary: Boolean
        get() = this == HOME || this == CALENDAR || this == STATISTICS || this == SETTINGS
}

data class SkinNavItem(
    val destination: SkinDestination,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
)

object SkinDestinationMapper {
    val primaryDestinations: List<SkinDestination> =
        listOf(SkinDestination.HOME, SkinDestination.CALENDAR, SkinDestination.STATISTICS, SkinDestination.SETTINGS)

    /** Maps any navigation route to the equivalent semantic screen for every skin. */
    fun fromRoute(route: String?): SkinDestination? = when {
        route == null -> null
        route == "home" -> SkinDestination.HOME
        route.startsWith("calendar") -> SkinDestination.CALENDAR
        route.startsWith("statistics") -> SkinDestination.STATISTICS
        route.startsWith("settings") -> SkinDestination.SETTINGS
        route.startsWith("appearance") -> SkinDestination.APPEARANCE
        route.startsWith("notifications") -> SkinDestination.NOTIFICATIONS
        route.startsWith("help") -> SkinDestination.HELP
        route.startsWith("cycle_phases") -> SkinDestination.CYCLE_PHASES
        route.startsWith("dayEdit") -> SkinDestination.DAY_EDIT
        else -> null
    }

    @StringRes
    fun labelRes(destination: SkinDestination): Int = when (destination) {
        SkinDestination.HOME -> R.string.appearance_preview_today
        SkinDestination.CALENDAR -> R.string.calendar_title
        SkinDestination.STATISTICS -> R.string.appearance_preview_insights
        SkinDestination.SETTINGS -> R.string.settings_title
        SkinDestination.APPEARANCE -> R.string.appearance_title
        SkinDestination.NOTIFICATIONS -> R.string.notifications_title
        SkinDestination.HELP -> R.string.help_title
        SkinDestination.CYCLE_PHASES -> R.string.cycle_phases_title
        SkinDestination.DAY_EDIT -> R.string.day_edit_title
    }
}
