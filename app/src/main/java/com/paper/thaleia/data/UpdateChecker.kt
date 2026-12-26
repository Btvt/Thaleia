package com.paper.thaleia.data

import com.paper.thaleia.domain.ReleaseInfo

interface UpdateChecker {
    suspend fun fetchLatestRelease(): ReleaseInfo?
}
