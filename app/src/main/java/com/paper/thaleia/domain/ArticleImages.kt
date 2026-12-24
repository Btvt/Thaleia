package com.paper.thaleia.domain

/**
 * Bundled article images for the "Did You Know" articles.
 * Every article has one main image (assets/articles/<card id>.webp) shown between
 * the intro and the body text. A few articles also have an extra image shown along the text.
 * Images come from Wikimedia Commons (plus one Flickr photo) under free licences, with the
 * source and licence in a small line at the bottom of each image and in assets/articles/CREDITS.md.
 * All images are local assets: no network, no runtime generation.
 */
data class DidYouKnowDiagram(
    val assetPath: String,
    val afterParagraphIndex: Int,
)

fun didYouKnowMainImagePath(cardId: String): String = "articles/$cardId.webp"

val didYouKnowDiagrams: Map<String, List<DidYouKnowDiagram>> = mapOf(
    "cycle_length" to listOf(
        DidYouKnowDiagram("articles/diagram_cycle_wheel.webp", afterParagraphIndex = 0),
    ),
    "ovulation_window" to listOf(
        DidYouKnowDiagram("articles/diagram_fertile_window.webp", afterParagraphIndex = 0),
    ),
    "emergency_contraception" to listOf(
        DidYouKnowDiagram("articles/diagram_emergency_clock.webp", afterParagraphIndex = 0),
    ),
)

fun didYouKnowDiagramsFor(cardId: String): List<DidYouKnowDiagram> =
    didYouKnowDiagrams[cardId].orEmpty()
