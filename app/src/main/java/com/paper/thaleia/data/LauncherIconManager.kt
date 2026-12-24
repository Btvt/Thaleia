package com.paper.thaleia.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** Switches the enabled launcher alias so the home-screen icon matches the active skin. */
object LauncherIconManager {
    private const val ALIAS_PACKAGE = "com.paper.thaleia"

    fun aliasName(skin: AppSkin): String = when (skin) {
        AppSkin.EDITORIAL -> "LauncherEditorial"
        AppSkin.BOTANICAL -> "LauncherBotanical"
        AppSkin.MINIMALIST -> "LauncherMinimalist"
        AppSkin.ROSEWATER -> "LauncherRosewater"
        AppSkin.AETHER -> "LauncherAether"
        AppSkin.SOLSTICE -> "LauncherSolstice"
    }

    fun apply(context: Context, skin: AppSkin) {
        val packageManager = context.packageManager
        val packageName = context.packageName
        AppSkin.entries.forEach { entry ->
            val component = ComponentName(packageName, "$ALIAS_PACKAGE.${aliasName(entry)}")
            val state = if (entry == skin) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (packageManager.getComponentEnabledSetting(component) != state) {
                packageManager.setComponentEnabledSetting(
                    component,
                    state,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
