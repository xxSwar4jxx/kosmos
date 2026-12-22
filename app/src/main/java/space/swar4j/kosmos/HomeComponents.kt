package space.swar4j.kosmos

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun HomeHeroSpotlight(
    wallpaper: StoredWallpaper?,
    totalSaved: Int,
    onPreview: (StoredWallpaper) -> Unit,
    onApply: (StoredWallpaper) -> Unit,
    onExplore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(GlassRadii.Hero)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(238.dp)
            .glassPressScale(interactionSource, pressedScale = 0.98f)
            .liquidGlass(
                shape = shape,
                tier = GlassTier.Regular,
                elevation = 14.dp,
                borderAlphaMultiplier = 1.15f
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LiquidGlassPressIndication(Color.White),
                onClick = { if (wallpaper != null) onPreview(wallpaper) else onExplore() }
            )
    ) {
        if (wallpaper != null) {
            AsyncImage(
                model = wallpaper.thumbnail,
                contentDescription = wallpaper.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.14f),
                                0.42f to Color.Black.copy(alpha = 0.18f),
                                0.72f to Color.Black.copy(alpha = 0.62f),
                                1.0f to Color.Black.copy(alpha = 0.86f)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = if (palette.isDark) 0.42f else 0.30f),
                                palette.accentSecondary.copy(alpha = if (palette.isDark) 0.34f else 0.25f),
                                if (palette.isDark) Color(0xFF14111E) else Color(0xFF282B3A)
                            )
                        )
                    )
            )
            Image(
                painter = painterResource(R.drawable.arka_logo),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
                    .size(92.dp)
                    .clip(RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop,
                alpha = 0.92f
            )
        }

        GlassBadge(
            text = if (wallpaper != null) {
                if (wallpaper.isAnimated) stringResource(R.string.home_spotlight_live)
                else stringResource(R.string.home_spotlight_featured)
            } else {
                stringResource(R.string.home_spotlight_studio)
            },
            containerColor = palette.imageBadgeFill,
            contentColor = palette.imageBadgeText,
            borderColor = palette.imageBadgeBorder,
            leadingIcon = if (wallpaper?.isAnimated == true) Icons.Outlined.PlayCircle else Icons.Rounded.AutoAwesome,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp)
        )

        if (totalSaved > 0 && wallpaper != null) {
            GlassBadge(
                text = stringResource(R.string.label_saved_count, totalSaved),
                containerColor = palette.imageBadgeFill,
                contentColor = Color.White.copy(alpha = 0.92f),
                borderColor = palette.imageBadgeBorder,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Text(
                text = wallpaper?.title ?: stringResource(R.string.home_hero_default_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (wallpaper != null) {
                    if (wallpaper.isAnimated) stringResource(R.string.home_hero_live_subtitle)
                    else stringResource(R.string.home_hero_static_subtitle)
                } else {
                    stringResource(R.string.home_hero_default_subtitle)
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (wallpaper != null) {
                    GlassButton(
                        text = if (wallpaper.isAnimated) stringResource(R.string.action_preview)
                        else stringResource(R.string.action_apply),
                        leadingIcon = Icons.Outlined.Wallpaper,
                        onClick = { onApply(wallpaper) },
                        height = 40.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    )
                    GlassButton(
                        text = stringResource(R.string.action_details),
                        onClick = { onPreview(wallpaper) },
                        primary = false,
                        height = 40.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    )
                } else {
                    GlassButton(
                        text = stringResource(R.string.home_explore_discover),
                        leadingIcon = Icons.Outlined.AutoAwesome,
                        onClick = onExplore,
                        height = 42.dp,
                        contentPadding = PaddingValues(horizontal = 18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HomeActionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    GlassCard(
        modifier = modifier.height(118.dp),
        shape = RoundedCornerShape(GlassRadii.Tile),
        tier = GlassTier.Thin,
        enabled = enabled,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .liquidGlass(
                        shape = CircleShape,
                        tier = GlassTier.Regular,
                        tintOverride = palette.accent.copy(alpha = if (palette.isDark) 0.22f else 0.16f),
                        elevation = 0.dp,
                        borderAlphaMultiplier = 0.85f
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) palette.accent else palette.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (enabled) palette.textPrimary else palette.textTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun SaveToGalleryMenuItem(
    enabled: Boolean = true,
    onDismiss: () -> Unit,
    onSaveToGallery: () -> Unit
) {
    GlassDropdownMenuItem(
        text = stringResource(R.string.label_save_to_gallery),
        leadingIcon = Icons.Outlined.AddPhotoAlternate,
        enabled = enabled,
        onClick = {
            onDismiss()
            onSaveToGallery()
        }
    )
}

@Composable
fun StoredWallpaperOverflowMenuItems(
    wallpaper: StoredWallpaper,
    favorite: Boolean,
    onDismiss: () -> Unit,
    onOpen: (() -> Unit)? = null,
    onApply: () -> Unit,
    onSaveToGallery: () -> Unit,
    onSavePreset: () -> Unit,
    onRenameClick: () -> Unit,
    onFavorite: () -> Unit,
    onRemove: () -> Unit
) {
    val canExportToGallery = GalleryExportLogic.mimeTypeForExtension(wallpaper.file.extension) != null
    if (onOpen != null) {
        GlassDropdownMenuItem(
            text = stringResource(R.string.action_open),
            leadingIcon = Icons.Outlined.OpenInFull,
            onClick = { onDismiss(); onOpen() }
        )
    }
    GlassDropdownMenuItem(
        text = stringResource(R.string.action_apply),
        leadingIcon = Icons.Outlined.Wallpaper,
        onClick = { onDismiss(); onApply() }
    )
    SaveToGalleryMenuItem(
        enabled = canExportToGallery,
        onDismiss = onDismiss,
        onSaveToGallery = onSaveToGallery
    )
    GlassDropdownMenuItem(
        text = stringResource(R.string.label_save_to_presets),
        leadingIcon = Icons.Outlined.BookmarkAdd,
        onClick = { onDismiss(); onSavePreset() }
    )
    GlassDropdownMenuItem(
        text = stringResource(R.string.action_rename),
        leadingIcon = Icons.Outlined.Edit,
        enabled = !wallpaper.isPreset,
        onClick = { onDismiss(); onRenameClick() }
    )
    GlassDropdownMenuItem(
        text = stringResource(
            if (favorite) R.string.label_remove_from_favourites else R.string.label_favourite
        ),
        leadingIcon = if (favorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
        onClick = { onDismiss(); onFavorite() }
    )
    if (!wallpaper.isPreset) {
        GlassDivider(Modifier.padding(vertical = 4.dp))
        GlassDropdownMenuItem(
            text = stringResource(R.string.action_remove),
            leadingIcon = Icons.Outlined.DeleteOutline,
            destructive = true,
            onClick = { onDismiss(); onRemove() }
        )
    }
}

@Composable
fun MiniWallpaperTile(
    wallpaper: StoredWallpaper,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onApply: () -> Unit = onClick,
    onSaveToGallery: () -> Unit = {},
    onFavourite: () -> Unit = {},
    onSavePreset: () -> Unit = {},
    onRename: (String) -> Unit = {},
    onRemove: () -> Unit = {},
    favourite: Boolean = false
) {
    val palette = LocalGlassPalette.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(wallpaper.file.name) { mutableStateOf(wallpaper.title) }
    val interactionSource = remember { MutableInteractionSource() }

    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(GlassRadii.Tile),
        tier = GlassTier.Thin
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.95f)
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
                        .height(52.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.36f), Color.Transparent)
                            )
                        )
                )
                if (favourite) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(palette.imageBadgeFill)
                            .clickable(onClick = onFavourite),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = stringResource(R.string.cd_saved_favorite),
                            tint = Color(0xFFFF6B8A),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (wallpaper.isAnimated) {
                    GlassBadge(
                        text = stringResource(R.string.label_live),
                        leadingIcon = Icons.Outlined.PlayCircle,
                        containerColor = palette.imageBadgeFill,
                        contentColor = Color.White,
                        borderColor = palette.imageBadgeBorder,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    GlassIconButton(
                        onClick = { menuExpanded = true },
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.cd_wallpaper_options),
                        size = 32.dp,
                        iconSize = 18.dp,
                        tintOverride = palette.imageBadgeFill,
                        iconTint = Color.White
                    )
                    GlassDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        StoredWallpaperOverflowMenuItems(
                            wallpaper = wallpaper,
                            favorite = favourite,
                            onDismiss = { menuExpanded = false },
                            onOpen = onClick,
                            onApply = onApply,
                            onSaveToGallery = onSaveToGallery,
                            onSavePreset = onSavePreset,
                            onRenameClick = { renameText = wallpaper.title; showRenameDialog = true },
                            onFavorite = onFavourite,
                            onRemove = onRemove
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 11.dp)
            ) {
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
        }
    }

    if (showRenameDialog) {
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
                        if (value.isNotEmpty()) onRename(value)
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
fun PresetTile(
    wallpaper: StoredWallpaper,
    onApply: () -> Unit,
    onSaveToGallery: () -> Unit = {},
    onRemove: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    GlassCard(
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
                        onClick = onApply
                    )
            ) {
                AsyncImage(
                    model = wallpaper.thumbnail,
                    contentDescription = wallpaper.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (wallpaper.isAnimated) {
                    GlassBadge(
                        text = stringResource(R.string.label_live),
                        leadingIcon = Icons.Outlined.PlayCircle,
                        containerColor = palette.imageBadgeFill,
                        contentColor = Color.White,
                        borderColor = palette.imageBadgeBorder,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    GlassIconButton(
                        onClick = { menuExpanded = true },
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.cd_preset_options),
                        size = 32.dp,
                        iconSize = 18.dp,
                        tintOverride = palette.imageBadgeFill,
                        iconTint = Color.White
                    )
                    GlassDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        GlassDropdownMenuItem(
                            text = stringResource(R.string.action_apply),
                            leadingIcon = Icons.Outlined.Wallpaper,
                            onClick = { menuExpanded = false; onApply() }
                        )
                        SaveToGalleryMenuItem(
                            enabled = GalleryExportLogic.mimeTypeForExtension(wallpaper.file.extension) != null,
                            onDismiss = { menuExpanded = false },
                            onSaveToGallery = onSaveToGallery
                        )
                        if (!wallpaper.isPreset) {
                            GlassDivider(Modifier.padding(vertical = 4.dp))
                            GlassDropdownMenuItem(
                                text = stringResource(R.string.label_remove_from_presets),
                                leadingIcon = Icons.Outlined.DeleteOutline,
                                destructive = true,
                                onClick = { menuExpanded = false; onRemove() }
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 10.dp)
            ) {
                Text(
                    text = wallpaper.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassButton(
                        text = stringResource(R.string.action_apply),
                        onClick = onApply,
                        height = 38.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    if (wallpaper.isPreset) {
                        GlassBadge(text = stringResource(R.string.label_built_in))
                    } else {
                        GlassIconButton(
                            onClick = onRemove,
                            icon = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.label_remove_from_presets),
                            size = 38.dp,
                            iconSize = 18.dp,
                            iconTint = palette.danger,
                            tintOverride = palette.dangerContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GhostWallpaperGrid(modifier: Modifier = Modifier) {
    GlassLoadingGrid(
        modifier = modifier,
        count = 6,
        contentPadding = PaddingValues(bottom = 120.dp),
        userScrollEnabled = false
    )
}
