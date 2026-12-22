package space.swar4j.kosmos

import android.annotation.SuppressLint
import android.app.WallpaperInfo
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

enum class AppliedWallpaperSlot {
    HOME,
    LOCK
}

enum class AppliedWallpaperStatus {
    AVAILABLE_STATIC,
    AVAILABLE_LIVE_ARKA,
    LIVE_THIRD_PARTY,
    UNAVAILABLE_PERMISSION,
    UNAVAILABLE_RESTRICTED,
    UNAVAILABLE_EMPTY
}

data class AppliedWallpaperInfo(
    val slot: AppliedWallpaperSlot,
    val status: AppliedWallpaperStatus,
    val wallpaperId: Int,
    val mirrorsHome: Boolean = false,
    val sameIdAsHome: Boolean = false,
    val displayTitle: String,
    val capturedFile: File? = null,
    val previewFile: File? = null,
    val matchedLibraryWallpaper: StoredWallpaper? = null,
    val extension: String? = null,
    val isOriginalBytes: Boolean = false,
    val width: Int = 0,
    val height: Int = 0,
    val fileSizeBytes: Long = 0L,
    val sourceAppName: String? = null,
    val sourcePackageName: String? = null,
    val errorDetail: String? = null
) {
    val canSaveToLibrary: Boolean
        get() = AppliedWallpaperLogic.canSaveToLibrary(status, capturedFile != null)

    val canSaveToGallery: Boolean
        get() = AppliedWallpaperLogic.canSaveToGallery(status, capturedFile != null, extension)

    val canApplyStatic: Boolean
        get() = AppliedWallpaperLogic.canApplyAsStatic(status, capturedFile != null)

    val canPreviewLive: Boolean
        get() = status == AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA && capturedFile != null

    val hasPreviewMedia: Boolean
        get() = previewFile?.isFile == true || capturedFile?.isFile == true

    val canManageLibraryActions: Boolean
        get() = matchedLibraryWallpaper != null
}

data class AppliedWallpapersSnapshot(
    val home: AppliedWallpaperInfo,
    val lock: AppliedWallpaperInfo,
    val checkedAtMillis: Long
)

/**
 * Pure-Kotlin helpers for inspecting Android wallpaper metadata, magic bytes,
 * Home/Lock mirroring semantics, and safe action availability rules.
 */
object AppliedWallpaperLogic {
    fun detectImageExtension(header: ByteArray): String? {
        if (header.size >= 3 &&
            (header[0].toInt() and 0xFF) == 0xFF &&
            (header[1].toInt() and 0xFF) == 0xD8 &&
            (header[2].toInt() and 0xFF) == 0xFF
        ) {
            return "jpg"
        }
        if (header.size >= 8 &&
            (header[0].toInt() and 0xFF) == 0x89 &&
            header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() &&
            header[3] == 0x47.toByte() &&
            header[4] == 0x0D.toByte() &&
            header[5] == 0x0A.toByte() &&
            header[6] == 0x1A.toByte() &&
            header[7] == 0x0A.toByte()
        ) {
            return "png"
        }
        if (header.size >= 6) {
            val sig = String(header, 0, 6, Charsets.US_ASCII)
            if (sig == "GIF87a" || sig == "GIF89a") return "gif"
        }
        if (header.size >= 12) {
            val riff = String(header, 0, 4, Charsets.US_ASCII)
            val webp = String(header, 8, 4, Charsets.US_ASCII)
            if (riff == "RIFF" && webp == "WEBP") return "webp"
        }
        return null
    }

    /**
     * Resolves Android's WallpaperManager ID semantics for the lock screen:
     * - `lockWallpaperId < 0` means no separate lock wallpaper is set; Android mirrors Home.
     * - `homeWallpaperId >= 0 && lockWallpaperId == homeWallpaperId` means both report the same ID.
     */
    fun resolveLockMirrorState(homeWallpaperId: Int, lockWallpaperId: Int): Pair<Boolean, Boolean> =
        when {
            lockWallpaperId < 0 -> true to false
            homeWallpaperId >= 0 && lockWallpaperId == homeWallpaperId -> false to true
            else -> false to false
        }

    fun classifyAvailability(
        isLive: Boolean,
        isArkaLive: Boolean,
        hasCapturedFile: Boolean,
        permissionDenied: Boolean,
        hasMediaPermission: Boolean,
        sdkInt: Int = 30
    ): AppliedWallpaperStatus = when {
        isLive && isArkaLive && hasCapturedFile -> AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA
        isLive && isArkaLive -> AppliedWallpaperStatus.UNAVAILABLE_EMPTY
        isLive -> AppliedWallpaperStatus.LIVE_THIRD_PARTY
        hasCapturedFile -> AppliedWallpaperStatus.AVAILABLE_STATIC
        permissionDenied && sdkInt < 33 && !hasMediaPermission -> AppliedWallpaperStatus.UNAVAILABLE_PERMISSION
        permissionDenied -> AppliedWallpaperStatus.UNAVAILABLE_RESTRICTED
        else -> AppliedWallpaperStatus.UNAVAILABLE_EMPTY
    }

    fun canSaveToLibrary(status: AppliedWallpaperStatus, hasCapturedFile: Boolean): Boolean =
        status == AppliedWallpaperStatus.AVAILABLE_STATIC && hasCapturedFile

    fun canSaveToGallery(
        status: AppliedWallpaperStatus,
        hasCapturedFile: Boolean,
        extension: String?
    ): Boolean {
        if (!hasCapturedFile) return false
        if (status != AppliedWallpaperStatus.AVAILABLE_STATIC &&
            status != AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA
        ) {
            return false
        }
        return !extension.isNullOrBlank() && GalleryExportLogic.mimeTypeForExtension(extension) != null
    }

    fun canApplyAsStatic(status: AppliedWallpaperStatus, hasCapturedFile: Boolean): Boolean =
        status == AppliedWallpaperStatus.AVAILABLE_STATIC && hasCapturedFile

    fun formatDimensions(width: Int, height: Int): String? =
        if (width > 0 && height > 0) "${width} × ${height}" else null

    fun formatFileSize(bytes: Long): String? {
        if (bytes <= 0L) return null
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}

class AppliedWallpaperInspector(
    private val context: Context,
    private val storage: WallpaperStorage
) {
    private val appContext = context.applicationContext
    private val wallpaperManager = WallpaperManager.getInstance(appContext)
    private val cacheDir: File
        get() = File(appContext.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }

    suspend fun inspect(libraryWallpapers: List<StoredWallpaper>): AppliedWallpapersSnapshot =
        withContext(Dispatchers.IO) {
            val permissionState = GalleryPermissionHelper.checkState(appContext)
            val hasMediaPermission = permissionState.imagesGranted

            // Index library items by SHA-256 so wallpapers applied from ARKA (or matching an
            // imported file) inherit their real title, favorite state, category, and actions.
            val libraryByHash = HashMap<String, StoredWallpaper>(libraryWallpapers.size)
            val libraryByPath = HashMap<String, StoredWallpaper>(libraryWallpapers.size)
            for (item in libraryWallpapers) {
                runCatching { item.file.canonicalPath }.getOrNull()?.let { path ->
                    libraryByPath[path] = item
                }
                if (item.file.isFile && item.file.length() in 1L..MAX_CAPTURE_BYTES) {
                    runCatching { storage.sha256OfFile(item.file) }.getOrNull()?.let { hash ->
                        libraryByHash[hash] = item
                    }
                }
            }

            val homeId = runCatching { wallpaperManager.getWallpaperId(WallpaperManager.FLAG_SYSTEM) }
                .getOrDefault(-1)
            val lockId = runCatching { wallpaperManager.getWallpaperId(WallpaperManager.FLAG_LOCK) }
                .getOrDefault(-1)
            val (lockMirrorsHome, lockSameIdAsHome) = AppliedWallpaperLogic.resolveLockMirrorState(homeId, lockId)

            val homeLiveInfo = readWallpaperInfo(WallpaperManager.FLAG_SYSTEM)
            val lockLiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                readWallpaperInfo(WallpaperManager.FLAG_LOCK)
            } else {
                // Pre-API 34 only exposes the system live wallpaper; lock shares it when not overridden.
                if (lockMirrorsHome) homeLiveInfo else null
            }

            val homeInfo = if (homeLiveInfo != null) {
                inspectLiveSlot(
                    slot = AppliedWallpaperSlot.HOME,
                    wallpaperId = homeId,
                    info = homeLiveInfo,
                    mirrorsHome = false,
                    sameIdAsHome = false,
                    libraryByPath = libraryByPath
                )
            } else {
                inspectStaticSlot(
                    slot = AppliedWallpaperSlot.HOME,
                    which = WallpaperManager.FLAG_SYSTEM,
                    wallpaperId = homeId,
                    mirrorsHome = false,
                    sameIdAsHome = false,
                    hasMediaPermission = hasMediaPermission,
                    libraryByHash = libraryByHash
                )
            }

            val lockInfo = when {
                lockLiveInfo != null -> inspectLiveSlot(
                    slot = AppliedWallpaperSlot.LOCK,
                    wallpaperId = lockId,
                    info = lockLiveInfo,
                    mirrorsHome = lockMirrorsHome,
                    sameIdAsHome = lockSameIdAsHome,
                    libraryByPath = libraryByPath
                )
                lockMirrorsHome && homeInfo.status == AppliedWallpaperStatus.AVAILABLE_STATIC -> {
                    homeInfo.copy(
                        slot = AppliedWallpaperSlot.LOCK,
                        wallpaperId = lockId,
                        mirrorsHome = true,
                        sameIdAsHome = false
                    )
                }
                lockMirrorsHome && homeInfo.status == AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA -> {
                    homeInfo.copy(
                        slot = AppliedWallpaperSlot.LOCK,
                        wallpaperId = lockId,
                        mirrorsHome = true,
                        sameIdAsHome = false
                    )
                }
                lockMirrorsHome && homeInfo.status == AppliedWallpaperStatus.LIVE_THIRD_PARTY -> {
                    homeInfo.copy(
                        slot = AppliedWallpaperSlot.LOCK,
                        wallpaperId = lockId,
                        mirrorsHome = true,
                        sameIdAsHome = false
                    )
                }
                else -> inspectStaticSlot(
                    slot = AppliedWallpaperSlot.LOCK,
                    which = WallpaperManager.FLAG_LOCK,
                    wallpaperId = lockId,
                    mirrorsHome = lockMirrorsHome,
                    sameIdAsHome = lockSameIdAsHome,
                    hasMediaPermission = hasMediaPermission,
                    libraryByHash = libraryByHash
                )
            }

            AppliedWallpapersSnapshot(
                home = homeInfo,
                lock = lockInfo,
                checkedAtMillis = System.currentTimeMillis()
            )
        }

    private fun readWallpaperInfo(which: Int): WallpaperInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            wallpaperManager.getWallpaperInfo(which)
        } else {
            if (which == WallpaperManager.FLAG_SYSTEM) wallpaperManager.wallpaperInfo else null
        }
    }.getOrNull()

    private fun inspectLiveSlot(
        slot: AppliedWallpaperSlot,
        wallpaperId: Int,
        info: WallpaperInfo,
        mirrorsHome: Boolean,
        sameIdAsHome: Boolean,
        libraryByPath: Map<String, StoredWallpaper>
    ): AppliedWallpaperInfo {
        val pm = appContext.packageManager
        val isArkaLive = info.packageName == appContext.packageName &&
            info.serviceName == KosmosLiveWallpaperService::class.java.name
        val serviceLabel = runCatching { info.loadLabel(pm)?.toString() }.getOrNull()
            ?.takeIf { it.isNotBlank() }
        val appLabel = runCatching {
            val appInfo = pm.getApplicationInfo(info.packageName, 0)
            pm.getApplicationLabel(appInfo)?.toString()
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: info.packageName

        if (isArkaLive) {
            val activePath = appContext.getSharedPreferences(
                LiveWallpaperLauncher.PREFERENCES,
                Context.MODE_PRIVATE
            ).getString(LiveWallpaperLauncher.ACTIVE_WALLPAPER_PATH, null)
            val wallpaperDir = File(appContext.filesDir, "wallpapers").canonicalFile
            val activeFile = activePath?.let { runCatching { File(it).canonicalFile }.getOrNull() }
                ?.takeIf { it.isFile && it.canRead() && it.parentFile == wallpaperDir }
            val matched = activeFile?.let { libraryByPath[it.canonicalPath] }
            val ext = activeFile?.extension?.lowercase(Locale.ROOT)
            val dims = if (activeFile != null && ext == "gif") readImageBounds(activeFile) else (0 to 0)
            val status = AppliedWallpaperLogic.classifyAvailability(
                isLive = true,
                isArkaLive = true,
                hasCapturedFile = activeFile != null,
                permissionDenied = false,
                hasMediaPermission = true
            )
            return AppliedWallpaperInfo(
                slot = slot,
                status = status,
                wallpaperId = wallpaperId,
                mirrorsHome = mirrorsHome,
                sameIdAsHome = sameIdAsHome,
                displayTitle = matched?.title ?: serviceLabel ?: "Arka Live Wallpaper",
                capturedFile = activeFile,
                previewFile = matched?.thumbnail ?: activeFile.takeIf { ext == "gif" },
                matchedLibraryWallpaper = matched,
                extension = ext,
                isOriginalBytes = activeFile != null,
                width = dims.first,
                height = dims.second,
                fileSizeBytes = activeFile?.length() ?: 0L,
                sourceAppName = appLabel,
                sourcePackageName = info.packageName
            )
        }

        // Third-party live wallpaper: never pretend the service thumbnail is the full media.
        val thumbFile = runCatching {
            val drawable = info.loadThumbnail(pm) ?: return@runCatching null
            saveDrawablePreview(drawable, "live_${slot.name.lowercase(Locale.ROOT)}_${info.packageName.hashCode()}.png")
        }.getOrNull()

        return AppliedWallpaperInfo(
            slot = slot,
            status = AppliedWallpaperStatus.LIVE_THIRD_PARTY,
            wallpaperId = wallpaperId,
            mirrorsHome = mirrorsHome,
            sameIdAsHome = sameIdAsHome,
            displayTitle = serviceLabel ?: appLabel,
            capturedFile = null,
            previewFile = thumbFile,
            matchedLibraryWallpaper = null,
            extension = null,
            isOriginalBytes = false,
            sourceAppName = appLabel,
            sourcePackageName = info.packageName
        )
    }

    private fun inspectStaticSlot(
        slot: AppliedWallpaperSlot,
        which: Int,
        wallpaperId: Int,
        mirrorsHome: Boolean,
        sameIdAsHome: Boolean,
        hasMediaPermission: Boolean,
        libraryByHash: Map<String, StoredWallpaper>
    ): AppliedWallpaperInfo {
        val slotKey = slot.name.lowercase(Locale.ROOT)
        var permissionDenied = false
        var errorDetail: String? = null
        var capturedFile: File? = null
        var detectedExtension: String? = null
        var isOriginalBytes = false

        // 1) Try reading the raw applied wallpaper bytes via ParcelFileDescriptor.
        val pfdResult: Result<ParcelFileDescriptor?> = readWallpaperFileSafe(which)
        pfdResult.onFailure { error ->
            if (error is SecurityException) {
                permissionDenied = true
            }
            errorDetail = error.message
        }
        val pfd = pfdResult.getOrNull()
        if (pfd != null) {
            pfd.use { descriptor ->
                val tempFile = File(cacheDir, "${slotKey}_capture.part")
                try {
                    val header = ByteArray(16)
                    var headerCount = 0
                    var totalBytes = 0L
                    ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { input ->
                        tempFile.outputStream().buffered().use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                if (headerCount < header.size) {
                                    val copyLen = minOf(read, header.size - headerCount)
                                    System.arraycopy(buffer, 0, header, headerCount, copyLen)
                                    headerCount += copyLen
                                }
                                totalBytes += read
                                if (totalBytes > MAX_CAPTURE_BYTES) {
                                    throw IllegalStateException("Wallpaper file exceeds safe preview limit")
                                }
                                output.write(buffer, 0, read)
                            }
                        }
                    }
                    if (totalBytes > 0L) {
                        val headerSlice = if (headerCount == header.size) header else header.copyOf(headerCount)
                        val ext = AppliedWallpaperLogic.detectImageExtension(headerSlice)
                            ?: sniffExtensionWithBitmapFactory(tempFile)
                        if (ext != null) {
                            val finalFile = File(cacheDir, "${slotKey}_${wallpaperId}.$ext")
                            cleanupOldSlotFiles(slotKey, keep = finalFile)
                            if (tempFile.renameTo(finalFile)) {
                                capturedFile = finalFile
                                detectedExtension = ext
                                isOriginalBytes = true
                            } else {
                                tempFile.copyTo(finalFile, overwrite = true)
                                tempFile.delete()
                                capturedFile = finalFile
                                detectedExtension = ext
                                isOriginalBytes = true
                            }
                        }
                    }
                } catch (error: Exception) {
                    tempFile.delete()
                    errorDetail = error.message
                }
            }
        }

        // 2) Fallback to WallpaperManager.getDrawable ONLY when safe for this specific slot.
        // Pre-API 34 getDrawable() only returns the home/system wallpaper, so never use it for
        // a distinct lock screen wallpaper.
        if (capturedFile == null) {
            val drawableResult: Result<Drawable?>? = readWallpaperDrawableSafe(which, mirrorsHome)
            drawableResult?.onFailure { error ->
                if (error is SecurityException) {
                    permissionDenied = true
                }
                if (errorDetail == null) errorDetail = error.message
            }
            val drawable = drawableResult?.getOrNull()
            if (drawable != null) {
                val finalFile = File(cacheDir, "${slotKey}_${wallpaperId}.png")
                cleanupOldSlotFiles(slotKey, keep = finalFile)
                val saved = runCatching { saveDrawableAsPng(drawable, finalFile) }.getOrNull()
                if (saved != null) {
                    capturedFile = saved
                    detectedExtension = "png"
                    isOriginalBytes = false
                    permissionDenied = false
                }
            }
        }

        val resolvedFile = capturedFile
        val matched = if (resolvedFile != null && resolvedFile.isFile) {
            runCatching { storage.sha256OfFile(resolvedFile) }.getOrNull()?.let { libraryByHash[it] }
        } else null
        val (width, height) = if (resolvedFile != null) readImageBounds(resolvedFile) else (0 to 0)
        val status = AppliedWallpaperLogic.classifyAvailability(
            isLive = false,
            isArkaLive = false,
            hasCapturedFile = resolvedFile != null,
            permissionDenied = permissionDenied,
            hasMediaPermission = hasMediaPermission,
            sdkInt = Build.VERSION.SDK_INT
        )
        val localized = ArkaLocaleManager.wrapContext(appContext)
        val defaultTitle = localized.getString(
            if (slot == AppliedWallpaperSlot.HOME) R.string.applied_home_title else R.string.applied_lock_title
        )

        return AppliedWallpaperInfo(
            slot = slot,
            status = status,
            wallpaperId = wallpaperId,
            mirrorsHome = mirrorsHome,
            sameIdAsHome = sameIdAsHome,
            displayTitle = matched?.title ?: defaultTitle,
            capturedFile = resolvedFile,
            previewFile = resolvedFile,
            matchedLibraryWallpaper = matched,
            extension = detectedExtension,
            isOriginalBytes = isOriginalBytes,
            width = width,
            height = height,
            fileSizeBytes = resolvedFile?.length() ?: 0L,
            errorDetail = errorDetail
        )
    }

    // MANAGE_EXTERNAL_STORAGE is intentionally not declared; SecurityException is caught and
    // surfaced honestly as UNAVAILABLE_RESTRICTED (API 33+) or UNAVAILABLE_PERMISSION (API < 33).
    @SuppressLint("MissingPermission")
    private fun readWallpaperFileSafe(which: Int): Result<ParcelFileDescriptor?> = runCatching {
        wallpaperManager.getWallpaperFile(which)
    }

    // See readWallpaperFileSafe: we never request MANAGE_EXTERNAL_STORAGE silently and fall back
    // honestly when Android denies access.
    @SuppressLint("MissingPermission")
    private fun readWallpaperDrawableSafe(which: Int, mirrorsHome: Boolean): Result<Drawable?>? = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> runCatching {
            wallpaperManager.getDrawable(which)
        }
        which == WallpaperManager.FLAG_SYSTEM || mirrorsHome -> runCatching {
            wallpaperManager.drawable
        }
        else -> null
    }

    private fun sniffExtensionWithBitmapFactory(file: File): String? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        return when (options.outMimeType?.lowercase(Locale.ROOT)) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> null
        }
    }

    private fun readImageBounds(file: File): Pair<Int, Int> {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        return options.outWidth.coerceAtLeast(0) to options.outHeight.coerceAtLeast(0)
    }

    private fun saveDrawableAsPng(drawable: Drawable, outputFile: File): File? {
        val bitmap = drawableToBitmap(drawable, maxDimension = MAX_DRAWABLE_EXPORT_DIM) ?: return null
        val ownsBitmap = !(drawable is BitmapDrawable && drawable.bitmap === bitmap)
        return try {
            val part = File(outputFile.parentFile, "${outputFile.name}.part")
            val ok = part.outputStream().buffered().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (ok && (part.renameTo(outputFile) || (part.copyTo(outputFile, overwrite = true).let { part.delete(); true }))) {
                outputFile
            } else {
                part.delete()
                null
            }
        } finally {
            if (ownsBitmap) bitmap.recycle()
        }
    }

    private fun saveDrawablePreview(drawable: Drawable, fileName: String): File? {
        val target = File(cacheDir, fileName)
        return saveDrawableAsPng(drawable, target)
    }

    private fun drawableToBitmap(drawable: Drawable, maxDimension: Int): Bitmap? {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            val src = drawable.bitmap
            if (src.width <= maxDimension && src.height <= maxDimension) return src
            val scale = maxDimension.toFloat() / maxOf(src.width, src.height).toFloat()
            val w = (src.width * scale).roundToInt().coerceAtLeast(1)
            val h = (src.height * scale).roundToInt().coerceAtLeast(1)
            return src.scale(w, h)
        }
        val rawW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 720
        val rawH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 1280
        val scale = minOf(1f, maxDimension.toFloat() / maxOf(rawW, rawH).toFloat())
        val w = (rawW * scale).roundToInt().coerceAtLeast(1)
        val h = (rawH * scale).roundToInt().coerceAtLeast(1)
        val bitmap = createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bitmap
    }

    private fun cleanupOldSlotFiles(slotKey: String, keep: File) {
        cacheDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("${slotKey}_") && file.canonicalPath != keep.canonicalPath) {
                runCatching { file.delete() }
            }
        }
    }

    companion object {
        const val CACHE_DIR_NAME = "applied_wallpapers"
        private const val MAX_CAPTURE_BYTES = 40L * 1024L * 1024L
        private const val MAX_DRAWABLE_EXPORT_DIM = 4096
    }
}
