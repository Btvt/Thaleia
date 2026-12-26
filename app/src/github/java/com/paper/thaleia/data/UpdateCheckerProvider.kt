package com.paper.thaleia.data

/** GitHub build: the optional update check asks the GitHub releases API. */
object UpdateCheckerProvider {
    fun create(): UpdateChecker = GitHubUpdateChecker()
}
