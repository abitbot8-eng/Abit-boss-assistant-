package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AssistantStatus
import com.example.ui.components.DefaultLumiAvatarRenderer
import com.example.ui.theme.AmberThinking
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.LumiBlue
import com.example.ui.theme.LumiCyan
import com.example.ui.theme.LumiLavender
import com.example.ui.theme.LumiPink
import com.example.ui.theme.LumiPurple
import com.example.ui.theme.LumiSoftCyan
import com.example.ui.theme.LumiSoftPink
import com.example.ui.theme.RoseAlert
import com.example.viewmodel.LumiViewModel
import kotlin.math.roundToInt

data class HomeQuickAction(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val badgeBg: Color
)

@Composable
fun HomeDashboardScreen(
    viewModel: LumiViewModel,
    onOpenMenu: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVoiceCall: () -> Unit,
    onNavigateFeature: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val status by viewModel.assistantStatus.collectAsStateWithLifecycle()
    val emotion by viewModel.currentEmotion.collectAsStateWithLifecycle()
    val weather by viewModel.weatherState.collectAsStateWithLifecycle()
    val speakAmp by viewModel.voiceEngine.speakingAmplitude.collectAsStateWithLifecycle()
    val listenAmp by viewModel.voiceEngine.listeningAmplitude.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceEngine.partialTranscript.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val voiceCallActive by viewModel.voiceCallActive.collectAsStateWithLifecycle()

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.refreshWeather()
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceCallSession(speakGreeting = true)
        }
    }

    fun toggleHandsFreeVoice() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (voiceCallActive) {
            viewModel.endVoiceCallSession()
        } else {
            viewModel.startVoiceCallSession(speakGreeting = true)
        }
    }

    // Only 3 clean, high-utility Home quick actions as requested
    val quickActions = listOf(
        HomeQuickAction(
            route = "ai_camera",
            title = "AI Scanner",
            subtitle = "QR & Camera",
            icon = Icons.Rounded.QrCodeScanner,
            tint = Color(0xFFEA580C),
            badgeBg = Color(0xFFFFEDD5)
        ),
        HomeQuickAction(
            route = "voice_call",
            title = "Voice Call",
            subtitle = "Continuous Mic",
            icon = Icons.Rounded.Call,
            tint = LumiPink,
            badgeBg = LumiSoftPink
        ),
        HomeQuickAction(
            route = "youtube_assistant",
            title = "YouTube",
            subtitle = "Songs & Video",
            icon = Icons.Rounded.PlayCircle,
            tint = LumiBlue,
            badgeBg = LumiSoftCyan
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal Glass Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier.testTag("home_menu_button")
                    ) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Menu")
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "LUMI AI",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${prefs.language.displayName} • Girl Voice Companion",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            }
        }

        // Centerpiece Animated 3D Lumi Girl + Hands-Free Voice Control
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(30.dp), spotColor = LumiLavender.copy(alpha = 0.25f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(30.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { toggleHandsFreeVoice() }
                            .testTag("lumi_hero_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        DefaultLumiAvatarRenderer.RenderAvatar(
                            avatarMode = prefs.avatarMode,
                            characterStyle = prefs.characterStyle,
                            emotion = emotion,
                            status = status,
                            speakingAmplitude = speakAmp,
                            listeningAmplitude = listenAmp,
                            size = 230.dp,
                            modifier = Modifier
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Live State Badge + Hands-Free Voice Toggle Pill
                    val dotColor = when (status) {
                        AssistantStatus.READY -> EmeraldReady
                        AssistantStatus.LISTENING -> LumiPink
                        AssistantStatus.THINKING -> AmberThinking
                        AssistantStatus.SPEAKING -> LumiCyan
                        AssistantStatus.SILENT -> Color(0xFF94A3B8)
                    }
                    Surface(
                        onClick = { toggleHandsFreeVoice() },
                        shape = RoundedCornerShape(50),
                        color = if (voiceCallActive) LumiPurple else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (voiceCallActive) LumiCyan else MaterialTheme.colorScheme.outline),
                        shadowElevation = 4.dp,
                        modifier = Modifier.testTag("lumi_status_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (voiceCallActive) Icons.Rounded.StopCircle else Icons.Rounded.Mic,
                                contentDescription = "Toggle continuous voice",
                                tint = if (voiceCallActive) Color.White else LumiPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (voiceCallActive) "${status.label} • Tap to Stop" else "Tap to Talk Continuously",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (voiceCallActive) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val liveLine = when {
                        streamingReply.isNotBlank() -> streamingReply
                        partialTranscript.isNotBlank() -> "\"$partialTranscript\""
                        else -> "Say \"Open WhatsApp\", \"Play Kesariya on YouTube\", \"Call Papa\" or \"Open Scanner\""
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = liveLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }

        // Compact Weather Pill Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(22.dp), spotColor = LumiLavender.copy(alpha = 0.2f))
                    .clickable {
                        if (!weather.hasLocationPermission) {
                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        } else {
                            viewModel.refreshWeather()
                        }
                    }
                    .testTag("weather_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color(0xFFFDE68A), Color(0xFFF59E0B).copy(alpha = 0.2f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (weather.isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightlightRound,
                                contentDescription = "Weather",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = if (weather.temperatureC != null) "${weather.temperatureC!!.roundToInt()}°C" else "--°C",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = weather.conditionText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = if (weather.hasLocationPermission) weather.locationLabel else "Tap to enable live GPS weather",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = {
                        if (!weather.hasLocationPermission) {
                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        } else {
                            viewModel.refreshWeather()
                        }
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh weather", tint = LumiPurple)
                    }
                }
            }
        }

        // Only 3 Clean Quick Action Tiles (AI Scanner, Voice Call, YouTube)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                quickActions.forEach { action ->
                    CleanActionTile(
                        item = action,
                        onClick = {
                            if (action.route == "voice_call") onOpenVoiceCall()
                            else onNavigateFeature(action.route)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "LUMI AI • Created by AABIT BOSS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CleanActionTile(
    item: HomeQuickAction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .height(116.dp)
            .shadow(6.dp, RoundedCornerShape(24.dp), spotColor = LumiLavender.copy(alpha = 0.2f))
            .testTag("feature_card_${item.route}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(item.badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = item.tint,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
