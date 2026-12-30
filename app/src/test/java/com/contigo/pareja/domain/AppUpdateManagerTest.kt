package com.contigo.pareja.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    private val manager = AppUpdateManager()

    @Test
    fun `parses version manifest and detects newer versionCode`() {
        val raw = """
            {
              "versionCode": 105,
              "versionName": "1.0.5",
              "apkUrl": "https://github.com/kyarah8-ops/contigo/releases/download/v1.0.5/Contigo.apk",
              "releaseNotes": "Mejoras en juegos"
            }
        """.trimIndent()

        val manifest = manager.parseManifestJson(raw)
        assertNotNull(manifest)
        assertEquals(105, manifest?.versionCode)
        assertTrue(AppUpdateManager.isNewerVersion(104, manifest!!))
        assertFalse(AppUpdateManager.isNewerVersion(105, manifest))
        assertFalse(AppUpdateManager.isNewerVersion(106, manifest))
    }

    @Test
    fun `parses GitHub Release response fallback and extracts apk asset`() {
        val releaseJson = """
            {
              "tag_name": "v1.0.8",
              "body": "Nuevo juego de ruleta",
              "assets": [
                {
                  "name": "Contigo-v1.0.8.apk",
                  "browser_download_url": "https://github.com/kyarah8-ops/contigo/releases/download/v1.0.8/Contigo-v1.0.8.apk"
                }
              ]
            }
        """.trimIndent()

        val manifest = manager.parseGitHubReleaseJson(releaseJson)
        assertNotNull(manifest)
        assertEquals(108, manifest?.versionCode)
        assertEquals("1.0.8", manifest?.versionName)
        assertEquals("Nuevo juego de ruleta", manifest?.releaseNotes)
    }

    @Test
    fun `normalizes GitHub repository URL or slug cleanly`() {
        assertEquals(
            "kyarah8-ops/contigo-pareja",
            AppUpdateManager.normalizeRepoSlug("https://github.com/kyarah8-ops/contigo-pareja.git")
        )
        assertEquals(
            "kyarah8-ops/contigo-pareja",
            AppUpdateManager.normalizeRepoSlug(" kyarah8-ops/contigo-pareja/ ")
        )
    }
}
