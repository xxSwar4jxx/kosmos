package space.swar4j.kosmos

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Matrix
import android.graphics.Rect
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.core.content.edit
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Resolution-independent crop state for the Photo Frame widget.
 *
 * - [zoom] scales relative to a full-bleed center-crop fit (`1f` = default fill, up to `5f`).
 * - [offsetX] and [offsetY] live in `[-1f, 1f]` and represent the visible crop window's position
 *   within the available slack on each axis (`-1f` = start edge, `0f` = centered, `+1f` = end edge).
 * - [targetAspectRatio] records the widget aspect ratio when the crop was saved.
 */
data class PhotoFrameCrop(
    val zoom: Float = PhotoFrameCropMath.MIN_ZOOM,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val targetAspectRatio: Float = PhotoFrameCropMath.DEFAULT_ASPECT_RATIO
) {
    val isDefault: Boolean
        get() = abs(zoom - PhotoFrameCropMath.MIN_ZOOM) < 0.001f &&
            abs(offsetX) < 0.001f &&
            abs(offsetY) < 0.001f

    fun normalized(): PhotoFrameCrop {
        val safeZoom = if (zoom.isFinite()) zoom.coerceIn(PhotoFrameCropMath.MIN_ZOOM, PhotoFrameCropMath.MAX_ZOOM)
        else PhotoFrameCropMath.MIN_ZOOM
        val safeX = if (offsetX.isFinite()) offsetX.coerceIn(-1f, 1f) else 0f
        val safeY = if (offsetY.isFinite()) offsetY.coerceIn(-1f, 1f) else 0f
        val safeAspect = if (targetAspectRatio.isFinite()) {
            targetAspectRatio.coerceIn(PhotoFrameCropMath.MIN_ASPECT_RATIO, PhotoFrameCropMath.MAX_ASPECT_RATIO)
        } else {
            PhotoFrameCropMath.DEFAULT_ASPECT_RATIO
        }
        return PhotoFrameCrop(
            zoom = safeZoom,
            offsetX = safeX,
            offsetY = safeY,
            targetAspectRatio = safeAspect
        )
    }
}

data class NormalizedCropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

data class PixelCropRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
) {
    val right: Int get() = left + width
    val bottom: Int get() = top + height
}

/**
 * Pure Kotlin crop geometry shared between Compose previews, the interactive editor,
 * static RemoteViews decoding, and looping video frame rendering.
 */
object PhotoFrameCropMath {
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 5f
    const val MIN_ASPECT_RATIO = 0.25f
    const val MAX_ASPECT_RATIO = 4f
    const val DEFAULT_ASPECT_RATIO = 1f

    fun computeCropRect(
        mediaWidth: Int,
        mediaHeight: Int,
        targetAspectRatio: Float,
        crop: PhotoFrameCrop
    ): NormalizedCropRect {
        if (mediaWidth <= 0 || mediaHeight <= 0) {
            return NormalizedCropRect(0f, 0f, 1f, 1f)
        }
        val mediaAspect = mediaWidth.toFloat() / mediaHeight.toFloat()
        val safeTarget = if (targetAspectRatio.isFinite()) {
            targetAspectRatio.coerceIn(MIN_ASPECT_RATIO, MAX_ASPECT_RATIO)
        } else {
            DEFAULT_ASPECT_RATIO
        }
        val safeCrop = crop.normalized()

        val baseCropW = min(1f, safeTarget / mediaAspect)
        val baseCropH = min(1f, mediaAspect / safeTarget)
        val cropW = (baseCropW / safeCrop.zoom).coerceIn(0.001f, 1f)
        val cropH = (baseCropH / safeCrop.zoom).coerceIn(0.001f, 1f)

        val maxLeft = (1f - cropW).coerceAtLeast(0f)
        val maxTop = (1f - cropH).coerceAtLeast(0f)
        val left = (maxLeft * 0.5f * (1f + safeCrop.offsetX)).coerceIn(0f, maxLeft)
        val top = (maxTop * 0.5f * (1f + safeCrop.offsetY)).coerceIn(0f, maxTop)

        return NormalizedCropRect(
            left = left,
            top = top,
            right = (left + cropW).coerceIn(left, 1f),
            bottom = (top + cropH).coerceIn(top, 1f)
        )
    }

    fun computePixelCropRect(
        srcWidth: Int,
        srcHeight: Int,
        targetAspectRatio: Float,
        crop: PhotoFrameCrop
    ): PixelCropRect {
        if (srcWidth <= 0 || srcHeight <= 0) {
            return PixelCropRect(0, 0, 1, 1)
        }
        val rect = computeCropRect(srcWidth, srcHeight, targetAspectRatio, crop)
        return normalizedToPixelRect(rect, srcWidth, srcHeight)
    }

    fun normalizedToPixelRect(
        rect: NormalizedCropRect,
        srcWidth: Int,
        srcHeight: Int
    ): PixelCropRect {
        val safeW = srcWidth.coerceAtLeast(1)
        val safeH = srcHeight.coerceAtLeast(1)
        val left = (rect.left.coerceIn(0f, 1f) * safeW).roundToInt().coerceIn(0, safeW - 1)
        val top = (rect.top.coerceIn(0f, 1f) * safeH).roundToInt().coerceIn(0, safeH - 1)
        val width = ((rect.right.coerceIn(0f, 1f) - rect.left.coerceIn(0f, 1f)) * safeW)
            .roundToInt()
            .coerceIn(1, safeW - left)
        val height = ((rect.bottom.coerceIn(0f, 1f) - rect.top.coerceIn(0f, 1f)) * safeH)
            .roundToInt()
            .coerceIn(1, safeH - top)
        return PixelCropRect(left, top, width, height)
    }

    /**
     * Displayed media size (in frame pixels) when scaled to cover `[frameWidth] x [frameHeight]`
     * and zoomed by [zoom].
     */
    fun computeDisplaySize(
        mediaWidth: Int,
        mediaHeight: Int,
        frameWidth: Float,
        frameHeight: Float,
        zoom: Float
    ): Pair<Float, Float> {
        if (mediaWidth <= 0 || mediaHeight <= 0 || frameWidth <= 0f || frameHeight <= 0f) {
            return frameWidth.coerceAtLeast(0f) to frameHeight.coerceAtLeast(0f)
        }
        val safeZoom = if (zoom.isFinite()) zoom.coerceIn(MIN_ZOOM, MAX_ZOOM) else MIN_ZOOM
        val baseScale = max(frameWidth / mediaWidth.toFloat(), frameHeight / mediaHeight.toFloat())
        val totalScale = baseScale * safeZoom
        return (mediaWidth * totalScale) to (mediaHeight * totalScale)
    }

    /**
     * Translation (in frame pixels) for centered media of size [computeDisplaySize] so that
     * the clipped frame matches [computeCropRect] exactly.
     */
    fun computeTranslation(
        mediaWidth: Int,
        mediaHeight: Int,
        frameWidth: Float,
        frameHeight: Float,
        crop: PhotoFrameCrop
    ): Pair<Float, Float> {
        val safeCrop = crop.normalized()
        val (displayW, displayH) = computeDisplaySize(
            mediaWidth = mediaWidth,
            mediaHeight = mediaHeight,
            frameWidth = frameWidth,
            frameHeight = frameHeight,
            zoom = safeCrop.zoom
        )
        val maxShiftX = ((displayW - frameWidth) * 0.5f).coerceAtLeast(0f)
        val maxShiftY = ((displayH - frameHeight) * 0.5f).coerceAtLeast(0f)
        return (-safeCrop.offsetX * maxShiftX) to (-safeCrop.offsetY * maxShiftY)
    }

    /**
     * Applies a pinch-to-zoom and pan gesture while anchoring the focal point
     * `([centroidOffsetX], [centroidOffsetY])` (relative to the crop frame center).
     */
    fun applyTransformGesture(
        current: PhotoFrameCrop,
        mediaWidth: Int,
        mediaHeight: Int,
        frameWidth: Float,
        frameHeight: Float,
        zoomChange: Float,
        panX: Float,
        panY: Float,
        centroidOffsetX: Float = 0f,
        centroidOffsetY: Float = 0f
    ): PhotoFrameCrop {
        if (mediaWidth <= 0 || mediaHeight <= 0 || frameWidth <= 0f || frameHeight <= 0f) {
            return current.normalized()
        }
        val safeCurrent = current.normalized()
        val (dW0, dH0) = computeDisplaySize(mediaWidth, mediaHeight, frameWidth, frameHeight, safeCurrent.zoom)
        val (tX0, tY0) = computeTranslation(mediaWidth, mediaHeight, frameWidth, frameHeight, safeCurrent)

        val safeZoomChange = if (zoomChange.isFinite() && zoomChange > 0f) zoomChange else 1f
        val newZoom = (safeCurrent.zoom * safeZoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val (dW1, dH1) = computeDisplaySize(mediaWidth, mediaHeight, frameWidth, frameHeight, newZoom)

        val safePanX = if (panX.isFinite()) panX else 0f
        val safePanY = if (panY.isFinite()) panY else 0f
        val safeCx = if (centroidOffsetX.isFinite()) centroidOffsetX else 0f
        val safeCy = if (centroidOffsetY.isFinite()) centroidOffsetY else 0f

        val mediaRelX = if (dW0 > 0.001f) (safeCx - tX0) / dW0 else 0f
        val mediaRelY = if (dH0 > 0.001f) (safeCy - tY0) / dH0 else 0f

        val newTx = (safeCx + safePanX) - mediaRelX * dW1
        val newTy = (safeCy + safePanY) - mediaRelY * dH1

        val maxShiftX1 = ((dW1 - frameWidth) * 0.5f).coerceAtLeast(0f)
        val maxShiftY1 = ((dH1 - frameHeight) * 0.5f).coerceAtLeast(0f)

        val newOffsetX = if (maxShiftX1 > 0.001f) (-newTx / maxShiftX1).coerceIn(-1f, 1f) else 0f
        val newOffsetY = if (maxShiftY1 > 0.001f) (-newTy / maxShiftY1).coerceIn(-1f, 1f) else 0f

        return PhotoFrameCrop(
            zoom = newZoom,
            offsetX = newOffsetX,
            offsetY = newOffsetY,
            targetAspectRatio = frameWidth / frameHeight
        ).normalized()
    }

    /**
     * Maps an upright normalized crop rect into raw unrotated sensor coordinates for a given
     * EXIF orientation constant (values match `ExifInterface.ORIENTATION_*`).
     */
    fun uprightRectToRawRect(rect: NormalizedCropRect, exifOrientation: Int): NormalizedCropRect {
        val corners = listOf(
            rect.left to rect.top,
            rect.right to rect.top,
            rect.right to rect.bottom,
            rect.left to rect.bottom
        ).map { (ux, uy) ->
            when (exifOrientation) {
                2 /* FLIP_HORIZONTAL */ -> (1f - ux) to uy
                3 /* ROTATE_180 */ -> (1f - ux) to (1f - uy)
                4 /* FLIP_VERTICAL */ -> ux to (1f - uy)
                5 /* TRANSPOSE */ -> uy to ux
                6 /* ROTATE_90 */ -> uy to (1f - ux)
                7 /* TRANSVERSE */ -> (1f - uy) to (1f - ux)
                8 /* ROTATE_270 */ -> (1f - uy) to ux
                else -> ux to uy
            }
        }
        val minX = corners.minOf { it.first }.coerceIn(0f, 1f)
        val maxX = corners.maxOf { it.first }.coerceIn(minX, 1f)
        val minY = corners.minOf { it.second }.coerceIn(0f, 1f)
        val maxY = corners.maxOf { it.second }.coerceIn(minY, 1f)
        return NormalizedCropRect(minX, minY, maxX, maxY)
    }

    fun isExifRotated90Or270(exifOrientation: Int): Boolean {
        return exifOrientation == 5 || exifOrientation == 6 || exifOrientation == 7 || exifOrientation == 8
    }

    /**
     * Computes a power-of-two `inSampleSize` so the cropped region stays at least as large as
     * [targetMaxDimension] (preserving detail when zoomed in) while avoiding huge allocations.
     */
    fun computeSampleSize(regionWidth: Int, regionHeight: Int, targetMaxDimension: Int): Int {
        val maxSide = max(regionWidth, regionHeight)
        if (maxSide <= 0 || targetMaxDimension <= 0) return 1
        var sample = 1
        while (maxSide / (sample * 2) >= targetMaxDimension) {
            sample *= 2
        }
        return sample
    }
}

/**
 * Persistence and non-destructive media cropping helpers for the Photo Frame widget.
 */
object PhotoFrameCropStore {
    const val PREFS_NAME = "arka_media_widgets"
    const val MAX_STATIC_OUTPUT_PX = 720
    const val MAX_VIDEO_OUTPUT_PX = 480

    fun computeMediaKey(file: File): String? {
        if (!file.isFile) return null
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count <= 0) break
                    digest.update(buffer, 0, count)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }.take(32)
        }.getOrNull()
    }

    fun saveForWidget(
        context: Context,
        widgetId: Int,
        crop: PhotoFrameCrop,
        mediaKey: String? = null
    ) {
        val safe = crop.normalized()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effectiveKey = mediaKey ?: prefs.getString("crop_key_$widgetId", null)
        prefs.edit {
            putFloat("crop_zoom_$widgetId", safe.zoom)
            putFloat("crop_ox_$widgetId", safe.offsetX)
            putFloat("crop_oy_$widgetId", safe.offsetY)
            putFloat("crop_ar_$widgetId", safe.targetAspectRatio)
            if (!effectiveKey.isNullOrBlank()) {
                putString("crop_key_$widgetId", effectiveKey)
                putFloat("crop_media_${effectiveKey}_zoom", safe.zoom)
                putFloat("crop_media_${effectiveKey}_ox", safe.offsetX)
                putFloat("crop_media_${effectiveKey}_oy", safe.offsetY)
                putFloat("crop_media_${effectiveKey}_ar", safe.targetAspectRatio)
            }
        }
    }

    fun loadForWidget(context: Context, widgetId: Int): PhotoFrameCrop {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return PhotoFrameCrop(
            zoom = prefs.getFloat("crop_zoom_$widgetId", PhotoFrameCropMath.MIN_ZOOM),
            offsetX = prefs.getFloat("crop_ox_$widgetId", 0f),
            offsetY = prefs.getFloat("crop_oy_$widgetId", 0f),
            targetAspectRatio = prefs.getFloat("crop_ar_$widgetId", PhotoFrameCropMath.DEFAULT_ASPECT_RATIO)
        ).normalized()
    }

    fun loadForMediaKey(context: Context, mediaKey: String): PhotoFrameCrop? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val zoomKey = "crop_media_${mediaKey}_zoom"
        if (!prefs.contains(zoomKey)) return null
        return PhotoFrameCrop(
            zoom = prefs.getFloat(zoomKey, PhotoFrameCropMath.MIN_ZOOM),
            offsetX = prefs.getFloat("crop_media_${mediaKey}_ox", 0f),
            offsetY = prefs.getFloat("crop_media_${mediaKey}_oy", 0f),
            targetAspectRatio = prefs.getFloat("crop_media_${mediaKey}_ar", PhotoFrameCropMath.DEFAULT_ASPECT_RATIO)
        ).normalized()
    }

    /**
     * Links a newly selected media item to [widgetId]. If the user previously cropped this exact
     * media item, its saved framing is automatically restored; otherwise framing resets to default.
     */
    fun onMediaSelected(context: Context, widgetId: Int, mediaKey: String?, fallbackAspectRatio: Float): PhotoFrameCrop {
        val restored = if (!mediaKey.isNullOrBlank()) loadForMediaKey(context, mediaKey) else null
        val targetCrop = restored ?: PhotoFrameCrop(targetAspectRatio = fallbackAspectRatio).normalized()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            if (!mediaKey.isNullOrBlank()) {
                putString("crop_key_$widgetId", mediaKey)
            } else {
                remove("crop_key_$widgetId")
            }
            putFloat("crop_zoom_$widgetId", targetCrop.zoom)
            putFloat("crop_ox_$widgetId", targetCrop.offsetX)
            putFloat("crop_oy_$widgetId", targetCrop.offsetY)
            putFloat("crop_ar_$widgetId", targetCrop.targetAspectRatio)
        }
        return targetCrop
    }

    fun clearForWidget(context: Context, widgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            remove("crop_key_$widgetId")
            remove("crop_zoom_$widgetId")
            remove("crop_ox_$widgetId")
            remove("crop_oy_$widgetId")
            remove("crop_ar_$widgetId")
        }
    }

    /**
     * Resolves the current home-screen aspect ratio (width / height) of [widgetId] from launcher
     * options, falling back to `1f` if options are unavailable.
     */
    fun getWidgetAspectRatio(
        context: Context,
        manager: AppWidgetManager = AppWidgetManager.getInstance(context),
        widgetId: Int
    ): Float {
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return PhotoFrameCropMath.DEFAULT_ASPECT_RATIO
        val options = runCatching { manager.getAppWidgetOptions(widgetId) }.getOrNull()
            ?: return PhotoFrameCropMath.DEFAULT_ASPECT_RATIO
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val widthDp = if (isLandscape) {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        } else {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        }
        val heightDp = if (isLandscape) {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        } else {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        }
        if (widthDp <= 0 || heightDp <= 0) {
            return PhotoFrameCropMath.DEFAULT_ASPECT_RATIO
        }
        return (widthDp.toFloat() / heightDp.toFloat())
            .coerceIn(PhotoFrameCropMath.MIN_ASPECT_RATIO, PhotoFrameCropMath.MAX_ASPECT_RATIO)
    }

    fun readMediaDimensions(file: File): Pair<Int, Int>? {
        if (!file.isFile) return null
        return if (file.extension.equals("mp4", true)) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                    val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                    if (w <= 0 || h <= 0) null
                    else if (rot == 90 || rot == 270) h to w
                    else w to h
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()
        } else {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                val orientation = readExifOrientation(file)
                if (PhotoFrameCropMath.isExifRotated90Or270(orientation)) {
                    bounds.outHeight to bounds.outWidth
                } else {
                    bounds.outWidth to bounds.outHeight
                }
            }.getOrNull()
        }
    }

    private fun readExifOrientation(file: File): Int {
        return runCatching {
            ExifInterface(file.absolutePath)
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun exifMatrix(orientation: Int): Matrix? {
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                m.setRotate(90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> m.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                m.setRotate(-90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> m.setRotate(-90f)
            else -> return null
        }
        return m
    }

    /**
     * Decodes only the visible cropped region of a static photo at high quality (non-destructively),
     * applying EXIF orientation so the launcher widget matches Compose previews pixel-for-pixel.
     */
    fun decodeCroppedPhoto(
        file: File,
        targetAspectRatio: Float,
        crop: PhotoFrameCrop,
        maxOutputDimension: Int = MAX_STATIC_OUTPUT_PX
    ): Bitmap? {
        if (!file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        val orientation = readExifOrientation(file)
        val swapped = PhotoFrameCropMath.isExifRotated90Or270(orientation)
        val uprightW = if (swapped) rawH else rawW
        val uprightH = if (swapped) rawW else rawH

        val uprightNorm = PhotoFrameCropMath.computeCropRect(uprightW, uprightH, targetAspectRatio, crop)
        val rawNorm = PhotoFrameCropMath.uprightRectToRawRect(uprightNorm, orientation)
        val rawPx = PhotoFrameCropMath.normalizedToPixelRect(rawNorm, rawW, rawH)
        val sampleSize = PhotoFrameCropMath.computeSampleSize(rawPx.width, rawPx.height, maxOutputDimension)

        val decodedRegion = runCatching {
            val decoder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                BitmapRegionDecoder.newInstance(file.absolutePath)
            } else {
                @Suppress("DEPRECATION")
                BitmapRegionDecoder.newInstance(file.absolutePath, false)
            } ?: return@runCatching null
            try {
                decoder.decodeRegion(
                    Rect(rawPx.left, rawPx.top, rawPx.right, rawPx.bottom),
                    BitmapFactory.Options().apply { inSampleSize = sampleSize }
                )
            } finally {
                decoder.recycle()
            }
        }.getOrNull()

        val cropped = if (decodedRegion != null) {
            val matrix = exifMatrix(orientation)
            if (matrix != null) {
                val rotated = Bitmap.createBitmap(
                    decodedRegion, 0, 0, decodedRegion.width, decodedRegion.height, matrix, true
                )
                if (rotated !== decodedRegion) decodedRegion.recycle()
                rotated
            } else {
                decodedRegion
            }
        } else {
            // Fallback for formats unsupported by BitmapRegionDecoder (e.g. animated GIF).
            val fullSample = PhotoFrameCropMath.computeSampleSize(rawW, rawH, maxOutputDimension * 2)
            val rawBitmap = BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = fullSample }
            ) ?: return null
            val matrix = exifMatrix(orientation)
            val upright = if (matrix != null) {
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                    .also { if (it !== rawBitmap) rawBitmap.recycle() }
            } else {
                rawBitmap
            }
            val result = cropFrameBitmap(upright, targetAspectRatio, crop, maxOutputDimension)
            if (result !== upright) upright.recycle()
            result
        }

        return scaleDownIfNeeded(cropped, maxOutputDimension)
    }

    /**
     * Crops an already-upright bitmap (such as a video frame from [MediaMetadataRetriever])
     * using the exact [PhotoFrameCrop] framing. Always returns a bitmap sized at most
     * [maxOutputDimension] on its longest side.
     */
    fun cropFrameBitmap(
        source: Bitmap,
        targetAspectRatio: Float,
        crop: PhotoFrameCrop,
        maxOutputDimension: Int = MAX_VIDEO_OUTPUT_PX
    ): Bitmap {
        val px = PhotoFrameCropMath.computePixelCropRect(
            srcWidth = source.width,
            srcHeight = source.height,
            targetAspectRatio = targetAspectRatio,
            crop = crop
        )
        val isFullFrame = px.left == 0 && px.top == 0 &&
            px.width == source.width && px.height == source.height
        val cropped = if (isFullFrame) {
            source
        } else {
            Bitmap.createBitmap(source, px.left, px.top, px.width, px.height)
        }
        return scaleDownIfNeeded(cropped, maxOutputDimension)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxOutputDimension: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxOutputDimension || maxOutputDimension <= 0) return bitmap
        val scale = maxOutputDimension.toFloat() / maxSide.toFloat()
        val dstW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val dstH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, dstW, dstH, true)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }
}
