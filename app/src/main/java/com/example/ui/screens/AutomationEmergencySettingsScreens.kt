package com.example.ui.screens

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.auth.signOutUser
import com.example.model.AppThemeStyle
import com.example.model.AvatarMode
import com.example.model.CharacterStyle
import com.example.model.LumiEmotion
import com.example.model.LumiLanguage
import com.example.model.RgbLightingMode
import com.example.model.VoiceStyle
import com.example.model.WallpaperStyle
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LumiCyan
import com.example.ui.theme.LumiPink
import com.example.ui.theme.LumiPurple
import com.example.ui.theme.RoseAlert
import com.example.util.DeviceActionHelper
import com.example.util.DeviceContact
import com.example.viewmodel.LumiViewModel
import com.example.voice.ElevenLabsClient
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationAndMessagingScreen(viewModel: LumiViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var wakePhraseInput by remember(prefs.wakePhrase) { mutableStateOf(prefs.wakePhrase) }
    var voiceVerifyResult by remember { mutableStateOf("") }

    var contactQuery by remember { mutableStateOf("") }
    var matchedContacts by remember { mutableStateOf<List<DeviceContact>>(emptyList()) }
    var selectedPhone by remember { mutableStateOf("") }
    var smsBody by remember { mutableStateOf("") }
    var showSmsConfirm by remember { mutableStateOf(false) }

    val contactsPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) matchedContacts = DeviceActionHelper.searchContacts(context, contactQuery)
    }

    @Suppress("DEPRECATION")
    val deviceLockLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        voiceVerifyResult = if (res.resultCode == android.app.Activity.RESULT_OK) {
            "Device PIN / Biometric verified successfully."
        } else {
            "Device credential verification cancelled."
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FeatureTopBar("Automation & Messaging", "Wake Word, Owner Voice Lock & SMS Assistant", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Wake Word & Silent Mode
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Silent Mode", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Stops speaking & normal listening. Only wakes on your wake phrase.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Switch(
                                checked = prefs.silentMode,
                                onCheckedChange = { silent -> viewModel.updatePreferences { it.copy(silentMode = silent) } }
                            )
                        }
                        OutlinedTextField(
                            value = wakePhraseInput,
                            onValueChange = { wakePhraseInput = it },
                            label = { Text("Wake Phrase (Default: LUMI TURN ON)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = {
                            viewModel.updatePreferences { it.copy(wakePhrase = wakePhraseInput.ifBlank { "LUMI TURN ON" }) }
                        }) { Text("Save Wake Phrase") }
                        Text(
                            "Android Note: Background microphone capture is restricted by Android OS when the screen is locked or LUMI is closed without an active foreground voice session.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Owner Voice Security
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = LumiPink)
                            Spacer(Modifier.width(8.dp))
                            Text("Owner Voice Security", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Status: ${if (prefs.voiceEnrolled) "Voice Enrolled" else "Not Enrolled"} • Lock: ${if (prefs.voiceLockEnabled) "Enabled" else "Off"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = LumiPurple
                        )
                        Text(
                            "Voice verification is an extra convenience check and is never impossible to spoof. Pair sensitive actions with your device PIN or biometrics.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                voiceVerifyResult = "Recording voice sample (speak for ~2 seconds)..."
                                scope.launch {
                                    viewModel.voiceEngine.recordVoiceSignatureSample()
                                        .onSuccess { vec ->
                                            viewModel.updatePreferences {
                                                it.copy(voiceEnrolled = true, voiceSignatureCsv = vec.joinToString(","))
                                            }
                                            voiceVerifyResult = "Owner voice enrolled successfully."
                                        }.onFailure { voiceVerifyResult = it.localizedMessage ?: "Recording failed" }
                                }
                            }) { Text(if (prefs.voiceEnrolled) "Record Voice" else "Add Owner Voice") }

                            OutlinedButton(
                                enabled = prefs.voiceEnrolled,
                                onClick = {
                                    voiceVerifyResult = "Listening to verify voice..."
                                    scope.launch {
                                        viewModel.voiceEngine.recordVoiceSignatureSample()
                                            .onSuccess { sample ->
                                                val score = viewModel.voiceEngine.compareVoiceSignatures(prefs.voiceSignatureCsv, sample)
                                                voiceVerifyResult = "Voice similarity score: ${score.toInt()}%"
                                            }.onFailure { voiceVerifyResult = it.localizedMessage ?: "Verification failed" }
                                    }
                                }
                            ) { Text("Verify Voice") }

                            OutlinedButton(
                                enabled = prefs.voiceEnrolled,
                                onClick = {
                                    viewModel.updatePreferences {
                                        it.copy(voiceEnrolled = false, voiceSignatureCsv = "", voiceLockEnabled = false)
                                    }
                                    voiceVerifyResult = "Voice signature deleted."
                                }
                            ) { Text("Delete Voice") }

                            OutlinedButton(onClick = {
                                viewModel.updatePreferences { it.copy(voiceLockEnabled = !it.voiceLockEnabled) }
                            }) { Text(if (prefs.voiceLockEnabled) "Disable Voice Lock" else "Enable Voice Lock") }

                            OutlinedButton(onClick = {
                                val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                                @Suppress("DEPRECATION")
                                val intent = km?.createConfirmDeviceCredentialIntent("LUMI Security", "Confirm Device PIN / Biometric")
                                if (intent != null) deviceLockLauncher.launch(intent)
                                else voiceVerifyResult = "Device screen lock PIN/biometric is not set in Android Settings."
                            }) {
                                Icon(Icons.Rounded.Lock, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Device PIN / Biometric")
                            }
                        }
                        if (voiceVerifyResult.isNotBlank()) {
                            Text(voiceVerifyResult, style = MaterialTheme.typography.bodySmall, color = LumiPurple)
                        }
                    }
                }
            }

            // Messaging Assistant
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Message, contentDescription = null, tint = LumiPurple)
                            Spacer(Modifier.width(8.dp))
                            Text("Messaging Assistant", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = contactQuery,
                                onValueChange = { contactQuery = it },
                                label = { Text("Search Contact Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                                    matchedContacts = DeviceActionHelper.searchContacts(context, contactQuery)
                                } else {
                                    contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                            }) { Text("Find") }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            matchedContacts.take(6).forEach { c ->
                                FilterChip(
                                    selected = selectedPhone == c.phoneNumber,
                                    onClick = { selectedPhone = c.phoneNumber },
                                    label = { Text("${c.name} (${c.phoneNumber})") }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = selectedPhone,
                            onValueChange = { selectedPhone = it },
                            label = { Text("Recipient Phone Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = smsBody,
                            onValueChange = { smsBody = it },
                            label = { Text("Message Text") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val draft = viewModel.generateQuickAssist(
                                        "Draft a warm concise SMS in ${prefs.language.displayName} about: ${smsBody.ifBlank { "Checking in" }}"
                                    )
                                    draft.onSuccess { smsBody = it }
                                }
                            }) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Draft with AI")
                            }
                            Button(
                                enabled = selectedPhone.isNotBlank() && smsBody.isNotBlank(),
                                onClick = { showSmsConfirm = true }
                            ) {
                                Icon(Icons.Rounded.Sms, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Prepare SMS")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSmsConfirm) {
        AlertDialog(
            onDismissRequest = { showSmsConfirm = false },
            title = { Text("Confirm Message Draft") },
            text = { Text("Open your messaging app to send to $selectedPhone?\n\n\"$smsBody\"\n\nLUMI never sends messages secretly.") },
            confirmButton = {
                Button(onClick = {
                    showSmsConfirm = false
                    DeviceActionHelper.launchSmsComposer(context, selectedPhone, smsBody)
                }) { Text("Open Messaging App") }
            },
            dismissButton = { TextButton(onClick = { showSmsConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun EmergencyCenterScreen(viewModel: LumiViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val contacts by viewModel.localEmergencyContacts.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf("Family") }
    var sosMessage by remember(prefs.emergencyMessage) { mutableStateOf(prefs.emergencyMessage) }

    Column(modifier = Modifier.fillMaxSize()) {
        FeatureTopBar("Emergency Center", "Trusted Contacts & Instant SOS Workflow", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = {
                        val first = contacts.firstOrNull()?.phoneNumber ?: "112"
                        DeviceActionHelper.placeAuthorizedCall(context, first)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseAlert),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("emergency_sos_call_button"),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Rounded.Emergency, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("EMERGENCY CALL NOW", fontWeight = FontWeight.Bold)
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Approved Emergency SOS Message", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = sosMessage,
                            onValueChange = { sosMessage = it },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = {
                            viewModel.updatePreferences { it.copy(emergencyMessage = sosMessage.trim()) }
                        }) { Text("Save SOS Message") }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Add Trusted Emergency Contact", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (e.g. Papa, Mom)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = relation, onValueChange = { relation = it }, label = { Text("Relationship") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            if (name.isNotBlank() && phone.isNotBlank()) {
                                viewModel.addEmergencyContact(name, phone, relation)
                                name = ""
                                phone = ""
                            }
                        }) { Text("Save Trusted Contact") }
                    }
                }
            }

            items(contacts, key = { it.id }) { contact ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${contact.name} (${contact.relationship})", style = MaterialTheme.typography.titleSmall)
                            Text(contact.phoneNumber, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { DeviceActionHelper.placeAuthorizedCall(context, contact.phoneNumber) }) {
                            Icon(Icons.Rounded.Call, contentDescription = "Call ${contact.name}", tint = EmeraldReady)
                        }
                        IconButton(onClick = { DeviceActionHelper.launchSmsComposer(context, contact.phoneNumber, sosMessage) }) {
                            Icon(Icons.Rounded.Sms, contentDescription = "SMS ${contact.name}", tint = LumiPurple)
                        }
                        IconButton(onClick = { viewModel.deleteEmergencyContact(contact.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = RoseAlert)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsHubScreen(
    viewModel: LumiViewModel,
    onNavigateRoute: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val geminiStatus by viewModel.geminiConnectionStatus.collectAsStateWithLifecycle()
    val elevenStatus by viewModel.elevenLabsStatus.collectAsStateWithLifecycle()

    var elevenVoiceInput by remember(prefs.elevenLabsVoiceId) { mutableStateOf(prefs.elevenLabsVoiceId) }
    var elevenKeyInput by remember(prefs.elevenLabsApiKey) { mutableStateOf(prefs.elevenLabsApiKey) }
    var authMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Settings & Customization", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Personalize LUMI's AI, voice, character, RGB lighting, wallpapers, privacy, and automation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Character, Gender Mode & Avatar Mode (Anime 3D vs Orb)
        item {
            SettingsCard("Character, Male/Female Mode & Orb") {
                Text("Display Mode", style = MaterialTheme.typography.labelMedium, color = LumiPurple)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AvatarMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.avatarMode == mode,
                            onClick = { viewModel.setAvatarMode(mode) },
                            label = { Text(mode.displayName) }
                        )
                    }
                }
                Text("Character Persona", style = MaterialTheme.typography.labelMedium, color = LumiPurple)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CharacterStyle.entries.forEach { style ->
                        FilterChip(
                            selected = prefs.characterStyle == style,
                            onClick = { viewModel.setCharacterStyle(style) },
                            label = { Text(style.displayName) }
                        )
                    }
                }
                Text("Voice Selection", style = MaterialTheme.typography.labelMedium, color = LumiPurple)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceStyle.entries.forEach { v ->
                        FilterChip(
                            selected = prefs.voiceStyle == v,
                            onClick = { viewModel.setVoiceStyle(v) },
                            label = { Text(v.displayName) }
                        )
                    }
                }
                Button(onClick = { viewModel.testNaturalVoice() }) { Text("Preview Selected Voice") }
            }
        }

        // 2. Emotion Engine
        item {
            SettingsCard("Emotion & Personality Engine") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LumiEmotion.entries.forEach { emo ->
                        FilterChip(
                            selected = prefs.emotion == emo,
                            onClick = { viewModel.setEmotionPreview(emo) },
                            label = { Text(emo.displayName) }
                        )
                    }
                }
            }
        }

        // 3. RGB Lighting & Theme & Wallpaper Gallery
        item {
            SettingsCard("RGB Edge Lighting & Theme") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RgbLightingMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.rgbLightingMode == mode,
                            onClick = { viewModel.setRgbMode(mode) },
                            label = { Text(mode.displayName) }
                        )
                    }
                }
                Text("App Theme", style = MaterialTheme.typography.labelMedium, color = LumiPurple)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeStyle.entries.forEach { t ->
                        FilterChip(
                            selected = prefs.themeStyle == t,
                            onClick = { viewModel.setThemeStyle(t) },
                            label = { Text(t.displayName) }
                        )
                    }
                }
            }
        }

        item {
            SettingsCard("Wallpaper Gallery") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WallpaperPreviewTile(
                        title = "Pearl",
                        drawableId = null,
                        selected = prefs.wallpaperStyle == WallpaperStyle.PURE_PEARL,
                        onClick = { viewModel.setWallpaperStyle(WallpaperStyle.PURE_PEARL) },
                        modifier = Modifier.weight(1f)
                    )
                    WallpaperPreviewTile(
                        title = "Lavender",
                        drawableId = R.drawable.img_wall_lavender_1796627624561,
                        selected = prefs.wallpaperStyle == WallpaperStyle.LAVENDER_SILK,
                        onClick = { viewModel.setWallpaperStyle(WallpaperStyle.LAVENDER_SILK) },
                        modifier = Modifier.weight(1f)
                    )
                    WallpaperPreviewTile(
                        title = "Prism",
                        drawableId = R.drawable.img_wall_prism_1796627624867,
                        selected = prefs.wallpaperStyle == WallpaperStyle.CYBER_PRISM,
                        onClick = { viewModel.setWallpaperStyle(WallpaperStyle.CYBER_PRISM) },
                        modifier = Modifier.weight(1f)
                    )
                    WallpaperPreviewTile(
                        title = "Sakura",
                        drawableId = R.drawable.img_wall_sakura_1796627626091,
                        selected = prefs.wallpaperStyle == WallpaperStyle.SAKURA_CLOUDS,
                        onClick = { viewModel.setWallpaperStyle(WallpaperStyle.SAKURA_CLOUDS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. AI Configuration: Gemini + ElevenLabs + Voice ID
        item {
            SettingsCard("AI Configuration (Gemini & ElevenLabs)") {
                Text("Gemini Status: $geminiStatus", style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("gemini-4-hydrogen", "gemini-3.8-flash").forEach { m ->
                        FilterChip(
                            selected = prefs.geminiModelId == m,
                            onClick = { viewModel.updatePreferences { it.copy(geminiModelId = m) } },
                            label = { Text(m) }
                        )
                    }
                }
                Button(onClick = { viewModel.testGeminiConnection() }) { Text("Test Gemini Connection") }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable ElevenLabs Voice", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = prefs.elevenLabsEnabled,
                        onCheckedChange = { en -> viewModel.updatePreferences { it.copy(elevenLabsEnabled = en) } }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = elevenVoiceInput,
                        onValueChange = { elevenVoiceInput = it },
                        label = { Text("Voice ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        val nextIdx = (ElevenLabsClient.PRESET_VOICES.indexOfFirst { it.voiceId == elevenVoiceInput } + 1) %
                            ElevenLabsClient.PRESET_VOICES.size
                        elevenVoiceInput = ElevenLabsClient.PRESET_VOICES[nextIdx].voiceId
                    }) { Text("Fill") }
                }
                OutlinedTextField(
                    value = elevenKeyInput,
                    onValueChange = { elevenKeyInput = it },
                    label = { Text("ElevenLabs API Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.testElevenLabsConnection(elevenKeyInput, elevenVoiceInput) }) {
                        Text("Connect ElevenLabs")
                    }
                    OutlinedButton(onClick = { viewModel.testNaturalVoice() }) { Text("Test Voice") }
                }
                Text(elevenStatus, style = MaterialTheme.typography.bodySmall)
            }
        }

        // 5. Quick Links for Owner Voice, Wake Word, Language, Accessibility, Permissions, Memory Vault, Privacy, Automation
        item {
            SettingsCard("System, Security & Shortcuts") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onNavigateRoute("automation_center") }) { Text("Owner Voice & Wake Word") }
                    OutlinedButton(onClick = { onNavigateRoute("language") }) { Text("Language") }
                    OutlinedButton(onClick = { onNavigateRoute("permissions") }) { Text("Permissions Center") }
                    OutlinedButton(onClick = { onNavigateRoute("memory_vault") }) { Text("Memory Vault") }
                    OutlinedButton(onClick = {
                        DeviceActionHelper.openSystemSettings(context, Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    }) { Text("Accessibility") }
                }

                Spacer(Modifier.height(6.dp))
                if (currentUser != null) {
                    Text("Signed in: ${currentUser?.email}", style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
                    OutlinedButton(onClick = {
                        signOutUser(credentialManager, scope) { authMsg = "Signed out cleanly." }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                } else {
                    GoogleSignInButton(
                        onAuthSuccess = { authMsg = "Signed in for Cloud Sync!" },
                        onAuthError = { authMsg = it }
                    )
                }
                authMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LumiPurple) }
            }
        }

        // 6. About LUMI AI & Creator AABIT BOSS
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, LumiPurple.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_lumi_logo_1796627624290),
                        contentDescription = "LUMI AI Logo",
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("LUMI AI", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = LumiCyan, modifier = Modifier.size(18.dp))
                        }
                        Text("Your World, Your Voice, Your AI.", style = MaterialTheme.typography.bodySmall, color = LumiPurple)
                        Text("I was created by AABIT BOSS.", style = MaterialTheme.typography.titleSmall, color = LumiPink)
                        Text("Package: com.lumi.ai • Android 12+", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, LavenderBorder),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun WallpaperPreviewTile(
    title: String,
    drawableId: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(92.dp),
        border = BorderStroke(2.dp, if (selected) LumiPurple else LavenderBorder),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFAF8FF)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (drawableId != null) {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentScale = ContentScale.Crop
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) LumiPurple else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}
