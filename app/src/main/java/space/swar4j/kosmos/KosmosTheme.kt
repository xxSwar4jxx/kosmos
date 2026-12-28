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
    accent = Color(0xFFE2A24A),
    accentSecondary = Color(0xFFC9844A),
    onAccent = Color(0xFF1A1006),
    accentGlow = Color(0x33E2A24A),
    textPrimary = Color(0xFFF6EDE0),
    textSecondary = Color(0xC9D8C8B4),
    textTertiary = Color(0x8AA89480),
    backdropBase = listOf(Color(0xFF0C0A09), Color(0xFF14110E), Color(0xFF1A1410), Color(0xFF090807)),
    orbPrimary = Color(0x3DC48A3A),
    orbSecondary = Color(0x287A4E2A),
    orbTertiary = Color(0x223A2A22),
    glassUltraThin = Color(0x1AFFF6EA),
    glassThin = Color(0x26FFF4E6),
    glassRegular = Color(0x33F8EDE0),
    glassThick = Color(0xD4181411),
    glassChrome = Color(0xC4161210),
    glassElevated = Color(0xE014110F),
    specularTop = Color(0x8AFFF6EA),
    specularMid = Color(0x33FFFFFF),
    specularBottom = Color(0x42C9924A),
    innerSheenTop = Color(0x38FFF8EE),
    innerSheenBottom = Color(0x00FFFFFF),
    selectedFill = Color(0x3DE2A24A),
    scrim = Color(0xA3080706),
    divider = Color(0x24F6EDE0),
    danger = Color(0xFFE07068),
    onDanger = Color(0xFF2A0A08),
    dangerContainer = Color(0x3DE07068),
    success = Color(0xFF7DCA8A),
    warning = Color(0xFFE0B45A),
    shadowColor = Color(0x66000000),
    imageOverlayScrim = Color(0xB0080706),
    imageBadgeFill = Color(0x9914100C),
    imageBadgeText = Color(0xFFF8F1E6),
    imageBadgeBorder = Color(0x4DFFF4E6)
)

private val PureDarkGlassPalette = GlassPalette(
    isDark = true,
    themeId = "dark",
    accent = Color(0xFFE8D2A8),
    accentSecondary = Color(0xFFB7C4D6),
    onAccent = Color(0xFF16120A),
    accentGlow = Color(0x2EE8D2A8),
    textPrimary = Color(0xFFF3F0EA),
    textSecondary = Color(0xC2D4D0C8),
    textTertiary = Color(0x85B0ACA4),
    backdropBase = listOf(Color(0xFF080809), Color(0xFF0E0E10), Color(0xFF121214), Color(0xFF060607)),
    orbPrimary = Color(0x2E8A7A58),
    orbSecondary = Color(0x24384858),
    orbTertiary = Color(0x1C2A2C32),
    glassUltraThin = Color(0x16FFFFFF),
    glassThin = Color(0x22FFFFFF),
    glassRegular = Color(0x2CFFFFFF),
    glassThick = Color(0xD4121316),
    glassChrome = Color(0xC4101114),
    glassElevated = Color(0xE0101114),
    specularTop = Color(0x7AFFFFFF),
    specularMid = Color(0x2EFFFFFF),
    specularBottom = Color(0x38E8D2A8),
    innerSheenTop = Color(0x30FFFFFF),
    innerSheenBottom = Color(0x00FFFFFF),
    selectedFill = Color(0x38E8D2A8),
    scrim = Color(0xB0000000),
    divider = Color(0x22FFFFFF),
    danger = Color(0xFFE27878),
    onDanger = Color(0xFF2A0808),
    dangerContainer = Color(0x3BE27878),
    success = Color(0xFF7ED492),
    warning = Color(0xFFE2C06A),
    shadowColor = Color(0x73000000),
    imageOverlayScrim = Color(0xB0000000),
    imageBadgeFill = Color(0x990C0D10),
    imageBadgeText = Color(0xFFF7F5F1),
    imageBadgeBorder = Color(0x47FFFFFF)
)

private val ForestGlassPalette = GlassPalette(
    isDark = true,
    themeId = "forest",
    accent = Color(0xFF8FCB9C),
    accentSecondary = Color(0xFF6AA8A4),
    onAccent = Color(0xFF07160C),
    accentGlow = Color(0x2E8FCB9C),
    textPrimary = Color(0xFFE8F3EA),
    textSecondary = Color(0xC2C5DCC9),
    textTertiary = Color(0x85A3BBA8),
    backdropBase = listOf(Color(0xFF07110C), Color(0xFF0C1A13), Color(0xFF102018), Color(0xFF050C08)),
    orbPrimary = Color(0x2E3F8A58),
    orbSecondary = Color(0x243A6E68),
    orbTertiary = Color(0x1C2A4A34),
    glassUltraThin = Color(0x1AE6F6EA),
    glassThin = Color(0x26E0F3E6),
    glassRegular = Color(0x33D8EFE0),
    glassThick = Color(0xD40C1C14),
    glassChrome = Color(0xC40A1812),
    glassElevated = Color(0xE00A1812),
    specularTop = Color(0x80F0FFF4),
    specularMid = Color(0x33D6F0DE),
    specularBottom = Color(0x3D7FBF90),
    innerSheenTop = Color(0x32E8FFF0),
    innerSheenBottom = Color(0x00FFFFFF),
    selectedFill = Color(0x3A8FCB9C),
    scrim = Color(0xA3040A07),
    divider = Color(0x24D6F0DE),
    danger = Color(0xFFE07A7A),
    onDanger = Color(0xFF2A0808),
    dangerContainer = Color(0x3DE07A7A),
    success = Color(0xFF86D89A),
    warning = Color(0xFFE0C06A),
    shadowColor = Color(0x66000804),
    imageOverlayScrim = Color(0xB0040A07),
    imageBadgeFill = Color(0x990A1812),
    imageBadgeText = Color(0xFFF2FBF4),
    imageBadgeBorder = Color(0x4DD6F0DE)
)

private val LightGlassPalette = GlassPalette(
    isDark = false,
    themeId = "light",
    accent = Color(0xFF9A5A12),
    accentSecondary = Color(0xFF3F5F86),
    onAccent = Color(0xFFFFFBF6),
    accentGlow = Color(0x249A5A12),
    textPrimary = Color(0xFF1C1A17),
    textSecondary = Color(0xFF4E4A44),
    textTertiary = Color(0xFF7A756C),
    backdropBase = listOf(Color(0xFFF3EEE6), Color(0xFFEBE6DC), Color(0xFFF0EBE3), Color(0xFFE6E1D8)),
    orbPrimary = Color(0x55D8B07A),
    orbSecondary = Color(0x3A90A4B8),
    orbTertiary = Color(0x2AC8B8A4),
    glassUltraThin = Color(0xB8FFFFFF),
    glassThin = Color(0xCCFFFFFF),
    glassRegular = Color(0xDCFFFFFF),
    glassThick = Color(0xF0FBF8F3),
    glassChrome = Color(0xE8FFFCF7),
    glassElevated = Color(0xF5FFFCF8),
    specularTop = Color(0xFFFFFFFF),
    specularMid = Color(0x66C8C0B4),
    specularBottom = Color(0x4D1C1A17),
    innerSheenTop = Color(0xCCFFFFFF),
    innerSheenBottom = Color(0x18FFFFFF),
    selectedFill = Color(0x249A5A12),
    scrim = Color(0x661C1A17),
    divider = Color(0x1F1C1A17),
    danger = Color(0xFFB43333),
    onDanger = Color(0xFFFFFFFF),
    dangerContainer = Color(0x22B43333),
    success = Color(0xFF1F7A42),
    warning = Color(0xFF9A6800),
    shadowColor = Color(0x331C1A17),
    imageOverlayScrim = Color(0xA3141210),
    imageBadgeFill = Color(0xA3141210),
    imageBadgeText = Color(0xFFFFFBF6),
    imageBadgeBorder = Color(0x59FFFFFF)
)

val LocalGlassPalette = staticCompositionLocalOf { AmberGlassPalette }

private val AmberDark = darkColorScheme(
    primary = AmberGlassPalette.accent,
    onPrimary = AmberGlassPalette.onAccent,
    primaryContainer = Color(0xFF4A3010),
    onPrimaryContainer = Color(0xFFFFE9C7),
    secondary = Color(0xFFD4A05A),
    onSecondary = Color(0xFF241502),
    background = Color(0xFF090807),
    onBackground = AmberGlassPalette.textPrimary,
    surface = Color(0xFF161310),
    onSurface = AmberGlassPalette.textPrimary,
    surfaceVariant = Color(0xFF24201B),
    onSurfaceVariant = AmberGlassPalette.textSecondary,
    error = AmberGlassPalette.danger,
    onError = AmberGlassPalette.onDanger,
    errorContainer = Color(0xFF5C1A12),
    onErrorContainer = Color(0xFFFFE5E2),
    outline = Color(0xFF6A5A48),
    inverseSurface = Color(0xFFF6EDE0),
    inverseOnSurface = Color(0xFF090807),
    inversePrimary = Color(0xFF8B5000),
    surfaceTint = AmberGlassPalette.accent
)

private val PureDark = darkColorScheme(
    primary = PureDarkGlassPalette.accent,
    onPrimary = PureDarkGlassPalette.onAccent,
    primaryContainer = Color(0xFF3E3018),
    onPrimaryContainer = Color(0xFFFFE9C7),
    secondary = Color(0xFFD8C4A0),
    onSecondary = Color(0xFF241600),
    background = Color(0xFF060607),
    onBackground = PureDarkGlassPalette.textPrimary,
    surface = Color(0xFF121316),
    onSurface = PureDarkGlassPalette.textPrimary,
    surfaceVariant = Color(0xFF202228),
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
    secondary = Color(0xFF6AA8A4),
    onSecondary = Color(0xFF062022),
    background = Color(0xFF050C08),
    onBackground = ForestGlassPalette.textPrimary,
    surface = Color(0xFF0E1C15),
    onSurface = ForestGlassPalette.textPrimary,
    surfaceVariant = Color(0xFF183026),
    onSurfaceVariant = ForestGlassPalette.textSecondary,
    error = ForestGlassPalette.danger,
    onError = ForestGlassPalette.onDanger,
    outline = Color(0xFF4C7257),
    surfaceTint = ForestGlassPalette.accent
)

private val CleanLight = lightColorScheme(
    primary = LightGlassPalette.accent,
    onPrimary = LightGlassPalette.onAccent,
    primaryContainer = Color(0xFFFFE4C4),
    onPrimaryContainer = Color(0xFF2A1908),
    secondary = LightGlassPalette.accentSecondary,
    onSecondary = Color.White,
    background = Color(0xFFF3EEE6),
    onBackground = LightGlassPalette.textPrimary,
    surface = Color(0xFFFFFCF8),
    onSurface = LightGlassPalette.textPrimary,
    surfaceVariant = Color(0xFFE8E2D8),
    onSurfaceVariant = LightGlassPalette.textSecondary,
    error = LightGlassPalette.danger,
    onError = LightGlassPalette.onDanger,
    outline = Color(0xFF8A847A),
    surfaceTint = LightGlassPalette.accent
)

private val Newsreader = FontFamily(
    Font(R.font.newsreader_regular, FontWeight.Normal),
    Font(R.font.newsreader_medium, FontWeight.Medium),
    Font(R.font.newsreader_semibold, FontWeight.SemiBold),
    Font(R.font.newsreader_bold, FontWeight.Bold)
)

private val SourceSans = FontFamily(
    Font(R.font.source_sans_regular, FontWeight.Normal),
    Font(R.font.source_sans_medium, FontWeight.Medium),
    Font(R.font.source_sans_semibold, FontWeight.SemiBold),
    Font(R.font.source_sans_bold, FontWeight.Bold)
)

private val ArkaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = Newsreader,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Newsreader,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = Newsreader,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = Newsreader,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontFamily = SourceSans,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.05).sp
    ),
    titleSmall = TextStyle(
        fontFamily = SourceSans,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = SourceSans,
        fontSize = 16.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontFamily = SourceSans,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontFamily = SourceSans,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontFamily = SourceSans,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.05.sp
    ),
    labelMedium = TextStyle(
        fontFamily = SourceSans,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.12.sp
    ),
    labelSmall = TextStyle(
        fontFamily = SourceSans,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.18.sp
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
