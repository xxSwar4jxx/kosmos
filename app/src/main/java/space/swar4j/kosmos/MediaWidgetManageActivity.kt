package space.swar4j.kosmos

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.media.MediaMetadataRetriever
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaWidgetManageActivity : ComponentActivity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private val prefs by lazy { getSharedPreferences("arka_media_widgets", MODE_PRIVATE) }
    private val dir by lazy { File(filesDir, "widget_media").apply { mkdirs() } }
    private val fpsOptions = listOf(8, 12, 16, 30)

    private var selectedFileState by mutableStateOf<File?>(null)
    private var selectedFpsState by mutableIntStateOf(12)
    private var cropState by mutableStateOf(PhotoFrameCrop())
    private var widgetAspectState by mutableFloatStateOf(PhotoFrameCropMath.DEFAULT_ASPECT_RATIO)
    private var showRemoveConfirm by mutableStateOf(false)
    private var showCropEditor by mutableStateOf(false)

    private val imagePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) handlePickedUri(uri, isVideo = false)
    }

    private val videoPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) handlePickedUri(uri, isVideo = true)
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ArkaLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        animateWidgetPress()
        refresh()
        val savedFps = prefs.getInt("fps_$widgetId", 12)
        selectedFpsState = if (savedFps in fpsOptions) savedFps else 12

        val themeMode = getSharedPreferences("arka_settings", MODE_PRIVATE)
            .getString("theme_mode", "default") ?: "default"
        val languageTag = ArkaLocaleManager.getEffectiveLanguage(this)

        setContent {
            ArkaLocaleProvider(languageTag) {
                KosmosTheme(themeMode = themeMode) {
                    val palette = LocalGlassPalette.current
                    DisposableEffect(palette.isDark) {
                        val style = if (palette.isDark) {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                        }
                        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                        onDispose {}
                    }
                    CompositionLocalProvider(
                        LocalIndication provides LiquidGlassPressIndication(if (palette.isDark) Color.White else palette.accent)
                    ) {
                        AmbientGlassBackdrop(activeTab = "Presets") {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .liquidGlass(
                                            shape = RoundedCornerShape(GlassRadii.Pill),
                                            tier = GlassTier.Thin,
                                            elevation = 8.dp
                                        )
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GlassIconButton(
                                        onClick = { finish() },
                                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = stringResource(R.string.action_back),
                                        size = 40.dp,
                                        iconSize = 20.dp,
                                        tier = GlassTier.Regular
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.widget_photo_frame),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.widget_photo_frame_sub),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textTertiary
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    val file = selectedFileState
                                    val isVideo = file?.extension?.equals("mp4", true) == true
                                    val currentCrop = cropState
                                    val widgetAspect = widgetAspectState
                                    var videoPreview by remember(file?.absolutePath, file?.lastModified()) {
                                        mutableStateOf<Bitmap?>(null)
                                    }
                                    var mediaDimensions by remember(file?.absolutePath, file?.lastModified()) {
                                        mutableStateOf<Pair<Int, Int>?>(null)
                                    }
                                    LaunchedEffect(file?.absolutePath, file?.lastModified(), isVideo) {
                                        if (file != null) {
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
                                            videoPreview = info.second
                                        } else {
                                            mediaDimensions = null
                                            videoPreview = null
                                        }
                                    }
                                    val previewSurfaceColor = if (palette.isDark) Color(0xFF141416) else Color(0xFFF2F2F4)
                                    val previewTagColor = if (palette.isDark) Color(0xFF262629) else Color(0xFFE2E2E6)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(GlassRadii.Hero))
                                            .background(previewSurfaceColor)
                                            .padding(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1.35f)
                                                .clip(RoundedCornerShape(GlassRadii.InnerMedia))
                                                .background(Color.Black),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (file != null && (!isVideo || videoPreview != null)) {
                                                val clampedAspect = widgetAspect.coerceIn(0.6f, 2.5f)
                                                CroppedMediaPreview(
                                                    file = file,
                                                    isVideo = isVideo,
                                                    videoPreview = videoPreview,
                                                    mediaDimensions = mediaDimensions,
                                                    crop = currentCrop,
                                                    cornerRadius = GlassRadii.InnerMedia,
                                                    modifier = if (clampedAspect >= 1.35f) {
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(clampedAspect)
                                                    } else {
                                                        Modifier
                                                            .fillMaxSize()
                                                            .padding(vertical = 2.dp)
                                                            .aspectRatio(clampedAspect, matchHeightConstraintsFirst = true)
                                                    }
                                                )
                                            } else if (file != null && isVideo) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PlayCircle,
                                                        contentDescription = null,
                                                        tint = palette.accent,
                                                        modifier = Modifier.size(48.dp)
                                                    )
                                                    Text(
                                                        text = file.nameWithoutExtension,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            } else {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Image(
                                                        painter = painterResource(R.drawable.arka_logo),
                                                        contentDescription = stringResource(R.string.app_name),
                                                        modifier = Modifier
                                                            .size(64.dp)
                                                            .clip(RoundedCornerShape(18.dp)),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.widget_no_media),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = Color(0xFFE5E5EA)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.widget_frame_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (file != null) {
                                                Text(
                                                    text = if (isVideo) {
                                                        stringResource(R.string.widget_looping_video_fps, selectedFpsState)
                                                    } else {
                                                        stringResource(R.string.label_photo)
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textPrimary,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(GlassRadii.Pill))
                                                        .background(previewTagColor)
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GlassButton(
                                            text = stringResource(R.string.widget_choose_photo),
                                            leadingIcon = Icons.Outlined.Image,
                                            primary = false,
                                            onClick = { imagePicker.launch(arrayOf("image/*")) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        GlassButton(
                                            text = stringResource(R.string.widget_choose_video),
                                            leadingIcon = Icons.Outlined.Videocam,
                                            primary = false,
                                            onClick = { videoPicker.launch(arrayOf("video/mp4")) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (file != null) {
                                        GlassButton(
                                            text = stringResource(R.string.widget_edit_crop),
                                            leadingIcon = Icons.Outlined.Crop,
                                            primary = false,
                                            onClick = { showCropEditor = true },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    GlassCard(
                                        shape = RoundedCornerShape(GlassRadii.Card),
                                        tier = GlassTier.Thin
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Speed,
                                                    contentDescription = null,
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.widget_fps_title),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = palette.textPrimary
                                                )
                                            }
                                            GlassSegmentedControl(
                                                options = fpsOptions.map { "$it FPS" },
                                                selectedOption = "$selectedFpsState FPS",
                                                onOptionSelected = { label ->
                                                    selectedFpsState = label.removeSuffix(" FPS").toIntOrNull() ?: 12
                                                }
                                            )
                                            Text(
                                                text = stringResource(R.string.widget_fps_hint),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textTertiary
                                            )
                                            GlassButton(
                                                text = stringResource(R.string.widget_save_fps),
                                                primary = false,
                                                height = 44.dp,
                                                modifier = Modifier.fillMaxWidth(),
                                                onClick = { saveFrameRate(showToast = true) }
                                            )
                                        }
                                    }

                                    if (selectedFileState != null) {
                                        GlassButton(
                                            text = stringResource(R.string.widget_remove_media),
                                            leadingIcon = Icons.Outlined.DeleteOutline,
                                            primary = false,
                                            danger = true,
                                            onClick = { showRemoveConfirm = true },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                GlassButton(
                                    text = stringResource(R.string.action_done),
                                    onClick = {
                                        saveFrameRate(showToast = false)
                                        finish()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp)
                                )
                            }

                            if (showRemoveConfirm && selectedFileState != null) {
                                val name = selectedFileState!!.name
                                GlassDialog(onDismissRequest = { showRemoveConfirm = false }) {
                                    Text(
                                        text = stringResource(R.string.widget_remove_media_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = palette.textPrimary,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = name.substringBeforeLast('.'),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(18.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GlassButton(
                                            text = stringResource(R.string.action_cancel),
                                            primary = false,
                                            onClick = { showRemoveConfirm = false },
                                            modifier = Modifier.weight(1f)
                                        )
                                        GlassButton(
                                            text = stringResource(R.string.action_remove),
                                            danger = true,
                                            onClick = {
                                                File(dir, name).delete()
                                                prefs.edit {
                                                    remove("media_$widgetId")
                                                    remove("video_$widgetId")
                                                    remove("images_$widgetId")
                                                }
                                                PhotoFrameCropStore.clearForWidget(this@MediaWidgetManageActivity, widgetId)
                                                showRemoveConfirm = false
                                                refresh()
                                                MediaWidgetProvider.refresh(this@MediaWidgetManageActivity)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            if (showCropEditor && selectedFileState != null) {
                                val editorFile = selectedFileState!!
                                PhotoFrameCropEditorDialog(
                                    file = editorFile,
                                    isVideo = editorFile.extension.equals("mp4", true),
                                    initialCrop = cropState,
                                    targetAspectRatio = widgetAspectState,
                                    onDismiss = { showCropEditor = false },
                                    onConfirm = { updatedCrop ->
                                        saveCrop(updatedCrop)
                                        showCropEditor = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun animateWidgetPress() {
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val manager = AppWidgetManager.getInstance(this)
        val pressed = android.widget.RemoteViews(packageName, R.layout.widget_media).apply {
            setFloat(R.id.widget_media_root, "setScaleX", 0.96f)
            setFloat(R.id.widget_media_root, "setScaleY", 0.96f)
            setFloat(R.id.widget_media_root, "setAlpha", 1f)
            setFloat(R.id.widget_media_container, "setAlpha", 1f)
            setFloat(R.id.widget_media_image, "setAlpha", 1f)
            setInt(R.id.widget_media_image, "setImageAlpha", 255)
            setFloat(R.id.widget_media_placeholder, "setAlpha", 1f)
        }
        manager.partiallyUpdateAppWidget(widgetId, pressed)
        android.os.Handler(mainLooper).postDelayed({
            MediaWidgetProvider.refresh(this)
        }, 150L)
    }

    private fun selectedFileName(): String? {
        val current = prefs.getString("media_$widgetId", null)
            ?: prefs.getString("video_$widgetId", null)
            ?: prefs.getStringSet("images_$widgetId", emptySet()).orEmpty().sorted().firstOrNull()
        return current?.takeIf { File(dir, it).isFile }
    }

    private fun refresh() {
        selectedFileState = selectedFileName()?.let { File(dir, it) }
        widgetAspectState = PhotoFrameCropStore.getWidgetAspectRatio(this, widgetId = widgetId)
        cropState = PhotoFrameCropStore.loadForWidget(this, widgetId)
    }

    private fun saveCrop(crop: PhotoFrameCrop) {
        val mediaKey = selectedFileState?.let { PhotoFrameCropStore.computeMediaKey(it) }
        PhotoFrameCropStore.saveForWidget(this, widgetId, crop, mediaKey)
        cropState = crop.normalized()
        MediaWidgetProvider.refresh(this)
        if (selectedFileState?.extension?.equals("mp4", true) == true) {
            ContextCompat.startForegroundService(
                this,
                Intent(this, MediaWidgetPlaybackService::class.java)
            )
        }
        Toast.makeText(this, getString(R.string.widget_crop_saved), Toast.LENGTH_SHORT).show()
    }

    private fun saveFrameRate(showToast: Boolean = true) {
        val fps = selectedFpsState.coerceIn(8, 30)
        prefs.edit { putInt("fps_$widgetId", fps) }

        val selected = selectedFileName()
        if (selected?.endsWith(".mp4", true) == true) {
            ContextCompat.startForegroundService(
                this,
                Intent(this, MediaWidgetPlaybackService::class.java)
            )
        }
        if (showToast) {
            Toast.makeText(this, getString(R.string.widget_fps_toast, fps), Toast.LENGTH_SHORT).show()
        }
    }

    private fun handlePickedUri(uri: android.net.Uri, isVideo: Boolean) {
        try {
            val mime = contentResolver.getType(uri).orEmpty()
            val extension = if (isVideo) "mp4" else when (mime) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                "image/gif" -> "gif"
                else -> "jpg"
            }
            val target = File(dir, "widget_${widgetId}_${System.nanoTime()}.$extension")
            contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException(getString(R.string.widget_media_open_failed))

            if (isVideo && target.length() > 10L * 1024L * 1024L) {
                target.delete()
                throw IllegalArgumentException(getString(R.string.widget_video_too_large))
            }

            val oldNames = buildSet {
                prefs.getString("media_$widgetId", null)?.let(::add)
                prefs.getString("video_$widgetId", null)?.let(::add)
                prefs.getStringSet("images_$widgetId", emptySet()).orEmpty().forEach(::add)
            }
            oldNames.forEach { if (it != target.name) File(dir, it).delete() }

            prefs.edit {
                putString("media_$widgetId", target.name)
                remove("images_$widgetId")
                if (isVideo) putString("video_$widgetId", target.name)
                else remove("video_$widgetId")
            }

            val aspect = PhotoFrameCropStore.getWidgetAspectRatio(this, widgetId = widgetId)
            val mediaKey = PhotoFrameCropStore.computeMediaKey(target)
            PhotoFrameCropStore.onMediaSelected(this, widgetId, mediaKey, aspect)

            refresh()
            MediaWidgetProvider.refresh(this)
            if (isVideo) {
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, MediaWidgetPlaybackService::class.java)
                )
            }
        } catch (error: Exception) {
            Toast.makeText(
                this,
                error.message ?: getString(R.string.widget_media_load_failed),
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
