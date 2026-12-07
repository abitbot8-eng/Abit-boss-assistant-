package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LumiCyan
import com.example.ui.theme.LumiPink
import com.example.ui.theme.LumiPurple
import com.example.util.DeviceActionHelper
import com.example.viewmodel.LumiViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodingAssistantScreen(viewModel: LumiViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val languages = listOf("Kotlin", "Java", "Python", "HTML", "CSS", "JavaScript", "Android/Gradle")
    val tasks = listOf("Generate Code", "Explain Code", "Debug Gradle Error", "Organize Project")

    var selectedLang by remember { mutableStateOf("Kotlin") }
    var selectedTask by remember { mutableStateOf("Generate Code") }
    var promptInput by remember { mutableStateOf("") }
    var codeContext by remember { mutableStateOf("") }
    var aiOutput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var zipStatus by remember { mutableStateOf("") }
    val termuxInstalled = remember { DeviceActionHelper.isTermuxInstalled(context) }

    val zipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val res = DeviceActionHelper.inspectAndExtractZip(context, uri)
            res.onSuccess { (entries, outDir) ->
                val listing = entries.take(30).joinToString("\n") { "${if (it.isDirectory) "[DIR]" else "[FILE]"} ${it.name}" }
                zipStatus = "Extracted ${entries.size} entries to ${outDir.name}"
                codeContext = "Extracted ZIP structure:\n$listing"
            }.onFailure {
                zipStatus = it.localizedMessage ?: "Failed to extract ZIP"
            }
        }
    }

    val apkExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val res = DeviceActionHelper.copyFileToDownloads(context, uri, "lumi_build_output_${System.currentTimeMillis()}.apk")
            zipStatus = res.getOrElse { it.localizedMessage ?: "Export failed" }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FeatureTopBar("Coding Assistant", "Multi-Language AI, ZIP & Termux Bridge", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    languages.forEach { lang ->
                        FilterChip(selected = selectedLang == lang, onClick = { selectedLang = lang }, label = { Text(lang) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tasks.forEach { t ->
                        FilterChip(selected = selectedTask == t, onClick = { selectedTask = t }, label = { Text(t) })
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    label = { Text("Describe what to build, explain, or debug") },
                    modifier = Modifier.fillMaxWidth().testTag("coding_prompt_input"),
                    minLines = 2
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = codeContext,
                    onValueChange = { codeContext = it },
                    label = { Text("Optional Code / Gradle Log / Project Files") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (promptInput.isNotBlank()) {
                            scope.launch {
                                isLoading = true
                                val res = viewModel.runCodingQuery(selectedLang, selectedTask, promptInput, codeContext)
                                aiOutput = res.getOrElse { it.localizedMessage ?: "Coding request failed" }
                                isLoading = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("coding_run_button")
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Run Coding Assistant")
                }
            }

            if (isLoading) {
                item { CircularProgressIndicator() }
            }

            if (aiOutput.isNotBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, LavenderBorder),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("LUMI Code Output", style = MaterialTheme.typography.titleSmall, color = LumiPurple)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = aiOutput,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
                            )
                        }
                    }
                }
            }

            // Termux & ZIP Bridge
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LavenderBorder),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = LumiPink)
                            Spacer(Modifier.width(8.dp))
                            Text("Termux & Project Build Bridge", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = if (termuxInstalled) {
                                "Termux detected. Use SAF to pick ZIPs or copy authorized APK outputs to Downloads."
                            } else {
                                "Termux is not installed. Android isolates Termux private storage; LUMI only accesses user-selected SAF files."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { zipLauncher.launch(arrayOf("application/zip", "*/*")) }) {
                                Icon(Icons.Rounded.FolderZip, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Extract ZIP")
                            }
                            OutlinedButton(onClick = { apkExportLauncher.launch(arrayOf("*/*")) }) {
                                Text("Copy APK to Downloads")
                            }
                            OutlinedButton(
                                enabled = termuxInstalled,
                                onClick = { DeviceActionHelper.launchApp(context, "com.termux") }
                            ) {
                                Text("Open Termux")
                            }
                        }
                        if (zipStatus.isNotBlank()) {
                            Text(zipStatus, style = MaterialTheme.typography.bodySmall, color = LumiPurple)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCameraScreen(viewModel: LumiViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var hasCameraPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasCameraPerm = it
    }

    val modes = listOf(
        "Object Recognition",
        "Text / OCR",
        "QR & Barcode",
        "Document Scan",
        "Translate",
        "Scene Description"
    )
    var selectedMode by remember { mutableStateOf(modes.first()) }
    var visionResult by remember { mutableStateOf("") }
    var isAnalyzing by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                isAnalyzing = true
                val bmp = DeviceActionHelper.loadScaledBitmap(context, uri)
                if (bmp != null) {
                    val prompt = buildVisionPrompt(selectedMode, prefs.language.displayName)
                    visionResult = viewModel.analyzeVisionImage(bmp, prompt)
                        .getOrElse { it.localizedMessage ?: "Vision error" }
                }
                isAnalyzing = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FeatureTopBar("AI Camera", "CameraX + Gemini Multimodal Vision", onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    modes.forEach { mode ->
                        FilterChip(selected = selectedMode == mode, onClick = { selectedMode = mode }, label = { Text(mode) })
                    }
                }
            }

            item {
                if (hasCameraPerm) {
                    val previewView = remember { PreviewView(context) }
                    DisposableEffect(lifecycleOwner) {
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                        val executor = ContextCompat.getMainExecutor(context)
                        cameraProviderFuture.addListener({
                            val provider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                            val capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                            imageCapture = capture
                            runCatching {
                                provider.unbindAll()
                                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                            }
                        }, executor)
                        onDispose {
                            runCatching { cameraProviderFuture.get().unbindAll() }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                    }
                } else {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, LavenderBorder),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Camera permission is required for live CameraX preview.", style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = { camPermLauncher.launch(Manifest.permission.CAMERA) }) {
                                Text("Grant Camera Permission")
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        enabled = hasCameraPerm && imageCapture != null && !isAnalyzing,
                        onClick = {
                            val cap = imageCapture ?: return@Button
                            isAnalyzing = true
                            cap.takePicture(
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        val bmp = imageProxyToScaledBitmap(image)
                                        image.close()
                                        scope.launch {
                                            val prompt = buildVisionPrompt(selectedMode, prefs.language.displayName)
                                            visionResult = viewModel.analyzeVisionImage(bmp, prompt)
                                                .getOrElse { it.localizedMessage ?: "Vision error" }
                                            isAnalyzing = false
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        isAnalyzing = false
                                        visionResult = exception.localizedMessage ?: "Capture failed"
                                    }
                                }
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("camera_capture_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Capture & Analyze")
                    }

                    OutlinedButton(
                        enabled = !isAnalyzing,
                        onClick = {
                            galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                }
            }

            if (isAnalyzing) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator()
                        Spacer(Modifier.width(10.dp))
                        Text("Analyzing with Gemini Vision...")
                    }
                }
            }

            if (visionResult.isNotBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, LumiCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("$selectedMode Result", style = MaterialTheme.typography.titleSmall, color = LumiPurple)
                            Text(visionResult, style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(onClick = { viewModel.voiceEngine.speak(visionResult, prefs) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Speak Result")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildVisionPrompt(mode: String, targetLang: String): String = when (mode) {
    "Object Recognition" -> "Identify all main objects in this image concisely with confidence context."
    "Text / OCR" -> "Extract all visible printed or handwritten text accurately."
    "QR & Barcode" -> "Decode or read any visible QR code, barcode, or link/code text in this image."
    "Document Scan" -> "Summarize this document, extract key fields, dates, totals, and clean text."
    "Translate" -> "Extract all visible text and translate it naturally into $targetLang."
    else -> "Describe this scene clearly and warmly in 2-4 sentences."
}

private fun imageProxyToScaledBitmap(image: ImageProxy): Bitmap {
    val raw = image.toBitmap()
    val matrix = Matrix().apply { postRotate(image.imageInfo.rotationDegrees.toFloat()) }
    val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    val maxDim = 960
    val scale = minOf(maxDim.toFloat() / rotated.width, maxDim.toFloat() / rotated.height, 1f)
    return if (scale < 1f) {
        Bitmap.createScaledBitmap(rotated, (rotated.width * scale).toInt(), (rotated.height * scale).toInt(), true)
    } else {
        rotated
    }
}
