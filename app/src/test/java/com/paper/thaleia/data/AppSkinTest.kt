package com.paper.thaleia.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSkinTest {
    @Test
    fun `maps stored and legacy keys to a complete skin`() {
        assertEquals(AppSkin.EDITORIAL, AppSkin.fromKey(null))
        assertEquals(AppSkin.EDITORIAL, AppSkin.fromKey("unknown"))
        assertEquals(AppSkin.BOTANICAL, AppSkin.fromKey("warm"))
        assertEquals(AppSkin.EDITORIAL, AppSkin.fromKey("default"))
        assertEquals(AppSkin.MINIMALIST, AppSkin.fromKey("high_contrast"))
        AppSkin.entries.forEach { skin ->
            assertEquals(skin, AppSkin.fromKey(skin.storageKey))
        }
    }

    @Test
    fun `four skins are available`() {
        assertEquals(4, AppSkin.entries.size)
        assertEquals(
            listOf("editorial", "botanical", "minimalist", "contemporary"),
            AppSkin.entries.map { it.storageKey },
        )
    }
}
