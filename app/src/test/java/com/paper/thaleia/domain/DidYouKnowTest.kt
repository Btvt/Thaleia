package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class DidYouKnowTest {
    @Test
    fun everyCardHasUniqueIdSourceAndDate() {
        val ids = didYouKnowCards.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue("Expected a broad card set", didYouKnowCards.size >= 60)

        didYouKnowCards.forEach { card ->
            assertTrue("Blank source name for ${card.id}", card.sourceName.isNotBlank())
            assertTrue("Missing source date for ${card.id}", card.sourceDate != null)
            val uri = URI(card.sourceUrl)
            assertEquals("https", uri.scheme)
            assertTrue(
                "Unexpected source host for ${card.id}: ${uri.host}",
                uri.host in DidYouKnowSources.allowedHosts,
            )
        }
    }

    @Test
    fun everyTopicHasAtLeastOneCard() {
        DidYouKnowTopic.entries.forEach { topic ->
            assertTrue(
                "No card for topic $topic",
                didYouKnowCards.any { it.topic == topic },
            )
        }
    }

    @Test
    fun everyCardHasAtLeastOneKeyword() {
        didYouKnowCards.forEach { card ->
            assertTrue("No keyword for ${card.id}", card.keywords.isNotEmpty())
        }
    }

    @Test
    fun cardsDoNotShareTitleSummaryOrDetailResources() {
        assertEquals(
            didYouKnowCards.size,
            didYouKnowCards.map { it.titleRes }.toSet().size,
        )
        assertEquals(
            didYouKnowCards.size,
            didYouKnowCards.map { it.summaryRes }.toSet().size,
        )
        assertEquals(
            didYouKnowCards.size,
            didYouKnowCards.map { it.detailRes }.toSet().size,
        )
        assertEquals(
            didYouKnowCards.size * 2,
            (didYouKnowCards.map { it.summaryRes } + didYouKnowCards.map { it.detailRes }).toSet().size,
        )
    }

    @Test
    fun searchMatchesKeywordsTitleAndIgnoresAccents() {
        assertTrue(
            matchesDidYouKnowQuery(
                query = "mycose",
                title = "Thrush",
                summary = "A common yeast infection.",
                topic = "Infections",
                keywordLabels = listOf("Thrush (mycose)", "Hygiene"),
            ),
        )
        assertTrue(
            matchesDidYouKnowQuery(
                query = "regles irregulieres",
                title = "Are irregular periods always a health problem?",
                summary = "Not always.",
                topic = "Règles et troubles",
                keywordLabels = listOf("Règles irrégulières"),
            ),
        )
        assertTrue(
            matchesDidYouKnowQuery(
                query = "  CUP  ",
                title = "Period products",
                summary = "Pads, tampons, cups and underwear.",
                topic = "Hygiene",
                keywordLabels = listOf("Menstrual cup"),
            ),
        )
        assertFalse(
            matchesDidYouKnowQuery(
                query = "endometriosis",
                title = "Period products",
                summary = "Pads and tampons.",
                topic = "Hygiene",
                keywordLabels = listOf("Pads", "Tampons"),
            ),
        )
    }
}
