package space.swar4j.kosmos

import android.content.Intent
import android.content.ComponentName
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import android.graphics.BitmapFactory
import android.view.View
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
            val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            val views = RemoteViews(context.packageName, R.layout.widget_media_gallery_item)
            views.setImageViewBitmap(R.id.widget_gallery_item_image, bitmap)
            views.setOnClickFillInIntent(R.id.widget_gallery_item_root, Intent().putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            bitmap.recycle()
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
