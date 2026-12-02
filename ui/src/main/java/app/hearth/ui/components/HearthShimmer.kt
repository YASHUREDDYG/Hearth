package app.hearth.ui.components

import androidx.compose.animation.core.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

fun Modifier.hearthShimmer(): Modifier = composed {
    val shimmerColor1 = Color(0xFFE6E3D8)
    val shimmerColor2 = Color(0xFFFAF9F5)

    val infiniteTransition = rememberInfiniteTransition(label = "shimmer_transition")
    val translateAnim by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    this.then(
        Modifier.drawBehind {
            val width = size.width
            val height = size.height

            // Calculate a translation value that covers from completely off-screen left to completely off-screen right
            // We use 2x the width for the gradient size to make it smooth
            val offset = translateAnim * (width * 2f) - width

            val brush = Brush.linearGradient(
                colors = listOf(shimmerColor1, shimmerColor2, shimmerColor1),
                start = Offset(offset, 0f),
                end = Offset(offset + width, height)
            )
            drawRect(brush = brush)
        }
    )
}
