@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package space.swar4j.kosmos

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class GlassPalette(
    val isDark: Boolean,
    val themeId: String,
    val accent: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val accentGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val backdropBase: List<Color>,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val glassUltraThin: Color,
    val glassThin: Color,
    val glassRegular: Color,
    val glassThick: Color,
    val glassChrome: Color,
    val glassElevated: Color,
    val specularTop: Color,
    val specularMid: Color,
    val specularBottom: Color,
    val innerSheenTop: Color,
    val innerSheenBottom: Color,
    val selectedFill: Color,
    val scrim: Color,
    val divider: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val success: Color,
    val warning: Color,
    val shadowColor: Color,
    val imageOverlayScrim: Color,
    val imageBadgeFill: Color,
    val imageBadgeText: Color,
    val imageBadgeBorder: Color
)

private val AmberGlassPalette = GlassPalette(
    isDark = true,
    themeId = "default",
    accent = Color(0xFFE8B15A),
    accentSecondary = Color(0xFFC9844A),
    onAccent = Color(0xFF1A1004),
    accentGlow = Color(0x33E8B15A),
    textPrimary = Color(0xFFF6EDE0),
    textSecondary = Color(0xC9D9C8B0),
    textTertiary = Color(0x8AA89478),
    backdropBase = listOf(Color(0xFF120E0C), Color(0xFF1A1410), Color(0xFF16110E), Color(0xFF0C0908)),
    orbPrimary = Color(0x5CE0A24A),
    orbSecondary = Color(0x3A8A5A32),
    orbTertiary = Color(0x2E3A2A22),
    glassUltraThin = Color(0x1AFFFFFF),
    glassThin = Color(0x26FFF6EA),
    glassRegular = Color(0x33FFF4E6),
    glassThick = Color(0xE01C1612),
    glassChrome = Color(0xD4181411),
    glassElevated = Color(0xEB1A1512),
    specularTop = Color(0x8AFFFFFF),
    specularMid = Color(0x38FFF1DC),
    specularBottom = Color(0x4AE0B070),
    innerSheenTop = Color(0x38FFFFFF),
    innerSheenBottom = Color(0x00FFFFFF),
    selectedFill = Color(0x3DE8B15A),
    scrim = Color(0xB3080605),
    divider = Color(0x28F0E2CC),
    danger = Color(0xFFE86A5C),
    onDanger = Color(0xFF2A0705),
    dangerContainer = Color(0x40E0564C),
    success = Color(0xFF7DCE8A),
    warning = Color(0xFFE8C06A),
    shadowColor = Color(0x66000000),
    imageOverlayScrim = Color(0xB0080605),
    imageBadgeFill = Color(0xB3120E0C),
    imageBadgeText = Color(0xFFFFF8EE),
    imageBadgeBorder = Color(0x55FFFFFF)
)

private val PureDarkGlassPalette = GlassPalette(
    isDark = true,
    themeId = "dark",
    accent = Color(0xFFE6D3B0),
    accentSecondary = Color(0xFF9AABBE),
    onAccent = Color(0xFF16120C),
    accentGlow = Color(0x2EE6D3B0),
    textPrimary = Color(0xFFF3F0EA),
    textSecondary = Color(0xC2D4CFC6),
    textTertiary = Color(0x85A8A39A),
    backdropBase = listOf(Color(0xFF0C0C0F), Color(0xFF141418), Color(0xFF101014), Color(0xFF08080A)),
    orbPrimary = Color(0x628A7A5A),
    orbSecondary = Color(0x483C4658),
    orbTertiary = Color(0x34383840),
    glassUltraThin = Color(0x16FFFFFF),
    glassThin = Color(0x22FFFFFF),
    glassRegular = Color(0x2CFFFFFF),
    glassThick = Color(0xE0121316),
    glassChrome = Color(0xD6101114),
    glassElevated = Color(0xEC121316),
    specularTop = Color(0x7AFFFFFF),
    specularMid = Color(0x30FFFFFF),
    specularBottom = Color(0x38E6D3B0),
    innerSheenTop = Color(0x2EFFFFFF),
    innerSheenBottom = Color(0x00FFFFFF),
    selectedFill = Color(0x38E6D3B0),
    scrim = Color(0xC0000000),
    divider = Color(0x24FFFFFF),
    danger = Color(0xFFE87070),
    onDanger = Color(0xFF2A0705),
    dangerContainer = Color(0x3BE05656),
    success = Color(0xFF78D08C),
    warning = Color(0xFFE8C878),
    shadowColor = Color(0x77000000),
    imageOverlayScrim = Color(0xB4000000),
    imageBadgeFill = Color(0xB30C0D10),
    imageBadgeText = Color(0xFFF7F5F1),
    imageBadgeBorder = Color(0x4DFFFFFF)
)

private val ForestGlassPalette = GlassPalette(
    isDark = true,
    themeId = "forest",
    accent = Color(0xFF8FCB9A),
    accentSecondary = Color(0xFF6AA392),
    onAccent = Color(0xFF07160C),
    accentGlow = Color(0x2E8FCB9A),
    textPrimary = Color(0xFFE8F3EA),
    textSecondary = Color(0xC2C4D8C8),
    textTertiary = Color(0x8596B09A),
    backdropBase = listOf(Color(0xFF07110C), Color(0xFF0C1A13), Color(0xFF0A1612), Color(0xFF050C08)),
    orbPrimary = Color(0x4A3E8A58),
    orbSecondary = Color(0x333A6E62),
    orbTertiary = Color(0x24284830),
    glassUltraThin = Color(0x1AE8FFF0),
    glassThin = Color(0x26E4F8EA),
    glassRegular = Color(0x32DDF4E6),
    glassThick = Color(0xE00C1C14),
    glassChrome = Color(0xD40A1812),
    glassElevated = Color(0xEC0B1913),
    specularTop = Color(0x80F2FFF6),
    specularMid = Color(0x34D4F0DE),
    specularBottom = Color(0x4088C9A0),
    innerSheenTop = Color(0x30F2FFF6),
    innerSheenBottom = Color(0x00FFFFFF),
    selectedFill = Color(0x3A8FCB9A),
    scrim = Color(0xB3040806),
    divider = Color(0x28D4F0DE),
    danger = Color(0xFFE87870),
    onDanger = Color(0xFF280606),
    dangerContainer = Color(0x3DE05656),
    success = Color(0xFF86D89A),
    warning = Color(0xFFE8C878),
    shadowColor = Color(0x66000804),
    imageOverlayScrim = Color(0xB0040A07),
    imageBadgeFill = Color(0xB30A1812),
    imageBadgeText = Color(0xFFF2FFF6),
    imageBadgeBorder = Color(0x4DD8F4E4)
)

private val LightGlassPalette = GlassPalette(
    isDark = false,
    themeId = "light",
    accent = Color(0xFF9A5A12),
    accentSecondary = Color(0xFF3D5A73),
    onAccent = Color(0xFFFFFBF6),
    accentGlow = Color(0x249A5A12),
    textPrimary = Color(0xFF14161A),
    textSecondary = Color(0xFF3C414A),
    textTertiary = Color(0xFF5C6270),
    backdropBase = listOf(Color(0xFFD4D1CB), Color(0xFFC9CDD4), Color(0xFFD0CDC6), Color(0xFFC4C8D0)),
    orbPrimary = Color(0x5AC4A06E),
    orbSecondary = Color(0x4A7E93A8),
    orbTertiary = Color(0x3AB7B1A4),
    glassUltraThin = Color(0xC7F7F5F1),
    glassThin = Color(0xD9F8F6F2),
    glassRegular = Color(0xE6F9F7F3),
    glassThick = Color(0xF2FBFAF7),
    glassChrome = Color(0xEEF4F2EE),
    glassElevated = Color(0xF7FCFBF8),
    specularTop = Color(0xFFFFFFFF),
    specularMid = Color(0xCCFFFFFF),
    specularBottom = Color(0x7314161A),
    innerSheenTop = Color(0xE6FFFFFF),
    innerSheenBottom = Color(0x22FFFFFF),
    selectedFill = Color(0x339A5A12),
    scrim = Color(0x73121418),
    divider = Color(0x3314161A),
    danger = Color(0xFFB43333),
    onDanger = Color(0xFFFFFFFF),
    dangerContainer = Color(0x22C93838),
    success = Color(0xFF1C7A42),
    warning = Color(0xFF9A6408),
    shadowColor = Color(0x33161A20),
    imageOverlayScrim = Color(0xA30E1014),
    imageBadgeFill = Color(0xB3121418),
    imageBadgeText = Color(0xFFFFFFFF),
    imageBadgeBorder = Color(0x66FFFFFF)
)

val LocalGlassPalette = staticCompositionLocalOf { AmberGlassPalette }

private val AmberDark = darkColorScheme(
    primary = AmberGlassPalette.accent,
    onPrimary = AmberGlassPalette.onAccent,
    primaryContainer = Color(0xFF4A3010),
    onPrimaryContainer = Color(0xFFFFE9C7),
    secondary = Color(0xFFC9844A),
    onSecondary = Color(0xFF241502),
    background = Color(0xFF0C0908),
    onBackground = AmberGlassPalette.textPrimary,
    surface = Color(0xFF1A1512),
    onSurface = AmberGlassPalette.textPrimary,
    surfaceVariant = Color(0xFF26201A),
    onSurfaceVariant = AmberGlassPalette.textSecondary,
    error = AmberGlassPalette.danger,
    onError = AmberGlassPalette.onDanger,
    errorContainer = Color(0xFF5C1A12),
    onErrorContainer = Color(0xFFFFE5E2),
    outline = Color(0xFF6A5A48),
    inverseSurface = Color(0xFFF6EDE0),
    inverseOnSurface = Color(0xFF0C0908),
    inversePrimary = Color(0xFF8B5000),
    surfaceTint = AmberGlassPalette.accent
)

private val PureDark = darkColorScheme(
    primary = PureDarkGlassPalette.accent,
    onPrimary = PureDarkGlassPalette.onAccent,
    primaryContainer = Color(0xFF3E3420),
    onPrimaryContainer = Color(0xFFFFE9C7),
    secondary = Color(0xFF9AABBE),
    onSecondary = Color(0xFF101418),
    background = Color(0xFF050506),
    onBackground = PureDarkGlassPalette.textPrimary,
    surface = Color(0xFF121316),
    onSurface = PureDarkGlassPalette.textPrimary,
    surfaceVariant = Color(0xFF202229),
    onSurfaceVariant = PureDarkGlassPalette.textSecondary,
    error = PureDarkGlassPalette.danger,
    onError = PureDarkGlassPalette.onDanger,
    outline = Color(0xFF5E5A54),
    surfaceTint = PureDarkGlassPalette.accent
)

private val ForestDark = darkColorScheme(
    primary = ForestGlassPalette.accent,
    onPrimary = ForestGlassPalette.onAccent,
    primaryContainer = Color(0xFF1A3C28),
    onPrimaryContainer = Color(0xFFDFF8E4),
    secondary = Color(0xFF6AA392),
    onSecondary = Color(0xFF062022),
    background = Color(0xFF050C08),
    onBackground = ForestGlassPalette.textPrimary,
    surface = Color(0xFF0B1913),
    onSurface = ForestGlassPalette.textPrimary,
    surfaceVariant = Color(0xFF163024),
    onSurfaceVariant = ForestGlassPalette.textSecondary,
    error = ForestGlassPalette.danger,
    onError = ForestGlassPalette.onDanger,
    outline = Color(0xFF4C7257),
    surfaceTint = ForestGlassPalette.accent
)

private val CleanLight = lightColorScheme(
    primary = LightGlassPalette.accent,
    onPrimary = LightGlassPalette.onAccent,
    primaryContainer = Color(0xFFF0D7B4),
    onPrimaryContainer = Color(0xFF2A1908),
    secondary = LightGlassPalette.accentSecondary,
    onSecondary = Color.White,
    background = Color(0xFFD0CDC6),
    onBackground = LightGlassPalette.textPrimary,
    surface = Color(0xFFF8F6F2),
    onSurface = LightGlassPalette.textPrimary,
    surfaceVariant = Color(0xFFE6E3DC),
    onSurfaceVariant = LightGlassPalette.textSecondary,
    error = LightGlassPalette.danger,
    onError = LightGlassPalette.onDanger,
    outline = Color(0xFF8A8C94),
    surfaceTint = LightGlassPalette.accent
)

private fun outfitFont(weight: Int) = Font(
    resId = R.font.outfit,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

private fun frauncesFont(weight: Int, opticalSize: Float) = Font(
    resId = R.font.fraunces,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.Setting("opsz", opticalSize),
        FontVariation.Setting("SOFT", 28f),
        FontVariation.Setting("WONK", 0f)
    )
)

val ArkaDisplayFamily = FontFamily(
    frauncesFont(500, 48f),
    frauncesFont(600, 36f),
    frauncesFont(700, 28f)
)

val ArkaUiFamily = FontFamily(
    outfitFont(400),
    outfitFont(500),
    outfitFont(600),
    outfitFont(700)
)

private val ArkaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = ArkaDisplayFamily,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ArkaDisplayFamily,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.45).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ArkaDisplayFamily,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = ArkaDisplayFamily,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.25).sp
    ),
    titleMedium = TextStyle(
        fontFamily = ArkaUiFamily,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.05).sp
    ),
    titleSmall = TextStyle(
        fontFamily = ArkaUiFamily,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ArkaUiFamily,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontFamily = ArkaUiFamily,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontFamily = ArkaUiFamily,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontFamily = ArkaUiFamily,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.05.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ArkaUiFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.08.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ArkaUiFamily,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.12.sp
    )
)

private val ArkaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

fun glassPaletteFor(themeMode: String, systemDark: Boolean): GlassPalette = when (themeMode) {
    "light" -> LightGlassPalette
    "dark" -> PureDarkGlassPalette
    "forest" -> ForestGlassPalette
    "system" -> if (systemDark) PureDarkGlassPalette else LightGlassPalette
    else -> AmberGlassPalette
}

@Composable
fun KosmosTheme(themeMode: String = "default", content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val scheme = when (themeMode) {
        "default" -> AmberDark
        "light" -> CleanLight
        "dark" -> PureDark
        "forest" -> ForestDark
        "system" -> if (systemDark) PureDark else CleanLight
        else -> AmberDark
    }
    val glassPalette = glassPaletteFor(themeMode, systemDark)
    MaterialTheme(
        colorScheme = scheme,
        typography = ArkaTypography,
        shapes = ArkaShapes
    ) {
        CompositionLocalProvider(
            LocalContentColor provides glassPalette.textPrimary,
            LocalGlassPalette provides glassPalette
        ) {
            content()
        }
    }
}
