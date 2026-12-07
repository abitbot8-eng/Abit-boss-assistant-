package com.example.ui.screens

import android.Manifest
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AssistantStatus
import com.example.model.LumiEmotion
import com.example.ui.components.DefaultLumiAvatarRenderer
import com.example.ui.theme.AmberThinking
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.LavenderBorder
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

data class DashboardFeatureItem(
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
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val status by viewModel.assistantStatus.collectAsStateWithLifecycle()
    val emotion by viewModel.currentEmotion.collectAsStateWithLifecycle()
    val weather by viewModel.weatherState.collectAsStateWithLifecycle()
    val speakAmp by viewModel.voiceEngine.speakingAmplitude.collectAsStateWithLifecycle()
    val listenAmp by viewModel.voiceEngine.listeningAmplitude.collectAsStateWithLifecycle()

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.refreshWeather()
    }

    val features = listOf(
        DashboardFeatureItem("screen_reader", "Screen Reader", "Vision & UI", Icons.Rounded.RemoveRedEye, LumiCyan, LumiSoftCyan),
        DashboardFeatureItem("memory_vault", "Memory Vault", "Vault & Sync", Icons.Rounded.Memory, LumiPurple, Color(0xFFEDE9FE)),
        DashboardFeatureItem("language", "Language", prefs.language.displayName, Icons.Rounded.Language, LumiBlue, Color(0xFFDBEAFE)),
        DashboardFeatureItem("device_control", "Device Control", "Hardware & Apps", Icons.Rounded.PhoneAndroid, Color(0xFF0D9488), Color(0xFFCCFBF1)),
        DashboardFeatureItem("coding_assistant", "Coding Assistant", "Kotlin & Termux", Icons.Rounded.Code, LumiPurple, Color(0xFFF3E8FF)),
        DashboardFeatureItem("voice_call", "Voice Call", "Live Audio", Icons.Rounded.Call, LumiPink, LumiSoftPink),
        DashboardFeatureItem("ai_camera", "AI Camera", "CameraX Vision", Icons.Rounded.CameraAlt, Color(0xFFEA580C), Color(0xFFFFEDD5)),
        DashboardFeatureItem("youtube_assistant", "YouTube Assistant", "Play & Upload", Icons.Rounded.PlayCircle, RoseAlert, Color(0xFFFFE4E6)),
        DashboardFeatureItem("file_manager", "File Manager", "ZIP & Storage", Icons.Rounded.FolderOpen, Color(0xFFD97706), Color(0xFFFEF3C7)),
        DashboardFeatureItem("app_manager", "App Manager", "Launch Apps", Icons.Rounded.Apps, LumiBlue, Color(0xFFE0E7FF)),
        DashboardFeatureItem("automation_center", "Automation Center", "SMS & Wake", Icons.Rounded.Bolt, LumiPink, Color(0xFFFCE7F3)),
        DashboardFeatureItem("emergency_center", "Emergency Center", "SOS & Contacts", Icons.Rounded.Emergency, RoseAlert, Color(0xFFFFE4E6))
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header matching Jarvis layout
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
                        text = "Your Personal AI Companion",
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

        // Center Animated 2.5D Anime Character / Orb + Status Pill
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onOpenVoiceCall() }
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
                        size = 186.dp,
                        modifier = Modifier
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Status Pill (LUMI IS READY / LISTENING / THINKING / SPEAKING / SILENT)
                val dotColor = when (status) {
                    AssistantStatus.READY -> EmeraldReady
                    AssistantStatus.LISTENING -> LumiPink
                    AssistantStatus.THINKING -> AmberThinking
                    AssistantStatus.SPEAKING -> LumiCyan
                    AssistantStatus.SILENT -> Color(0xFF94A3B8)
                }
                Surface(
                    onClick = onOpenVoiceCall,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shadowElevation = 5.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.testTag("lumi_status_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "• ${emotion.badgeText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LumiPurple
                        )
                    }
                }
            }
        }

        // Weather Card (Live GPS + Open-Meteo or explicit permission prompt)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(24.dp), spotColor = LumiLavender.copy(alpha = 0.25f))
                    .clickable {
                        if (!weather.hasLocationPermission) {
                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        } else {
                            viewModel.refreshWeather()
                        }
                    }
                    .testTag("weather_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (weather.temperatureC != null) "${weather.temperatureC!!.roundToInt()}°C" else "--°C",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = weather.conditionText,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val sub = if (weather.hasLocationPermission) {
                            "Live GPS • ${weather.locationLabel}" + (weather.windKmh?.let { " • ${it.roundToInt()} km/h" } ?: "")
                        } else {
                            "Tap to grant location permission for live weather"
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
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
                                contentDescription = "Weather condition",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(30.dp)
                            )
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
        }

        // 12 Feature Cards (3-column clean rows inside LazyColumn)
        val rows = features.chunked(3)
        items(rows.size) { rowIdx ->
            val rowItems = rows[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    FeatureGridCard(
                        item = item,
                        onClick = { onNavigateFeature(item.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Subtle creator footer card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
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
private fun FeatureGridCard(
    item: DashboardFeatureItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .height(126.dp)
            .shadow(4.dp, RoundedCornerShape(22.dp), spotColor = LumiLavender.copy(alpha = 0.18f))
            .testTag("feature_card_${item.route}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(22.dp)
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
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(item.badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = item.tint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp, lineHeight = 14.sp),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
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
