package app.hearth.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import app.hearth.ui.theme.LocalReduceMotion
import kotlin.math.sin

private const val GOO_SHADER = """
    uniform shader composable;
    uniform float2 resolution;
    uniform float time;
    
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / resolution.xy;
        half4 color = composable.eval(fragCoord);
        
        // Simple wave distortion for a "goo" effect
        float wave = sin(uv.y * 10.0 + time * 5.0) * 0.02;
        float2 distortedCoord = fragCoord + float2(wave * resolution.x, 0.0);
        
        return composable.eval(distortedCoord);
    }
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object AgslShaderHelper {
    fun createShader(): Any {
        return RuntimeShader(GOO_SHADER)
    }

    fun applyEffect(scope: GraphicsLayerScope, shader: Any, width: Float, height: Float, time: Float) {
        val runtimeShader = shader as? RuntimeShader ?: return
        runtimeShader.setFloatUniform("resolution", width, height)
        runtimeShader.setFloatUniform("time", time)
        scope.renderEffect = RenderEffect
            .createRuntimeShaderEffect(runtimeShader, "composable")
            .asComposeRenderEffect()
    }
}

@Composable
fun HearthIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    isFilled: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val reduceMotion = LocalReduceMotion.current
    val infiniteTransition = rememberInfiniteTransition(label = "LiquidAnimation")

    val animationProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = InfiniteRepeatableSpec(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WaveProgress"
    )

    val time = if (reduceMotion) 0f else animationProgress * 2f * Math.PI.toFloat()

    val runtimeShader: Any? = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                AgslShaderHelper.createShader()
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .size(24.dp)
            .graphicsLayer {
                if (!reduceMotion && isFilled && runtimeShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    try {
                        AgslShaderHelper.applyEffect(this, runtimeShader, size.width, size.height, time)
                    } catch (_: Throwable) {
                        // Safe fallback on any unexpected runtime rendering issue
                    }
                }
            }
            .drawWithCache {
                val wavePath = Path()
                if (isFilled && !reduceMotion) {
                    val width = size.width
                    val height = size.height
                    val waveHeight = height * 0.1f
                    // Fill level ranges from 0 to height
                    val fillLevel = height * 0.5f // Half full for example

                    wavePath.moveTo(0f, height)
                    wavePath.lineTo(0f, fillLevel)

                    val step = width / 10f
                    for (x in 0..width.toInt() step step.toInt()) {
                        val y = fillLevel + sin((x / width) * 2 * Math.PI + time).toFloat() * waveHeight
                        wavePath.lineTo(x.toFloat(), y)
                    }
                    wavePath.lineTo(width, fillLevel + sin(2 * Math.PI + time).toFloat() * waveHeight)
                    wavePath.lineTo(width, height)
                    wavePath.close()
                }

                onDrawWithContent {
                    if (isFilled) {
                        if (!reduceMotion) {
                            clipPath(wavePath) {
                                this@onDrawWithContent.drawContent()
                            }
                        } else {
                            // Draw full if filled but motion is reduced
                            drawContent()
                        }
                    } else {
                        // Outline mode, just draw normally
                        drawContent()
                    }
                }
            }
    ) {
        Icon(
            painter = rememberVectorPainter(image = imageVector),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.matchParentSize()
        )
    }
}
