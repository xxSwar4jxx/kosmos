package space.swar4j.kosmos

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Renders a photo or video frame inside a clipped, opaque, non-glass container using the exact
 * [PhotoFrameCropMath] transform applied to Android RemoteViews.
 */
@Composable
fun CroppedMediaPreview(
    file: File,
    isVideo: Boolean,
    videoPreview: Bitmap?,
    mediaDimensions: Pair<Int, Int>?,
    crop: PhotoFrameCrop,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    val density = LocalDensity.current
    val resolvedW = mediaDimensions?.first ?: videoPreview?.width ?: 0
    val resolvedH = mediaDimensions?.second ?: videoPreview?.height ?: 0

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val frameW = constraints.maxWidth.toFloat()
        val frameH = constraints.maxHeight.toFloat()
        val hasBounds = resolvedW > 0 && resolvedH > 0 && frameW > 0f && frameH > 0f

        val mediaModifier = if (hasBounds) {
            val (dispW, dispH) = PhotoFrameCropMath.computeDisplaySize(
                mediaWidth = resolvedW,
                mediaHeight = resolvedH,
                frameWidth = frameW,
                frameHeight = frameH,
                zoom = crop.zoom
            )
            val (tx, ty) = PhotoFrameCropMath.computeTranslation(
                mediaWidth = resolvedW,
                mediaHeight = resolvedH,
                frameWidth = frameW,
                frameHeight = frameH,
                crop = crop
            )
            Modifier
                .requiredSize(
                    width = with(density) { dispW.toDp() },
                    height = with(density) { dispH.toDp() }
                )
                .graphicsLayer {
                    translationX = tx
                    translationY = ty
                }
        } else {
            Modifier.fillMaxSize()
        }

        val scaleMode = if (hasBounds) ContentScale.FillBounds else ContentScale.Crop

        if (!isVideo) {
            AsyncImage(
                model = file,
                contentDescription = file.name,
                modifier = mediaModifier,
                contentScale = scaleMode,
                alpha = 1f,
                colorFilter = null
            )
        } else if (videoPreview != null) {
            Image(
                bitmap = videoPreview.asImageBitmap(),
                contentDescription = file.nameWithoutExtension,
                modifier = mediaModifier,
                contentScale = scaleMode,
                alpha = 1f,
                colorFilter = null
            )
        }
    }
}

/**
 * Full-screen interactive Photo & Video Crop Editor for the Photo Frame widget.
 *
 * - Keeps the media area completely free of Liquid Glass, tints, or decorative overlays.
 * - Uses [TextureView] with [ExoPlayer] for videos so live playback matches the widget crop exactly.
 * - Never modifies or re-encodes the original media file.
 */
@Composable
fun PhotoFrameCropEditorDialog(
    file: File,
    isVideo: Boolean,
    initialCrop: PhotoFrameCrop,
    targetAspectRatio: Float,
    onDismiss: () -> Unit,
    onConfirm: (PhotoFrameCrop) -> Unit
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    val safeAspect = targetAspectRatio.coerceIn(
        PhotoFrameCropMath.MIN_ASPECT_RATIO,
        PhotoFrameCropMath.MAX_ASPECT_RATIO
    )

    var workingCrop by remember(file.absolutePath, safeAspect) {
        mutableStateOf(initialCrop.copy(targetAspectRatio = safeAspect).normalized())
    }
    var mediaDimensions by remember(file.absolutePath) {
        mutableStateOf<Pair<Int, Int>?>(null)
    }
    var videoThumb by remember(file.absolutePath) {
        mutableStateOf<Bitmap?>(null)
    }
    var showGrid by remember { mutableStateOf(false) }
    var gestureSeq by remember { mutableLongStateOf(0L) }

    LaunchedEffect(file.absolutePath, isVideo) {
        val info = withContext(Dispatchers.IO) {
            val dims = PhotoFrameCropStore.readMediaDimensions(file)
            val thumb = if (isVideo) {
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(file.absolutePath)
                        retriever.getFrameAtTime(0)
                    } finally {
                        runCatching { retriever.release() }
                    }
                }.getOrNull()
            } else {
                null
            }
            dims to thumb
        }
        mediaDimensions = info.first
        videoThumb = info.second
    }

    LaunchedEffect(gestureSeq) {
        if (gestureSeq > 0L) {
            showGrid = true
            delay(450L)
            showGrid = false
        }
    }

    val gridAlpha by animateFloatAsState(
        targetValue = if (showGrid) 0.55f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "crop_grid_alpha"
    )

    // Video playback state (strictly scoped to the editor dialog lifecycle).
    val player = remember(file.absolutePath, isVideo) {
        if (isVideo) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                repeatMode = Player.REPEAT_MODE_ALL
                volume = 0f
                prepare()
                playWhenReady = true
            }
        } else {
            null
        }
    }

    var isPlaying by remember(player) { mutableStateOf(true) }
    var isMuted by remember(player) { mutableStateOf(true) }
    var currentPosMs by remember(player) { mutableLongStateOf(0L) }
    var durationMs by remember(player) { mutableLongStateOf(0L) }
    var isScrubbing by remember(player) { mutableStateOf(false) }
    var scrubFraction by remember(player) { mutableFloatStateOf(0f) }

    if (player != null) {
        DisposableEffect(player, lifecycleOwner) {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (player.duration > 0L) durationMs = player.duration
                }
            }
            val lifecycleObserver = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> player.pause()
                    Lifecycle.Event.ON_RESUME -> if (isPlaying) player.play()
                    else -> Unit
                }
            }
            player.addListener(listener)
            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                player.removeListener(listener)
                player.release()
            }
        }

        LaunchedEffect(player, isScrubbing) {
            while (true) {
                if (player.duration > 0L) durationMs = player.duration
                if (!isScrubbing) {
                    currentPosMs = player.currentPosition.coerceAtLeast(0L)
                }
                delay(150L)
            }
        }
    }

    // Update the miniature live preview frame when scrubbing/seeking a video.
    LaunchedEffect(file.absolutePath, isVideo, currentPosMs / 500L) {
        if (isVideo && isScrubbing) {
            val frame = withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(file.absolutePath)
                        retriever.getFrameAtTime(currentPosMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } finally {
                        runCatching { retriever.release() }
                    }
                }.getOrNull()
            }
            if (frame != null) {
                videoThumb = frame
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0C))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar (editor chrome, cleanly separated from media canvas).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    onClick = onDismiss,
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.action_cancel),
                    size = 40.dp,
                    iconSize = 20.dp,
                    tier = GlassTier.Regular
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.widget_edit_crop),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(
                            R.string.widget_crop_ratio_hint,
                            formatAspectRatio(safeAspect)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFA0A0A8)
                    )
                }
                GlassButton(
                    text = stringResource(R.string.widget_crop_reset),
                    leadingIcon = Icons.Outlined.RestartAlt,
                    primary = false,
                    enabled = !workingCrop.isDefault,
                    height = 38.dp,
                    onClick = {
                        workingCrop = PhotoFrameCrop(targetAspectRatio = safeAspect)
                        gestureSeq++
                    }
                )
            }

            // Large interactive crop canvas (solid black, zero Liquid Glass, zero tint over media).
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.Black)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val containerW = constraints.maxWidth.toFloat()
                val containerH = constraints.maxHeight.toFloat()
                val frameW: Float
                val frameH: Float
                if (containerW / containerH.coerceAtLeast(1f) > safeAspect) {
                    frameH = containerH
                    frameW = frameH * safeAspect
                } else {
                    frameW = containerW
                    frameH = frameW / safeAspect
                }

                val mediaW = mediaDimensions?.first ?: videoThumb?.width ?: 1
                val mediaH = mediaDimensions?.second ?: videoThumb?.height ?: 1
                val (dispW, dispH) = PhotoFrameCropMath.computeDisplaySize(
                    mediaWidth = mediaW,
                    mediaHeight = mediaH,
                    frameWidth = frameW,
                    frameHeight = frameH,
                    zoom = workingCrop.zoom
                )
                val (tx, ty) = PhotoFrameCropMath.computeTranslation(
                    mediaWidth = mediaW,
                    mediaHeight = mediaH,
                    frameWidth = frameW,
                    frameHeight = frameH,
                    crop = workingCrop
                )
                val cropCornerPx = with(density) { 20.dp.toPx() }
                val frameLeft = (containerW - frameW) * 0.5f
                val frameTop = (containerH - frameH) * 0.5f

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(mediaW, mediaH, frameW, frameH) {
                            detectTransformGestures { centroid, pan, zoom, _ ->
                                if (zoom != 1f || pan != Offset.Zero) {
                                    val cx = centroid.x - containerW * 0.5f
                                    val cy = centroid.y - containerH * 0.5f
                                    workingCrop = PhotoFrameCropMath.applyTransformGesture(
                                        current = workingCrop,
                                        mediaWidth = mediaW,
                                        mediaHeight = mediaH,
                                        frameWidth = frameW,
                                        frameHeight = frameH,
                                        zoomChange = zoom,
                                        panX = pan.x,
                                        panY = pan.y,
                                        centroidOffsetX = cx,
                                        centroidOffsetY = cy
                                    )
                                    gestureSeq++
                                }
                            }
                        }
                        .pointerInput(mediaW, mediaH, frameW, frameH) {
                            detectTapGestures(
                                onDoubleTap = { tap ->
                                    val targetZoom = if (workingCrop.zoom > 1.25f) 1f else 2f
                                    val cx = tap.x - containerW * 0.5f
                                    val cy = tap.y - containerH * 0.5f
                                    workingCrop = if (targetZoom == 1f) {
                                        PhotoFrameCrop(targetAspectRatio = safeAspect)
                                    } else {
                                        PhotoFrameCropMath.applyTransformGesture(
                                            current = workingCrop,
                                            mediaWidth = mediaW,
                                            mediaHeight = mediaH,
                                            frameWidth = frameW,
                                            frameHeight = frameH,
                                            zoomChange = targetZoom / workingCrop.zoom,
                                            panX = 0f,
                                            panY = 0f,
                                            centroidOffsetX = cx,
                                            centroidOffsetY = cy
                                        )
                                    }
                                    gestureSeq++
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val mediaModifier = Modifier
                        .requiredSize(
                            width = with(density) { dispW.toDp() },
                            height = with(density) { dispH.toDp() }
                        )
                        .graphicsLayer {
                            translationX = tx
                            translationY = ty
                        }

                    if (!isVideo) {
                        AsyncImage(
                            model = file,
                            contentDescription = file.name,
                            modifier = mediaModifier,
                            contentScale = ContentScale.FillBounds,
                            alpha = 1f,
                            colorFilter = null
                        )
                    } else if (player != null) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).also { tv ->
                                    player.setVideoTextureView(tv)
                                }
                            },
                            update = { tv ->
                                player.setVideoTextureView(tv)
                            },
                            onRelease = { tv ->
                                player.clearVideoTextureView(tv)
                            },
                            modifier = mediaModifier
                        )
                    } else if (videoThumb != null) {
                        Image(
                            bitmap = videoThumb!!.asImageBitmap(),
                            contentDescription = file.nameWithoutExtension,
                            modifier = mediaModifier,
                            contentScale = ContentScale.FillBounds,
                            alpha = 1f,
                            colorFilter = null
                        )
                    }

                    // Dim ONLY outside the visible widget crop frame so media inside is 100% untouched.
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val holePath = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    rect = Rect(
                                        offset = Offset(frameLeft, frameTop),
                                        size = Size(frameW, frameH)
                                    ),
                                    cornerRadius = CornerRadius(cropCornerPx, cropCornerPx)
                                )
                            )
                        }
                        clipPath(holePath, clipOp = ClipOp.Difference) {
                            drawRect(Color.Black.copy(alpha = 0.65f))
                        }

                        // Subtle rule-of-thirds grid only while actively adjusting.
                        if (gridAlpha > 0.01f) {
                            val strokeW = 1.dp.toPx()
                            val gridColor = Color.White.copy(alpha = gridAlpha)
                            for (i in 1..2) {
                                val gx = frameLeft + frameW * (i / 3f)
                                val gy = frameTop + frameH * (i / 3f)
                                drawLine(
                                    color = gridColor,
                                    start = Offset(gx, frameTop),
                                    end = Offset(gx, frameTop + frameH),
                                    strokeWidth = strokeW
                                )
                                drawLine(
                                    color = gridColor,
                                    start = Offset(frameLeft, gy),
                                    end = Offset(frameLeft + frameW, gy),
                                    strokeWidth = strokeW
                                )
                            }
                        }

                        // Crisp minimal frame border marking the visible widget area.
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.9f),
                            topLeft = Offset(frameLeft, frameTop),
                            size = Size(frameW, frameH),
                            cornerRadius = CornerRadius(cropCornerPx, cropCornerPx),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }

            // Controls panel strictly outside the media canvas.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF141416))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Video playback controls (only shown for videos).
                if (isVideo && player != null) {
                    val safeDuration = durationMs.coerceAtLeast(1L)
                    val shownFraction = if (isScrubbing) {
                        scrubFraction
                    } else {
                        (currentPosMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (player.isPlaying) {
                                    player.pause()
                                    isPlaying = false
                                } else {
                                    player.play()
                                    isPlaying = true
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = stringResource(
                                    if (isPlaying) R.string.widget_crop_pause else R.string.widget_crop_play
                                ),
                                tint = Color.White
                            )
                        }
                        Text(
                            text = formatDuration(currentPosMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB8B8C0)
                        )
                        Slider(
                            value = shownFraction,
                            onValueChange = { fraction ->
                                isScrubbing = true
                                scrubFraction = fraction
                                currentPosMs = (fraction * safeDuration).toLong()
                            },
                            onValueChangeFinished = {
                                val targetMs = (scrubFraction * safeDuration).toLong()
                                player.seekTo(targetMs)
                                currentPosMs = targetMs
                                isScrubbing = false
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = Color(0xFF333338)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatDuration(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB8B8C0)
                        )
                        IconButton(
                            onClick = {
                                isMuted = !isMuted
                                player.volume = if (isMuted) 0f else 1f
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = stringResource(
                                    if (isMuted) R.string.widget_crop_unmute else R.string.widget_crop_mute
                                ),
                                tint = Color.White
                            )
                        }
                    }
                }

                // Precision zoom slider + gesture hint.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ZoomIn,
                        contentDescription = null,
                        tint = Color(0xFFB8B8C0),
                        modifier = Modifier.size(18.dp)
                    )
                    Slider(
                        value = workingCrop.zoom,
                        valueRange = PhotoFrameCropMath.MIN_ZOOM..PhotoFrameCropMath.MAX_ZOOM,
                        onValueChange = { nextZoom ->
                            val ratio = if (workingCrop.zoom > 0.001f) nextZoom / workingCrop.zoom else 1f
                            workingCrop = PhotoFrameCropMath.applyTransformGesture(
                                current = workingCrop,
                                mediaWidth = mediaDimensions?.first ?: 1,
                                mediaHeight = mediaDimensions?.second ?: 1,
                                frameWidth = safeAspect * 100f,
                                frameHeight = 100f,
                                zoomChange = ratio,
                                panX = 0f,
                                panY = 0f
                            )
                            gestureSeq++
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = Color(0xFF333338)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f×", workingCrop.zoom),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        modifier = Modifier.width(42.dp)
                    )
                }

                // Live miniature widget preview (non-glass, exact Photo Frame appearance).
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val previewWidth = if (safeAspect >= 1f) 76.dp else (76.dp * safeAspect).coerceAtLeast(44.dp)
                    CroppedMediaPreview(
                        file = file,
                        isVideo = isVideo,
                        videoPreview = videoThumb,
                        mediaDimensions = mediaDimensions,
                        crop = workingCrop,
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .width(previewWidth)
                            .aspectRatio(safeAspect)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.widget_live_preview),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.widget_crop_gestures_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA0A0A8)
                        )
                    }
                }

                // Cancel / Confirm actions.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassButton(
                        text = stringResource(R.string.action_cancel),
                        primary = false,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    GlassButton(
                        text = stringResource(R.string.widget_crop_confirm),
                        onClick = { onConfirm(workingCrop.copy(targetAspectRatio = safeAspect).normalized()) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

private fun formatAspectRatio(ratio: Float): String {
    val known = listOf(
        1f to "1:1",
        (4f / 3f) to "4:3",
        (3f / 4f) to "3:4",
        (16f / 9f) to "16:9",
        (9f / 16f) to "9:16",
        (3f / 2f) to "3:2",
        (2f / 3f) to "2:3"
    )
    val match = known.minByOrNull { abs(it.first - ratio) }
    return if (match != null && abs(match.first - ratio) < 0.08f) {
        match.second
    } else {
        String.format(Locale.US, "%.2f:1", ratio)
    }
}
