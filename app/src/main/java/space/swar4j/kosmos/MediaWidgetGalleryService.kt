package space.swar4j.kosmos

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

class MediaWidgetGalleryService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsService.RemoteViewsFactory =
        GalleryFactory(applicationContext, intent.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, -1))

    private class GalleryFactory(
        private val context: android.content.Context,
        private val widgetId: Int
    ) : RemoteViewsService.RemoteViewsFactory {
        private var files: List<File> = emptyList()

        override fun onCreate() = load()
        override fun onDataSetChanged() = load()
        override fun onDestroy() { files = emptyList() }
        override fun getCount() = files.size
        override fun getViewAt(position: Int): RemoteViews? {
            val file = files.getOrNull(position) ?: return null
            // Downsample large camera images before crossing the RemoteViews Binder boundary.
            // A full-resolution photo can exceed Android's Binder transaction limit and leave
            // the widget showing an empty frame even though the file was saved successfully.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val maxDimension = 480
            var sampleSize = 1
            while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDimension) {
                sampleSize *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
            val bitmap = if (maxOf(decoded.width, decoded.height) > maxDimension) {
                val scale = maxDimension.toFloat() / maxOf(decoded.width, decoded.height)
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== decoded) decoded.recycle() }
            } else decoded

            val views = RemoteViews(context.packageName, R.layout.widget_media_gallery_item)
            views.setImageViewBitmap(R.id.widget_gallery_item_image, bitmap)
            val openSettings = PendingIntent.getActivity(
                context,
                widgetId * 100 + position,
                Intent(context, MediaWidgetManageActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    .setData(Uri.parse("arka://photo-frame/$widgetId/$position")),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            // Use a direct PendingIntent per item rather than relying on a fill-in template.
            views.setOnClickPendingIntent(R.id.widget_gallery_item_root, openSettings)
            // Do not recycle bitmap here: RemoteViews is marshalled after this method returns.
            return views
        }
        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount() = 1
        override fun getItemId(position: Int) = files.getOrNull(position)?.name?.hashCode()?.toLong() ?: position.toLong()
        override fun hasStableIds() = true

        private fun load() {
            val prefs = context.getSharedPreferences("arka_media_widgets", android.content.Context.MODE_PRIVATE)
            val names = prefs.getStringSet("images_$widgetId", emptySet()).orEmpty()
            val directory = File(context.filesDir, "widget_media")
            files = names.map { File(directory, it) }.filter { it.isFile }.sortedBy { it.name }
        }
    }
}
