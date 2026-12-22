package space.swar4j.kosmos

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.random.Random

enum class DualSaveOutcome {
    BOTH_SUCCEEDED,
    LIBRARY_ONLY,
    GALLERY_ONLY,
    BOTH_FAILED
}

data class DualSaveResult(
    val libraryWallpaper: StoredWallpaper?,
    val libraryError: Throwable?,
    val galleryUri: Uri?,
    val galleryAlreadyExisted: Boolean = false,
    val galleryError: Throwable?
) {
    val librarySucceeded: Boolean get() = libraryWallpaper != null
    val gallerySucceeded: Boolean get() = galleryUri != null
    val outcome: DualSaveOutcome
        get() = GalleryExportLogic.classifyOutcome(librarySucceeded, gallerySucceeded)
}

data class GallerySaveResult(
    val uri: Uri?,
    val alreadyExisted: Boolean = false,
    val error: Throwable? = null
) {
    val succeeded: Boolean get() = uri != null
}

/**
 * Pure-Kotlin helpers for gallery export naming, MIME types, and dual-save result classification.
 */
object GalleryExportLogic {
    const val GALLERY_FOLDER_NAME = "ARKA"

    fun normalizeImageExtension(raw: String): String {
        val lower = raw.trim().lowercase(Locale.ROOT)
        return if (lower == "jpeg") "jpg" else lower
    }

    fun mimeTypeForExtension(extension: String): String? = when (normalizeImageExtension(extension)) {
        "jpg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        else -> null
    }

    fun sanitizeGalleryTitle(value: String): String {
        return value.replace(Regex("[^A-Za-z0-9_-]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "Wallpaper" }
    }

    fun buildGalleryDisplayName(title: String, sha256Hex: String, extension: String): String {
        val cleanTitle = sanitizeGalleryTitle(title)
        val ext = normalizeImageExtension(extension).ifBlank { "jpg" }
        val shortHash = sha256Hex.lowercase(Locale.ROOT).filter { it in 'a'..'f' || it in '0'..'9' }.take(8)
        return if (shortHash.isNotEmpty()) {
            "ARKA_${cleanTitle}_${shortHash}.$ext"
        } else {
            "ARKA_${cleanTitle}.$ext"
        }
    }

    fun classifyOutcome(librarySucceeded: Boolean, gallerySucceeded: Boolean): DualSaveOutcome = when {
        librarySucceeded && gallerySucceeded -> DualSaveOutcome.BOTH_SUCCEEDED
        librarySucceeded -> DualSaveOutcome.LIBRARY_ONLY
        gallerySucceeded -> DualSaveOutcome.GALLERY_ONLY
        else -> DualSaveOutcome.BOTH_FAILED
    }
}

data class StoredWallpaper(
    val file: File,
    val title: String,
    val thumbnail: File,
    val isAnimated: Boolean,
    val isPreset: Boolean = false
)

class WallpaperStorage(private val context: Context) {
    private val wallpaperDirectory: File
        get() = File(context.filesDir, "wallpapers").apply { mkdirs() }

    private val thumbnailDirectory: File
        get() = File(context.filesDir, "thumbnails").apply { mkdirs() }

    suspend fun ensurePresets() = withContext(Dispatchers.IO) {
        // Remove the old generic generated set while preserving the new retro collection.
        listOf("preset_aurora", "preset_cosmos", "preset_dusk", "preset_mono", "preset_solar",
            "preset_violet", "preset_ocean", "preset_ember", "preset_mist", "preset_nebula",
            "preset_citrus", "preset_midnight").forEach { legacy ->
            File(wallpaperDirectory, "$legacy.jpg").delete()
            File(thumbnailDirectory, "$legacy.jpg").delete()
        }
        // Locally generated retro-inspired collection; no Samsung artwork is copied.
        val retroPresets = listOf(
            Preset("preset_retro_prism", "Prism", intArrayOf(Color.rgb(8, 24, 66), Color.rgb(38, 112, 174), Color.rgb(244, 117, 115)), 0),
            Preset("preset_retro_orbit", "Orbit", intArrayOf(Color.rgb(14, 10, 42), Color.rgb(61, 42, 117), Color.rgb(244, 151, 105)), 1),
            Preset("preset_retro_spectrum", "Spectrum", intArrayOf(Color.rgb(28, 16, 65), Color.rgb(126, 55, 142), Color.rgb(245, 121, 104)), 2),
            Preset("preset_retro_bluehour", "Blue Hour", intArrayOf(Color.rgb(3, 28, 65), Color.rgb(20, 92, 142), Color.rgb(118, 191, 207)), 3)
        )
        retroPresets.forEach { preset ->
            val file = File(wallpaperDirectory, "${preset.fileName}.jpg")
            if (!file.isFile) createPreset(file, preset)
            val thumbnail = File(thumbnailDirectory, "${preset.fileName}.jpg")
            if (!thumbnail.isFile) createThumbnail(file)
        }
    }

    suspend fun importMedia(uri: Uri): StoredWallpaper = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(uri)
        val extension = resolveExtension(context.contentResolver.getType(uri), displayName)
        val title = sanitizeTitle(displayName.substringBeforeLast('.', displayName))
        val destination = uniqueDestination(title, extension)
        val temporary = File(wallpaperDirectory, "${destination.name}.part")
        val maxBytes = maxBytesFor(extension)

        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Couldn't open the selected file")
            input.use { source ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var totalBytes = 0L
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        totalBytes += count
                        if (totalBytes > maxBytes) throw IOException("This file exceeds Arka's import size limit")
                        output.write(buffer, 0, count)
                    }
                }
            }
            validateMedia(temporary, extension)
            findDuplicate(temporary)?.let { existing ->
                temporary.delete()
                return@withContext existing
            }
            if (!temporary.renameTo(destination)) throw IOException("Couldn't save the wallpaper")
            val thumbnail = createThumbnail(destination)
                ?: throw IOException("Couldn't create a preview for this wallpaper")
            StoredWallpaper(destination, title, thumbnail, extension == "gif" || extension == "mp4")
        } catch (error: Exception) {
            temporary.delete()
            destination.delete()
            throw error
        }
    }

    suspend fun downloadCatalogueItem(item: CatalogItem): StoredWallpaper = withContext(Dispatchers.IO) {
        val extension = extensionFromUrl(item.downloadUrl)
        if (extension !in SUPPORTED_EXTENSIONS) throw IOException("Unsupported catalogue file type")
        val title = sanitizeTitle(item.title)
        val destination = uniqueDestination(title, extension)
        val temporary = File(wallpaperDirectory, "${destination.name}.part")
        try {
            downloadSecure(item.downloadUrl, temporary, maxBytesFor(extension))
            validateMedia(temporary, extension)
            findDuplicate(temporary)?.let { existing ->
                temporary.delete()
                return@withContext existing
            }
            if (!temporary.renameTo(destination)) throw IOException("Couldn't save the download")
            val thumbnail = createThumbnail(destination)
                ?: throw IOException("Couldn't create a preview for this download")
            StoredWallpaper(destination, title, thumbnail, extension == "gif" || extension == "mp4")
        } catch (error: Exception) {
            temporary.delete()
            destination.delete()
            throw error
        }
    }

    suspend fun downloadSearchResult(result: OnlineWallpaperResult, allowDuplicate: Boolean = true): StoredWallpaper = withContext(Dispatchers.IO) {
        val extension = result.fileExtension.lowercase().let { if (it == "jpeg") "jpg" else it }
        if (extension !in setOf("jpg", "png", "webp", "gif")) throw IOException("Unsupported image format")
        val title = sanitizeTitle(result.title)
        val destination = uniqueDestination(title, extension)
        val temporary = File(wallpaperDirectory, "${destination.name}.part")
        try {
            downloadSecure(result.downloadUrl, temporary, MAX_IMAGE_BYTES)
            validateMedia(temporary, extension)
            if (allowDuplicate) {
                findDuplicate(temporary)?.let { existing ->
                    temporary.delete()
                    return@withContext existing
                }
            }
            if (!temporary.renameTo(destination)) throw IOException("Couldn't save the image")
            val thumbnail = createThumbnail(destination)
                ?: throw IOException("Couldn't create a preview for this image")
            StoredWallpaper(destination, title, thumbnail, extension == "gif")
        } catch (error: Exception) {
            temporary.delete()
            destination.delete()
            throw error
        }
    }

    /**
     * Downloads an online image once in its original quality/format, then saves it independently
     * to BOTH ARKA's internal library AND the device's public `Pictures/ARKA` gallery folder.
     */
    suspend fun saveSearchResultToLibraryAndGallery(result: OnlineWallpaperResult): DualSaveResult =
        withContext(Dispatchers.IO) {
            val extension = GalleryExportLogic.normalizeImageExtension(result.fileExtension)
            val mimeType = GalleryExportLogic.mimeTypeForExtension(extension)
                ?: return@withContext DualSaveResult(
                    libraryWallpaper = null,
                    libraryError = IOException("Unsupported image format"),
                    galleryUri = null,
                    galleryError = IOException("Unsupported image format")
                )

            val title = sanitizeTitle(result.title)
            val stagingFile = File(wallpaperDirectory, "staging__${UUID.randomUUID()}.$extension.part")
            try {
                downloadSecure(result.downloadUrl, stagingFile, MAX_IMAGE_BYTES)
                validateMedia(stagingFile, extension)
            } catch (error: Exception) {
                stagingFile.delete()
                return@withContext DualSaveResult(
                    libraryWallpaper = null,
                    libraryError = error,
                    galleryUri = null,
                    galleryError = error
                )
            }

            try {
                val digest = sha256(stagingFile)

                // 1) Save to ARKA's internal library independently.
                var libraryWallpaper: StoredWallpaper? = null
                var libraryError: Throwable? = null
                try {
                    val existing = findDuplicate(stagingFile)
                    if (existing != null) {
                        libraryWallpaper = existing
                    } else {
                        val destination = uniqueDestination(title, extension)
                        try {
                            stagingFile.copyTo(destination, overwrite = false)
                            val thumbnail = createThumbnail(destination)
                                ?: throw IOException("Couldn't create a preview for this image")
                            libraryWallpaper = StoredWallpaper(destination, title, thumbnail, extension == "gif")
                        } catch (copyError: Exception) {
                            destination.delete()
                            throw copyError
                        }
                    }
                } catch (error: Exception) {
                    libraryError = error
                }

                // 2) Save original bytes to public Pictures/ARKA via MediaStore independently.
                var galleryUri: Uri? = null
                var galleryAlreadyExisted = false
                var galleryError: Throwable? = null
                try {
                    val (uri, existed) = saveFileToDeviceGallery(
                        sourceFile = stagingFile,
                        title = title,
                        extension = extension,
                        mimeType = mimeType,
                        sha256Hex = digest
                    )
                    galleryUri = uri
                    galleryAlreadyExisted = existed
                } catch (error: Exception) {
                    galleryError = error
                }

                DualSaveResult(
                    libraryWallpaper = libraryWallpaper,
                    libraryError = libraryError,
                    galleryUri = galleryUri,
                    galleryAlreadyExisted = galleryAlreadyExisted,
                    galleryError = galleryError
                )
            } finally {
                stagingFile.delete()
            }
        }

    /**
     * Downloads an online image in its original quality/format and saves it ONLY to the device's
     * public `Pictures/ARKA` gallery folder via MediaStore (does not add to ARKA's internal library).
     */
    suspend fun saveSearchResultToGalleryOnly(result: OnlineWallpaperResult): GallerySaveResult =
        withContext(Dispatchers.IO) {
            val extension = GalleryExportLogic.normalizeImageExtension(result.fileExtension)
            val mimeType = GalleryExportLogic.mimeTypeForExtension(extension)
                ?: return@withContext GallerySaveResult(
                    uri = null,
                    error = IOException("Unsupported image format")
                )

            val title = sanitizeTitle(result.title)
            val stagingDir = File(context.cacheDir, "gallery_export_staging").apply { mkdirs() }
            val stagingFile = File(stagingDir, "staging__${UUID.randomUUID()}.$extension.part")
            try {
                downloadSecure(result.downloadUrl, stagingFile, MAX_IMAGE_BYTES)
                validateMedia(stagingFile, extension)
                val digest = sha256(stagingFile)
                val (uri, existed) = saveFileToDeviceGallery(
                    sourceFile = stagingFile,
                    title = title,
                    extension = extension,
                    mimeType = mimeType,
                    sha256Hex = digest
                )
                GallerySaveResult(uri = uri, alreadyExisted = existed)
            } catch (error: Exception) {
                GallerySaveResult(uri = null, error = error)
            } finally {
                stagingFile.delete()
            }
        }

    /**
     * Exports a local image file (from ARKA's library, presets, or applied-wallpaper cache)
     * in its original bytes/format to the device's public `Pictures/ARKA` gallery folder.
     */
    suspend fun saveLocalFileToGallery(
        file: File,
        title: String = file.nameWithoutExtension
    ): GallerySaveResult = withContext(Dispatchers.IO) {
        if (!file.isFile || !file.canRead() || file.length() <= 0L) {
            return@withContext GallerySaveResult(
                uri = null,
                error = IOException("This image file is unavailable")
            )
        }
        val extension = GalleryExportLogic.normalizeImageExtension(file.extension)
        val mimeType = GalleryExportLogic.mimeTypeForExtension(extension)
            ?: return@withContext GallerySaveResult(
                uri = null,
                error = IOException("Only image files can be saved to Gallery")
            )
        try {
            val digest = sha256(file)
            val (uri, existed) = saveFileToDeviceGallery(
                sourceFile = file,
                title = sanitizeTitle(title),
                extension = extension,
                mimeType = mimeType,
                sha256Hex = digest
            )
            GallerySaveResult(uri = uri, alreadyExisted = existed)
        } catch (error: Exception) {
            GallerySaveResult(uri = null, error = error)
        }
    }

    /**
     * Copies a validated local image file (such as an external wallpaper captured from
     * WallpaperManager) into ARKA's internal library with SHA-256 deduplication and thumbnail creation.
     */
    suspend fun importLocalFile(
        sourceFile: File,
        title: String,
        extensionOverride: String? = null
    ): StoredWallpaper = withContext(Dispatchers.IO) {
        if (!sourceFile.isFile || !sourceFile.canRead() || sourceFile.length() <= 0L) {
            throw IOException("This wallpaper file is unavailable")
        }
        val extension = GalleryExportLogic.normalizeImageExtension(
            extensionOverride ?: sourceFile.extension
        )
        if (extension !in setOf("jpg", "png", "webp", "gif")) {
            throw IOException("Unsupported image format")
        }
        val cleanTitle = sanitizeTitle(title)
        val destination = uniqueDestination(cleanTitle, extension)
        val temporary = File(wallpaperDirectory, "${destination.name}.part")
        try {
            sourceFile.copyTo(temporary, overwrite = true)
            validateMedia(temporary, extension)
            findDuplicate(temporary)?.let { existing ->
                temporary.delete()
                return@withContext existing
            }
            if (!temporary.renameTo(destination)) throw IOException("Couldn't save the wallpaper")
            val thumbnail = createThumbnail(destination)
                ?: throw IOException("Couldn't create a preview for this wallpaper")
            StoredWallpaper(destination, cleanTitle, thumbnail, extension == "gif")
        } catch (error: Exception) {
            temporary.delete()
            destination.delete()
            throw error
        }
    }

    private fun saveFileToDeviceGallery(
        sourceFile: File,
        title: String,
        extension: String,
        mimeType: String,
        sha256Hex: String
    ): Pair<Uri, Boolean> {
        val resolver = context.contentResolver
        val exportPrefs = context.getSharedPreferences(GALLERY_EXPORT_PREFS, Context.MODE_PRIVATE)
        val cacheKey = "sha256:$sha256Hex:$extension"

        // Check previously recorded URI and verify it still exists (not deleted by the user).
        exportPrefs.getString(cacheKey, null)?.let { savedUriString ->
            val savedUri = runCatching { savedUriString.toUri() }.getOrNull()
            if (savedUri != null && verifyGalleryEntryExists(savedUri)) {
                return savedUri to true
            }
            exportPrefs.edit { remove(cacheKey) }
        }

        val displayName = GalleryExportLogic.buildGalleryDisplayName(title, sha256Hex, extension)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relativePath = "${Environment.DIRECTORY_PICTURES}/${GalleryExportLogic.GALLERY_FOLDER_NAME}/"
            findExistingGalleryUriByName(relativePath, displayName)?.let { existingUri ->
                exportPrefs.edit { putString(cacheKey, existingUri.toString()) }
                return existingUri to true
            }

            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/${GalleryExportLogic.GALLERY_FOLDER_NAME}")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val inserted = resolver.insert(collection, values)
                ?: throw IOException("Couldn't create gallery entry")
            try {
                val outputStream = resolver.openOutputStream(inserted, "w")
                    ?: throw IOException("Couldn't open gallery output stream")
                outputStream.use { output ->
                    sourceFile.inputStream().buffered().use { input ->
                        input.copyTo(output)
                    }
                }
                val finalizeValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                val updated = resolver.update(inserted, finalizeValues, null, null)
                if (updated <= 0) {
                    throw IOException("Couldn't finalize gallery image")
                }
                exportPrefs.edit { putString(cacheKey, inserted.toString()) }
                return inserted to false
            } catch (error: Exception) {
                runCatching { resolver.delete(inserted, null, null) }
                throw error
            }
        } else {
            if (!GalleryPermissionHelper.hasWriteGalleryPermission(context)) {
                throw IOException("Gallery storage permission is required")
            }
            @Suppress("DEPRECATION")
            val picturesRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val arkaDir = File(picturesRoot, GalleryExportLogic.GALLERY_FOLDER_NAME)
            if (!arkaDir.exists() && !arkaDir.mkdirs()) {
                throw IOException("Couldn't create Pictures/ARKA folder")
            }
            val targetFile = File(arkaDir, displayName)
            val alreadyExisted = targetFile.isFile && targetFile.length() == sourceFile.length() &&
                sha256(targetFile) == sha256Hex
            if (!alreadyExisted) {
                val destFile = if (targetFile.exists()) {
                    File(arkaDir, "ARKA_${GalleryExportLogic.sanitizeGalleryTitle(title)}_${UUID.randomUUID().toString().take(8)}.$extension")
                } else {
                    targetFile
                }
                sourceFile.copyTo(destFile, overwrite = false)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(destFile.absolutePath),
                    arrayOf(mimeType),
                    null
                )
                val uri = Uri.fromFile(destFile)
                exportPrefs.edit { putString(cacheKey, uri.toString()) }
                return uri to false
            } else {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(targetFile.absolutePath),
                    arrayOf(mimeType),
                    null
                )
                val uri = Uri.fromFile(targetFile)
                exportPrefs.edit { putString(cacheKey, uri.toString()) }
                return uri to true
            }
        }
    }

    private fun verifyGalleryEntryExists(uri: Uri): Boolean {
        return if (uri.scheme == "file") {
            uri.path?.let { File(it).isFile } == true
        } else {
            val projection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.IS_PENDING)
            } else {
                arrayOf(MediaStore.Images.Media._ID)
            }
            runCatching {
                context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val pendingIdx = cursor.getColumnIndex(MediaStore.Images.Media.IS_PENDING)
                        if (pendingIdx >= 0 && cursor.getInt(pendingIdx) != 0) return@use false
                    }
                    true
                } ?: false
            }.getOrDefault(false)
        }
    }

    private fun findExistingGalleryUriByName(relativePath: String, displayName: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.IS_PENDING)
        val selection = "${MediaStore.Images.Media.DISPLAY_NAME} = ? AND ${MediaStore.Images.Media.RELATIVE_PATH} = ?"
        val args = arrayOf(displayName, relativePath)
        return runCatching {
            context.contentResolver.query(collection, projection, selection, args, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val pendingIdx = cursor.getColumnIndex(MediaStore.Images.Media.IS_PENDING)
                    if (pendingIdx >= 0 && cursor.getInt(pendingIdx) != 0) continue
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                    return@use Uri.withAppendedPath(collection, id.toString())
                }
                null
            }
        }.getOrNull()
    }

    suspend fun renameWallpaper(file: File, requestedTitle: String): StoredWallpaper = withContext(Dispatchers.IO) {
        val safeFile = file.canonicalFile
        if (safeFile.parentFile != wallpaperDirectory.canonicalFile || safeFile.name.startsWith("preset_")) {
            throw IOException("This wallpaper cannot be renamed")
        }
        val title = sanitizeTitle(requestedTitle)
        if (title.isBlank()) throw IOException("Enter a valid wallpaper name")
        if (title.equals(safeFile.nameWithoutExtension, ignoreCase = true)) {
            val thumbnail = File(thumbnailDirectory, "${safeFile.nameWithoutExtension}.jpg")
            return@withContext StoredWallpaper(safeFile, title, thumbnail, safeFile.extension.lowercase() in setOf("gif", "mp4"))
        }
        val destination = uniqueDestination(title, safeFile.extension)
        if (!safeFile.renameTo(destination)) throw IOException("Couldn't rename this wallpaper")
        val oldThumbnail = File(thumbnailDirectory, "${safeFile.nameWithoutExtension}.jpg")
        val newThumbnail = File(thumbnailDirectory, "${destination.nameWithoutExtension}.jpg")
        if (oldThumbnail.exists()) oldThumbnail.renameTo(newThumbnail)
        val thumbnail = newThumbnail.takeIf { it.isFile } ?: createThumbnail(destination)
            ?: throw IOException("Wallpaper renamed, but its preview couldn't be created")
        StoredWallpaper(destination, title, thumbnail, destination.extension.lowercase() in setOf("gif", "mp4"))
    }

    suspend fun deleteWallpaper(file: File) = withContext(Dispatchers.IO) {
        val safeFile = runCatching { file.canonicalFile }.getOrNull()
        val safeDirectory = wallpaperDirectory.canonicalFile
        if (safeFile == null || safeFile.parentFile != safeDirectory || safeFile.name.startsWith("preset_")) {
            throw IOException("This wallpaper cannot be deleted")
        }
        if (safeFile.exists() && !safeFile.delete()) throw IOException("Couldn't remove the downloaded wallpaper")
        File(thumbnailDirectory, "${safeFile.nameWithoutExtension}.jpg").delete()
    }

    suspend fun listWallpapers(): List<StoredWallpaper> = withContext(Dispatchers.IO) {
        wallpaperDirectory.listFiles()?.filter { it.isFile && it.name.endsWith(".part") }?.forEach { it.delete() }
        thumbnailDirectory.listFiles()?.filter { it.isFile && it.name.endsWith(".part") }?.forEach { it.delete() }

        val seenContent = HashSet<String>()
        val files = wallpaperDirectory.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in SUPPORTED_EXTENSIONS &&
                runCatching { it.canonicalFile.parentFile == wallpaperDirectory.canonicalFile }.getOrDefault(false) }
            ?.sortedByDescending { it.lastModified() }
            ?.filter { file ->
                val key = "${file.extension.lowercase()}:${sha256(file)}"
                if (seenContent.add(key)) true else {
                    file.delete()
                    File(thumbnailDirectory, "${file.nameWithoutExtension}.jpg").delete()
                    false
                }
            }

        files?.mapNotNull { file ->
            val thumbnailFile = File(thumbnailDirectory, "${file.nameWithoutExtension}.jpg")
            val thumbnail = thumbnailFile.takeIf { it.isFile }
                ?: runCatching { createThumbnail(file) }.getOrNull()
                ?: return@mapNotNull null
            StoredWallpaper(
                file = file,
                title = if (file.name.startsWith("preset_")) {
                    when (file.nameWithoutExtension) {
                        "preset_aurora" -> "Aurora"
                        "preset_cosmos" -> "Eventide"
                        "preset_dusk" -> "Afterglow"
                        "preset_mono" -> "Monolith"
                        "preset_solar" -> "Solar Flare"
                        "preset_violet" -> "Violet Horizon"
                        "preset_ocean" -> "Deep Current"
                        "preset_ember" -> "Ember"
                        "preset_mist" -> "Silver Mist"
                        "preset_nebula" -> "Nebula Bloom"
                        "preset_citrus" -> "Citrus Glow"
                        "preset_midnight" -> "Midnight Grid"
                        "preset_retro_prism" -> "Prism"
                        "preset_retro_orbit" -> "Orbit"
                        "preset_retro_spectrum" -> "Spectrum"
                        "preset_retro_bluehour" -> "Blue Hour"
                        else -> file.nameWithoutExtension
                    }
                } else file.nameWithoutExtension.substringBefore("__").replace("-", " ").take(48),
                thumbnail = thumbnail,
                isAnimated = file.extension.lowercase() in setOf("gif", "mp4"),
                isPreset = file.name.startsWith("preset_")
            )
        } ?: emptyList()
    }

    private fun downloadSecure(initialUrl: String, destination: File, maxBytes: Long) {
        var current = URL(initialUrl)
        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            if (current.protocol != "https" || current.host.lowercase() !in DOWNLOAD_HOSTS ||
                current.userInfo != null || (current.port != -1 && current.port != 443)) {
                throw IOException("The download URL is not trusted")
            }
            val connection = (current.openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                requestMethod = "GET"
                setRequestProperty("User-Agent", "ArkaAndroid/0.8 (wallpaper downloader; https://github.com/xxSwar4jxx/kosmos)")
                setRequestProperty("Api-User-Agent", "ArkaAndroid/0.8 (wallpaper downloader; https://github.com/xxSwar4jxx/kosmos)")
                setRequestProperty("Accept", "image/jpeg,image/png,image/webp,image/gif,video/mp4")
            }
            try {
                val status = connection.responseCode
                if (status in REDIRECT_CODES) {
                    if (redirectCount == MAX_REDIRECTS) throw IOException("Too many download redirects")
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("Invalid download redirect")
                    current = URL(current, location)
                    return@repeat
                }
                if (status == 429) {
                    throw IOException("The image provider is temporarily rate-limiting downloads. Wait a little and try again.")
                }
                if (status != HttpURLConnection.HTTP_OK) throw IOException("Download failed (HTTP $status)")
                if (current.host.lowercase() !in DOWNLOAD_HOSTS) throw IOException("Untrusted download host")
                val contentLength = connection.contentLengthLong
                if (contentLength > maxBytes) throw IOException("This download exceeds Arka's size limit")
                connection.inputStream.use { input ->
                    destination.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var total = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > maxBytes) throw IOException("This download exceeds Arka's size limit")
                            output.write(buffer, 0, count)
                        }
                    }
                }
                return
            } finally {
                connection.disconnect()
            }
        }
        if (!destination.isFile || destination.length() == 0L) throw IOException("Download could not be completed")
    }

    private fun createPreset(file: File, preset: Preset) {
        val width = PRESET_WIDTH
        val height = PRESET_HEIGHT
        val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(),
                preset.colors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), background)
        background.shader = null

        if (preset.style != 3) {
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.RadialGradient(
                    width * 0.72f, height * 0.36f, width * 0.8f,
                    intArrayOf(preset.colors[2], Color.TRANSPARENT), null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glow)
            glow.shader = null
        }

        val random = Random(preset.fileName.hashCode())
        val stars = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val starCount = if (preset.style == 1) 180 else 72
        repeat(starCount) {
            val radius = if (preset.style == 1) random.nextFloat() * 2.2f + 0.5f else random.nextFloat() * 1.2f + 0.4f
            stars.alpha = random.nextInt(45, 190)
            canvas.drawCircle(random.nextFloat() * width, random.nextFloat() * height, radius, stars)
        }

        if (preset.style == 0 || preset.style == 2) {
            val ridgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(75, 8, 12, 28)
                style = Paint.Style.FILL
            }
            val ridge = Path().apply {
                moveTo(0f, height * 0.68f)
                cubicTo(width * 0.28f, height * 0.48f, width * 0.54f, height * 0.9f, width.toFloat(), height * 0.58f)
                lineTo(width.toFloat(), height.toFloat())
                lineTo(0f, height.toFloat())
                close()
            }
            canvas.drawPath(ridge, ridgePaint)
        }

        if (preset.style == 3) {
            val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(55, 235, 240, 250)
                strokeWidth = 2f
            }
            for (index in 1..9) {
                val y = height * index / 10f
                canvas.drawLine(width * 0.12f, y, width * 0.88f, y, line)
            }
            canvas.drawCircle(width * 0.5f, height * 0.5f, width * 0.2f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(28, 255, 255, 255) })
        }

        try {
            file.outputStream().buffered().use {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 94, it)) throw IOException("Couldn't create preset")
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun resolveExtension(mimeType: String?, displayName: String): String {
        val mimeExtension = when (mimeType?.substringBefore(';')?.trim()?.lowercase()) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "video/mp4" -> "mp4"
            else -> null
        }
        val nameExtension = displayName.substringAfterLast('.', "").lowercase()
            .takeIf { it in SUPPORTED_EXTENSIONS }
        return mimeExtension ?: nameExtension
            ?: throw IOException("Choose a JPG, PNG, WebP, GIF, or MP4 file")
    }

    private fun validateMedia(file: File, extension: String) {
        if (!file.isFile || file.length() <= 0L) throw IOException("The selected media is empty")
        when (extension) {
            "jpg", "png", "webp" -> {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                validateDimensions(bounds.outWidth, bounds.outHeight)
            }
            "gif" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) { decoder, info, _ ->
                        validateAnimatedDimensions(info.size.width, info.size.height)
                        val scale = minOf(1f, MAX_GIF_DECODE_DIMENSION / max(info.size.width, info.size.height).toFloat())
                        decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1))
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE)
                    }
                    if (drawable !is AnimatedImageDrawable) throw IOException("This GIF is not animated or is unsupported")
                } else {
                    validateGifHeader(file)
                    @Suppress("DEPRECATION")
                    val movie = Movie.decodeFile(file.absolutePath) ?: throw IOException("This GIF could not be decoded")
                    validateAnimatedDimensions(movie.width(), movie.height())
                }
            }
            "mp4" -> {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                    val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    validateVideoDimensions(width, height)
                    if (duration <= 0 || duration > MAX_VIDEO_DURATION_MS) throw IOException("Videos must be no longer than 2 minutes")
                } catch (error: RuntimeException) {
                    throw IOException("This video could not be decoded", error)
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }
    }

    private fun validateDimensions(width: Int, height: Int) =
        validateDimensions(width, height, MAX_IMAGE_DIMENSION, MAX_IMAGE_PIXELS)

    private fun validateAnimatedDimensions(width: Int, height: Int) =
        validateDimensions(width, height, MAX_ANIMATED_DIMENSION, MAX_ANIMATED_PIXELS)

    private fun validateVideoDimensions(width: Int, height: Int) =
        validateDimensions(width, height, MAX_VIDEO_DIMENSION, MAX_VIDEO_PIXELS)

    private fun validateDimensions(width: Int, height: Int, maxDimension: Int, maxPixels: Long) {
        val pixels = width.toLong() * height.toLong()
        if (width <= 0 || height <= 0 || width > maxDimension || height > maxDimension || pixels > maxPixels) {
            throw IOException("This media has invalid or unsupported dimensions")
        }
    }

    @Suppress("DEPRECATION")
    private fun createThumbnail(file: File): File? {
        val output = File(thumbnailDirectory, "${file.nameWithoutExtension}.jpg")
        val bitmap = when (file.extension.lowercase()) {
            "mp4" -> {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        retriever.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT)
                    } else retriever.getFrameAtTime(0)
                } catch (_: RuntimeException) { null }
                finally { runCatching { retriever.release() } }
            }
            "gif" -> createGifThumbnail(file)
            else -> createStaticThumbnail(file)
        } ?: return null

        return try {
            val temporary = File(output.parentFile, "${output.name}.part")
            val success = temporary.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 86, it) }
            if (success && temporary.renameTo(output)) output else { temporary.delete(); null }
        } finally { bitmap.recycle() }
    }

    private fun createStaticThumbnail(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val largest = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (largest / sampleSize > max(THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT)) sampleSize *= 2
        return BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        })
    }

    private fun createGifThumbnail(file: File): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                validateAnimatedDimensions(info.size.width, info.size.height)
                val scale = minOf(1f, max(THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT) /
                    max(info.size.width, info.size.height).toFloat())
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE)
            }
        }
        validateGifHeader(file)
        @Suppress("DEPRECATION")
        val movie = Movie.decodeFile(file.absolutePath) ?: return null
        val scale = minOf(1f, THUMBNAIL_WIDTH.toFloat() / movie.width(), THUMBNAIL_HEIGHT.toFloat() / movie.height())
        val frame = createBitmap(
            (movie.width() * scale).toInt().coerceAtLeast(1),
            (movie.height() * scale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        movie.setTime(0)
        Canvas(frame).apply { scale(scale, scale); movie.draw(this, 0f, 0f) }
        return frame
    }

    private fun validateGifHeader(file: File) {
        val header = ByteArray(10)
        RandomAccessFile(file, "r").use { input ->
            if (input.length() < header.size) throw IOException("This GIF file is incomplete")
            input.readFully(header)
        }
        val signature = String(header, 0, 6, Charsets.US_ASCII)
        if (signature != "GIF87a" && signature != "GIF89a") throw IOException("Invalid GIF header")
        val width = (header[6].toInt() and 0xFF) or ((header[7].toInt() and 0xFF) shl 8)
        val height = (header[8].toInt() and 0xFF) or ((header[9].toInt() and 0xFF) shl 8)
        validateAnimatedDimensions(width, height)
    }

    private fun queryDisplayName(uri: Uri): String =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else "Wallpaper"
        } ?: "Wallpaper"

    private fun findDuplicate(file: File): StoredWallpaper? {
        val digest = sha256(file)
        val duplicate = wallpaperDirectory.listFiles()?.firstOrNull { existing ->
            existing.isFile && existing.extension.lowercase() in SUPPORTED_EXTENSIONS &&
                existing.length() == file.length() && sha256(existing) == digest
        } ?: return null
        val thumbnail = File(thumbnailDirectory, "${duplicate.nameWithoutExtension}.jpg")
            .takeIf { it.isFile } ?: createThumbnail(duplicate) ?: return null
        val title = if (duplicate.name.startsWith("preset_")) {
            when (duplicate.nameWithoutExtension) {
                "preset_aurora" -> "Aurora"
                "preset_cosmos" -> "Eventide"
                "preset_dusk" -> "Afterglow"
                "preset_mono" -> "Monolith"
                "preset_solar" -> "Solar Flare"
                "preset_violet" -> "Violet Horizon"
                "preset_ocean" -> "Deep Current"
                "preset_ember" -> "Ember"
                "preset_mist" -> "Silver Mist"
                "preset_nebula" -> "Nebula Bloom"
                "preset_citrus" -> "Citrus Glow"
                "preset_midnight" -> "Midnight Grid"
                else -> duplicate.nameWithoutExtension
            }
        } else duplicate.nameWithoutExtension.substringBefore("__").replace("-", " ").take(48)
        return StoredWallpaper(
            duplicate, title, thumbnail,
            duplicate.extension.lowercase() in setOf("gif", "mp4"),
            duplicate.name.startsWith("preset_")
        )
    }

    internal fun sha256OfFile(file: File): String = sha256(file)

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun uniqueDestination(title: String, extension: String): File {
        val safe = title.replace(Regex("\\s+"), "-")
        return File(wallpaperDirectory, "${safe}__${UUID.randomUUID()}.$extension")
    }

    private fun sanitizeTitle(value: String): String =
        value.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().take(32).ifBlank { "Wallpaper" }

    private fun extensionFromUrl(value: String): String =
        URL(value).path.substringAfterLast('.', "").lowercase()

    private fun maxBytesFor(extension: String) =
        if (extension == "mp4") MAX_VIDEO_BYTES else MAX_IMAGE_BYTES

    private data class Preset(val fileName: String, val title: String, val colors: IntArray, val style: Int)

    companion object {
        private const val MAX_IMAGE_BYTES = 40L * 1024L * 1024L
        private const val MAX_VIDEO_BYTES = 150L * 1024L * 1024L
        private const val MAX_IMAGE_DIMENSION = 12000
        private const val MAX_IMAGE_PIXELS = 60_000_000L
        private const val MAX_ANIMATED_DIMENSION = 4096
        private const val MAX_ANIMATED_PIXELS = 16_000_000L
        private const val MAX_VIDEO_DIMENSION = 4096
        private const val MAX_VIDEO_PIXELS = 16_000_000L
        private const val MAX_VIDEO_DURATION_MS = 120_000L
        private const val MAX_GIF_DECODE_DIMENSION = 2048
        private const val THUMBNAIL_WIDTH = 512
        private const val THUMBNAIL_HEIGHT = 768
        private const val PRESET_WIDTH = 1080
        private const val PRESET_HEIGHT = 1920
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 25_000
        private const val MAX_REDIRECTS = 4
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        private val DOWNLOAD_HOSTS = setOf("commons.wikimedia.org", "upload.wikimedia.org", "api.openverse.org", "images.unsplash.com", "images.pexels.com", "live.staticflickr.com", "cdn.pixabay.com", "cdn.waifu.im", "cdn.donmai.us", "s4.anilist.co", "w.wallhaven.cc", "th.wallhaven.cc", "i0.wp.com", "i1.wp.com")
        private const val GALLERY_EXPORT_PREFS = "arka_gallery_exports"
        private val SUPPORTED_EXTENSIONS = setOf("jpg", "png", "webp", "gif", "mp4")
    }
}
