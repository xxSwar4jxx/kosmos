package space.swar4j.kosmos

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class OnlineWallpaperResult(
    val id: String,
    val title: String,
    val previewUrl: String,
    val downloadUrl: String,
    val fileExtension: String,
    val creator: String,
    val license: String
)

/**
 * Arka Search Core client.
 *
 * Provider retrieval, deduplication and relevance ranking are performed by
 * Arka's serverless API. The Android app only validates and maps the
 * normalized response into its existing result model.
 */
class OnlineWallpaperSearch {
    suspend fun search(query: String, page: Int = 1): List<OnlineWallpaperResult> =
        withContext(Dispatchers.IO) {
            val clean = query.trim().replace(Regex("\\s+"), " ").take(160)
            if (clean.isBlank()) return@withContext emptyList()

            val connection = (URL(SEARCH_ENDPOINT).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 22_000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "ArkaAndroid/1.0")
            }

            try {
                val requestBody = JSONObject()
                    .put("query", clean)
                    .put("page", page.coerceIn(1, 25))
                    .toString()
                    .toByteArray(Charsets.UTF_8)

                connection.outputStream.use { it.write(requestBody) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val response = runCatching { JSONObject(responseText) }
                    .getOrElse { throw IOException("Arka Search Core returned an invalid response.") }

                if (status !in 200..299) {
                    throw IOException(
                        response.optString("error").ifBlank {
                            "Arka Search Core request failed (HTTP $status)."
                        }
                    )
                }

                val items = response.optJSONArray("results")
                    ?: throw IOException("Arka Search Core returned no results list.")

                buildList {
                    for (index in 0 until items.length()) {
                        val item = items.optJSONObject(index) ?: continue
                        val preview = item.optString("previewUrl")
                        val download = item.optString("downloadUrl")
                        if (!isSecureImageUrl(preview) || !isSecureImageUrl(download)) continue

                        val extension = item.optString("fileExtension").lowercase()
                            .let { if (it == "jpeg") "jpg" else it }
                        if (extension !in SUPPORTED_IMAGE_TYPES) continue

                        add(
                            OnlineWallpaperResult(
                                id = item.optString("id").ifBlank { "arka-$index" },
                                title = item.optString("title").ifBlank { clean }.take(120),
                                previewUrl = preview,
                                downloadUrl = download,
                                fileExtension = extension,
                                creator = item.optString("creator").ifBlank { "Unknown creator" }.take(100),
                                license = item.optString("license").ifBlank { "See original source" }.take(64)
                            )
                        )
                    }
                }
            } finally {
                connection.disconnect()
            }
        }

    private fun isSecureImageUrl(value: String): Boolean = runCatching {
        val url = URL(value)
        url.protocol == "https" && url.host.isNotBlank() &&
            url.userInfo == null && (url.port == -1 || url.port == 443)
    }.getOrDefault(false)

    private companion object {
        const val SEARCH_ENDPOINT = "https://arka-search-core.vercel.app/api/search"
        val SUPPORTED_IMAGE_TYPES = setOf("jpg", "png", "webp", "gif")
    }
}
