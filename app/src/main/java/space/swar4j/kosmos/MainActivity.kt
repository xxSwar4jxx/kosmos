package space.swar4j.kosmos

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.collect
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.Alignment
import androidx.compose.ui.zIndex
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.material3.OutlinedButton

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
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
            var themeMode by rememberSaveable { mutableStateOf(if (appSettings.getString("theme_mode", "dark") == "light") "light" else "dark") }
            KosmosTheme(themeMode = themeMode) {
                CompositionLocalProvider(LocalIndication provides ArkaPressIndication()) {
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

private class ArkaPressIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): androidx.compose.ui.Modifier.Node =
        ArkaPressNode(interactionSource)

    override fun equals(other: Any?): Boolean = other is ArkaPressIndication
    override fun hashCode(): Int = ArkaPressIndication::class.hashCode()
}

private class ArkaPressNode(
    private val interactionSource: InteractionSource
) : androidx.compose.ui.Modifier.Node(), DrawModifierNode {
    private val scale = androidx.compose.animation.core.Animatable(1f)
    private var animationJob: kotlinx.coroutines.Job? = null

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        animationJob?.cancel()
                        animationJob = coroutineScope.launch {
                            scale.animateTo(0.95f, animationSpec = tween(150))
                        }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        animationJob?.cancel()
                        animationJob = coroutineScope.launch {
                            scale.animateTo(1f, animationSpec = tween(150))
                        }
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val pivot = Offset(size.width / 2f, size.height / 2f)
        val value = scale.value
        drawContext.transform.scale(value, value, pivot)
        drawContent()
        drawContext.transform.scale(1f / value, 1f / value, pivot)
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
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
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
            val skippedBuild = context.getSharedPreferences("arka_settings", android.content.Context.MODE_PRIVATE).getInt("skipped_update_build", -1)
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
    val discoverQueries = remember { listOf("nature landscape", "space nebula", "abstract wallpaper", "anime illustration", "night city architecture", "ocean mountain") }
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
            isDiscoverLoading = true
            try {
                val initialQueries = (0 until 3).map { offset ->
                    discoverQueries[(discoverIndex + offset) % discoverQueries.size]
                }
                val results = coroutineScope {
                    initialQueries.map { query ->
                        async { runCatching { OnlineWallpaperSearch().search(query, page = 1) }.getOrDefault(emptyList()) }
                    }.awaitAll().flatten()
                }.distinctBy { it.downloadUrl.substringBefore('?') }.take(30)
                discoverResults = results
                if (results.isEmpty()) snackbarHostState.showSnackbar("Discover couldn't find images right now. Try Refresh.")
            } finally {
                isDiscoverLoading = false
            }
        }
    }


    val filteredWallpapers = remember(wallpapers, filter, searchQuery, favoriteVersion) { wallpapers.filter { wallpaper ->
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
    } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.background))).padding(padding).padding(horizontal = 20.dp)
        ) {
            if (showSearchScreen) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = { showSearchScreen = false; tab = "Home" }) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                    OutlinedTextField(
                        value = onlineQuery,
                        onValueChange = { onlineQuery = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        enabled = hasInternet && !isSearchingOnline,
                        placeholder = { Text("Search") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { performOnlineSearch() })
                    )
                    IconButton(
                        onClick = { performOnlineSearch() },
                        enabled = hasInternet && onlineQuery.isNotBlank() && !isSearchingOnline
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search")
                    }
                }
            } else {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .arkaGlass(24.dp, 0.58f)
                        .clip(RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(if (themeMode == "light") R.drawable.arka_banner_light else R.drawable.arka_banner),
                        contentDescription = "Arka by ZeroTech",
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.12f)
                                )
                            )
                        )
                    )
                    IconButton(
                        onClick = { showSearchScreen = true; tab = "Search" },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.28f))
                    ) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = "Search wallpapers",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(12.dp))

            if (tab == "Settings") {
                Column(Modifier.weight(1f).fillMaxWidth()) {
                    Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("General", "Content", "About").forEach { section ->
                            FilterChip(selected = settingsSection == section, onClick = { settingsSection = section }, label = { Text(section) })
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (settingsSection == "General") {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                            item {
                                SettingsGroup(title = "Appearance") {
                                    SettingsDropdown(
                                        title = "Theme",
                                        selected = themeMode,
                                        options = listOf("dark" to "Dark", "light" to "Light"),
                                        onSelected = onThemeModeChange
                                    )
                                }
                            }
                            item {
                                SettingsGroup(title = "Language preference") {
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
                                SettingsGroup(title = "Wallpaper behavior") {
                                    SettingsDropdown(
                                        title = "Apply presets to",
                                        selected = applyPresetTo,
                                        options = listOf("home" to "Home screen", "lock" to "Lock screen", "both" to "Both", "ask" to "Ask every time"),
                                        onSelected = {
                                            applyPresetTo = it
                                            settings.edit { putString("apply_presets_to", it) }
                                        }
                                    )
                                }
                            }
                            item {
                                SettingsGroup(title = "Library") {
                                    Text("Images selected from your gallery are copied into Arka, so they remain available in your library and presets.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    } else if (settingsSection == "Content") {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                            item {
                                SettingsGroup(title = "Search safety") {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Safe-for-work image search", style = MaterialTheme.typography.titleSmall)
                                            Text("Explicit results are not available in Arka.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        androidx.compose.material3.Switch(checked = true, onCheckedChange = null, enabled = false)
                                    }
                                }
                            }
                            item {
                                SettingsGroup(title = "Preview preferences") {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Blur non-explicit sensitive previews", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Saved preference for a future preview treatment. It does not change search results or image visibility yet.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        androidx.compose.material3.Switch(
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
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                            item {
                                SettingsGroup(title = "Arka") {
                                    Text("Version " + BuildConfig.VERSION_NAME + " (build " + BuildConfig.VERSION_CODE + ")",
                                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { scope.launch { checkForArkaUpdates(showResult = true) } }, enabled = !isCheckingUpdates) {
                                            if (isCheckingUpdates) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                            else Text("Check for updates")
                                        }
                                        availableUpdate?.let { Text(if (it.isPrerelease) "Test build available" else "Stable update available",
                                            style = MaterialTheme.typography.labelSmall) }
                                    }
                                    Text("Arka is a wallpaper engine developed by ZeroTech, built to discover, organize, and apply static and live wallpapers.", style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Choose wallpapers from your gallery, explore online artwork, save favorites, and manage your own presets.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            item {
                                SettingsGroup(title = "ZeroTech") {
                                    Text("ZeroTech is an independent software studio creating thoughtful digital tools and experiences. Arka is one of its projects, built with a focus on expressive design, useful features, and a polished everyday experience.", style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(8.dp))
                                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                                    TextButton(onClick = { uriHandler.openUri("https://swar4j.space") }) { Text("swar4j.space") }
                                    TextButton(onClick = { uriHandler.openUri("https://github.com/xxSwar4jxx") }) { Text("GitHub · @xxSwar4jxx") }
                                    TextButton(onClick = { uriHandler.openUri("https://github.com/xxSwar4jxx/kosmos") }) { Text("Arka source code") }
                                }
                            }
                            item {
                                Text("Arka © ZeroTech", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            } else if (tab == "Home") {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HomeActionCard(
                                title = "Import from gallery",
                                icon = { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null) },
                                modifier = Modifier.weight(1f),
                                enabled = !isImporting,
                                onClick = {
                                    galleryLauncher.launch(
                                        androidx.activity.result.PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                        )
                                    )
                                }
                            )
                            HomeActionCard(
                                title = "Import from files",
                                icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                                modifier = Modifier.weight(1f),
                                enabled = !isImporting,
                                onClick = { importLauncher.launch(SUPPORTED_MIME_TYPES) }
                            )
                            HomeActionCard(
                                title = "Presets",
                                icon = { Icon(Icons.Outlined.Wallpaper, contentDescription = null) },
                                modifier = Modifier.weight(1f),
                                enabled = true,
                                onClick = { tab = "Presets" }
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(favouritesLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = { tab = "Library"; filter = "Favorites" }) { Text("View all") }
                        }
                        val favorites = wallpapers.filter { metadata.isFavorite(it.file.name) }.take(2)
                        if (favorites.isEmpty()) {
                            Text("No favorites saved yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                favorites.forEach { wallpaper ->
                                    MiniWallpaperTile(
                                        wallpaper = wallpaper,
                                        modifier = Modifier.weight(1f),
                                        onClick = { selectedWallpaper = wallpaper },
                                        onApply = { selectedWallpaper = wallpaper; showApplyDialog = true },
                                        onFavourite = {
                                            metadata.setFavorite(wallpaper.file.name, !metadata.isFavorite(wallpaper.file.name))
                                            favoriteVersion++
                                        },
                                        onSavePreset = {
                                            metadata.setPreset(wallpaper.file.name, true)
                                            favoriteVersion++
                                            scope.launch { snackbarHostState.showSnackbar("Saved to Presets") }
                                        },
                                        onRename = { newTitle ->
                                            scope.launch {
                                                runCatching { storage.renameWallpaper(wallpaper.file, newTitle) }
                                                    .onSuccess {
                                                        metadata.rename(wallpaper.file.name, it.file.name)
                                                        refreshLibrary()
                                                        snackbarHostState.showSnackbar("Wallpaper renamed")
                                                    }
                                                    .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't rename wallpaper") }
                                            }
                                        },
                                        onRemove = {
                                            scope.launch {
                                                runCatching {
                                                    storage.deleteWallpaper(wallpaper.file)
                                                    metadata.remove(wallpaper.file.name)
                                                }.onSuccess { refreshLibrary(); snackbarHostState.showSnackbar("Wallpaper removed") }
                                                    .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't remove wallpaper") }
                                            }
                                        },
                                        favourite = metadata.isFavorite(wallpaper.file.name)
                                    )
                                }
                                if (favorites.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Recently added", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { tab = "Library" }) { Text("Library") }
                        }
                        val recent = wallpapers.filterNot { it.file.name.startsWith("preset_") }.take(2)
                        if (recent.isEmpty()) {
                            Text("Import a wallpaper to get started.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                recent.forEach { wallpaper ->
                                    MiniWallpaperTile(
                                        wallpaper = wallpaper,
                                        modifier = Modifier.weight(1f),
                                        onClick = { selectedWallpaper = wallpaper },
                                        onApply = { selectedWallpaper = wallpaper; showApplyDialog = true },
                                        onFavourite = {
                                            metadata.setFavorite(wallpaper.file.name, !metadata.isFavorite(wallpaper.file.name))
                                            favoriteVersion++
                                        },
                                        onSavePreset = {
                                            metadata.setPreset(wallpaper.file.name, true)
                                            favoriteVersion++
                                            scope.launch { snackbarHostState.showSnackbar("Saved to Presets") }
                                        },
                                        onRename = { newTitle ->
                                            scope.launch {
                                                runCatching { storage.renameWallpaper(wallpaper.file, newTitle) }
                                                    .onSuccess {
                                                        metadata.rename(wallpaper.file.name, it.file.name)
                                                        refreshLibrary()
                                                        snackbarHostState.showSnackbar("Wallpaper renamed")
                                                    }
                                                    .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't rename wallpaper") }
                                            }
                                        },
                                        onRemove = {
                                            scope.launch {
                                                runCatching {
                                                    storage.deleteWallpaper(wallpaper.file)
                                                    metadata.remove(wallpaper.file.name)
                                                }.onSuccess { refreshLibrary(); snackbarHostState.showSnackbar("Wallpaper removed") }
                                                    .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't remove wallpaper") }
                                            }
                                        },
                                        favourite = metadata.isFavorite(wallpaper.file.name)
                                    )
                                }
                                if (recent.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else if (tab == "Library") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Your library", style = MaterialTheme.typography.titleLarge)
                    Text("${wallpapers.size} saved", color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search your wallpapers") }
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("All", "Favorites", "Photos", "Animated", "Presets") +
                        WallpaperMetadataStore.CATEGORIES).distinct().forEach { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(if (option == "Favorites") favouritesLabel else option) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (filteredWallpapers.isEmpty()) {
                    EmptyLibrary(
                        isImporting = isImporting,
                        isFiltered = wallpapers.isNotEmpty(),
                        onImport = { galleryLauncher.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredWallpapers, key = { it.file.name }) { wallpaper ->
                            WallpaperTile(
                                wallpaper = wallpaper,
                                favorite = metadata.isFavorite(wallpaper.file.name),
                                onClick = { selectedWallpaper = wallpaper },
                                onFavorite = {
                                    metadata.setFavorite(wallpaper.file.name, !metadata.isFavorite(wallpaper.file.name))
                                    favoriteVersion++
                                },
                                onApply = { selectedWallpaper = wallpaper; showApplyDialog = true },
                                onSavePreset = {
                                    metadata.setPreset(wallpaper.file.name, true)
                                    favoriteVersion++
                                    scope.launch { snackbarHostState.showSnackbar("Added to Presets") }
                                },
                                onRename = { newTitle ->
                                    scope.launch {
                                        runCatching { storage.renameWallpaper(wallpaper.file, newTitle) }
                                            .onSuccess {
                                                metadata.rename(wallpaper.file.name, it.file.name)
                                                refreshLibrary()
                                                snackbarHostState.showSnackbar("Wallpaper renamed")
                                            }
                                            .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't rename wallpaper") }
                                    }
                                },
                                onRemove = {
                                    scope.launch {
                                        runCatching {
                                            storage.deleteWallpaper(wallpaper.file)
                                            metadata.remove(wallpaper.file.name)
                                        }.onSuccess { refreshLibrary(); snackbarHostState.showSnackbar("Wallpaper removed") }
                                            .onFailure { snackbarHostState.showSnackbar(it.message ?: "Couldn't remove wallpaper") }
                                    }
                                }
                            )
                        }
                    }
                }
                Button(
                    onClick = { galleryLauncher.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                    enabled = !isImporting,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (isImporting) "Importing…" else "Import wallpaper")
                }
            } else if (tab == "Discover") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Discover", style = MaterialTheme.typography.titleLarge)
                        Text("Fresh wallpapers selected for you", color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(
                        onClick = {
                            if (hasInternet && !isDiscoverLoading) {
                                val nextIndex = (discoverIndex + 1) % discoverQueries.size
                                discoverIndex = nextIndex
                                scope.launch {
                                    isDiscoverLoading = true
                                    try {
                                        val refreshed = coroutineScope {
                                            (0 until 3).map { offset ->
                                                async {
                                                    val query = discoverQueries[(nextIndex + offset) % discoverQueries.size]
                                                    runCatching { OnlineWallpaperSearch().search(query, page = 1) }.getOrDefault(emptyList())
                                                }
                                            }.awaitAll().flatten()
                                        }
                                        val unique = refreshed.distinctBy { it.downloadUrl.substringBefore('?') }
                                        if (unique.isNotEmpty()) {
                                            discoverResults = unique.take(30)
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
                        },
                        enabled = hasInternet && !isDiscoverLoading
                    ) { Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Discover") }
                }
                Spacer(Modifier.height(8.dp))
                when {
                    !hasInternet -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Connect to the internet to discover wallpapers", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    isDiscoverLoading && discoverResults.isEmpty() -> AnimatedGhostWallpaperGrid(Modifier.weight(1f))
                    discoverResults.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No images available right now. Try Refresh.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 16.dp),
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
                                             .onSuccess { saved -> metadata.autoCategorize(saved.file.name, result.title); refreshLibrary(); snackbarHostState.showSnackbar("Saved to your library") }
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
            } else if (tab == "Presets") {
                val userPresets = wallpapers.filter { !it.isPreset && metadata.isPreset(it.file.name) }
                if (userPresets.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No Presets are currently saved", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 12.dp),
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
                Button(
                    onClick = { showAddPresetDialog = true },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Preset")
                }
            } else {
                Text("Search results", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                when {
                    !hasInternet -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No Internet Connection", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("connect to the internet to search for wallpapers",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    isSearchingOnline && onlineResults.isEmpty() -> GhostWallpaperGrid(Modifier.weight(1f))
                    onlineResults.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Search for images and wallpapers on the internet", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                    }
                    else -> {
                        Text("${onlineResults.size} results for “${onlineQuery}”",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 148.dp),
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
                                                .onSuccess { refreshLibrary(); snackbarHostState.showSnackbar("Saved to your library") }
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
                        TextButton(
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
                            },
                            enabled = hasInternet && !isSearchingOnline
                        ) { Text(if (isSearchingOnline) "Loading…" else "Load more") }
                    }
                }
            }
            if (!showSearchScreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.66f))
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Home", "Library", "Discover", "Settings").forEach { destination ->
                        val selected = tab == destination
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.88f) else Color.Transparent)
                                .clickable {
                                    tab = destination
                                }
                                .padding(vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                when (destination) {
                                    "Home" -> "⌂"
                                    "Library" -> "▦"
                                    "Discover" -> "⌕"
                                    "Settings" -> "⚙"
                                    else -> "•"
                                },
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                destination,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (languagePreference.isBlank()) {
        AlertDialog(
            onDismissRequest = {
                languagePreference = "en-GB"
                settings.edit { putString("language_preference", "en-GB") }
            },
            title = { Text("Choose your language") },
            text = {
                Column {
                    Text("Choose your preferred language. You can change this later in General settings.")
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(availableLanguages) { (code, label) ->
                            TextButton(
                                onClick = {
                                    languagePreference = code
                                    settings.edit { putString("language_preference", code) }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(label) }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showAddPresetDialog) {
        AlertDialog(
            onDismissRequest = { showAddPresetDialog = false },
            title = { Text("Add a preset") },
            text = {
                val availableToSave = wallpapers.filterNot { it.isPreset || metadata.isPreset(it.file.name) }
                if (availableToSave.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Choose an image or video from your gallery. Arka will copy it into its own storage and add it to Presets.")
                        TextButton(onClick = {
                            importingForPresets = true
                            showAddPresetDialog = false
                            galleryLauncher.launch(androidx.activity.result.PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageAndVideo
                            ))
                        }) { Text("Import from gallery") }
                    }
                } else {
                    Column {
                        TextButton(onClick = {
                            importingForPresets = true
                            showAddPresetDialog = false
                            galleryLauncher.launch(androidx.activity.result.PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageAndVideo
                            ))
                        }) { Text("Import from gallery") }
                        LazyColumn(Modifier.height(280.dp)) {
                        items(availableToSave, key = { it.file.name }) { wallpaper ->
                            TextButton(
                                onClick = {
                                    metadata.setPreset(wallpaper.file.name, true)
                                    favoriteVersion++
                                    showAddPresetDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(wallpaper.title, maxLines = 1) }
                        }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddPresetDialog = false }) { Text("Done") } }
        )
    }

    if (!showApplyDialog) selectedWallpaper?.let { wallpaper ->
        Dialog(onDismissRequest = { selectedWallpaper = null; showApplyDialog = false; deleteAfterApply = false }) {
            Surface(modifier = Modifier.arkaGlass(26.dp, 0.62f), shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.20f), contentColor = MaterialTheme.colorScheme.onSurface, shadowElevation = 18.dp) {
                Column(Modifier.padding(16.dp)) {
                    AsyncImage(
                        model = wallpaper.thumbnail,
                        contentDescription = wallpaper.title,
                        modifier = Modifier.fillMaxWidth().aspectRatio(0.72f).clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(wallpaper.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (wallpaper.isAnimated) "Animated wallpaper" else "Static wallpaper",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            metadata.setFavorite(wallpaper.file.name, !metadata.isFavorite(wallpaper.file.name))
                            favoriteVersion++
                        }) {
                            Text(if (metadata.isFavorite(wallpaper.file.name)) "★ Saved" else "☆ Save")
                        }
                        Box {
                            TextButton(onClick = { showCategoryMenu = true }) {
                                Text(metadata.category(wallpaper.file.name))
                            }
                            DropdownMenu(
                                expanded = showCategoryMenu,
                                onDismissRequest = { showCategoryMenu = false }
                            ) {
                                WallpaperMetadataStore.CATEGORIES.forEach { category ->
                                    DropdownMenuItem(
                                        text = { Text(category) },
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
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            if (wallpaper.isAnimated) {
                                runCatching { liveLauncher.launch(wallpaper.file) }
                                    .onSuccess { selectedWallpaper = null }
                                    .onFailure { scope.launch { snackbarHostState.showSnackbar(it.message ?: "Couldn't open live preview") } }
                            } else showApplyDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (wallpaper.isAnimated) "Preview live wallpaper" else "Apply wallpaper") }
                    TextButton(onClick = { selectedWallpaper = null; showApplyDialog = false; deleteAfterApply = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Close")
                    }
                }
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

    if (updateDialogVisible && availableUpdate != null) {
        val update = availableUpdate!!
        val releaseKind = if (update.isPrerelease) "PRE-RELEASE" else "STABLE RELEASE"
        ArkaLiquidGlassDialog(onDismissRequest = { updateDialogVisible = false }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.FileDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "Software update",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "A new version of Arka is available",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.46f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                update.displayVersion,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Build ${update.buildNumber}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = if (update.isPrerelease) MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                releaseKind,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = if (update.isPrerelease) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (update.releaseNotes.isNotBlank()) {
                        androidx.compose.material3.HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                        )
                        Text(
                            "RELEASE NOTES",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            update.releaseNotes,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 6,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    updateDialogVisible = false
                    if (update.isPrerelease) experimentalWarningVisible = true
                    else startUpdateDownload(update)
                },
                enabled = !isDownloadingUpdate,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Text(
                    if (isDownloadingUpdate) "Preparing update…" else "Download and install",
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = {
                    settings.edit { putInt("skipped_update_build", update.buildNumber) }
                    updateDialogVisible = false
                }) {
                    Text("Skip this version", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = {
                    dismissedUpdateBuild = update.buildNumber
                    updateDialogVisible = false
                }) {
                    Text("Later", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (experimentalWarningVisible && availableUpdate?.isPrerelease == true) {
        val update = availableUpdate!!
        ArkaLiquidGlassDialog(onDismissRequest = { experimentalWarningVisible = false }) {
            Text(
                "!",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
            Text(
                "Experimental preview",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "You are installing a preview build. It may contain unfinished features or bugs, and behaviour can change before a stable release.",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    experimentalWarningVisible = false
                    startUpdateDownload(update)
                },
                enabled = !isDownloadingUpdate,
                modifier = Modifier.fillMaxWidth(0.72f).align(Alignment.CenterHorizontally),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) { Text("Continue") }
        }
    }

    if (showWhatsNew) {
        ArkaLiquidGlassDialog(onDismissRequest = { showWhatsNew = false }) {
            Text(
                "What's new in Arka",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "A quick look at what changed in this Arka release.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Text("• A completely refreshed liquid-glass interface across the app.", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Text("• Dark and light appearance modes with a calmer, unified colour system.", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Text("• Refined navigation, cards, wallpaper browsing and settings layouts.", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Text("• Reworked update, experimental-build and release-notes experiences.", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Text("• Buttons now respond with a subtle 0.96-scale press animation.", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { showWhatsNew = false },
                modifier = Modifier.fillMaxWidth(0.72f).align(Alignment.CenterHorizontally),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text("Got it") }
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

    if (isDownloadingUpdate) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1000f)
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = { /* Intentionally consume taps while preparing the installer. */ }
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(28.dp))
                    .arkaGlass(28.dp, 0.68f)
                    .arkaShimmer()
                    .padding(horizontal = 34.dp, vertical = 30.dp)
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 4.dp,
                    modifier = Modifier.size(48.dp).arkaShimmer()
                )
                Text(
                    "Processing" + ".".repeat(processingDots),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showApplyDialog && selectedWallpaper != null) {
        AlertDialog(
            onDismissRequest = { showApplyDialog = false; deleteAfterApply = false },
            title = { Text("Apply wallpaper") },
            text = { Text("Where would you like to use this wallpaper?") },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    listOf(
                        "Home screen" to WallpaperDestination.HOME,
                        "Lock screen" to WallpaperDestination.LOCK,
                        "Both" to WallpaperDestination.BOTH
                    ).forEach { (label, destination) ->
                        TextButton(onClick = {
                            val wallpaper = selectedWallpaper ?: return@TextButton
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
                        }) { Text(label) }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showApplyDialog = false; deleteAfterApply = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AnimatedGhostWallpaperGrid(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "ghost-wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Restart),
        label = "ghost-wave-phase"
    )
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 148.dp),
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(12) { index ->
            val wave = (0.5 + 0.5 * sin(phase * 2.0 * PI - index * 0.62)).toFloat()
            Column(
                Modifier.fillMaxWidth()
                    .graphicsLayer { alpha = 0.48f + wave * 0.42f }
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .arkaShimmer()
                    .padding(9.dp)
            ) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(0.82f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).arkaShimmer()
                )
                Spacer(Modifier.height(10.dp))
                Spacer(Modifier.fillMaxWidth(0.76f).height(11.dp)
                    .clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                Spacer(Modifier.height(7.dp))
                Spacer(Modifier.fillMaxWidth(0.48f).height(9.dp)
                    .clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
            }
        }
    }
}

@Composable
private fun EmptyLibrary(
    isImporting: Boolean,
    isFiltered: Boolean,
    onImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                Modifier.size(76.dp).clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) { Text("⊘", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(18.dp))
            Text(if (isFiltered) "Nothing found" else "A blank canvas", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(
                if (isFiltered) "Try another filter or search." else "Import a wallpaper to start building your library.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
            if (!isFiltered) {
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onImport, enabled = !isImporting) {
                    Text(if (isImporting) "Importing…" else "Choose a wallpaper")
                }
            }
        }
    }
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
    var menuExpanded by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember(wallpaper.file.name) { mutableStateOf(wallpaper.title) }
    val pressSource = remember { MutableInteractionSource() }

    Card(
        modifier = Modifier.fillMaxWidth().arkaGlass(20.dp, 0.60f).arkaPressScale(pressSource)
            .clickable(interactionSource = pressSource, indication = null, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            Box {
                AsyncImage(
                    model = wallpaper.thumbnail,
                    contentDescription = wallpaper.title,
                    modifier = Modifier.fillMaxWidth().aspectRatio(0.78f),
                    contentScale = ContentScale.Crop
                )
                TextButton(onClick = onFavorite, modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)) {
                    Text(
                        if (favorite) "★" else "☆",
                        color = if (favorite) Color(0xFFFFC928) else Color(0xFFFFE9C7),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(wallpaper.title, modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Wallpaper options")
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(text = { Text("Apply") }, onClick = { menuExpanded = false; onApply() })
                            DropdownMenuItem(text = { Text("Rename") }, enabled = !wallpaper.isPreset,
                                onClick = { menuExpanded = false; showRename = true })
                            DropdownMenuItem(text = { Text("Save to Presets") }, onClick = { menuExpanded = false; onSavePreset() })
                            DropdownMenuItem(text = { Text(if (favorite) "Remove from Favourites" else "Favourite") },
                                onClick = { menuExpanded = false; onFavorite() })
                            if (!wallpaper.isPreset) {
                                DropdownMenuItem(text = { Text("Remove") }, onClick = { menuExpanded = false; onRemove() })
                            }
                        }
                    }
                }
                Text(
                    when {
                        wallpaper.isPreset -> "Preinstalled"
                        wallpaper.isAnimated -> "Animated"
                        else -> "Photo"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename wallpaper") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Wallpaper name") }
                )
            },
            confirmButton = {
                TextButton(onClick = { showRename = false; onRename(renameText) }, enabled = renameText.isNotBlank()) {
                    Text("Save")
                }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } }
        )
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
    var menuExpanded by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val pressSource = remember { MutableInteractionSource() }
    val imageRequest = remember(result.previewUrl) {
        ImageRequest.Builder(context)
            .data(result.previewUrl)
            .crossfade(true)
            .setHeader("User-Agent", "ArkaAndroid/0.8 (wallpaper previews; https://github.com/xxSwar4jxx/kosmos)")
            .setHeader("Accept", "image/avif,image/webp,image/*,*/*;q=0.8")
            .build()
    }

    Card(
        modifier = Modifier.arkaGlass(20.dp, 0.60f).arkaPressScale(pressSource)
            .clickable(interactionSource = pressSource, indication = null, onClick = onUseAsWallpaper),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(9.dp)) {
            Box {
                SubcomposeAsyncImage(
                    model = imageRequest,
                    contentDescription = result.title,
                    modifier = Modifier.fillMaxWidth().aspectRatio(0.82f).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                    loading = {
                        Column(
                            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant).arkaShimmer().padding(12.dp),
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Spacer(Modifier.fillMaxWidth(0.76f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)))
                            Spacer(Modifier.height(8.dp))
                            Spacer(Modifier.fillMaxWidth(0.48f).height(10.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)))
                        }
                    },
                    error = {
                        Box(
                            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant).arkaShimmer(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Preview unavailable",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    success = { SubcomposeAsyncImageContent() }
                )
                Box(Modifier.align(Alignment.TopEnd)) {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Image options", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text(if (favorite) "Remove from Favorites" else "Favourite") }, onClick = { menuExpanded = false; onFavorite() })
                        DropdownMenuItem(text = { Text("Save to library") }, enabled = !downloading, onClick = { menuExpanded = false; onDownload() })
                        DropdownMenuItem(text = { Text("Use as wallpaper") }, enabled = !downloading, onClick = { menuExpanded = false; onUseAsWallpaper() })
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(result.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
            Text(result.creator, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(result.license, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.FilledTonalIconButton(
                    onClick = onDownload,
                    enabled = !downloading,
                    modifier = Modifier.weight(1f)
                ) {
                    if (downloading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Outlined.FileDownload, contentDescription = "Download wallpaper")
                }
                androidx.compose.material3.FilledTonalIconButton(
                    onClick = onUseAsWallpaper,
                    enabled = !downloading,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Wallpaper, contentDescription = "Use as wallpaper")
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
    var menuExpanded by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val pressSource = remember { MutableInteractionSource() }
    val previewRequest = remember(item.previewUrl) {
        ImageRequest.Builder(context)
            .data(item.previewUrl)
            .crossfade(true)
            .setHeader("User-Agent", "ArkaAndroid/0.8 (catalogue previews; https://github.com/xxSwar4jxx/kosmos)")
            .setHeader("Accept", "image/avif,image/webp,image/*,*/*;q=0.8")
            .build()
    }
    Card(
        modifier = Modifier.arkaGlass(20.dp, 0.60f).arkaPressScale(pressSource)
            .clickable(interactionSource = pressSource, indication = null, onClick = onDownload),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box {
                SubcomposeAsyncImage(
                    model = previewRequest,
                    contentDescription = item.title,
                    modifier = Modifier.size(width = 104.dp, height = 140.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                    loading = {
                        Box(
                            Modifier.fillMaxSize() .background(MaterialTheme.colorScheme.surfaceVariant).arkaShimmer(),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) }
                    },
                    error = {
                        Box(
                            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Preview unavailable", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    success = { SubcomposeAsyncImageContent() }
                )
                Box(Modifier.align(Alignment.TopEnd)) {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Image options", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Save to library") }, enabled = !downloading, onClick = { menuExpanded = false; onDownload() })
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                    Text(item.category, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(5.dp))
                    Text(item.creator, style = MaterialTheme.typography.bodySmall)
                    Text(item.license, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = onDownload, enabled = !downloading) {
                    if (downloading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Text("Download")
                }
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
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().arkaGlass(20.dp, 0.60f),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
    var expanded by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == selected }?.second ?: options.first().second
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Box {
            TextButton(onClick = { expanded = true }) { Text(label) }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (value, optionLabel) ->
                    DropdownMenuItem(text = { Text(optionLabel) }, onClick = {
                        expanded = false
                        onSelected(value)
                    })
                }
            }
        }
    }
}

@Composable
private fun ArkaLiquidGlassDialog(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        val dialogView = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            val dialogWindow = (dialogView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dialogWindow != null) {
                dialogWindow.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                dialogWindow.setBackgroundDrawableResource(android.R.color.transparent)
                dialogWindow.attributes = dialogWindow.attributes.apply {
                    blurBehindRadius = 42
                    dimAmount = 0.42f
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.34f))
                .clickable(onClick = onDismissRequest),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .arkaGlass(30.dp, 0.84f)
                    .clickable(onClick = {}),
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 28.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                        ) {
                            TextButton(
                                onClick = onDismissRequest,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    "×",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    content()
                }
            }
        }
    }
}

