package com.paper.thaleia.ui.theme

import androidx.compose.ui.unit.dp
import com.paper.thaleia.data.AppSkin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkinTest {
    @Test
    fun `every skin has a distinct palette typography and shape system`() {
        val definitions = AppSkin.entries.map { skinDefinition(it) }
        assertEquals(AppSkin.entries.toSet(), definitions.map { it.appSkin }.toSet())
        assertEquals(4, definitions.map { it.lightColors.primary }.distinct().size)
        assertEquals(4, definitions.map { it.lightColors.background }.distinct().size)
        assertEquals(4, definitions.map { it.darkColors.background }.distinct().size)
        assertEquals(4, definitions.map { it.lightBackground }.distinct().size)
        assertEquals(4, definitions.map { it.darkBackground }.distinct().size)
        assertTrue(definitions.map { it.cornerRadius }.distinct().size >= 3)
        assertTrue(definitions.map { it.typography.headlineLarge.fontFamily }.distinct().size >= 2)
    }

    @Test
    fun `editorial and contemporary differ in heading family`() {
        val editorial = skinDefinition(AppSkin.EDITORIAL)
        val contemporary = skinDefinition(AppSkin.CONTEMPORARY)
        assertNotEquals(editorial.typography.headlineLarge.fontFamily, contemporary.typography.headlineLarge.fontFamily)
        assertNotEquals(editorial.typography.headlineLarge.letterSpacing, contemporary.typography.headlineLarge.letterSpacing)
        assertTrue(editorial.usesSerifHeadings)
        assertTrue(!contemporary.usesSerifHeadings)
        assertEquals(2.dp, contemporary.borderWidth)
    }
}
