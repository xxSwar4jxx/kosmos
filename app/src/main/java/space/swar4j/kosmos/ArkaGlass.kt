package space.swar4j.kosmos

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Theme-aware liquid-glass treatment. Uses the active theme's own palette,
 * so the glass tint follows the active Dark or Light appearance.
 */
@Composable
fun Modifier.arkaGlass(
    cornerRadius: Dp = 22.dp,
    fillAlpha: Float = 0.58f
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(12.dp, shape, clip = false, ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(
                    MaterialTheme.colorScheme.surface.copy(alpha = fillAlpha + 0.12f),
                    MaterialTheme.colorScheme.surface.copy(alpha = fillAlpha * 0.72f),
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = fillAlpha * 0.58f)
                )
            ),
            shape
        )

}
