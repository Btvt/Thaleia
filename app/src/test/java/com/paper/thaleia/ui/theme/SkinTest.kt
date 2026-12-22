package com.paper.thaleia.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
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
        assertEquals(6, definitions.map { it.lightColors.primary }.distinct().size)
        assertEquals(6, definitions.map { it.lightColors.background }.distinct().size)
        assertEquals(6, definitions.map { it.darkColors.background }.distinct().size)
        assertEquals(6, definitions.map { it.lightBackground }.distinct().size)
        assertEquals(6, definitions.map { it.darkBackground }.distinct().size)
        assertEquals(6, definitions.map { it.art.lightHero }.distinct().size)
        assertTrue(definitions.map { it.cornerRadius }.distinct().size >= 5)
        assertTrue(definitions.map { it.typography.headlineLarge.fontFamily }.distinct().size >= 2)
        assertTrue(definitions.map { it.icons.today }.distinct().size == 6)
    }

    @Test
    fun `editorial aether and solstice use serif headings while minimalist rosewater do not`() {
        assertTrue(skinDefinition(AppSkin.EDITORIAL).usesSerifHeadings)
        assertTrue(skinDefinition(AppSkin.AETHER).usesSerifHeadings)
        assertTrue(skinDefinition(AppSkin.SOLSTICE).usesSerifHeadings)
        assertTrue(!skinDefinition(AppSkin.MINIMALIST).usesSerifHeadings)
        assertTrue(!skinDefinition(AppSkin.ROSEWATER).usesSerifHeadings)
    }

    @Test
    fun `minimalist has soft rounded corners and no hard geometry`() {
        val minimalist = skinDefinition(AppSkin.MINIMALIST)
        assertTrue(minimalist.cornerRadius >= 20.dp)
        assertTrue(minimalist.shapes.small is RoundedCornerShape)
        assertTrue(minimalist.shapes.medium is RoundedCornerShape)
        assertNotEquals(
            minimalist.typography.headlineLarge.fontFamily,
            skinDefinition(AppSkin.EDITORIAL).typography.headlineLarge.fontFamily,
        )
    }
}
