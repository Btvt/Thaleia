package com.paper.thaleia.data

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
            var debugApkUrl: String? = null
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (index in 0 until assets.length()) {
                    val asset = assets.optJSONObject(index) ?: continue
                    val name = asset.optString("name")
                    val downloadUrl = asset.optString("browser_download_url")
                    if (!name.endsWith(".apk", ignoreCase = true) || downloadUrl.isBlank()) continue
                    if (name.endsWith("-debug.apk", ignoreCase = true)) {
                        if (debugApkUrl == null) debugApkUrl = downloadUrl
                    } else if (apkUrl == null) {
                        apkUrl = downloadUrl
                    }
                }
            }
            return ReleaseInfo(
                tagName = tag,
                releaseUrl = releaseUrl,
                apkUrl = apkUrl,
                debugApkUrl = debugApkUrl,
            )
        }
    }
}
