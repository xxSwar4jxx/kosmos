package space.swar4j.kosmos

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit

enum class GalleryAccessStatus {
    FULL,
    PARTIAL,
    DENIED
}

data class GalleryPermissionState(
    val status: GalleryAccessStatus,
    val imagesGranted: Boolean,
    val videosGranted: Boolean,
    val selectedMediaGranted: Boolean,
    val hasRequestedBefore: Boolean,
    val isPermanentlyDenied: Boolean
)

/**
 * Pure-Kotlin version-aware gallery permission logic for unit testing without Android stubs.
 */
object GalleryPermissionLogic {
    fun requiredPermissions(sdkInt: Int): Array<String> = when {
        sdkInt >= 34 -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        sdkInt == 33 -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
        sdkInt <= 28 -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
    }

    fun evaluate(
        sdkInt: Int,
        imagesGranted: Boolean,
        videosGranted: Boolean,
        selectedMediaGranted: Boolean,
        legacyReadGranted: Boolean,
        legacyWriteGranted: Boolean,
        hasRequestedBefore: Boolean,
        anyShouldShowRationale: Boolean
    ): GalleryPermissionState {
        val status: GalleryAccessStatus
        val effectiveImages: Boolean
        val effectiveVideos: Boolean
        val effectiveSelected: Boolean

        if (sdkInt >= 33) {
            effectiveImages = imagesGranted
            effectiveVideos = videosGranted
            effectiveSelected = sdkInt >= 34 && selectedMediaGranted
            status = when {
                imagesGranted && videosGranted -> GalleryAccessStatus.FULL
                imagesGranted || videosGranted || effectiveSelected -> GalleryAccessStatus.PARTIAL
                else -> GalleryAccessStatus.DENIED
            }
        } else {
            effectiveImages = legacyReadGranted
            effectiveVideos = legacyReadGranted
            effectiveSelected = false
            val writeOk = sdkInt >= 29 || legacyWriteGranted
            status = when {
                legacyReadGranted && writeOk -> GalleryAccessStatus.FULL
                legacyReadGranted -> GalleryAccessStatus.PARTIAL
                else -> GalleryAccessStatus.DENIED
            }
        }

        val isPermanentlyDenied = status == GalleryAccessStatus.DENIED &&
            hasRequestedBefore &&
            !anyShouldShowRationale

        return GalleryPermissionState(
            status = status,
            imagesGranted = effectiveImages,
            videosGranted = effectiveVideos,
            selectedMediaGranted = effectiveSelected,
            hasRequestedBefore = hasRequestedBefore,
            isPermanentlyDenied = isPermanentlyDenied
        )
    }

    fun shouldShowFirstLaunchPrompt(
        hasCompletedPrompt: Boolean,
        languageSelected: Boolean,
        status: GalleryAccessStatus
    ): Boolean {
        return languageSelected && !hasCompletedPrompt && status != GalleryAccessStatus.FULL
    }
}

object GalleryPermissionHelper {
    const val KEY_PROMPT_COMPLETED = "gallery_permission_prompt_completed"
    const val KEY_PERMISSION_REQUESTED = "gallery_permission_requested"

    fun requiredPermissions(): Array<String> =
        GalleryPermissionLogic.requiredPermissions(Build.VERSION.SDK_INT)

    fun checkState(context: Context, activity: Activity? = null): GalleryPermissionState {
        val prefs = context.getSharedPreferences(ArkaLocaleManager.SETTINGS_PREFS, Context.MODE_PRIVATE)
        val hasRequestedBefore = prefs.getBoolean(KEY_PERMISSION_REQUESTED, false)
        val sdk = Build.VERSION.SDK_INT

        val imagesGranted = sdk >= Build.VERSION_CODES.TIRAMISU &&
            isGranted(context, Manifest.permission.READ_MEDIA_IMAGES)
        val videosGranted = sdk >= Build.VERSION_CODES.TIRAMISU &&
            isGranted(context, Manifest.permission.READ_MEDIA_VIDEO)
        val selectedGranted = sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            isGranted(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        val legacyReadGranted = sdk < Build.VERSION_CODES.TIRAMISU &&
            isGranted(context, Manifest.permission.READ_EXTERNAL_STORAGE)
        val legacyWriteGranted = sdk >= Build.VERSION_CODES.Q ||
            isGranted(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)

        val anyRationale = if (activity != null) {
            requiredPermissions().any { permission ->
                if (sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                    permission == Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                ) {
                    false
                } else {
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
                }
            }
        } else {
            false
        }

        return GalleryPermissionLogic.evaluate(
            sdkInt = sdk,
            imagesGranted = imagesGranted,
            videosGranted = videosGranted,
            selectedMediaGranted = selectedGranted,
            legacyReadGranted = legacyReadGranted,
            legacyWriteGranted = legacyWriteGranted,
            hasRequestedBefore = hasRequestedBefore,
            anyShouldShowRationale = anyRationale
        )
    }

    fun hasWriteGalleryPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ||
            isGranted(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }

    fun hasCompletedPrompt(context: Context): Boolean {
        return context.getSharedPreferences(ArkaLocaleManager.SETTINGS_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_PROMPT_COMPLETED, false)
    }

    fun markPromptCompleted(context: Context) {
        context.getSharedPreferences(ArkaLocaleManager.SETTINGS_PREFS, Context.MODE_PRIVATE)
            .edit { putBoolean(KEY_PROMPT_COMPLETED, true) }
    }

    fun markPermissionRequested(context: Context) {
        context.getSharedPreferences(ArkaLocaleManager.SETTINGS_PREFS, Context.MODE_PRIVATE)
            .edit {
                putBoolean(KEY_PERMISSION_REQUESTED, true)
                putBoolean(KEY_PROMPT_COMPLETED, true)
            }
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun isGranted(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}
