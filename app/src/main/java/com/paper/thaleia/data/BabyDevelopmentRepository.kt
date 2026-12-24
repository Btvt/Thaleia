package com.paper.thaleia.data

import android.content.Context
import com.paper.thaleia.domain.BabyDevelopmentDatabase
import com.paper.thaleia.domain.parseBabyDevelopmentDatabase

/**
 * Loads the bundled Pregnancy Development Database once and keeps it in memory.
 *
 * The JSON asset ships inside the APK. No network, database engine or external service is
 * used. The app never blocks on 3D or on this file: if loading fails, callers get null and
 * show a simple message.
 */
object BabyDevelopmentRepository {
    private const val ASSET_PATH = "baby/development.json"

    @Volatile
    private var cached: BabyDevelopmentDatabase? = null

    @Volatile
    private var failed = false

    fun load(context: Context): BabyDevelopmentDatabase? {
        cached?.let { return it }
        if (failed) return null
        synchronized(this) {
            cached?.let { return it }
            if (failed) return null
            return try {
                val json = context.applicationContext.assets
                    .open(ASSET_PATH)
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                parseBabyDevelopmentDatabase(json).also { cached = it }
            } catch (_: Exception) {
                failed = true
                null
            }
        }
    }
}
