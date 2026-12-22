package space.swar4j.kosmos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchRelevanceTest {

    private fun result(
        id: String,
        title: String,
        downloadUrl: String = "https://cdn.example.com/$id.jpg",
        creator: String = "Artist",
        description: String = "",
        tags: List<String> = emptyList(),
        sourceUrl: String = "",
        provider: String = "danbooru",
        category: String = "anime",
        width: Int = 1920,
        height: Int = 1080,
        favorites: Int = 10,
        providerMatched: Boolean = false
    ) = OnlineWallpaperResult(
        id = id,
        title = title,
        previewUrl = downloadUrl,
        downloadUrl = downloadUrl,
        fileExtension = "jpg",
        creator = creator,
        license = "CC",
        description = description,
        tags = tags,
        sourceUrl = sourceUrl,
        provider = provider,
        category = category,
        width = width,
        height = height,
        favorites = favorites,
        providerMatched = providerMatched
    )

    @Test
    fun classifiesAllBenchmarkQueriesCorrectly() {
        val frieren = SearchIntentClassifier.classify("Frieren")
        assertEquals(SearchCategory.ANIME_MANGA, frieren.primaryCategory)
        assertTrue(frieren.isAnimeRelated)
        assertTrue(frieren.excludeCosplay)
        assertEquals("010", frieren.wallhavenCategories)

        val gojo = SearchIntentClassifier.classify("Gojo Satoru")
        assertEquals(SearchCategory.ANIME_MANGA, gojo.primaryCategory)
        assertTrue(gojo.excludeCosplay)
        assertEquals("010", gojo.wallhavenCategories)

        val bocchi = SearchIntentClassifier.classify("Bocchi the Rock")
        assertEquals(SearchCategory.ANIME_MANGA, bocchi.primaryCategory)
        assertTrue(bocchi.excludeCosplay)

        val yourName = SearchIntentClassifier.classify("Your Name")
        assertEquals(SearchCategory.ANIME_MANGA, yourName.primaryCategory)
        assertTrue(yourName.excludeCosplay)

        val animeWallpaper = SearchIntentClassifier.classify("Anime wallpaper")
        assertEquals(SearchCategory.ANIME_MANGA, animeWallpaper.primaryCategory)
        assertTrue(animeWallpaper.wantsWallpaper)
        assertTrue(animeWallpaper.isBroadCategoryOnly)
        assertTrue(animeWallpaper.excludeCosplay)

        val gojoCosplay = SearchIntentClassifier.classify("Gojo cosplay")
        assertEquals(SearchCategory.COSPLAY, gojoCosplay.primaryCategory)
        assertTrue(gojoCosplay.wantsCosplay)
        assertFalse(gojoCosplay.excludeCosplay)
        assertEquals("001", gojoCosplay.wallhavenCategories)

        val sunsetBeach = SearchIntentClassifier.classify("Sunset beach")
        assertEquals(SearchCategory.NATURE_SCENERY, sunsetBeach.primaryCategory)
        assertFalse(sunsetBeach.isAnimeRelated)
        assertFalse(sunsetBeach.shouldProbeAnimeMetadata)
        assertEquals("100", sunsetBeach.wallhavenCategories)

        val mountain = SearchIntentClassifier.classify("Mountain landscape")
        assertEquals(SearchCategory.NATURE_SCENERY, mountain.primaryCategory)
        assertFalse(mountain.isAnimeRelated)
        assertFalse(mountain.shouldProbeAnimeMetadata)

        val cyberpunk = SearchIntentClassifier.classify("Cyberpunk city")
        assertEquals(SearchCategory.DIGITAL_ART, cyberpunk.primaryCategory)
        assertFalse(cyberpunk.isAnimeRelated)
        assertFalse(cyberpunk.shouldProbeAnimeMetadata)

        val blackCar = SearchIntentClassifier.classify("Black sports car")
        assertEquals(SearchCategory.VEHICLES_OBJECTS, blackCar.primaryCategory)
        assertFalse(blackCar.isAnimeRelated)
        assertFalse(blackCar.shouldProbeAnimeMetadata)
        assertEquals("100", blackCar.wallhavenCategories)
    }

    @Test
    fun excludesCosplayForOrdinaryAnimeQueriesAcrossAllMetadataFields() {
        val intent = SearchIntentClassifier.classify("Frieren")

        val cosplayTitle = result(
            id = "c1",
            title = "Cosplay of Frieren at Campus Party Nordeste",
            provider = "commons",
            category = ""
        )
        val comiketPhoto = result(
            id = "c2",
            title = "Frieren at Comiket 104",
            provider = "commons",
            category = ""
        )
        val cosplayTag = result(
            id = "c3",
            title = "Frieren",
            tags = listOf("frieren", "sousou_no_frieren", "cosplay"),
            provider = "danbooru",
            category = "anime"
        )
        val characterCosplayTag = result(
            id = "c4",
            title = "Frieren",
            tags = listOf("frieren_(cosplay)"),
            provider = "danbooru",
            category = "anime"
        )
        val wallhavenPeople = result(
            id = "c5",
            title = "Frieren • 1920×1080",
            provider = "wallhaven",
            category = "people",
            providerMatched = true
        )
        val unverifiedCommonsPhoto = result(
            id = "c6",
            title = "Frieren convention shot",
            description = "Taken in hall B",
            provider = "commons",
            category = ""
        )
        val officialArt = result(
            id = "ok1",
            title = "Frieren • Sousou No Frieren",
            tags = listOf("frieren", "sousou_no_frieren", "official_art"),
            sourceUrl = "https://x.com/Anime_Frieren/status/123",
            provider = "danbooru",
            category = "anime"
        )

        val ranked = SearchRelevanceRanker.rankAndFilter(
            listOf(cosplayTitle, comiketPhoto, cosplayTag, characterCosplayTag, wallhavenPeople, unverifiedCommonsPhoto, officialArt),
            intent
        )
        assertEquals(listOf("ok1"), ranked.map { it.id })
    }

    @Test
    fun allowsAndBoostsCosplayWhenExplicitlyRequested() {
        val intent = SearchIntentClassifier.classify("Gojo cosplay")
        val cosplayPost = result(
            id = "cos1",
            title = "Gojo Satoru • Jujutsu Kaisen",
            tags = listOf("gojo_satoru", "jujutsu_kaisen", "cosplay"),
            provider = "danbooru",
            category = "cosplay"
        )
        val nonCosplayDrawing = result(
            id = "art1",
            title = "Gojo Satoru • Jujutsu Kaisen",
            tags = listOf("gojo_satoru", "jujutsu_kaisen"),
            provider = "danbooru",
            category = "anime"
        )
        val ranked = SearchRelevanceRanker.rankAndFilter(listOf(nonCosplayDrawing, cosplayPost), intent)
        assertEquals("cos1", ranked.first().id)
    }

    @Test
    fun rejectsSubstringFalsePositivesAndLowRelevanceNoise() {
        val carIntent = SearchIntentClassifier.classify("Black sports car")
        val scarf = result(
            id = "bad1",
            title = "Black wool scarf on cartoon table",
            provider = "commons",
            category = "general"
        )
        val animeResult = result(
            id = "bad2",
            title = "Black sports car",
            provider = "wallhaven",
            category = "anime",
            providerMatched = true
        )
        val realCar = result(
            id = "good1",
            title = "Black sports car • 4K",
            tags = listOf("black", "sports", "car", "supercar"),
            provider = "wallhaven",
            category = "general",
            width = 3840,
            height = 2160,
            providerMatched = true
        )
        val ranked = SearchRelevanceRanker.rankAndFilter(listOf(scarf, animeResult, realCar), carIntent)
        assertEquals(listOf("good1"), ranked.map { it.id })
    }

    @Test
    fun matchesResolvedAnimeAliasesAndDeduplicatesAcrossProviders() {
        val base = SearchIntentClassifier.classify("Your Name")
        val intent = SearchIntentClassifier.upgradeWithAnimeMatch(
            intent = base,
            aliases = listOf("Kimi no Na wa."),
            danbooruTags = listOf("kimi_no_na_wa."),
            confirmedAnime = true
        )

        val primary = result(
            id = "db-1",
            title = "Miyamizu Mitsuha • Kimi No Na Wa",
            tags = listOf("miyamizu_mitsuha", "kimi_no_na_wa."),
            sourceUrl = "https://www.pixiv.net/artworks/99999",
            provider = "danbooru",
            category = "anime"
        )
        val duplicateSource = result(
            id = "wh-1",
            title = "Your Name • 1920×1080",
            sourceUrl = "https://www.pixiv.net/artworks/99999",
            provider = "wallhaven",
            category = "anime",
            providerMatched = true
        )
        val junkLogo = result(
            id = "bad-logo",
            title = "Your Name logo wordmark",
            provider = "commons",
            category = ""
        )

        assertNotNull(SearchRelevanceRanker.scoreCandidate(primary, intent))
        assertNull(SearchRelevanceRanker.scoreCandidate(junkLogo, intent))

        val ranked = SearchRelevanceRanker.rankAndFilter(listOf(primary, duplicateSource, junkLogo), intent)
        assertEquals(1, ranked.size)
    }

    @Test
    fun simpleSunsetQueryDoesNotTriggerAnimeFiltering() {
        val intent = SearchIntentClassifier.classify("sunset")
        assertEquals(SearchCategory.NATURE_SCENERY, intent.primaryCategory)
        assertFalse(intent.isAnimeRelated)
        assertFalse(intent.excludeCosplay)
        assertFalse(intent.shouldProbeAnimeMetadata)
        assertTrue(intent.isBroadCategoryOnly)
    }
}
