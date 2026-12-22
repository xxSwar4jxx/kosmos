package space.swar4j.kosmos

import java.util.Locale
import kotlin.math.max

/**
 * High-level content categories inferred from a user's image search query.
 */
enum class SearchCategory {
    ANIME_MANGA,
    COSPLAY,
    NATURE_SCENERY,
    DIGITAL_ART,
    CHARACTER_FICTIONAL,
    VEHICLES_OBJECTS,
    ARCHITECTURE_INTERIORS,
    GENERAL
}

/**
 * Structured representation of what the user actually wants to find.
 */
data class QueryIntent(
    val originalQuery: String,
    val subjectQuery: String,
    val allTerms: List<String>,
    val subjectTerms: List<String>,
    val primaryCategory: SearchCategory,
    val wantsWallpaper: Boolean,
    val wantsCosplay: Boolean,
    val wantsPhotography: Boolean,
    val isAnimeRelated: Boolean,
    val isBroadCategoryOnly: Boolean,
    val resolvedAliases: List<String> = emptyList(),
    val resolvedDanbooruTags: List<String> = emptyList()
) {
    /**
     * Wallhaven category bitmask (`General`, `Anime`, `People`).
     */
    val wallhavenCategories: String
        get() = when {
            wantsCosplay -> "001"
            isAnimeRelated && !wantsPhotography -> "010"
            primaryCategory == SearchCategory.ANIME_MANGA && !wantsPhotography -> "010"
            primaryCategory == SearchCategory.CHARACTER_FICTIONAL && !wantsPhotography -> "010"
            else -> "100"
        }

    /**
     * Whether default anime cosplay exclusion should be enforced strictly.
     */
    val excludeCosplay: Boolean
        get() = !wantsCosplay && !wantsPhotography &&
            (isAnimeRelated || primaryCategory == SearchCategory.ANIME_MANGA || primaryCategory == SearchCategory.CHARACTER_FICTIONAL)

    /**
     * Whether it makes sense to query anime/character metadata indexes (Danbooru tags / AniList)
     * to disambiguate unknown titles or characters.
     */
    val shouldProbeAnimeMetadata: Boolean
        get() = !wantsPhotography &&
            (isAnimeRelated || (
                primaryCategory != SearchCategory.NATURE_SCENERY &&
                    primaryCategory != SearchCategory.VEHICLES_OBJECTS &&
                    primaryCategory != SearchCategory.ARCHITECTURE_INTERIORS &&
                    allTerms.none { it in SearchIntentClassifier.SCENE_OVERRIDE_NOUNS }
                )) &&
            subjectQuery.isNotBlank() &&
            !isBroadCategoryOnly
}

/**
 * Pure-Kotlin query intent classifier. Explicit user intent always overrides inferred defaults.
 */
object SearchIntentClassifier {
    private val WALLPAPER_FILLER = setOf(
        "wallpaper", "wallpapers", "background", "backgrounds", "backdrop",
        "lockscreen", "homescreen", "desktop", "mobile", "phone",
        "4k", "8k", "uhd", "hd", "fhd", "qhd", "widescreen", "ultrawide",
        "image", "images", "picture", "pictures", "pic", "pics"
    )

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "from", "into", "over", "under", "near",
        "of", "in", "on", "at", "to", "by", "an", "a", "my", "no"
    )

    private val COSPLAY_KEYWORDS = setOf(
        "cosplay", "cosplayer", "cosplayers", "cosplaying", "cosplayed", "costume", "costumed"
    )

    private val PHOTO_KEYWORDS = setOf(
        "photo", "photos", "photograph", "photographs", "photography",
        "real", "irl", "camera", "dslr", "portrait"
    )

    private val ANIME_KEYWORDS = setOf(
        "anime", "manga", "manhwa", "manhua", "waifu", "husbando", "chibi",
        "isekai", "shonen", "shounen", "shojo", "shoujo", "seinen", "mecha",
        "ghibli", "vocaloid", "vtuber", "genshin", "honkai", "zenless",
        "naruto", "bleach", "jujutsu", "kaisen", "frieren", "bocchi",
        "evangelion", "pokemon", "pokémon", "demon", "kimetsu", "attack", "titan",
        "chainsaw", "makima", "gojo", "satoru", "sukuna", "itadori", "luffy",
        "zoro", "goku", "vegeta", "hatsune", "miku", "violet", "evergarden",
        "spy", "yor", "anya", "totoro", "mononoke", "spirited", "akira",
        "kaguya", "miyazaki", "shinkai", "suzume", "tenki", "kimi"
    )

    private val ANIME_PHRASES = listOf(
        "one piece", "bocchi the rock", "your name", "kimi no na wa",
        "sousou no frieren", "demon slayer", "jujutsu kaisen",
        "attack on titan", "chainsaw man", "studio ghibli",
        "violet evergarden", "my hero academia", "spy x family",
        "fullmetal alchemist", "hunter x hunter", "tokyo ghoul",
        "sword art online", "fate stay", "re zero", "steins gate",
        "cowboy bebop", "mob psycho", "vinland saga", "blue lock",
        "solo leveling", "dandadan", "oshi no ko", "honkai star rail",
        "genshin impact", "blue archive", "hatsune miku", "weathering with you"
    )

    private val NATURE_KEYWORDS = setOf(
        "nature", "landscape", "landscapes", "scenery", "scenic", "mountain", "mountains",
        "sunset", "sunrise", "dawn", "dusk", "twilight", "beach", "ocean", "sea",
        "coast", "coastal", "island", "wave", "waves", "forest", "woods", "jungle",
        "tree", "trees", "lake", "river", "waterfall", "desert", "dune", "dunes",
        "canyon", "valley", "meadow", "field", "flower", "flowers", "floral", "aurora",
        "snow", "winter", "autumn", "spring", "summer", "rain", "storm", "lightning",
        "sky", "cloud", "clouds", "star", "stars", "galaxy", "nebula", "space", "cosmos",
        "planet", "moon", "night", "volcano", "glacier", "cliff", "reef", "tropical"
    )

    private val ARCHITECTURE_KEYWORDS = setOf(
        "architecture", "architectural", "building", "buildings", "skyscraper", "tower",
        "interior", "interiors", "room", "bedroom", "living", "kitchen", "office",
        "bridge", "castle", "cathedral", "church", "mosque", "temple", "shrine",
        "palace", "library", "museum", "villa", "apartment", "corridor", "staircase",
        "brutalist", "modernist", "facade"
    )

    private val DIGITAL_ART_KEYWORDS = setOf(
        "cyberpunk", "synthwave", "vaporwave", "retrowave", "sci", "scifi", "futuristic",
        "neon", "dystopian", "concept", "digital", "abstract", "minimal", "minimalist",
        "amoled", "gradient", "geometric", "fractal", "render", "illustration", "art",
        "artwork", "painting", "fantasy", "surreal", "aesthetic", "glitch", "holographic"
    )

    private val VEHICLE_OBJECT_KEYWORDS = setOf(
        "car", "cars", "supercar", "hypercar", "sports", "automotive", "vehicle",
        "ferrari", "porsche", "lamborghini", "bugatti", "mclaren", "bmw", "mercedes",
        "audi", "mustang", "corvette", "nissan", "gtr", "toyota", "supra", "honda",
        "mazda", "subaru", "jdm", "drift", "formula", "motorcycle", "motorbike",
        "bike", "bicycle", "airplane", "aircraft", "jet", "train", "ship", "yacht",
        "watch", "camera", "lens", "headphones", "keyboard", "laptop", "sneaker",
        "sneakers", "coffee", "cup", "product", "object", "sword", "katana"
    )

    internal val SCENE_OVERRIDE_NOUNS = setOf(
        "beach", "mountain", "mountains", "landscape", "sunset", "sunrise", "forest",
        "ocean", "sea", "lake", "river", "waterfall", "desert", "canyon", "nebula",
        "galaxy", "car", "cars", "supercar", "motorcycle", "architecture", "interior",
        "room", "bedroom", "kitchen", "building", "skyscraper", "city", "cityscape",
        "street", "bridge", "sports"
    )

    private val BROAD_CATEGORY_TERMS = setOf(
        "anime", "manga", "nature", "abstract", "space", "cyberpunk", "cars", "car",
        "city", "ocean", "mountain", "mountains", "landscape", "minimal", "minimalist",
        "dark", "amoled", "aesthetic", "art", "illustration", "fantasy", "architecture",
        "sunset", "sunrise", "beach", "forest"
    )

    fun tokenize(text: String): List<String> {
        return text.lowercase(Locale.ROOT)
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 2 }
            .distinct()
    }

    fun classify(rawQuery: String): QueryIntent {
        val clean = rawQuery.trim().replace(Regex("\\s+"), " ").take(100)
        val lowered = clean.lowercase(Locale.ROOT)
        val allTerms = tokenize(clean)
        val termSet = allTerms.toSet()

        val wantsWallpaper = allTerms.any { it in WALLPAPER_FILLER }
        val wantsCosplay = allTerms.any { it in COSPLAY_KEYWORDS } ||
            lowered.contains("costume play") ||
            lowered.contains("dressed as")
        val wantsPhotography = allTerms.any { it in PHOTO_KEYWORDS } ||
            lowered.contains("real life")

        // Remove wallpaper filler words only when actual subject words remain.
        val nonFillerTokens = clean.split(" ").filter { token ->
            val t = token.lowercase(Locale.ROOT).trim { !it.isLetterOrDigit() }
            t.isNotBlank() && t !in WALLPAPER_FILLER
        }
        val subjectQuery = if (nonFillerTokens.isNotEmpty()) {
            nonFillerTokens.joinToString(" ")
        } else {
            clean
        }

        val subjectTerms = tokenize(subjectQuery).filterNot { token ->
            token in WALLPAPER_FILLER ||
                (token in STOP_WORDS && tokenize(subjectQuery).size > 2) ||
                (token == "cosplay" && wantsCosplay) ||
                (token == "anime" && allTerms.size > 1 && allTerms.any { it !in WALLPAPER_FILLER && it != "anime" })
        }.ifEmpty { tokenize(subjectQuery).ifEmpty { allTerms } }

        val explicitAnimeToken = "anime" in termSet || "manga" in termSet ||
            "manhwa" in termSet || "manhua" in termSet || "ghibli" in termSet ||
            "chibi" in termSet || "waifu" in termSet || "isekai" in termSet ||
            "vtuber" in termSet || "vocaloid" in termSet
        val knownAnimePhrase = ANIME_PHRASES.any { phrase -> lowered.contains(phrase) }
        val knownAnimeToken = allTerms.any { it in ANIME_KEYWORDS }
        val hasSceneOverride = allTerms.any { it in SCENE_OVERRIDE_NOUNS }

        val isAnimeRelated = when {
            explicitAnimeToken || knownAnimePhrase -> true
            knownAnimeToken && !hasSceneOverride -> true
            else -> false
        }

        val primaryCategory = when {
            wantsCosplay -> SearchCategory.COSPLAY
            explicitAnimeToken || knownAnimePhrase -> SearchCategory.ANIME_MANGA
            isAnimeRelated -> SearchCategory.ANIME_MANGA
            allTerms.any { it in VEHICLE_OBJECT_KEYWORDS } -> SearchCategory.VEHICLES_OBJECTS
            allTerms.any { it in NATURE_KEYWORDS } -> SearchCategory.NATURE_SCENERY
            allTerms.any { it in ARCHITECTURE_KEYWORDS } -> SearchCategory.ARCHITECTURE_INTERIORS
            allTerms.any { it in DIGITAL_ART_KEYWORDS } -> SearchCategory.DIGITAL_ART
            lowered.contains("city") || lowered.contains("cityscape") || lowered.contains("street") ->
                SearchCategory.ARCHITECTURE_INTERIORS
            else -> SearchCategory.GENERAL
        }

        val nonFillerDistinct = tokenize(subjectQuery).filterNot { it in WALLPAPER_FILLER }.distinct()
        val isBroadCategoryOnly = nonFillerDistinct.size == 1 && nonFillerDistinct[0] in BROAD_CATEGORY_TERMS

        return QueryIntent(
            originalQuery = clean,
            subjectQuery = subjectQuery,
            allTerms = allTerms,
            subjectTerms = subjectTerms,
            primaryCategory = primaryCategory,
            wantsWallpaper = wantsWallpaper,
            wantsCosplay = wantsCosplay,
            wantsPhotography = wantsPhotography,
            isAnimeRelated = isAnimeRelated,
            isBroadCategoryOnly = isBroadCategoryOnly
        )
    }

    /**
     * Upgrades an intent with dynamically discovered anime/character aliases (e.g. from Danbooru
     * copyright/character tags or strict AniList matches) while preserving explicit user intent.
     */
    fun upgradeWithAnimeMatch(
        intent: QueryIntent,
        aliases: List<String>,
        danbooruTags: List<String>,
        confirmedAnime: Boolean
    ): QueryIntent {
        val mergedAliases = (intent.resolvedAliases + aliases)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }
        val mergedTags = (intent.resolvedDanbooruTags + danbooruTags)
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .distinct()
        if (!confirmedAnime && mergedAliases.isEmpty() && mergedTags.isEmpty()) return intent
        val nowAnime = intent.isAnimeRelated || (confirmedAnime && !intent.wantsPhotography)
        val nextCategory = when {
            intent.wantsCosplay -> SearchCategory.COSPLAY
            nowAnime -> SearchCategory.ANIME_MANGA
            else -> intent.primaryCategory
        }
        return intent.copy(
            primaryCategory = nextCategory,
            isAnimeRelated = nowAnime,
            resolvedAliases = mergedAliases,
            resolvedDanbooruTags = mergedTags
        )
    }
}

/**
 * Metadata-based content classifier focused on separating anime artwork from cosplay photos
 * and filtering out non-wallpaper assets (logos, icons, diagrams, maps, flags).
 */
object SearchContentClassifier {
    private val COSPLAY_REGEX = Regex(
        "\\b(cosplay|cosplayer|cosplayers|cosplaying|cosplayed|costume\\s+play|dressed\\s+as|comiket|anime\\s+expo|comic[-\\s]?con|japan\\s+expo|sakura[-\\s]?con|otakon|katsucon|fan\\s+expo|animefest|campus\\s+party|icos0?4|photoshoot|cosplay_photo)\\b",
        RegexOption.IGNORE_CASE
    )

    private val COSPLAY_TAG_EXACT = setOf(
        "cosplay", "cosplayer", "cosplay_photo", "costume", "costume_play",
        "photo_(medium)", "photo", "real_life", "irl", "live_action",
        "convention", "anime_convention", "comiket", "cosplay_comparison"
    )

    private val ARTWORK_POSITIVE_REGEX = Regex(
        "\\b(anime|manga|illustration|artwork|fan\\s?art|fanart|drawing|painting|screenshot|key\\s+visual|official\\s+art|character\\s+art|wallpaper|digital\\s+art|2d|cel\\s+shaded|poster|visual)\\b",
        RegexOption.IGNORE_CASE
    )

    private val PERSON_PHOTO_REGEX = Regex(
        "\\b(photograph\\s+of|portrait\\s+of|man\\s+dressed|woman\\s+dressed|girl\\s+dressed|boy\\s+dressed|model\\s+wearing|actor|actress|convention\\s+attendee|street\\s+photo|selfie)\\b",
        RegexOption.IGNORE_CASE
    )

    private val NON_WALLPAPER_JUNK_REGEX = Regex(
        "\\b(logo|wordmark|icon|favicon|coat\\s+of\\s+arms|emblem|flag\\s+of|locator\\s+map|distribution\\s+map|diagram|flowchart|infographic|chart|graph|signature|autograph|herbarium|plaque|qr\\s+code|barcode|book\\s+plate|sheet\\s+music)\\b",
        RegexOption.IGNORE_CASE
    )

    fun combinedMetadata(result: OnlineWallpaperResult): String {
        return buildString {
            append(result.title)
            if (result.description.isNotBlank()) {
                append(' ')
                append(result.description)
            }
            if (result.tags.isNotEmpty()) {
                append(' ')
                append(result.tags.joinToString(" "))
            }
            if (result.category.isNotBlank()) {
                append(' ')
                append(result.category)
            }
            if (result.creator.isNotBlank()) {
                append(' ')
                append(result.creator)
            }
            if (result.sourceUrl.isNotBlank()) {
                append(' ')
                append(result.sourceUrl)
            }
        }
    }

    fun isLikelyCosplay(result: OnlineWallpaperResult): Boolean {
        val cat = result.category.lowercase(Locale.ROOT)
        if (cat == "people" || cat == "cosplay") return true

        val normalizedTags = result.tags.map { it.lowercase(Locale.ROOT).trim() }
        if (normalizedTags.any { tag ->
                tag in COSPLAY_TAG_EXACT ||
                    tag.endsWith("_(cosplay)") ||
                    tag.contains("cosplay") ||
                    tag.contains("cosplayer")
            }
        ) return true

        val meta = combinedMetadata(result)
        if (COSPLAY_REGEX.containsMatchIn(meta)) return true
        if (PERSON_PHOTO_REGEX.containsMatchIn(meta)) return true
        return false
    }

    fun hasPositiveArtworkSignal(result: OnlineWallpaperResult): Boolean {
        val provider = result.provider.lowercase(Locale.ROOT)
        val cat = result.category.lowercase(Locale.ROOT)
        if (provider == "wallhaven" && cat == "anime") return true
        if (provider == "danbooru" && !isLikelyCosplay(result)) return true
        val meta = combinedMetadata(result)
        return ARTWORK_POSITIVE_REGEX.containsMatchIn(meta)
    }

    fun isNonWallpaperJunk(result: OnlineWallpaperResult): Boolean {
        val titleAndDesc = "${result.title} ${result.description}"
        return NON_WALLPAPER_JUNK_REGEX.containsMatchIn(titleAndDesc)
    }
}

/**
 * Intent-aware relevance scorer, content filter, and near-duplicate deduplicator.
 */
object SearchRelevanceRanker {
    const val MIN_SCORE_STRICT = 8
    const val MIN_SCORE_COSPLAY = 6

    fun rankAndFilter(
        candidates: List<OnlineWallpaperResult>,
        intent: QueryIntent,
        maxResults: Int = 40
    ): List<OnlineWallpaperResult> {
        if (candidates.isEmpty()) return emptyList()

        val minScore = if (intent.wantsCosplay) MIN_SCORE_COSPLAY else MIN_SCORE_STRICT
        val scored = candidates.mapNotNull { candidate ->
            val score = scoreCandidate(candidate, intent) ?: return@mapNotNull null
            if (score < minScore) return@mapNotNull null
            candidate to score
        }

        val sorted = scored.sortedByDescending { it.second }.map { it.first }
        return deduplicate(sorted).take(maxResults)
    }

    /**
     * Returns `null` if the candidate violates a hard category/safety/cosplay rule,
     * otherwise returns its semantic relevance score.
     */
    fun scoreCandidate(result: OnlineWallpaperResult, intent: QueryIntent): Int? {
        val isCosplay = SearchContentClassifier.isLikelyCosplay(result)

        // Hard rule: ordinary anime/character queries MUST exclude cosplay and people photos.
        if (intent.excludeCosplay && isCosplay) return null

        // Conservative anime rule for generic fallback providers (Commons / Openverse):
        // when metadata does not positively confirm artwork/illustration, reject rather than leak cosplay.
        val provider = result.provider.lowercase(Locale.ROOT)
        if (intent.excludeCosplay && (provider == "commons" || provider == "openverse")) {
            if (!SearchContentClassifier.hasPositiveArtworkSignal(result)) return null
        }

        // Reject obvious non-wallpaper graphics (logos, maps, diagrams, flags, icons).
        if (SearchContentClassifier.isNonWallpaperJunk(result)) return null

        // Reject tiny thumbnails unsuitable for wallpapers.
        val maxDim = max(result.width, result.height)
        if (result.width > 0 && result.height > 0 && maxDim < 400) return null

        val cat = result.category.lowercase(Locale.ROOT)
        // Keep category boundaries clean when provider reports an explicit category.
        if (intent.isAnimeRelated && !intent.wantsCosplay && !intent.wantsPhotography) {
            if (cat == "people" || cat == "general") return null
        }
        if (!intent.isAnimeRelated && !intent.wantsCosplay &&
            intent.primaryCategory in setOf(
                SearchCategory.NATURE_SCENERY,
                SearchCategory.VEHICLES_OBJECTS,
                SearchCategory.ARCHITECTURE_INTERIORS
            ) && cat == "anime"
        ) {
            return null
        }

        val titleLower = normalizeText(result.title)
        val titleTokens = titleLower.split(' ').filter { it.isNotBlank() }.toSet()
        val tagLower = normalizeText(result.tags.joinToString(" ").replace('_', ' '))
        val tagTokens = tagLower.split(' ').filter { it.isNotBlank() }.toSet()
        val descLower = normalizeText(result.description)
        val descTokens = descLower.split(' ').filter { it.isNotBlank() }.toSet()
        val allText = "$titleLower $tagLower $descLower".trim()
        val allTokens = titleTokens + tagTokens + descTokens

        var score = 0

        // Provider-verified match (e.g. Wallhaven relevance search with exact query & category bitmask).
        if (result.providerMatched) {
            score += if (intent.isBroadCategoryOnly) 18 else 14
        }

        // Phrase and exact word-boundary token scoring.
        val phrase = normalizeText(intent.subjectQuery)
        if (phrase.length >= 3 && !intent.isBroadCategoryOnly && containsPhrase(allText, phrase)) {
            score += 24
        }

        var matchedSubjectTerms = 0
        for (term in intent.subjectTerms) {
            val normalizedTerm = normalizeText(term)
            if (normalizedTerm.isBlank()) continue
            when {
                normalizedTerm in titleTokens -> {
                    score += 12
                    matchedSubjectTerms++
                }
                normalizedTerm in tagTokens -> {
                    score += 10
                    matchedSubjectTerms++
                }
                normalizedTerm in descTokens -> {
                    score += 6
                    matchedSubjectTerms++
                }
            }
        }

        // Alias matching (e.g., "kimi no na wa" for "Your Name", "sousou no frieren" for "Frieren").
        var aliasMatched = false
        for (alias in intent.resolvedAliases) {
            val normAlias = normalizeText(alias)
            if (normAlias.length < 3) continue
            if (containsPhrase(allText, normAlias)) {
                score += 18
                aliasMatched = true
                break
            }
            val aliasTokens = normAlias.split(' ').filter { it.length >= 2 }
            if (aliasTokens.isNotEmpty() && aliasTokens.all { it in allTokens }) {
                score += 14
                aliasMatched = true
                break
            }
        }

        // For non-provider-verified candidates (Openverse, Commons, or unfiltered feeds),
        // require strong textual/alias evidence of the actual subject.
        if (!result.providerMatched && !intent.isBroadCategoryOnly) {
            val neededTerms = if (intent.subjectTerms.size <= 1) 1 else (intent.subjectTerms.size + 1) / 2
            if (!aliasMatched && matchedSubjectTerms < neededTerms) {
                return null
            }
        }

        // Multi-term penalty if only a tiny fraction of words match (non-broad queries).
        if (!result.providerMatched && !aliasMatched && intent.subjectTerms.size >= 2 && matchedSubjectTerms == 1) {
            score -= 6
        }

        // Cosplay intent handling.
        if (intent.wantsCosplay) {
            if (isCosplay) {
                score += 20
            } else {
                // Penalize plain drawings/non-cosplay art when the user explicitly asked for cosplay.
                score -= 10
            }
            // Must still actually relate to the requested character/series!
            if (!result.providerMatched && !aliasMatched && matchedSubjectTerms == 0) {
                return null
            }
        }

        // Anime artwork quality & priority bonuses.
        if (intent.isAnimeRelated && !intent.wantsCosplay) {
            if (cat == "anime") score += 10
            val src = result.sourceUrl.lowercase(Locale.ROOT)
            if (src.contains("anime_") || src.contains("official") || src.contains("pximg") || src.contains("pixiv")) {
                score += 4
            }
            if (SearchContentClassifier.hasPositiveArtworkSignal(result)) score += 4
        }

        // Gentle wallpaper quality tie-breakers (never override semantic relevance).
        if (maxDim >= 1920) score += 4
        else if (maxDim >= 1080) score += 2
        if (result.favorites >= 50) score += 3
        else if (result.favorites >= 10) score += 1

        return score
    }

    fun deduplicate(results: List<OnlineWallpaperResult>): List<OnlineWallpaperResult> {
        val seenIds = HashSet<String>()
        val seenDownloads = HashSet<String>()
        val seenSources = HashSet<String>()
        val seenFingerprints = HashSet<String>()

        return buildList {
            for (item in results) {
                val cleanDownload = item.downloadUrl.substringBefore('?').lowercase(Locale.ROOT)
                val cleanSource = item.sourceUrl.substringBefore('?').trimEnd('/').lowercase(Locale.ROOT)
                val fingerprint = "${normalizeText(item.title)}|${normalizeText(item.creator)}"

                if (!seenIds.add(item.id)) continue
                if (cleanDownload.isNotBlank() && !seenDownloads.add(cleanDownload)) continue
                if (cleanSource.length > 12 &&
                    !cleanSource.contains("wallhaven.cc/w/") &&
                    !seenSources.add(cleanSource)
                ) continue
                if (item.provider != "wallhaven" && fingerprint.length > 4 && !seenFingerprints.add(fingerprint)) continue

                add(item)
            }
        }
    }

    internal fun normalizeText(value: String): String {
        return value.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    internal fun containsPhrase(normalizedText: String, normalizedPhrase: String): Boolean {
        if (normalizedText.isBlank() || normalizedPhrase.isBlank()) return false
        return " $normalizedText ".contains(" $normalizedPhrase ")
    }
}
