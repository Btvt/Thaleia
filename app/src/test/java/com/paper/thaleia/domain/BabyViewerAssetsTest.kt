package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BabyViewerAssetsTest {

    private fun assetFile(relativePath: String): File =
        listOf(File("src/main/assets/$relativePath"), File("app/src/main/assets/$relativePath"))
            .firstOrNull { it.isFile }
            ?: error("Could not find asset $relativePath from ${File("").absolutePath}")

    private val database: BabyDevelopmentDatabase by lazy {
        parseBabyDevelopmentDatabase(assetFile("baby/development.json").readText(Charsets.UTF_8))
    }

    private val expectedModels = listOf(
        "stage_early",
        "stage_embryo",
        "stage_embryo_to_fetus",
        "stage_early_fetal",
        "stage_growth_and_movement",
        "stage_stronger_movements",
        "stage_lungs_and_senses",
        "stage_third_trimester_growth",
        "stage_getting_ready",
        "stage_term",
    )

    @Test
    fun `every stage selects its own local model and only the last two share one`() {
        val modelIds = database.stages.associate { it.id to it.modelId }
        assertEquals(expectedModels.toSet(), modelIds.values.toSet())
        assertEquals(10, modelIds.values.toSet().size)
        modelIds.forEach { (stageId, modelId) ->
            assertTrue("$stageId has an unexpected modelId $modelId", Regex("^stage_[a-z_]+$").matches(modelId))
            assertTrue("Missing GLB for $stageId ($modelId)", assetFile("baby/models/$modelId.glb").isFile)
        }
        assertEquals("stage_term", babyDevelopmentStageId(41, isPastDueDate = false)
            .let { database.stage(it)?.modelId })
        assertEquals("stage_term", database.stage("after_due_date")?.modelId)
        assertEquals("stage_early", database.stage("early")?.modelId)
        assertEquals("stage_embryo", database.stage("embryo")?.modelId)
    }

    @Test
    fun `all ten GLB models exist, have the right header and stay small`() {
        var totalBytes = 0L
        val modelFiles = File(assetFile("baby/models/stage_early.glb").parent).listFiles()
            ?.filter { it.extension == "glb" }
            ?.map { it.name }
            ?.toSet()
            ?: emptySet()
        assertEquals(expectedModels.map { "$it.glb" }.toSet(), modelFiles)

        expectedModels.forEach { modelId ->
            val file = assetFile("baby/models/$modelId.glb")
            val bytes = file.readBytes()
            assertEquals("glTF magic for $modelId.glb", "glTF", String(bytes, 0, 4, Charsets.US_ASCII))
            assertEquals("glTF version for $modelId.glb", 2, readIntLe(bytes, 4))
            assertEquals("glTF total length for $modelId.glb", bytes.size, readIntLe(bytes, 8))
            assertTrue("$modelId.glb is too large: ${bytes.size}", bytes.size < 250_000)
            totalBytes += bytes.size
        }
        assertTrue("Total GLB size is too large: $totalBytes", totalBytes < 2_000_000)
    }

    @Test
    fun `viewer page and script only reference local assets and handle transitions`() {
        val html = assetFile("baby/index.html").readText(Charsets.UTF_8)
        val script = assetFile("baby/app.js").readText(Charsets.UTF_8)
        assertTrue(html.contains("./vendor/three.module.min.js"))
        assertTrue(html.contains("./app.js"))
        assertTrue(script.contains("three/addons/loaders/GLTFLoader.js"))
        assertTrue(script.contains("three/addons/controls/OrbitControls.js"))
        assertTrue(script.contains("./models/${'$'}{modelId}.glb"))

        listOf(html, script).forEach { text ->
            assertFalse("Remote URL found in viewer asset", Regex("https?://").containsMatchIn(text))
        }
        assertTrue(html.contains("Content-Security-Policy"))
        assertTrue(script.contains("webglAvailable"))
        assertTrue(script.contains("disposeViewer"))
        assertTrue(script.contains("swapModel"))
        assertTrue(script.contains("startFade"))
        assertTrue(script.contains("setStage"))
    }

    @Test
    fun `three js is vendored with a pinned version and licence`() {
        val three = assetFile("baby/vendor/three.module.min.js").readText(Charsets.UTF_8)
        assertTrue("Three.js revision marker", three.contains("const t=\"170\""))
        assertTrue(assetFile("baby/vendor/THREE-LICENSE.txt").readText().contains("MIT"))
        assertTrue(assetFile("baby/vendor/addons/loaders/GLTFLoader.js").isFile)
        assertTrue(assetFile("baby/vendor/addons/utils/BufferGeometryUtils.js").isFile)
        assertTrue(assetFile("baby/vendor/addons/controls/OrbitControls.js").isFile)
    }

    @Test
    fun `stage sources keep order without duplicates and use https links`() {
        database.sources.forEach { source ->
            assertTrue("${source.id} must use https", source.url.startsWith("https://"))
        }
        database.stages.forEach { stage ->
            val sources = database.sources(stage)
            assertEquals(stage.sourceIds.distinct(), sources.map { it.id })
            assertEquals(database.sourceNames(stage), sources.map { it.name })
        }
    }

    private fun readIntLe(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
}
