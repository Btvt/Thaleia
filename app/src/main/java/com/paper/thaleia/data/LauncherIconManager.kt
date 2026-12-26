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
        // Enable the new alias before disabling the old one. Disabling the active alias
        // first makes the launcher drop the app and can keep the old icon cached.
        val target = ComponentName(packageName, "$ALIAS_PACKAGE.${aliasName(skin)}")
        if (packageManager.getComponentEnabledSetting(target) !=
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        ) {
            packageManager.setComponentEnabledSetting(
                target,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
        AppSkin.entries.forEach { entry ->
            if (entry == skin) return@forEach
            val component = ComponentName(packageName, "$ALIAS_PACKAGE.${aliasName(entry)}")
            if (packageManager.getComponentEnabledSetting(component) !=
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            ) {
                packageManager.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
