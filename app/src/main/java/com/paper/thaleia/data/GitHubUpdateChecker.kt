package com.paper.thaleia.data

import android.content.Context
import com.paper.thaleia.domain.ReleaseInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

interface UpdateChecker {
    suspend fun fetchLatestRelease(): ReleaseInfo?
}

class GitHubUpdateChecker(
    private val latestReleaseUrl: String = LATEST_RELEASE_URL,
) : UpdateChecker {
    override suspend fun fetchLatestRelease(): ReleaseInfo? = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(latestReleaseUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MILLIS
                readTimeout = TIMEOUT_MILLIS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Thaleia-Android")
            }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseLatestRelease(body)
            } finally {
                connection.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/Btvt/Thaleia/releases/latest"
        private const val TIMEOUT_MILLIS = 10_000

        internal fun parseLatestRelease(json: String): ReleaseInfo? {
            val root = JSONObject(json)
            val tag = root.optString("tag_name").takeIf { it.isNotBlank() } ?: return null
            val releaseUrl = root.optString("html_url").takeIf { it.isNotBlank() } ?: return null
            var apkUrl: String? = null
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (index in 0 until assets.length()) {
                    val asset = assets.optJSONObject(index) ?: continue
                    val name = asset.optString("name")
                    val downloadUrl = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                        apkUrl = downloadUrl
                        break
                    }
                }
            }
            return ReleaseInfo(tagName = tag, releaseUrl = releaseUrl, apkUrl = apkUrl)
        }
    }
}

class UpdatePreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun lastCheckedDay(): Long? {
        val day = preferences.getLong(KEY_LAST_CHECKED_DAY, NOT_CHECKED)
        return day.takeIf { it != NOT_CHECKED }
    }

    fun setLastCheckedDay(day: Long) {
        preferences.edit().putLong(KEY_LAST_CHECKED_DAY, day).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "thaleia_update_check"
        const val KEY_LAST_CHECKED_DAY = "last_checked_day"
        const val NOT_CHECKED = -1L
    }
}
