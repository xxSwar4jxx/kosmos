package space.swar4j.kosmos

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val notificationPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            val permissionPrefs = getSharedPreferences("kosmos_settings", MODE_PRIVATE)
            val hasAskedBefore = permissionPrefs.getBoolean("notification_permission_requested", false)
            if (!hasAskedBefore || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                permissionPrefs.edit { putBoolean("notification_permission_requested", true) }
                window.decorView.post {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        val storage = WallpaperStorage(applicationContext)
        val applier = StaticWallpaperApplier(applicationContext)
        val liveLauncher = LiveWallpaperLauncher(applicationContext)
        val metadata = WallpaperMetadataStore(applicationContext)
        val catalogue = CatalogRepository(applicationContext)

        val appSettings = getSharedPreferences("arka_settings", MODE_PRIVATE)
        setContent {
            var themeMode by rememberSaveable { mutableStateOf(appSettings.getString("theme_mode", "default") ?: "default") }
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
                CompositionLocalProvider(LocalIndication provides LiquidGlassPressIndication(if (palette.isDark) Color.White else palette.accent)) {
                    KosmosScreen(
                        storage = storage,
                        applier = applier,
                        liveLauncher = liveLauncher,
                        metadata = metadata,
                        catalogue = catalogue,
                        themeMode = themeMode,
                        onThemeModeChange = { selected ->
                            themeMode = selected
                            appSettings.edit { putString("theme_mode", selected) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun KosmosScreen(
    storage: WallpaperStorage,
    applier: StaticWallpaperApplier,
    liveLauncher: LiveWallpaperLauncher,
    metadata: WallpaperMetadataStore,
    catalogue: CatalogRepository,
    themeMode: String,
    onThemeModeChange: (String) -> Unit
) {
    val palette = LocalGlassPalette.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var availableUpdate by remember { mutableStateOf<ArkaUpdate?>(null) }
    var updateDialogVisible by remember { mutableStateOf(false) }
    var experimentalWarningVisible by remember { mutableStateOf(false) }
    var processingDots by remember { mutableIntStateOf(0) }
    var showWhatsNew by remember { mutableStateOf(false) }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var dismissedUpdateBuild by remember { mutableIntStateOf(-1) }
    var lastSuccessfulUpdateCheckAt by remember { mutableStateOf(0L) }
    var hasInternet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val versionPrefs = context.getSharedPreferences("arka_whats_new", android.content.Context.MODE_PRIVATE)
        val previousVersion = versionPrefs.getInt("last_seen_version_code", -1)
        val currentVersion = BuildConfig.VERSION_CODE
        if (previousVersion != -1 && previousVersion < currentVersion) {
            showWhatsNew = true
        }
        versionPrefs.edit { putInt("last_seen_version_code", currentVersion) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val connectivityManager = remember {
        context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    fun updateInternetState() {
        val network = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(network)
        hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
    DisposableEffect(connectivityManager) {
        updateInternetState()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { updateInternetState() }
            override fun onLost(network: Network) { updateInternetState() }
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                updateInternetState()
            }
        }
        connectivityManager.registerDefaultNetworkCallback(callback)
        onDispose { runCatching { connectivityManager.unregisterNetworkCallback(callback) } }
    }

    suspend fun checkForArkaUpdates(showResult: Boolean): Boolean {
        if (isCheckingUpdates) return false
        isCheckingUpdates = true
        try {
            val update = withContext(Dispatchers.IO) { ArkaUpdateManager.checkForUpdates(context) }
            availableUpdate = update
            lastSuccessfulUpdateCheckAt = System.currentTimeMillis()
            val skippedBuild = context.getSharedPreferences("arka_settings", android.content.Context.MODE_PRIVATE)
                .getInt("skipped_update_build", -1)
            if (update != null &&
                update.buildNumber != skippedBuild &&
                update.buildNumber != dismissedUpdateBuild
            ) {
                updateDialogVisible = true
            }
            if (showResult) snackbarHostState.showSnackbar(
                if (update == null) "You're running the latest version of Arka"
                else update.displayVersion + " is available"
            )
            return true
        } catch (error: Exception) {
            if (showResult) snackbarHostState.showSnackbar(error.message ?: "Couldn't check for updates")
            return false
        } finally {
            isCheckingUpdates = false
        }
    }

    suspend fun checkForArkaUpdatesIfDue() {
        val cooldownMillis = 15 * 60 * 1000L
        if (!hasInternet || isCheckingUpdates ||
            System.currentTimeMillis() - lastSuccessfulUpdateCheckAt < cooldownMillis
        ) return
        checkForArkaUpdates(showResult = false)
    }

    // Check on launch/network availability and retry transient failures.
    LaunchedEffect(hasInternet) {
        if (hasInternet) {
            repeat(3) { attempt ->
                if (checkForArkaUpdates(showResult = false)) return@LaunchedEffect
                if (attempt < 2) delay(10_000)
            }
        }
    }

    // Recheck whenever the app returns to the foreground, subject to the cooldown.
    DisposableEffect(lifecycleOwner, hasInternet) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START && hasInternet) {
                scope.launch { checkForArkaUpdatesIfDue() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        val preferences = context.getSharedPreferences(LiveWallpaperLauncher.PREFERENCES, android.content.Context.MODE_PRIVATE)
        while (true) {
            delay(750)
            val failure = preferences.getString(LiveWallpaperLauncher.PLAYBACK_ERROR, null)
            if (!failure.isNullOrBlank()) {
                val code = preferences.getString(LiveWallpaperLauncher.PLAYBACK_ERROR_CODE, "KOS-UNKNOWN")
                val category = preferences.getString(LiveWallpaperLauncher.PLAYBACK_ERROR_CATEGORY, "Unknown")
                val detail = preferences.getString(LiveWallpaperLauncher.PLAYBACK_ERROR_DETAIL, null)
                preferences.edit {
                    remove(LiveWallpaperLauncher.PLAYBACK_ERROR)
                    remove(LiveWallpaperLauncher.PLAYBACK_ERROR_CODE)
                    remove(LiveWallpaperLauncher.PLAYBACK_ERROR_CATEGORY)
                    remove(LiveWallpaperLauncher.PLAYBACK_ERROR_DETAIL)
                }
                val diagnostic = detail?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                snackbarHostState.showSnackbar("Wallpaper failed [$code] • $category: $failure$diagnostic")
            }
        }
    }

    var wallpapers by remember { mutableStateOf<List<StoredWallpaper>>(emptyList()) }
    var catalogItems by remember { mutableStateOf<List<CatalogItem>>(emptyList()) }
    var onlineResults by remember { mutableStateOf<List<OnlineWallpaperResult>>(emptyList()) }
    var onlinePage by rememberSaveable { mutableIntStateOf(1) }
    var onlineQuery by rememberSaveable { mutableStateOf("") }
    var isSearchingOnline by remember { mutableStateOf(false) }
    var isDiscoverLoading by remember { mutableStateOf(false) }
    var selectedWallpaper by remember { mutableStateOf<StoredWallpaper?>(null) }
    var showApplyDialog by remember { mutableStateOf(false) }
    var deleteAfterApply by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var importingForPresets by rememberSaveable { mutableStateOf(false) }
    var isLoadingCatalogue by remember { mutableStateOf(false) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var favoriteVersion by remember { mutableIntStateOf(0) }
    var tab by rememberSaveable { mutableStateOf("Home") }
    var showSearchScreen by rememberSaveable { mutableStateOf(false) }
    var showAddPresetDialog by remember { mutableStateOf(false) }
    var discoverResults by remember { mutableStateOf<List<OnlineWallpaperResult>>(emptyList()) }
    var discoverIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedDiscoverTopic by rememberSaveable { mutableStateOf("For You") }
    val discoverQueries = remember {
        listOf(
            "nature landscape",
            "space nebula",
            "abstract wallpaper",
            "anime illustration",
            "night city architecture",
            "ocean mountain"
        )
    }
    val discoverTopicPairs = remember {
        listOf(
            "For You" to null,
            "Nature" to "nature landscape",
            "Space" to "space nebula",
            "Abstract" to "abstract wallpaper",
            "Anime" to "anime illustration",
            "City" to "night city architecture",
            "Ocean" to "ocean mountain"
        )
    }
    var filter by rememberSaveable { mutableStateOf("All") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var settingsSection by rememberSaveable { mutableStateOf("General") }
    val settings = remember { context.getSharedPreferences("arka_settings", android.content.Context.MODE_PRIVATE) }
    var applyPresetTo by rememberSaveable { mutableStateOf(settings.getString("apply_presets_to", "ask") ?: "ask") }
    var blurNonExplicitSensitivePreviews by rememberSaveable {
        mutableStateOf(settings.getBoolean("blur_non_explicit_sensitive_previews", true))
    }
    var languagePreference by rememberSaveable { mutableStateOf(settings.getString("language_preference", "") ?: "") }
    val availableLanguages = listOf(
        "en-GB" to "English (UK)",
        "en-US" to "English (US)",
        "hi" to "हिन्दी",
        "bn" to "বাংলা",
        "ta" to "தமிழ்",
        "te" to "తెలుగు",
        "mr" to "मराठी",
        "gu" to "ગુજરાતી",
        "kn" to "ಕನ್ನಡ",
        "ml" to "മലയാളം",
        "pa" to "ਪੰਜਾਬੀ",
        "ur" to "اردو",
        "ar" to "العربية",
        "zh-CN" to "中文 (简体)",
        "ja" to "日本語",
        "ko" to "한국어",
        "es" to "Español",
        "fr" to "Français",
        "de" to "Deutsch",
        "it" to "Italiano",
        "pt" to "Português",
        "ru" to "Русский",
        "nl" to "Nederlands",
        "id" to "Bahasa Indonesia",
        "tr" to "Türkçe",
        "el" to "Ελληνικά"
    )
    val favouritesLabel = if (languagePreference == "en-GB") "Favourites" else "Favorites"

    val navDestinations = remember {
        listOf(
            GlassNavDestination("Home", "Home", Icons.Outlined.Home, Icons.Rounded.Home),
            GlassNavDestination("Library", "Library", Icons.Outlined.Collections, Icons.Rounded.Collections),
            GlassNavDestination("Discover", "Discover", Icons.Outlined.Explore, Icons.Rounded.Explore),
            GlassNavDestination("Presets", "Presets", Icons.Outlined.Bookmarks, Icons.Rounded.Bookmarks)
        )
    }

    val performOnlineSearch: () -> Unit = {
        if (hasInternet && onlineQuery.isNotBlank() && !isSearchingOnline) {
            tab = "Search"
            isSearchingOnline = true
            onlinePage = 1
            onlineResults = emptyList()
            scope.launch {
                try {
                    val results = OnlineWallpaperSearch().search(onlineQuery, page = 1)
                    onlineResults = results
                    if (results.isEmpty()) snackbarHostState.showSnackbar("No matching images found. Try a broader search.")
                } catch (error: Exception) {
                    snackbarHostState.showSnackbar(error.message ?: "Image search failed")
                } finally {
                    isSearchingOnline = false
                }
            }
        }
    }

    fun loadDiscover(topicQuery: String? = null, advanceBatch: Boolean = false) {
        if (!hasInternet || isDiscoverLoading) return
        val nextIndex = if (advanceBatch) (discoverIndex + 1) % discoverQueries.size else discoverIndex
        if (advanceBatch) discoverIndex = nextIndex
        scope.launch {
            isDiscoverLoading = true
            try {
                val results = if (topicQuery != null) {
                    OnlineWallpaperSearch().search(topicQuery, page = 1)
                } else {
                    coroutineScope {
                        (0 until 3).map { offset ->
                            async {
                                val query = discoverQueries[(nextIndex + offset) % discoverQueries.size]
                                runCatching { OnlineWallpaperSearch().search(query, page = 1) }.getOrDefault(emptyList())
                            }
                        }.awaitAll().flatten()
                    }
                }.distinctBy { it.downloadUrl.substringBefore('?') }.take(30)
                if (results.isNotEmpty()) {
                    discoverResults = results
                } else if (topicQuery != null) {
                    discoverResults = emptyList()
                    snackbarHostState.showSnackbar("No wallpapers found for this topic right now.")
                } else {
                    snackbarHostState.showSnackbar("No fresh wallpapers were found. Your current results are still here.")
                }
            } catch (error: Exception) {
                snackbarHostState.showSnackbar(error.message ?: "Discover refresh failed. Your current results are still here.")
            } finally {
                isDiscoverLoading = false
            }
        }
    }

    fun refreshLibrary() {
        scope.launch {
            wallpapers = withContext(Dispatchers.IO) { storage.listWallpapers() }
            PresetsWidgetProvider.refresh(context)
            MediaWidgetProvider.refresh(context)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            isImporting = true
            runCatching { storage.importMedia(uri) }
                .onSuccess {
                    metadata.autoCategorize(it.file.name, it.title)
                    refreshLibrary()
                    selectedWallpaper = it
                    snackbarHostState.showSnackbar("Added to your library")
                }
                .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't import this file") }
            isImporting = false
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isEmpty()) {
            importingForPresets = false
        } else scope.launch {
            isImporting = true
            var imported = 0
            uris.forEach { uri ->
                runCatching { storage.importMedia(uri) }
                    .onSuccess { wallpaper ->
                        imported++
                        if (importingForPresets) metadata.setPreset(wallpaper.file.name, true)
                        PresetsWidgetProvider.refresh(context)
                    }
                    .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't import a selected item") }
            }
            val wasPresetImport = importingForPresets
            importingForPresets = false
            refreshLibrary()
            snackbarHostState.showSnackbar(
                if (wasPresetImport) "$imported item(s) added to Presets" else "$imported item(s) added from gallery"
            )
            isImporting = false
        }
    }

    LaunchedEffect(Unit) {
        wallpapers = withContext(Dispatchers.IO) {
            storage.ensurePresets()
            storage.listWallpapers()
        }
        isLoadingCatalogue = true
        catalogItems = catalogue.load()
        isLoadingCatalogue = false
    }

    LaunchedEffect(tab, hasInternet) {
        if (tab == "Discover" && hasInternet && discoverResults.isEmpty() && !isDiscoverLoading) {
            loadDiscover(
                topicQuery = discoverTopicPairs.firstOrNull { it.first == selectedDiscoverTopic }?.second,
                advanceBatch = false
            )
        }
    }

    val filteredWallpapers = remember(wallpapers, filter, searchQuery, favoriteVersion) {
        wallpapers.filter { wallpaper ->
            val matchesSearch = searchQuery.isBlank() ||
                wallpaper.title.contains(searchQuery, ignoreCase = true) ||
                metadata.category(wallpaper.file.name).contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (filter) {
                "Favorites" -> metadata.isFavorite(wallpaper.file.name)
                "Photos" -> !wallpaper.isAnimated
                "Animated" -> wallpaper.isAnimated
                "Presets" -> wallpaper.isPreset || metadata.isPreset(wallpaper.file.name)
                in WallpaperMetadataStore.CATEGORIES -> metadata.category(wallpaper.file.name) == filter
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    val showFloatingNav = !showSearchScreen && tab in setOf("Home", "Library", "Discover", "Presets")
    val navBottomClearance = if (showFloatingNav) 104.dp else 28.dp

    val handleFavorite: (StoredWallpaper) -> Unit = { wallpaper ->
        metadata.setFavorite(wallpaper.file.name, !metadata.isFavorite(wallpaper.file.name))
        favoriteVersion++
    }
    val handleSavePreset: (StoredWallpaper) -> Unit = { wallpaper ->
        metadata.setPreset(wallpaper.file.name, true)
        PresetsWidgetProvider.refresh(context)
        favoriteVersion++
        scope.launch { snackbarHostState.showSnackbar("Saved to Presets") }
    }
    val handleRename: (StoredWallpaper, String) -> Unit = { wallpaper, newTitle ->
        scope.launch {
            runCatching { storage.renameWallpaper(wallpaper.file, newTitle) }
                .onSuccess {
                    metadata.rename(wallpaper.file.name, it.file.name)
                    refreshLibrary()
                    snackbarHostState.showSnackbar("Wallpaper renamed")
                }
                .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't rename wallpaper") }
        }
    }
    val handleRemove: (StoredWallpaper) -> Unit = { wallpaper ->
        scope.launch {
            runCatching {
                storage.deleteWallpaper(wallpaper.file)
                metadata.remove(wallpaper.file.name)
            }.onSuccess {
                refreshLibrary()
                snackbarHostState.showSnackbar("Wallpaper removed")
            }.onFailure {
                snackbarHostState.showSnackbar(it.message ?: "Couldn't remove wallpaper")
            }
        }
    }

    AmbientGlassBackdrop(activeTab = tab) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Floating Liquid Glass Top Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                when {
                    showSearchScreen -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassIconButton(
                                onClick = { showSearchScreen = false; tab = "Home" },
                                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                size = 46.dp,
                                tier = GlassTier.Regular
                            )
                            GlassSearchField(
                                value = onlineQuery,
                                onValueChange = { onlineQuery = it },
                                placeholder = "Search wallpapers online…",
                                enabled = hasInternet && !isSearchingOnline,
                                onSearch = performOnlineSearch,
                                modifier = Modifier.weight(1f)
                            )
                            GlassIconButton(
                                onClick = performOnlineSearch,
                                enabled = hasInternet && onlineQuery.isNotBlank() && !isSearchingOnline,
                                icon = Icons.Outlined.Search,
                                contentDescription = "Search",
                                size = 46.dp,
                                tier = GlassTier.Regular,
                                tintOverride = if (hasInternet && onlineQuery.isNotBlank()) {
                                    palette.accent.copy(alpha = 0.85f)
                                } else null,
                                iconTint = if (hasInternet && onlineQuery.isNotBlank()) {
                                    palette.onAccent
                                } else palette.textTertiary
                            )
                        }
                    }

                    tab == "Settings" -> {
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
                                onClick = { tab = "Home" },
                                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                size = 40.dp,
                                iconSize = 20.dp,
                                tier = GlassTier.Regular
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Settings",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Arka v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textTertiary
                                )
                            }
                            if (availableUpdate != null) {
                                GlassBadge(
                                    text = "Update",
                                    containerColor = palette.accent.copy(alpha = 0.22f),
                                    contentColor = palette.accent,
                                    borderColor = palette.accent.copy(alpha = 0.55f),
                                    leadingIcon = Icons.Outlined.SystemUpdate,
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .clickable { updateDialogVisible = true }
                                )
                            }
                        }
                    }

                    else -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(
                                    shape = RoundedCornerShape(GlassRadii.Pill),
                                    tier = GlassTier.Thin,
                                    elevation = 10.dp,
                                    borderAlphaMultiplier = 1.05f
                                )
                                .padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(R.drawable.arka_logo),
                                contentDescription = "Arka logo",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.width(11.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Arka",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.3).sp
                                        ),
                                        color = palette.textPrimary
                                    )
                                    if (availableUpdate != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(palette.accent)
                                        )
                                    }
                                }
                                Text(
                                    text = "by ZeroTech",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textTertiary
                                )
                            }
                            GlassIconButton(
                                onClick = { showSearchScreen = true; tab = "Search" },
                                icon = Icons.Outlined.Search,
                                contentDescription = "Search wallpapers",
                                size = 40.dp,
                                iconSize = 20.dp,
                                tier = GlassTier.UltraThin
                            )
                            Spacer(Modifier.width(6.dp))
                            GlassIconButton(
                                onClick = { tab = "Settings"; settingsSection = "General" },
                                icon = Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                size = 40.dp,
                                iconSize = 20.dp,
                                tier = GlassTier.UltraThin
                            )
                        }
                    }
                }
            }

            // Screen content with smooth transitions
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220))) togetherWith
                        fadeOut(animationSpec = tween(140))
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "arka-tab-transition"
            ) { currentTab ->
                when (currentTab) {
                    "Settings" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Spacer(Modifier.height(4.dp))
                            GlassSegmentedControl(
                                options = listOf("General", "Content", "About"),
                                selectedOption = settingsSection,
                                onOptionSelected = { settingsSection = it }
                            )
                            Spacer(Modifier.height(14.dp))
                            AnimatedContent(
                                targetState = settingsSection,
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                                label = "settings-section"
                            ) { section ->
                                when (section) {
                                    "General" -> {
                                        LazyColumn(
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                            contentPadding = PaddingValues(bottom = 36.dp),
                                            modifier = Modifier.navigationBarsPadding()
                                        ) {
                                            item {
                                                SettingsGroup(
                                                    title = "Appearance",
                                                    icon = Icons.Outlined.Palette
                                                ) {
                                                    SettingsDropdown(
                                                        title = "Theme",
                                                        selected = themeMode,
                                                        options = listOf(
                                                            "default" to "Amber Obsidian",
                                                            "light" to "Frosted Light",
                                                            "dark" to "Pure Dark",
                                                            "forest" to "Forest Glass",
                                                            "system" to "Follow system"
                                                        ),
                                                        onSelected = onThemeModeChange
                                                    )
                                                }
                                            }
                                            item {
                                                SettingsGroup(
                                                    title = "Language",
                                                    icon = Icons.Outlined.Language
                                                ) {
                                                    SettingsDropdown(
                                                        title = "App language",
                                                        selected = languagePreference.ifBlank { "en-GB" },
                                                        options = availableLanguages,
                                                        onSelected = {
                                                            languagePreference = it
                                                            settings.edit { putString("language_preference", it) }
                                                        }
                                                    )
                                                }
                                            }
                                            item {
                                                SettingsGroup(
                                                    title = "Wallpaper behavior",
                                                    icon = Icons.Outlined.Wallpaper
                                                ) {
                                                    SettingsDropdown(
                                                        title = "Apply presets to",
                                                        selected = applyPresetTo,
                                                        options = listOf(
                                                            "home" to "Home screen",
                                                            "lock" to "Lock screen",
                                                            "both" to "Both",
                                                            "ask" to "Ask every time"
                                                        ),
                                                        onSelected = {
                                                            applyPresetTo = it
                                                            settings.edit { putString("apply_presets_to", it) }
                                                        }
                                                    )
                                                }
                                            }
                                            item {
                                                SettingsGroup(
                                                    title = "Library storage",
                                                    icon = Icons.Outlined.PhotoLibrary
                                                ) {
                                                    Text(
                                                        text = "Images selected from your gallery are copied into Arka, so they remain available in your library and presets even if moved or deleted elsewhere.",
                                                        color = palette.textSecondary,
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    "Content" -> {
                                        LazyColumn(
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                            contentPadding = PaddingValues(bottom = 36.dp),
                                            modifier = Modifier.navigationBarsPadding()
                                        ) {
                                            item {
                                                SettingsGroup(
                                                    title = "Search safety",
                                                    icon = Icons.Outlined.Shield
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Column(Modifier.weight(1f)) {
                                                            Text(
                                                                text = "Safe-for-work image search",
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = palette.textPrimary
                                                            )
                                                            Spacer(Modifier.height(2.dp))
                                                            Text(
                                                                text = "Explicit results are not available in Arka.",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = palette.textSecondary
                                                            )
                                                        }
                                                        GlassSwitch(checked = true, onCheckedChange = null, enabled = false)
                                                    }
                                                }
                                            }
                                            item {
                                                SettingsGroup(
                                                    title = "Preview preferences",
                                                    icon = Icons.Outlined.VisibilityOff
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Column(Modifier.weight(1f)) {
                                                            Text(
                                                                text = "Blur non-explicit sensitive previews",
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = palette.textPrimary
                                                            )
                                                            Spacer(Modifier.height(2.dp))
                                                            Text(
                                                                text = "Saved preference for a future preview treatment. It does not change search results or image visibility yet.",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = palette.textSecondary
                                                            )
                                                        }
                                                        GlassSwitch(
                                                            checked = blurNonExplicitSensitivePreviews,
                                                            onCheckedChange = { enabled ->
                                                                blurNonExplicitSensitivePreviews = enabled
                                                                settings.edit { putBoolean("blur_non_explicit_sensitive_previews", enabled) }
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    else -> {
                                        val uriHandler = LocalUriHandler.current
                                        LazyColumn(
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                            contentPadding = PaddingValues(bottom = 36.dp),
                                            modifier = Modifier.navigationBarsPadding()
                                        ) {
                                            item {
                                                SettingsGroup(
                                                    title = "Arka",
                                                    icon = Icons.Outlined.Info
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Image(
                                                            painter = painterResource(R.drawable.arka_logo),
                                                            contentDescription = "Arka",
                                                            modifier = Modifier
                                                                .size(52.dp)
                                                                .clip(RoundedCornerShape(16.dp)),
                                                            contentScale = ContentScale.Crop
                                                        )
                                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Text(
                                                                text = "Version ${BuildConfig.VERSION_NAME}",
                                                                style = MaterialTheme.typography.titleMedium,
                                                                color = palette.textPrimary
                                                            )
                                                            GlassBadge(text = "Build ${BuildConfig.VERSION_CODE}")
                                                        }
                                                    }
                                                    Text(
                                                        text = "Arka is a wallpaper engine developed by ZeroTech, built to discover, organize, and apply static and live wallpapers.",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = palette.textPrimary
                                                    )
                                                    Text(
                                                        text = "Choose wallpapers from your gallery, explore online artwork, save favorites, and manage your own presets.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textSecondary
                                                    )
                                                    Spacer(Modifier.height(4.dp))
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        GlassButton(
                                                            text = "Check for updates",
                                                            leadingIcon = Icons.Outlined.SystemUpdate,
                                                            loading = isCheckingUpdates,
                                                            enabled = !isCheckingUpdates,
                                                            height = 44.dp,
                                                            onClick = { scope.launch { checkForArkaUpdates(showResult = true) } }
                                                        )
                                                        availableUpdate?.let { update ->
                                                            GlassBadge(
                                                                text = if (update.isPrerelease) "Test build" else "Update ready",
                                                                containerColor = if (update.isPrerelease) palette.dangerContainer else palette.accent.copy(alpha = 0.22f),
                                                                contentColor = if (update.isPrerelease) palette.danger else palette.accent,
                                                                borderColor = if (update.isPrerelease) palette.danger.copy(alpha = 0.45f) else palette.accent.copy(alpha = 0.55f),
                                                                modifier = Modifier.clickable { updateDialogVisible = true }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            item {
                                                SettingsGroup(
                                                    title = "ZeroTech",
                                                    icon = Icons.Outlined.Code
                                                ) {
                                                    Text(
                                                        text = "ZeroTech is an independent software studio creating thoughtful digital tools and experiences. Arka is built with a focus on expressive design, useful features, and a polished everyday experience.",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = palette.textSecondary
                                                    )
                                                    GlassDivider(Modifier.padding(vertical = 4.dp))
                                                    SettingsLinkRow(
                                                        label = "swar4j.space",
                                                        subtitle = "Studio website",
                                                        onClick = { uriHandler.openUri("https://swar4j.space") }
                                                    )
                                                    GlassDivider()
                                                    SettingsLinkRow(
                                                        label = "GitHub · @xxSwar4jxx",
                                                        subtitle = "Developer profile",
                                                        onClick = { uriHandler.openUri("https://github.com/xxSwar4jxx") }
                                                    )
                                                    GlassDivider()
                                                    SettingsLinkRow(
                                                        label = "Arka source code",
                                                        subtitle = "github.com/xxSwar4jxx/kosmos",
                                                        onClick = { uriHandler.openUri("https://github.com/xxSwar4jxx/kosmos") }
                                                    )
                                                }
                                            }
                                            item {
                                                Text(
                                                    text = "Arka © ZeroTech",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = palette.textTertiary,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "Home" -> {
                        val favorites = remember(wallpapers, favoriteVersion) {
                            wallpapers.filter { metadata.isFavorite(it.file.name) }
                        }
                        val recent = remember(wallpapers) {
                            wallpapers.filterNot { it.file.name.startsWith("preset_") }
                        }
                        val spotlight = favorites.firstOrNull() ?: recent.firstOrNull() ?: wallpapers.firstOrNull()

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = navBottomClearance
                            ),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            item {
                                HomeHeroSpotlight(
                                    wallpaper = spotlight,
                                    totalSaved = wallpapers.size,
                                    onPreview = { selectedWallpaper = it },
                                    onApply = { target ->
                                        if (target.isAnimated) {
                                            runCatching { liveLauncher.launch(target.file) }
                                                .onFailure { scope.launch { snackbarHostState.showSnackbar(it.message ?: "Couldn't open live preview") } }
                                        } else {
                                            selectedWallpaper = target
                                            showApplyDialog = true
                                        }
                                    },
                                    onExplore = { tab = "Discover" }
                                )
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HomeActionCard(
                                        title = "Gallery",
                                        subtitle = "Photos & video",
                                        icon = Icons.Outlined.PhotoLibrary,
                                        modifier = Modifier.weight(1f),
                                        enabled = !isImporting,
                                        onClick = {
                                            galleryLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                            )
                                        }
                                    )
                                    HomeActionCard(
                                        title = "Files",
                                        subtitle = "Import media",
                                        icon = Icons.Outlined.FolderOpen,
                                        modifier = Modifier.weight(1f),
                                        enabled = !isImporting,
                                        onClick = { importLauncher.launch(SUPPORTED_MIME_TYPES) }
                                    )
                                    HomeActionCard(
                                        title = "Presets",
                                        subtitle = "Quick switch",
                                        icon = Icons.Outlined.Bookmarks,
                                        modifier = Modifier.weight(1f),
                                        onClick = { tab = "Presets" }
                                    )
                                }
                            }
                            item {
                                GlassSectionHeader(
                                    title = favouritesLabel,
                                    subtitle = if (favorites.isEmpty()) null else "${favorites.size} saved",
                                    trailing = {
                                        GlassTextButton(
                                            text = "View all",
                                            onClick = { tab = "Library"; filter = "Favorites" }
                                        )
                                    }
                                )
                                Spacer(Modifier.height(10.dp))
                                val topFavorites = favorites.take(2)
                                if (topFavorites.isEmpty()) {
                                    GlassSurface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(GlassRadii.Card),
                                        tier = GlassTier.UltraThin
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 18.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.FavoriteBorder,
                                                contentDescription = null,
                                                tint = palette.accent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = "No favorites saved yet. Tap the heart on any wallpaper to pin it here.",
                                                color = palette.textSecondary,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        topFavorites.forEach { wallpaper ->
                                            MiniWallpaperTile(
                                                wallpaper = wallpaper,
                                                modifier = Modifier.weight(1f),
                                                onClick = { selectedWallpaper = wallpaper },
                                                onApply = { selectedWallpaper = wallpaper; showApplyDialog = true },
                                                onFavourite = { handleFavorite(wallpaper) },
                                                onSavePreset = { handleSavePreset(wallpaper) },
                                                onRename = { newTitle -> handleRename(wallpaper, newTitle) },
                                                onRemove = { handleRemove(wallpaper) },
                                                favourite = metadata.isFavorite(wallpaper.file.name)
                                            )
                                        }
                                        if (topFavorites.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                            item {
                                GlassSectionHeader(
                                    title = "Recently added",
                                    subtitle = if (recent.isEmpty()) null else "Latest imports",
                                    trailing = {
                                        GlassTextButton(
                                            text = "Library",
                                            onClick = { tab = "Library"; filter = "All" }
                                        )
                                    }
                                )
                                Spacer(Modifier.height(10.dp))
                                val topRecent = recent.take(2)
                                if (topRecent.isEmpty()) {
                                    GlassSurface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(GlassRadii.Card),
                                        tier = GlassTier.UltraThin
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 18.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PhotoLibrary,
                                                contentDescription = null,
                                                tint = palette.accent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = "Import a wallpaper to get started.",
                                                color = palette.textSecondary,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            GlassButton(
                                                text = "Import",
                                                height = 38.dp,
                                                enabled = !isImporting,
                                                contentPadding = PaddingValues(horizontal = 14.dp),
                                                onClick = {
                                                    galleryLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        topRecent.forEach { wallpaper ->
                                            MiniWallpaperTile(
                                                wallpaper = wallpaper,
                                                modifier = Modifier.weight(1f),
                                                onClick = { selectedWallpaper = wallpaper },
                                                onApply = { selectedWallpaper = wallpaper; showApplyDialog = true },
                                                onFavourite = { handleFavorite(wallpaper) },
                                                onSavePreset = { handleSavePreset(wallpaper) },
                                                onRename = { newTitle -> handleRename(wallpaper, newTitle) },
                                                onRemove = { handleRemove(wallpaper) },
                                                favourite = metadata.isFavorite(wallpaper.file.name)
                                            )
                                        }
                                        if (topRecent.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    "Library" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Spacer(Modifier.height(4.dp))
                            GlassSectionHeader(
                                title = "Your library",
                                subtitle = "${filteredWallpapers.size} shown",
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        GlassBadge(text = "${wallpapers.size} saved")
                                        GlassIconButton(
                                            onClick = {
                                                galleryLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                                )
                                            },
                                            enabled = !isImporting,
                                            icon = Icons.Outlined.Add,
                                            contentDescription = "Import wallpaper",
                                            size = 40.dp,
                                            tintOverride = palette.accent.copy(alpha = 0.9f),
                                            iconTint = palette.onAccent
                                        )
                                    }
                                }
                            )
                            Spacer(Modifier.height(12.dp))
                            GlassSearchField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = "Search your wallpapers",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (listOf("All", "Favorites", "Photos", "Animated", "Presets") +
                                    WallpaperMetadataStore.CATEGORIES).distinct().forEach { option ->
                                    GlassFilterChip(
                                        label = if (option == "Favorites") favouritesLabel else option,
                                        selected = filter == option,
                                        onClick = { filter = option }
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            if (filteredWallpapers.isEmpty()) {
                                EmptyLibrary(
                                    isImporting = isImporting,
                                    isFiltered = wallpapers.isNotEmpty(),
                                    onImport = {
                                        galleryLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    onResetFilter = { filter = "All"; searchQuery = "" },
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = navBottomClearance)
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 152.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(bottom = navBottomClearance),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(filteredWallpapers, key = { it.file.name }) { wallpaper ->
                                        WallpaperTile(
                                            wallpaper = wallpaper,
                                            favorite = metadata.isFavorite(wallpaper.file.name),
                                            onClick = { selectedWallpaper = wallpaper },
                                            onFavorite = { handleFavorite(wallpaper) },
                                            onApply = { selectedWallpaper = wallpaper; showApplyDialog = true },
                                            onSavePreset = { handleSavePreset(wallpaper) },
                                            onRename = { newTitle -> handleRename(wallpaper, newTitle) },
                                            onRemove = { handleRemove(wallpaper) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "Discover" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Spacer(Modifier.height(4.dp))
                            GlassSectionHeader(
                                title = "Discover",
                                subtitle = "Fresh wallpapers selected for you",
                                trailing = {
                                    GlassIconButton(
                                        onClick = {
                                            selectedDiscoverTopic = "For You"
                                            loadDiscover(topicQuery = null, advanceBatch = true)
                                        },
                                        enabled = hasInternet && !isDiscoverLoading,
                                        icon = Icons.Outlined.Refresh,
                                        contentDescription = "Refresh Discover",
                                        size = 42.dp,
                                        tier = GlassTier.Regular
                                    )
                                }
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                discoverTopicPairs.forEach { (label, query) ->
                                    GlassFilterChip(
                                        label = label,
                                        selected = selectedDiscoverTopic == label,
                                        onClick = {
                                            selectedDiscoverTopic = label
                                            loadDiscover(topicQuery = query, advanceBatch = query == null)
                                        }
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            when {
                                !hasInternet -> GlassEmptyState(
                                    icon = Icons.Outlined.CloudOff,
                                    title = "Offline right now",
                                    subtitle = "Connect to the internet to discover fresh wallpapers from across the web.",
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = navBottomClearance)
                                )
                                isDiscoverLoading && discoverResults.isEmpty() -> GlassLoadingGrid(
                                    modifier = Modifier.weight(1f),
                                    count = 10,
                                    contentPadding = PaddingValues(bottom = navBottomClearance)
                                )
                                discoverResults.isEmpty() -> GlassEmptyState(
                                    icon = Icons.Outlined.Explore,
                                    title = "Nothing here yet",
                                    subtitle = "No images are available right now. Try refreshing or switching topics.",
                                    actionLabel = "Refresh",
                                    actionEnabled = hasInternet && !isDiscoverLoading,
                                    onAction = { loadDiscover(topicQuery = null, advanceBatch = true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = navBottomClearance)
                                )
                                else -> LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 152.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(bottom = navBottomClearance),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(discoverResults, key = { it.id }) { result ->
                                        OnlineSearchTile(
                                            result = result,
                                            downloading = downloadingId == "discover-${result.id}",
                                            favorite = metadata.isOnlineFavorite(result.id),
                                            onFavorite = {
                                                metadata.setOnlineFavorite(result.id, !metadata.isOnlineFavorite(result.id))
                                                favoriteVersion++
                                            },
                                            onDownload = {
                                                if (downloadingId == null) scope.launch {
                                                    downloadingId = "discover-${result.id}"
                                                    runCatching { storage.downloadSearchResult(result) }
                                                        .onSuccess { saved ->
                                                            metadata.autoCategorize(saved.file.name, result.title)
                                                            refreshLibrary()
                                                            snackbarHostState.showSnackbar("Saved to your library")
                                                        }
                                                        .onFailure { snackbarHostState.showSnackbar(it.message ?: "Download failed") }
                                                    downloadingId = null
                                                }
                                            },
                                            onUseAsWallpaper = {
                                                if (downloadingId == null) scope.launch {
                                                    downloadingId = "discover-${result.id}"
                                                    runCatching { storage.downloadSearchResult(result, allowDuplicate = false) }
                                                        .onSuccess { downloaded ->
                                                            refreshLibrary()
                                                            deleteAfterApply = true
                                                            selectedWallpaper = downloaded
                                                            showApplyDialog = true
                                                        }
                                                        .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't download wallpaper") }
                                                    downloadingId = null
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "Presets" -> {
                        val userPresets = wallpapers.filter { !it.isPreset && metadata.isPreset(it.file.name) }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Spacer(Modifier.height(4.dp))
                            GlassSectionHeader(
                                title = "Presets",
                                subtitle = "One-tap wallpapers synced with your widget",
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (userPresets.isNotEmpty()) {
                                            GlassBadge(text = "${userPresets.size}")
                                        }
                                        GlassIconButton(
                                            onClick = { showAddPresetDialog = true },
                                            icon = Icons.Outlined.Add,
                                            contentDescription = "Add Preset",
                                            size = 42.dp,
                                            tintOverride = palette.accent.copy(alpha = 0.9f),
                                            iconTint = palette.onAccent
                                        )
                                    }
                                }
                            )
                            Spacer(Modifier.height(12.dp))
                            if (userPresets.isEmpty()) {
                                GlassEmptyState(
                                    icon = Icons.Outlined.Bookmarks,
                                    title = "No presets yet",
                                    subtitle = "Pin your favourite wallpapers here for quick switching and home-screen widget access.",
                                    actionLabel = "Add Preset",
                                    onAction = { showAddPresetDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = navBottomClearance)
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 152.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(bottom = navBottomClearance),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(userPresets, key = { it.file.name }) { wallpaper ->
                                        PresetTile(
                                            wallpaper = wallpaper,
                                            onApply = {
                                                if (wallpaper.isAnimated) {
                                                    runCatching { liveLauncher.launch(wallpaper.file) }
                                                        .onFailure { scope.launch { snackbarHostState.showSnackbar(it.message ?: "Couldn't open live wallpaper") } }
                                                } else {
                                                    val destination = when (applyPresetTo) {
                                                        "home" -> WallpaperDestination.HOME
                                                        "lock" -> WallpaperDestination.LOCK
                                                        "both" -> WallpaperDestination.BOTH
                                                        else -> null
                                                    }
                                                    if (destination == null) {
                                                        selectedWallpaper = wallpaper
                                                        showApplyDialog = true
                                                    } else {
                                                        applyWallpaper(scope, applier, wallpaper, destination, snackbarHostState) { }
                                                    }
                                                }
                                            },
                                            onRemove = {
                                                metadata.setPreset(wallpaper.file.name, false)
                                                PresetsWidgetProvider.refresh(context)
                                                favoriteVersion++
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Spacer(Modifier.height(4.dp))
                            GlassSectionHeader(
                                title = "Search results",
                                subtitle = if (onlineResults.isNotEmpty()) "${onlineResults.size} results for “$onlineQuery”" else "Online artwork search"
                            )
                            Spacer(Modifier.height(12.dp))
                            when {
                                !hasInternet -> GlassEmptyState(
                                    icon = Icons.Outlined.CloudOff,
                                    title = "No internet connection",
                                    subtitle = "Connect to the internet to search for wallpapers online.",
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = 28.dp)
                                )
                                isSearchingOnline && onlineResults.isEmpty() -> GlassLoadingGrid(
                                    modifier = Modifier.weight(1f),
                                    count = 8,
                                    contentPadding = PaddingValues(bottom = 28.dp)
                                )
                                onlineResults.isEmpty() -> GlassEmptyState(
                                    icon = Icons.Outlined.ImageSearch,
                                    title = "Find something striking",
                                    subtitle = "Search for nature, space, abstract art, anime, or minimalist wallpapers.",
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = 28.dp)
                                )
                                else -> {
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = 152.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(bottom = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(onlineResults, key = { it.id }) { result ->
                                            OnlineSearchTile(
                                                result = result,
                                                downloading = downloadingId == "search-${result.id}",
                                                favorite = metadata.isOnlineFavorite(result.id),
                                                onFavorite = {
                                                    metadata.setOnlineFavorite(result.id, !metadata.isOnlineFavorite(result.id))
                                                    favoriteVersion++
                                                },
                                                onDownload = {
                                                    if (downloadingId == null) scope.launch {
                                                        downloadingId = "search-${result.id}"
                                                        runCatching { storage.downloadSearchResult(result) }
                                                            .onSuccess {
                                                                refreshLibrary()
                                                                snackbarHostState.showSnackbar("Saved to your library")
                                                            }
                                                            .onFailure { snackbarHostState.showSnackbar(it.message ?: "Download failed") }
                                                        downloadingId = null
                                                    }
                                                },
                                                onUseAsWallpaper = {
                                                    if (downloadingId == null) scope.launch {
                                                        downloadingId = "search-${result.id}"
                                                        runCatching { storage.downloadSearchResult(result, allowDuplicate = false) }
                                                            .onSuccess { downloaded ->
                                                                refreshLibrary()
                                                                deleteAfterApply = true
                                                                selectedWallpaper = downloaded
                                                                showApplyDialog = true
                                                            }
                                                            .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't download wallpaper") }
                                                        downloadingId = null
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    GlassButton(
                                        text = if (isSearchingOnline) "Loading…" else "Load more",
                                        primary = false,
                                        loading = isSearchingOnline,
                                        enabled = hasInternet && !isSearchingOnline,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .navigationBarsPadding()
                                            .padding(bottom = 12.dp),
                                        onClick = {
                                            if (!isSearchingOnline) scope.launch {
                                                isSearchingOnline = true
                                                val nextPage = onlinePage + 1
                                                runCatching { OnlineWallpaperSearch().search(onlineQuery, page = nextPage) }
                                                    .onSuccess { more ->
                                                        if (more.isNotEmpty()) {
                                                            onlineResults = (onlineResults + more).distinctBy { it.id }
                                                            onlinePage = nextPage
                                                        } else snackbarHostState.showSnackbar("No more results for this search")
                                                    }
                                                    .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't load more results") }
                                                isSearchingOnline = false
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Snackbar sitting cleanly above the navigation bar
        GlassSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(
                    if (showFloatingNav) Modifier.navigationBarsPadding().padding(bottom = 86.dp)
                    else Modifier.navigationBarsPadding().padding(bottom = 18.dp)
                )
        )

        // Floating Liquid Glass Navigation Bar
        AnimatedVisibility(
            visible = showFloatingNav,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(220)),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FloatingGlassNavBar(
                destinations = navDestinations,
                selectedId = tab,
                onSelect = { destination ->
                    showSearchScreen = false
                    tab = destination
                }
            )
        }

        // Update Downloading Blocking Glass Overlay
        if (isDownloadingUpdate) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1000f)
                    .background(palette.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* Intentionally consume taps while preparing the installer. */ }
                    ),
                contentAlignment = Alignment.Center
            ) {
                GlassSurface(
                    shape = RoundedCornerShape(GlassRadii.Dialog),
                    tier = GlassTier.Elevated,
                    elevation = 28.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.padding(horizontal = 36.dp, vertical = 30.dp)
                    ) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(46.dp)
                        )
                        Text(
                            text = "Processing" + ".".repeat(processingDots),
                            color = palette.textPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    // Language Onboarding Dialog
    if (languagePreference.isBlank()) {
        GlassDialog(
            onDismissRequest = {
                languagePreference = "en-GB"
                settings.edit { putString("language_preference", "en-GB") }
            },
            showCloseButton = false
        ) {
            GlassSurface(
                modifier = Modifier.size(54.dp),
                shape = CircleShape,
                tier = GlassTier.Regular,
                tintOverride = palette.accent.copy(alpha = 0.2f),
                elevation = 0.dp
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Choose your language",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "You can change this later in General settings.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(availableLanguages) { (code, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GlassRadii.Control))
                            .background(palette.glassThin)
                            .clickable {
                                languagePreference = code
                                settings.edit { putString("language_preference", code) }
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary
                        )
                        GlassBadge(text = code)
                    }
                }
            }
        }
    }

    // Add Preset Bottom Sheet
    if (showAddPresetDialog) {
        val availableToSave = wallpapers.filterNot { it.isPreset || metadata.isPreset(it.file.name) }
        GlassBottomSheet(onDismissRequest = { showAddPresetDialog = false }) {
            Text(
                text = "Add a preset",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Choose a wallpaper from your library or import directly from your gallery.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            GlassButton(
                text = "Import from gallery",
                leadingIcon = Icons.Outlined.PhotoLibrary,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    importingForPresets = true
                    showAddPresetDialog = false
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                }
            )
            if (availableToSave.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                GlassDivider()
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(availableToSave, key = { it.file.name }) { wallpaper ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(GlassRadii.Control))
                                .background(palette.glassThin)
                                .clickable {
                                    metadata.setPreset(wallpaper.file.name, true)
                                    PresetsWidgetProvider.refresh(context)
                                    favoriteVersion++
                                    showAddPresetDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AsyncImage(
                                model = wallpaper.thumbnail,
                                contentDescription = wallpaper.title,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = wallpaper.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (wallpaper.isAnimated) "Animated" else "Photo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textTertiary
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassButton(
                text = "Done",
                primary = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = { showAddPresetDialog = false }
            )
        }
    }

    // Wallpaper Preview & Detail Glass Dialog
    if (!showApplyDialog) selectedWallpaper?.let { wallpaper ->
        val isFav = metadata.isFavorite(wallpaper.file.name)
        GlassDialog(
            onDismissRequest = { selectedWallpaper = null; showApplyDialog = false; deleteAfterApply = false },
            maxWidth = 400.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.76f)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = wallpaper.thumbnail,
                    contentDescription = wallpaper.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                GlassBadge(
                    text = if (wallpaper.isAnimated) "Live" else "Static",
                    leadingIcon = if (wallpaper.isAnimated) Icons.Outlined.PlayCircle else Icons.Outlined.Wallpaper,
                    containerColor = palette.imageBadgeFill,
                    contentColor = Color.White,
                    borderColor = palette.imageBadgeBorder,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
                GlassIconButton(
                    onClick = { handleFavorite(wallpaper) },
                    icon = if (isFav) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFav) "Remove from Favorites" else "Save to Favorites",
                    size = 40.dp,
                    iconSize = 20.dp,
                    tintOverride = palette.imageBadgeFill,
                    iconTint = if (isFav) Color(0xFFFF6B8A) else Color.White,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = wallpaper.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (wallpaper.isAnimated) "Animated wallpaper" else "Static wallpaper",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(GlassRadii.Pill))
                            .background(palette.glassThin)
                            .clickable { showCategoryMenu = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = metadata.category(wallpaper.file.name),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary
                        )
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    GlassDropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false }
                    ) {
                        WallpaperMetadataStore.CATEGORIES.forEach { category ->
                            val selected = metadata.category(wallpaper.file.name) == category
                            GlassDropdownMenuItem(
                                text = category,
                                selected = selected,
                                leadingIcon = if (selected) Icons.Outlined.Check else null,
                                onClick = {
                                    metadata.setCategory(wallpaper.file.name, category)
                                    favoriteVersion++
                                    showCategoryMenu = false
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    text = "Close",
                    primary = false,
                    onClick = { selectedWallpaper = null; showApplyDialog = false; deleteAfterApply = false },
                    modifier = Modifier.weight(0.42f)
                )
                GlassButton(
                    text = if (wallpaper.isAnimated) "Preview live" else "Apply",
                    leadingIcon = if (wallpaper.isAnimated) Icons.Outlined.PlayCircle else Icons.Outlined.Wallpaper,
                    onClick = {
                        if (wallpaper.isAnimated) {
                            runCatching { liveLauncher.launch(wallpaper.file) }
                                .onSuccess { selectedWallpaper = null }
                                .onFailure { scope.launch { snackbarHostState.showSnackbar(it.message ?: "Couldn't open live preview") } }
                        } else showApplyDialog = true
                    },
                    modifier = Modifier.weight(0.58f)
                )
            }
        }
    }

    fun startUpdateDownload(update: ArkaUpdate) {
        if (isDownloadingUpdate) return
        // Set this synchronously so the blocking overlay appears on the very
        // next frame, before the download manager is enqueued.
        isDownloadingUpdate = true
        scope.launch {
            try {
                ArkaUpdateManager.downloadAndInstall(context, update)
            } catch (error: Exception) {
                snackbarHostState.showSnackbar(error.message ?: "Couldn't download update")
            } finally {
                isDownloadingUpdate = false
            }
        }
    }

    // Update Available Dialog
    if (updateDialogVisible && availableUpdate != null) {
        val update = availableUpdate!!
        GlassDialog(onDismissRequest = { updateDialogVisible = false }) {
            GlassBadge(
                text = update.displayVersion + if (update.isPrerelease) " • EXPERIMENTAL" else " • STABLE",
                containerColor = if (update.isPrerelease) palette.dangerContainer else palette.accent.copy(alpha = 0.22f),
                contentColor = if (update.isPrerelease) palette.danger else palette.accent,
                borderColor = if (update.isPrerelease) palette.danger.copy(alpha = 0.5f) else palette.accent.copy(alpha = 0.5f),
                leadingIcon = Icons.Outlined.SystemUpdate
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Update Available",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "A new version of Arka is ready to install. Would you like to update now?",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            if (update.releaseNotes.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 140.dp),
                    shape = RoundedCornerShape(18.dp),
                    tier = GlassTier.UltraThin,
                    elevation = 0.dp
                ) {
                    Text(
                        text = update.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    text = "Later",
                    primary = false,
                    onClick = {
                        dismissedUpdateBuild = update.buildNumber
                        updateDialogVisible = false
                    },
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = if (isDownloadingUpdate) "Downloading…" else "Update",
                    loading = isDownloadingUpdate,
                    enabled = !isDownloadingUpdate,
                    onClick = {
                        updateDialogVisible = false
                        if (update.isPrerelease) experimentalWarningVisible = true
                        else startUpdateDownload(update)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            GlassTextButton(
                text = "Skip this version",
                color = palette.textTertiary,
                onClick = {
                    settings.edit { putInt("skipped_update_build", update.buildNumber) }
                    updateDialogVisible = false
                }
            )
        }
    }

    // Experimental Update Warning Dialog
    if (experimentalWarningVisible && availableUpdate?.isPrerelease == true) {
        val update = availableUpdate!!
        GlassDialog(onDismissRequest = { experimentalWarningVisible = false }) {
            GlassSurface(
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                tier = GlassTier.Regular,
                tintOverride = palette.dangerContainer,
                elevation = 0.dp
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = palette.danger,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Experimental Build",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.danger,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "The update you're about to download is experimental and may break some app functions or cause unexpected issues.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    text = "Cancel",
                    primary = false,
                    onClick = { experimentalWarningVisible = false },
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = "Continue",
                    danger = true,
                    enabled = !isDownloadingUpdate,
                    onClick = {
                        experimentalWarningVisible = false
                        startUpdateDownload(update)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // What's New Dialog
    if (showWhatsNew) {
        GlassDialog(onDismissRequest = { showWhatsNew = false }) {
            GlassBadge(
                text = "v${BuildConfig.VERSION_NAME}",
                leadingIcon = Icons.Rounded.AutoAwesome,
                containerColor = palette.accent.copy(alpha = 0.22f),
                contentColor = palette.accent,
                borderColor = palette.accent.copy(alpha = 0.45f)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "What's new in Arka",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Highlights from the latest update.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    "Complete Liquid Glass redesign across every screen, dialog, sheet, and widget configurator.",
                    "Floating translucent navigation bar with spring-animated lens selection.",
                    "Preset widget tiles give individual press feedback when selected.",
                    "Photo Frame widget picker features an Arka-style preview artwork.",
                    "In-app updates include a processing overlay and experimental-build warnings."
                ).forEach { note ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.glassThin)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(17.dp)
                        )
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            GlassButton(
                text = "Got it",
                modifier = Modifier.fillMaxWidth(),
                onClick = { showWhatsNew = false }
            )
        }
    }

    LaunchedEffect(isDownloadingUpdate) {
        if (isDownloadingUpdate) {
            processingDots = 0
            while (isDownloadingUpdate) {
                delay(450)
                processingDots = (processingDots + 1) % 4
            }
        } else {
            processingDots = 0
        }
    }

    // Apply Wallpaper Destination Bottom Sheet
    if (showApplyDialog && selectedWallpaper != null) {
        GlassBottomSheet(onDismissRequest = { showApplyDialog = false; deleteAfterApply = false }) {
            Text(
                text = "Apply wallpaper",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Where would you like to use this wallpaper?",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            val destinations = listOf(
                Triple("Home screen", Icons.Outlined.Home, WallpaperDestination.HOME),
                Triple("Lock screen", Icons.Outlined.Lock, WallpaperDestination.LOCK),
                Triple("Home & Lock screen", Icons.Outlined.Smartphone, WallpaperDestination.BOTH)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                destinations.forEach { (label, icon, destination) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(
                                shape = RoundedCornerShape(GlassRadii.Control),
                                tier = GlassTier.Regular,
                                elevation = 2.dp
                            )
                            .clickable {
                                val wallpaper = selectedWallpaper ?: return@clickable
                                applyWallpaper(scope, applier, wallpaper, destination, snackbarHostState) {
                                    showApplyDialog = false
                                    selectedWallpaper = null
                                    if (deleteAfterApply) {
                                        deleteAfterApply = false
                                        scope.launch {
                                            runCatching {
                                                storage.deleteWallpaper(wallpaper.file)
                                                metadata.remove(wallpaper.file.name)
                                                refreshLibrary()
                                            }.onFailure {
                                                snackbarHostState.showSnackbar("Wallpaper applied, but its temporary download couldn't be removed")
                                            }
                                        }
                                    }
                                }
                            }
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
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            GlassButton(
                text = "Cancel",
                primary = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = { showApplyDialog = false; deleteAfterApply = false }
            )
        }
    }
}

@Composable
private fun EmptyLibrary(
    isImporting: Boolean,
    isFiltered: Boolean,
    onImport: () -> Unit,
    onResetFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassEmptyState(
        icon = if (isFiltered) Icons.Outlined.ImageSearch else Icons.Outlined.PhotoLibrary,
        title = if (isFiltered) "Nothing found" else "A blank canvas",
        subtitle = if (isFiltered) "Try another filter or clear your search query." else "Import a wallpaper to start building your library.",
        actionLabel = if (isFiltered) "Clear filters" else if (isImporting) "Importing…" else "Choose a wallpaper",
        actionEnabled = !isImporting,
        onAction = if (isFiltered) onResetFilter else onImport,
        modifier = modifier
    )
}

@Composable
private fun WallpaperTile(
    wallpaper: StoredWallpaper,
    favorite: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onApply: () -> Unit,
    onSavePreset: () -> Unit,
    onRename: (String) -> Unit,
    onRemove: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember(wallpaper.file.name) { mutableStateOf(wallpaper.title) }
    val interactionSource = remember { MutableInteractionSource() }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(GlassRadii.Tile),
        tier = GlassTier.Thin
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.78f)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(GlassRadii.InnerMedia))
                    .glassPressScale(interactionSource, pressedScale = 0.97f)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LiquidGlassPressIndication(Color.White),
                        onClick = onClick
                    )
            ) {
                AsyncImage(
                    model = wallpaper.thumbnail,
                    contentDescription = wallpaper.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent)
                            )
                        )
                )
                if (wallpaper.isAnimated || wallpaper.isPreset) {
                    GlassBadge(
                        text = if (wallpaper.isAnimated) "Live" else "Built-in",
                        leadingIcon = if (wallpaper.isAnimated) Icons.Outlined.PlayCircle else Icons.Outlined.AutoAwesome,
                        containerColor = palette.imageBadgeFill,
                        contentColor = Color.White,
                        borderColor = palette.imageBadgeBorder,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    )
                }
                GlassIconButton(
                    onClick = onFavorite,
                    icon = if (favorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (favorite) "Remove from Favorites" else "Save to Favorites",
                    size = 34.dp,
                    iconSize = 18.dp,
                    tintOverride = palette.imageBadgeFill,
                    iconTint = if (favorite) Color(0xFFFF6B8A) else Color.White,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 2.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = wallpaper.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            wallpaper.isPreset -> "Preinstalled"
                            wallpaper.isAnimated -> "Animated"
                            else -> "Photo"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary,
                        maxLines = 1
                    )
                }
                Box {
                    GlassIconButton(
                        onClick = { menuExpanded = true },
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = "Wallpaper options",
                        size = 34.dp,
                        iconSize = 18.dp,
                        tier = GlassTier.UltraThin,
                        elevation = 0.dp
                    )
                    GlassDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        GlassDropdownMenuItem(
                            text = "Apply",
                            leadingIcon = Icons.Outlined.Wallpaper,
                            onClick = { menuExpanded = false; onApply() }
                        )
                        GlassDropdownMenuItem(
                            text = "Rename",
                            leadingIcon = Icons.Outlined.Edit,
                            enabled = !wallpaper.isPreset,
                            onClick = { menuExpanded = false; showRename = true }
                        )
                        GlassDropdownMenuItem(
                            text = "Save to Presets",
                            leadingIcon = Icons.Outlined.BookmarkAdd,
                            onClick = { menuExpanded = false; onSavePreset() }
                        )
                        GlassDropdownMenuItem(
                            text = if (favorite) "Remove from Favourites" else "Favourite",
                            leadingIcon = if (favorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            onClick = { menuExpanded = false; onFavorite() }
                        )
                        if (!wallpaper.isPreset) {
                            GlassDivider(Modifier.padding(vertical = 4.dp))
                            GlassDropdownMenuItem(
                                text = "Remove",
                                leadingIcon = Icons.Outlined.DeleteOutline,
                                destructive = true,
                                onClick = { menuExpanded = false; onRemove() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRename) {
        GlassDialog(onDismissRequest = { showRename = false }) {
            Text(
                text = "Rename wallpaper",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            GlassTextField(
                value = renameText,
                onValueChange = { renameText = it },
                label = "Wallpaper name"
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    text = "Cancel",
                    primary = false,
                    height = 46.dp,
                    modifier = Modifier.weight(1f),
                    onClick = { showRename = false }
                )
                GlassButton(
                    text = "Save",
                    enabled = renameText.isNotBlank(),
                    height = 46.dp,
                    modifier = Modifier.weight(1f),
                    onClick = { showRename = false; onRename(renameText.trim()) }
                )
            }
        }
    }
}

@Composable
private fun OnlineSearchTile(
    result: OnlineWallpaperResult,
    downloading: Boolean,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onDownload: () -> Unit,
    onUseAsWallpaper: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var menuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val imageRequest = remember(result.previewUrl) {
        ImageRequest.Builder(context)
            .data(result.previewUrl)
            .crossfade(true)
            .setHeader("User-Agent", "ArkaAndroid/0.8 (wallpaper previews; https://github.com/xxSwar4jxx/kosmos)")
            .setHeader("Accept", "image/avif,image/webp,image/*,*/*;q=0.8")
            .build()
    }
    val shimmer = GlassShimmerBrush()

    GlassCard(
        shape = RoundedCornerShape(GlassRadii.Tile),
        tier = GlassTier.Thin
    ) {
        Column(Modifier.padding(7.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.82f)
                    .clip(RoundedCornerShape(GlassRadii.InnerMedia))
            ) {
                SubcomposeAsyncImage(
                    model = imageRequest,
                    contentDescription = result.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    loading = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(shimmer)
                        )
                    },
                    error = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(palette.glassThin),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Preview unavailable",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textTertiary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    },
                    success = { SubcomposeAsyncImageContent() }
                )
                GlassIconButton(
                    onClick = onFavorite,
                    icon = if (favorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (favorite) "Remove from Favorites" else "Favourite",
                    size = 32.dp,
                    iconSize = 16.dp,
                    tintOverride = palette.imageBadgeFill,
                    iconTint = if (favorite) Color(0xFFFF6B8A) else Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    GlassIconButton(
                        onClick = { menuExpanded = true },
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = "Image options",
                        size = 32.dp,
                        iconSize = 17.dp,
                        tintOverride = palette.imageBadgeFill,
                        iconTint = Color.White
                    )
                    GlassDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        GlassDropdownMenuItem(
                            text = if (favorite) "Remove from Favorites" else "Favourite",
                            leadingIcon = if (favorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            onClick = { menuExpanded = false; onFavorite() }
                        )
                        GlassDropdownMenuItem(
                            text = "Save to library",
                            leadingIcon = Icons.Outlined.FileDownload,
                            enabled = !downloading,
                            onClick = { menuExpanded = false; onDownload() }
                        )
                        GlassDropdownMenuItem(
                            text = "Use as wallpaper",
                            leadingIcon = Icons.Outlined.Wallpaper,
                            enabled = !downloading,
                            onClick = { menuExpanded = false; onUseAsWallpaper() }
                        )
                    }
                }
            }
            Column(Modifier.padding(horizontal = 5.dp, vertical = 8.dp)) {
                Text(
                    text = result.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = result.creator,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = result.license,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    GlassIconButton(
                        onClick = onDownload,
                        enabled = !downloading,
                        icon = Icons.Outlined.FileDownload,
                        contentDescription = "Download wallpaper",
                        size = 38.dp,
                        iconSize = 18.dp,
                        shape = RoundedCornerShape(GlassRadii.Pill),
                        tier = GlassTier.Regular,
                        modifier = Modifier.weight(1f)
                    )
                    GlassButton(
                        text = if (downloading) "…" else "Apply",
                        loading = downloading,
                        enabled = !downloading,
                        height = 38.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        onClick = onUseAsWallpaper,
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogueTile(
    item: CatalogItem,
    downloading: Boolean,
    onDownload: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var menuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val previewRequest = remember(item.previewUrl) {
        ImageRequest.Builder(context)
            .data(item.previewUrl)
            .crossfade(true)
            .setHeader("User-Agent", "ArkaAndroid/0.8 (catalogue previews; https://github.com/xxSwar4jxx/kosmos)")
            .setHeader("Accept", "image/avif,image/webp,image/*,*/*;q=0.8")
            .build()
    }
    GlassCard(
        shape = RoundedCornerShape(GlassRadii.Tile),
        tier = GlassTier.Thin
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box {
                SubcomposeAsyncImage(
                    model = previewRequest,
                    contentDescription = item.title,
                    modifier = Modifier
                        .size(width = 104.dp, height = 140.dp)
                        .clip(RoundedCornerShape(GlassRadii.InnerMedia)),
                    contentScale = ContentScale.Crop,
                    loading = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(palette.glassThin),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.accent) }
                    },
                    error = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(palette.glassThin),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Preview unavailable",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textTertiary,
                                textAlign = TextAlign.Center
                            )
                        }
                    },
                    success = { SubcomposeAsyncImageContent() }
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    GlassIconButton(
                        onClick = { menuExpanded = true },
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = "Image options",
                        size = 30.dp,
                        iconSize = 16.dp,
                        tintOverride = palette.imageBadgeFill,
                        iconTint = Color.White
                    )
                    GlassDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        GlassDropdownMenuItem(
                            text = "Save to library",
                            leadingIcon = Icons.Outlined.FileDownload,
                            enabled = !downloading,
                            onClick = { menuExpanded = false; onDownload() }
                        )
                    }
                }
            }
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    GlassBadge(text = item.category)
                    Text(item.creator, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    Text(item.license, style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                }
                Spacer(Modifier.height(10.dp))
                GlassButton(
                    text = "Download",
                    loading = downloading,
                    enabled = !downloading,
                    height = 40.dp,
                    onClick = onDownload
                )
            }
        }
    }
}

private fun applyWallpaper(
    scope: kotlinx.coroutines.CoroutineScope,
    applier: StaticWallpaperApplier,
    wallpaper: StoredWallpaper,
    destination: WallpaperDestination,
    snackbarHostState: SnackbarHostState,
    onApplied: () -> Unit
) {
    scope.launch {
        runCatching { applier.apply(wallpaper.file, destination) }
            .onSuccess {
                onApplied()
                snackbarHostState.showSnackbar("Wallpaper applied")
            }
            .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't apply wallpaper") }
    }
}

private val SUPPORTED_MIME_TYPES = arrayOf(
    "image/jpeg", "image/png", "image/webp", "image/gif", "video/mp4"
)

@Composable
private fun SettingsGroup(
    title: String,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(GlassRadii.Card),
        tier = GlassTier.Thin
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsDropdown(
    title: String,
    selected: String,
    options: List<Pair<String, String>>,
    onSelected: (String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var expanded by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == selected }?.second ?: options.first().second
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textPrimary
        )
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(GlassRadii.Pill))
                    .background(palette.glassRegular)
                    .clickable { expanded = true }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(17.dp)
                )
            }
            GlassDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { (value, optionLabel) ->
                    val isSelected = value == selected
                    GlassDropdownMenuItem(
                        text = optionLabel,
                        selected = isSelected,
                        leadingIcon = if (isSelected) Icons.Outlined.Check else null,
                        onClick = {
                            expanded = false
                            onSelected(value)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsLinkRow(
    label: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(17.dp)
        )
    }
}
