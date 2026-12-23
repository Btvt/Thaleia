package com.paper.thaleia.domain

data class ReleaseInfo(
    val tagName: String,
    val releaseUrl: String,
    val apkUrl: String? = null,
    val debugApkUrl: String? = null,
)

fun updateDownloadUrl(release: ReleaseInfo, isDebug: Boolean = false): String =
    (if (isDebug) release.debugApkUrl else release.apkUrl) ?: release.releaseUrl

/**
 * Returns true when [latestTag] is a newer version than [currentVersion].
 * Tags may have a leading "v" and a suffix such as "-beta".
 */
fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
    val latestParts = versionParts(latestTag)
    val currentParts = versionParts(currentVersion)
    val size = maxOf(latestParts.size, currentParts.size)
    for (index in 0 until size) {
        val latestPart = latestParts.getOrElse(index) { 0 }
        val currentPart = currentParts.getOrElse(index) { 0 }
        if (latestPart != currentPart) return latestPart > currentPart
    }
    return false
}

private fun versionParts(version: String): List<Int> {
    val core = version.trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .substringBefore('+')
    return core.split('.').map { part -> part.toIntOrNull() ?: 0 }
}
