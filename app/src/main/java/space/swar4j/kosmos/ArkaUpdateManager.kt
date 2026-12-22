package space.swar4j.kosmos

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

data class ArkaUpdate(
    val buildNumber: Int,
    val displayVersion: String,
    val isPrerelease: Boolean,
    val releaseNotes: String,
    val apkUrl: String,
    val releaseUrl: String
)

object ArkaUpdateManager {
    private const val RELEASES_API = "https://api.github.com/repos/xxSwar4jxx/kosmos/releases?per_page=50"
    private const val APK_MIME = "application/vnd.android.package-archive"

    suspend fun checkForUpdates(context: Context): ArkaUpdate? = withContext(Dispatchers.IO) {
        val connection = URL(RELEASES_API).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 12000
        connection.readTimeout = 12000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "Arka-Android-Updater")
        connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        try {
            if (connection.responseCode !in 200..299) throw IllegalStateException("GitHub update check failed (HTTP " + connection.responseCode + ")")
            val releases = JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
            val latest = (0 until releases.length()).map { releases.getJSONObject(it) }
                .filterNot { it.optBoolean("draft", false) }
                .mapNotNull { release ->
                    val tag = release.optString("tag_name")
                    val build = Regex("arka-build-(\\d+)-").find(tag)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                    val assets = release.optJSONArray("assets") ?: return@mapNotNull null
                    val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                        .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) } ?: return@mapNotNull null
                    ArkaUpdate(
                        buildNumber = build,
                        displayVersion = release.optString("name").ifBlank { "Build " + build },
                        isPrerelease = release.optBoolean("prerelease", false),
                        releaseNotes = release.optString("body").take(4000),
                        apkUrl = apk.optString("browser_download_url"),
                        releaseUrl = release.optString("html_url")
                    )
                }.maxByOrNull { it.buildNumber }
            if (latest == null || latest.buildNumber <= BuildConfig.VERSION_CODE) null else latest
        } finally { connection.disconnect() }
    }

    suspend fun downloadAndInstall(context: Context, update: ArkaUpdate) = withContext(Dispatchers.IO) {
        val localized = ArkaLocaleManager.wrapContext(context)
        if (!update.apkUrl.startsWith("https://github.com/")) throw IllegalStateException(localized.getString(R.string.err_update_untrusted_url))
        if (android.os.Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            withContext(Dispatchers.Main) {
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:" + context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
            throw IllegalStateException(localized.getString(R.string.err_update_permission))
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(update.apkUrl))
            .setTitle("Arka update • " + update.displayVersion)
            .setDescription("Downloading Arka APK")
            .setMimeType(APK_MIME)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "Arka-" + update.buildNumber + ".apk")
        val downloadId = manager.enqueue(request)
        var completedUri: Uri? = null
        while (completedUri == null) {
            manager.query(DownloadManager.Query().setFilterById(downloadId))?.use { cursor ->
                if (cursor.moveToFirst()) {
                    when (cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                        DownloadManager.STATUS_SUCCESSFUL -> completedUri = manager.getUriForDownloadedFile(downloadId)
                        DownloadManager.STATUS_FAILED -> {
                            val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                            throw IllegalStateException("APK download failed (code " + reason + ")")
                        }
                    }
                }
            }
            if (completedUri == null) delay(700)
        }
        withContext(Dispatchers.Main) {
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(completedUri, APK_MIME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
        }
    }
}
