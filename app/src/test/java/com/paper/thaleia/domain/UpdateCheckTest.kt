package com.paper.thaleia.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckTest {

    @Test
    fun `newer tag with v prefix is detected`() {
        assertTrue(isNewerVersion("v1.0.1", "1.0"))
        assertTrue(isNewerVersion("v2.0", "1.9.9"))
        assertTrue(isNewerVersion("1.0.1", "1.0.0"))
    }

    @Test
    fun `same version is not newer`() {
        assertFalse(isNewerVersion("v1.0", "1.0"))
        assertFalse(isNewerVersion("1.0.0", "1.0"))
        assertFalse(isNewerVersion("v1.0", "1.0.0"))
    }

    @Test
    fun `older tag is not newer`() {
        assertFalse(isNewerVersion("v1.0", "1.0.1"))
        assertFalse(isNewerVersion("0.9.9", "1.0"))
    }

    @Test
    fun `build suffix is ignored`() {
        assertFalse(isNewerVersion("v1.2.0-beta", "1.2.0"))
        assertTrue(isNewerVersion("v1.3.0-beta", "1.2.0"))
    }

    @Test
    fun `download url prefers apk asset`() {
        val withApk = ReleaseInfo("v1.1", "https://example/release", "https://example/app.apk")
        val withoutApk = ReleaseInfo("v1.1", "https://example/release", null)
        assertTrue(updateDownloadUrl(withApk) == "https://example/app.apk")
        assertTrue(updateDownloadUrl(withoutApk) == "https://example/release")
    }

    @Test
    fun `debug build downloads debug apk`() {
        val release = ReleaseInfo(
            "v1.1",
            "https://example/release",
            apkUrl = "https://example/app.apk",
            debugApkUrl = "https://example/app-debug.apk",
        )
        assertTrue(updateDownloadUrl(release, isDebug = false) == "https://example/app.apk")
        assertTrue(updateDownloadUrl(release, isDebug = true) == "https://example/app-debug.apk")
    }

    @Test
    fun `debug build falls back to release page without debug apk`() {
        val release = ReleaseInfo("v1.1", "https://example/release", "https://example/app.apk")
        assertTrue(updateDownloadUrl(release, isDebug = true) == "https://example/release")
    }
}
