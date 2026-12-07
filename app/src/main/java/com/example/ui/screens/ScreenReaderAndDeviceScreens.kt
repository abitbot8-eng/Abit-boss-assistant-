package com.example.ui.screens

import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.GoogleSignInButton
import com.example.data.local.LocalMemoryEntity
import com.example.model.LumiLanguage
import com.example.service.LumiAccessibilityService
import com.example.service.LumiNotificationListenerService
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LumiCyan
import com.example.ui.theme.LumiPink
import com.example.ui.theme.LumiPurple
import com.example.ui.theme.RoseAlert
import com.example.util.DeviceActionHelper
import com.example.viewmodel.LumiViewModel
import kotlinx.coroutines.launch

@Composable
fun FeatureTopBar(title: String, subtitle: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("feature_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenReaderScreen(viewModel: LumiViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val accConnected by LumiAccessibilityService.isConnected.collectAsStateWithLifecycle()
    val snapshot by LumiAccessibilityService.latestSnapshot.collectAsStateWithLifecycle()
    val notifications by LumiNotificationListenerService.notifications.collectAsStateWithLifecycle()

    var summaryOutput by remember { mutableStateOf("") }
    var isSummarizing by remember { mutableStateOf(false) }

    val screenshotPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isSummarizing = true
                val bmp = DeviceActionHelper.loadScaledBitmap(context, uri)
                if (bmp != null) {
                    val res = viewModel.analyzeVisionImage(
                        bmp,
                        "Perform OCR and explain all visible UI elements, buttons, and important information clearly."
                    )
                    summaryOutput = res.getOrElse { it.localizedMessage ?: "OCR failed" }
                } else {
                    summaryOutput = "Could not load selected image."
                }
                isSummarizing = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FeatureTopBar("Screen Reader", "Accessibility UI Inspection & OCR", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (accConnected) "Accessibility Service: ACTIVE" else "Accessibility Service: NOT ENABLED",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (accConnected) EmeraldReady else RoseAlert
                        )
                        Text(
                            "Reads accessible screen text, describes buttons, summarizes notifications, and analyzes selected screenshots via Gemini Vision.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                DeviceActionHelper.openSystemSettings(context, Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            }) {
                                Icon(Icons.Rounded.AccessibilityNew, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Accessibility Settings")
                            }
                            Button(onClick = {
                                val snap = LumiAccessibilityService.instance?.captureCurrentScreen()
                                if (snap != null) {
                                    scope.launch {
                                        isSummarizing = true
                                        val res = viewModel.generateQuickAssist(
                                            "Summarize this Android screen from package ${snap.packageName}. Visible text: ${snap.visibleTexts.joinToString(" | ")}. Buttons: ${snap.clickableLabels.joinToString(", ")}"
                                        )
                                        summaryOutput = res.getOrElse { it.localizedMessage ?: "Summary failed" }
                                        isSummarizing = false
                                    }
                                } else {
                                    summaryOutput = "Enable LUMI AI Screen Reader in Accessibility Settings first to inspect active windows."
                                }
                            }) {
                                Text("Read & Summarize Screen")
                            }
                            OutlinedButton(onClick = {
                                screenshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }) {
                                Text("OCR Screenshot")
                            }
                        }
                    }
                }
            }

            if (isSummarizing) {
                item { CircularProgressIndicator() }
            }

            if (summaryOutput.isNotBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, LumiCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Screen Reader Summary", style = MaterialTheme.typography.titleSmall, color = LumiPurple)
                            Text(summaryOutput, style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(onClick = { viewModel.voiceEngine.speak(summaryOutput, prefs) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Read Aloud")
                            }
                        }
                    }
                }
            }

            snapshot?.let { snap ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, LavenderBorder),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Visible UI Buttons (${snap.clickableLabels.size})", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                snap.clickableLabels.take(12).forEach { label ->
                                    AssistChip(onClick = {
                                        viewModel.voiceEngine.speak("Button: $label", prefs)
                                    }, label = { Text(label) })
                                }
                            }
                            Text("Captured Text:", style = MaterialTheme.typography.titleSmall)
                            Text(snap.visibleTexts.joinToString(" • ").ifBlank { "None" }, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Permitted Notifications (${notifications.size})", style = MaterialTheme.typography.titleSmall)
                        if (notifications.isEmpty()) {
                            Text("No active notifications captured. Enable Notification Listener if needed.", style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = {
                                DeviceActionHelper.openSystemSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            }) {
                                Text("Open Notification Access")
                            }
                        } else {
                            notifications.forEach { n ->
                                Text("• ${n.title}: ${n.text}", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = {
                                val text = notifications.take(5).joinToString(". ") { "${it.title} says ${it.text}" }
                                viewModel.voiceEngine.speak(text, prefs)
                            }) {
                                Text("Read Notifications Aloud")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MemoryVaultScreen(viewModel: LumiViewModel, onBack: () -> Unit) {
    val memories by viewModel.localMemories.collectAsStateWithLifecycle()
    val cloudMemories by viewModel.cloudMemories.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    var showDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<LocalMemoryEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Personal") }
    var pinned by remember { mutableStateOf(false) }
    var authMsg by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        FeatureTopBar("Memory Vault", "User-approved local & cloud memories", onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (currentUser != null) "Cloud Synced (${currentUser?.email})" else "Local Vault Active (Sign in to sync to Cloud)",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (currentUser != null) EmeraldReady else LumiPurple
                        )
                        if (currentUser == null) {
                            GoogleSignInButton(
                                onAuthSuccess = { authMsg = "Cloud Memory Vault synced!" },
                                onAuthError = { authMsg = it }
                            )
                        }
                        authMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LumiPurple) }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                editingItem = null
                                title = ""
                                content = ""
                                category = "Personal"
                                pinned = false
                                showDialog = true
                            }, modifier = Modifier.testTag("add_memory_button")) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add Memory")
                            }
                            OutlinedButton(
                                onClick = { viewModel.clearAllMemories() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseAlert)
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Clear All")
                            }
                        }
                    }
                }
            }

            if (memories.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, LavenderBorder),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("No saved memories yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "LUMI only stores memories you explicitly approve and add here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(memories, key = { it.id }) { mem ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, if (mem.pinned) LumiPink else LavenderBorder),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (mem.pinned) Icons.Rounded.PushPin else Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    tint = if (mem.pinned) LumiPink else LumiPurple
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(mem.title, style = MaterialTheme.typography.titleSmall)
                                    Text(mem.category, style = MaterialTheme.typography.labelSmall, color = LumiPurple)
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingItem = mem
                                    title = mem.title
                                    content = mem.content
                                    category = mem.category
                                    pinned = mem.pinned
                                    showDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit memory")
                                }
                                IconButton(onClick = { viewModel.deleteLocalMemory(mem.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete memory", tint = RoseAlert)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(mem.content, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (cloudMemories.isNotEmpty()) {
                item {
                    Text("Cloud Vault Records (${cloudMemories.size})", style = MaterialTheme.typography.titleSmall, color = LumiPurple)
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingItem == null) "Add Approved Memory" else "Edit Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Memory Content") }, minLines = 3)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                        Text("Pin memory")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        editingItem?.let { old -> viewModel.deleteLocalMemory(old.id) }
                        viewModel.addMemory(title, content, category, pinned)
                        showDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun LanguageScreen(viewModel: LumiViewModel, onBack: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        FeatureTopBar("Multilingual Engine", "English • Hindi • Nepali • Hinglish", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(LumiLanguage.entries) { lang ->
                val selected = prefs.language == lang
                Card(
                    onClick = { viewModel.setLanguage(lang) },
                    colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFFF3EEFF) else Color.White),
                    border = BorderStroke(1.5.dp, if (selected) LumiPurple else LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(lang.displayName, style = MaterialTheme.typography.titleMedium)
                            Text("${lang.nativeHint} • Locale: ${lang.bcp47}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (selected) {
                            Text("ACTIVE", style = MaterialTheme.typography.labelMedium, color = LumiPurple)
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Voice Language Switching Commands", style = MaterialTheme.typography.titleSmall)
                        Text("• \"LUMI, Hindi mein baat karo.\"")
                        Text("• \"LUMI, speak English.\"")
                        Text("• \"LUMI, Nepali mein bolo.\"")
                        Text("• \"LUMI, switch to Hinglish.\"")
                        Spacer(Modifier.height(6.dp))
                        Button(onClick = { viewModel.testNaturalVoice() }) {
                            Text("Test Selected Language Voice")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceControlScreen(viewModel: LumiViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val accConnected by LumiAccessibilityService.isConnected.collectAsStateWithLifecycle()
    val notifConnected by LumiNotificationListenerService.isConnected.collectAsStateWithLifecycle()
    var feedback by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        FeatureTopBar("Device Control", "Android Automation & Media Controls", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Automation Services Status", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "• Accessibility Control: ${if (accConnected) "Connected" else "Disabled in System Settings"}",
                            color = if (accConnected) EmeraldReady else RoseAlert
                        )
                        Text(
                            "• Notification Listener: ${if (notifConnected) "Connected" else "Disabled in System Settings"}",
                            color = if (notifConnected) EmeraldReady else RoseAlert
                        )
                        Text(
                            "LUMI strictly respects Android security boundaries and never bypasses lock screens, passwords, or banking apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                DeviceActionHelper.openSystemSettings(context, Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            }) { Text("Accessibility") }
                            OutlinedButton(onClick = {
                                DeviceActionHelper.openSystemSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            }) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Notifications")
                            }
                            OutlinedButton(onClick = {
                                DeviceActionHelper.openSystemSettings(context, Settings.ACTION_SETTINGS)
                            }) { Text("System Settings") }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Media Playback & Volume", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { DeviceActionHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous")
                            }
                            Button(onClick = { DeviceActionHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play/Pause")
                                Icon(Icons.Rounded.Pause, contentDescription = null)
                            }
                            OutlinedButton(onClick = { DeviceActionHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT) }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { DeviceActionHelper.adjustVolume(context, android.media.AudioManager.ADJUST_LOWER) }) {
                                Icon(Icons.Rounded.VolumeDown, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Vol -")
                            }
                            OutlinedButton(onClick = { DeviceActionHelper.adjustVolume(context, android.media.AudioManager.ADJUST_RAISE) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Vol +")
                            }
                        }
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
                        Text("Accessibility Navigation Actions", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                val ok = LumiAccessibilityService.instance?.scrollForward() == true
                                feedback = if (ok) "Scrolled active screen." else "Enable Accessibility Service to scroll."
                            }) { Text("Scroll Forward") }
                            OutlinedButton(onClick = {
                                val ok = LumiAccessibilityService.instance?.navigateBack() == true
                                feedback = if (ok) "Triggered Back." else "Enable Accessibility Service first."
                            }) { Text("Global Back") }
                            OutlinedButton(onClick = {
                                val ok = LumiAccessibilityService.instance?.navigateHome() == true
                                feedback = if (ok) "Navigated Home." else "Enable Accessibility Service first."
                            }) { Text("Global Home") }
                        }
                        if (feedback.isNotBlank()) {
                            Text(feedback, style = MaterialTheme.typography.bodySmall, color = LumiPurple)
                        }
                    }
                }
            }
        }
    }
}
