package com.paper.thaleia.widget

import android.content.Context
import android.content.res.Configuration
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.data.AppThemeMode
import com.paper.thaleia.data.SettingsStore

internal data class WidgetStyle(
    val backgroundRes: Int,
    val chipRes: Int,
    val background: Int,
    val surface: Int,
    val text: Int,
    val muted: Int,
    val accent: Int,
    val stroke: Int,
)

private fun color(hex: Long): Int = (0xFF000000L or hex).toInt()

internal fun isNightTheme(context: Context): Boolean =
    when (SettingsStore(context).loadThemeMode()) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM ->
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
    }

private fun resourcesFor(skin: AppSkin, darkTheme: Boolean): Pair<Int, Int> = when (skin) {
    AppSkin.EDITORIAL -> if (darkTheme) {
        R.drawable.widget_background_editorial_dark to R.drawable.widget_chip_editorial_dark
    } else {
        R.drawable.widget_background_editorial to R.drawable.widget_chip_editorial
    }
    AppSkin.BOTANICAL -> if (darkTheme) {
        R.drawable.widget_background_botanical_dark to R.drawable.widget_chip_botanical_dark
    } else {
        R.drawable.widget_background_botanical to R.drawable.widget_chip_botanical
    }
    AppSkin.MINIMALIST -> if (darkTheme) {
        R.drawable.widget_background_minimalist_dark to R.drawable.widget_chip_minimalist_dark
    } else {
        R.drawable.widget_background_minimalist to R.drawable.widget_chip_minimalist
    }
    AppSkin.ROSEWATER -> if (darkTheme) {
        R.drawable.widget_background_rosewater_dark to R.drawable.widget_chip_rosewater_dark
    } else {
        R.drawable.widget_background_rosewater to R.drawable.widget_chip_rosewater
    }
    AppSkin.AETHER -> if (darkTheme) {
        R.drawable.widget_background_aether_dark to R.drawable.widget_chip_aether_dark
    } else {
        R.drawable.widget_background_aether to R.drawable.widget_chip_aether
    }
    AppSkin.SOLSTICE -> if (darkTheme) {
        R.drawable.widget_background_solstice_dark to R.drawable.widget_chip_solstice_dark
    } else {
        R.drawable.widget_background_solstice to R.drawable.widget_chip_solstice
    }
}

internal fun widgetStyleFor(skin: AppSkin, darkTheme: Boolean = false): WidgetStyle {
    val (backgroundRes, chipRes) = resourcesFor(skin, darkTheme)
    return when (skin) {
        AppSkin.EDITORIAL -> if (darkTheme) {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0x161210),
                surface = color(0x1E1815),
                text = color(0xF0E8DC),
                muted = color(0xD2C6B6),
                accent = color(0xE8B9B7),
                stroke = color(0x554B41),
            )
        } else {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0xF8F3EA),
                surface = color(0xFFFBF5),
                text = color(0x211C17),
                muted = color(0x5C5148),
                accent = color(0x6E2A33),
                stroke = color(0xDCD0C0),
            )
        }
        AppSkin.BOTANICAL -> if (darkTheme) {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0x141A15),
                surface = color(0x1A211B),
                text = color(0xE5E5D8),
                muted = color(0xC7CABC),
                accent = color(0xB4D3B8),
                stroke = color(0x484E43),
            )
        } else {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0xF6F2E9),
                surface = color(0xFCFAF3),
                text = color(0x25271F),
                muted = color(0x525548),
                accent = color(0x3F5D4A),
                stroke = color(0xCFCCBC),
            )
        }
        AppSkin.MINIMALIST -> if (darkTheme) {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0x121110),
                surface = color(0x1B1917),
                text = color(0xEFEBE4),
                muted = color(0xC4BCB1),
                accent = color(0xEDE8E0),
                stroke = color(0x3A3631),
            )
        } else {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0xFBFAF7),
                surface = color(0xFFFFFF),
                text = color(0x2E2B27),
                muted = color(0x6B6359),
                accent = color(0x2F2C28),
                stroke = color(0xE6E1D8),
            )
        }
        AppSkin.ROSEWATER -> if (darkTheme) {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0x1E1418),
                surface = color(0x271A20),
                text = color(0xF8E7EC),
                muted = color(0xD8BEC8),
                accent = color(0xF0A9BC),
                stroke = color(0x4A343D),
            )
        } else {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0xFFF9F7),
                surface = color(0xFFFCFB),
                text = color(0x493440),
                muted = color(0x7A6370),
                accent = color(0x873D59),
                stroke = color(0xF1DEE4),
            )
        }
        AppSkin.AETHER -> if (darkTheme) {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0x0F1620),
                surface = color(0x15202D),
                text = color(0xE4EEF7),
                muted = color(0xBCCBD9),
                accent = color(0xB8D9F0),
                stroke = color(0x34465A),
            )
        } else {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0xF7FBFF),
                surface = color(0xFFFFFF),
                text = color(0x263D56),
                muted = color(0x566C83),
                accent = color(0x365B83),
                stroke = color(0xD9E6F2),
            )
        }
        AppSkin.SOLSTICE -> if (darkTheme) {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0x1B1310),
                surface = color(0x241914),
                text = color(0xFBEDE2),
                muted = color(0xD8BFAE),
                accent = color(0xF0B08E),
                stroke = color(0x4A372D),
            )
        } else {
            WidgetStyle(
                backgroundRes = backgroundRes,
                chipRes = chipRes,
                background = color(0xFFF8EF),
                surface = color(0xFFFDF9),
                text = color(0x49372F),
                muted = color(0x795B4D),
                accent = color(0xC97859),
                stroke = color(0xEBD9C6),
            )
        }
    }
}
