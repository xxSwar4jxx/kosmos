package space.swar4j.kosmos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArkaUpdateLifecycleTest {

    @Test
    fun parsesReleaseJsonWithNullBodyAndExtractsDigestAndSize() {
        val json = """
            [
              {
                "tag_name": "arka-build-383-1",
                "name": "Build 383",
                "draft": false,
                "prerelease": false,
                "body": "Old release",
                "html_url": "https://github.com/xxSwar4jxx/kosmos/releases/tag/arka-build-383-1",
                "assets": [
                  {
                    "name": "Arka-383.apk",
                    "browser_download_url": "https://github.com/xxSwar4jxx/kosmos/releases/download/arka-build-383-1/Arka-383.apk",
                    "size": 90000000
                  }
                ]
              },
              {
                "tag_name": "arka-build-384-1",
                "name": "Arka 0.9.4 (384)",
                "draft": false,
                "prerelease": true,
                "body": null,
                "html_url": "https://github.com/xxSwar4jxx/kosmos/releases/tag/arka-build-384-1",
                "assets": [
                  {
                    "name": "Arka-384.apk",
                    "browser_download_url": "https://github.com/xxSwar4jxx/kosmos/releases/download/arka-build-384-1/Arka-384.apk",
                    "size": 97235842,
                    "digest": "sha256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
                  }
                ]
              },
              {
                "tag_name": "arka-build-390-1",
                "name": "Draft 390",
                "draft": true,
                "body": "Should be ignored",
                "assets": [
                  {
                    "name": "Arka-390.apk",
                    "browser_download_url": "https://github.com/xxSwar4jxx/kosmos/releases/download/arka-build-390-1/Arka-390.apk"
                  }
                ]
              }
            ]
        """.trimIndent()

        val update = ArkaUpdateLogic.parseLatestUpdateFromReleasesJson(json, currentVersionCode = 383)
        assertNotNull(update)
        assertEquals(384, update!!.buildNumber)
        assertEquals("", update.releaseNotes)
        assertTrue(update.isPrerelease)
        assertEquals(97_235_842L, update.expectedSizeBytes)
        assertEquals(
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            update.expectedSha256
        )

        // When already on build 384, no update should be returned.
        assertNull(ArkaUpdateLogic.parseLatestUpdateFromReleasesJson(json, currentVersionCode = 384))
    }

    @Test
    fun normalizesNullAndLiteralNullReleaseNotes() {
        assertEquals("", ArkaUpdateLogic.normalizeReleaseNotes(null, isJsonNull = true))
        assertEquals("", ArkaUpdateLogic.normalizeReleaseNotes("null"))
        assertEquals("", ArkaUpdateLogic.normalizeReleaseNotes("  NULL  "))
        assertEquals("", ArkaUpdateLogic.normalizeReleaseNotes("   "))
        assertEquals("Bug fixes", ArkaUpdateLogic.normalizeReleaseNotes("  Bug fixes  "))
    }

    @Test
    fun validatesApkUrlsAndSha256Digests() {
        assertTrue(ArkaUpdateLogic.isValidApkUrl("https://github.com/xxSwar4jxx/kosmos/releases/download/arka-build-384-1/Arka.apk"))
        assertFalse(ArkaUpdateLogic.isValidApkUrl("http://github.com/xxSwar4jxx/kosmos/releases/download/1/Arka.apk"))
        assertFalse(ArkaUpdateLogic.isValidApkUrl("https://evil.example.com/Arka.apk"))

        assertEquals(
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            ArkaUpdateLogic.parseSha256Digest("sha256:0123456789ABCDEF0123456789abcdef0123456789abcdef0123456789abcdef")
        )
        assertNull(ArkaUpdateLogic.parseSha256Digest("not-a-hash"))
        assertNull(ArkaUpdateLogic.parseSha256Digest(null))
    }

    @Test
    fun computesDownloadProgressAndTimeouts() {
        assertNull(ArkaUpdateLogic.computeDownloadProgress(1024L, -1L))
        assertNull(ArkaUpdateLogic.computeDownloadProgress(0L, 0L))
        assertEquals(0, ArkaUpdateLogic.computeDownloadProgress(0L, 1000L))
        assertEquals(50, ArkaUpdateLogic.computeDownloadProgress(500L, 1000L))
        assertEquals(100, ArkaUpdateLogic.computeDownloadProgress(1200L, 1000L))

        assertFalse(ArkaUpdateLogic.isMissingRowTimedOut(null, 100_000L))
        assertFalse(ArkaUpdateLogic.isMissingRowTimedOut(10_000L, 20_000L))
        assertTrue(ArkaUpdateLogic.isMissingRowTimedOut(10_000L, 25_000L))

        assertFalse(ArkaUpdateLogic.isDownloadStalled(1_000L, 30_000L, isPending = true, isPaused = false))
        assertTrue(ArkaUpdateLogic.isDownloadStalled(1_000L, 46_000L, isPending = true, isPaused = false))
        assertFalse(ArkaUpdateLogic.isDownloadStalled(1_000L, 50_000L, isPending = false, isPaused = false))
        assertTrue(ArkaUpdateLogic.isDownloadStalled(1_000L, 61_000L, isPending = false, isPaused = false))
    }

    @Test
    fun classifiesAllPackageInstallerStatusesAndVersionVerification() {
        assertEquals(
            InstallOutcomeKind.PENDING_USER_ACTION,
            ArkaUpdateLogic.classifyInstallerStatus(ArkaUpdateLogic.STATUS_PENDING_USER_ACTION, null).kind
        )
        assertEquals(
            InstallOutcomeKind.SUCCESS,
            ArkaUpdateLogic.classifyInstallerStatus(ArkaUpdateLogic.STATUS_SUCCESS, null).kind
        )
        assertEquals(
            InstallOutcomeKind.CANCELLED,
            ArkaUpdateLogic.classifyInstallerStatus(ArkaUpdateLogic.STATUS_FAILURE_ABORTED, "User aborted").kind
        )
        val conflict = ArkaUpdateLogic.classifyInstallerStatus(ArkaUpdateLogic.STATUS_FAILURE_CONFLICT, null)
        assertEquals(InstallOutcomeKind.FAILED, conflict.kind)
        assertTrue(conflict.reason!!.contains("Signature", ignoreCase = true))

        val storage = ArkaUpdateLogic.classifyInstallerStatus(ArkaUpdateLogic.STATUS_FAILURE_STORAGE, null)
        assertEquals(InstallOutcomeKind.FAILED, storage.kind)
        assertTrue(storage.reason!!.contains("storage", ignoreCase = true))

        assertFalse(ArkaUpdateLogic.isInstalledBuildUpToDate(383, 384))
        assertTrue(ArkaUpdateLogic.isInstalledBuildUpToDate(384, 384))
        assertTrue(ArkaUpdateLogic.isInstalledBuildUpToDate(385, 384))
    }
}
