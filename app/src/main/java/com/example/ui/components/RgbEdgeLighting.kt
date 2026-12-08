package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.model.RgbLightingMode

@Composable
fun RgbEdgeLightingOverlay(
    isActive: Boolean,
    amplitude: Float,
    mode: RgbLightingMode,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // Keep a rich subtle glow on edges whenever enabled, ramping to intense neon pulse when speaking/listening
    val targetAlpha = when {
        mode == RgbLightingMode.OFF -> 0f
        isActive -> (0.72f + amplitude * 0.28f).coerceIn(0f, 1f)
        else -> 0.42f
    }

    val activeAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "rgbEdgeAlpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "rgbEdge")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rgbSweepAngle"
    )

    val palette = remember(mode) {
        when (mode) {
            RgbLightingMode.PURPLE -> listOf(
                Color(0xFF4C00FF),
                Color(0xFF9D00FF),
                Color(0xFFFF00CC),
                Color(0xFF7B2CBF),
                Color(0xFF4C00FF)
            )
            RgbLightingMode.PINK -> listOf(
                Color(0xFFFF007F),
                Color(0xFFFF1EAD),
                Color(0xFFAA00FF),
                Color(0xFFFF3399),
                Color(0xFFFF007F)
            )
            RgbLightingMode.BLUE -> listOf(
                Color(0xFF0033FF),
                Color(0xFF0088FF),
                Color(0xFF00F0FF),
                Color(0xFF4C00FF),
                Color(0xFF0033FF)
            )
            RgbLightingMode.CYAN -> listOf(
                Color(0xFF00E5FF),
                Color(0xFF00FFAA),
                Color(0xFF0077FF),
                Color(0xFF00E5FF)
            )
            RgbLightingMode.RAINBOW -> listOf(
                Color(0xFFFF007F),
                Color(0xFF9D00FF),
                Color(0xFF0048FF),
                Color(0xFF00F5FF),
                Color(0xFF00FF88),
                Color(0xFFFF00D4),
                Color(0xFFFF007F)
            )
            RgbLightingMode.OFF -> listOf(Color.Transparent, Color.Transparent)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        content()
        if (activeAlpha > 0.01f && mode != RgbLightingMode.OFF) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val corner = 30.dp.toPx()

                val matrix = Matrix().apply { setRotate(angle, cx, cy) }

                fun makeRotatedSweepBrush(alphaFactor: Float): ShaderBrush {
                    val intColors = palette.map { it.copy(alpha = (activeAlpha * alphaFactor).coerceIn(0f, 1f)).toArgb() }.toIntArray()
                    return object : ShaderBrush() {
                        override fun createShader(size: Size): Shader {
                            return SweepGradient(cx, cy, intColors, null).apply {
                                setLocalMatrix(matrix)
                            }
                        }
                    }
                }

                // 1. Wide outer ambient neon bloom strictly hugging screen bezels
                val outerStroke = (if (isActive) 18.dp else 11.dp).toPx() + (amplitude * 12.dp.toPx())
                drawRoundRect(
                    brush = makeRotatedSweepBrush(0.24f),
                    topLeft = Offset(outerStroke / 2f, outerStroke / 2f),
                    size = Size(
                        width = (size.width - outerStroke).coerceAtLeast(0f),
                        height = (size.height - outerStroke).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = outerStroke)
                )

                // 2. Mid rich neon glow ring on screen perimeter
                val midStroke = (if (isActive) 8.5.dp else 5.5.dp).toPx() + (amplitude * 5.dp.toPx())
                drawRoundRect(
                    brush = makeRotatedSweepBrush(0.55f),
                    topLeft = Offset(midStroke / 2f, midStroke / 2f),
                    size = Size(
                        width = (size.width - midStroke).coerceAtLeast(0f),
                        height = (size.height - midStroke).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = midStroke)
                )

                // 3. Razor-sharp high-saturation inner edge ribbon
                val coreStroke = (if (isActive) 3.4.dp else 2.4.dp).toPx() + (amplitude * 1.8.dp.toPx())
                drawRoundRect(
                    brush = makeRotatedSweepBrush(0.98f),
                    topLeft = Offset(coreStroke / 2f, coreStroke / 2f),
                    size = Size(
                        width = (size.width - coreStroke).coerceAtLeast(0f),
                        height = (size.height - coreStroke).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = coreStroke)
                )
            }
        }
    }
}
