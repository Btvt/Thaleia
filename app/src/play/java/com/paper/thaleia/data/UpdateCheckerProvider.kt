package com.paper.thaleia.data

import com.paper.thaleia.domain.ReleaseInfo

/** Play build: Google Play handles updates, so the app never contacts GitHub. */
object UpdateCheckerProvider {
    fun create(): UpdateChecker = object : UpdateChecker {
        override suspend fun fetchLatestRelease(): ReleaseInfo? = null
    }
}
