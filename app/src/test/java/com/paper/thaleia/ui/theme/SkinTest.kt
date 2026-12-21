package com.paper.thaleia.ui.theme

import com.paper.thaleia.data.AppSkin
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SkinTest {
    @Test
    fun `every preset has its own colors backgrounds and icons`() {
        val default = skinDefinition(AppSkin.DEFAULT)
        AppSkin.entries.filter { it != AppSkin.DEFAULT }.forEach { skin ->
            val preset = skinDefinition(skin)
            assertNotEquals(default.lightColors.primary, preset.lightColors.primary)
            assertNotEquals(default.lightBackground, preset.lightBackground)
            assertNotEquals(default.icons, preset.icons)
        }
    }
}
