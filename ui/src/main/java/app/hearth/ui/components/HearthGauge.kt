package app.hearth.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.math.sin

@Composable
fun HearthGauge(
    percentage: Float,
    modifier: Modifier = Modifier,
    waveColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave_transition")

    // Animate wave phase for the liquid effect
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    // Smoothly animate the target percentage level using spring physics
    val animatedPercentage by animateFloatAsState(
        targetValue = percentage.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "percentage"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Draw background
            drawRect(color = backgroundColor, size = Size(width, height))

            val amplitude = height * 0.05f
            val frequency = 1.5f

            // Calculate base Y position based on percentage (0 is bottom, 1 is top)
            val fillHeight = height * (1f - animatedPercentage)

            val path = Path().apply {
                moveTo(0f, height)

                // Draw the wave
                for (x in 0..width.toInt()) {
                    // Normalize x to 0..1
                    val normalizedX = x / width
                    val y = fillHeight + sin(normalizedX * frequency * 2 * Math.PI + phase) * amplitude
                    if (x == 0) {
                        lineTo(x.toFloat(), y.toFloat())
                    } else {
                        lineTo(x.toFloat(), y.toFloat())
                    }
                }

                lineTo(width, height)
                close()
            }

            drawPath(path = path, color = waveColor)
        }
    }
}
