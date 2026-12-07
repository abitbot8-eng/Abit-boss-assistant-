package com.example.ui.screens

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.model.LumiLanguage
import com.example.model.VoiceStyle
import com.example.service.LumiAccessibilityService
import com.example.service.LumiNotificationListenerService
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.LumiCyan
import com.example.ui.theme.LumiPink
import com.example.ui.theme.LumiPurple
import com.example.util.DeviceActionHelper
import com.example.viewmodel.LumiViewModel
import com.example.voice.ElevenLabsClient
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    viewModel: LumiViewModel,
    onCompleted: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val geminiStatus by viewModel.geminiConnectionStatus.collectAsStateWithLifecycle()
    val elevenStatus by viewModel.elevenLabsStatus.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val emergencyContacts by viewModel.localEmergencyContacts.collectAsStateWithLifecycle()

    var page by remember { mutableIntStateOf(0) }
    var agreed by remember(prefs.termsAccepted) { mutableStateOf(prefs.termsAccepted) }
    var authFeedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFAF8FF), Color(0xFFF3EEFF), Color(0xFFFCE7F3).copy(alpha = 0.45f))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Step header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (page > 0) {
                IconButton(onClick = { page-- }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous step")
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "LUMI AI SETUP",
                    style = MaterialTheme.typography.labelMedium,
                    color = LumiPurple
                )
                Text(
                    text = "Step ${page + 1} of 5",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = {
                viewModel.updatePreferences { it.copy(termsAccepted = true, onboardingCompleted = true) }
                onCompleted()
            }) {
                Text("Skip")
            }
        }

        LinearProgressIndicator(
            progress = { (page + 1) / 5f },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = LumiPurple,
            trackColor = LavenderSurface
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AnimatedContent(targetState = page, label = "onboardingPage") { current ->
                when (current) {
                    0 -> WelcomePage(
                        agreed = agreed,
                        onAgreedChange = {
                            agreed = it
                            viewModel.updatePreferences { p -> p.copy(termsAccepted = it) }
                        },
                        onNext = { page = 1 }
                    )
                    1 -> AiConfigPage(
                        geminiModel = prefs.geminiModelId,
                        geminiStatus = geminiStatus,
                        elevenEnabled = prefs.elevenLabsEnabled,
                        elevenVoiceId = prefs.elevenLabsVoiceId,
                        elevenApiKey = prefs.elevenLabsApiKey,
                        elevenStatus = elevenStatus,
                        signedInEmail = currentUser?.email,
                        authFeedback = authFeedback,
                        onModelSelect = { m -> viewModel.updatePreferences { it.copy(geminiModelId = m) } },
                        onTestGemini = { viewModel.testGeminiConnection() },
                        onElevenToggle = { en -> viewModel.updatePreferences { it.copy(elevenLabsEnabled = en) } },
                        onElevenSave = { vid, key ->
                            viewModel.updatePreferences { it.copy(elevenLabsVoiceId = vid, elevenLabsApiKey = key) }
                        },
                        onConnectEleven = { vid, key -> viewModel.testElevenLabsConnection(key, vid) },
                        onTestVoice = { viewModel.testNaturalVoice() },
                        onAuthFeedback = { authFeedback = it },
                        onNext = { page = 2 }
                    )
                    2 -> PermissionsPage(onNext = { page = 3 })
                    3 -> OwnerProfilePage(
                        viewModel = viewModel,
                        emergencyCount = emergencyContacts.size,
                        onNext = { page = 4 }
                    )
                    else -> StartAssistantPage(
                        ownerName = prefs.ownerName,
                        onStart = {
                            viewModel.updatePreferences { it.copy(termsAccepted = true, onboardingCompleted = true) }
                            onCompleted()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomePage(
    agreed: Boolean,
    onAgreedChange: (Boolean) -> Unit,
    onNext: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "welcomeLogo")
    val logoScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "logoPulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Image(
            painter = painterResource(id = R.drawable.img_lumi_logo_1796627624290),
            contentDescription = "LUMI AI Animated Logo",
            modifier = Modifier
                .size(148.dp)
                .scale(logoScale)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Welcome to LUMI AI",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Your World, Your Voice, Your AI.",
            style = MaterialTheme.typography.titleMedium,
            color = LumiPurple,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Created by AABIT BOSS",
            style = MaterialTheme.typography.labelMedium,
            color = LumiPink,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LavenderBorder),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Terms & Conditions", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "LUMI AI assists with voice conversations, device shortcuts, camera analysis, coding help, and permitted accessibility actions. LUMI never bypasses Android security, banking apps, or private lock screens, and only stores memories you approve.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("Privacy Policy", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Gemini intelligence runs securely via Firebase AI Logic & App Check without bundling API secrets in the APK. Cloud Memory Vault sync uses your Google account with isolated per-user Firestore rules.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onAgreedChange(!agreed) }
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = agreed,
                onCheckedChange = onAgreedChange,
                modifier = Modifier.testTag("agree_terms_checkbox")
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "I agree to the Terms & Conditions and Privacy Policy",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onNext,
            enabled = agreed,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_next_page1"),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text("Next: AI Configuration")
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiConfigPage(
    geminiModel: String,
    geminiStatus: String,
    elevenEnabled: Boolean,
    elevenVoiceId: String,
    elevenApiKey: String,
    elevenStatus: String,
    signedInEmail: String?,
    authFeedback: String?,
    onModelSelect: (String) -> Unit,
    onTestGemini: () -> Unit,
    onElevenToggle: (Boolean) -> Unit,
    onElevenSave: (String, String) -> Unit,
    onConnectEleven: (String, String) -> Unit,
    onTestVoice: () -> Unit,
    onAuthFeedback: (String) -> Unit,
    onNext: () -> Unit
) {
    val context = LocalContext.current
    var voiceIdInput by remember(elevenVoiceId) { mutableStateOf(elevenVoiceId) }
    var apiKeyInput by remember(elevenApiKey) { mutableStateOf(elevenApiKey) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("AI Configuration", style = MaterialTheme.typography.headlineMedium)

        // Google Gemini Provider
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LavenderBorder),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LumiPurple)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("GOOGLE GEMINI (Firebase AI Logic)", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Secured with Firebase App Check attestation. Zero API keys exposed in the APK.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("gemini-4-hydrogen", "gemini-3.8-flash").forEach { modelId ->
                        FilterChip(
                            selected = geminiModel == modelId,
                            onClick = { onModelSelect(modelId) },
                            label = { Text(modelId) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onTestGemini,
                        modifier = Modifier.testTag("test_gemini_button")
                    ) {
                        Text("Test Connection")
                    }
                }
                Text(
                    text = "Status: $geminiStatus",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (geminiStatus.startsWith("Connected")) EmeraldReady else LumiPurple
                )

                if (signedInEmail != null) {
                    Text(
                        text = "Cloud Sync Active: $signedInEmail",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldReady
                    )
                } else {
                    Text(
                        text = "Sign in with Google for Cloud Memory Vault & Profile Sync:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    GoogleSignInButton(
                        onAuthSuccess = { onAuthFeedback("Signed in with Google for Cloud Sync!") },
                        onAuthError = { onAuthFeedback(it) }
                    )
                }
                authFeedback?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = LumiPurple)
                }
            }
        }

        // ElevenLabs Optional Provider
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LavenderBorder),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = LumiPink)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("ELEVENLABS (Optional)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Natural neural device voice works automatically",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(checked = elevenEnabled, onCheckedChange = onElevenToggle)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = voiceIdInput,
                        onValueChange = { voiceIdInput = it },
                        label = { Text("Voice ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        val nextIdx = (ElevenLabsClient.PRESET_VOICES.indexOfFirst { it.voiceId == voiceIdInput } + 1) %
                            ElevenLabsClient.PRESET_VOICES.size
                        val chosen = ElevenLabsClient.PRESET_VOICES[nextIdx]
                        voiceIdInput = chosen.voiceId
                        onElevenSave(chosen.voiceId, apiKeyInput)
                    }) {
                        Text("Fill")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("ElevenLabs API Key (Optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = cb?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                        if (clip.isNotBlank()) {
                            apiKeyInput = clip
                            onElevenSave(voiceIdInput, clip)
                        }
                    }) {
                        Text("Fill")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onConnectEleven(voiceIdInput, apiKeyInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = LumiPink)
                    ) {
                        Text("Connect")
                    }
                    OutlinedButton(onClick = {
                        onElevenSave(voiceIdInput, apiKeyInput)
                        onTestVoice()
                    }) {
                        Text("Test Voice")
                    }
                }
                Text(elevenStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Button(
            onClick = {
                onElevenSave(voiceIdInput, apiKeyInput)
                onNext()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_next_page2"),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text("Next: Permissions")
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
fun PermissionsPage(
    onNext: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val accConnected by LumiAccessibilityService.isConnected.collectAsStateWithLifecycle()
    val notifListenerConnected by LumiNotificationListenerService.isConnected.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    fun isGranted(perm: String): Boolean {
        refreshTick // read state to recompose
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Permissions Center", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Every Android permission is requested transparently through official system dialogs.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PermissionRowCard(
            title = "Microphone",
            description = "Real-time voice conversation, Wake Word standby, and Owner Voice enrollment.",
            icon = Icons.Rounded.Mic,
            granted = isGranted(Manifest.permission.RECORD_AUDIO),
            actionLabel = "Grant Mic",
            onAction = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        )
        PermissionRowCard(
            title = "Camera",
            description = "CameraX AI Vision for object, QR, document, and scene recognition.",
            icon = Icons.Rounded.CameraAlt,
            granted = isGranted(Manifest.permission.CAMERA),
            actionLabel = "Grant Camera",
            onAction = { permissionLauncher.launch(Manifest.permission.CAMERA) }
        )
        PermissionRowCard(
            title = "Contacts",
            description = "Find contacts when you say \"LUMI, call Papa\" or draft SMS messages.",
            icon = Icons.Rounded.Contacts,
            granted = isGranted(Manifest.permission.READ_CONTACTS),
            actionLabel = "Grant Contacts",
            onAction = { permissionLauncher.launch(Manifest.permission.READ_CONTACTS) }
        )
        PermissionRowCard(
            title = "Phone",
            description = "Place authorized calls and instant emergency calls.",
            icon = Icons.Rounded.Call,
            granted = isGranted(Manifest.permission.CALL_PHONE),
            actionLabel = "Grant Phone",
            onAction = { permissionLauncher.launch(Manifest.permission.CALL_PHONE) }
        )
        PermissionRowCard(
            title = "Notifications",
            description = "Show active voice session indicator and read permitted notifications.",
            icon = Icons.Rounded.NotificationsActive,
            granted = if (Build.VERSION.SDK_INT >= 33) isGranted(Manifest.permission.POST_NOTIFICATIONS) && notifListenerConnected else notifListenerConnected,
            actionLabel = if (Build.VERSION.SDK_INT >= 33 && !isGranted(Manifest.permission.POST_NOTIFICATIONS)) "Grant Post" else "Listener Settings",
            onAction = {
                if (Build.VERSION.SDK_INT >= 33 && !isGranted(Manifest.permission.POST_NOTIFICATIONS)) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    DeviceActionHelper.openSystemSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                }
            }
        )
        PermissionRowCard(
            title = "Accessibility & Screen Reading",
            description = "Read visible UI text, describe buttons, and assist navigation in supported apps.",
            icon = Icons.Rounded.AccessibilityNew,
            granted = accConnected,
            actionLabel = "Open Accessibility",
            onAction = { DeviceActionHelper.openSystemSettings(context, Settings.ACTION_ACCESSIBILITY_SETTINGS) }
        )
        PermissionRowCard(
            title = "Screen Reading",
            description = "Uses Accessibility window inspection or user-approved screenshots without bypassing lock screens.",
            icon = Icons.Rounded.Visibility,
            granted = accConnected,
            actionLabel = "Configure",
            onAction = { DeviceActionHelper.openSystemSettings(context, Settings.ACTION_ACCESSIBILITY_SETTINGS) }
        )
        PermissionRowCard(
            title = "Files (SAF Scoped Access)",
            description = "Zero broad storage permissions needed: you pick ZIPs/files directly via Android's document picker.",
            icon = Icons.Rounded.FolderOpen,
            granted = true,
            actionLabel = "SAF Ready",
            onAction = {}
        )
        PermissionRowCard(
            title = "Media (Android Photo Picker)",
            description = "Google Play compliant Photo Picker lets you share photos/videos securely without scanning your whole gallery.",
            icon = Icons.Rounded.PermMedia,
            granted = true,
            actionLabel = "Picker Ready",
            onAction = {}
        )
        PermissionRowCard(
            title = "Screen Capture (MediaProjection)",
            description = "Requested by the Android system dialog only when you start live screen capture.",
            icon = Icons.Rounded.ScreenshotMonitor,
            granted = false,
            actionLabel = "System Managed",
            onAction = { DeviceActionHelper.openSystemSettings(context, Settings.ACTION_SETTINGS) }
        )

        if (onNext != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_next_page3"),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text("Next: Owner Profile")
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun PermissionRowCard(
    title: String,
    description: String,
    icon: ImageVector,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, if (granted) EmeraldReady.copy(alpha = 0.4f) else LavenderBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (granted) EmeraldReady.copy(alpha = 0.14f) else LavenderSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = title,
                    tint = if (granted) EmeraldReady else LumiPurple
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(onClick = onAction, enabled = actionLabel != "SAF Ready" && actionLabel != "Picker Ready") {
                Text(if (granted && actionLabel != "Listener Settings") "Enabled" else actionLabel, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerProfilePage(
    viewModel: LumiViewModel,
    emergencyCount: Int,
    onNext: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var ownerName by remember(prefs.ownerName) { mutableStateOf(prefs.ownerName) }
    var wakePhrase by remember(prefs.wakePhrase) { mutableStateOf(prefs.wakePhrase) }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var enrollStatus by remember { mutableStateOf(if (prefs.voiceEnrolled) "Owner voice enrolled" else "Not enrolled yet") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Owner Profile", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = ownerName,
            onValueChange = { ownerName = it },
            label = { Text("Owner Name") },
            placeholder = { Text("e.g. AABIT BOSS") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Preferred Language", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LumiLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = prefs.language == lang,
                    onClick = { viewModel.setLanguage(lang) },
                    label = { Text("${lang.displayName} (${lang.nativeHint})") }
                )
            }
        }

        Text("Preferred Assistant Voice", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VoiceStyle.entries.forEach { voice ->
                FilterChip(
                    selected = prefs.voiceStyle == voice,
                    onClick = { viewModel.setVoiceStyle(voice) },
                    label = { Text(voice.displayName) }
                )
            }
        }

        OutlinedTextField(
            value = wakePhrase,
            onValueChange = { wakePhrase = it },
            label = { Text("Wake Phrase") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LavenderBorder),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = LumiPink)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Owner Voice Enrollment", style = MaterialTheme.typography.titleSmall)
                }
                Text(enrollStatus, style = MaterialTheme.typography.bodySmall, color = LumiPurple)
                OutlinedButton(onClick = {
                    enrollStatus = "Listening for 2 seconds... speak naturally!"
                    scope.launch {
                        val res = viewModel.voiceEngine.recordVoiceSignatureSample()
                        res.onSuccess { vec ->
                            val csv = vec.joinToString(",")
                            viewModel.updatePreferences { it.copy(voiceEnrolled = true, voiceSignatureCsv = csv) }
                            enrollStatus = "Owner voice signature enrolled locally."
                        }.onFailure {
                            enrollStatus = it.localizedMessage ?: "Enrollment failed"
                        }
                    }
                }) {
                    Text("Record Voice Sample")
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LavenderBorder),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Trusted Emergency Contact ($emergencyCount saved)", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = contactName,
                        onValueChange = { contactName = it },
                        label = { Text("Name (e.g. Papa)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { Text("Phone") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (contactName.isNotBlank() && contactPhone.isNotBlank()) {
                            viewModel.addEmergencyContact(contactName, contactPhone, "Trusted")
                            contactName = ""
                            contactPhone = ""
                        }
                    }
                ) {
                    Text("Add Trusted Contact")
                }
            }
        }

        Button(
            onClick = {
                viewModel.updatePreferences {
                    it.copy(
                        ownerName = ownerName.trim(),
                        wakePhrase = wakePhrase.trim().ifBlank { "LUMI TURN ON" }
                    )
                }
                onNext()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_next_page4"),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text("Next: Launch LUMI AI")
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun StartAssistantPage(
    ownerName: String,
    onStart: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "startLogo")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_lumi_logo_1796627624290),
            contentDescription = "LUMI AI Emblem",
            modifier = Modifier
                .size(180.dp)
                .scale(pulse)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = if (ownerName.isBlank()) "LUMI AI is Ready for You!" else "Ready for you, $ownerName!",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Your World, Your Voice, Your AI.\nCreated by AABIT BOSS",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .testTag("start_my_lumi_button"),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LumiPurple)
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LumiCyan)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "START MY LUMI AI",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
