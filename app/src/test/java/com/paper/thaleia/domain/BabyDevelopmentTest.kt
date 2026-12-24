package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BabyDevelopmentTest {
    @Test
    fun `stages are ordered and contiguous from week zero`() {
        val stages = BABY_DEVELOPMENT_STAGES
        assertEquals(0, stages.first().startWeek)
        stages.zipWithNext().forEach { (current, next) ->
            val end = current.endWeek
            assertEquals("Stage ${current.id} must end before ${next.id}", end?.plus(1), next.startWeek)
        }
    }

    @Test
    fun `each week maps to its stage`() {
        val expected = mapOf(
            0 to "early",
            3 to "early",
            4 to "embryo",
            8 to "embryo",
            9 to "embryo_to_fetus",
            12 to "embryo_to_fetus",
            13 to "early_fetal",
            16 to "early_fetal",
            17 to "growth_and_movement",
            20 to "growth_and_movement",
            21 to "stronger_movements",
            24 to "stronger_movements",
            25 to "lungs_and_senses",
            28 to "lungs_and_senses",
            29 to "third_trimester_growth",
            32 to "third_trimester_growth",
            33 to "getting_ready",
            36 to "getting_ready",
            37 to "term",
            40 to "term",
        )
        expected.forEach { (week, id) ->
            assertEquals("week $week", id, babyDevelopmentStageId(week))
        }
    }

    @Test
    fun `a 41 week term stays at term until the due date passes`() {
        assertEquals("term", babyDevelopmentStageId(41, isPastDueDate = false))
        assertEquals(BABY_STAGE_AFTER_DUE_DATE_ID, babyDevelopmentStageId(41, isPastDueDate = true))
    }

    @Test
    fun `after due date is used for both term lengths`() {
        assertEquals(BABY_STAGE_AFTER_DUE_DATE_ID, babyDevelopmentStageId(40, isPastDueDate = true))
        assertEquals(BABY_STAGE_AFTER_DUE_DATE_ID, babyDevelopmentStageId(42, isPastDueDate = true))
        assertEquals("term", babyDevelopmentStageId(45, isPastDueDate = false))
    }

    @Test
    fun `weeks before the start use the early stage`() {
        assertEquals("early", babyDevelopmentStageId(-1))
    }
}
