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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AssistantStatus
import com.example.model.AvatarMode
import com.example.model.CharacterStyle
import com.example.model.LumiEmotion
import com.example.ui.theme.LumiBlue
import com.example.ui.theme.LumiCyan
import com.example.ui.theme.LumiLavender
import com.example.ui.theme.LumiPink
import com.example.ui.theme.LumiPurple
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Replaceable avatar rendering contract so a full 3D Filament/SceneView glTF engine
 * can be swapped in seamlessly without modifying screens.
 */
interface LumiAvatarRenderer {
    @Composable
    fun RenderAvatar(
        avatarMode: AvatarMode,
        characterStyle: CharacterStyle,
        emotion: LumiEmotion,
        status: AssistantStatus,
        speakingAmplitude: Float,
        listeningAmplitude: Float,
        size: Dp,
        modifier: Modifier
    )
}

object DefaultLumiAvatarRenderer : LumiAvatarRenderer {
    @Composable
    override fun RenderAvatar(
        avatarMode: AvatarMode,
        characterStyle: CharacterStyle,
        emotion: LumiEmotion,
        status: AssistantStatus,
        speakingAmplitude: Float,
        listeningAmplitude: Float,
        size: Dp,
        modifier: Modifier
    ) {
        Box(
            modifier = modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            when (avatarMode) {
                AvatarMode.ANIME_3D -> Lumi25DAnimeCharacter(
                    characterStyle = characterStyle,
                    emotion = emotion,
                    status = status,
                    speakingAmplitude = speakingAmplitude,
                    listeningAmplitude = listeningAmplitude,
                    modifier = Modifier.fillMaxSize()
                )
                AvatarMode.ANIMATED_ORB -> LumiAnimatedOrb(
                    emotion = emotion,
                    status = status,
                    speakingAmplitude = speakingAmplitude,
                    listeningAmplitude = listeningAmplitude,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun Lumi25DAnimeCharacter(
    characterStyle: CharacterStyle,
    emotion: LumiEmotion,
    status: AssistantStatus,
    speakingAmplitude: Float,
    listeningAmplitude: Float,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "lumi3dCharacter")
    val breathPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breathPhase"
    )
    val haloAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "haloAngle"
    )

    // Natural periodic blinking on the open eye
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(2600L, 4800L))
            isBlinking = true
            delay(130L)
            isBlinking = false
        }
    }

    val blinkFraction by animateFloatAsState(
        targetValue = if (isBlinking || status == AssistantStatus.SILENT) 1f else 0f,
        animationSpec = tween(durationMillis = 85),
        label = "blink"
    )

    val smoothSpeak by animateFloatAsState(
        targetValue = if (status == AssistantStatus.SPEAKING) speakingAmplitude.coerceIn(0.12f, 1f) else 0f,
        animationSpec = tween(durationMillis = 55),
        label = "mouthSpeak"
    )

    val smoothListen by animateFloatAsState(
        targetValue = if (status == AssistantStatus.LISTENING) listeningAmplitude.coerceIn(0.15f, 1f) else 0f,
        animationSpec = tween(durationMillis = 100),
        label = "listenAmp"
    )

    val accentGlow = when (status) {
        AssistantStatus.SPEAKING -> LumiCyan
        AssistantStatus.LISTENING -> LumiPink
        AssistantStatus.THINKING -> LumiPurple
        AssistantStatus.SILENT -> Color(0xFF94A3B8)
        else -> when (emotion) {
            LumiEmotion.DRAMATICALLY_ANGRY -> RoseGlow
            LumiEmotion.CALM -> LumiCyan
            else -> LumiPink
        }
    }

    val floatY = sin(breathPhase) * 6f - smoothSpeak * 4f
    val headTiltZ = when (emotion) {
        LumiEmotion.PLAYFUL -> 2.8f + sin(breathPhase) * 1.4f
        LumiEmotion.EXCITED -> sin(breathPhase * 2f) * 2.6f
        LumiEmotion.CARING -> -2.2f + sin(breathPhase) * 0.8f
        else -> sin(breathPhase) * 1.4f + smoothSpeak * sin(breathPhase * 3f) * 1.2f
    }
    val turnY = cos(breathPhase * 0.5f) * 3.5f

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Outer reactive glowing holographic ring & visualizer arcs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = minOf(size.width, size.height) * 0.47f
            val pulseScale = 1f + smoothSpeak * 0.08f + smoothListen * 0.08f + sin(breathPhase) * 0.015f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentGlow.copy(alpha = 0.34f + smoothSpeak * 0.25f + smoothListen * 0.22f),
                        LumiPurple.copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.16f * pulseScale
                ),
                radius = r * 1.16f * pulseScale,
                center = Offset(cx, cy)
            )

            // Rotating multi-color neon ring
            rotate(degrees = haloAngle, pivot = Offset(cx, cy)) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFFF0099).copy(alpha = 0.85f),
                            Color(0xFF7C00FF).copy(alpha = 0.85f),
                            Color(0xFF00F0FF).copy(alpha = 0.90f),
                            Color(0xFFFF0099).copy(alpha = 0.85f)
                        ),
                        center = Offset(cx, cy)
                    ),
                    radius = r * 0.96f,
                    center = Offset(cx, cy),
                    style = Stroke(width = (3.2f + smoothSpeak * 3.5f + smoothListen * 2.5f).dp.toPx())
                )
            }

            // Outer audio wave equalizer bars when speaking or listening
            val activeLevel = maxOf(smoothSpeak, smoothListen)
            if (activeLevel > 0.05f) {
                val barCount = 28
                for (i in 0 until barCount) {
                    val theta = (2.0 * PI * i) / barCount + haloAngle * 0.015
                    val barLen = (4.dp.toPx() + activeLevel * (10 + (i % 3) * 5).dp.toPx() * abs(sin(breathPhase * 2f + i)))
                    val innerR = r * 0.98f
                    val outerR = innerR + barLen
                    val sx = cx + (innerR * cos(theta)).toFloat()
                    val sy = cy + (innerR * sin(theta)).toFloat()
                    val ex = cx + (outerR * cos(theta)).toFloat()
                    val ey = cy + (outerR * sin(theta)).toFloat()
                    val barColor = if (status == AssistantStatus.SPEAKING) LumiCyan else LumiPink
                    drawLine(
                        color = barColor.copy(alpha = 0.78f),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Animated 3D Girl Portrait with gentle floating, 3D tilt, eye blink & speech lip-sync
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp)
                .shadow(16.dp, CircleShape, ambientColor = LumiPurple, spotColor = accentGlow)
                .clip(CircleShape)
                .background(Color(0xFF0D0628))
                .graphicsLayer {
                    translationY = floatY
                    rotationZ = headTiltZ
                    rotationY = turnY
                    val baseZoom = if (characterStyle.isMale) 1.0f else 1.14f
                    val pulse = 1f + sin(breathPhase) * 0.018f + smoothSpeak * 0.028f
                    scaleX = baseZoom * pulse
                    scaleY = baseZoom * pulse
                    cameraDistance = 12f * density
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_lumi_girl_avatar),
                contentDescription = "LUMI AI Animated 3D Girl",
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )

            // Live facial overlay aligned to portrait normalized coordinates (square crop 720x720 scaled slightly by parent)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Natural eye-blink eyelid over open left-side eye (~0.435, ~0.272)
                if (blinkFraction > 0.05f) {
                    val ex = w * 0.435f
                    val ey = h * 0.272f
                    val ew = w * 0.075f
                    val lidPath = Path().apply {
                        moveTo(ex - ew, ey)
                        quadraticTo(ex, ey + ew * 0.35f * blinkFraction, ex + ew, ey)
                    }
                    drawPath(
                        path = lidPath,
                        color = Color(0xFF1F122B).copy(alpha = 0.85f * blinkFraction),
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Live lip-sync mouth aperture animation synced directly to speech amplitude
                if (smoothSpeak > 0.06f) {
                    val mx = w * 0.448f
                    val my = h * 0.376f
                    val mw = w * 0.064f
                    val mh = h * (0.012f + smoothSpeak * 0.030f)

                    // Warm soft cheek/chin voice radiance
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LumiPink.copy(alpha = 0.20f * smoothSpeak),
                                Color.Transparent
                            ),
                            center = Offset(mx, my),
                            radius = w * 0.08f
                        ),
                        radius = w * 0.08f,
                        center = Offset(mx, my)
                    )

                    // Expressive animated inner mouth modulation
                    drawOval(
                        color = Color(0xFF6B0F36).copy(alpha = (0.76f * smoothSpeak).coerceIn(0f, 0.85f)),
                        topLeft = Offset(mx - mw * 0.5f, my - mh * 0.45f),
                        size = Size(mw, mh)
                    )
                    drawOval(
                        color = Color(0xFFFF7597).copy(alpha = (0.70f * smoothSpeak).coerceIn(0f, 0.78f)),
                        topLeft = Offset(mx - mw * 0.30f, my + mh * 0.05f),
                        size = Size(mw * 0.60f, mh * 0.38f)
                    )
                }

                // Subtle holographic crown/cat-ear sparkle when excited or speaking
                if (emotion == LumiEmotion.EXCITED || smoothSpeak > 0.45f) {
                    val spR = w * (0.024f + smoothSpeak * 0.014f)
                    drawSparkle(Offset(w * 0.72f, h * 0.22f), spR, Color(0xFF00F0FF).copy(alpha = 0.85f))
                    drawSparkle(Offset(w * 0.28f, h * 0.19f), spR * 0.8f, Color(0xFFFF4DCE).copy(alpha = 0.80f))
                }
            }
        }
    }
}

private val RoseGlow = Color(0xFFFF2E7A)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

@Composable
fun LumiAnimatedOrb(
    emotion: LumiEmotion,
    status: AssistantStatus,
    speakingAmplitude: Float,
    listeningAmplitude: Float,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "lumiOrb")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbSpin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbPulse"
    )

    val reactiveScale = 1f + (speakingAmplitude * 0.16f) + (listeningAmplitude * 0.12f)
    val primaryTint = when (status) {
        AssistantStatus.SILENT -> Color(0xFF94A3B8)
        AssistantStatus.THINKING -> LumiCyan
        AssistantStatus.LISTENING -> LumiPink
        else -> when (emotion) {
            LumiEmotion.DRAMATICALLY_ANGRY -> Color(0xFFF43F5E)
            LumiEmotion.CALM -> LumiCyan
            else -> LumiPink
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseR = minOf(size.width, size.height) * 0.42f

        drawCircle(
            color = Color(0xFFE9E2F8),
            radius = baseR * 1.06f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5.dp.toPx())
        )

        scale(scale = pulse * reactiveScale, pivot = Offset(cx, cy)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryTint.copy(alpha = 0.55f),
                        LumiLavender.copy(alpha = 0.30f),
                        LumiCyan.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = baseR * 0.96f
                ),
                radius = baseR * 0.96f,
                center = Offset(cx, cy)
            )

            rotate(degrees = spin * 0.4f, pivot = Offset(cx, cy)) {
                val rings = listOf(0.22f, 0.44f, 0.66f)
                rings.forEachIndexed { ringIndex, factor ->
                    val count = 6 + ringIndex * 4
                    for (i in 0 until count) {
                        val theta = (2.0 * PI * i) / count
                        val dx = cx + (baseR * factor * cos(theta)).toFloat()
                        val dy = cy + (baseR * factor * sin(theta)).toFloat()
                        val dotColor = if ((i + ringIndex) % 2 == 0) LumiCyan else LumiPink
                        drawCircle(
                            color = dotColor.copy(alpha = 0.85f),
                            radius = (2.2f + speakingAmplitude * 2.2f).dp.toPx(),
                            center = Offset(dx, dy)
                        )
                    }
                }
                drawCircle(
                    color = Color.White,
                    radius = (4.5f + speakingAmplitude * 3.5f).dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }
    }
}
