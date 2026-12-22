package space.swar4j.kosmos

import android.app.WallpaperManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

enum class WallpaperDestination {
    HOME,
    LOCK,
    BOTH
}

class StaticWallpaperApplier(context: Context) {
    private val appContext = context.applicationContext
    private val wallpaperManager = WallpaperManager.getInstance(appContext)

    suspend fun apply(file: java.io.File, destination: WallpaperDestination) {
        val wallpaperDirectory = java.io.File(appContext.filesDir, "wallpapers").canonicalFile
        applyValidatedFile(file, wallpaperDirectory, destination)
    }

    suspend fun applyCaptured(file: java.io.File, destination: WallpaperDestination) {
        val capturedDirectory = java.io.File(appContext.cacheDir, AppliedWallpaperInspector.CACHE_DIR_NAME).canonicalFile
        applyValidatedFile(file, capturedDirectory, destination)
    }

    private suspend fun applyValidatedFile(
        file: java.io.File,
        allowedDirectory: java.io.File,
        destination: WallpaperDestination
    ) {
        withContext(Dispatchers.IO) {
            val safeFile = runCatching { file.canonicalFile }.getOrNull()
            if (safeFile == null || !safeFile.isFile || !safeFile.canRead() ||
                safeFile.parentFile != allowedDirectory ||
                safeFile.extension.lowercase() !in setOf("jpg", "png", "webp", "gif")) {
                val localized = ArkaLocaleManager.wrapContext(appContext)
                throw IOException(localized.getString(R.string.err_wallpaper_unavailable))
            }

            val flags = when (destination) {
                WallpaperDestination.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperDestination.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperDestination.BOTH ->
                    WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }

            safeFile.inputStream().buffered().use { input ->
                wallpaperManager.setStream(input, null, false, flags)
            }
        }
    }
}
