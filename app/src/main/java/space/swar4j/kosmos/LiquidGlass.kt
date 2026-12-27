package space.swar4j.kosmos

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

enum class GlassTier {
    UltraThin,
    Thin,
    Regular,
    Thick,
    Chrome,
    Elevated
}

object GlassRadii {
    val Pill = 12.dp
    val Bar = 20.dp
    val Sheet = 24.dp
    val Dialog = 20.dp
    val Hero = 18.dp
    val Card = 16.dp
    val Tile = 12.dp
    val InnerMedia = 8.dp
    val Control = 10.dp
    val Input = 12.dp
    val Small = 8.dp
}

object GlassNavMetrics {
    val BarHeight = 64.dp
    val VerticalPadding = 12.dp
    val ReservedHeight = BarHeight + VerticalPadding * 2
}

/**
 * Optical liquid-glass material: layered tint, inner refraction,
 * thickness shadow, dual rim, and a restrained contact shadow.
 * Zero per-frame allocations through [drawWithCache].
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(GlassRadii.Card),
    tier: GlassTier = GlassTier.Regular,
    tintOverride: Color? = null,
    borderAlphaMultiplier: Float = 1f,
    elevation: Dp? = null,
    highlightStrength: Float = 1f
): Modifier = composed {
    val palette = LocalGlassPalette.current
    val resolvedElevation = elevation ?: when (tier) {
        GlassTier.UltraThin -> 0.dp
        GlassTier.Thin -> 1.dp
        GlassTier.Regular -> 3.dp
        GlassTier.Thick -> 6.dp
        GlassTier.Chrome -> 8.dp
        GlassTier.Elevated -> 10.dp
    }
    val baseFill = tintOverride ?: when (tier) {
        GlassTier.UltraThin -> palette.glassUltraThin
        GlassTier.Thin -> palette.glassThin
        GlassTier.Regular -> palette.glassRegular
        GlassTier.Thick -> palette.glassThick
        GlassTier.Chrome -> palette.glassChrome
        GlassTier.Elevated -> palette.glassElevated
    }
    val borderWidth = when (tier) {
        GlassTier.UltraThin -> 0.55.dp
        GlassTier.Thin -> 0.7.dp
        GlassTier.Regular -> 0.85.dp
        GlassTier.Thick -> 1.dp
        GlassTier.Chrome -> 1.05.dp
        GlassTier.Elevated -> 1.15.dp
    }
    val sheenAlphaScale = when (tier) {
        GlassTier.UltraThin -> 0.4f
        GlassTier.Thin -> 0.62f
        GlassTier.Regular -> 0.82f
        GlassTier.Thick -> 0.92f
        GlassTier.Chrome -> 1.0f
        GlassTier.Elevated -> 1.0f
    } * highlightStrength

    val shadowMod = if (resolvedElevation > 0.dp) {
        Modifier.shadow(
            elevation = resolvedElevation,
            shape = shape,
            clip = false,
            ambientColor = palette.shadowColor,
            spotColor = palette.shadowColor
        )
    } else {
        Modifier
    }

    this
        .then(shadowMod)
        .clip(shape)
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val strokePx = borderWidth.toPx()
            val clipPath = Path().apply {
                when (outline) {
                    is Outline.Rounded -> addRoundRect(outline.roundRect)
                    is Outline.Generic -> addPath(outline.path)
                    is Outline.Rectangle -> addRect(outline.rect)
                }
            }
            val bodyBrush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to lerpColor(baseFill, palette.innerSheenTop, if (palette.isDark) 0.18f else 0.42f),
                    0.42f to baseFill,
                    1.0f to lerpColor(
                        baseFill,
                        if (palette.isDark) Color.Black else Color(0xFF2A2C32),
                        if (palette.isDark) 0.16f else 0.06f
                    )
                )
            )
            val topSheenBrush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to palette.innerSheenTop.copy(alpha = (palette.innerSheenTop.alpha * sheenAlphaScale).coerceIn(0f, 1f)),
                    0.28f to palette.innerSheenBottom,
                    1.0f to Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.48f
            )
            val thicknessBrush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.62f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = if (palette.isDark) 0.22f else 0.08f)
                )
            )
            val rimBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to palette.specularTop.copy(alpha = (palette.specularTop.alpha * borderAlphaMultiplier).coerceIn(0f, 1f)),
                    0.28f to palette.specularMid.copy(alpha = (palette.specularMid.alpha * borderAlphaMultiplier).coerceIn(0f, 1f)),
                    0.7f to (if (palette.isDark) palette.specularMid else palette.specularBottom)
                        .copy(alpha = ((if (palette.isDark) palette.specularMid.alpha * 0.38f else palette.specularBottom.alpha * 0.72f) * borderAlphaMultiplier).coerceIn(0f, 1f)),
                    1.0f to palette.specularBottom.copy(alpha = (palette.specularBottom.alpha * borderAlphaMultiplier).coerceIn(0f, 1f))
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
            val innerRimBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = ((if (palette.isDark) 0.18f else 0.42f) * sheenAlphaScale).coerceIn(0f, 1f)),
                    Color.Transparent,
                    Color.Black.copy(alpha = if (palette.isDark) 0.18f else 0.08f)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
            val topCatchBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = ((if (palette.isDark) 0.42f else 0.78f) * sheenAlphaScale).coerceIn(0f, 1f)),
                    Color.Transparent
                ),
                startX = size.width * 0.12f,
                endX = size.width * 0.78f
            )
            onDrawBehind {
                drawPath(clipPath, bodyBrush)
                clipPath(clipPath) {
                    drawRect(topSheenBrush)
                    drawRect(thicknessBrush)
                    drawRect(
                        brush = topCatchBrush,
                        topLeft = Offset(0f, strokePx * 0.7f),
                        size = Size(size.width, 1.15.dp.toPx())
                    )
                    drawPath(
                        clipPath,
                        innerRimBrush,
                        style = Stroke(width = strokePx * 0.7f)
                    )
                }
                drawPath(clipPath, rimBrush, style = Stroke(width = strokePx))
            }
        }
}

private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * t,
        green = start.green + (end.green - start.green) * t,
        blue = start.blue + (end.blue - start.blue) * t,
        alpha = start.alpha + (end.alpha - start.alpha) * t
    )
}

/**
 * Spring-based luminous press indication replacing flat gray press rectangles.
 */
class LiquidGlassPressIndication(
    private val tintColor: Color = Color.White
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): Modifier.Node =
        LiquidGlassPressNode(interactionSource, tintColor)

    override fun equals(other: Any?): Boolean =
        other is LiquidGlassPressIndication && other.tintColor == tintColor

    override fun hashCode(): Int = tintColor.hashCode()
}

private class LiquidGlassPressNode(
    private val interactionSource: InteractionSource,
    private val tintColor: Color
) : Modifier.Node(), DrawModifierNode {
    private var isPressed by mutableStateOf(false)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> isPressed = true
                    is PressInteraction.Release, is PressInteraction.Cancel -> isPressed = false
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        if (isPressed) {
            val pivot = Offset(size.width / 2f, size.height / 2f)
            drawContext.transform.scale(0.965f, 0.965f, pivot)
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        tintColor.copy(alpha = 0.16f),
                        tintColor.copy(alpha = 0.05f)
                    )
                )
            )
            drawContext.transform.scale(1f / 0.965f, 1f / 0.965f, pivot)
        } else {
            drawContent()
        }
    }
}

/**
 * Fluid scale feedback modifier for bespoke interactive glass controls.
 */
fun Modifier.glassPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.955f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "glass-press-scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Subtle API 31+ RenderEffect blur for ambient backdrop or occluded content behind dialogs.
 */
fun Modifier.safeBackdropBlur(radiusDp: Dp): Modifier = composed {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radiusDp > 0.dp) {
        this.graphicsLayer {
            val px = radiusDp.toPx()
            renderEffect = RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
    } else {
        this
    }
}

/**
 * Rich, battery-friendly ambient mesh backdrop so translucent Liquid Glass surfaces
 * visibly refract depth and color without continuous idle animations.
 * Softly shifts orb hue when navigating between destinations.
 */
@Composable
fun AmbientGlassBackdrop(
    activeTab: String = "Home",
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val targetOrbPrimary = when (activeTab) {
        "Library" -> lerpColor(palette.orbPrimary, palette.orbSecondary, 0.35f)
        "Applied" -> lerpColor(palette.orbPrimary, palette.orbTertiary, 0.38f)
        "Discover" -> lerpColor(palette.orbSecondary, palette.orbTertiary, 0.32f)
        "Presets" -> lerpColor(palette.orbTertiary, palette.orbPrimary, 0.4f)
        "Settings" -> lerpColor(palette.orbPrimary, palette.orbSecondary, 0.65f)
        "Search" -> lerpColor(palette.orbSecondary, palette.orbPrimary, 0.25f)
        else -> palette.orbPrimary
    }
    val targetOrbSecondary = when (activeTab) {
        "Discover" -> lerpColor(palette.orbPrimary, palette.orbSecondary, 0.22f)
        "Applied" -> lerpColor(palette.orbSecondary, palette.orbTertiary, 0.45f)
        "Presets" -> lerpColor(palette.orbSecondary, palette.orbPrimary, 0.55f)
        "Library" -> lerpColor(palette.orbTertiary, palette.orbPrimary, 0.4f)
        else -> palette.orbSecondary
    }
    val orb1 by animateColorAsState(targetOrbPrimary, tween(650), label = "orb1")
    val orb2 by animateColorAsState(targetOrbSecondary, tween(650), label = "orb2")
    val orb3 = palette.orbTertiary

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(palette.backdropBase))
        ) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        orb1.copy(alpha = orb1.alpha * 0.85f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.92f, h * 0.55f)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orb1, orb1.copy(alpha = 0f)),
                    center = Offset(w * 0.18f, h * 0.08f),
                    radius = w * 0.92f
                ),
                radius = w * 0.92f,
                center = Offset(w * 0.18f, h * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orb2.copy(alpha = orb2.alpha * 0.7f), Color.Transparent),
                    center = Offset(w * 0.92f, h * 0.42f),
                    radius = w * 0.7f
                ),
                radius = w * 0.7f,
                center = Offset(w * 0.92f, h * 0.42f)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        orb3.copy(alpha = orb3.alpha * 0.55f),
                        Color.Black.copy(alpha = if (palette.isDark) 0.28f else 0.06f)
                    )
                )
            )
        }
        content()
    }
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassRadii.Card),
    tier: GlassTier = GlassTier.Regular,
    tintOverride: Color? = null,
    borderAlphaMultiplier: Float = 1f,
    elevation: Dp? = null,
    highlightStrength: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    CompositionLocalProvider(LocalContentColor provides palette.textPrimary) {
        Box(
            modifier = modifier.liquidGlass(
                shape = shape,
                tier = tier,
                tintOverride = tintOverride,
                borderAlphaMultiplier = borderAlphaMultiplier,
                elevation = elevation,
                highlightStrength = highlightStrength
            ),
            content = content
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassRadii.Card),
    tier: GlassTier = GlassTier.Regular,
    tintOverride: Color? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val clickMod = if (onClick != null) {
        Modifier
            .glassPressScale(interactionSource, pressedScale = 0.968f)
            .clickable(
                interactionSource = interactionSource,
                indication = LiquidGlassPressIndication(if (palette.isDark) Color.White else palette.accent),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
    } else Modifier

    CompositionLocalProvider(LocalContentColor provides palette.textPrimary) {
        Column(
            modifier = modifier
                .then(clickMod)
                .liquidGlass(
                    shape = shape,
                    tier = tier,
                    tintOverride = tintOverride
                ),
            content = content
        )
    }
}

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    iconSize: Dp = 21.dp,
    tier: GlassTier = GlassTier.Thin,
    tintOverride: Color? = null,
    iconTint: Color? = null,
    shape: Shape = CircleShape,
    elevation: Dp = 4.dp
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val resolvedIconTint = iconTint ?: if (enabled) palette.textPrimary else palette.textTertiary
    Box(
        modifier = modifier
            .size(size)
            .glassPressScale(interactionSource, pressedScale = 0.92f)
            .liquidGlass(
                shape = shape,
                tier = tier,
                tintOverride = tintOverride,
                elevation = elevation
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LiquidGlassPressIndication(if (palette.isDark) Color.White else palette.accent),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedIconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    primary: Boolean = true,
    danger: Boolean = false,
    height: Dp = 50.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp)
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(GlassRadii.Control)

    val containerTint = when {
        danger -> palette.danger.copy(alpha = if (enabled) 0.9f else 0.4f)
        primary -> palette.accent.copy(alpha = if (enabled) 0.94f else 0.36f)
        else -> if (palette.isDark) palette.glassChrome.copy(alpha = 0.78f) else palette.glassThick
    }
    val contentColor = when {
        danger -> palette.onDanger
        primary -> palette.onAccent
        else -> if (enabled) palette.textPrimary else palette.textTertiary
    }
    val glowElevation = when {
        !enabled -> 0.dp
        primary || danger -> 4.dp
        else -> 2.dp
    }

    Box(
        modifier = modifier
            .height(height)
            .glassPressScale(interactionSource, pressedScale = 0.96f)
            .liquidGlass(
                shape = shape,
                tier = if (primary || danger) GlassTier.Elevated else GlassTier.Regular,
                tintOverride = containerTint,
                elevation = glowElevation,
                borderAlphaMultiplier = if (primary || danger) 0.85f else 1f,
                highlightStrength = if (primary || danger) 1.05f else 0.9f
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LiquidGlassPressIndication(Color.White),
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = contentColor,
                strokeWidth = 2.2.dp,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = contentColor,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GlassTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color? = null,
    leadingIcon: ImageVector? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val resolvedColor = color ?: if (enabled) palette.accent else palette.textTertiary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(GlassRadii.Control))
            .glassPressScale(interactionSource, pressedScale = 0.95f)
            .clickable(
                interactionSource = interactionSource,
                indication = LiquidGlassPressIndication(resolvedColor),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = resolvedColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = resolvedColor,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color? = null,
    borderColor: Color? = null,
    leadingIcon: ImageVector? = null
) {
    val palette = LocalGlassPalette.current
    val bg = containerColor ?: palette.glassThin
    val fg = contentColor ?: palette.textSecondary
    val border = borderColor ?: palette.specularMid
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(GlassRadii.Small))
            .background(bg)
            .border(0.7.dp, border, RoundedCornerShape(GlassRadii.Small))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(11.dp)
            )
        }
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.selectedFill else palette.glassThin,
        animationSpec = tween(220),
        label = "chip-bg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) {
            if (palette.isDark) palette.textPrimary else palette.accent
        } else palette.textSecondary,
        animationSpec = tween(220),
        label = "chip-fg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.72f) else palette.specularMid,
        animationSpec = tween(220),
        label = "chip-border"
    )

    Row(
        modifier = modifier
            .height(36.dp)
            .glassPressScale(interactionSource, pressedScale = 0.94f)
            .clip(RoundedCornerShape(GlassRadii.Control))
            .background(bgColor)
            .border(0.85.dp, borderColor, RoundedCornerShape(GlassRadii.Control))
            .clickable(
                interactionSource = interactionSource,
                indication = LiquidGlassPressIndication(palette.accent),
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            color = fgColor,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 13.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val count = options.size.coerceAtLeast(1)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .liquidGlass(
                shape = RoundedCornerShape(GlassRadii.Control),
                tier = GlassTier.Thin,
                elevation = 2.dp
            )
            .padding(3.dp)
    ) {
        val segmentWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "segmented-offset"
        )
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .liquidGlass(
                    shape = RoundedCornerShape(GlassRadii.Small),
                    tier = GlassTier.Regular,
                    tintOverride = if (palette.isDark) {
                        lerpColor(palette.glassRegular, palette.accent, 0.22f)
                    } else {
                        Color.White.copy(alpha = 0.92f)
                    },
                    elevation = 4.dp,
                    borderAlphaMultiplier = 1.1f
                )
        )
        Row(Modifier.fillMaxSize()) {
            options.forEach { option ->
                val active = option == selectedOption
                val textColor by animateColorAsState(
                    targetValue = if (active) palette.textPrimary else palette.textSecondary,
                    animationSpec = tween(200),
                    label = "seg-text"
                )
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(GlassRadii.Small))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onOptionSelected(option) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        color = textColor,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

data class GlassNavDestination(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

/**
 * Floating Liquid Glass navigation bar with a spring-animated translucent lens indicator.
 * Floats cleanly above system navigation bars with edge-to-edge transparency.
 */
@Composable
fun FloatingGlassNavBar(
    destinations: List<GlassNavDestination>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val selectedIndex = destinations.indexOfFirst { it.id == selectedId }
    val count = destinations.size.coerceAtLeast(1)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = if (count >= 5) 12.dp else 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(64.dp)
                .liquidGlass(
                    shape = RoundedCornerShape(GlassRadii.Bar),
                    tier = GlassTier.Chrome,
                    elevation = 8.dp,
                    borderAlphaMultiplier = 1.18f,
                    highlightStrength = 1.12f
                )
                .padding(4.dp)
        ) {
            val slotWidth = maxWidth / count
            if (selectedIndex >= 0) {
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "nav-lens-offset"
                )
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .liquidGlass(
                            shape = RoundedCornerShape(GlassRadii.Card),
                            tier = GlassTier.Regular,
                            tintOverride = if (palette.isDark) {
                                lerpColor(Color.White.copy(alpha = 0.14f), palette.accent.copy(alpha = 0.26f), 0.5f)
                            } else {
                                lerpColor(Color.White.copy(alpha = 0.96f), palette.accent.copy(alpha = 0.12f), 0.32f)
                            },
                            elevation = 2.dp,
                            borderAlphaMultiplier = 1.25f,
                            highlightStrength = 1.15f
                        )
                )
            }
            Row(Modifier.fillMaxSize()) {
                destinations.forEach { dest ->
                    val selected = dest.id == selectedId
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            if (palette.isDark) palette.textPrimary else palette.accent
                        } else {
                            palette.textSecondary
                        },
                        animationSpec = tween(220),
                        label = "nav-item-color"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.06f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "nav-icon-scale"
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(GlassRadii.Card))
                            .glassPressScale(interactionSource, pressedScale = 0.92f)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(dest.id) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.icon,
                            contentDescription = dest.label,
                            tint = contentColor,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = dest.label,
                            color = contentColor,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (count >= 5) 9.5.sp else 10.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlassSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSearch: (() -> Unit)? = null,
    leadingIcon: ImageVector = Icons.Outlined.Search,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderTint by animateColorAsState(
        targetValue = if (focused) palette.accent.copy(alpha = 0.8f) else palette.specularMid,
        animationSpec = tween(200),
        label = "search-border"
    )

    Row(
        modifier = modifier
            .height(50.dp)
            .liquidGlass(
                shape = RoundedCornerShape(GlassRadii.Input),
                tier = if (focused) GlassTier.Regular else GlassTier.Thin,
                borderAlphaMultiplier = 0.7f
            )
            .border(1.dp, borderTint, RoundedCornerShape(GlassRadii.Input))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = if (focused) palette.accent else palette.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = palette.textTertiary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = if (enabled) palette.textPrimary else palette.textTertiary
                ),
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(
                    imeAction = if (onSearch != null) ImeAction.Search else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
                interactionSource = interactionSource,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty() && enabled) {
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(palette.glassRegular)
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.action_clear),
                    tint = palette.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        if (trailingContent != null) {
            Spacer(Modifier.width(6.dp))
            trailingContent()
        }
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (focused) palette.accent.copy(alpha = 0.85f) else palette.specularMid,
        animationSpec = tween(200),
        label = "textfield-border"
    )
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (focused) palette.accent else palette.textSecondary,
            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .liquidGlass(
                    shape = RoundedCornerShape(GlassRadii.Input),
                    tier = GlassTier.Thin,
                    borderAlphaMultiplier = 0.5f
                )
                .border(1.dp, borderColor, RoundedCornerShape(GlassRadii.Input))
                .padding(horizontal = 16.dp, vertical = 13.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                cursorBrush = SolidColor(palette.accent),
                interactionSource = interactionSource,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "switch-thumb"
    )
    val trackColor by animateColorAsState(
        targetValue = when {
            checked && enabled -> palette.accent.copy(alpha = 0.9f)
            checked && !enabled -> palette.accent.copy(alpha = 0.45f)
            else -> palette.glassRegular
        },
        animationSpec = tween(220),
        label = "switch-track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked && enabled) palette.accent else palette.specularMid,
        animationSpec = tween(220),
        label = "switch-border"
    )

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(0.9.dp, borderColor, CircleShape)
            .then(
                if (enabled && onCheckedChange != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Switch,
                        onClick = { onCheckedChange(!checked) }
                    )
                } else Modifier
            )
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .shadow(4.dp, CircleShape, ambientColor = palette.shadowColor, spotColor = palette.shadowColor)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White,
                            if (palette.isDark) Color(0xFFEBE7E0) else Color(0xFFF6F6F9)
                        )
                    )
                )
        )
    }
}

@Composable
fun GlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier
            .widthIn(min = 180.dp)
            .background(palette.glassElevated),
        shape = RoundedCornerShape(20.dp),
        containerColor = palette.glassElevated,
        tonalElevation = 0.dp,
        shadowElevation = 18.dp,
        border = BorderStroke(0.9.dp, palette.specularTop.copy(alpha = if (palette.isDark) 0.34f else 0.78f)),
        content = content
    )
}

@Composable
fun GlassDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    destructive: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val palette = LocalGlassPalette.current
    val fg = when {
        !enabled -> palette.textTertiary
        destructive -> palette.danger
        selected -> palette.accent
        else -> palette.textPrimary
    }
    DropdownMenuItem(
        text = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        enabled = enabled,
        onClick = onClick,
        colors = MenuDefaults.itemColors(
            textColor = fg,
            leadingIconColor = fg,
            disabledTextColor = palette.textTertiary,
            disabledLeadingIconColor = palette.textTertiary
        ),
        modifier = modifier
    )
}

@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    showCloseButton: Boolean = true,
    maxWidth: Dp = 420.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.scrim)
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(GlassRadii.Dialog),
                        tier = GlassTier.Elevated,
                        elevation = 12.dp,
                        borderAlphaMultiplier = 1.2f,
                        highlightStrength = 1.15f
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                CompositionLocalProvider(LocalContentColor provides palette.textPrimary) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(contentPadding),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (showCloseButton) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                GlassIconButton(
                                    onClick = onDismissRequest,
                                    icon = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.action_close),
                                    size = 34.dp,
                                    iconSize = 17.dp,
                                    tier = GlassTier.Thin
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                        }
                        content()
                    }
                }
            }
        }
    }
}

@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = true,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(220)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(160))
            ) {
                Box(
                    modifier = modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .liquidGlass(
                            shape = RoundedCornerShape(GlassRadii.Sheet),
                            tier = GlassTier.Elevated,
                            elevation = 12.dp,
                            borderAlphaMultiplier = 1.18f,
                            highlightStrength = 1.1f
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    CompositionLocalProvider(LocalContentColor provides palette.textPrimary) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Drag handle
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(palette.textTertiary.copy(alpha = 0.55f))
                            )
                            Spacer(Modifier.height(16.dp))
                            content()
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { data ->
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .liquidGlass(
                    shape = RoundedCornerShape(GlassRadii.Card),
                    tier = GlassTier.Elevated,
                    elevation = 8.dp,
                    borderAlphaMultiplier = 1.1f
                )
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = data.visuals.message,
                color = palette.textPrimary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            data.visuals.actionLabel?.let { label ->
                Spacer(Modifier.width(10.dp))
                GlassTextButton(
                    text = label,
                    onClick = { data.performAction() },
                    color = palette.accent,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun GlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun GlassEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    iconTint: Color? = null,
    actionLabel: String? = null,
    actionEnabled: Boolean = true,
    onAction: (() -> Unit)? = null
) {
    val palette = LocalGlassPalette.current
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.Start
        ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint ?: palette.accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Start
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Start
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(18.dp))
                    GlassButton(
                        text = actionLabel,
                        onClick = onAction,
                        enabled = actionEnabled,
                        height = 44.dp
                    )
                }
        }
    }
}

@Composable
fun GlassShimmerBrush(): Brush {
    val palette = LocalGlassPalette.current
    val base = if (palette.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)
    val peak = if (palette.isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.72f)
    val transition = rememberInfiniteTransition(label = "glass-shimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glass-shimmer-x"
    )
    return Brush.linearGradient(
        colors = listOf(base, peak, base),
        start = Offset(translate, 0f),
        end = Offset(translate + 280f, 220f)
    )
}

@Composable
fun GlassLoadingGrid(
    modifier: Modifier = Modifier,
    count: Int = 8,
    contentPadding: PaddingValues = PaddingValues(bottom = 120.dp),
    userScrollEnabled: Boolean = true
) {
    val shimmer = GlassShimmerBrush()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = userScrollEnabled
    ) {
        items(count) {
            GlassSurface(
                shape = RoundedCornerShape(GlassRadii.Tile),
                tier = GlassTier.Thin
            ) {
                Column(Modifier.padding(9.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.80f)
                            .clip(RoundedCornerShape(GlassRadii.InnerMedia))
                            .background(shimmer)
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth(0.78f)
                            .height(13.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(shimmer)
                    )
                    Spacer(Modifier.height(7.dp))
                    Box(
                        Modifier
                            .fillMaxWidth(0.46f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmer)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(GlassRadii.Control))
                                .background(shimmer)
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(GlassRadii.Control))
                                .background(shimmer)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    val palette = LocalGlassPalette.current
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.7.dp,
        color = palette.divider
    )
}
