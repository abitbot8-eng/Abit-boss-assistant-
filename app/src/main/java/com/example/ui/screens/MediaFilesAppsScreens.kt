package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.example.service.LumiAccessibilityService
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LumiPink
import com.example.ui.theme.LumiPurple
import com.example.ui.theme.RoseAlert
import com.example.util.DeviceActionHelper
import com.example.util.ZipEntryPreview
import com.example.viewmodel.LumiViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubeAssistantScreen(viewModel: LumiViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val accSnap by LumiAccessibilityService.latestSnapshot.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var videoTitle by remember { mutableStateOf("") }
    var videoDesc by remember { mutableStateOf("") }
    var videoVisibility by remember { mutableStateOf("Unlisted / Private recommended first") }
    var ownerApproved by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("") }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
            ownerApproved = false
            statusMsg = "Video selected via Android Photo Picker."
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FeatureTopBar("YouTube Assistant", "Search, Playback, Accessibility & Assisted Upload", onBack)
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
                        Text("Search & Open YouTube", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Video or Channel query") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { DeviceActionHelper.openYouTube(context, searchQuery) }) {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (searchQuery.isBlank()) "Open YouTube" else "Search YouTube")
                            }
                            OutlinedButton(onClick = { DeviceActionHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Icon(Icons.Rounded.Pause, contentDescription = null)
                            }
                            OutlinedButton(onClick = { DeviceActionHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT) }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = null)
                            }
                            OutlinedButton(onClick = {
                                val ok = LumiAccessibilityService.instance?.scrollForward() == true
                                statusMsg = if (ok) "Scrolled feed." else "Enable Accessibility Service to scroll YouTube externally."
                            }) {
                                Text("Scroll")
                            }
                        }
                    }
                }
            }

            if (accSnap != null && accSnap!!.visibleTexts.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, LavenderBorder),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Visible Video Titles / Elements", style = MaterialTheme.typography.titleSmall)
                            Text(accSnap!!.visibleTexts.take(8).joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = {
                                viewModel.voiceEngine.speak(accSnap!!.visibleTexts.take(5).joinToString(", "), prefs)
                            }) { Text("Read Titles Aloud") }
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
                        Text("Assisted Video Upload Prep", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Select a video with the Android Photo Picker, draft metadata with Gemini, and review before opening YouTube's upload screen.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedButton(onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (selectedVideoUri == null) "Select Approved Video" else "Video Selected ✓")
                        }
                        OutlinedTextField(
                            value = videoTitle,
                            onValueChange = { videoTitle = it },
                            label = { Text("Video Title") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = videoDesc,
                            onValueChange = { videoDesc = it },
                            label = { Text("Video Description & Tags") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(onClick = {
                            scope.launch {
                                val topic = videoTitle.ifBlank { searchQuery.ifBlank { "AI & Tech Showcase" } }
                                val res = viewModel.generateQuickAssist(
                                    "Generate a catchy YouTube video description and 5 hashtags for a video titled: $topic"
                                )
                                res.onSuccess { videoDesc = it }.onFailure { statusMsg = it.localizedMessage ?: "Failed" }
                            }
                        }) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Draft Description with Gemini")
                        }
                        Text("Upload Option: $videoVisibility", style = MaterialTheme.typography.bodySmall, color = LumiPurple)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = ownerApproved, onCheckedChange = { ownerApproved = it })
                            Text("Owner Approval: I confirm publishing details in YouTube.", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            enabled = selectedVideoUri != null && ownerApproved && videoTitle.isNotBlank(),
                            onClick = {
                                selectedVideoUri?.let { uri ->
                                    val launched = DeviceActionHelper.shareVideoToYouTube(context, uri, videoTitle, videoDesc)
                                    statusMsg = if (launched) "Opened YouTube upload sheet for final publish." else "Could not open YouTube."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoseAlert),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Send to YouTube Upload")
                        }
                        if (statusMsg.isNotBlank()) {
                            Text(statusMsg, style = MaterialTheme.typography.bodySmall, color = LumiPurple)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FileManagerScreen(viewModel: LumiViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var fileSummary by remember { mutableStateOf("") }
    var zipEntries by remember { mutableStateOf<List<ZipEntryPreview>>(emptyList()) }
    var statusText by remember { mutableStateOf("Pick any document, code file, or ZIP using Android SAF.") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedFileUri = uri
            statusText = "Selected: ${uri.lastPathSegment}"
            val textContent = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(3000) }
            }.getOrNull()
            if (!textContent.isNullOrBlank()) {
                fileSummary = textContent.take(600)
            }
        }
    }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val res = DeviceActionHelper.inspectAndExtractZip(context, uri)
            res.onSuccess { (entries, outDir) ->
                zipEntries = entries
                statusText = "Extracted ${entries.size} files to ${outDir.name}"
            }.onFailure {
                statusText = it.localizedMessage ?: "ZIP extraction failed"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FeatureTopBar("File Manager", "SAF Scoped Files, ZIP Extractor & Downloads", onBack)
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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(statusText, style = MaterialTheme.typography.bodyMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Pick File")
                            }
                            OutlinedButton(onClick = { zipPicker.launch(arrayOf("application/zip", "*/*")) }) {
                                Icon(Icons.Rounded.FolderZip, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Extract ZIP")
                            }
                            OutlinedButton(
                                enabled = selectedFileUri != null,
                                onClick = {
                                    selectedFileUri?.let { uri ->
                                        val res = DeviceActionHelper.copyFileToDownloads(context, uri, "lumi_export_${System.currentTimeMillis()}")
                                        statusText = res.getOrElse { it.localizedMessage ?: "Copy failed" }
                                    }
                                }
                            ) {
                                Text("Copy to Downloads")
                            }
                            OutlinedButton(
                                enabled = fileSummary.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        val res = viewModel.generateQuickAssist("Summarize this file content concisely:\n$fileSummary")
                                        fileSummary = res.getOrElse { it.localizedMessage ?: "Error" }
                                    }
                                }
                            ) { Text("AI Summarize") }
                        }
                    }
                }
            }

            if (fileSummary.isNotBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, LavenderBorder),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(fileSummary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
                    }
                }
            }

            items(zipEntries) { entry ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${if (entry.isDirectory) "📁" else "📄"} ${entry.name}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${entry.sizeBytes} B", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun AppManagerScreen(viewModel: LumiViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("") }
    val filtered = remember(apps, filter) {
        if (filter.isBlank()) apps else apps.filter {
            it.label.contains(filter, ignoreCase = true) || it.packageName.contains(filter, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FeatureTopBar("App Manager", "Launch & Inspect Installed Apps (${apps.size})", onBack)
        OutlinedTextField(
            value = filter,
            onValueChange = { filter = it },
            label = { Text("Search apps...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("app_manager_search")
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = LumiPurple)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.titleSmall)
                            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { DeviceActionHelper.openAppDetailsSettings(context, app.packageName) }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "App Info")
                        }
                        Button(onClick = { DeviceActionHelper.launchApp(context, app.packageName) }) {
                            Text("Open")
                        }
                    }
                }
            }
        }
    }
}
