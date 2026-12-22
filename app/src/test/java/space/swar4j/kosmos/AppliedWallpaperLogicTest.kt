package space.swar4j.kosmos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppliedWallpaperLogicTest {

    @Test
    fun detectImageExtension_identifiesSupportedMagicBytes() {
        assertEquals("jpg", AppliedWallpaperLogic.detectImageExtension(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
        assertEquals(
            "png",
            AppliedWallpaperLogic.detectImageExtension(
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
            )
        )
        assertEquals("gif", AppliedWallpaperLogic.detectImageExtension("GIF89a\u0001\u0000".toByteArray(Charsets.US_ASCII)))
        assertEquals("gif", AppliedWallpaperLogic.detectImageExtension("GIF87a\u0001\u0000".toByteArray(Charsets.US_ASCII)))
        assertEquals("webp", AppliedWallpaperLogic.detectImageExtension("RIFF\u0000\u0000\u0000\u0000WEBP".toByteArray(Charsets.US_ASCII)))
        assertNull(AppliedWallpaperLogic.detectImageExtension(byteArrayOf(0x00, 0x01, 0x02, 0x03)))
        assertNull(AppliedWallpaperLogic.detectImageExtension(byteArrayOf()))
    }

    @Test
    fun resolveLockMirrorState_handlesMirroredSameAndDistinctIds() {
        assertEquals(true to false, AppliedWallpaperLogic.resolveLockMirrorState(homeWallpaperId = 7, lockWallpaperId = -1))
        assertEquals(false to true, AppliedWallpaperLogic.resolveLockMirrorState(homeWallpaperId = 7, lockWallpaperId = 7))
        assertEquals(false to false, AppliedWallpaperLogic.resolveLockMirrorState(homeWallpaperId = 7, lockWallpaperId = 12))
        assertEquals(true to false, AppliedWallpaperLogic.resolveLockMirrorState(homeWallpaperId = -1, lockWallpaperId = -1))
    }

    @Test
    fun classifyAvailability_distinguishesStaticLivePermissionAndRestricted() {
        assertEquals(
            AppliedWallpaperStatus.AVAILABLE_STATIC,
            AppliedWallpaperLogic.classifyAvailability(
                isLive = false,
                isArkaLive = false,
                hasCapturedFile = true,
                permissionDenied = false,
                hasMediaPermission = true
            )
        )
        assertEquals(
            AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA,
            AppliedWallpaperLogic.classifyAvailability(
                isLive = true,
                isArkaLive = true,
                hasCapturedFile = true,
                permissionDenied = false,
                hasMediaPermission = true
            )
        )
        assertEquals(
            AppliedWallpaperStatus.LIVE_THIRD_PARTY,
            AppliedWallpaperLogic.classifyAvailability(
                isLive = true,
                isArkaLive = false,
                hasCapturedFile = false,
                permissionDenied = false,
                hasMediaPermission = true
            )
        )
        assertEquals(
            AppliedWallpaperStatus.UNAVAILABLE_PERMISSION,
            AppliedWallpaperLogic.classifyAvailability(
                isLive = false,
                isArkaLive = false,
                hasCapturedFile = false,
                permissionDenied = true,
                hasMediaPermission = false
            )
        )
        assertEquals(
            AppliedWallpaperStatus.UNAVAILABLE_RESTRICTED,
            AppliedWallpaperLogic.classifyAvailability(
                isLive = false,
                isArkaLive = false,
                hasCapturedFile = false,
                permissionDenied = true,
                hasMediaPermission = true
            )
        )
        assertEquals(
            AppliedWallpaperStatus.UNAVAILABLE_RESTRICTED,
            AppliedWallpaperLogic.classifyAvailability(
                isLive = false,
                isArkaLive = false,
                hasCapturedFile = false,
                permissionDenied = true,
                hasMediaPermission = false,
                sdkInt = 33
            )
        )
    }

    @Test
    fun actionEligibility_enforcesHonestSaveAndApplyRules() {
        assertTrue(AppliedWallpaperLogic.canSaveToLibrary(AppliedWallpaperStatus.AVAILABLE_STATIC, hasCapturedFile = true))
        assertFalse(AppliedWallpaperLogic.canSaveToLibrary(AppliedWallpaperStatus.LIVE_THIRD_PARTY, hasCapturedFile = false))
        assertFalse(AppliedWallpaperLogic.canSaveToLibrary(AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA, hasCapturedFile = true))

        assertTrue(AppliedWallpaperLogic.canSaveToGallery(AppliedWallpaperStatus.AVAILABLE_STATIC, true, "jpg"))
        assertTrue(AppliedWallpaperLogic.canSaveToGallery(AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA, true, "gif"))
        assertFalse(AppliedWallpaperLogic.canSaveToGallery(AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA, true, "mp4"))
        assertFalse(AppliedWallpaperLogic.canSaveToGallery(AppliedWallpaperStatus.LIVE_THIRD_PARTY, true, "png"))
        assertFalse(AppliedWallpaperLogic.canSaveToGallery(AppliedWallpaperStatus.UNAVAILABLE_RESTRICTED, false, "jpg"))

        assertTrue(AppliedWallpaperLogic.canApplyAsStatic(AppliedWallpaperStatus.AVAILABLE_STATIC, true))
        assertFalse(AppliedWallpaperLogic.canApplyAsStatic(AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA, true))
        assertFalse(AppliedWallpaperLogic.canApplyAsStatic(AppliedWallpaperStatus.UNAVAILABLE_PERMISSION, false))
    }

    @Test
    fun formattingHelpers_handleValidAndMissingMetadata() {
        assertEquals("1080 × 2400", AppliedWallpaperLogic.formatDimensions(1080, 2400))
        assertNull(AppliedWallpaperLogic.formatDimensions(0, 2400))
        assertEquals("2.5 MB", AppliedWallpaperLogic.formatFileSize((2.5 * 1024 * 1024).toLong()))
        assertEquals("512 KB", AppliedWallpaperLogic.formatFileSize(512 * 1024L))
        assertEquals("420 B", AppliedWallpaperLogic.formatFileSize(420L))
        assertNull(AppliedWallpaperLogic.formatFileSize(0L))
    }
}
