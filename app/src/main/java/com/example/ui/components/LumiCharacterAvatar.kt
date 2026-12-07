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
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
    val infinite = rememberInfiniteTransition(label = "lumiCharacter")
    val breathPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breath"
    )
    val haloAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo"
    )

    // Natural randomized blinking
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(2400L, 4800L))
            isBlinking = true
            delay(130L)
            isBlinking = false
        }
    }

    // Natural subtle gaze drift
    var gazeX by remember { mutableFloatStateOf(0f) }
    var gazeY by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(status, emotion) {
        while (true) {
            when (status) {
                AssistantStatus.THINKING -> {
                    gazeX = 0.25f
                    gazeY = -0.22f
                }
                AssistantStatus.LISTENING -> {
                    gazeX = 0f
                    gazeY = -0.05f
                }
                else -> {
                    gazeX = (Random.nextFloat() - 0.5f) * 0.24f
                    gazeY = (Random.nextFloat() - 0.5f) * 0.14f
                }
            }
            delay(Random.nextLong(1600L, 3200L))
        }
    }

    val eyeOpenRatio by animateFloatAsState(
        targetValue = when {
            isBlinking -> 0.06f
            status == AssistantStatus.SILENT -> 0.18f
            emotion == LumiEmotion.HAPPY -> 0.85f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 90),
        label = "eyeOpen"
    )

    val smoothMouth by animateFloatAsState(
        targetValue = if (status == AssistantStatus.SPEAKING) speakingAmplitude.coerceIn(0.08f, 1f) else 0f,
        animationSpec = tween(durationMillis = 65),
        label = "mouthOpen"
    )

    val smoothListen by animateFloatAsState(
        targetValue = if (status == AssistantStatus.LISTENING) listeningAmplitude.coerceIn(0.1f, 1f) else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "listenAmp"
    )

    val smoothGazeX by animateFloatAsState(targetValue = gazeX, animationSpec = tween(450), label = "gazeX")
    val smoothGazeY by animateFloatAsState(targetValue = gazeY, animationSpec = tween(450), label = "gazeY")

    // Palette per CharacterStyle
    val hairPrimary: Color
    val hairShadow: Color
    val hairHighlight: Color
    val eyeIrisTop: Color
    val eyeIrisBottom: Color
    val outfitPrimary: Color
    val accentGlow: Color

    when (characterStyle) {
        CharacterStyle.CUTE_ANIME_GIRL -> {
            hairPrimary = Color(0xFFB79CED)
            hairShadow = Color(0xFF7E5BEF)
            hairHighlight = Color(0xFFFCE7F3)
            eyeIrisTop = Color(0xFF7C3AED)
            eyeIrisBottom = Color(0xFFEC4899)
            outfitPrimary = Color(0xFF9F7AEA)
            accentGlow = LumiPink
        }
        CharacterStyle.ELEGANT_ANIME_GIRL -> {
            hairPrimary = Color(0xFF4C3575)
            hairShadow = Color(0xFF2D1B4E)
            hairHighlight = Color(0xFFD8B4FE)
            eyeIrisTop = Color(0xFF4F46E5)
            eyeIrisBottom = Color(0xFF06B6D4)
            outfitPrimary = Color(0xFF6D28D9)
            accentGlow = LumiLavender
        }
        CharacterStyle.FUTURISTIC_ANIME_GIRL -> {
            hairPrimary = Color(0xFFE0E7FF)
            hairShadow = Color(0xFF94A3B8)
            hairHighlight = Color(0xFF67E8F9)
            eyeIrisTop = Color(0xFF06B6D4)
            eyeIrisBottom = Color(0xFF8B5CF6)
            outfitPrimary = Color(0xFF312E81)
            accentGlow = LumiCyan
        }
        CharacterStyle.CUTE_ANIME_BOY -> {
            hairPrimary = Color(0xFF8B7EC8)
            hairShadow = Color(0xFF5B4B9E)
            hairHighlight = Color(0xFFDDD6FE)
            eyeIrisTop = Color(0xFF2563EB)
            eyeIrisBottom = Color(0xFF22D3EE)
            outfitPrimary = Color(0xFF4338CA)
            accentGlow = LumiBlue
        }
        CharacterStyle.ELEGANT_ANIME_BOY -> {
            hairPrimary = Color(0xFF2E234E)
            hairShadow = Color(0xFF17112B)
            hairHighlight = Color(0xFFA78BFA)
            eyeIrisTop = Color(0xFF7C3AED)
            eyeIrisBottom = Color(0xFF22D3EE)
            outfitPrimary = Color(0xFF1E1B4B)
            accentGlow = LumiCyan
        }
    }

    val bobY = sin(breathPhase) * 3.5f + if (emotion == LumiEmotion.EXCITED) sin(breathPhase * 2f) * 3f else 0f
    val headTiltDeg = when (emotion) {
        LumiEmotion.PLAYFUL -> 4.5f + sin(breathPhase) * 1.5f
        LumiEmotion.CARING -> -3.5f
        LumiEmotion.CONCERNED -> -4f
        LumiEmotion.EXCITED -> sin(breathPhase * 2f) * 2.5f
        else -> sin(breathPhase) * 1.4f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.45f

        // 1. Outer ambient holographic ring
        val ringPulse = 1f + smoothMouth * 0.08f + smoothListen * 0.08f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentGlow.copy(alpha = 0.24f + smoothListen * 0.18f),
                    LumiLavender.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r * 1.18f * ringPulse
            ),
            radius = r * 1.18f * ringPulse,
            center = Offset(cx, cy)
        )

        rotate(degrees = haloAngle, pivot = Offset(cx, cy)) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        LumiPink.copy(alpha = 0.55f),
                        LumiCyan.copy(alpha = 0.55f),
                        LumiPurple.copy(alpha = 0.55f),
                        LumiPink.copy(alpha = 0.55f)
                    ),
                    center = Offset(cx, cy)
                ),
                radius = r * 0.98f,
                center = Offset(cx, cy),
                style = Stroke(width = (2.5f + smoothMouth * 3f).dp.toPx())
            )
        }

        // Clean circular portrait backdrop
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFF5F0FF),
                    Color(0xFFFCE7F3).copy(alpha = 0.7f)
                )
            ),
            radius = r * 0.93f,
            center = Offset(cx, cy)
        )

        // Character Group with breathing + head tilt
        rotate(degrees = headTiltDeg, pivot = Offset(cx, cy + r * 0.15f)) {
            val headCenterY = cy - r * 0.04f + bobY
            val headRadiusX = r * 0.43f
            val headRadiusY = r * 0.46f

            // Back hair layer (long / twin-tails for female styles, short layered for male styles)
            if (!characterStyle.isMale) {
                // Twin-tails or flowing hair behind shoulders
                if (characterStyle == CharacterStyle.CUTE_ANIME_GIRL) {
                    // Left & right cute twin-tails
                    val sway = sin(breathPhase) * r * 0.04f
                    drawOval(
                        brush = Brush.verticalGradient(listOf(hairPrimary, hairShadow)),
                        topLeft = Offset(cx - headRadiusX * 1.48f + sway, headCenterY - r * 0.12f),
                        size = Size(r * 0.34f, r * 0.88f)
                    )
                    drawOval(
                        brush = Brush.verticalGradient(listOf(hairPrimary, hairShadow)),
                        topLeft = Offset(cx + headRadiusX * 1.14f - sway, headCenterY - r * 0.12f),
                        size = Size(r * 0.34f, r * 0.88f)
                    )
                } else {
                    val backHairPath = Path().apply {
                        moveTo(cx - headRadiusX * 1.15f, headCenterY - r * 0.15f)
                        quadraticTo(cx - headRadiusX * 1.32f, headCenterY + r * 0.55f, cx - headRadiusX * 0.85f, headCenterY + r * 0.92f)
                        lineTo(cx + headRadiusX * 0.85f, headCenterY + r * 0.92f)
                        quadraticTo(cx + headRadiusX * 1.32f, headCenterY + r * 0.55f, cx + headRadiusX * 1.15f, headCenterY - r * 0.15f)
                        close()
                    }
                    drawPath(
                        path = backHairPath,
                        brush = Brush.verticalGradient(listOf(hairPrimary, hairShadow))
                    )
                }
            } else {
                // Male back hair silhouette
                drawCircle(
                    brush = Brush.verticalGradient(listOf(hairPrimary, hairShadow)),
                    radius = headRadiusX * 1.12f,
                    center = Offset(cx, headCenterY - r * 0.08f)
                )
            }

            // Shoulders & stylized collar
            val shoulderTop = headCenterY + headRadiusY * 0.88f
            val bodyPath = Path().apply {
                moveTo(cx - r * 0.56f, cy + r * 0.88f)
                quadraticTo(cx - r * 0.45f, shoulderTop, cx - r * 0.14f, shoulderTop - r * 0.04f)
                lineTo(cx + r * 0.14f, shoulderTop - r * 0.04f)
                quadraticTo(cx + r * 0.45f, shoulderTop, cx + r * 0.56f, cy + r * 0.88f)
                close()
            }
            drawPath(
                path = bodyPath,
                brush = Brush.verticalGradient(listOf(outfitPrimary, outfitPrimary.copy(alpha = 0.85f)))
            )

            // White crisp anime collar + glowing ribbon/tie
            val collarPath = Path().apply {
                moveTo(cx - r * 0.16f, shoulderTop - r * 0.02f)
                lineTo(cx, shoulderTop + r * 0.20f)
                lineTo(cx + r * 0.16f, shoulderTop - r * 0.02f)
                close()
            }
            drawPath(collarPath, color = Color.White)
            drawCircle(
                color = accentGlow,
                radius = r * 0.045f,
                center = Offset(cx, shoulderTop + r * 0.18f)
            )

            // Neck with soft shadow
            drawRoundRect(
                color = Color(0xFFFFE6D9),
                topLeft = Offset(cx - r * 0.10f, headCenterY + headRadiusY * 0.68f),
                size = Size(r * 0.20f, r * 0.26f),
                cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
            )
            drawOval(
                color = Color(0xFFF3C6B6).copy(alpha = 0.65f),
                topLeft = Offset(cx - r * 0.09f, headCenterY + headRadiusY * 0.72f),
                size = Size(r * 0.18f, r * 0.10f)
            )

            // Ears (cute subtle ears)
            drawOval(
                color = Color(0xFFFFE2D4),
                topLeft = Offset(cx - headRadiusX * 1.06f, headCenterY + r * 0.02f),
                size = Size(r * 0.11f, r * 0.18f)
            )
            drawOval(
                color = Color(0xFFFFE2D4),
                topLeft = Offset(cx + headRadiusX * 0.95f, headCenterY + r * 0.02f),
                size = Size(r * 0.11f, r * 0.18f)
            )

            // Face base (soft 2.5D porcelain skin gradient + gentle jawline taper)
            val facePath = Path().apply {
                moveTo(cx - headRadiusX, headCenterY - headRadiusY * 0.15f)
                cubicTo(
                    cx - headRadiusX, headCenterY - headRadiusY * 0.98f,
                    cx + headRadiusX, headCenterY - headRadiusY * 0.98f,
                    cx + headRadiusX, headCenterY - headRadiusY * 0.15f
                )
                cubicTo(
                    cx + headRadiusX, headCenterY + headRadiusY * 0.56f,
                    cx + headRadiusX * 0.42f, headCenterY + headRadiusY * 0.96f,
                    cx, headCenterY + headRadiusY * 0.98f
                )
                cubicTo(
                    cx - headRadiusX * 0.42f, headCenterY + headRadiusY * 0.96f,
                    cx - headRadiusX, headCenterY + headRadiusY * 0.56f,
                    cx - headRadiusX, headCenterY - headRadiusY * 0.15f
                )
                close()
            }
            drawPath(
                path = facePath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF5F0), Color(0xFFFFE4D6)),
                    center = Offset(cx, headCenterY),
                    radius = headRadiusY * 1.1f
                )
            )

            // Rosy anime cheek blush (stronger when Happy/Excited/Playful/Angry)
            val blushAlpha = when (emotion) {
                LumiEmotion.HAPPY, LumiEmotion.EXCITED, LumiEmotion.PLAYFUL -> 0.48f
                LumiEmotion.DRAMATICALLY_ANGRY -> 0.56f
                else -> 0.28f
            }
            val eyeY = headCenterY + r * 0.05f
            val eyeOffsetX = headRadiusX * 0.46f
            drawOval(
                color = Color(0xFFFF7EB3).copy(alpha = blushAlpha),
                topLeft = Offset(cx - eyeOffsetX - r * 0.11f, eyeY + r * 0.14f),
                size = Size(r * 0.18f, r * 0.08f)
            )
            drawOval(
                color = Color(0xFFFF7EB3).copy(alpha = blushAlpha),
                topLeft = Offset(cx + eyeOffsetX - r * 0.07f, eyeY + r * 0.14f),
                size = Size(r * 0.18f, r * 0.08f)
            )

            // Anime Eyes (Left & Right)
            drawAnimeEye(
                center = Offset(cx - eyeOffsetX, eyeY),
                eyeW = r * 0.22f,
                eyeH = r * 0.24f * eyeOpenRatio,
                gazeX = smoothGazeX,
                gazeY = smoothGazeY,
                irisTop = eyeIrisTop,
                irisBottom = eyeIrisBottom,
                emotion = emotion,
                isMale = characterStyle.isMale
            )
            drawAnimeEye(
                center = Offset(cx + eyeOffsetX, eyeY),
                eyeW = r * 0.22f,
                eyeH = r * 0.24f * eyeOpenRatio,
                gazeX = smoothGazeX,
                gazeY = smoothGazeY,
                irisTop = eyeIrisTop,
                irisBottom = eyeIrisBottom,
                emotion = emotion,
                isMale = characterStyle.isMale
            )

            // Expressive Eyebrows
            drawEyebrows(
                cx = cx,
                eyeY = eyeY,
                eyeOffsetX = eyeOffsetX,
                r = r,
                browColor = hairShadow,
                emotion = emotion
            )

            // Delicate anime nose dot/shadow
            drawLine(
                color = Color(0xFFE5AE9A),
                start = Offset(cx - r * 0.01f, eyeY + r * 0.17f),
                end = Offset(cx + r * 0.015f, eyeY + r * 0.20f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Audio-driven Lip-Sync Mouth
            drawAnimeMouth(
                center = Offset(cx, eyeY + r * 0.30f),
                r = r,
                openness = smoothMouth,
                emotion = emotion
            )

            // Top Hair Crown & Stylized Bangs
            drawAnimeBangs(
                cx = cx,
                headCenterY = headCenterY,
                headRadiusX = headRadiusX,
                headRadiusY = headRadiusY,
                r = r,
                hairPrimary = hairPrimary,
                hairShadow = hairShadow,
                hairHighlight = hairHighlight,
                characterStyle = characterStyle,
                accentGlow = accentGlow
            )

            // Emotion overlays (sparkles for Excited/Motivational, playful anger mark for Dramatically Angry)
            when (emotion) {
                LumiEmotion.EXCITED, LumiEmotion.MOTIVATIONAL -> {
                    drawSparkle(Offset(cx + headRadiusX * 0.92f, headCenterY - headRadiusY * 0.65f), r * 0.09f, LumiPink)
                    drawSparkle(Offset(cx - headRadiusX * 0.92f, headCenterY - headRadiusY * 0.45f), r * 0.07f, LumiCyan)
                }
                LumiEmotion.DRAMATICALLY_ANGRY -> {
                    val markCenter = Offset(cx + headRadiusX * 0.72f, headCenterY - headRadiusY * 0.56f)
                    val s = r * 0.06f
                    drawLine(LumiPink, Offset(markCenter.x - s, markCenter.y - s * 0.3f), Offset(markCenter.x - s * 0.2f, markCenter.y - s * 0.3f), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(LumiPink, Offset(markCenter.x + s * 0.2f, markCenter.y + s * 0.3f), Offset(markCenter.x + s, markCenter.y + s * 0.3f), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                }
                LumiEmotion.CARING -> {
                    drawCircle(LumiPink.copy(alpha = 0.7f), radius = r * 0.04f, center = Offset(cx - headRadiusX * 0.9f, headCenterY - headRadiusY * 0.4f))
                    drawCircle(LumiPink.copy(alpha = 0.7f), radius = r * 0.03f, center = Offset(cx + headRadiusX * 0.9f, headCenterY - headRadiusY * 0.55f))
                }
                else -> Unit
            }
        }
    }
}

private fun DrawScope.drawAnimeEye(
    center: Offset,
    eyeW: Float,
    eyeH: Float,
    gazeX: Float,
    gazeY: Float,
    irisTop: Color,
    irisBottom: Color,
    emotion: LumiEmotion,
    isMale: Boolean
) {
    if (eyeH < eyeW * 0.22f) {
        // Closed / happy curved eye
        val arcPath = Path().apply {
            moveTo(center.x - eyeW * 0.5f, center.y)
            quadraticTo(center.x, center.y - eyeW * 0.26f, center.x + eyeW * 0.5f, center.y)
        }
        drawPath(arcPath, color = Color(0xFF2D1E40), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        return
    }

    // Sclera (soft warm white)
    drawOval(
        color = Color.White,
        topLeft = Offset(center.x - eyeW * 0.5f, center.y - eyeH * 0.5f),
        size = Size(eyeW, eyeH)
    )

    // Iris with gaze offset
    val irisW = eyeW * (if (isMale) 0.58f else 0.66f)
    val irisH = eyeH * 0.80f
    val ix = center.x + gazeX * eyeW * 0.18f
    val iy = center.y + gazeY * eyeH * 0.16f

    drawOval(
        brush = Brush.verticalGradient(listOf(irisTop, irisBottom)),
        topLeft = Offset(ix - irisW * 0.5f, iy - irisH * 0.5f),
        size = Size(irisW, irisH)
    )

    // Deep pupil
    drawOval(
        color = Color(0xFF1A1033),
        topLeft = Offset(ix - irisW * 0.24f, iy - irisH * 0.26f),
        size = Size(irisW * 0.48f, irisH * 0.52f)
    )

    // Glossy anime catchlights
    drawCircle(
        color = Color.White,
        radius = irisW * 0.22f,
        center = Offset(ix - irisW * 0.20f, iy - irisH * 0.22f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = irisW * 0.10f,
        center = Offset(ix + irisW * 0.20f, iy + irisH * 0.22f)
    )

    // Starlight highlight for Excited / Motivational
    if (emotion == LumiEmotion.EXCITED || emotion == LumiEmotion.MOTIVATIONAL) {
        drawSparkle(Offset(ix, iy + irisH * 0.12f), irisW * 0.18f, Color(0xFFFFF1F2))
    }

    // Upper thick lash line
    val lashPath = Path().apply {
        moveTo(center.x - eyeW * 0.56f, center.y - eyeH * 0.12f)
        quadraticTo(center.x, center.y - eyeH * 0.64f, center.x + eyeW * 0.56f, center.y - eyeH * 0.12f)
    }
    drawPath(
        path = lashPath,
        color = Color(0xFF231942),
        style = Stroke(width = (if (isMale) 3.dp else 4.dp).toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawEyebrows(
    cx: Float,
    eyeY: Float,
    eyeOffsetX: Float,
    r: Float,
    browColor: Color,
    emotion: LumiEmotion
) {
    val browY = eyeY - r * 0.17f
    val halfW = r * 0.09f
    val innerDeltaY = when (emotion) {
        LumiEmotion.DRAMATICALLY_ANGRY, LumiEmotion.SERIOUS -> r * 0.04f
        LumiEmotion.CONCERNED, LumiEmotion.APOLOGETIC -> -r * 0.035f
        LumiEmotion.EXCITED, LumiEmotion.HAPPY -> -r * 0.02f
        else -> 0f
    }
    val outerDeltaY = when (emotion) {
        LumiEmotion.DRAMATICALLY_ANGRY -> -r * 0.035f
        LumiEmotion.CONCERNED, LumiEmotion.APOLOGETIC -> r * 0.03f
        else -> 0f
    }

    // Left brow
    drawLine(
        color = browColor,
        start = Offset(cx - eyeOffsetX - halfW, browY + outerDeltaY),
        end = Offset(cx - eyeOffsetX + halfW, browY + innerDeltaY),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Right brow
    drawLine(
        color = browColor,
        start = Offset(cx + eyeOffsetX - halfW, browY + innerDeltaY),
        end = Offset(cx + eyeOffsetX + halfW, browY + outerDeltaY),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawAnimeMouth(
    center: Offset,
    r: Float,
    openness: Float,
    emotion: LumiEmotion
) {
    val mouthW = r * 0.14f
    if (openness > 0.05f) {
        val openH = r * (0.04f + openness * 0.12f)
        drawOval(
            color = Color(0xFFB91C5C),
            topLeft = Offset(center.x - mouthW * 0.55f, center.y - openH * 0.35f),
            size = Size(mouthW * 1.1f, openH)
        )
        // Tongue highlight
        drawOval(
            color = Color(0xFFF472B6),
            topLeft = Offset(center.x - mouthW * 0.32f, center.y + openH * 0.12f),
            size = Size(mouthW * 0.64f, openH * 0.48f)
        )
        // Upper lip line
        drawLine(
            color = Color(0xFF831843),
            start = Offset(center.x - mouthW * 0.55f, center.y - openH * 0.15f),
            end = Offset(center.x + mouthW * 0.55f, center.y - openH * 0.15f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    } else {
        val path = Path().apply {
            when (emotion) {
                LumiEmotion.HAPPY, LumiEmotion.EXCITED, LumiEmotion.PLAYFUL, LumiEmotion.CARING, LumiEmotion.MOTIVATIONAL -> {
                    moveTo(center.x - mouthW * 0.55f, center.y - r * 0.01f)
                    quadraticTo(center.x, center.y + r * 0.06f, center.x + mouthW * 0.55f, center.y - r * 0.01f)
                }
                LumiEmotion.CONCERNED, LumiEmotion.APOLOGETIC, LumiEmotion.DRAMATICALLY_ANGRY -> {
                    moveTo(center.x - mouthW * 0.45f, center.y + r * 0.02f)
                    quadraticTo(center.x, center.y - r * 0.03f, center.x + mouthW * 0.45f, center.y + r * 0.02f)
                }
                else -> {
                    moveTo(center.x - mouthW * 0.42f, center.y)
                    quadraticTo(center.x, center.y + r * 0.02f, center.x + mouthW * 0.42f, center.y)
                }
            }
        }
        drawPath(
            path = path,
            color = Color(0xFF9D174D),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawAnimeBangs(
    cx: Float,
    headCenterY: Float,
    headRadiusX: Float,
    headRadiusY: Float,
    r: Float,
    hairPrimary: Color,
    hairShadow: Color,
    hairHighlight: Color,
    characterStyle: CharacterStyle,
    accentGlow: Color
) {
    val crownTop = headCenterY - headRadiusY * 1.12f
    val bangsPath = Path().apply {
        moveTo(cx - headRadiusX * 1.08f, headCenterY - r * 0.02f)
        cubicTo(
            cx - headRadiusX * 1.12f, crownTop,
            cx + headRadiusX * 1.12f, crownTop,
            cx + headRadiusX * 1.08f, headCenterY - r * 0.02f
        )
        // Side locks
        lineTo(cx + headRadiusX * 0.92f, headCenterY + r * 0.30f)
        lineTo(cx + headRadiusX * 0.72f, headCenterY - r * 0.08f)
        // Right bang strand
        lineTo(cx + headRadiusX * 0.36f, headCenterY - r * 0.04f)
        // Center forelock
        lineTo(cx + headRadiusX * 0.14f, headCenterY - r * 0.24f)
        lineTo(cx, headCenterY - r * 0.02f)
        lineTo(cx - headRadiusX * 0.16f, headCenterY - r * 0.24f)
        // Left bang strand
        lineTo(cx - headRadiusX * 0.38f, headCenterY - r * 0.04f)
        lineTo(cx - headRadiusX * 0.72f, headCenterY - r * 0.08f)
        lineTo(cx - headRadiusX * 0.92f, headCenterY + r * 0.30f)
        close()
    }
    drawPath(
        path = bangsPath,
        brush = Brush.verticalGradient(listOf(hairPrimary, hairShadow))
    )

    // Anime glossy hair halo highlight
    val highlightArc = Path().apply {
        moveTo(cx - headRadiusX * 0.55f, headCenterY - headRadiusY * 0.58f)
        quadraticTo(cx, headCenterY - headRadiusY * 0.70f, cx + headRadiusX * 0.55f, headCenterY - headRadiusY * 0.58f)
    }
    drawPath(
        path = highlightArc,
        color = hairHighlight.copy(alpha = 0.55f),
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
    )

    // Futuristic accessory / cute hairpin
    if (characterStyle == CharacterStyle.FUTURISTIC_ANIME_GIRL) {
        drawRoundRect(
            color = accentGlow,
            topLeft = Offset(cx + headRadiusX * 0.55f, headCenterY - headRadiusY * 0.42f),
            size = Size(r * 0.16f, r * 0.05f),
            cornerRadius = CornerRadius(8f, 8f)
        )
    } else if (!characterStyle.isMale) {
        drawCircle(
            color = accentGlow,
            radius = r * 0.045f,
            center = Offset(cx - headRadiusX * 0.68f, headCenterY - headRadiusY * 0.34f)
        )
    }
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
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

        // Outer glass ring (like Jarvis reference)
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

            // Rotating holographic dot matrix inside orb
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
