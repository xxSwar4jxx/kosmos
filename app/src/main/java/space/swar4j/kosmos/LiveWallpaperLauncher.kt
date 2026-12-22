package space.swar4j.kosmos

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import androidx.core.content.edit
import android.content.Intent
import java.io.File

class LiveWallpaperLauncher(context: Context) {
    private val appContext = context.applicationContext

    fun launch(file: File) {
        val wallpaperDirectory = java.io.File(appContext.filesDir, "wallpapers").canonicalFile
        val safeFile = runCatching { file.canonicalFile }.getOrNull()
        require(safeFile != null && safeFile.isFile && safeFile.canRead() &&
            safeFile.parentFile == wallpaperDirectory &&
            safeFile.extension.lowercase() in setOf("gif", "mp4")) {
            ArkaLocaleManager.wrapContext(appContext).getString(R.string.err_live_wallpaper_unavailable)
        }

        appContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit {
                putString(ACTIVE_WALLPAPER_PATH, safeFile.absolutePath)
                remove(PLAYBACK_ERROR)
                remove(PLAYBACK_ERROR_CODE)
                remove(PLAYBACK_ERROR_CATEGORY)
                remove(PLAYBACK_ERROR_DETAIL)
            }

        val component = ComponentName(appContext, KosmosLiveWallpaperService::class.java)
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
    }

    companion object {
        const val PREFERENCES = "kosmos_wallpaper"
        const val ACTIVE_WALLPAPER_PATH = "active_wallpaper_path"
        const val PLAYBACK_ERROR = "playback_error"
        const val PLAYBACK_ERROR_CODE = "playback_error_code"
        const val PLAYBACK_ERROR_CATEGORY = "playback_error_category"
        const val PLAYBACK_ERROR_DETAIL = "playback_error_detail"
    }
}
