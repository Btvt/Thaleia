package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ArticleImagesTest {

    private fun assetFile(relativePath: String): File =
        listOf(File("src/main/assets/$relativePath"), File("app/src/main/assets/$relativePath"))
            .firstOrNull { it.isFile }
            ?: error("Could not find asset $relativePath from ${File("").absolutePath}")

    private fun assertWebp(file: File) {
        val bytes = file.readBytes()
        assertTrue("Image is too small: ${file.name}", bytes.size > 1_000)
        assertTrue("Image is too large for a local asset: ${file.name} (${bytes.size})", bytes.size < 150_000)
        assertEquals("RIFF header for ${file.name}", "RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals("WEBP marker for ${file.name}", "WEBP", String(bytes, 8, 4, Charsets.US_ASCII))
    }

    @Test
    fun everyArticleHasItsOwnMainIllustration() {
        var total = 0L
        didYouKnowCards.forEach { card ->
            val file = assetFile(didYouKnowMainImagePath(card.id))
            assertWebp(file)
            total += file.length()
        }
        assertTrue("Article illustrations should stay small: $total", total < 2_500_000)
        assertEquals(
            "Main illustration paths must be unique",
            didYouKnowCards.size,
            didYouKnowCards.map { didYouKnowMainImagePath(it.id) }.toSet().size,
        )
    }

    @Test
    fun diagramsBelongToKnownArticlesAndExist() {
        didYouKnowDiagrams.forEach { (cardId, diagrams) ->
            assertTrue("Unknown article for diagram: $cardId", didYouKnowCards.any { it.id == cardId })
            assertTrue("No diagram listed for $cardId", diagrams.isNotEmpty())
            diagrams.forEach { diagram ->
                assertTrue("Invalid paragraph index for $cardId", diagram.afterParagraphIndex >= 0)
                assertWebp(assetFile(diagram.assetPath))
            }
        }
        assertTrue("Expected at least one diagram", didYouKnowDiagrams.isNotEmpty())
    }
}
