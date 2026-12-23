package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class DidYouKnowTest {
    @Test
    fun everyCardHasUniqueIdSourceAndDate() {
        val ids = didYouKnowCards.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(didYouKnowCards.isNotEmpty())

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
    fun cardsDoNotShareTitleOrBodyResources() {
        assertEquals(
            didYouKnowCards.size,
            didYouKnowCards.map { it.titleRes }.toSet().size,
        )
        assertEquals(
            didYouKnowCards.size,
            didYouKnowCards.map { it.bodyRes }.toSet().size,
        )
    }
}
