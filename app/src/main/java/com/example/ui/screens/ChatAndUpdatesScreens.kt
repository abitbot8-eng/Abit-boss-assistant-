package com.example.ui.screens

import android.content.Context
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.LumiDatabase
import com.example.model.LumiLanguage
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.LumiPink
import com.example.ui.theme.LumiPurple
import com.example.ui.theme.RoseAlert
import com.example.util.DeviceActionHelper
import com.example.viewmodel.LumiViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    viewModel: LumiViewModel,
    onOpenVoiceCall: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingReply) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(bottom = 96.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("LUMI Chat", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${prefs.language.displayName} • ${prefs.geminiModelId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onOpenVoiceCall) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Voice Call", tint = LumiPink)
                }
                IconButton(onClick = {
                    scope.launch { LumiDatabase.getInstance(context).lumiDao().clearChats() }
                }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear Chat")
                }
            }
        }

        // Quick language switch chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            LumiLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = prefs.language == lang,
                    onClick = { viewModel.setLanguage(lang) },
                    label = { Text(lang.displayName, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        aiError?.let { err ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE4E6)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = RoseAlert, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.clearError() }) { Text("Dismiss") }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            if (messages.isEmpty() && streamingReply.isBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, LavenderBorder),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Ask LUMI anything in English, Hindi, Nepali, or Hinglish!", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "Who created you?",
                                    "Hindi mein baat karo",
                                    "Write a Kotlin Compose card",
                                    "Motivate me today"
                                ).forEach { prompt ->
                                    AssistChip(
                                        onClick = { viewModel.handleUserMessage(prompt, speakReply = false) },
                                        label = { Text(prompt) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isUser) LumiPurple else Color.White,
                        border = if (isUser) null else BorderStroke(1.dp, LavenderBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            if (!isUser) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(
                                        onClick = { viewModel.voiceEngine.speak(msg.text, prefs) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak reply", tint = LumiPurple, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            viewModel.addMemory(
                                                title = msg.text.take(36),
                                                content = msg.text,
                                                category = "Chat Memory",
                                                pinned = false
                                            )
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save to Memory Vault", tint = LumiPink, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isThinking || streamingReply.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = LavenderSurface,
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Text(
                            text = streamingReply.ifBlank { "LUMI is thinking..." },
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }

        // Input row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Message LUMI AI...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                shape = RoundedCornerShape(24.dp),
                maxLines = 3
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                onClick = {
                    val toSend = input.trim()
                    if (toSend.isNotEmpty()) {
                        input = ""
                        viewModel.handleUserMessage(toSend, speakReply = true)
                    }
                },
                shape = CircleShape,
                color = LumiPurple,
                modifier = Modifier
                    .size(50.dp)
                    .testTag("chat_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun UpdatesScreen(viewModel: LumiViewModel) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val geminiStatus by viewModel.geminiConnectionStatus.collectAsStateWithLifecycle()
    val ramStats = remember { DeviceActionHelper.getRamStats(context) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("LUMI Updates & Health", style = MaterialTheme.typography.headlineSmall)
            Text(
                "System telemetry, AI engine status, and 4GB RAM optimization diagnostics.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, LavenderBorder),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LumiPurple)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AI Engine Status", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Primary Model: ${prefs.geminiModelId} (ThinkingLevel.LOW)", style = MaterialTheme.typography.bodyMedium)
                    Text("Auto Fallback: gemini-3.5-flash-lite (ThinkingLevel.MINIMAL)", style = MaterialTheme.typography.bodySmall)
                    Text("Status: $geminiStatus", style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
                    Button(onClick = { viewModel.testGeminiConnection() }) {
                        Text("Run Live AI Health Check")
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, LavenderBorder),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = LumiPink)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("4GB RAM Performance Monitor", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Available Device RAM: ${ramStats.availMb} MB / ${ramStats.totalMb} MB", style = MaterialTheme.typography.bodyMedium)
                    Text("Android SDK: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Optimizations active: Lazy model creation, bounded chat history, downsampled Vision bitmaps, lightweight vector character rendering.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, LavenderBorder),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = EmeraldReady)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("LUMI AI v1.0 • Release Notes", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("• Created by AABIT BOSS", fontWeight = FontWeight.SemiBold, color = LumiPurple)
                    Text("• Multilingual English, Hindi, Nepali & Hinglish voice assistant", style = MaterialTheme.typography.bodySmall)
                    Text("• Real-time RGB edge lighting & 2.5D lip-synced anime avatar", style = MaterialTheme.typography.bodySmall)
                    Text("• CameraX Gemini Vision, Accessibility Screen Reader & Termux Coding Bridge", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
