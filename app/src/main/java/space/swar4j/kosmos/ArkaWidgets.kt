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
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.os.IBinder
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RemoteViews
import android.widget.TextView
import android.widget.Spinner
import android.widget.ArrayAdapter
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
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
                        android.widget.Toast.makeText(context, "Wallpaper applied", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    android.widget.Toast.makeText(context, "Couldn't apply this preset", android.widget.Toast.LENGTH_SHORT).show()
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
            views.setOnClickPendingIntent(R.id.widget_media_root, openSettings)
            views.setOnClickPendingIntent(R.id.widget_media_image, openSettings)
            views.setOnClickPendingIntent(R.id.widget_media_placeholder, openSettings)

            if (selectedFile == null) {
                views.setViewVisibility(R.id.widget_media_image, View.GONE)
                views.setViewVisibility(R.id.widget_media_placeholder, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_media_placeholder, View.GONE)
                views.setViewVisibility(R.id.widget_media_image, View.VISIBLE)
                if (selectedFile.extension.equals("mp4", true)) {
                    runCatching {
                        val retriever = MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(selectedFile.absolutePath)
                            retriever.getFrameAtTime(0)?.let { frame ->
                                val scale = minOf(1f, 480f / maxOf(frame.width, frame.height))
                                val display = if (scale < 1f) Bitmap.createScaledBitmap(
                                    frame,
                                    (frame.width * scale).toInt().coerceAtLeast(1),
                                    (frame.height * scale).toInt().coerceAtLeast(1),
                                    true
                                ).also { frame.recycle() } else frame
                                views.setImageViewBitmap(R.id.widget_media_image, display)
                            }
                        } finally {
                            runCatching { retriever.release() }
                        }
                    }
                } else {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(selectedFile.absolutePath, bounds)
                    if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                        var sampleSize = 1
                        while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > 480) {
                            sampleSize *= 2
                        }
                        val decoded = BitmapFactory.decodeFile(
                            selectedFile.absolutePath,
                            BitmapFactory.Options().apply { inSampleSize = sampleSize }
                        )
                        if (decoded != null) {
                            val scale = minOf(1f, 480f / maxOf(decoded.width, decoded.height))
                            val display = if (scale < 1f) Bitmap.createScaledBitmap(
                                decoded,
                                (decoded.width * scale).toInt().coerceAtLeast(1),
                                (decoded.height * scale).toInt().coerceAtLeast(1),
                                true
                            ).also { decoded.recycle() } else decoded
                            views.setImageViewBitmap(R.id.widget_media_image, display)
                        }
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
class MediaWidgetActionsActivity : Activity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val prefs = getSharedPreferences("arka_media_widgets", MODE_PRIVATE)
        val name = prefs.getString("media_$id", null)
        val file = name?.let { File(File(filesDir, "widget_media"), it) }
        val exists = file?.isFile == true
        val options = if (exists) arrayOf("Open Gallery", "Set as wallpaper", "Settings")
            else arrayOf("Open Gallery", "Set as wallpaper", "Settings")
        android.app.AlertDialog.Builder(this)
            .setTitle("Photo frame")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> if (exists) {
                        startActivity(Intent(this, MediaWidgetViewerActivity::class.java)
                            .putExtra(MediaWidgetViewerActivity.EXTRA_FILE, file!!.absolutePath))
                    } else android.widget.Toast.makeText(this, "Choose a photo or video in Settings first", android.widget.Toast.LENGTH_SHORT).show()
                    1 -> if (exists) applyWidgetWallpaper(file!!) else
                        android.widget.Toast.makeText(this, "Choose a photo or video in Settings first", android.widget.Toast.LENGTH_SHORT).show()
                    2 -> startActivity(Intent(this, MediaWidgetConfigureActivity::class.java)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                }
                finish()
            }
            .setOnCancelListener { finish() }
            .show()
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
                android.widget.Toast.makeText(this@MediaWidgetActionsActivity, "Wallpaper applied", android.widget.Toast.LENGTH_SHORT).show()
            }.onFailure {
                android.widget.Toast.makeText(this@MediaWidgetActionsActivity, it.message ?: "Couldn't apply wallpaper", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
}

class MediaWidgetConfigureActivity : Activity() {
    private lateinit var fpsPicker: Spinner
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(RESULT_CANCELED)
        val prefs = getSharedPreferences("arka_media_widgets", MODE_PRIVATE)
        val theme = getSharedPreferences("arka_settings", MODE_PRIVATE).getString("theme_mode", "default") ?: "default"
        val (background, surface, foreground, accent) = when (theme) {
            "light" -> intArrayOf(0xFFF7F7F7.toInt(), 0xFFFFFFFF.toInt(), 0xFF202124.toInt(), 0xFF3867D6.toInt())
            "forest" -> intArrayOf(0xFF07140D.toInt(), 0xFF10251A.toInt(), 0xFFE2F3E4.toInt(), 0xFF9BCB9D.toInt())
            "dark" -> intArrayOf(0xFF000000.toInt(), 0xFF101010.toInt(), 0xFFFFE9C7.toInt(), 0xFFFFD08A.toInt())
            else -> intArrayOf(0xFF090A0D.toInt(), 0xFF15171C.toInt(), 0xFFFFE9C7.toInt(), 0xFFFFB547.toInt())
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(background)
        }
        val scroll = android.widget.ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 8, 4, 20)
        }
        content.addView(TextView(this).apply {
            text = "Photo frame settings"
            textSize = 25f
            setTextColor(foreground)
            setPadding(0, 4, 0, 8)
        })
        content.addView(TextView(this).apply {
            text = "Choose what appears in your home-screen frame and how videos animate."
            textSize = 14f
            setTextColor(foreground)
            alpha = 0.8f
            setPadding(0, 0, 0, 20)
        })
        val currentName = prefs.getString("media_$widgetId", null)
        content.addView(TextView(this).apply {
            text = if (currentName == null) "No media selected" else "Current media: ${currentName.substringBeforeLast('.')}"
            textSize = 15f
            setTextColor(foreground)
            setPadding(16, 18, 16, 18)
            setBackgroundColor(surface)
        })
        content.addView(TextView(this).apply {
            text = "VIDEO FRAME RATE"
            textSize = 12f
            setTextColor(accent)
            setPadding(0, 24, 0, 8)
        })
        fpsPicker = Spinner(this)
        val fpsOptions = listOf(8, 12, 16, 24, 30)
        fpsPicker.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, fpsOptions.map { "$it FPS" })
        val savedFps = prefs.getInt("fps_$widgetId", 12)
        fpsPicker.setSelection(fpsOptions.indexOf(savedFps).takeIf { it >= 0 } ?: 1)
        content.addView(fpsPicker)
        content.addView(TextView(this).apply {
            text = "Higher frame rates may use more battery and launcher resources."
            textSize = 12f
            setTextColor(foreground)
            alpha = 0.7f
            setPadding(0, 6, 0, 20)
        })
        fun actionButton(label: String, filled: Boolean = false, action: () -> Unit) {
            content.addView(Button(this).apply {
                text = label
                setTextColor(if (filled) background else foreground)
                if (android.os.Build.VERSION.SDK_INT >= 21) backgroundTintList =
                    android.content.res.ColorStateList.valueOf(if (filled) accent else surface)
                val normalTint = backgroundTintList
                setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        android.view.MotionEvent.ACTION_DOWN -> {
                            view.scaleX = 0.95f
                            view.scaleY = 0.95f
                            backgroundTintList = android.content.res.ColorStateList.valueOf(0xFF777777.toInt())
                        }
                        android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                            view.scaleX = 1f
                            view.scaleY = 1f
                            backgroundTintList = normalTint
                        }
                    }
                    false
                }
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 })
        }
        actionButton("Choose photo or video", true) { openMediaPicker() }
        actionButton("Save settings") {
            saveSettings()
        }
        actionButton("Done") {
            saveSettings()
            finish()
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun saveSettings() {
        val fps = listOf(8, 12, 16, 24, 30)[fpsPicker.selectedItemPosition]
        getSharedPreferences("arka_media_widgets", MODE_PRIVATE).edit()
            .putInt("fps_$widgetId", fps).apply()
        MediaWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId)
        val currentName = getSharedPreferences("arka_media_widgets", MODE_PRIVATE).getString("media_$widgetId", null)
        if (currentName?.endsWith(".mp4", true) == true) {
            androidx.core.content.ContextCompat.startForegroundService(this,
                Intent(this, MediaWidgetPlaybackService::class.java))
        }
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
    }

    private fun openMediaPicker() {
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/mp4"))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(picker, 41)
    }

    @Deprecated("Used for the widget media picker result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 41 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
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
                        if (extension == "mp4" && total > 10L * 1024L * 1024L) throw IllegalArgumentException("Videos must be 10 MB or smaller")
                        output.write(buffer, 0, count)
                    }
                }
            } ?: throw IllegalStateException("Could not open selected media")
            val fps = listOf(8, 12, 16, 24, 30)[fpsPicker.selectedItemPosition]
            getSharedPreferences("arka_media_widgets", MODE_PRIVATE).edit()
                .putString("media_$widgetId", target.name).putInt("fps_$widgetId", fps).apply()
            MediaWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId)
            if (extension == "mp4") androidx.core.content.ContextCompat.startForegroundService(this,
                Intent(this, MediaWidgetPlaybackService::class.java))
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            recreate()
        } catch (error: Exception) {
            android.widget.Toast.makeText(this, error.message ?: "Couldn't load selected media", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}

class MediaWidgetViewerActivity : Activity() {
    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        val file = intent.getStringExtra(EXTRA_FILE)?.let(::File) ?: run { finish(); return }
        if (!file.isFile) { finish(); return }
        if (file.extension.equals("mp4", true)) {
            val playerView = PlayerView(this)
            setContentView(playerView)
            player = ExoPlayer.Builder(this).build().also {
                playerView.player = it
                it.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                it.prepare()
                it.playWhenReady = true
            }
        } else {
            setContentView(android.widget.ImageView(this).apply {
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                setImageURI(Uri.fromFile(file))
                setBackgroundColor(android.graphics.Color.BLACK)
            })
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
    private lateinit var worker: HandlerThread
    private lateinit var handler: Handler
    private val retrievers = mutableMapOf<Int, MediaMetadataRetriever>()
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
                val retriever = retrievers.getOrPut(id) {
                    MediaMetadataRetriever().apply { setDataSource(file.absolutePath) }
                }
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1000L
                val timestampUs = (((now - startedAt).coerceAtLeast(0L) % duration.coerceAtLeast(1L)) * 1000L)
                val bitmap = runCatching { retriever.getFrameAtTime(timestampUs, MediaMetadataRetriever.OPTION_CLOSEST) }.getOrNull()
                if (bitmap != null) {
                    val scale = minOf(1f, 480f / maxOf(bitmap.width, bitmap.height))
                    val output = if (scale < 1f) Bitmap.createScaledBitmap(bitmap,
                        (bitmap.width * scale).toInt().coerceAtLeast(1),
                        (bitmap.height * scale).toInt().coerceAtLeast(1), true) else bitmap
                    val views = RemoteViews(packageName, R.layout.widget_media)
                    views.setImageViewBitmap(R.id.widget_media_image, output)
                    views.setViewVisibility(R.id.widget_media_image, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_media_placeholder, View.GONE)
                    val actions = PendingIntent.getActivity(this@MediaWidgetPlaybackService, id,
                        Intent(this@MediaWidgetPlaybackService, MediaWidgetManageActivity::class.java)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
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
        worker = HandlerThread("ArkaWidgetFrames").apply { start() }
        handler = Handler(worker.looper)
        val channelId = "arka_widget_playback"
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "Arka video widgets", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val stop = PendingIntent.getService(this, 9001,
            Intent(this, MediaWidgetPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (android.os.Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId)
            else Notification.Builder(this)
        startForeground(9001, builder.setContentTitle("Arka video widget")
            .setContentText("Animating your home-screen video widget")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .setOngoing(true).build())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            handler.removeCallbacks(tick)
            retrievers.values.forEach { runCatching { it.release() } }
            retrievers.clear()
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
        if (::worker.isInitialized) worker.quitSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object { const val ACTION_STOP = "space.swar4j.kosmos.STOP_WIDGET_VIDEO" }
}
