package space.swar4j.kosmos

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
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
    accent = Color(0xFFFFB74D),
    accentSecondary = Color(0xFFFF7A59),
    onAccent = Color(0xFF1E1102),
    accentGlow = Color(0x66FFB74D),
    textPrimary = Color(0xFFFFF4E2),
    textSecondary = Color(0xB8F5DFC2),
    textTertiary = Color(0x80E8CBA4),
    backdropBase = listOf(Color(0xFF100B1B), Color(0xFF1E0F1E), Color(0xFF2D1910), Color(0xFF0A0A0E)),
    orbPrimary = Color(0x85FF8F3F),
    orbSecondary = Color(0x709C4DFF),
    orbTertiary = Color(0x55E94C77),
    glassUltraThin = Color(0x17FFFFFF),
    glassThin = Color(0x21FFFFFF),
    glassRegular = Color(0x2AFFFFFF),
    glassThick = Color(0xCC1A141E),
    glassChrome = Color(0xB818131E),
    glassElevated = Color(0xDC16121C),
    specularTop = Color(0x66FFFFFF),
    specularMid = Color(0x29FFFFFF),
    specularBottom = Color(0x38FFD090),
    innerSheenTop = Color(0x2EFFFFFF),
    innerSheenBottom = Color(0x00FFFFFF),
    selectedFill = Color(0x45FFB74D),
    scrim = Color(0x99060509),
    divider = Color(0x22FFFFFF),
    danger = Color(0xFFFF6B6B),
    onDanger = Color(0xFF260505),
    dangerContainer = Color(0x40FF5252),
    success = Color(0xFF69DB7C),
    warning = Color(0xFFFFCA61),
    shadowColor = Color(0x88000000),
    imageOverlayScrim = Color(0xA607050A),
    imageBadgeFill = Color(0x8A120E16),
    imageBadgeText = Color(0xFFFFFFFF),
    imageBadgeBorder = Color(0x40FFFFFF)
)

private val PureDarkGlassPalette = GlassPalette(
    isDark = true,
    themeId = "dark",
    accent = Color(0xFFFFD08A),
    accentSecondary = Color(0xFFA8C5FF),
    onAccent = Color(0xFF1A1204),
    accentGlow = Color(0x55FFD08A),
    textPrimary = Color(0xFFF7F4EE),
    textSecondary = Color(0xB3E7E2D8),
    textTertiary = Color(0x78CBC4B8),
    backdropBase = listOf(Color(0xFF070709), Color(0xFF0E0F14), Color(0xFF0B0B0D), Color(0xFF030304)),
    orbPrimary = Color(0x489B7D4E),
    orbSecondary = Color(0x403A527A),
    orbTertiary = Color(0x354B4D5C),
    glassUltraThin = Color(0x14FFFFFF),
    glassThin = Color(0x1DFFFFFF),
    glassRegular = Color(0x24FFFFFF),
    glassThick = Color(0xD4121316),
    glassChrome = Color(0xC2111216),
    glassElevated = Color(0xE0111216),
    specularTop = Color(0x5CFFFFFF),
    specularMid = Color(0x24FFFFFF),
    specularBottom = Color(0x2EFFE2B8),
    innerSheenTop = Color(0x26FFFFFF),
    innerSheenBottom = Color(0x00FFFFFF),
    selectedFill = Color(0x3DFFD08A),
    scrim = Color(0xAA000000),
    divider = Color(0x1FFFFFFF),
    danger = Color(0xFFFF7070),
    onDanger = Color(0xFF260505),
    dangerContainer = Color(0x3BFF5A5A),
    success = Color(0xFF72E289),
    warning = Color(0xFFFFCF70),
    shadowColor = Color(0x99000000),
    imageOverlayScrim = Color(0xA8000000),
    imageBadgeFill = Color(0x8C0C0D10),
    imageBadgeText = Color(0xFFFFFFFF),
    imageBadgeBorder = Color(0x3DFFFFFF)
)

private val ForestGlassPalette = GlassPalette(
    isDark = true,
    themeId = "forest",
    accent = Color(0xFF90DBA5),
    accentSecondary = Color(0xFF56C2C7),
    onAccent = Color(0xFF072112),
    accentGlow = Color(0x5990DBA5),
    textPrimary = Color(0xFFE9F8EC),
    textSecondary = Color(0xB8CBE6D0),
    textTertiary = Color(0x7DA8C9AE),
    backdropBase = listOf(Color(0xFF061610), Color(0xFF0B2219), Color(0xFF0A1D1B), Color(0xFF040D09)),
    orbPrimary = Color(0x6E3CB371),
    orbSecondary = Color(0x5A2A8C96),
    orbTertiary = Color(0x475EA866),
    glassUltraThin = Color(0x17E3FFEE),
    glassThin = Color(0x21DDFCEB),
    glassRegular = Color(0x2AD2F6E4),
    glassThick = Color(0xCC0D2018),
    glassChrome = Color(0xB80A1B14),
    glassElevated = Color(0xDC0B1C15),
    specularTop = Color(0x66EEFFF4),
    specularMid = Color(0x29D6F8E6),
    specularBottom = Color(0x3888E0B4),
    innerSheenTop = Color(0x2AE8FFF0),
    innerSheenBottom = Color(0x00FFFFFF),
    selectedFill = Color(0x4090DBA5),
    scrim = Color(0x99020906),
    divider = Color(0x22D6F5E3),
    danger = Color(0xFFFF7A7A),
    onDanger = Color(0xFF280606),
    dangerContainer = Color(0x3DFF5A5A),
    success = Color(0xFF7BE89A),
    warning = Color(0xFFFFD173),
    shadowColor = Color(0x88000A05),
    imageOverlayScrim = Color(0xA6030C08),
    imageBadgeFill = Color(0x8A0A1B14),
    imageBadgeText = Color(0xFFF2FFF6),
    imageBadgeBorder = Color(0x42D8F9E7)
)

private val LightGlassPalette = GlassPalette(
    isDark = false,
    themeId = "light",
    accent = Color(0xFFB86600),
    accentSecondary = Color(0xFF3E6CE8),
    onAccent = Color(0xFFFFFFFF),
    accentGlow = Color(0x40E08C1E),
    textPrimary = Color(0xFF17181C),
    textSecondary = Color(0xFF52555E),
    textTertiary = Color(0xFF7A7E89),
    backdropBase = listOf(Color(0xFFF6F2EC), Color(0xFFEDEFF7), Color(0xFFF4EDE6), Color(0xFFE9ECF2)),
    orbPrimary = Color(0x68FFBF73),
    orbSecondary = Color(0x558BB4FF),
    orbTertiary = Color(0x4CF5A2BE),
    glassUltraThin = Color(0x66FFFFFF),
    glassThin = Color(0x80FFFFFF),
    glassRegular = Color(0x99FFFFFF),
    glassThick = Color(0xDCFBFBFD),
    glassChrome = Color(0xCCFFFFFF),
    glassElevated = Color(0xE8FFFFFF),
    specularTop = Color(0xF0FFFFFF),
    specularMid = Color(0x88FFFFFF),
    specularBottom = Color(0x281B1D24),
    innerSheenTop = Color(0xB3FFFFFF),
    innerSheenBottom = Color(0x14FFFFFF),
    selectedFill = Color(0x2AB86600),
    scrim = Color(0x59121318),
    divider = Color(0x1A17181C),
    danger = Color(0xFFC93434),
    onDanger = Color(0xFFFFFFFF),
    dangerContainer = Color(0x20D93838),
    success = Color(0xFF1E8E4C),
    warning = Color(0xFFB87000),
    shadowColor = Color(0x22161A24),
    imageOverlayScrim = Color(0x9E0D0E12),
    imageBadgeFill = Color(0x9912131A),
    imageBadgeText = Color(0xFFFFFFFF),
    imageBadgeBorder = Color(0x55FFFFFF)
)

val LocalGlassPalette = staticCompositionLocalOf { AmberGlassPalette }

private val AmberDark = darkColorScheme(
    primary = AmberGlassPalette.accent,
    onPrimary = AmberGlassPalette.onAccent,
    primaryContainer = Color(0xFF563400),
    onPrimaryContainer = Color(0xFFFFE9C7),
    secondary = Color(0xFFFFC66E),
    onSecondary = Color(0xFF241502),
    background = Color(0xFF0A0A0E),
    onBackground = AmberGlassPalette.textPrimary,
    surface = Color(0xFF17131C),
    onSurface = AmberGlassPalette.textPrimary,
    surfaceVariant = Color(0xFF24202C),
    onSurfaceVariant = AmberGlassPalette.textSecondary,
    error = AmberGlassPalette.danger,
    onError = AmberGlassPalette.onDanger,
    errorContainer = Color(0xFF5C1A12),
    onErrorContainer = Color(0xFFFFE5E2),
    outline = Color(0xFF665647),
    inverseSurface = Color(0xFFFFF4E2),
    inverseOnSurface = Color(0xFF0A0A0E),
    inversePrimary = Color(0xFF8B5000),
    surfaceTint = AmberGlassPalette.accent
)

private val PureDark = darkColorScheme(
    primary = PureDarkGlassPalette.accent,
    onPrimary = PureDarkGlassPalette.onAccent,
    primaryContainer = Color(0xFF49300F),
    onPrimaryContainer = Color(0xFFFFE9C7),
    secondary = Color(0xFFE8C99A),
    onSecondary = Color(0xFF241600),
    background = Color(0xFF040406),
    onBackground = PureDarkGlassPalette.textPrimary,
    surface = Color(0xFF121317),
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
    primaryContainer = Color(0xFF1D442B),
    onPrimaryContainer = Color(0xFFDFF8E4),
    secondary = Color(0xFF56C2C7),
    onSecondary = Color(0xFF062022),
    background = Color(0xFF040D09),
    onBackground = ForestGlassPalette.textPrimary,
    surface = Color(0xFF0E2119),
    onSurface = ForestGlassPalette.textPrimary,
    surfaceVariant = Color(0xFF193226),
    onSurfaceVariant = ForestGlassPalette.textSecondary,
    error = ForestGlassPalette.danger,
    onError = ForestGlassPalette.onDanger,
    outline = Color(0xFF4C7257),
    surfaceTint = ForestGlassPalette.accent
)

private val CleanLight = lightColorScheme(
    primary = LightGlassPalette.accent,
    onPrimary = LightGlassPalette.onAccent,
    primaryContainer = Color(0xFFFFE2BC),
    onPrimaryContainer = Color(0xFF2A1908),
    secondary = LightGlassPalette.accentSecondary,
    onSecondary = Color.White,
    background = Color(0xFFF3F1EE),
    onBackground = LightGlassPalette.textPrimary,
    surface = Color(0xFFFFFFFF),
    onSurface = LightGlassPalette.textPrimary,
    surfaceVariant = Color(0xFFEBEBF0),
    onSurfaceVariant = LightGlassPalette.textSecondary,
    error = LightGlassPalette.danger,
    onError = LightGlassPalette.onDanger,
    outline = Color(0xFF8C8E98),
    surfaceTint = LightGlassPalette.accent
)

private val ArkaTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.15.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.25.sp
    )
)

private val ArkaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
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
