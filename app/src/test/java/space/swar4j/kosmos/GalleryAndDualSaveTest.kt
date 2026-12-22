package space.swar4j.kosmos

import android.Manifest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryAndDualSaveTest {

    @Test
    fun selectsCorrectPermissionsPerAndroidVersion() {
        assertArrayEquals(
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE),
            GalleryPermissionLogic.requiredPermissions(28)
        )
        assertArrayEquals(
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
            GalleryPermissionLogic.requiredPermissions(29)
        )
        assertArrayEquals(
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
            GalleryPermissionLogic.requiredPermissions(32)
        )
        assertArrayEquals(
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO),
            GalleryPermissionLogic.requiredPermissions(33)
        )
        assertArrayEquals(
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ),
            GalleryPermissionLogic.requiredPermissions(34)
        )
        assertArrayEquals(
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ),
            GalleryPermissionLogic.requiredPermissions(36)
        )
    }

    @Test
    fun evaluatesFullPartialDeniedAndPermanentDenialCorrectly() {
        val full14 = GalleryPermissionLogic.evaluate(
            sdkInt = 34,
            imagesGranted = true,
            videosGranted = true,
            selectedMediaGranted = true,
            legacyReadGranted = false,
            legacyWriteGranted = true,
            hasRequestedBefore = true,
            anyShouldShowRationale = false
        )
        assertEquals(GalleryAccessStatus.FULL, full14.status)
        assertFalse(full14.isPermanentlyDenied)

        val partialSelected14 = GalleryPermissionLogic.evaluate(
            sdkInt = 34,
            imagesGranted = false,
            videosGranted = false,
            selectedMediaGranted = true,
            legacyReadGranted = false,
            legacyWriteGranted = true,
            hasRequestedBefore = true,
            anyShouldShowRationale = false
        )
        assertEquals(GalleryAccessStatus.PARTIAL, partialSelected14.status)
        assertTrue(partialSelected14.selectedMediaGranted)
        assertFalse(partialSelected14.isPermanentlyDenied)

        val partialImagesOnly13 = GalleryPermissionLogic.evaluate(
            sdkInt = 33,
            imagesGranted = true,
            videosGranted = false,
            selectedMediaGranted = false,
            legacyReadGranted = false,
            legacyWriteGranted = true,
            hasRequestedBefore = true,
            anyShouldShowRationale = false
        )
        assertEquals(GalleryAccessStatus.PARTIAL, partialImagesOnly13.status)
        assertTrue(partialImagesOnly13.imagesGranted)
        assertFalse(partialImagesOnly13.videosGranted)

        val deniedRecoverable = GalleryPermissionLogic.evaluate(
            sdkInt = 34,
            imagesGranted = false,
            videosGranted = false,
            selectedMediaGranted = false,
            legacyReadGranted = false,
            legacyWriteGranted = true,
            hasRequestedBefore = true,
            anyShouldShowRationale = true
        )
        assertEquals(GalleryAccessStatus.DENIED, deniedRecoverable.status)
        assertFalse(deniedRecoverable.isPermanentlyDenied)

        val deniedPermanent = GalleryPermissionLogic.evaluate(
            sdkInt = 34,
            imagesGranted = false,
            videosGranted = false,
            selectedMediaGranted = false,
            legacyReadGranted = false,
            legacyWriteGranted = true,
            hasRequestedBefore = true,
            anyShouldShowRationale = false
        )
        assertEquals(GalleryAccessStatus.DENIED, deniedPermanent.status)
        assertTrue(deniedPermanent.isPermanentlyDenied)

        val legacy28ReadOnly = GalleryPermissionLogic.evaluate(
            sdkInt = 28,
            imagesGranted = false,
            videosGranted = false,
            selectedMediaGranted = false,
            legacyReadGranted = true,
            legacyWriteGranted = false,
            hasRequestedBefore = true,
            anyShouldShowRationale = true
        )
        assertEquals(GalleryAccessStatus.PARTIAL, legacy28ReadOnly.status)
    }

    @Test
    fun firstLaunchPromptOnlyShowsOnceAfterLanguageSelection() {
        assertFalse(GalleryPermissionLogic.shouldShowFirstLaunchPrompt(false, languageSelected = false, GalleryAccessStatus.DENIED))
        assertTrue(GalleryPermissionLogic.shouldShowFirstLaunchPrompt(false, languageSelected = true, GalleryAccessStatus.DENIED))
        assertTrue(GalleryPermissionLogic.shouldShowFirstLaunchPrompt(false, languageSelected = true, GalleryAccessStatus.PARTIAL))
        assertFalse(GalleryPermissionLogic.shouldShowFirstLaunchPrompt(false, languageSelected = true, GalleryAccessStatus.FULL))
        assertFalse(GalleryPermissionLogic.shouldShowFirstLaunchPrompt(true, languageSelected = true, GalleryAccessStatus.DENIED))
    }

    @Test
    fun galleryExportLogicHandlesFormatsFilenamesAndIndependentOutcomes() {
        assertEquals("jpg", GalleryExportLogic.normalizeImageExtension("JPEG"))
        assertEquals("image/jpeg", GalleryExportLogic.mimeTypeForExtension("jpg"))
        assertEquals("image/jpeg", GalleryExportLogic.mimeTypeForExtension("jpeg"))
        assertEquals("image/png", GalleryExportLogic.mimeTypeForExtension("png"))
        assertEquals("image/webp", GalleryExportLogic.mimeTypeForExtension("webp"))
        assertEquals("image/gif", GalleryExportLogic.mimeTypeForExtension("gif"))
        assertNull(GalleryExportLogic.mimeTypeForExtension("mp4"))

        assertEquals(
            "ARKA_Frieren_Sunset_01234567.png",
            GalleryExportLogic.buildGalleryDisplayName("Frieren • Sunset!", "0123456789abcdef", "png")
        )
        assertEquals(
            "ARKA_Wallpaper_abcdef12.jpg",
            GalleryExportLogic.buildGalleryDisplayName("///", "ABCDEF123456", "jpeg")
        )

        assertEquals(DualSaveOutcome.BOTH_SUCCEEDED, GalleryExportLogic.classifyOutcome(true, true))
        assertEquals(DualSaveOutcome.LIBRARY_ONLY, GalleryExportLogic.classifyOutcome(true, false))
        assertEquals(DualSaveOutcome.GALLERY_ONLY, GalleryExportLogic.classifyOutcome(false, true))
        assertEquals(DualSaveOutcome.BOTH_FAILED, GalleryExportLogic.classifyOutcome(false, false))
    }
}
