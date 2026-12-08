package space.swar4j.kosmos

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ArkaDark = darkColorScheme(
    primary = Color(0xFFE7F0FF),
    onPrimary = Color(0xFF142033),
    primaryContainer = Color(0xFF293B55),
    onPrimaryContainer = Color(0xFFE7F0FF),
    secondary = Color(0xFFB8CBE5),
    onSecondary = Color(0xFF182538),
    background = Color(0xFF080B12),
    onBackground = Color(0xFFEAF0FA),
    surface = Color(0xFF151C29),
    onSurface = Color(0xFFEAF0FA),
    surfaceVariant = Color(0xFF202B3B),
    onSurfaceVariant = Color(0xFFB8C4D6),
    outline = Color(0xFF64748B),
    scrim = Color(0xCC02050A),
    surfaceTint = Color(0xFFB8CBE5)
)

private val ArkaLight = lightColorScheme(
    primary = Color(0xFF263D5A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9FA),
    onPrimaryContainer = Color(0xFF172A42),
    secondary = Color(0xFF536A86),
    onSecondary = Color.White,
    background = Color(0xFFEAF0F8),
    onBackground = Color(0xFF182538),
    surface = Color(0xFFF8FAFE),
    onSurface = Color(0xFF182538),
    surfaceVariant = Color(0xFFDDE6F1),
    onSurfaceVariant = Color(0xFF53647A),
    outline = Color(0xFF9AAAC0),
    scrim = Color(0x660D1A2B),
    surfaceTint = Color(0xFF536A86)
)

@Composable
fun KosmosTheme(themeMode: String = "dark", content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) ArkaDark else ArkaLight, content = content)
}
