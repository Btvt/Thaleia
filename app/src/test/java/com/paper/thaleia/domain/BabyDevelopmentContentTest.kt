package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.time.LocalDate

class BabyDevelopmentContentTest {

    private val jsonText: String by lazy {
        val file = listOf(
            File("src/main/assets/baby/development.json"),
            File("app/src/main/assets/baby/development.json"),
        ).firstOrNull { it.isFile }
            ?: error("Could not find development.json from ${File("").absolutePath}")
        file.readText(Charsets.UTF_8)
    }

    private val database: BabyDevelopmentDatabase by lazy {
        parseBabyDevelopmentDatabase(jsonText)
    }

    @Test
    fun `bundled database parses with the current schema and all fixed stages`() {
        assertEquals(BABY_DEVELOPMENT_SCHEMA_VERSION, database.schemaVersion)
        assertTrue(database.validatedOn.isNotBlank())
        assertEquals(
            REQUIRED_BABY_STAGE_IDS.toSet(),
            database.stages.map { it.id }.toSet(),
        )
        assertEquals(11, database.stages.size)
        assertTrue(database.sources.isNotEmpty())
    }

    @Test
    fun `framework matches the authoritative Kotlin definitions`() {
        val framework = database.framework
        assertEquals("lmp_completed_weeks_days", framework.gestationalAgeBasis)
        assertEquals(BABY_EMBRYONIC_PERIOD_END_WEEK, framework.embryonicPeriodEndWeek)
        assertEquals(13, framework.trimesterFirstEndWeek)
        assertEquals(27, framework.trimesterSecondEndWeek)
        assertEquals(PREGNANCY_PHASE_IDS, framework.motherPhaseIds)
        assertEquals(DEFAULT_PREGNANCY_PHASE_END_WEEKS, framework.motherPhaseEndWeeks)
    }

    @Test
    fun `every stage has English and French texts and valid sources`() {
        val sourceIds = database.sources.map { it.id }.toSet()
        database.stages.forEach { stage ->
            listOf("title" to stage.title, "summary" to stage.summary, "description" to stage.description)
                .forEach { (label, text) ->
                    assertTrue("${stage.id} $label en blank", text.en.isNotBlank())
                    assertTrue("${stage.id} $label fr blank", text.fr.isNotBlank())
                }
            assertTrue("${stage.id} needs sourceIds", stage.sourceIds.isNotEmpty())
            stage.sourceIds.forEach { assertTrue("${stage.id} unknown source $it", it in sourceIds) }
            assertTrue("${stage.id} needs a modelId", stage.modelId.isNotBlank())
            assertTrue("${stage.id} needs animations", stage.animations.isNotEmpty())
            assertTrue("${stage.id} needs a validatedOn date", stage.validatedOn.isNotBlank())
            assertTrue("${stage.id} needs milestones", stage.milestones.isNotEmpty())
            (stage.milestones + stage.organsAndSenses).forEach { item ->
                assertTrue("${stage.id} item en blank", item.text.en.isNotBlank())
                assertTrue("${stage.id} item fr blank", item.text.fr.isNotBlank())
                assertTrue("${stage.id} item needs a source", item.sourceIds.isNotEmpty())
                item.sourceIds.forEach { assertTrue("${stage.id} item unknown source $it", it in sourceIds) }
            }
            assertTrue("${stage.id} needs discoveries", stage.discoveries.isNotEmpty())
            stage.discoveries.forEach { item ->
                assertTrue("${stage.id} discovery en blank", item.text.en.isNotBlank())
                assertTrue("${stage.id} discovery fr blank", item.text.fr.isNotBlank())
                assertTrue("${stage.id} discovery needs a source", item.sourceIds.isNotEmpty())
                item.sourceIds.forEach { assertTrue("${stage.id} discovery unknown source $it", it in sourceIds) }
            }
            val aspects = stage.discoveries.map { it.aspect }.toSet()
            assertTrue("${stage.id} should tell what is developing", BabyDiscoveryAspect.DEVELOPING in aspects)
            stage.length?.let { length ->
                assertTrue("${stage.id} length range", length.toMm >= length.fromMm && length.fromMm > 0)
                assertTrue("${stage.id} length source", length.sourceId in sourceIds)
            }
            stage.weight?.let { weight ->
                assertTrue("${stage.id} weight range", weight.toG >= weight.fromG && weight.fromG > 0)
                assertTrue("${stage.id} weight source", weight.sourceId in sourceIds)
            }
        }
    }

    @Test
    fun `sources have a name, publisher, url and check date`() {
        database.sources.forEach { source ->
            assertTrue(source.id.isNotBlank())
            assertTrue(source.name.isNotBlank())
            assertTrue(source.publisher.isNotBlank())
            assertTrue(source.url.startsWith("https://"))
            assertTrue(source.checkedOn.isNotBlank())
        }
    }

    @Test
    fun `length basis changes from head to bottom to head to heel in later pregnancy`() {
        val early = database.stage("embryo")?.length
        val late = database.stage("term")?.length
        assertEquals(BabyLengthBasis.CROWN_RUMP, early?.basis)
        assertEquals(BabyLengthBasis.CROWN_HEEL, late?.basis)
        assertNull("Early stage has no measurable length", database.stage("early")?.length)
        assertNull("Mixed length basis stage has no length range", database.stage("growth_and_movement")?.length)
        assertNull("Weight is not given before week 10", database.stage("embryo")?.weight)
    }

    @Test
    fun `stage titles resolve in English and French`() {
        val embryo = database.stage("embryo")!!
        assertEquals("Embryo", embryo.title.resolve("en"))
        assertEquals("Embryon", embryo.title.resolve("fr"))
        assertEquals("Embryon", embryo.title.resolve("fr-FR"))
        assertEquals("Embryo", embryo.title.resolve("en-GB"))
    }

    @Test
    fun `representative early middle and late weeks select the right stage content`() {
        val due = LocalDate.of(2027, 9, 9)
        val state = PregnancyState(active = true, dueDate = due, termWeeks = PREGNANCY_TERM_WEEKS_FRANCE)
        val expected = listOf(
            5 to "embryo",
            10 to "embryo_to_fetus",
            15 to "early_fetal",
            19 to "growth_and_movement",
            23 to "stronger_movements",
            27 to "lungs_and_senses",
            31 to "third_trimester_growth",
            35 to "getting_ready",
            39 to "term",
        )
        expected.forEach { (week, stageId) ->
            // Choose a date that gives completed week `week` and day 2.
            val elapsedDays = week * 7L + 2
            val today = pregnancyLmpFromDueDate(due, PREGNANCY_TERM_WEEKS_FRANCE).plusDays(elapsedDays)
            val progress = pregnancyProgress(state, today)!!
            assertEquals("week $week", week, progress.week)
            assertEquals(2, progress.dayInWeek)
            val selectedStageId = babyDevelopmentStageId(progress.week, progress.daysUntilDue < 0)
            assertEquals("week $week", stageId, selectedStageId)
            val content = database.stage(selectedStageId)
            assertNotNull("week $week content missing", content)
            assertTrue("week $week needs sources", database.sourceNames(content!!).isNotEmpty())
            assertFalse(content.summary.en.isBlank())
            assertFalse(content.summary.fr.isBlank())
        }
    }

    @Test
    fun `past due date selects the after due date stage with no new numbers`() {
        val due = LocalDate.of(2027, 9, 9)
        val state = PregnancyState(active = true, dueDate = due, termWeeks = PREGNANCY_TERM_WEEKS_FRANCE)
        val progress = pregnancyProgress(state, due.plusDays(1))!!
        assertTrue(progress.daysUntilDue < 0)
        val stageId = babyDevelopmentStageId(progress.week, progress.daysUntilDue < 0)
        assertEquals(BABY_STAGE_AFTER_DUE_DATE_ID, stageId)
        val content = database.stage(stageId)!!
        assertNull(content.length)
        assertNull(content.weight)
        assertEquals("stage_term", content.modelId)
    }

    @Test
    fun `parser rejects bad data`() {
        assertRejected(jsonText.replace("\"schemaVersion\": 2", "\"schemaVersion\": 99"))
        assertRejected(jsonText.replaceFirst("\"aspect\": \"developing\"", "\"aspect\": \"made_up\""))
        assertRejected(jsonText.replace("\"id\": \"embryo\"", "\"id\": \"made_up\""))
        assertRejected(
            jsonText.replace(
                "\"fr\": \"Embryon\"",
                "\"fr\": \"\"",
            ),
        )
        assertRejected(jsonText.replaceFirst("\"nhs_movements\"", "\"missing_source\""))
        val invertedLength = jsonText.replace(
            Regex("\"fromMm\":\\s*2,\\s*\"toMm\":\\s*16,"),
            "\"fromMm\": 16,\n        \"toMm\": 2,",
        )
        assertTrue(invertedLength != jsonText)
        assertRejected(invertedLength)
    }

    private fun assertRejected(json: String) {
        try {
            parseBabyDevelopmentDatabase(json)
            fail("Expected bad data to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}
