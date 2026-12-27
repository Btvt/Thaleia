package com.paper.thaleia.ui

import androidx.annotation.StringRes
import com.paper.thaleia.R
import com.paper.thaleia.domain.isNewerVersion
import com.paper.thaleia.domain.versionCore

data class ReleaseNote(
    val version: String,
    @param:StringRes val bodyRes: Int,
)

/** Earlier releases, newest first. The current release uses R.string.whats_new_body. */
private val previousReleaseNotes = listOf(
    ReleaseNote("0.5.0", R.string.whats_new_body_050),
    ReleaseNote("0.4.0", R.string.whats_new_body_040),
    ReleaseNote("0.3.0", R.string.whats_new_body_030),
    ReleaseNote("0.2.1", R.string.whats_new_body_021),
    ReleaseNote("0.2.0", R.string.whats_new_body_020),
    ReleaseNote("0.1.0", R.string.whats_new_body_010),
    ReleaseNote("0.0.1", R.string.whats_new_body_001),
)

/**
 * Returns every release note between [lastSeenVersion] and [currentVersion].
 * When [lastSeenVersion] is null, all known releases up to [currentVersion] are returned.
 */
internal fun releaseNotesForUpdate(
    currentVersion: String,
    lastSeenVersion: String?,
): List<ReleaseNote> {
    val currentCore = versionCore(currentVersion)
    val notes = mutableListOf<ReleaseNote>()
    if (lastSeenVersion == null || isNewerVersion(currentCore, lastSeenVersion)) {
        notes += ReleaseNote(currentCore, R.string.whats_new_body)
    }
    previousReleaseNotes.forEach { release ->
        if (release.version == currentCore) return@forEach
        if (isNewerVersion(release.version, currentCore)) return@forEach
        if (lastSeenVersion != null && !isNewerVersion(release.version, lastSeenVersion)) {
            return@forEach
        }
        notes += release
    }
    return notes
}
