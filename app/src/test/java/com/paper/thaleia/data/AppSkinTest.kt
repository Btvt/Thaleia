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
    fun `removed contemporary users move to a valid remaining skin`() {
        val migrated = AppSkin.fromKey("contemporary")
        assertEquals(AppSkin.EDITORIAL, migrated)
        assert(migrated in AppSkin.entries)
    }

    @Test
    fun `six skins are available and contemporary is gone`() {
        assertEquals(6, AppSkin.entries.size)
        assertEquals(
            listOf("editorial", "botanical", "minimalist", "rosewater", "aether", "solstice"),
            AppSkin.entries.map { it.storageKey },
        )
        assert(AppSkin.entries.none { it.storageKey == "contemporary" })
    }
}
