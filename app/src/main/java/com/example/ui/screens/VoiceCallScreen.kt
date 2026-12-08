package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AssistantStatus
import com.example.ui.components.DefaultLumiAvatarRenderer
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LumiCyan
import com.example.ui.theme.LumiPink
import com.example.ui.theme.LumiPurple
import com.example.ui.theme.RoseAlert
import com.example.viewmodel.LumiViewModel

@Composable
fun VoiceCallScreen(
    viewModel: LumiViewModel,
    onCollapse: () -> Unit,
    onEnded: () -> Unit
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val status by viewModel.assistantStatus.collectAsStateWithLifecycle()
    val emotion by viewModel.currentEmotion.collectAsStateWithLifecycle()
    val speakingAmp by viewModel.voiceEngine.speakingAmplitude.collectAsStateWithLifecycle()
    val listeningAmp by viewModel.voiceEngine.listeningAmplitude.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceEngine.partialTranscript.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isMuted by viewModel.voiceCallMuted.collectAsStateWithLifecycle()
    val speakerOn by viewModel.speakerphoneOn.collectAsStateWithLifecycle()
    val voiceCallActive by viewModel.voiceCallActive.collectAsStateWithLifecycle()
    val voiceEngineStatus by viewModel.voiceEngine.voiceEngineStatus.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted && !voiceCallActive) {
            viewModel.startVoiceCallSession()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasMicPermission) {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (!voiceCallActive) {
            viewModel.startVoiceCallSession()
        }
    }

    // Back collapses cleanly while keeping the session alive if active
    BackHandler { onCollapse() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFAF8FF), Color(0xFFF3EEFF), Color(0xFFFDF2F8))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar with collapse arrow
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, LavenderBorder)
                ) {
                    IconButton(
                        onClick = onCollapse,
                        modifier = Modifier.testTag("call_collapse_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Collapse call screen"
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("LUMI VOICE CALL", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${prefs.language.displayName} • $voiceEngineStatus",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.size(48.dp))
            }

            // Large animated character
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DefaultLumiAvatarRenderer.RenderAvatar(
                    avatarMode = prefs.avatarMode,
                    characterStyle = prefs.characterStyle,
                    emotion = emotion,
                    status = status,
                    speakingAmplitude = speakingAmp,
                    listeningAmplitude = listeningAmp,
                    size = 248.dp,
                    modifier = Modifier
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(1.dp, LavenderBorder),
                    shadowElevation = 3.dp
                ) {
                    Text(
                        text = when {
                            !hasMicPermission -> "MICROPHONE PERMISSION NEEDED"
                            isMuted -> "MICROPHONE MUTED"
                            else -> status.label
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = LumiPurple,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Live audio waveform bars
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(34.dp)
                ) {
                    val activeLevel = maxOf(speakingAmp, listeningAmp)
                    for (i in 0..10) {
                        val factor = 1f - kotlin.math.abs(i - 5) * 0.14f
                        val barH = (8 + activeLevel * 26f * factor).dp
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(barH)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (status == AssistantStatus.SPEAKING) LumiCyan else LumiPink
                                )
                        )
                    }
                }
            }

            // Live captions / transcript card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.94f)),
                border = BorderStroke(1.dp, LavenderBorder),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val caption = when {
                        !hasMicPermission -> "Tap the microphone icon or grant permission to speak continuously."
                        streamingReply.isNotBlank() -> streamingReply
                        partialTranscript.isNotBlank() -> "\"$partialTranscript\""
                        else -> "Speak naturally in English, Hindi, Nepali, or Hinglish. Tap mic to interrupt."
                    }
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Call controls: Mute | Interrupt/Talk | Speaker | End Call
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallControlCircle(
                    icon = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    label = if (isMuted) "Unmute" else "Mute",
                    bg = if (isMuted) Color(0xFFFFE4E6) else Color.White,
                    tint = if (isMuted) RoseAlert else LumiPurple,
                    testTag = "call_mute_button",
                    onClick = {
                        if (!hasMicPermission) {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            viewModel.toggleCallMute()
                        }
                    }
                )

                CallControlCircle(
                    icon = Icons.Rounded.VolumeUp,
                    label = if (speakerOn) "Speaker" else "Earpiece",
                    bg = if (speakerOn) Color(0xFFEDE9FE) else Color.White,
                    tint = LumiPurple,
                    testTag = "call_speaker_button",
                    onClick = { viewModel.toggleSpeakerphone() }
                )

                CallControlCircle(
                    icon = Icons.Rounded.PhoneInTalk,
                    label = "Interrupt",
                    bg = Color(0xFFE0F7FA),
                    tint = LumiCyan,
                    testTag = "call_interrupt_button",
                    onClick = { viewModel.startVoiceCallSession(speakGreeting = false) }
                )

                Surface(
                    onClick = {
                        viewModel.endVoiceCallSession()
                        onEnded()
                    },
                    shape = CircleShape,
                    color = RoseAlert,
                    modifier = Modifier
                        .size(66.dp)
                        .shadow(10.dp, CircleShape, spotColor = RoseAlert)
                        .testTag("call_end_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = "End Call",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bg: Color,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = bg,
            border = BorderStroke(1.dp, LavenderBorder),
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(58.dp)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
