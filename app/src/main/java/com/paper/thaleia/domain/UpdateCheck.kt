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

/** Returns the numeric part of a version, without a leading v or a suffix such as -debug. */
fun versionCore(version: String): String = version.trim()
    .removePrefix("v")
    .removePrefix("V")
    .substringBefore('-')
    .substringBefore('+')

private fun versionParts(version: String): List<Int> =
    versionCore(version).split('.').map { part -> part.toIntOrNull() ?: 0 }
