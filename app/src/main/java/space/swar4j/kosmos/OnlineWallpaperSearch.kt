package space.swar4j.kosmos

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class OnlineWallpaperResult(
    val id: String,
    val title: String,
    val previewUrl: String,
    val downloadUrl: String,
    val fileExtension: String,
    val creator: String,
    val license: String,
    val description: String = "",
    val tags: List<String> = emptyList(),
    val sourceUrl: String = "",
    val provider: String = "",
    val category: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val favorites: Int = 0,
    val providerMatched: Boolean = false
)

/**
 * Intent-aware wallpaper search pipeline:
 * - Classifies query intent before hitting any provider so non-anime queries are never hijacked.
 * - Uses Wallhaven (category bitmask + SFW purity + negative cosplay filter) and Danbooru
 *   (strict 2-tag anonymous-safe queries + rating:g + full tag parsing) for high-resolution art.
 * - Uses AniList strictly for anime/character alias disambiguation (never as headshot results).
 * - Falls back to Openverse (respecting HTTP 429 cooldown) and Wikimedia Commons (with full
 *   description/category metadata and error checking) while preserving category & cosplay guards.
 */
class OnlineWallpaperSearch {
    suspend fun search(query: String, page: Int = 1): List<OnlineWallpaperResult> =
        withContext(Dispatchers.IO) {
            val baseIntent = SearchIntentClassifier.classify(query)
            if (baseIntent.originalQuery.isBlank() || baseIntent.allTerms.isEmpty()) {
                return@withContext emptyList()
            }

            val safePage = page.coerceAtLeast(1)
            val intent = resolveIntentMetadata(baseIntent)
            val succeededProviders = AtomicInteger(0)

            val candidates = coroutineScope {
                when {
                    intent.wantsCosplay -> {
                        val danbooruDeferred = async {
                            runProvider(succeededProviders) { searchDanbooruForIntent(intent, safePage) }
                        }
                        val wallhavenDeferred = async {
                            runProvider(succeededProviders) { searchWallhaven(intent, safePage) }
                        }
                        val primary = danbooruDeferred.await() + wallhavenDeferred.await()
                        val filteredPrimary = SearchRelevanceRanker.rankAndFilter(primary, intent)
                        if (filteredPrimary.size >= 6) {
                            filteredPrimary
                        } else {
                            val fallback = fetchSecondaryFallback(intent, safePage, succeededProviders)
                            primary + fallback
                        }
                    }

                    intent.isAnimeRelated -> {
                        val wallhavenDeferred = async {
                            runProvider(succeededProviders) { searchWallhaven(intent, safePage) }
                        }
                        val danbooruDeferred = async {
                            if (intent.isBroadCategoryOnly) {
                                emptyList()
                            } else {
                                runProvider(succeededProviders) { searchDanbooruForIntent(intent, safePage) }
                            }
                        }
                        val primary = wallhavenDeferred.await() + danbooruDeferred.await()
                        val filteredPrimary = SearchRelevanceRanker.rankAndFilter(primary, intent)
                        if (filteredPrimary.isNotEmpty()) {
                            primary
                        } else {
                            // Only fall back when both primary anime providers return nothing valid.
                            // SearchRelevanceRanker still strictly excludes cosplay and requires
                            // positive artwork metadata from generic fallback providers.
                            fetchSecondaryFallback(intent, safePage, succeededProviders)
                        }
                    }

                    else -> {
                        val wallhaven = runProvider(succeededProviders) { searchWallhaven(intent, safePage) }
                        val filteredPrimary = SearchRelevanceRanker.rankAndFilter(wallhaven, intent)
                        if (filteredPrimary.size >= 8) {
                            wallhaven
                        } else {
                            wallhaven + fetchSecondaryFallback(intent, safePage, succeededProviders)
                        }
                    }
                }
            }

            if (candidates.isEmpty() && succeededProviders.get() == 0) {
                throw IOException("Image search providers are unavailable. Please try again.")
            }

            SearchRelevanceRanker.rankAndFilter(candidates, intent, maxResults = 40)
        }

    private inline fun runProvider(
        succeededCounter: AtomicInteger,
        block: () -> List<OnlineWallpaperResult>
    ): List<OnlineWallpaperResult> {
        return try {
            val result = block()
            succeededCounter.incrementAndGet()
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun fetchSecondaryFallback(
        intent: QueryIntent,
        page: Int,
        succeededProviders: AtomicInteger
    ): List<OnlineWallpaperResult> = coroutineScope {
        val openverseDeferred = async {
            if (System.currentTimeMillis() < openverseThrottledUntilMs.get()) {
                emptyList()
            } else {
                runProvider(succeededProviders) { searchOpenverse(intent, page) }
            }
        }
        val commonsDeferred = async {
            runProvider(succeededProviders) { searchCommons(intent, page) }
        }
        openverseDeferred.await() + commonsDeferred.await()
    }

    private data class ResolvedAnimeMeta(
        val aliases: List<String>,
        val danbooruTags: List<String>,
        val confirmedAnime: Boolean
    )

    private suspend fun resolveIntentMetadata(intent: QueryIntent): QueryIntent {
        if (!intent.shouldProbeAnimeMetadata) return intent

        val cacheKey = intent.subjectQuery.lowercase(Locale.ROOT)
        animeMetaCache[cacheKey]?.let { cached ->
            return SearchIntentClassifier.upgradeWithAnimeMatch(
                intent = intent,
                aliases = cached.aliases,
                danbooruTags = cached.danbooruTags,
                confirmedAnime = cached.confirmedAnime
            )
        }

        val resolved = coroutineScope {
            val danbooruTagsDeferred = async {
                runCatching { lookupDanbooruAnimeTags(intent.subjectQuery) }.getOrDefault(emptyList())
            }
            val anilistAliasesDeferred = async {
                runCatching { lookupAniListAliases(intent.subjectQuery) }.getOrDefault(emptyList())
            }
            val initialTags = danbooruTagsDeferred.await()
            val aliases = anilistAliasesDeferred.await()

            // If direct Danbooru tag lookup missed (e.g. "Your Name" -> "Kimi no Na wa."),
            // retry with resolved AniList aliases (romaji/english title or character name).
            val extraTags = if (initialTags.isEmpty() && aliases.isNotEmpty()) {
                aliases.asSequence()
                    .map { alias -> runCatching { lookupDanbooruAnimeTags(alias) }.getOrDefault(emptyList()) }
                    .firstOrNull { it.isNotEmpty() }
                    .orEmpty()
            } else {
                emptyList()
            }

            val allTags = (initialTags + extraTags).distinct()
            val confirmed = allTags.isNotEmpty() || aliases.isNotEmpty()
            ResolvedAnimeMeta(
                aliases = aliases,
                danbooruTags = allTags,
                confirmedAnime = confirmed
            )
        }

        if (animeMetaCache.size >= 64) {
            animeMetaCache.clear()
        }
        animeMetaCache[cacheKey] = resolved

        return SearchIntentClassifier.upgradeWithAnimeMatch(
            intent = intent,
            aliases = resolved.aliases,
            danbooruTags = resolved.danbooruTags,
            confirmedAnime = resolved.confirmedAnime
        )
    }

    /**
     * Queries Danbooru tag directory and accepts only copyright (category 3) or character (category 4)
     * tags with real usage so general words like "sunset" or "mountain" never trigger anime mode.
     */
    private fun lookupDanbooruAnimeTags(subject: String): List<String> {
        val rawTokens = subject.lowercase(Locale.ROOT)
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.isNotBlank() && it !in setOf("cosplay", "cosplayer", "anime", "manga") }
        if (rawTokens.isEmpty()) return emptyList()

        val candidates = buildList {
            add(rawTokens.joinToString("_"))
            if (rawTokens.size == 2) {
                add("${rawTokens[1]}_${rawTokens[0]}")
            }
        }.distinct()

        val exactMatches = mutableListOf<Pair<String, Int>>()
        val prefixMatches = mutableListOf<Pair<String, Int>>()
        for (candidate in candidates) {
            val encoded = URLEncoder.encode("*$candidate*", Charsets.UTF_8.name())
            val url = URL("https://danbooru.donmai.us/tags.json?limit=8&search[order]=count&search[name_matches]=$encoded")
            val arr = requestJsonArray(url, "https://danbooru.donmai.us/")
            val normCand = SearchRelevanceRanker.normalizeText(candidate.replace('_', ' '))
            for (i in 0 until arr.length()) {
                val tag = arr.optJSONObject(i) ?: continue
                val category = tag.optInt("category", -1)
                val postCount = tag.optInt("post_count", 0)
                val name = tag.optString("name").trim()
                if ((category == 3 || category == 4) && postCount >= 5 && name.isNotBlank()) {
                    val normTag = SearchRelevanceRanker.normalizeText(name.replace('_', ' '))
                    when {
                        normTag == normCand -> exactMatches += name to postCount
                        normTag.startsWith("$normCand ") -> prefixMatches += name to postCount
                    }
                }
            }
            if (exactMatches.isNotEmpty() || prefixMatches.isNotEmpty()) break
        }
        val chosen = if (exactMatches.isNotEmpty()) exactMatches else prefixMatches
        return chosen.sortedByDescending { it.second }.map { it.first }.distinct().take(3)
    }

    /**
     * Queries AniList strictly for exact/strong anime title & character aliases (never headshots).
     * Uses valid GraphQL schema for `Page.characters` (direct list, no `nodes` wrapper).
     */
    private fun lookupAniListAliases(subject: String): List<String> {
        val cleanSubject = subject
            .replace(Regex("\\b(cosplay|cosplayer|anime|manga)\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanSubject.length < 3) return emptyList()

        val normQuery = SearchRelevanceRanker.normalizeText(cleanSubject)
        if (normQuery.isBlank()) return emptyList()

        val mediaQuery = """
            query (${'$'}search: String) {
              Page(perPage: 6) {
                media(search: ${'$'}search, type: ANIME, isAdult: false) {
                  title { romaji english }
                }
              }
            }
        """.trimIndent()

        val characterQuery = """
            query (${'$'}search: String) {
              Page(perPage: 6) {
                characters(search: ${'$'}search) {
                  name { full }
                  media(perPage: 2) { nodes { title { romaji english } } }
                }
              }
            }
        """.trimIndent()

        fun executeGraphQl(query: String): JSONObject? {
            val connection = (URL("https://graphql.anilist.co").openConnection() as HttpURLConnection).apply {
                connectTimeout = 5_000
                readTimeout = 7_000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            return try {
                val body = JSONObject().put("query", query)
                    .put("variables", JSONObject().put("search", cleanSubject))
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                if (connection.responseCode != HttpURLConnection.HTTP_OK) null
                else JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            } catch (_: Exception) {
                null
            } finally {
                connection.disconnect()
            }
        }

        val aliases = LinkedHashSet<String>()

        val mediaArr = executeGraphQl(mediaQuery)
            ?.optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("media") ?: JSONArray()
        for (i in 0 until mediaArr.length()) {
            val title = mediaArr.optJSONObject(i)?.optJSONObject("title") ?: continue
            val romaji = title.optString("romaji").trim()
            val english = title.optString("english").trim()
            val normRomaji = SearchRelevanceRanker.normalizeText(romaji)
            val normEnglish = SearchRelevanceRanker.normalizeText(english)
            val matches = normEnglish == normQuery || normRomaji == normQuery ||
                normEnglish.startsWith("$normQuery ") || normRomaji.startsWith("$normQuery ")
            if (matches) {
                if (romaji.isNotBlank()) aliases += romaji
                if (english.isNotBlank()) aliases += english
            }
        }

        val charArr = executeGraphQl(characterQuery)
            ?.optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("characters") ?: JSONArray()
        val queryTokens = normQuery.split(' ').filter { it.length >= 2 }.toSet()
        for (i in 0 until charArr.length()) {
            val item = charArr.optJSONObject(i) ?: continue
            val fullName = item.optJSONObject("name")?.optString("full").orEmpty().trim()
            val normName = SearchRelevanceRanker.normalizeText(fullName)
            val nameTokens = normName.split(' ').filter { it.length >= 2 }.toSet()
            // Require strong character name agreement (same tokens regardless of Japanese/Western order).
            if (queryTokens.isNotEmpty() &&
                (normName == normQuery || (nameTokens.isNotEmpty() && queryTokens.all { q ->
                    nameTokens.any { n -> n == q || (q.length >= 4 && n.startsWith(q)) }
                }))
            ) {
                if (fullName.isNotBlank()) aliases += fullName
                val mTitle = item.optJSONObject("media")?.optJSONArray("nodes")
                    ?.optJSONObject(0)?.optJSONObject("title")
                val series = mTitle?.optString("romaji").orEmpty()
                    .ifBlank { mTitle?.optString("english").orEmpty() }
                if (series.isNotBlank()) aliases += series
            }
        }

        return aliases.take(4)
    }

    private fun searchWallhaven(intent: QueryIntent, page: Int): List<OnlineWallpaperResult> {
        val (effectiveQuery, sorting) = when {
            intent.isBroadCategoryOnly && intent.isAnimeRelated && !intent.wantsCosplay -> {
                "" to "toplist"
            }
            intent.isBroadCategoryOnly && !intent.wantsCosplay -> {
                intent.subjectQuery to "toplist"
            }
            intent.excludeCosplay -> {
                "${intent.subjectQuery} -cosplay" to "relevance"
            }
            else -> {
                intent.subjectQuery to "relevance"
            }
        }

        val queryParam = if (effectiveQuery.isNotBlank()) {
            "&q=" + URLEncoder.encode(effectiveQuery, Charsets.UTF_8.name())
        } else {
            ""
        }
        val endpoint = URL(
            "https://wallhaven.cc/api/v1/search?categories=${intent.wallhavenCategories}" +
                "&purity=100&sorting=$sorting&page=$page$queryParam"
        )
        val root = requestJson(endpoint, "https://wallhaven.cc/")
        val data = root.optJSONArray("data") ?: return emptyList()
        val labelBase = intent.subjectQuery.ifBlank {
            if (intent.isAnimeRelated) "Anime" else "Wallpaper"
        }

        return buildList {
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                if (item.optString("purity") != "sfw") continue
                val id = item.optString("id")
                val path = item.optString("path")
                val thumb = item.optJSONObject("thumbs")?.optString("large").orEmpty()
                    .ifBlank { item.optJSONObject("thumbs")?.optString("original").orEmpty() }
                if (id.isBlank() || !isSecureImageUrl(path) || !isSecureImageUrl(thumb)) continue

                val ext = path.substringBefore('?').substringAfterLast('.', "").lowercase(Locale.ROOT)
                    .let { if (it == "jpeg") "jpg" else it }
                    .ifBlank {
                        item.optString("file_type").substringAfterLast('/').lowercase(Locale.ROOT)
                            .let { if (it == "jpeg") "jpg" else it }
                    }
                if (ext !in SUPPORTED_IMAGE_TYPES) continue

                val width = item.optInt("dimension_x", 0)
                val height = item.optInt("dimension_y", 0)
                val resLabel = when {
                    maxOf(width, height) >= 3840 -> "4K"
                    width > 0 && height > 0 -> "${width}×${height}"
                    else -> ""
                }
                val title = if (resLabel.isNotBlank()) "$labelBase • $resLabel" else labelBase
                val category = item.optString("category").lowercase(Locale.ROOT)
                val sourceUrl = item.optString("source")
                val pageUrl = item.optString("url")

                add(
                    OnlineWallpaperResult(
                        id = "wallhaven-$id",
                        title = title.take(120),
                        previewUrl = thumb,
                        downloadUrl = path,
                        fileExtension = ext,
                        creator = if (category == "anime") "Wallhaven • Anime" else "Wallhaven",
                        license = "See original Wallhaven source",
                        description = if (category.isNotBlank()) "$labelBase $category wallpaper" else labelBase,
                        tags = buildList {
                            if (category.isNotBlank()) add(category)
                            if (intent.isAnimeRelated && category == "anime") add("anime")
                            if (intent.wantsCosplay) add("cosplay")
                        },
                        sourceUrl = sourceUrl.ifBlank { pageUrl },
                        provider = "wallhaven",
                        category = category,
                        width = width,
                        height = height,
                        favorites = item.optInt("favorites", 0),
                        providerMatched = true
                    )
                )
            }
        }
    }

    private suspend fun searchDanbooruForIntent(intent: QueryIntent, page: Int): List<OnlineWallpaperResult> {
        val baseTags = if (intent.resolvedDanbooruTags.isNotEmpty()) {
            intent.resolvedDanbooruTags.distinct().take(2)
        } else {
            val fallback = intent.subjectQuery
                .replace(Regex("\\b(cosplay|cosplayer|anime|manga)\\b", RegexOption.IGNORE_CASE), " ")
                .trim()
                .lowercase(Locale.ROOT)
                .replace(Regex("[^\\p{L}\\p{N}!'.]+"), "_")
                .trim('_')
            if (fallback.isNotBlank()) listOf(fallback) else emptyList()
        }

        if (baseTags.isEmpty()) return emptyList()

        // Danbooru anonymous API permits at most 2 tags per request.
        val queries = baseTags.map { tag ->
            if (intent.wantsCosplay) "$tag cosplay" else "$tag rating:g"
        }

        return coroutineScope {
            queries.map { tags ->
                async { runCatching { searchDanbooru(tags, page, intent.wantsCosplay) }.getOrDefault(emptyList()) }
            }.awaitAll().flatten()
        }
    }

    private fun searchDanbooru(tags: String, page: Int, allowCosplay: Boolean): List<OnlineWallpaperResult> {
        val encoded = URLEncoder.encode(tags, Charsets.UTF_8.name())
        val endpoint = URL("https://danbooru.donmai.us/posts.json?limit=20&page=$page&tags=$encoded")
        val root = requestJsonArray(endpoint, "https://danbooru.donmai.us/")
        return buildList {
            for (index in 0 until root.length()) {
                val item = root.optJSONObject(index) ?: continue
                val rating = item.optString("rating").lowercase(Locale.ROOT)
                val allowedRating = if (allowCosplay) (rating == "g" || rating == "s") else rating == "g"
                if (!allowedRating) continue

                val ext = item.optString("file_ext").lowercase(Locale.ROOT)
                    .let { if (it == "jpeg") "jpg" else it }
                if (ext !in SUPPORTED_IMAGE_TYPES) continue

                val full = item.optString("large_file_url").ifBlank { item.optString("file_url") }
                val preview = item.optString("preview_file_url").ifBlank { full }
                if (!isSecureImageUrl(full) || !isSecureImageUrl(preview)) continue

                val id = item.optLong("id")
                val charTags = item.optString("tag_string_character").split(' ').filter { it.isNotBlank() }
                val copyTags = item.optString("tag_string_copyright").split(' ').filter { it.isNotBlank() }
                val artistTags = item.optString("tag_string_artist").split(' ').filter { it.isNotBlank() }
                val generalTags = item.optString("tag_string_general").split(' ').filter { it.isNotBlank() }
                val allTags = (charTags + copyTags + generalTags).distinct()

                val titleParts = buildList {
                    charTags.take(2).forEach { add(prettyTag(it)) }
                    copyTags.take(1).forEach { add(prettyTag(it)) }
                }
                val title = if (titleParts.isNotEmpty()) {
                    titleParts.joinToString(" • ")
                } else {
                    generalTags.take(4).joinToString(" ") { prettyTag(it) }
                        .ifBlank { "Anime illustration $id" }
                }
                val creator = artistTags.firstOrNull()?.let { prettyTag(it) }
                    ?.ifBlank { "Danbooru contributor" } ?: "Danbooru contributor"
                val hasCosplayTag = allTags.any {
                    it.equals("cosplay", true) || it.endsWith("_(cosplay)", true)
                }

                add(
                    OnlineWallpaperResult(
                        id = "danbooru-$id",
                        title = title.take(120),
                        previewUrl = preview,
                        downloadUrl = full,
                        fileExtension = ext,
                        creator = creator.take(100),
                        license = "See original artist/source",
                        description = allTags.take(20).joinToString(" ") { it.replace('_', ' ') },
                        tags = allTags,
                        sourceUrl = item.optString("source"),
                        provider = "danbooru",
                        category = if (hasCosplayTag) "cosplay" else "anime",
                        width = item.optInt("image_width", 0),
                        height = item.optInt("image_height", 0),
                        favorites = item.optInt("fav_count", 0),
                        providerMatched = false
                    )
                )
            }
        }
    }

    private fun searchOpenverse(intent: QueryIntent, page: Int): List<OnlineWallpaperResult> {
        val searchText = when {
            intent.isAnimeRelated && !intent.wantsCosplay -> "${intent.subjectQuery} anime illustration"
            else -> intent.subjectQuery
        }
        val encoded = URLEncoder.encode(searchText, Charsets.UTF_8.name())
        val endpoint = URL(
            "https://api.openverse.org/v1/images/?q=$encoded" +
                "&page=$page&page_size=20&license_type=all-cc&mature=false"
        )
        val root = try {
            requestJson(endpoint, "https://openverse.org/")
        } catch (error: HttpStatusException) {
            if (error.statusCode == 429) {
                openverseThrottledUntilMs.set(System.currentTimeMillis() + OPENVERSE_COOLDOWN_MS)
            }
            throw error
        }
        val results = root.optJSONArray("results") ?: return emptyList()

        return buildList {
            for (index in 0 until results.length()) {
                val item = results.optJSONObject(index) ?: continue
                val id = item.optString("id")
                if (id.isBlank()) continue
                val title = item.optString("title").ifBlank { searchText }
                    .replace(Regex("\\s+"), " ").trim()
                val tagsArray = item.optJSONArray("tags")
                val tagList = buildList {
                    if (tagsArray != null) {
                        for (t in 0 until tagsArray.length()) {
                            val name = tagsArray.optJSONObject(t)?.optString("name").orEmpty().trim()
                            if (name.isNotBlank()) add(name)
                        }
                    }
                }

                val mimeType = item.optString("mimetype").ifBlank { item.optString("filetype") }
                val fileType = mimeType.substringAfterLast('/').substringBefore(';').lowercase(Locale.ROOT)
                    .let { raw ->
                        when (raw) {
                            "jpeg", "pjpeg" -> "jpg"
                            "x-png" -> "png"
                            else -> raw
                        }
                    }.ifBlank {
                        item.optString("url").substringBefore('?').substringAfterLast('.').lowercase(Locale.ROOT)
                            .let { if (it == "jpeg") "jpg" else it }
                    }
                if (fileType !in SUPPORTED_IMAGE_TYPES) continue

                val preview = normalizeHttps(item.optString("thumbnail"))
                if (!isSecureImageUrl(preview)) continue
                val download = "https://api.openverse.org/v1/images/$id/thumb/?full_size=true"
                val creator = item.optString("creator").ifBlank { "Openverse contributor" }
                val license = buildString {
                    append(item.optString("license").ifBlank { "Creative Commons" }.uppercase(Locale.ROOT))
                    item.optString("license_version").takeIf { it.isNotBlank() }?.let {
                        append(' ')
                        append(it)
                    }
                }

                add(
                    OnlineWallpaperResult(
                        id = "openverse-$id",
                        title = title.take(120),
                        previewUrl = preview,
                        downloadUrl = download,
                        fileExtension = fileType,
                        creator = creator.take(100),
                        license = license.take(64),
                        description = item.optString("detail_url"),
                        tags = tagList,
                        sourceUrl = item.optString("foreign_landing_url"),
                        provider = "openverse",
                        width = item.optInt("width", 0),
                        height = item.optInt("height", 0),
                        providerMatched = false
                    )
                )
            }
        }
    }

    private fun searchCommons(intent: QueryIntent, page: Int): List<OnlineWallpaperResult> {
        val searchText = when {
            intent.excludeCosplay -> "${intent.subjectQuery} -cosplay -comiket"
            else -> intent.subjectQuery
        }
        val encoded = URLEncoder.encode(searchText, Charsets.UTF_8.name())
        val offset = ((page - 1) * 30).coerceAtMost(300)
        val endpoint = URL(
            "https://commons.wikimedia.org/w/api.php?action=query&generator=search" +
                "&gsrsearch=$encoded&gsrnamespace=6&gsrlimit=30&gsroffset=$offset" +
                "&prop=imageinfo&iiprop=url%7Csize%7Cextmetadata&iiurlwidth=640&format=json"
        )
        val root = requestJson(endpoint, "https://commons.wikimedia.org/")
        if (root.optJSONObject("error") != null) {
            throw IOException(root.optJSONObject("error")?.optString("info").orEmpty().ifBlank { "Commons search busy" })
        }
        val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()

        return buildList {
            val keys = pages.keys()
            while (keys.hasNext()) {
                val pageItem = pages.optJSONObject(keys.next()) ?: continue
                val title = pageItem.optString("title").removePrefix("File:")
                    .replace('_', ' ').trim()
                val imageInfo = pageItem.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val preview = imageInfo.optString("thumburl")
                val download = imageInfo.optString("url")
                val metadata = imageInfo.optJSONObject("extmetadata")
                val description = stripHtml(metadata?.optJSONObject("ImageDescription")?.optString("value").orEmpty())
                val categories = stripHtml(metadata?.optJSONObject("Categories")?.optString("value").orEmpty())
                    .split('|').map { it.trim() }.filter { it.isNotBlank() }

                if (!isSecureImageUrl(preview) || !isSecureImageUrl(download)) continue

                val extension = download.substringBefore('?')
                    .substringAfterLast('.', "").lowercase(Locale.ROOT)
                    .let { if (it == "jpeg") "jpg" else it }
                    .ifBlank {
                        metadata?.optJSONObject("MimeType")?.optString("value").orEmpty()
                            .substringAfterLast('/').lowercase(Locale.ROOT)
                            .let { if (it == "jpeg") "jpg" else it }
                    }
                if (extension !in SUPPORTED_IMAGE_TYPES) continue

                val creator = stripHtml(metadata?.optJSONObject("Artist")?.optString("value").orEmpty())
                    .ifBlank { "Wikimedia Commons contributor" }
                val license = metadata?.optJSONObject("LicenseShortName")?.optString("value")
                    ?.takeIf { it.isNotBlank() } ?: "See source license"

                add(
                    OnlineWallpaperResult(
                        id = "commons-" + pageItem.optString("pageid"),
                        title = title.removeSuffix(".$extension").take(120),
                        previewUrl = preview,
                        downloadUrl = download,
                        fileExtension = extension,
                        creator = creator.take(100),
                        license = license.take(64),
                        description = description,
                        tags = categories,
                        sourceUrl = imageInfo.optString("descriptionurl"),
                        provider = "commons",
                        width = imageInfo.optInt("width", 0),
                        height = imageInfo.optInt("height", 0),
                        providerMatched = false
                    )
                )
            }
        }
    }

    private class HttpStatusException(val statusCode: Int, message: String) : IOException(message)

    private fun requestJson(url: URL, referer: String): JSONObject {
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 12_000
            instanceFollowRedirects = false
            requestMethod = "GET"
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Referer", referer)
        }
        try {
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) {
                throw HttpStatusException(status, "Image provider returned HTTP $status")
            }
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun requestJsonArray(url: URL, referer: String): JSONArray {
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 6_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Referer", referer)
        }
        try {
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) {
                throw HttpStatusException(status, "Image provider returned HTTP $status")
            }
            return JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun normalizeHttps(value: String): String {
        if (value.startsWith("http://")) return "https://" + value.removePrefix("http://")
        return value
    }

    private fun stripHtml(raw: String): String {
        return raw.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()
    }

    private fun prettyTag(tag: String): String {
        return tag.replace('_', ' ').trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
    }

    private fun isSecureImageUrl(value: String): Boolean = runCatching {
        val url = URL(value)
        url.protocol == "https" && url.host.isNotBlank() &&
            url.userInfo == null && (url.port == -1 || url.port == 443)
    }.getOrDefault(false)

    private companion object {
        const val USER_AGENT = "ArkaAndroid/0.9.4 (wallpaper search; https://github.com/xxSwar4jxx/kosmos)"
        const val OPENVERSE_COOLDOWN_MS = 10 * 60 * 1000L
        val SUPPORTED_IMAGE_TYPES = setOf("jpg", "png", "webp", "gif")
        val openverseThrottledUntilMs = AtomicLong(0L)
        val animeMetaCache = ConcurrentHashMap<String, ResolvedAnimeMeta>()
    }
}
