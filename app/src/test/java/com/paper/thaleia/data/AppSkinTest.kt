package com.paper.thaleia.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSkinTest {
    @Test
    fun `maps stored skin keys and falls back to Cassonada`() {
        assertEquals(AppSkin.WARM, AppSkin.fromKey(null))
        assertEquals(AppSkin.WARM, AppSkin.fromKey("unknown"))
        AppSkin.entries.forEach { skin ->
            assertEquals(skin, AppSkin.fromKey(skin.storageKey))
        }
    }
}
