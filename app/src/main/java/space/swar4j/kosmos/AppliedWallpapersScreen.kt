package space.swar4j.kosmos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.text.DateFormat
import java.util.Date

@Composable
fun AppliedWallpapersScreen(
    snapshot: AppliedWallpapersSnapshot?,
    isLoading: Boolean,
    busySlot: AppliedWallpaperSlot?,
    bottomClearance: androidx.compose.ui.unit.Dp,
    metadata: WallpaperMetadataStore,
    favoriteVersion: Int,
    onRefresh: () -> Unit,
    onPreview: (AppliedWallpaperInfo) -> Unit,
    onSaveToLibrary: (AppliedWallpaperInfo) -> Unit,
    onSaveToGallery: (AppliedWallpaperInfo) -> Unit,
    onApplyTo: (AppliedWallpaperInfo, WallpaperDestination) -> Unit,
    onPreviewLive: (AppliedWallpaperInfo) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSystemWallpaperPicker: () -> Unit,
    onSavePreset: (StoredWallpaper) -> Unit,
    onToggleFavorite: (StoredWallpaper) -> Unit,
    onRename: (StoredWallpaper, String) -> Unit,
    onRemove: (StoredWallpaper) -> Unit
) {
    val palette = LocalGlassPalette.current
    val containerSize = LocalWindowInfo.current.containerSize
    val previewAspectRatio = remember(containerSize.width, containerSize.height) {
        val w = containerSize.width.coerceAtLeast(1).toFloat()
        val h = containerSize.height.coerceAtLeast(1).toFloat()
        (w / h).coerceIn(0.48f, 0.72f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(4.dp))
        GlassSectionHeader(
            title = stringResource(R.string.applied_title),
            subtitle = if (snapshot != null) {
                val formattedTime = remember(snapshot.checkedAtMillis) {
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(snapshot.checkedAtMillis))
                }
                stringResource(R.string.applied_updated_at, formattedTime)
            } else {
                stringResource(R.string.applied_subtitle)
            },
            trailing = {
                GlassIconButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    icon = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    size = 42.dp,
                    tier = GlassTier.Regular
                )
            }
        )
        Spacer(Modifier.height(12.dp))

        when {
            isLoading && snapshot == null -> {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(GlassRadii.Card),
                    tier = GlassTier.Thin
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                            color = palette.accent
                        )
                        Text(
                            text = stringResource(R.string.applied_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            snapshot == null -> {
                GlassEmptyState(
                    icon = Icons.Outlined.Wallpaper,
                    title = stringResource(R.string.applied_empty_title),
                    subtitle = stringResource(R.string.applied_empty_sub),
                    actionLabel = stringResource(R.string.action_refresh),
                    onAction = onRefresh,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            else -> {
                if (snapshot.lock.mirrorsHome || snapshot.lock.sameIdAsHome) {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(GlassRadii.Control),
                        tier = GlassTier.UltraThin
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (snapshot.lock.mirrorsHome) R.string.applied_mirrors_home_banner
                                    else R.string.applied_same_both_banner
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useTwoColumns = maxWidth >= 600.dp
                    val homeFav = remember(snapshot.home.matchedLibraryWallpaper, favoriteVersion) {
                        snapshot.home.matchedLibraryWallpaper?.let { metadata.isFavorite(it.file.name) } == true
                    }
                    val lockFav = remember(snapshot.lock.matchedLibraryWallpaper, favoriteVersion) {
                        snapshot.lock.matchedLibraryWallpaper?.let { metadata.isFavorite(it.file.name) } == true
                    }

                    if (useTwoColumns) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AppliedWallpaperCard(
                                info = snapshot.home,
                                favorite = homeFav,
                                isBusy = busySlot == AppliedWallpaperSlot.HOME,
                                previewAspectRatio = previewAspectRatio,
                                modifier = Modifier.weight(1f),
                                onPreview = { onPreview(snapshot.home) },
                                onSaveToLibrary = { onSaveToLibrary(snapshot.home) },
                                onSaveToGallery = { onSaveToGallery(snapshot.home) },
                                onApplyTo = { onApplyTo(snapshot.home, it) },
                                onPreviewLive = { onPreviewLive(snapshot.home) },
                                onRequestPermission = onRequestPermission,
                                onOpenSystemWallpaperPicker = onOpenSystemWallpaperPicker,
                                onSavePreset = onSavePreset,
                                onToggleFavorite = onToggleFavorite,
                                onRename = onRename,
                                onRemove = onRemove
                            )
                            AppliedWallpaperCard(
                                info = snapshot.lock,
                                favorite = lockFav,
                                isBusy = busySlot == AppliedWallpaperSlot.LOCK,
                                previewAspectRatio = previewAspectRatio,
                                modifier = Modifier.weight(1f),
                                onPreview = { onPreview(snapshot.lock) },
                                onSaveToLibrary = { onSaveToLibrary(snapshot.lock) },
                                onSaveToGallery = { onSaveToGallery(snapshot.lock) },
                                onApplyTo = { onApplyTo(snapshot.lock, it) },
                                onPreviewLive = { onPreviewLive(snapshot.lock) },
                                onRequestPermission = onRequestPermission,
                                onOpenSystemWallpaperPicker = onOpenSystemWallpaperPicker,
                                onSavePreset = onSavePreset,
                                onToggleFavorite = onToggleFavorite,
                                onRename = onRename,
                                onRemove = onRemove
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AppliedWallpaperCard(
                                info = snapshot.home,
                                favorite = homeFav,
                                isBusy = busySlot == AppliedWallpaperSlot.HOME,
                                previewAspectRatio = previewAspectRatio,
                                onPreview = { onPreview(snapshot.home) },
                                onSaveToLibrary = { onSaveToLibrary(snapshot.home) },
                                onSaveToGallery = { onSaveToGallery(snapshot.home) },
                                onApplyTo = { onApplyTo(snapshot.home, it) },
                                onPreviewLive = { onPreviewLive(snapshot.home) },
                                onRequestPermission = onRequestPermission,
                                onOpenSystemWallpaperPicker = onOpenSystemWallpaperPicker,
                                onSavePreset = onSavePreset,
                                onToggleFavorite = onToggleFavorite,
                                onRename = onRename,
                                onRemove = onRemove
                            )
                            AppliedWallpaperCard(
                                info = snapshot.lock,
                                favorite = lockFav,
                                isBusy = busySlot == AppliedWallpaperSlot.LOCK,
                                previewAspectRatio = previewAspectRatio,
                                onPreview = { onPreview(snapshot.lock) },
                                onSaveToLibrary = { onSaveToLibrary(snapshot.lock) },
                                onSaveToGallery = { onSaveToGallery(snapshot.lock) },
                                onApplyTo = { onApplyTo(snapshot.lock, it) },
                                onPreviewLive = { onPreviewLive(snapshot.lock) },
                                onRequestPermission = onRequestPermission,
                                onOpenSystemWallpaperPicker = onOpenSystemWallpaperPicker,
                                onSavePreset = onSavePreset,
                                onToggleFavorite = onToggleFavorite,
                                onRename = onRename,
                                onRemove = onRemove
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(bottomClearance))
    }
}

@Composable
private fun AppliedWallpaperCard(
    info: AppliedWallpaperInfo,
    favorite: Boolean,
    isBusy: Boolean,
    previewAspectRatio: Float,
    modifier: Modifier = Modifier,
    onPreview: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onSaveToGallery: () -> Unit,
    onApplyTo: (WallpaperDestination) -> Unit,
    onPreviewLive: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSystemWallpaperPicker: () -> Unit,
    onSavePreset: (StoredWallpaper) -> Unit,
    onToggleFavorite: (StoredWallpaper) -> Unit,
    onRename: (StoredWallpaper, String) -> Unit,
    onRemove: (StoredWallpaper) -> Unit
) {
    val palette = LocalGlassPalette.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    val libraryWallpaper = info.matchedLibraryWallpaper
    var renameText by remember(libraryWallpaper?.file?.name) {
        mutableStateOf(libraryWallpaper?.title ?: info.displayTitle)
    }

    val isHome = info.slot == AppliedWallpaperSlot.HOME
    val sectionIcon = if (isHome) Icons.Outlined.Home else Icons.Outlined.Lock
    val sectionTitle = stringResource(
        if (isHome) R.string.applied_home_section else R.string.applied_lock_section
    )
    val badgeAccent = if (isHome) palette.accent else palette.accentSecondary

    val statusBadgeText = stringResource(
        when (info.status) {
            AppliedWallpaperStatus.AVAILABLE_STATIC -> R.string.label_static
            AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA -> R.string.applied_badge_live_arka
            AppliedWallpaperStatus.LIVE_THIRD_PARTY -> R.string.applied_badge_live_external
            AppliedWallpaperStatus.UNAVAILABLE_PERMISSION,
            AppliedWallpaperStatus.UNAVAILABLE_RESTRICTED,
            AppliedWallpaperStatus.UNAVAILABLE_EMPTY -> R.string.applied_badge_unavailable
        }
    )

    val detailLine = remember(info.width, info.height, info.extension, info.fileSizeBytes) {
        buildList {
            AppliedWallpaperLogic.formatDimensions(info.width, info.height)?.let(::add)
            info.extension?.uppercase()?.let(::add)
            AppliedWallpaperLogic.formatFileSize(info.fileSizeBytes)?.let(::add)
        }.joinToString(" • ")
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(GlassRadii.Card),
        tier = GlassTier.Thin
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(badgeAccent.copy(alpha = if (palette.isDark) 0.22f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sectionIcon,
                        contentDescription = null,
                        tint = badgeAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            info.mirrorsHome -> stringResource(R.string.applied_mirrors_home_short)
                            info.sameIdAsHome -> stringResource(R.string.applied_same_as_home_short)
                            else -> stringResource(
                                if (isHome) R.string.applied_home_source_hint
                                else R.string.applied_lock_source_hint
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box {
                    GlassIconButton(
                        onClick = { menuExpanded = true },
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.cd_wallpaper_options),
                        size = 36.dp,
                        iconSize = 19.dp,
                        tier = GlassTier.Regular
                    )
                    GlassDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        GlassDropdownMenuItem(
                            text = stringResource(R.string.action_open),
                            leadingIcon = Icons.Outlined.OpenInFull,
                            enabled = info.hasPreviewMedia,
                            onClick = { menuExpanded = false; onPreview() }
                        )
                        GlassDropdownMenuItem(
                            text = stringResource(
                                if (libraryWallpaper != null) R.string.applied_in_library
                                else R.string.label_save_to_library
                            ),
                            leadingIcon = if (libraryWallpaper != null) Icons.Outlined.Check else Icons.Outlined.FileDownload,
                            enabled = info.canSaveToLibrary && libraryWallpaper == null && !isBusy,
                            onClick = { menuExpanded = false; onSaveToLibrary() }
                        )
                        SaveToGalleryMenuItem(
                            enabled = info.canSaveToGallery && !isBusy,
                            onDismiss = { menuExpanded = false },
                            onSaveToGallery = onSaveToGallery
                        )
                        GlassDivider(Modifier.padding(vertical = 4.dp))
                        GlassDropdownMenuItem(
                            text = stringResource(R.string.applied_set_home),
                            leadingIcon = Icons.Outlined.Home,
                            enabled = info.canApplyStatic && !isBusy,
                            onClick = { menuExpanded = false; onApplyTo(WallpaperDestination.HOME) }
                        )
                        GlassDropdownMenuItem(
                            text = stringResource(R.string.applied_set_lock),
                            leadingIcon = Icons.Outlined.Lock,
                            enabled = info.canApplyStatic && !isBusy,
                            onClick = { menuExpanded = false; onApplyTo(WallpaperDestination.LOCK) }
                        )
                        GlassDropdownMenuItem(
                            text = stringResource(R.string.applied_set_both),
                            leadingIcon = Icons.Outlined.Smartphone,
                            enabled = info.canApplyStatic && !isBusy,
                            onClick = { menuExpanded = false; onApplyTo(WallpaperDestination.BOTH) }
                        )
                        if (info.canPreviewLive) {
                            GlassDropdownMenuItem(
                                text = stringResource(R.string.action_preview_live),
                                leadingIcon = Icons.Outlined.PlayCircle,
                                onClick = { menuExpanded = false; onPreviewLive() }
                            )
                        }
                        if (libraryWallpaper != null) {
                            GlassDivider(Modifier.padding(vertical = 4.dp))
                            GlassDropdownMenuItem(
                                text = stringResource(R.string.label_save_to_presets),
                                leadingIcon = Icons.Outlined.BookmarkAdd,
                                onClick = { menuExpanded = false; onSavePreset(libraryWallpaper) }
                            )
                            GlassDropdownMenuItem(
                                text = stringResource(
                                    if (favorite) R.string.label_remove_from_favourites
                                    else R.string.label_favourite
                                ),
                                leadingIcon = if (favorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                onClick = { menuExpanded = false; onToggleFavorite(libraryWallpaper) }
                            )
                            GlassDropdownMenuItem(
                                text = stringResource(R.string.action_rename),
                                leadingIcon = Icons.Outlined.Edit,
                                enabled = !libraryWallpaper.isPreset,
                                onClick = {
                                    renameText = libraryWallpaper.title
                                    menuExpanded = false
                                    showRenameDialog = true
                                }
                            )
                            if (!libraryWallpaper.isPreset) {
                                GlassDivider(Modifier.padding(vertical = 4.dp))
                                GlassDropdownMenuItem(
                                    text = stringResource(R.string.action_remove),
                                    leadingIcon = Icons.Outlined.DeleteOutline,
                                    destructive = true,
                                    onClick = { menuExpanded = false; onRemove(libraryWallpaper) }
                                )
                            }
                        }
                    }
                }
            }

            // Preview + Metadata row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .width(122.dp)
                        .aspectRatio(previewAspectRatio)
                        .clip(RoundedCornerShape(GlassRadii.InnerMedia))
                        .background(palette.glassRegular)
                        .then(
                            if (info.hasPreviewMedia) {
                                Modifier
                                    .glassPressScale(interactionSource, pressedScale = 0.97f)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = LiquidGlassPressIndication(Color.White),
                                        onClick = onPreview
                                    )
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val previewModel = info.previewFile ?: info.capturedFile
                    if (previewModel != null && previewModel.isFile) {
                        AsyncImage(
                            model = previewModel,
                            contentDescription = info.displayTitle,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        if (info.status == AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA ||
                            info.status == AppliedWallpaperStatus.LIVE_THIRD_PARTY
                        ) {
                            GlassBadge(
                                text = stringResource(R.string.applied_live_frame_label),
                                leadingIcon = Icons.Outlined.PlayCircle,
                                containerColor = palette.imageBadgeFill,
                                contentColor = Color.White,
                                borderColor = palette.imageBadgeBorder,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(6.dp)
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                imageVector = if (info.status == AppliedWallpaperStatus.UNAVAILABLE_PERMISSION) {
                                    Icons.Outlined.Lock
                                } else {
                                    Icons.Outlined.Wallpaper
                                },
                                contentDescription = null,
                                tint = palette.textTertiary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_preview_unavailable),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textTertiary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassBadge(
                        text = statusBadgeText,
                        leadingIcon = when (info.status) {
                            AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA,
                            AppliedWallpaperStatus.LIVE_THIRD_PARTY -> Icons.Outlined.PlayCircle
                            AppliedWallpaperStatus.AVAILABLE_STATIC -> Icons.Outlined.Wallpaper
                            else -> Icons.Outlined.Info
                        }
                    )
                    Text(
                        text = info.displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (detailLine.isNotBlank()) {
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    val originText = when {
                        libraryWallpaper != null -> stringResource(R.string.applied_source_arka_library)
                        info.status == AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA ->
                            stringResource(R.string.applied_source_arka_live)
                        info.status == AppliedWallpaperStatus.LIVE_THIRD_PARTY ->
                            stringResource(
                                R.string.applied_source_external_app,
                                info.sourceAppName ?: info.sourcePackageName.orEmpty()
                            )
                        info.status == AppliedWallpaperStatus.AVAILABLE_STATIC && info.isOriginalBytes ->
                            stringResource(R.string.applied_source_system_original)
                        info.status == AppliedWallpaperStatus.AVAILABLE_STATIC ->
                            stringResource(R.string.applied_source_system_preview)
                        else -> null
                    }
                    if (!originText.isNullOrBlank()) {
                        Text(
                            text = originText,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textTertiary
                        )
                    }

                    val explanation = when (info.status) {
                        AppliedWallpaperStatus.UNAVAILABLE_PERMISSION ->
                            stringResource(R.string.applied_unavail_permission)
                        AppliedWallpaperStatus.UNAVAILABLE_RESTRICTED ->
                            stringResource(R.string.applied_unavail_restricted)
                        AppliedWallpaperStatus.UNAVAILABLE_EMPTY ->
                            stringResource(R.string.applied_unavail_empty)
                        AppliedWallpaperStatus.LIVE_THIRD_PARTY ->
                            stringResource(R.string.applied_live_external_desc)
                        AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA ->
                            stringResource(R.string.applied_live_arka_desc)
                        AppliedWallpaperStatus.AVAILABLE_STATIC -> null
                    }
                    if (!explanation.isNullOrBlank()) {
                        Text(
                            text = explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            // Action area
            when (info.status) {
                AppliedWallpaperStatus.UNAVAILABLE_PERMISSION -> {
                    GlassButton(
                        text = stringResource(R.string.action_grant_access),
                        leadingIcon = Icons.Outlined.Lock,
                        onClick = onRequestPermission,
                        modifier = Modifier.fillMaxWidth(),
                        height = 42.dp
                    )
                }

                AppliedWallpaperStatus.LIVE_THIRD_PARTY,
                AppliedWallpaperStatus.UNAVAILABLE_RESTRICTED,
                AppliedWallpaperStatus.UNAVAILABLE_EMPTY -> {
                    GlassButton(
                        text = stringResource(R.string.applied_open_system_settings),
                        leadingIcon = Icons.Outlined.Settings,
                        primary = false,
                        onClick = onOpenSystemWallpaperPicker,
                        modifier = Modifier.fillMaxWidth(),
                        height = 42.dp
                    )
                }

                AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassButton(
                            text = stringResource(R.string.action_preview_live),
                            leadingIcon = Icons.Outlined.PlayCircle,
                            onClick = onPreviewLive,
                            height = 40.dp,
                            modifier = Modifier.weight(1f)
                        )
                        if (info.canSaveToGallery) {
                            GlassButton(
                                text = stringResource(R.string.label_save_to_gallery),
                                leadingIcon = Icons.Outlined.AddPhotoAlternate,
                                primary = false,
                                loading = isBusy,
                                enabled = !isBusy,
                                onClick = onSaveToGallery,
                                height = 40.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                AppliedWallpaperStatus.AVAILABLE_STATIC -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassButton(
                                text = stringResource(
                                    if (libraryWallpaper != null) R.string.applied_in_library
                                    else R.string.label_save_to_library
                                ),
                                leadingIcon = if (libraryWallpaper != null) Icons.Outlined.Check else Icons.Outlined.FileDownload,
                                primary = false,
                                enabled = info.canSaveToLibrary && libraryWallpaper == null && !isBusy,
                                onClick = onSaveToLibrary,
                                height = 40.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.weight(1f)
                            )
                            GlassButton(
                                text = stringResource(R.string.label_save_to_gallery),
                                leadingIcon = Icons.Outlined.AddPhotoAlternate,
                                loading = isBusy,
                                enabled = info.canSaveToGallery && !isBusy,
                                onClick = onSaveToGallery,
                                height = 40.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassButton(
                                text = stringResource(R.string.applied_quick_home),
                                leadingIcon = Icons.Outlined.Home,
                                primary = false,
                                enabled = info.canApplyStatic && !isBusy,
                                onClick = { onApplyTo(WallpaperDestination.HOME) },
                                height = 38.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f)
                            )
                            GlassButton(
                                text = stringResource(R.string.applied_quick_lock),
                                leadingIcon = Icons.Outlined.Lock,
                                primary = false,
                                enabled = info.canApplyStatic && !isBusy,
                                onClick = { onApplyTo(WallpaperDestination.LOCK) },
                                height = 38.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f)
                            )
                            GlassButton(
                                text = stringResource(R.string.applied_quick_both),
                                leadingIcon = Icons.Outlined.Smartphone,
                                primary = false,
                                enabled = info.canApplyStatic && !isBusy,
                                onClick = { onApplyTo(WallpaperDestination.BOTH) },
                                height = 38.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog && libraryWallpaper != null) {
        GlassDialog(onDismissRequest = { showRenameDialog = false }) {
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
                label = stringResource(R.string.dialog_rename_label)
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { showRenameDialog = false },
                    primary = false,
                    height = 46.dp,
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = stringResource(R.string.action_save),
                    onClick = {
                        val value = renameText.trim()
                        if (value.isNotEmpty()) onRename(libraryWallpaper, value)
                        showRenameDialog = false
                    },
                    enabled = renameText.trim().isNotEmpty(),
                    height = 46.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun AppliedWallpaperPreviewDialog(
    info: AppliedWallpaperInfo,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveToGallery: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onPreviewLive: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val containerSize = LocalWindowInfo.current.containerSize
    val aspect = remember(containerSize.width, containerSize.height) {
        val w = containerSize.width.coerceAtLeast(1).toFloat()
        val h = containerSize.height.coerceAtLeast(1).toFloat()
        (w / h).coerceIn(0.50f, 0.78f)
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        maxWidth = 400.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .clip(RoundedCornerShape(22.dp))
                .background(palette.glassRegular)
        ) {
            val previewModel = info.previewFile ?: info.capturedFile
            if (previewModel != null && previewModel.isFile) {
                AsyncImage(
                    model = previewModel,
                    contentDescription = info.displayTitle,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            GlassBadge(
                text = stringResource(
                    if (info.slot == AppliedWallpaperSlot.HOME) R.string.applied_home_section
                    else R.string.applied_lock_section
                ),
                leadingIcon = if (info.slot == AppliedWallpaperSlot.HOME) Icons.Outlined.Home else Icons.Outlined.Lock,
                containerColor = palette.imageBadgeFill,
                contentColor = Color.White,
                borderColor = palette.imageBadgeBorder,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            )
            if (info.status == AppliedWallpaperStatus.AVAILABLE_LIVE_ARKA ||
                info.status == AppliedWallpaperStatus.LIVE_THIRD_PARTY
            ) {
                GlassBadge(
                    text = stringResource(R.string.applied_live_frame_label),
                    leadingIcon = Icons.Outlined.PlayCircle,
                    containerColor = palette.imageBadgeFill,
                    contentColor = Color.White,
                    borderColor = palette.imageBadgeBorder,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = info.displayTitle,
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        val details = remember(info.width, info.height, info.extension, info.fileSizeBytes) {
            buildList {
                AppliedWallpaperLogic.formatDimensions(info.width, info.height)?.let(::add)
                info.extension?.uppercase()?.let(::add)
                AppliedWallpaperLogic.formatFileSize(info.fileSizeBytes)?.let(::add)
            }.joinToString(" • ")
        }
        if (details.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassButton(
                text = stringResource(R.string.action_close),
                primary = false,
                onClick = onDismiss,
                modifier = Modifier.weight(0.42f)
            )
            when {
                info.canPreviewLive -> {
                    GlassButton(
                        text = stringResource(R.string.action_preview_live),
                        leadingIcon = Icons.Outlined.PlayCircle,
                        onClick = { onDismiss(); onPreviewLive() },
                        modifier = Modifier.weight(0.58f)
                    )
                }
                info.canSaveToGallery -> {
                    GlassButton(
                        text = stringResource(R.string.label_save_to_gallery),
                        leadingIcon = Icons.Outlined.AddPhotoAlternate,
                        loading = isBusy,
                        enabled = !isBusy,
                        onClick = onSaveToGallery,
                        modifier = Modifier.weight(0.58f)
                    )
                }
                info.canSaveToLibrary && info.matchedLibraryWallpaper == null -> {
                    GlassButton(
                        text = stringResource(R.string.label_save_to_library),
                        leadingIcon = Icons.Outlined.FileDownload,
                        loading = isBusy,
                        enabled = !isBusy,
                        onClick = onSaveToLibrary,
                        modifier = Modifier.weight(0.58f)
                    )
                }
            }
        }
    }
}
