package space.swar4j.kosmos

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import java.io.File

class MediaWidgetManageActivity : Activity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private val prefs by lazy { getSharedPreferences("arka_media_widgets", MODE_PRIVATE) }
    private val dir by lazy { File(filesDir, "widget_media").apply { mkdirs() } }
    private lateinit var summary: TextView
    private lateinit var fpsPicker: Spinner
    private val fpsOptions = listOf(8, 12, 16, 30)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        animateWidgetPress()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }
        root.addView(TextView(this).apply {
            text = "Photo frame"
            textSize = 24f
        })
        root.addView(TextView(this).apply {
            text = "Choose one photo or video for this frame. Videos loop at your selected frame rate."
            textSize = 14f
            setPadding(0, 12, 0, 16)
        })
        summary = TextView(this).apply {
            textSize = 15f
            setPadding(12, 12, 12, 12)
        }
        root.addView(summary)

        root.addView(TextView(this).apply {
            text = "VIDEO FRAME RATE"
            textSize = 12f
            setPadding(0, 20, 0, 6)
        })
        fpsPicker = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MediaWidgetManageActivity,
                android.R.layout.simple_spinner_dropdown_item,
                fpsOptions.map { "$it FPS" }
            )
            val savedFps = prefs.getInt("fps_$widgetId", 12)
            setSelection(fpsOptions.indexOf(savedFps).takeIf { it >= 0 } ?: 1)
        }
        root.addView(fpsPicker)
        root.addView(TextView(this).apply {
            text = "Higher frame rates may use more battery and launcher resources."
            textSize = 12f
            alpha = 0.7f
            setPadding(0, 4, 0, 12)
        })

        fun button(label: String, action: () -> Unit) {
            root.addView(Button(this).apply {
                text = label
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
            }, LinearLayout.LayoutParams(-1, -2))
        }
        button("Choose photo") { pick(video = false) }
        button("Choose video") { pick(video = true) }
        button("Save frame rate") { saveFrameRate() }
        button("Remove media") { removeMedia() }
        button("Done") {
            saveFrameRate(showToast = false)
            finish()
        }

        setContentView(ScrollView(this).apply { addView(root) })
        refresh()
    }

    private fun animateWidgetPress() {
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val manager = AppWidgetManager.getInstance(this)
        val pressed = android.widget.RemoteViews(packageName, R.layout.widget_media).apply {
            setFloat(R.id.widget_media_root, "setScaleX", 0.95f)
            setFloat(R.id.widget_media_root, "setScaleY", 0.95f)
            setFloat(R.id.widget_media_root, "setAlpha", 0.72f)
            setFloat(R.id.widget_media_image, "setAlpha", 0.72f)
            setFloat(R.id.widget_media_placeholder, "setAlpha", 0.72f)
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
        val name = selectedFileName()
        summary.text = if (name == null) {
            "No media selected"
        } else {
            val type = if (name.substringAfterLast('.', "").equals("mp4", true)) "Video" else "Photo"
            "Selected $type:\n${name.substringBeforeLast('.')}"
        }
    }

    private fun saveFrameRate(showToast: Boolean = true) {
        val fps = fpsOptions[fpsPicker.selectedItemPosition.coerceIn(0, fpsOptions.lastIndex)]
        prefs.edit().putInt("fps_$widgetId", fps).apply()

        val selected = selectedFileName()
        if (selected?.endsWith(".mp4", true) == true) {
            androidx.core.content.ContextCompat.startForegroundService(
                this,
                Intent(this, MediaWidgetPlaybackService::class.java)
            )
        }
        if (showToast) {
            Toast.makeText(this, "Video frame rate set to $fps FPS", Toast.LENGTH_SHORT).show()
        }
    }

    private fun pick(video: Boolean) {
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = if (video) "video/mp4" else "image/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(picker, if (video) REQUEST_VIDEO else REQUEST_IMAGE)
    }

    private fun removeMedia() {
        val name = selectedFileName() ?: return
        android.app.AlertDialog.Builder(this)
            .setTitle("Remove selected media?")
            .setMessage(name.substringBeforeLast('.'))
            .setPositiveButton("Remove") { _, _ ->
                File(dir, name).delete()
                prefs.edit()
                    .remove("media_$widgetId")
                    .remove("video_$widgetId")
                    .remove("images_$widgetId")
                    .apply()
                refresh()
                MediaWidgetProvider.refresh(this)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    @Deprecated("Media picker result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) return
        if (requestCode != REQUEST_IMAGE && requestCode != REQUEST_VIDEO) return

        try {
            val uri = data.data ?: data.clipData?.getItemAt(0)?.uri ?: return
            val isVideo = requestCode == REQUEST_VIDEO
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
            } ?: throw IllegalStateException("Could not open selected media")

            if (isVideo && target.length() > 10L * 1024L * 1024L) {
                target.delete()
                throw IllegalArgumentException("Video must be 10 MB or smaller")
            }

            val oldNames = buildSet {
                prefs.getString("media_$widgetId", null)?.let(::add)
                prefs.getString("video_$widgetId", null)?.let(::add)
                prefs.getStringSet("images_$widgetId", emptySet()).orEmpty().forEach(::add)
            }
            oldNames.forEach { if (it != target.name) File(dir, it).delete() }

            val editor = prefs.edit()
                .putString("media_$widgetId", target.name)
                .remove("images_$widgetId")
            if (isVideo) {
                editor.putString("video_$widgetId", target.name)
            } else {
                editor.remove("video_$widgetId")
            }
            editor.apply()

            MediaWidgetProvider.refresh(this)
            refresh()
            if (isVideo) {
                androidx.core.content.ContextCompat.startForegroundService(
                    this,
                    Intent(this, MediaWidgetPlaybackService::class.java)
                )
            }
        } catch (error: Exception) {
            Toast.makeText(
                this,
                error.message ?: "Couldn't load selected media",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    companion object {
        private const val REQUEST_IMAGE = 61
        private const val REQUEST_VIDEO = 62
    }
}
