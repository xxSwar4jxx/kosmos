package space.swar4j.kosmos

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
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
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ArkaLocaleManager.wrapContext(newBase))
    }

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

        val appSettings = getSharedPreferences(ArkaLocaleManager.SETTINGS_PREFS, MODE_PRIVATE)
        setContent {
            var themeMode by rememberSaveable {
                mutableStateOf(appSettings.getString("theme_mode", "default") ?: "default")
            }
            var languagePreference by rememberSaveable {
                mutableStateOf(appSettings.getString(ArkaLocaleManager.KEY_LANGUAGE_PREFERENCE, "") ?: "")
            }

            ArkaLocaleProvider(
                languageTag = languagePreference.ifBlank { ArkaLocaleManager.DEFAULT_LANGUAGE }
            ) {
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
                    CompositionLocalProvider(
                        LocalIndication provides LiquidGlassPressIndication(
                            if (palette.isDark) Color.White else palette.accent
                        )
                    ) {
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
                            },
                            languagePreference = languagePreference,
                            onLanguageChange = { selected ->
                                languagePreference = selected
                                ArkaLocaleManager.saveLanguage(applicationContext, selected)
                            }
                        )
                    }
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
    onThemeModeChange: (String) -> Unit,
    languagePreference: String,
    onLanguageChange: (String) -> Unit
) {
    val palette = LocalGlassPalette.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findActivity() }
    val resources = LocalResources.current
    val latestResources by rememberUpdatedState(resources)
    val snackbarHostState = remember { SnackbarHostState() }
    var galleryPermissionState by remember {
        mutableStateOf(GalleryPermissionHelper.checkState(context, hostActivity))
    }
    var showGalleryPermissionDialog by remember { mutableStateOf(false) }
    var appliedRefreshTrigger by remember { mutableIntStateOf(0) }
    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val updated = GalleryPermissionHelper.checkState(context, hostActivity)
        galleryPermissionState = updated
        appliedRefreshTrigger++
        scope.launch {
            when (updated.status) {
                GalleryAccessStatus.FULL -> Unit
                GalleryAccessStatus.PARTIAL -> snackbarHostState.showSnackbar(
                    latestResources.getString(R.string.msg_gallery_permission_partial)
                )
                GalleryAccessStatus.DENIED -> snackbarHostState.showSnackbar(
                    latestResources.getString(
                        if (updated.isPermanentlyDenied) R.string.msg_gallery_permission_denied_settings
                        else R.string.msg_gallery_permission_denied
                    )
                )
            }
        }
    }
    var availableUpdate by remember { mutableStateOf<ArkaUpdate?>(null) }
    var updateDialogVisible by remember { mutableStateOf(false) }
    var experimentalWarningVisible by remember { mutableStateOf(false) }
    var processingDots by remember { mutableIntStateOf(0) }
    var showWhatsNew by remember { mutableStateOf(false) }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    val updateState by ArkaUpdateManager.state.collectAsState()
    val isDownloadingUpdate = updateState is UpdateLifecycleState.Downloading ||
        updateState is UpdateLifecycleState.Verifying ||
        updateState is UpdateLifecycleState.Installing
    var activeUpdateJob by remember { mutableStateOf<Job?>(null) }
    var dismissedUpdateBuild by remember { mutableIntStateOf(-1) }
    var lastSuccessfulUpdateCheckAt by remember { mutableStateOf(0L) }
    var hasInternet by remember { mutableStateOf(false) }

    LaunchedEffect(languagePreference) {
        val updated = GalleryPermissionHelper.checkState(context, hostActivity)
        galleryPermissionState = updated
        if (GalleryPermissionLogic.shouldShowFirstLaunchPrompt(
                hasCompletedPrompt = GalleryPermissionHelper.hasCompletedPrompt(context),
                languageSelected = languagePreference.isNotBlank(),
                status = updated.status
            )
        ) {
            showGalleryPermissionDialog = true
        }
    }

    LaunchedEffect(Unit) {
        ArkaUpdateManager.reconcileStateOnResume(context)
        val versionPrefs = context.getSharedPreferences("arka_whats_new", Context.MODE_PRIVATE)
        val previousVersion = versionPrefs.getInt("last_seen_version_code", -1)
        val currentVersion = BuildConfig.VERSION_CODE
        if (previousVersion != -1 && previousVersion < currentVersion) {
            showWhatsNew = true
        }
        versionPrefs.edit { putInt("last_seen_version_code", currentVersion) }
    }

    LaunchedEffect(updateState) {
        if (updateState is UpdateLifecycleState.Succeeded) {
            availableUpdate = null
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val connectivityManager = remember {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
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
        if (isCheckingUpdates || isDownloadingUpdate) return false
        isCheckingUpdates = true
        try {
            val update = withContext(Dispatchers.IO) { ArkaUpdateManager.checkForUpdates(context) }
            availableUpdate = update
            lastSuccessfulUpdateCheckAt = System.currentTimeMillis()
            val skippedBuild = context.getSharedPreferences(ArkaLocaleManager.SETTINGS_PREFS, Context.MODE_PRIVATE)
                .getInt("skipped_update_build", -1)
            if (update != null &&
                update.buildNumber != skippedBuild &&
                update.buildNumber != dismissedUpdateBuild
            ) {
                updateDialogVisible = true
            }
            if (showResult) snackbarHostState.showSnackbar(
                if (update == null) latestResources.getString(R.string.msg_latest_version)
                else latestResources.getString(R.string.msg_update_available, update.displayVersion)
            )
            return true
        } catch (error: Exception) {
            if (showResult) snackbarHostState.showSnackbar(
                error.message ?: latestResources.getString(R.string.msg_update_check_failed)
            )
            return false
        } finally {
            isCheckingUpdates = false
        }
    }

    suspend fun checkForArkaUpdatesIfDue() {
        val cooldownMillis = 15 * 60 * 1000L
        if (!hasInternet || isCheckingUpdates || isDownloadingUpdate ||
            System.currentTimeMillis() - lastSuccessfulUpdateCheckAt < cooldownMillis
        ) return
        checkForArkaUpdates(showResult = false)
    }

    LaunchedEffect(hasInternet) {
        if (hasInternet) {
            repeat(3) { attempt ->
                if (checkForArkaUpdates(showResult = false)) return@LaunchedEffect
                if (attempt < 2) delay(10_000)
            }
        }
    }

    DisposableEffect(lifecycleOwner, hasInternet) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ArkaUpdateManager.reconcileStateOnResume(context)
                galleryPermissionState = GalleryPermissionHelper.checkState(context, hostActivity)
                appliedRefreshTrigger++
            }
            if (event == Lifecycle.Event.ON_START && hasInternet) {
                scope.launch { checkForArkaUpdatesIfDue() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        val preferences = context.getSharedPreferences(LiveWallpaperLauncher.PREFERENCES, Context.MODE_PRIVATE)
        while (true) {
            delay(750)
            val failure = preferences.getString(LiveWallpaperLauncher.PLAYBACK_ERROR, null)
            if (!failure.isNullOrBlank()) {
                val code = preferences.getString(LiveWallpaperLauncher.PLAYBACK_ERROR_CODE, "KOS-UNKNOWN") ?: "KOS-UNKNOWN"
                val category = preferences.getString(LiveWallpaperLauncher.PLAYBACK_ERROR_CATEGORY, "Unknown") ?: "Unknown"
                val detail = preferences.getString(LiveWallpaperLauncher.PLAYBACK_ERROR_DETAIL, null)
                preferences.edit {
                    remove(LiveWallpaperLauncher.PLAYBACK_ERROR)
                    remove(LiveWallpaperLauncher.PLAYBACK_ERROR_CODE)
                    remove(LiveWallpaperLauncher.PLAYBACK_ERROR_CATEGORY)
                    remove(LiveWallpaperLauncher.PLAYBACK_ERROR_DETAIL)
                }
                val matched = PlaybackError.entries.firstOrNull { it.code == code }
                val (displayCat, displayMsg) = if (matched != null) {
                    ArkaLocaleManager.localizedPlaybackError(latestResources, matched)
                } else {
                    category to failure
                }
                val diagnostic = detail?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                snackbarHostState.showSnackbar(
                    latestResources.getString(R.string.msg_wallpaper_failed_prefix, code, displayCat, displayMsg) + diagnostic
                )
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
    val appliedInspector = remember { AppliedWallpaperInspector(context, storage) }
    var appliedSnapshot by remember { mutableStateOf<AppliedWallpapersSnapshot?>(null) }
    var isAppliedLoading by remember { mutableStateOf(false) }
    var busyAppliedSlot by remember { mutableStateOf<AppliedWallpaperSlot?>(null) }
    var previewAppliedInfo by remember { mutableStateOf<AppliedWallpaperInfo?>(null) }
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
    val settings = remember { context.getSharedPreferences(ArkaLocaleManager.SETTINGS_PREFS, Context.MODE_PRIVATE) }
    var applyPresetTo by rememberSaveable { mutableStateOf(settings.getString("apply_presets_to", "ask") ?: "ask") }
    var blurNonExplicitSensitivePreviews by rememberSaveable {
        mutableStateOf(settings.getBoolean("blur_non_explicit_sensitive_previews", true))
    }

    val availableLanguagePairs = remember {
        ArkaLocaleManager.supportedLanguages.map { it.code to it.nativeLabel }
    }
    val favouritesLabel = stringResource(R.string.filter_favorites)

    val homeLabel = stringResource(R.string.nav_home)
    val libraryLabel = stringResource(R.string.nav_library)
    val appliedLabel = stringResource(R.string.nav_applied)
    val discoverLabel = stringResource(R.string.nav_discover)
    val presetsLabel = stringResource(R.string.nav_presets)
    val navDestinations = remember(homeLabel, libraryLabel, appliedLabel, discoverLabel, presetsLabel) {
        listOf(
            GlassNavDestination("Home", homeLabel, Icons.Outlined.Home, Icons.Rounded.Home),
            GlassNavDestination("Library", libraryLabel, Icons.Outlined.Collections, Icons.Rounded.Collections),
            GlassNavDestination("Applied", appliedLabel, Icons.Outlined.Smartphone, Icons.Rounded.Smartphone),
            GlassNavDestination("Discover", discoverLabel, Icons.Outlined.Explore, Icons.Rounded.Explore),
            GlassNavDestination("Presets", presetsLabel, Icons.Outlined.Bookmarks, Icons.Rounded.Bookmarks)
        )
    }

    val settingsGeneralLabel = stringResource(R.string.settings_section_general)
    val settingsContentLabel = stringResource(R.string.settings_section_content)
    val settingsAboutLabel = stringResource(R.string.settings_section_about)
    val settingsSectionPairs = remember(settingsGeneralLabel, settingsContentLabel, settingsAboutLabel) {
        listOf(
            "General" to settingsGeneralLabel,
            "Content" to settingsContentLabel,
            "About" to settingsAboutLabel
        )
    }

    fun topicLabel(key: String): Int = when (key) {
        "For You" -> R.string.topic_for_you
        "Nature" -> R.string.category_nature
        "Space" -> R.string.category_space
        "Abstract" -> R.string.category_abstract
        "Anime" -> R.string.category_anime
        "City" -> R.string.topic_city
        "Ocean" -> R.string.topic_ocean
        else -> R.string.topic_for_you
    }

    @Composable
    fun filterLabel(option: String): String = when (option) {
        "All" -> stringResource(R.string.filter_all)
        "Favorites" -> stringResource(R.string.filter_favorites)
        "Photos" -> stringResource(R.string.filter_photos)
        "Animated" -> stringResource(R.string.filter_animated)
        "Presets" -> stringResource(R.string.filter_presets)
        else -> ArkaLocaleManager.categoryStringRes(option)?.let { stringResource(it) } ?: option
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
                    if (results.isEmpty()) {
                        snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_search_no_results))
                    }
                } catch (error: Exception) {
                    snackbarHostState.showSnackbar(error.message ?: latestResources.getString(R.string.msg_search_failed))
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
                    snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_discover_topic_empty))
                } else {
                    snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_discover_refresh_empty))
                }
            } catch (error: Exception) {
                snackbarHostState.showSnackbar(
                    error.message ?: latestResources.getString(R.string.msg_discover_refresh_failed)
                )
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

    suspend fun saveOnlineResultToLibraryAndGallery(result: OnlineWallpaperResult) {
        val outcome = storage.saveSearchResultToLibraryAndGallery(result)
        if (outcome.librarySucceeded) {
            metadata.autoCategorize(outcome.libraryWallpaper!!.file.name, result.title)
            refreshLibrary()
        }
        val message = when (outcome.outcome) {
            DualSaveOutcome.BOTH_SUCCEEDED -> latestResources.getString(
                if (outcome.galleryAlreadyExisted) R.string.msg_saved_library_and_gallery_existing
                else R.string.msg_saved_library_and_gallery
            )
            DualSaveOutcome.LIBRARY_ONLY -> latestResources.getString(R.string.msg_saved_library_gallery_failed)
            DualSaveOutcome.GALLERY_ONLY -> latestResources.getString(R.string.msg_saved_gallery_library_failed)
            DualSaveOutcome.BOTH_FAILED -> outcome.libraryError?.message
                ?: outcome.galleryError?.message
                ?: latestResources.getString(R.string.msg_saved_both_failed)
        }
        snackbarHostState.showSnackbar(message)
    }

    fun refreshAppliedWallpapers(currentLibrary: List<StoredWallpaper> = wallpapers) {
        scope.launch {
            isAppliedLoading = true
            runCatching { appliedInspector.inspect(currentLibrary) }
                .onSuccess { appliedSnapshot = it }
            isAppliedLoading = false
        }
    }

    fun handleSaveWallpaperToGallery(wallpaper: StoredWallpaper) {
        scope.launch {
            val result = storage.saveLocalFileToGallery(wallpaper.file, wallpaper.title)
            val message = when {
                result.succeeded && result.alreadyExisted ->
                    latestResources.getString(R.string.msg_saved_to_gallery_existing)
                result.succeeded ->
                    latestResources.getString(R.string.msg_saved_to_gallery)
                else -> result.error?.message
                    ?: latestResources.getString(R.string.msg_save_to_gallery_failed)
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    suspend fun saveOnlineResultToGalleryOnly(result: OnlineWallpaperResult) {
        val saveResult = storage.saveSearchResultToGalleryOnly(result)
        val message = when {
            saveResult.succeeded && saveResult.alreadyExisted ->
                latestResources.getString(R.string.msg_saved_to_gallery_existing)
            saveResult.succeeded ->
                latestResources.getString(R.string.msg_saved_to_gallery)
            else -> saveResult.error?.message
                ?: latestResources.getString(R.string.msg_save_to_gallery_failed)
        }
        snackbarHostState.showSnackbar(message)
    }

    fun handleSaveAppliedToLibrary(info: AppliedWallpaperInfo) {
        val file = info.capturedFile ?: return
        if (busyAppliedSlot != null) return
        scope.launch {
            busyAppliedSlot = info.slot
            runCatching { storage.importLocalFile(file, info.displayTitle, info.extension) }
                .onSuccess { saved ->
                    metadata.autoCategorize(saved.file.name, saved.title)
                    val updatedList = withContext(Dispatchers.IO) { storage.listWallpapers() }
                    wallpapers = updatedList
                    PresetsWidgetProvider.refresh(context)
                    MediaWidgetProvider.refresh(context)
                    appliedSnapshot = runCatching { appliedInspector.inspect(updatedList) }.getOrNull() ?: appliedSnapshot
                    snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_added_to_library))
                }
                .onFailure {
                    snackbarHostState.showSnackbar(
                        it.message ?: latestResources.getString(R.string.msg_import_file_failed)
                    )
                }
            busyAppliedSlot = null
        }
    }

    fun handleSaveAppliedToGallery(info: AppliedWallpaperInfo) {
        val file = info.capturedFile ?: return
        if (busyAppliedSlot != null) return
        scope.launch {
            busyAppliedSlot = info.slot
            val result = storage.saveLocalFileToGallery(file, info.displayTitle)
            val message = when {
                result.succeeded && result.alreadyExisted ->
                    latestResources.getString(R.string.msg_saved_to_gallery_existing)
                result.succeeded ->
                    latestResources.getString(R.string.msg_saved_to_gallery)
                else -> result.error?.message
                    ?: latestResources.getString(R.string.msg_save_to_gallery_failed)
            }
            snackbarHostState.showSnackbar(message)
            busyAppliedSlot = null
        }
    }

    fun handleApplyFromApplied(info: AppliedWallpaperInfo, destination: WallpaperDestination) {
        val libraryItem = info.matchedLibraryWallpaper
        val capturedFile = info.capturedFile
        if (libraryItem == null && capturedFile == null) return
        if (busyAppliedSlot != null) return
        scope.launch {
            busyAppliedSlot = info.slot
            val result = runCatching {
                if (libraryItem != null) {
                    applier.apply(libraryItem.file, destination)
                } else {
                    applier.applyCaptured(capturedFile!!, destination)
                }
            }
            result.onSuccess {
                appliedSnapshot = runCatching { appliedInspector.inspect(wallpapers) }.getOrNull() ?: appliedSnapshot
                snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_wallpaper_applied))
            }.onFailure {
                snackbarHostState.showSnackbar(
                    it.message ?: latestResources.getString(R.string.msg_wallpaper_apply_failed)
                )
            }
            busyAppliedSlot = null
        }
    }

    fun openSystemWallpaperPicker() {
        runCatching {
            val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, latestResources.getString(R.string.applied_open_system_settings)))
        }.onFailure {
            scope.launch {
                snackbarHostState.showSnackbar(latestResources.getString(R.string.applied_open_system_failed))
            }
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
                    snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_added_to_library))
                }
                .onFailure {
                    snackbarHostState.showSnackbar(it.message ?: latestResources.getString(R.string.msg_import_file_failed))
                }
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
                    .onFailure {
                        snackbarHostState.showSnackbar(
                            it.message ?: latestResources.getString(R.string.msg_import_item_failed)
                        )
                    }
            }
            val wasPresetImport = importingForPresets
            importingForPresets = false
            refreshLibrary()
            snackbarHostState.showSnackbar(
                if (wasPresetImport) latestResources.getString(R.string.msg_items_added_presets, imported)
                else latestResources.getString(R.string.msg_items_added_gallery, imported)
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

    LaunchedEffect(tab, appliedRefreshTrigger) {
        if (tab == "Applied") {
            refreshAppliedWallpapers(wallpapers)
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

    val showFloatingNav = !showSearchScreen && tab in setOf("Home", "Library", "Applied", "Discover", "Presets")
    val navBottomClearance = if (showFloatingNav) 104.dp else 28.dp

    val handleFavorite: (StoredWallpaper) -> Unit = { wallpaper ->
        metadata.setFavorite(wallpaper.file.name, !metadata.isFavorite(wallpaper.file.name))
        favoriteVersion++
    }
    val handleSavePreset: (StoredWallpaper) -> Unit = { wallpaper ->
        metadata.setPreset(wallpaper.file.name, true)
        PresetsWidgetProvider.refresh(context)
        favoriteVersion++
        scope.launch { snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_saved_to_presets)) }
    }
    val handleRename: (StoredWallpaper, String) -> Unit = { wallpaper, newTitle ->
        scope.launch {
            runCatching { storage.renameWallpaper(wallpaper.file, newTitle) }
                .onSuccess {
                    metadata.rename(wallpaper.file.name, it.file.name)
                    refreshLibrary()
                    snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_wallpaper_renamed))
                }
                .onFailure {
                    snackbarHostState.showSnackbar(
                        it.message ?: latestResources.getString(R.string.msg_wallpaper_rename_failed)
                    )
                }
        }
    }
    val handleRemove: (StoredWallpaper) -> Unit = { wallpaper ->
        scope.launch {
            runCatching {
                storage.deleteWallpaper(wallpaper.file)
                metadata.remove(wallpaper.file.name)
            }.onSuccess {
                refreshLibrary()
                snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_wallpaper_removed))
            }.onFailure {
                snackbarHostState.showSnackbar(
                    it.message ?: latestResources.getString(R.string.msg_wallpaper_remove_failed)
                )
            }
        }
    }

    AmbientGlassBackdrop(activeTab = tab) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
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
                                contentDescription = stringResource(R.string.action_back),
                                size = 46.dp,
                                tier = GlassTier.Regular
                            )
                            GlassSearchField(
                                value = onlineQuery,
                                onValueChange = { onlineQuery = it },
                                placeholder = stringResource(R.string.search_hint),
                                enabled = hasInternet && !isSearchingOnline,
                                onSearch = performOnlineSearch,
                                modifier = Modifier.weight(1f)
                            )
                            GlassIconButton(
                                onClick = performOnlineSearch,
                                enabled = hasInternet && onlineQuery.isNotBlank() && !isSearchingOnline,
                                icon = Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.action_search),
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
                                contentDescription = stringResource(R.string.action_back),
                                size = 40.dp,
                                iconSize = 20.dp,
                                tier = GlassTier.Regular
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.action_settings),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.settings_version_format, BuildConfig.VERSION_NAME),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textTertiary
                                )
                            }
                            if (availableUpdate != null) {
                                GlassBadge(
                                    text = stringResource(R.string.action_update),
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
                                contentDescription = stringResource(R.string.app_name),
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
                                        text = stringResource(R.string.app_name),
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
                                    text = stringResource(R.string.by_zerotech),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textTertiary
                                )
                            }
                            GlassIconButton(
                                onClick = { showSearchScreen = true; tab = "Search" },
                                icon = Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.cd_search_wallpapers),
                                size = 40.dp,
                                iconSize = 20.dp,
                                tier = GlassTier.UltraThin
                            )
                            Spacer(Modifier.width(6.dp))
                            GlassIconButton(
                                onClick = { tab = "Settings"; settingsSection = "General" },
                                icon = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                size = 40.dp,
                                iconSize = 20.dp,
                                tier = GlassTier.UltraThin
                            )
                        }
                    }
                }
            }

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
                        val selectedSectionLabel = settingsSectionPairs
                            .firstOrNull { it.first == settingsSection }?.second ?: settingsGeneralLabel
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Spacer(Modifier.height(4.dp))
                            GlassSegmentedControl(
                                options = settingsSectionPairs.map { it.second },
                                selectedOption = selectedSectionLabel,
                                onOptionSelected = { label ->
                                    settingsSection = settingsSectionPairs
                                        .firstOrNull { it.second == label }?.first ?: "General"
                                }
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
                                                    title = stringResource(R.string.settings_appearance),
                                                    icon = Icons.Outlined.Palette
                                                ) {
                                                    SettingsDropdown(
                                                        title = stringResource(R.string.settings_theme),
                                                        selected = themeMode,
                                                        options = listOf(
                                                            "default" to stringResource(R.string.theme_amber),
                                                            "light" to stringResource(R.string.theme_light),
                                                            "dark" to stringResource(R.string.theme_dark),
                                                            "forest" to stringResource(R.string.theme_forest),
                                                            "system" to stringResource(R.string.theme_system)
                                                        ),
                                                        onSelected = onThemeModeChange
                                                    )
                                                }
                                            }
                                            item {
                                                SettingsGroup(
                                                    title = stringResource(R.string.settings_language),
                                                    icon = Icons.Outlined.Language
                                                ) {
                                                    SettingsDropdown(
                                                        title = stringResource(R.string.settings_app_language),
                                                        selected = languagePreference.ifBlank { ArkaLocaleManager.DEFAULT_LANGUAGE },
                                                        options = availableLanguagePairs,
                                                        onSelected = onLanguageChange
                                                    )
                                                }
                                            }
                                            item {
                                                SettingsGroup(
                                                    title = stringResource(R.string.settings_wallpaper_behavior),
                                                    icon = Icons.Outlined.Wallpaper
                                                ) {
                                                    SettingsDropdown(
                                                        title = stringResource(R.string.settings_apply_presets_to),
                                                        selected = applyPresetTo,
                                                        options = listOf(
                                                            "home" to stringResource(R.string.apply_home),
                                                            "lock" to stringResource(R.string.apply_lock),
                                                            "both" to stringResource(R.string.apply_both),
                                                            "ask" to stringResource(R.string.apply_ask)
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
                                                    title = stringResource(R.string.settings_library_storage),
                                                    icon = Icons.Outlined.PhotoLibrary
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.settings_library_storage_desc),
                                                        color = palette.textSecondary,
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                    GlassDivider(Modifier.padding(vertical = 6.dp))
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.settings_gallery_access_title),
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = palette.textPrimary,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        GlassBadge(
                                                            text = stringResource(
                                                                when (galleryPermissionState.status) {
                                                                    GalleryAccessStatus.FULL -> R.string.settings_gallery_access_full
                                                                    GalleryAccessStatus.PARTIAL -> R.string.settings_gallery_access_partial
                                                                    GalleryAccessStatus.DENIED -> R.string.settings_gallery_access_denied
                                                                }
                                                            ),
                                                            containerColor = when (galleryPermissionState.status) {
                                                                GalleryAccessStatus.FULL -> palette.accent.copy(alpha = 0.22f)
                                                                GalleryAccessStatus.PARTIAL -> palette.glassRegular
                                                                GalleryAccessStatus.DENIED -> palette.dangerContainer
                                                            },
                                                            contentColor = when (galleryPermissionState.status) {
                                                                GalleryAccessStatus.FULL -> palette.accent
                                                                GalleryAccessStatus.PARTIAL -> palette.textPrimary
                                                                GalleryAccessStatus.DENIED -> palette.danger
                                                            }
                                                        )
                                                    }
                                                    Text(
                                                        text = stringResource(
                                                            when {
                                                                galleryPermissionState.status == GalleryAccessStatus.FULL ->
                                                                    R.string.settings_gallery_access_full_desc
                                                                galleryPermissionState.status == GalleryAccessStatus.PARTIAL ->
                                                                    R.string.settings_gallery_access_partial_desc
                                                                galleryPermissionState.isPermanentlyDenied ->
                                                                    R.string.settings_gallery_access_perm_denied_desc
                                                                else ->
                                                                    R.string.settings_gallery_access_denied_desc
                                                            }
                                                        ),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textSecondary
                                                    )
                                                    if (galleryPermissionState.status != GalleryAccessStatus.FULL) {
                                                        Spacer(Modifier.height(4.dp))
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            if (!galleryPermissionState.isPermanentlyDenied) {
                                                                GlassButton(
                                                                    text = stringResource(
                                                                        if (galleryPermissionState.status == GalleryAccessStatus.PARTIAL) {
                                                                            R.string.action_allow_full_access
                                                                        } else {
                                                                            R.string.action_grant_access
                                                                        }
                                                                    ),
                                                                    height = 42.dp,
                                                                    onClick = {
                                                                        GalleryPermissionHelper.markPermissionRequested(context)
                                                                        galleryPermissionLauncher.launch(
                                                                            GalleryPermissionHelper.requiredPermissions()
                                                                        )
                                                                    },
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                            }
                                                            GlassButton(
                                                                text = stringResource(R.string.update_action_open_settings),
                                                                primary = galleryPermissionState.isPermanentlyDenied,
                                                                height = 42.dp,
                                                                onClick = { GalleryPermissionHelper.openAppSettings(context) },
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                    }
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
                                                    title = stringResource(R.string.settings_search_safety),
                                                    icon = Icons.Outlined.Shield
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Column(Modifier.weight(1f)) {
                                                            Text(
                                                                text = stringResource(R.string.settings_sfw_title),
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = palette.textPrimary
                                                            )
                                                            Spacer(Modifier.height(2.dp))
                                                            Text(
                                                                text = stringResource(R.string.settings_sfw_desc),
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
                                                    title = stringResource(R.string.settings_preview_prefs),
                                                    icon = Icons.Outlined.VisibilityOff
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Column(Modifier.weight(1f)) {
                                                            Text(
                                                                text = stringResource(R.string.settings_blur_sensitive_title),
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = palette.textPrimary
                                                            )
                                                            Spacer(Modifier.height(2.dp))
                                                            Text(
                                                                text = stringResource(R.string.settings_blur_sensitive_desc),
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
                                                    title = stringResource(R.string.app_name),
                                                    icon = Icons.Outlined.Info
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Image(
                                                            painter = painterResource(R.drawable.arka_logo),
                                                            contentDescription = stringResource(R.string.app_name),
                                                            modifier = Modifier
                                                                .size(52.dp)
                                                                .clip(RoundedCornerShape(16.dp)),
                                                            contentScale = ContentScale.Crop
                                                        )
                                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Text(
                                                                text = stringResource(R.string.settings_version_label, BuildConfig.VERSION_NAME),
                                                                style = MaterialTheme.typography.titleMedium,
                                                                color = palette.textPrimary
                                                            )
                                                            GlassBadge(
                                                                text = stringResource(R.string.settings_build_label, BuildConfig.VERSION_CODE)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = stringResource(R.string.settings_about_desc_1),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = palette.textPrimary
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.settings_about_desc_2),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textSecondary
                                                    )
                                                    Spacer(Modifier.height(4.dp))
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        GlassButton(
                                                            text = stringResource(R.string.settings_check_updates),
                                                            leadingIcon = Icons.Outlined.SystemUpdate,
                                                            loading = isCheckingUpdates,
                                                            enabled = !isCheckingUpdates,
                                                            height = 44.dp,
                                                            onClick = { scope.launch { checkForArkaUpdates(showResult = true) } }
                                                        )
                                                        availableUpdate?.let { update ->
                                                            GlassBadge(
                                                                text = stringResource(
                                                                    if (update.isPrerelease) R.string.settings_update_test
                                                                    else R.string.settings_update_ready
                                                                ),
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
                                                        text = stringResource(R.string.settings_zerotech_desc),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = palette.textSecondary
                                                    )
                                                    GlassDivider(Modifier.padding(vertical = 4.dp))
                                                    SettingsLinkRow(
                                                        label = "swar4j.space",
                                                        subtitle = stringResource(R.string.settings_link_website_sub),
                                                        onClick = { uriHandler.openUri("https://swar4j.space") }
                                                    )
                                                    GlassDivider()
                                                    SettingsLinkRow(
                                                        label = "GitHub · @xxSwar4jxx",
                                                        subtitle = stringResource(R.string.settings_link_github_sub),
                                                        onClick = { uriHandler.openUri("https://github.com/xxSwar4jxx") }
                                                    )
                                                    GlassDivider()
                                                    SettingsLinkRow(
                                                        label = stringResource(R.string.settings_link_source),
                                                        subtitle = "github.com/xxSwar4jxx/kosmos",
                                                        onClick = { uriHandler.openUri("https://github.com/xxSwar4jxx/kosmos") }
                                                    )
                                                }
                                            }
                                            item {
                                                Text(
                                                    text = stringResource(R.string.settings_copyright),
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
                                                .onFailure {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            it.message ?: latestResources.getString(R.string.msg_live_preview_failed)
                                                        )
                                                    }
                                                }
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
                                        title = stringResource(R.string.home_action_gallery),
                                        subtitle = stringResource(R.string.home_action_gallery_sub),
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
                                        title = stringResource(R.string.home_action_files),
                                        subtitle = stringResource(R.string.home_action_files_sub),
                                        icon = Icons.Outlined.FolderOpen,
                                        modifier = Modifier.weight(1f),
                                        enabled = !isImporting,
                                        onClick = { importLauncher.launch(SUPPORTED_MIME_TYPES) }
                                    )
                                    HomeActionCard(
                                        title = stringResource(R.string.nav_presets),
                                        subtitle = stringResource(R.string.home_action_presets_sub),
                                        icon = Icons.Outlined.Bookmarks,
                                        modifier = Modifier.weight(1f),
                                        onClick = { tab = "Presets" }
                                    )
                                }
                            }
                            item {
                                GlassSectionHeader(
                                    title = favouritesLabel,
                                    subtitle = if (favorites.isEmpty()) null else stringResource(R.string.label_saved_count, favorites.size),
                                    trailing = {
                                        GlassTextButton(
                                            text = stringResource(R.string.action_view_all),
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
                                                text = stringResource(R.string.home_empty_favorites),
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
                                                onSaveToGallery = { handleSaveWallpaperToGallery(wallpaper) },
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
                                    title = stringResource(R.string.home_recently_added),
                                    subtitle = if (recent.isEmpty()) null else stringResource(R.string.home_latest_imports),
                                    trailing = {
                                        GlassTextButton(
                                            text = stringResource(R.string.nav_library),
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
                                                text = stringResource(R.string.home_empty_recent),
                                                color = palette.textSecondary,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            GlassButton(
                                                text = stringResource(R.string.action_import),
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
                                                onSaveToGallery = { handleSaveWallpaperToGallery(wallpaper) },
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
                                title = stringResource(R.string.library_title),
                                subtitle = stringResource(R.string.label_shown_count, filteredWallpapers.size),
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        GlassBadge(text = stringResource(R.string.label_saved_count, wallpapers.size))
                                        GlassIconButton(
                                            onClick = {
                                                galleryLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                                )
                                            },
                                            enabled = !isImporting,
                                            icon = Icons.Outlined.Add,
                                            contentDescription = stringResource(R.string.cd_import_wallpaper),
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
                                placeholder = stringResource(R.string.library_search_hint),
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
                                        label = filterLabel(option),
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
                                            onSaveToGallery = { handleSaveWallpaperToGallery(wallpaper) },
                                            onSavePreset = { handleSavePreset(wallpaper) },
                                            onRename = { newTitle -> handleRename(wallpaper, newTitle) },
                                            onRemove = { handleRemove(wallpaper) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "Applied" -> {
                        AppliedWallpapersScreen(
                            snapshot = appliedSnapshot,
                            isLoading = isAppliedLoading,
                            busySlot = busyAppliedSlot,
                            bottomClearance = navBottomClearance,
                            metadata = metadata,
                            favoriteVersion = favoriteVersion,
                            onRefresh = { refreshAppliedWallpapers(wallpapers) },
                            onPreview = { info ->
                                val matched = info.matchedLibraryWallpaper
                                if (matched != null && info.status == AppliedWallpaperStatus.AVAILABLE_STATIC) {
                                    selectedWallpaper = matched
                                } else {
                                    previewAppliedInfo = info
                                }
                            },
                            onSaveToLibrary = { info -> handleSaveAppliedToLibrary(info) },
                            onSaveToGallery = { info -> handleSaveAppliedToGallery(info) },
                            onApplyTo = { info, destination -> handleApplyFromApplied(info, destination) },
                            onPreviewLive = { info ->
                                val file = info.capturedFile ?: return@AppliedWallpapersScreen
                                runCatching { liveLauncher.launch(file) }
                                    .onFailure {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                it.message ?: latestResources.getString(R.string.msg_live_preview_failed)
                                            )
                                        }
                                    }
                            },
                            onRequestPermission = {
                                if (galleryPermissionState.isPermanentlyDenied) {
                                    GalleryPermissionHelper.openAppSettings(context)
                                } else {
                                    GalleryPermissionHelper.markPermissionRequested(context)
                                    galleryPermissionLauncher.launch(GalleryPermissionHelper.requiredPermissions())
                                }
                            },
                            onOpenSystemWallpaperPicker = { openSystemWallpaperPicker() },
                            onSavePreset = { handleSavePreset(it) },
                            onToggleFavorite = { handleFavorite(it) },
                            onRename = { target, newTitle ->
                                scope.launch {
                                    runCatching { storage.renameWallpaper(target.file, newTitle) }
                                        .onSuccess { renamed ->
                                            metadata.rename(target.file.name, renamed.file.name)
                                            val updatedList = withContext(Dispatchers.IO) { storage.listWallpapers() }
                                            wallpapers = updatedList
                                            PresetsWidgetProvider.refresh(context)
                                            MediaWidgetProvider.refresh(context)
                                            appliedSnapshot = runCatching { appliedInspector.inspect(updatedList) }.getOrNull() ?: appliedSnapshot
                                            snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_wallpaper_renamed))
                                        }
                                        .onFailure {
                                            snackbarHostState.showSnackbar(
                                                it.message ?: latestResources.getString(R.string.msg_wallpaper_rename_failed)
                                            )
                                        }
                                }
                            },
                            onRemove = { target ->
                                scope.launch {
                                    runCatching {
                                        storage.deleteWallpaper(target.file)
                                        metadata.remove(target.file.name)
                                    }.onSuccess {
                                        val updatedList = withContext(Dispatchers.IO) { storage.listWallpapers() }
                                        wallpapers = updatedList
                                        PresetsWidgetProvider.refresh(context)
                                        MediaWidgetProvider.refresh(context)
                                        appliedSnapshot = runCatching { appliedInspector.inspect(updatedList) }.getOrNull() ?: appliedSnapshot
                                        snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_wallpaper_removed))
                                    }.onFailure {
                                        snackbarHostState.showSnackbar(
                                            it.message ?: latestResources.getString(R.string.msg_wallpaper_remove_failed)
                                        )
                                    }
                                }
                            }
                        )
                    }

                    "Discover" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Spacer(Modifier.height(4.dp))
                            GlassSectionHeader(
                                title = stringResource(R.string.discover_title),
                                subtitle = stringResource(R.string.discover_subtitle),
                                trailing = {
                                    GlassIconButton(
                                        onClick = {
                                            selectedDiscoverTopic = "For You"
                                            loadDiscover(topicQuery = null, advanceBatch = true)
                                        },
                                        enabled = hasInternet && !isDiscoverLoading,
                                        icon = Icons.Outlined.Refresh,
                                        contentDescription = stringResource(R.string.cd_refresh_discover),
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
                                discoverTopicPairs.forEach { (key, query) ->
                                    GlassFilterChip(
                                        label = stringResource(topicLabel(key)),
                                        selected = selectedDiscoverTopic == key,
                                        onClick = {
                                            selectedDiscoverTopic = key
                                            loadDiscover(topicQuery = query, advanceBatch = query == null)
                                        }
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            when {
                                !hasInternet -> GlassEmptyState(
                                    icon = Icons.Outlined.CloudOff,
                                    title = stringResource(R.string.discover_offline_title),
                                    subtitle = stringResource(R.string.discover_offline_sub),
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
                                    title = stringResource(R.string.discover_empty_title),
                                    subtitle = stringResource(R.string.discover_empty_sub),
                                    actionLabel = stringResource(R.string.action_refresh),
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
                                                    saveOnlineResultToLibraryAndGallery(result)
                                                    downloadingId = null
                                                }
                                            },
                                            onSaveToGallery = {
                                                if (downloadingId == null) scope.launch {
                                                    downloadingId = "discover-${result.id}"
                                                    saveOnlineResultToGalleryOnly(result)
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
                                                        .onFailure {
                                                            snackbarHostState.showSnackbar(
                                                                it.message ?: latestResources.getString(R.string.msg_download_wallpaper_failed)
                                                            )
                                                        }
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
                        val userPresets = remember(wallpapers, favoriteVersion) {
                            wallpapers.filter { !it.isPreset && metadata.isPreset(it.file.name) }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Spacer(Modifier.height(4.dp))
                            GlassSectionHeader(
                                title = stringResource(R.string.presets_title),
                                subtitle = stringResource(R.string.presets_subtitle),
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
                                            contentDescription = stringResource(R.string.cd_add_preset),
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
                                    title = stringResource(R.string.presets_empty_title),
                                    subtitle = stringResource(R.string.presets_empty_sub),
                                    actionLabel = stringResource(R.string.presets_add_button),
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
                                                        .onFailure {
                                                            scope.launch {
                                                                snackbarHostState.showSnackbar(
                                                                    it.message ?: latestResources.getString(R.string.msg_live_wallpaper_failed)
                                                                )
                                                            }
                                                        }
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
                                                        applyWallpaper(latestResources, scope, applier, wallpaper, destination, snackbarHostState) {
                                                            appliedRefreshTrigger++
                                                        }
                                                    }
                                                }
                                            },
                                            onRemove = {
                                                metadata.setPreset(wallpaper.file.name, false)
                                                PresetsWidgetProvider.refresh(context)
                                                favoriteVersion++
                                            },
                                            onSaveToGallery = { handleSaveWallpaperToGallery(wallpaper) }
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
                                title = stringResource(R.string.search_results_title),
                                subtitle = if (onlineResults.isNotEmpty()) {
                                    stringResource(R.string.search_results_count, onlineResults.size, onlineQuery)
                                } else {
                                    stringResource(R.string.search_results_subtitle)
                                }
                            )
                            Spacer(Modifier.height(12.dp))
                            when {
                                !hasInternet -> GlassEmptyState(
                                    icon = Icons.Outlined.CloudOff,
                                    title = stringResource(R.string.search_offline_title),
                                    subtitle = stringResource(R.string.search_offline_sub),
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
                                    title = stringResource(R.string.search_empty_title),
                                    subtitle = stringResource(R.string.search_empty_sub),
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
                                                        saveOnlineResultToLibraryAndGallery(result)
                                                        downloadingId = null
                                                    }
                                                },
                                                onSaveToGallery = {
                                                    if (downloadingId == null) scope.launch {
                                                        downloadingId = "search-${result.id}"
                                                        saveOnlineResultToGalleryOnly(result)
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
                                                            .onFailure {
                                                                snackbarHostState.showSnackbar(
                                                                    it.message ?: latestResources.getString(R.string.msg_download_wallpaper_failed)
                                                                )
                                                            }
                                                        downloadingId = null
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    GlassButton(
                                        text = stringResource(
                                            if (isSearchingOnline) R.string.action_loading else R.string.action_load_more
                                        ),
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
                                                        } else {
                                                            snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_search_no_more))
                                                        }
                                                    }
                                                    .onFailure {
                                                        snackbarHostState.showSnackbar(
                                                            it.message ?: latestResources.getString(R.string.msg_search_load_more_failed)
                                                        )
                                                    }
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

        GlassSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(
                    if (showFloatingNav) Modifier.navigationBarsPadding().padding(bottom = 86.dp)
                    else Modifier.navigationBarsPadding().padding(bottom = 18.dp)
                )
        )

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

        val showUpdateOverlay = updateState is UpdateLifecycleState.Downloading ||
            updateState is UpdateLifecycleState.Verifying ||
            updateState is UpdateLifecycleState.ReadyToInstall ||
            updateState is UpdateLifecycleState.PermissionRequired ||
            updateState is UpdateLifecycleState.Installing ||
            updateState is UpdateLifecycleState.Succeeded ||
            updateState is UpdateLifecycleState.Cancelled ||
            (updateState is UpdateLifecycleState.Failed && (updateState as UpdateLifecycleState.Failed).stage != UpdateStage.CHECK)

        if (showUpdateOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1000f)
                    .background(palette.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { }
                    ),
                contentAlignment = Alignment.Center
            ) {
                GlassSurface(
                    shape = RoundedCornerShape(GlassRadii.Dialog),
                    tier = GlassTier.Elevated,
                    elevation = 28.dp,
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 26.dp, vertical = 26.dp)
                    ) {
                        when (val current = updateState) {
                            is UpdateLifecycleState.Downloading -> {
                                CircularProgressIndicator(
                                    color = palette.accent,
                                    strokeWidth = 4.dp,
                                    modifier = Modifier.size(42.dp)
                                )
                                Text(
                                    text = stringResource(
                                        when {
                                            current.isPending -> R.string.update_stage_waiting
                                            current.isPaused -> R.string.update_stage_paused
                                            else -> R.string.update_stage_downloading
                                        }
                                    ) + ".".repeat(processingDots),
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                if (current.progressPercent != null) {
                                    LinearProgressIndicator(
                                        progress = { current.progressPercent / 100f },
                                        color = palette.accent,
                                        trackColor = palette.glassThin,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                    val sizeLabel = if (current.totalBytes > 0L) {
                                        "${ArkaUpdateLogic.formatBytes(current.bytesDownloaded)} / ${ArkaUpdateLogic.formatBytes(current.totalBytes)} (${current.progressPercent}%)"
                                    } else {
                                        "${current.progressPercent}%"
                                    }
                                    Text(
                                        text = sizeLabel,
                                        color = palette.textSecondary,
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = palette.accent,
                                        trackColor = palette.glassThin,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                    if (current.bytesDownloaded > 0L) {
                                        Text(
                                            text = ArkaUpdateLogic.formatBytes(current.bytesDownloaded),
                                            color = palette.textSecondary,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                GlassTextButton(
                                    text = stringResource(R.string.action_cancel),
                                    color = palette.textTertiary,
                                    onClick = {
                                        activeUpdateJob?.cancel()
                                        ArkaUpdateManager.cancelActiveDownload(context)
                                    }
                                )
                            }

                            is UpdateLifecycleState.Verifying -> {
                                CircularProgressIndicator(
                                    color = palette.accent,
                                    strokeWidth = 4.dp,
                                    modifier = Modifier.size(42.dp)
                                )
                                Text(
                                    text = stringResource(R.string.update_stage_verifying) + ".".repeat(processingDots),
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.update_stage_verifying_sub),
                                    color = palette.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                            }

                            is UpdateLifecycleState.ReadyToInstall -> {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = stringResource(R.string.update_stage_ready),
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(
                                        if (current.sha256Verified) R.string.update_stage_ready_verified_hash
                                        else R.string.update_stage_ready_verified_apk,
                                        ArkaUpdateLogic.formatBytes(current.verifiedSizeBytes)
                                    ),
                                    color = palette.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GlassButton(
                                        text = stringResource(R.string.action_close),
                                        primary = false,
                                        onClick = { ArkaUpdateManager.dismissTransientState() },
                                        modifier = Modifier.weight(1f)
                                    )
                                    GlassButton(
                                        text = stringResource(R.string.update_action_install_now),
                                        onClick = {
                                            activeUpdateJob = scope.launch {
                                                ArkaUpdateManager.installVerifiedApk(
                                                    context,
                                                    current.update,
                                                    File(current.apkPath)
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            is UpdateLifecycleState.PermissionRequired -> {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = stringResource(R.string.update_stage_permission),
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.err_update_permission),
                                    color = palette.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GlassButton(
                                        text = stringResource(R.string.action_close),
                                        primary = false,
                                        onClick = { ArkaUpdateManager.dismissTransientState() },
                                        modifier = Modifier.weight(1f)
                                    )
                                    GlassButton(
                                        text = stringResource(R.string.update_action_open_settings),
                                        onClick = { ArkaUpdateManager.openInstallPermissionSettings(context) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            is UpdateLifecycleState.Installing -> {
                                CircularProgressIndicator(
                                    color = palette.accent,
                                    strokeWidth = 4.dp,
                                    modifier = Modifier.size(42.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (current.awaitingUserAction) R.string.update_stage_awaiting_installer
                                        else R.string.update_stage_installing
                                    ) + ".".repeat(processingDots),
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.update_stage_installing_sub),
                                    color = palette.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GlassButton(
                                        text = stringResource(R.string.action_close),
                                        primary = false,
                                        onClick = { ArkaUpdateManager.dismissTransientState() },
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (current.confirmIntentAvailable) {
                                        GlassButton(
                                            text = stringResource(R.string.update_action_open_installer),
                                            onClick = { ArkaUpdateManager.launchPendingConfirmIntent(context) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            is UpdateLifecycleState.Succeeded -> {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(46.dp)
                                )
                                Text(
                                    text = stringResource(R.string.update_stage_succeeded),
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.update_stage_succeeded_sub, current.displayVersion, current.installedBuild),
                                    color = palette.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                GlassButton(
                                    text = stringResource(R.string.action_done),
                                    onClick = { ArkaUpdateManager.dismissTransientState() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            is UpdateLifecycleState.Cancelled -> {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = stringResource(R.string.update_stage_cancelled),
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = current.message ?: stringResource(R.string.update_stage_cancelled_sub),
                                    color = palette.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GlassButton(
                                        text = stringResource(R.string.action_close),
                                        primary = false,
                                        onClick = { ArkaUpdateManager.dismissTransientState() },
                                        modifier = Modifier.weight(1f)
                                    )
                                    GlassButton(
                                        text = stringResource(R.string.update_action_retry),
                                        onClick = {
                                            val cached = current.apkPath?.let(::File)?.takeIf { it.isFile && it.length() > 0L }
                                            activeUpdateJob = scope.launch {
                                                if (cached != null) {
                                                    ArkaUpdateManager.installVerifiedApk(context, current.update, cached)
                                                } else {
                                                    ArkaUpdateManager.downloadAndInstall(context, current.update)
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            is UpdateLifecycleState.Failed -> {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = palette.danger,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = stringResource(
                                        when (current.stage) {
                                            UpdateStage.DOWNLOAD -> R.string.update_failed_download
                                            UpdateStage.VERIFY -> R.string.update_failed_verify
                                            UpdateStage.INSTALL -> R.string.update_failed_install
                                            UpdateStage.PERMISSION -> R.string.update_stage_permission
                                            UpdateStage.CHECK -> R.string.msg_update_check_failed
                                        }
                                    ),
                                    color = palette.danger,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = current.message,
                                    color = palette.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GlassButton(
                                        text = stringResource(R.string.action_close),
                                        primary = false,
                                        onClick = { ArkaUpdateManager.dismissTransientState() },
                                        modifier = Modifier.weight(1f)
                                    )
                                    val targetUpdate = current.update
                                    if (current.retryable && targetUpdate != null) {
                                        GlassButton(
                                            text = stringResource(R.string.update_action_retry),
                                            onClick = {
                                                val cached = if (current.stage == UpdateStage.INSTALL) {
                                                    current.apkPath?.let(::File)?.takeIf { it.isFile && it.length() > 0L }
                                                } else null
                                                activeUpdateJob = scope.launch {
                                                    if (cached != null) {
                                                        ArkaUpdateManager.installVerifiedApk(context, targetUpdate, cached)
                                                    } else {
                                                        ArkaUpdateManager.downloadAndInstall(context, targetUpdate)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            else -> Unit
                        }
                    }
                }
            }
        }
    }

    if (showGalleryPermissionDialog && languagePreference.isNotBlank()) {
        GlassDialog(
            onDismissRequest = {
                showGalleryPermissionDialog = false
                GalleryPermissionHelper.markPromptCompleted(context)
                scope.launch {
                    snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_gallery_permission_denied))
                }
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
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.dialog_gallery_perm_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.dialog_gallery_perm_sub),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    text = stringResource(R.string.action_not_now),
                    primary = false,
                    onClick = {
                        showGalleryPermissionDialog = false
                        GalleryPermissionHelper.markPromptCompleted(context)
                        scope.launch {
                            snackbarHostState.showSnackbar(latestResources.getString(R.string.msg_gallery_permission_denied))
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = stringResource(R.string.action_allow_access),
                    onClick = {
                        showGalleryPermissionDialog = false
                        GalleryPermissionHelper.markPermissionRequested(context)
                        galleryPermissionLauncher.launch(GalleryPermissionHelper.requiredPermissions())
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (languagePreference.isBlank()) {
        GlassDialog(
            onDismissRequest = { onLanguageChange(ArkaLocaleManager.DEFAULT_LANGUAGE) },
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
                text = stringResource(R.string.dialog_language_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.dialog_language_sub),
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
                items(availableLanguagePairs) { (code, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GlassRadii.Control))
                            .background(palette.glassThin)
                            .clickable { onLanguageChange(code) }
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

    if (showAddPresetDialog) {
        val availableToSave = wallpapers.filterNot { it.isPreset || metadata.isPreset(it.file.name) }
        GlassBottomSheet(onDismissRequest = { showAddPresetDialog = false }) {
            Text(
                text = stringResource(R.string.presets_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.presets_dialog_sub),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            GlassButton(
                text = stringResource(R.string.presets_import_gallery),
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
                                    text = stringResource(
                                        if (wallpaper.isAnimated) R.string.label_animated else R.string.label_photo
                                    ),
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
                text = stringResource(R.string.action_done),
                primary = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = { showAddPresetDialog = false }
            )
        }
    }

    previewAppliedInfo?.let { info ->
        AppliedWallpaperPreviewDialog(
            info = info,
            isBusy = busyAppliedSlot == info.slot,
            onDismiss = { previewAppliedInfo = null },
            onSaveToGallery = { handleSaveAppliedToGallery(info) },
            onSaveToLibrary = {
                previewAppliedInfo = null
                handleSaveAppliedToLibrary(info)
            },
            onPreviewLive = {
                val file = info.capturedFile ?: return@AppliedWallpaperPreviewDialog
                runCatching { liveLauncher.launch(file) }
                    .onFailure {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                it.message ?: latestResources.getString(R.string.msg_live_preview_failed)
                            )
                        }
                    }
            }
        )
    }

    if (!showApplyDialog) selectedWallpaper?.let { wallpaper ->
        val isFav = metadata.isFavorite(wallpaper.file.name)
        val currentCategoryKey = metadata.category(wallpaper.file.name)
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
                    text = stringResource(if (wallpaper.isAnimated) R.string.label_live else R.string.label_static),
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
                    contentDescription = stringResource(
                        if (isFav) R.string.cd_remove_favorite else R.string.cd_save_favorite
                    ),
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
                        text = stringResource(
                            if (wallpaper.isAnimated) R.string.label_animated_wallpaper
                            else R.string.label_static_wallpaper
                        ),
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
                            text = ArkaLocaleManager.categoryStringRes(currentCategoryKey)?.let { stringResource(it) } ?: currentCategoryKey,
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
                            val selected = currentCategoryKey == category
                            GlassDropdownMenuItem(
                                text = ArkaLocaleManager.categoryStringRes(category)?.let { stringResource(it) } ?: category,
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
                    text = stringResource(R.string.action_close),
                    primary = false,
                    onClick = { selectedWallpaper = null; showApplyDialog = false; deleteAfterApply = false },
                    modifier = Modifier.weight(0.42f)
                )
                GlassButton(
                    text = stringResource(
                        if (wallpaper.isAnimated) R.string.action_preview_live else R.string.action_apply
                    ),
                    leadingIcon = if (wallpaper.isAnimated) Icons.Outlined.PlayCircle else Icons.Outlined.Wallpaper,
                    onClick = {
                        if (wallpaper.isAnimated) {
                            runCatching { liveLauncher.launch(wallpaper.file) }
                                .onSuccess { selectedWallpaper = null }
                                .onFailure {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            it.message ?: latestResources.getString(R.string.msg_live_preview_failed)
                                        )
                                    }
                                }
                        } else showApplyDialog = true
                    },
                    modifier = Modifier.weight(0.58f)
                )
            }
        }
    }

    fun startUpdateDownload(update: ArkaUpdate) {
        if (isDownloadingUpdate) return
        activeUpdateJob = scope.launch {
            ArkaUpdateManager.downloadAndInstall(context, update)
        }
    }

    if (updateDialogVisible && availableUpdate != null) {
        val update = availableUpdate!!
        val badgeText = update.displayVersion + " • " + stringResource(
            if (update.isPrerelease) R.string.dialog_update_badge_experimental
            else R.string.dialog_update_badge_stable
        )
        GlassDialog(onDismissRequest = { updateDialogVisible = false }) {
            GlassBadge(
                text = badgeText,
                containerColor = if (update.isPrerelease) palette.dangerContainer else palette.accent.copy(alpha = 0.22f),
                contentColor = if (update.isPrerelease) palette.danger else palette.accent,
                borderColor = if (update.isPrerelease) palette.danger.copy(alpha = 0.5f) else palette.accent.copy(alpha = 0.5f),
                leadingIcon = Icons.Outlined.SystemUpdate
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.dialog_update_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.dialog_update_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            val displayNotes = ArkaUpdateLogic.normalizeReleaseNotes(update.releaseNotes)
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
                    text = displayNotes.ifBlank { stringResource(R.string.dialog_update_no_notes) },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (displayNotes.isBlank()) palette.textTertiary else palette.textSecondary,
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    text = stringResource(R.string.action_later),
                    primary = false,
                    onClick = {
                        dismissedUpdateBuild = update.buildNumber
                        updateDialogVisible = false
                    },
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = stringResource(
                        if (isDownloadingUpdate) R.string.action_downloading else R.string.action_update
                    ),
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
                text = stringResource(R.string.dialog_update_skip),
                color = palette.textTertiary,
                onClick = {
                    settings.edit { putInt("skipped_update_build", update.buildNumber) }
                    updateDialogVisible = false
                }
            )
        }
    }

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
                text = stringResource(R.string.dialog_experimental_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.danger,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.dialog_experimental_sub),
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
                    text = stringResource(R.string.action_cancel),
                    primary = false,
                    onClick = { experimentalWarningVisible = false },
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = stringResource(R.string.action_continue),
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
                text = stringResource(R.string.dialog_whats_new_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.dialog_whats_new_sub),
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
                    R.string.dialog_whats_new_1,
                    R.string.dialog_whats_new_2,
                    R.string.dialog_whats_new_3,
                    R.string.dialog_whats_new_4,
                    R.string.dialog_whats_new_5
                ).forEach { noteRes ->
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
                            text = stringResource(noteRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            GlassButton(
                text = stringResource(R.string.action_got_it),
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

    if (showApplyDialog && selectedWallpaper != null) {
        GlassBottomSheet(onDismissRequest = { showApplyDialog = false; deleteAfterApply = false }) {
            Text(
                text = stringResource(R.string.dialog_apply_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.dialog_apply_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            val destinations = listOf(
                Triple(stringResource(R.string.apply_home), Icons.Outlined.Home, WallpaperDestination.HOME),
                Triple(stringResource(R.string.apply_lock), Icons.Outlined.Lock, WallpaperDestination.LOCK),
                Triple(stringResource(R.string.apply_home_and_lock), Icons.Outlined.Smartphone, WallpaperDestination.BOTH)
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
                                applyWallpaper(latestResources, scope, applier, wallpaper, destination, snackbarHostState) {
                                    appliedRefreshTrigger++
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
                                                snackbarHostState.showSnackbar(
                                                    latestResources.getString(R.string.msg_wallpaper_temp_delete_failed)
                                                )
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
                text = stringResource(R.string.action_cancel),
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
        title = stringResource(if (isFiltered) R.string.library_empty_filtered_title else R.string.library_empty_title),
        subtitle = stringResource(if (isFiltered) R.string.library_empty_filtered_sub else R.string.library_empty_sub),
        actionLabel = when {
            isFiltered -> stringResource(R.string.library_clear_filters)
            isImporting -> stringResource(R.string.action_importing)
            else -> stringResource(R.string.library_choose_wallpaper)
        },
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
    onSaveToGallery: () -> Unit = {},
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
                        text = stringResource(if (wallpaper.isAnimated) R.string.label_live else R.string.label_built_in),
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
                    contentDescription = stringResource(
                        if (favorite) R.string.cd_remove_favorite else R.string.cd_save_favorite
                    ),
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
                        text = stringResource(
                            when {
                                wallpaper.isPreset -> R.string.label_preinstalled
                                wallpaper.isAnimated -> R.string.label_animated
                                else -> R.string.label_photo
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary,
                        maxLines = 1
                    )
                }
                Box {
                    GlassIconButton(
                        onClick = { menuExpanded = true },
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.cd_wallpaper_options),
                        size = 34.dp,
                        iconSize = 18.dp,
                        tier = GlassTier.UltraThin,
                        elevation = 0.dp
                    )
                    GlassDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        StoredWallpaperOverflowMenuItems(
                            wallpaper = wallpaper,
                            favorite = favorite,
                            onDismiss = { menuExpanded = false },
                            onApply = onApply,
                            onSaveToGallery = onSaveToGallery,
                            onSavePreset = onSavePreset,
                            onRenameClick = { showRename = true },
                            onFavorite = onFavorite,
                            onRemove = onRemove
                        )
                    }
                }
            }
        }
    }

    if (showRename) {
        GlassDialog(onDismissRequest = { showRename = false }) {
            Text(
                text = stringResource(R.string.dialog_rename_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            GlassTextField(
                value = renameText,
                onValueChange = { renameText = it },
                label = stringResource(R.string.dialog_rename_wallpaper_label)
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    text = stringResource(R.string.action_cancel),
                    primary = false,
                    height = 46.dp,
                    modifier = Modifier.weight(1f),
                    onClick = { showRename = false }
                )
                GlassButton(
                    text = stringResource(R.string.action_save),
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
    onSaveToGallery: () -> Unit = {},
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
                                text = stringResource(R.string.label_preview_unavailable),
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
                    contentDescription = stringResource(
                        if (favorite) R.string.cd_remove_favorite else R.string.cd_save_favorite
                    ),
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
                        contentDescription = stringResource(R.string.cd_image_options),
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
                            text = stringResource(
                                if (favorite) R.string.label_remove_from_favourites else R.string.label_favourite
                            ),
                            leadingIcon = if (favorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            onClick = { menuExpanded = false; onFavorite() }
                        )
                        GlassDropdownMenuItem(
                            text = stringResource(R.string.label_save_to_library),
                            leadingIcon = Icons.Outlined.FileDownload,
                            enabled = !downloading,
                            onClick = { menuExpanded = false; onDownload() }
                        )
                        SaveToGalleryMenuItem(
                            enabled = !downloading && GalleryExportLogic.mimeTypeForExtension(result.fileExtension) != null,
                            onDismiss = { menuExpanded = false },
                            onSaveToGallery = onSaveToGallery
                        )
                        GlassDropdownMenuItem(
                            text = stringResource(R.string.label_use_as_wallpaper),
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
                        contentDescription = stringResource(R.string.cd_download_wallpaper),
                        size = 38.dp,
                        iconSize = 18.dp,
                        shape = RoundedCornerShape(GlassRadii.Pill),
                        tier = GlassTier.Regular,
                        modifier = Modifier.weight(1f)
                    )
                    GlassButton(
                        text = if (downloading) "…" else stringResource(R.string.action_apply),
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
    onDownload: () -> Unit,
    onSaveToGallery: () -> Unit = {}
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
                                stringResource(R.string.label_preview_unavailable),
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
                        contentDescription = stringResource(R.string.cd_image_options),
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
                            text = stringResource(R.string.label_save_to_library),
                            leadingIcon = Icons.Outlined.FileDownload,
                            enabled = !downloading,
                            onClick = { menuExpanded = false; onDownload() }
                        )
                        SaveToGalleryMenuItem(
                            enabled = !downloading && GalleryExportLogic.mimeTypeForExtension(item.downloadUrl.substringAfterLast('.', "")) != null,
                            onDismiss = { menuExpanded = false },
                            onSaveToGallery = onSaveToGallery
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
                    GlassBadge(text = ArkaLocaleManager.categoryStringRes(item.category)?.let { stringResource(it) } ?: item.category)
                    Text(item.creator, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    Text(item.license, style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                }
                Spacer(Modifier.height(10.dp))
                GlassButton(
                    text = stringResource(R.string.action_download),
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
    resources: android.content.res.Resources,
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
                snackbarHostState.showSnackbar(resources.getString(R.string.msg_wallpaper_applied))
            }
            .onFailure {
                snackbarHostState.showSnackbar(
                    it.message ?: resources.getString(R.string.msg_wallpaper_apply_failed)
                )
            }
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
