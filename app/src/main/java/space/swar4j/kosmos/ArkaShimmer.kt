package space.swar4j.kosmos

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme

/**
 * A soft diagonal loading sheen that travels from top-left to bottom-right.
 * Keep it subtle so skeleton content remains readable in both appearances.
 */
@Composable
fun Modifier.arkaShimmer(enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val shimmerColor = MaterialTheme.colorScheme.onSurface
    val transition = rememberInfiniteTransition(label = "arka-shimmer")
    val progress by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350),
            repeatMode = RepeatMode.Restart
        ),
        label = "arka-shimmer-progress"
    )
    return drawWithCache {
        val shine = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                shimmerColor.copy(alpha = 0.10f),
                shimmerColor.copy(alpha = 0.17f),
                Color.Transparent
            ),
            start = Offset(size.width * progress - size.height * 0.35f, 0f),
            end = Offset(size.width * progress + size.height * 0.35f, size.height)
        )
        onDrawWithContent {
            drawContent()
            drawRect(shine)
        }
    }
}
