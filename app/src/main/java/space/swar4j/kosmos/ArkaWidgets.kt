package space.swar4j.kosmos

import android.app.Activity
import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.os.IBinder
import android.view.View
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Wallpaper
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PresetsWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_APPLY_PRESET) return
        val fileName = intent.getStringExtra(EXTRA_PRESET_FILE) ?: return
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val tileIndex = intent.getIntExtra(EXTRA_PRESET_INDEX, -1)
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && tileIndex >= 0) {
            val manager = AppWidgetManager.getInstance(context)
            val tileIds = intArrayOf(R.id.widget_preset_1, R.id.widget_preset_2, R.id.widget_preset_3, R.id.widget_preset_4,
                R.id.widget_preset_5, R.id.widget_preset_6, R.id.widget_preset_7, R.id.widget_preset_8)
            tileIds.getOrNull(tileIndex)?.let { tileId ->
                val imageIds = intArrayOf(
                    R.id.widget_preset_image_1, R.id.widget_preset_image_2,
                    R.id.widget_preset_image_3, R.id.widget_preset_image_4,
                    R.id.widget_preset_image_5, R.id.widget_preset_image_6,
                    R.id.widget_preset_image_7, R.id.widget_preset_image_8
                )
                val labelIds = intArrayOf(
                    R.id.widget_preset_label_1, R.id.widget_preset_label_2,
                    R.id.widget_preset_label_3, R.id.widget_preset_label_4,
                    R.id.widget_preset_label_5, R.id.widget_preset_label_6,
                    R.id.widget_preset_label_7, R.id.widget_preset_label_8
                )
                val pressed = RemoteViews(context.packageName, R.layout.widget_presets).apply {
                    setFloat(tileId, "setScaleX", 0.95f)
                    setFloat(tileId, "setScaleY", 0.95f)
                    setFloat(tileId, "setAlpha", 0.78f)
                    imageIds.getOrNull(tileIndex)?.let { setInt(it, "setColorFilter", 0xFF888888.toInt()) }
                    labelIds.getOrNull(tileIndex)?.let { setTextColor(it, 0xFFB0B0B0.toInt()) }
                }
                manager.partiallyUpdateAppWidget(widgetId, pressed)
                Handler(context.mainLooper).postDelayed({
                    update(context, manager, widgetId)
                }, 150L)
            }
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val file = File(File(context.filesDir, "wallpapers"), fileName)
                if (file.extension.lowercase() in setOf("gif", "mp4")) {
                    LiveWallpaperLauncher(context).launch(file)
                } else {
                    StaticWallpaperApplier(context).apply(file, WallpaperDestination.HOME)
                    withContext(Dispatchers.Main) {
                        val localized = ArkaLocaleManager.wrapContext(context)
                        android.widget.Toast.makeText(localized, localized.getString(R.string.msg_wallpaper_applied), android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    val localized = ArkaLocaleManager.wrapContext(context)
                    android.widget.Toast.makeText(localized, localized.getString(R.string.widget_apply_preset_failed), android.widget.Toast.LENGTH_SHORT).show()
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
    }

    companion object {
        const val ACTION_APPLY_PRESET = "space.swar4j.kosmos.APPLY_PRESET_WIDGET"
        const val EXTRA_PRESET_FILE = "preset_file"
        const val EXTRA_PRESET_INDEX = "preset_index"

        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val directory = File(context.filesDir, "wallpapers")
            val saved = context.getSharedPreferences("wallpaper_metadata", Context.MODE_PRIVATE)
                .getStringSet("user_presets", emptySet()).orEmpty()
            val presets = directory.listFiles().orEmpty().filter {
                it.isFile && it.name in saved
            }.sortedBy { it.name }.take(8)

            val theme = context.getSharedPreferences("arka_settings", Context.MODE_PRIVATE)
                .getString("theme_mode", "default") ?: "default"
            val textColor = when (theme) {
                "light" -> 0xFF18352B.toInt()
                "forest" -> 0xFFE7F5E9.toInt()
                "dark" -> 0xFFFFE9C7.toInt()
                else -> 0xFFF0F8F3.toInt()
            }
            val views = RemoteViews(context.packageName, R.layout.widget_presets)
            views.setTextColor(R.id.widget_preset_title, textColor)
            views.setTextColor(R.id.widget_preset_empty, textColor)
            val tileIds = intArrayOf(
                R.id.widget_preset_1, R.id.widget_preset_2, R.id.widget_preset_3, R.id.widget_preset_4,
                R.id.widget_preset_5, R.id.widget_preset_6, R.id.widget_preset_7, R.id.widget_preset_8
            )
            val imageIds = intArrayOf(
                R.id.widget_preset_image_1, R.id.widget_preset_image_2,
                R.id.widget_preset_image_3, R.id.widget_preset_image_4,
                R.id.widget_preset_image_5, R.id.widget_preset_image_6,
                R.id.widget_preset_image_7, R.id.widget_preset_image_8
            )
            val labelIds = intArrayOf(
                R.id.widget_preset_label_1, R.id.widget_preset_label_2,
                R.id.widget_preset_label_3, R.id.widget_preset_label_4,
                R.id.widget_preset_label_5, R.id.widget_preset_label_6,
                R.id.widget_preset_label_7, R.id.widget_preset_label_8
            )
            tileIds.forEachIndexed { index, tileId ->
                val file = presets.getOrNull(index)
                if (file == null) {
                    views.setViewVisibility(tileId, View.GONE)
                } else {
                    val savedName = file.nameWithoutExtension
                        .replace(Regex("[ _]?[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}.*$"), "")
                        .removePrefix("preset_").replace('_', ' ').trim()
                        .ifBlank { "Preset ${index + 1}" }
                    views.setTextViewText(labelIds[index], savedName)
                    views.setTextColor(labelIds[index], textColor)
                    createPresetBlurredPreview(file)?.let { bitmap ->
                        views.setImageViewBitmap(imageIds[index], bitmap)
                        views.setViewVisibility(imageIds[index], View.VISIBLE)
                        bitmap.recycle()
                    } ?: views.setViewVisibility(imageIds[index], View.GONE)
                    views.setViewVisibility(tileId, View.VISIBLE)
                    val apply = Intent(context, PresetsWidgetProvider::class.java)
                        .setAction(ACTION_APPLY_PRESET)
                        .putExtra(EXTRA_PRESET_FILE, file.name)
                        .putExtra(EXTRA_PRESET_INDEX, index)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    val click = PendingIntent.getBroadcast(
                        context, id * 10 + index, apply,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(tileId, click)
                }
            }
            views.setViewVisibility(
                R.id.widget_preset_empty,
                if (presets.isEmpty()) View.VISIBLE else View.GONE
            )
            manager.updateAppWidget(id, views)
        }

        private fun createPresetBlurredPreview(file: File): Bitmap? {
            val source = runCatching {
                if (file.extension.lowercase() in setOf("mp4", "gif")) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(file.absolutePath)
                        retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } finally {
                        retriever.release()
                    }
                } else {
                    // Keep enough source detail for a soft background instead of
                    // turning the preview into a visibly pixelated mosaic.
                    val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeFile(file.absolutePath, options)
                }
            }.getOrNull() ?: return null
            return try {
                // Downsample only moderately, then upscale. This gives the tile a
                // gentle background softness while retaining recognizable detail.
                val soft = Bitmap.createScaledBitmap(source, 240, 170, true)
                try {
                    Bitmap.createScaledBitmap(soft, 420, 300, true)
                } finally {
                    if (soft !== source) soft.recycle()
                }
            } finally {
                source.recycle()
            }
        }

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, PresetsWidgetProvider::class.java))
                .forEach { update(context, manager, it) }
        }
    }
}

class MediaWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, manager, appWidgetId, newOptions)
        update(context, manager, appWidgetId)
    }

    companion object {
        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences("arka_media_widgets", Context.MODE_PRIVATE)
            val directory = File(context.filesDir, "widget_media")
            // New frames store exactly one selected file in media_$id. Older installs
            // are migrated visually by falling back to their first saved image.
            val selectedName = prefs.getString("video_$id", null)
                ?: prefs.getString("media_$id", null)
                ?: prefs.getStringSet("images_$id", emptySet()).orEmpty().sorted().firstOrNull()
            val selectedFile = selectedName?.let { File(directory, it) }?.takeIf { it.isFile }
            val views = RemoteViews(context.packageName, R.layout.widget_media)

            val settingsIntent = Intent(context, MediaWidgetManageActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .setData(Uri.parse("arka://photo-frame/$id"))
            val openSettings = PendingIntent.getActivity(
                context, id, settingsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setFloat(R.id.widget_media_root, "setScaleX", 1f)
            views.setFloat(R.id.widget_media_root, "setScaleY", 1f)
            views.setFloat(R.id.widget_media_root, "setAlpha", 1f)
            views.setFloat(R.id.widget_media_container, "setAlpha", 1f)
            views.setFloat(R.id.widget_media_image, "setAlpha", 1f)
            views.setInt(R.id.widget_media_image, "setImageAlpha", 255)
            views.setFloat(R.id.widget_media_placeholder, "setAlpha", 1f)

            views.setOnClickPendingIntent(R.id.widget_media_root, openSettings)
            views.setOnClickPendingIntent(R.id.widget_media_container, openSettings)
            views.setOnClickPendingIntent(R.id.widget_media_image, openSettings)
            views.setOnClickPendingIntent(R.id.widget_media_placeholder, openSettings)

            if (selectedFile == null) {
                views.setViewVisibility(R.id.widget_media_image, View.GONE)
                views.setViewVisibility(R.id.widget_media_placeholder, View.VISIBLE)
            } else {
                val targetAspect = PhotoFrameCropStore.getWidgetAspectRatio(context, manager, id)
                val crop = PhotoFrameCropStore.loadForWidget(context, id)
                views.setViewVisibility(R.id.widget_media_placeholder, View.GONE)
                views.setViewVisibility(R.id.widget_media_image, View.VISIBLE)
                if (selectedFile.extension.equals("mp4", true)) {
                    runCatching {
                        val retriever = MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(selectedFile.absolutePath)
                            retriever.getFrameAtTime(0)?.let { frame ->
                                val display = PhotoFrameCropStore.cropFrameBitmap(
                                    source = frame,
                                    targetAspectRatio = targetAspect,
                                    crop = crop,
                                    maxOutputDimension = PhotoFrameCropStore.MAX_VIDEO_OUTPUT_PX
                                )
                                views.setImageViewBitmap(R.id.widget_media_image, display)
                                if (display !== frame) {
                                    frame.recycle()
                                }
                            }
                        } finally {
                            runCatching { retriever.release() }
                        }
                    }
                } else {
                    PhotoFrameCropStore.decodeCroppedPhoto(
                        file = selectedFile,
                        targetAspectRatio = targetAspect,
                        crop = crop,
                        maxOutputDimension = PhotoFrameCropStore.MAX_STATIC_OUTPUT_PX
                    )?.let { display ->
                        views.setImageViewBitmap(R.id.widget_media_image, display)
                    }
                }
            }
            manager.updateAppWidget(id, views)
        }

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, MediaWidgetProvider::class.java))
                .forEach { update(context, manager, it) }
        }
    }
}
class MediaWidgetActionsActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ArkaLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val prefs = getSharedPreferences("arka_media_widgets", MODE_PRIVATE)
        val name = prefs.getString("media_$id", null)
        val file = name?.let { File(File(filesDir, "widget_media"), it) }
        val exists = file?.isFile == true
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
                            GlassBottomSheet(onDismissRequest = { finish() }) {
                                Text(
                                    text = stringResource(R.string.widget_photo_frame),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (exists) file!!.nameWithoutExtension else stringResource(R.string.widget_no_media_yet),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(16.dp))
                                val actions = listOf(
                                    Triple(stringResource(R.string.widget_open_gallery), Icons.Outlined.PhotoLibrary) {
                                        if (exists) {
                                            startActivity(
                                                Intent(this@MediaWidgetActionsActivity, MediaWidgetViewerActivity::class.java)
                                                    .putExtra(MediaWidgetViewerActivity.EXTRA_FILE, file!!.absolutePath)
                                            )
                                        } else {
                                            android.widget.Toast.makeText(
                                                this@MediaWidgetActionsActivity,
                                                getString(R.string.widget_choose_first),
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        finish()
                                    },
                                    Triple(stringResource(R.string.widget_set_as_wallpaper), Icons.Outlined.Wallpaper) {
                                        if (exists) {
                                            applyWidgetWallpaper(file!!)
                                        } else {
                                            android.widget.Toast.makeText(
                                                this@MediaWidgetActionsActivity,
                                                getString(R.string.widget_choose_first),
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        finish()
                                    },
                                    Triple(stringResource(R.string.action_settings), Icons.Outlined.Settings) {
                                        startActivity(
                                            Intent(this@MediaWidgetActionsActivity, MediaWidgetConfigureActivity::class.java)
                                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                                        )
                                        finish()
                                    }
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    actions.forEach { (label, icon, onAction) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .liquidGlass(
                                                    shape = RoundedCornerShape(GlassRadii.Control),
                                                    tier = GlassTier.Regular,
                                                    elevation = 2.dp
                                                )
                                                .clickable(onClick = onAction)
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.accent.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                                            }
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.textPrimary
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                GlassButton(
                                    text = stringResource(R.string.action_close),
                                    primary = false,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { finish() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun applyWidgetWallpaper(source: File) {
        CoroutineScope(Dispatchers.Main).launch {
            runCatching {
                val directory = File(filesDir, "wallpapers").apply { mkdirs() }
                val target = File(directory, "widget_wallpaper_${source.name}")
                withContext(Dispatchers.IO) { source.copyTo(target, overwrite = true) }
                if (target.extension.lowercase() in setOf("gif", "mp4")) {
                    LiveWallpaperLauncher(this@MediaWidgetActionsActivity).launch(target)
                } else {
                    StaticWallpaperApplier(this@MediaWidgetActionsActivity)
                        .apply(target, WallpaperDestination.HOME)
                }
            }.onSuccess {
                android.widget.Toast.makeText(this@MediaWidgetActionsActivity, getString(R.string.msg_wallpaper_applied), android.widget.Toast.LENGTH_SHORT).show()
            }.onFailure {
                android.widget.Toast.makeText(this@MediaWidgetActionsActivity, it.message ?: getString(R.string.msg_wallpaper_apply_failed), android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
}

class MediaWidgetConfigureActivity : ComponentActivity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private val fpsOptions = listOf(8, 12, 16, 24, 30)
    private var selectedFpsState by mutableIntStateOf(12)
    private var currentFileState by mutableStateOf<File?>(null)
    private var cropState by mutableStateOf(PhotoFrameCrop())
    private var widgetAspectState by mutableFloatStateOf(PhotoFrameCropMath.DEFAULT_ASPECT_RATIO)
    private var showCropEditor by mutableStateOf(false)

    private val mediaPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) handlePickedMedia(uri)
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ArkaLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(RESULT_CANCELED)
        val prefs = getSharedPreferences("arka_media_widgets", MODE_PRIVATE)
        val savedFps = prefs.getInt("fps_$widgetId", 12)
        selectedFpsState = if (savedFps in fpsOptions) savedFps else 12
        refreshCurrentFile()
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
                                            text = stringResource(R.string.widget_photo_frame_settings),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.widget_configure_sub),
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
                                    val file = currentFileState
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
                                        Text(
                                            text = stringResource(R.string.widget_configure_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }

                                    GlassButton(
                                        text = stringResource(R.string.widget_choose_media),
                                        leadingIcon = Icons.Outlined.PhotoLibrary,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { mediaPicker.launch(arrayOf("image/*", "video/mp4")) }
                                    )

                                    if (file != null) {
                                        GlassButton(
                                            text = stringResource(R.string.widget_edit_crop),
                                            leadingIcon = Icons.Outlined.Crop,
                                            primary = false,
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = { showCropEditor = true }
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
                                                options = fpsOptions.map { "$it" },
                                                selectedOption = "$selectedFpsState",
                                                onOptionSelected = { selectedFpsState = it.toIntOrNull() ?: 12 }
                                            )
                                            Text(
                                                text = stringResource(R.string.widget_fps_hint_value, selectedFpsState),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textTertiary
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GlassButton(
                                        text = stringResource(R.string.widget_save_settings),
                                        primary = false,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            saveSettings()
                                            android.widget.Toast.makeText(
                                                this@MediaWidgetConfigureActivity,
                                                getString(R.string.widget_settings_saved),
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                    GlassButton(
                                        text = stringResource(R.string.action_done),
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            saveSettings()
                                            finish()
                                        }
                                    )
                                }
                            }

                            if (showCropEditor && currentFileState != null) {
                                val editorFile = currentFileState!!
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

    private fun refreshCurrentFile() {
        val currentName = getSharedPreferences("arka_media_widgets", MODE_PRIVATE).getString("media_$widgetId", null)
        currentFileState = currentName?.let { File(File(filesDir, "widget_media"), it) }?.takeIf { it.isFile }
        widgetAspectState = PhotoFrameCropStore.getWidgetAspectRatio(this, widgetId = widgetId)
        cropState = PhotoFrameCropStore.loadForWidget(this, widgetId)
    }

    private fun saveCrop(crop: PhotoFrameCrop) {
        val mediaKey = currentFileState?.let { PhotoFrameCropStore.computeMediaKey(it) }
        PhotoFrameCropStore.saveForWidget(this, widgetId, crop, mediaKey)
        cropState = crop.normalized()
        MediaWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId)
        if (currentFileState?.extension?.equals("mp4", true) == true) {
            ContextCompat.startForegroundService(
                this,
                Intent(this, MediaWidgetPlaybackService::class.java)
            )
        }
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        android.widget.Toast.makeText(
            this,
            getString(R.string.widget_crop_saved),
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }

    private fun saveSettings() {
        val fps = selectedFpsState.coerceIn(8, 30)
        getSharedPreferences("arka_media_widgets", MODE_PRIVATE).edit {
            putInt("fps_$widgetId", fps)
        }
        MediaWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId)
        val currentName = getSharedPreferences("arka_media_widgets", MODE_PRIVATE).getString("media_$widgetId", null)
        if (currentName?.endsWith(".mp4", true) == true) {
            ContextCompat.startForegroundService(
                this,
                Intent(this, MediaWidgetPlaybackService::class.java)
            )
        }
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
    }

    private fun handlePickedMedia(uri: Uri) {
        val mime = contentResolver.getType(uri)
        val extension = when (mime) {
            "video/mp4" -> "mp4"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "jpg"
        }
        val directory = File(filesDir, "widget_media").apply { mkdirs() }
        val target = File(directory, "widget_$widgetId.$extension")
        try {
            contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (extension == "mp4" && total > 10L * 1024L * 1024L) {
                            throw IllegalArgumentException(getString(R.string.widget_video_too_large))
                        }
                        output.write(buffer, 0, count)
                    }
                }
            } ?: throw IllegalStateException(getString(R.string.widget_media_open_failed))
            val fps = selectedFpsState.coerceIn(8, 30)
            getSharedPreferences("arka_media_widgets", MODE_PRIVATE).edit {
                putString("media_$widgetId", target.name)
                remove("images_$widgetId")
                if (extension == "mp4") putString("video_$widgetId", target.name)
                else remove("video_$widgetId")
                putInt("fps_$widgetId", fps)
            }
            val aspect = PhotoFrameCropStore.getWidgetAspectRatio(this, widgetId = widgetId)
            val mediaKey = PhotoFrameCropStore.computeMediaKey(target)
            PhotoFrameCropStore.onMediaSelected(this, widgetId, mediaKey, aspect)
            refreshCurrentFile()
            MediaWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId)
            if (extension == "mp4") {
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, MediaWidgetPlaybackService::class.java)
                )
            }
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        } catch (error: Exception) {
            target.delete()
            android.widget.Toast.makeText(
                this,
                error.message ?: getString(R.string.widget_media_load_failed),
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }
}

class MediaWidgetViewerActivity : ComponentActivity() {
    private var player: ExoPlayer? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ArkaLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        val file = intent.getStringExtra(EXTRA_FILE)?.let(::File) ?: run { finish(); return }
        if (!file.isFile) { finish(); return }
        val isVideo = file.extension.equals("mp4", true)
        if (isVideo) {
            player = ExoPlayer.Builder(this).build().also {
                it.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                it.prepare()
                it.playWhenReady = true
            }
        }
        val themeMode = getSharedPreferences("arka_settings", MODE_PRIVATE)
            .getString("theme_mode", "default") ?: "default"
        val languageTag = ArkaLocaleManager.getEffectiveLanguage(this)

        setContent {
            ArkaLocaleProvider(languageTag) {
                KosmosTheme(themeMode = if (themeMode == "light") "dark" else themeMode) {
                    val palette = LocalGlassPalette.current
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                    ) {
                        if (isVideo && player != null) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply { this.player = this@MediaWidgetViewerActivity.player }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = file,
                                contentDescription = file.nameWithoutExtension,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .liquidGlass(
                                    shape = RoundedCornerShape(GlassRadii.Pill),
                                    tier = GlassTier.Chrome,
                                    elevation = 10.dp
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassIconButton(
                                onClick = { finish() },
                                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                size = 38.dp,
                                iconSize = 19.dp,
                                tier = GlassTier.Thin
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = file.nameWithoutExtension,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            GlassBadge(
                                text = stringResource(if (isVideo) R.string.label_video else R.string.label_photo),
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        player?.pause()
        super.onStop()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object { const val EXTRA_FILE = "arka_widget_file" }
}


class MediaWidgetPlaybackService : Service() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ArkaLocaleManager.wrapContext(newBase))
    }

    private lateinit var worker: HandlerThread
    private lateinit var handler: Handler
    private val retrievers = mutableMapOf<Int, MediaMetadataRetriever>()
    private val retrieverKeys = mutableMapOf<Int, String>()
    private val lastFrameAt = mutableMapOf<Int, Long>()
    private val startedAt = SystemClock.elapsedRealtime()
    private val tick = object : Runnable {
        override fun run() {
            val manager = AppWidgetManager.getInstance(this@MediaWidgetPlaybackService)
            val ids = manager.getAppWidgetIds(ComponentName(this@MediaWidgetPlaybackService, MediaWidgetProvider::class.java))
            val prefs = getSharedPreferences("arka_media_widgets", MODE_PRIVATE)
            if (ids.isEmpty()) { stopSelf(); return }
            val now = SystemClock.elapsedRealtime()
            var hasVideo = false
            ids.forEach { id ->
                val name = prefs.getString("video_$id", null)
                    ?: prefs.getString("media_$id", null) ?: return@forEach
                val file = File(File(filesDir, "widget_media"), name)
                if (!file.isFile || !file.extension.equals("mp4", true)) return@forEach
                hasVideo = true
                val fps = prefs.getInt("fps_$id", 12).coerceIn(8, 30)
                val interval = 1000L / fps
                if (now - (lastFrameAt[id] ?: 0L) < interval) return@forEach
                lastFrameAt[id] = now
                val sourceKey = "${file.absolutePath}:${file.lastModified()}"
                if (retrieverKeys[id] != sourceKey) {
                    retrievers.remove(id)?.let { runCatching { it.release() } }
                    retrieverKeys[id] = sourceKey
                }
                val retriever = retrievers.getOrPut(id) {
                    MediaMetadataRetriever().apply { setDataSource(file.absolutePath) }
                }
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1000L
                val timestampUs = (((now - startedAt).coerceAtLeast(0L) % duration.coerceAtLeast(1L)) * 1000L)
                val bitmap = runCatching { retriever.getFrameAtTime(timestampUs, MediaMetadataRetriever.OPTION_CLOSEST) }.getOrNull()
                if (bitmap != null) {
                    val targetAspect = PhotoFrameCropStore.getWidgetAspectRatio(this@MediaWidgetPlaybackService, manager, id)
                    val crop = PhotoFrameCropStore.loadForWidget(this@MediaWidgetPlaybackService, id)
                    val output = PhotoFrameCropStore.cropFrameBitmap(
                        source = bitmap,
                        targetAspectRatio = targetAspect,
                        crop = crop,
                        maxOutputDimension = PhotoFrameCropStore.MAX_VIDEO_OUTPUT_PX
                    )
                    val views = RemoteViews(packageName, R.layout.widget_media)
                    views.setFloat(R.id.widget_media_root, "setScaleX", 1f)
                    views.setFloat(R.id.widget_media_root, "setScaleY", 1f)
                    views.setFloat(R.id.widget_media_root, "setAlpha", 1f)
                    views.setFloat(R.id.widget_media_container, "setAlpha", 1f)
                    views.setFloat(R.id.widget_media_image, "setAlpha", 1f)
                    views.setInt(R.id.widget_media_image, "setImageAlpha", 255)
                    views.setFloat(R.id.widget_media_placeholder, "setAlpha", 1f)
                    views.setImageViewBitmap(R.id.widget_media_image, output)
                    views.setViewVisibility(R.id.widget_media_image, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_media_placeholder, View.GONE)
                    val actions = PendingIntent.getActivity(this@MediaWidgetPlaybackService, id,
                        Intent(this@MediaWidgetPlaybackService, MediaWidgetManageActivity::class.java)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    views.setOnClickPendingIntent(R.id.widget_media_root, actions)
                    views.setOnClickPendingIntent(R.id.widget_media_container, actions)
                    views.setOnClickPendingIntent(R.id.widget_media_image, actions)
                    views.setOnClickPendingIntent(R.id.widget_media_placeholder, actions)
                    manager.updateAppWidget(id, views)
                    if (output !== bitmap) output.recycle()
                    bitmap.recycle()
                }
            }
            if (!hasVideo) { stopSelf(); return }
            handler.postDelayed(this, 33L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val localized = ArkaLocaleManager.wrapContext(this)
        worker = HandlerThread("ArkaWidgetFrames").apply { start() }
        handler = Handler(worker.looper)
        val channelId = "arka_widget_playback"
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, localized.getString(R.string.notif_widget_channel), NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val stop = PendingIntent.getService(this, 9001,
            Intent(this, MediaWidgetPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (android.os.Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId)
            else Notification.Builder(this)
        startForeground(9001, builder.setContentTitle(localized.getString(R.string.notif_widget_title))
            .setContentText(localized.getString(R.string.notif_widget_text))
            .setSmallIcon(android.R.drawable.ic_media_play)
            .addAction(Notification.Action.Builder(null, localized.getString(R.string.notif_stop), stop).build())
            .setOngoing(true).build())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            handler.removeCallbacks(tick)
            retrievers.values.forEach { runCatching { it.release() } }
            retrievers.clear()
            retrieverKeys.clear()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        retrievers.values.forEach { runCatching { it.release() } }
        retrievers.clear()
        retrieverKeys.clear()
        if (::worker.isInitialized) worker.quitSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object { const val ACTION_STOP = "space.swar4j.kosmos.STOP_WIDGET_VIDEO" }
}
