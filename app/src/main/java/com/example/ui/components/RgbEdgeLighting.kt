package com.example.ui.components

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.model.RgbLightingMode
import com.example.ui.theme.LumiBlue
import com.example.ui.theme.LumiCyan
import com.example.ui.theme.LumiLavender
import com.example.ui.theme.LumiPink
import com.example.ui.theme.LumiPurple

@Composable
fun RgbEdgeLightingOverlay(
    isActive: Boolean,
    amplitude: Float,
    mode: RgbLightingMode,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val activeAlpha by animateFloatAsState(
        targetValue = if (isActive && mode != RgbLightingMode.OFF) (0.55f + amplitude * 0.45f).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "rgbAlpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "rgbEdge")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rgbSweepAngle"
    )

    val colors = when (mode) {
        RgbLightingMode.PURPLE -> listOf(LumiPurple, LumiLavender, Color(0xFFC084FC), LumiPurple)
        RgbLightingMode.PINK -> listOf(LumiPink, Color(0xFFF472B6), LumiLavender, LumiPink)
        RgbLightingMode.BLUE -> listOf(LumiBlue, Color(0xFF60A5FA), LumiCyan, LumiBlue)
        RgbLightingMode.CYAN -> listOf(LumiCyan, Color(0xFF67E8F9), LumiBlue, LumiCyan)
        RgbLightingMode.RAINBOW -> listOf(LumiPurple, LumiPink, LumiCyan, LumiBlue, LumiLavender, LumiPurple)
        RgbLightingMode.OFF -> listOf(Color.Transparent, Color.Transparent)
    }

    Box(modifier = modifier.fillMaxSize()) {
        content()
        if (activeAlpha > 0.01f && mode != RgbLightingMode.OFF) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val outerStroke = (6.dp.toPx() + amplitude * 10.dp.toPx())
                val innerStroke = (2.5.dp.toPx() + amplitude * 3.dp.toPx())
                val corner = 28.dp.toPx()

                rotate(degrees = angle, pivot = center) {
                    val brush = Brush.sweepGradient(
                        colors = colors.map { it.copy(alpha = activeAlpha * 0.42f) },
                        center = center
                    )
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(outerStroke / 2f, outerStroke / 2f),
                        size = size.copy(
                            width = (size.width - outerStroke).coerceAtLeast(0f),
                            height = (size.height - outerStroke).coerceAtLeast(0f)
                        ),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = outerStroke)
                    )
                }

                val crispBrush = Brush.linearGradient(
                    colors = colors.map { it.copy(alpha = activeAlpha * 0.9f) },
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
                drawRoundRect(
                    brush = crispBrush,
                    topLeft = Offset(innerStroke / 2f, innerStroke / 2f),
                    size = size.copy(
                        width = (size.width - innerStroke).coerceAtLeast(0f),
                        height = (size.height - innerStroke).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = innerStroke)
                )
            }
        }
    }
}
