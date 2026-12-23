package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryOrderTest {

    @Test
    fun `normalize keeps chosen order and appends missing categories`() {
        val order = normalizeCategoryOrder(
            listOf(LogCategory.WEIGHT, LogCategory.DISCHARGE, LogCategory.WEIGHT),
        )

        assertEquals(LogCategory.WEIGHT, order.first())
        assertEquals(LogCategory.DISCHARGE, order[1])
        assertEquals(LogCategory.entries.toSet(), order.toSet())
    }

    @Test
    fun `parse and encode round trip keeps custom order`() {
        val order = listOf(
            LogCategory.CONTRACEPTION,
            LogCategory.FLOW,
            LogCategory.MOOD,
            LogCategory.SYMPTOMS,
            LogCategory.PAIN,
            LogCategory.SLEEP,
            LogCategory.LIBIDO,
            LogCategory.DISCHARGE,
            LogCategory.DIGESTION,
            LogCategory.WEIGHT,
        )

        assertEquals(order, parseCategoryOrder(encodeCategoryOrder(order)))
    }

    @Test
    fun `invalid keys fall back to default order`() {
        assertEquals(DEFAULT_LOG_CATEGORY_ORDER, parseCategoryOrder("unknown,,,"))
        assertEquals(DEFAULT_LOG_CATEGORY_ORDER, parseCategoryOrder(null))
    }

    @Test
    fun `hidden categories parse encode and are removed from visible order`() {
        val hidden = parseHiddenCategories("weight,mood,unknown")

        assertEquals(setOf(LogCategory.MOOD, LogCategory.WEIGHT), hidden)
        assertEquals("mood,weight", encodeHiddenCategories(hidden))
        assertEquals(
            DEFAULT_LOG_CATEGORY_ORDER.filterNot { it in hidden },
            visibleCategoryOrder(DEFAULT_LOG_CATEGORY_ORDER, hidden),
        )
        assertEquals(emptySet<LogCategory>(), parseHiddenCategories(null))
        assertEquals(DEFAULT_LOG_CATEGORY_ORDER, visibleCategoryOrder(DEFAULT_LOG_CATEGORY_ORDER, emptySet()))
    }
}
