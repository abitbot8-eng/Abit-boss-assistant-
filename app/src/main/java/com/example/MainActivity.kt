package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.attemptAutoSignIn
import com.example.firebase.configureAppCheck
import com.example.model.AppThemeStyle
import com.example.model.AssistantStatus
import com.example.model.WallpaperStyle
import com.example.ui.components.RgbEdgeLightingOverlay
import com.example.ui.screens.AiCameraScreen
import com.example.ui.screens.AppManagerScreen
import com.example.ui.screens.AutomationAndMessagingScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CodingAssistantScreen
import com.example.ui.screens.DeviceControlScreen
import com.example.ui.screens.EmergencyCenterScreen
import com.example.ui.screens.FeatureTopBar
import com.example.ui.screens.FileManagerScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LanguageScreen
import com.example.ui.screens.MemoryVaultScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionsPage
import com.example.ui.screens.ScreenReaderScreen
import com.example.ui.screens.SettingsHubScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.screens.VoiceCallScreen
import com.example.ui.screens.YouTubeAssistantScreen
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LumiAiTheme
import com.example.ui.theme.LumiCyan
import com.example.ui.theme.LumiPink
import com.example.ui.theme.LumiPurple
import com.example.viewmodel.LumiViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // App Check MUST initialize before ViewModel or any Firebase AI / Firestore calls
        configureAppCheck(this, intent)

        setContent {
            val lumiViewModel: LumiViewModel = viewModel()
            LumiAppRoot(viewModel = lumiViewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}

@Composable
fun LumiAppRoot(viewModel: LumiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        val credentialManager = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    LumiAiTheme(themeStyle = prefs.themeStyle) {
        if (!prefs.onboardingCompleted) {
            OnboardingScreen(
                viewModel = viewModel,
                onCompleted = {
                    viewModel.updatePreferences { it.copy(onboardingCompleted = true, termsAccepted = true) }
                }
            )
        } else {
            LumiMainShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun LumiMainShell(viewModel: LumiViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val status by viewModel.assistantStatus.collectAsStateWithLifecycle()
    val speakAmp by viewModel.voiceEngine.speakingAmplitude.collectAsStateWithLifecycle()
    val listenAmp by viewModel.voiceEngine.listeningAmplitude.collectAsStateWithLifecycle()
    val voiceCallActive by viewModel.voiceCallActive.collectAsStateWithLifecycle()
    val toastBanner by viewModel.toastBanner.collectAsStateWithLifecycle()
    val pendingNavRoute by viewModel.pendingNavRoute.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(toastBanner) {
        if (toastBanner != null) {
            delay(3600)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(pendingNavRoute) {
        val target = pendingNavRoute
        if (!target.isNullOrBlank()) {
            viewModel.consumePendingNavRoute()
            navController.navigate(target) { launchSingleTop = true }
        }
    }

    fun navigateSingleTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateFeature(route: String) {
        if (route == "voice_call") {
            navController.navigate("voice_call") { launchSingleTop = true }
        } else {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    val primaryTabs = setOf("home", "chat", "settings", "updates")
    val showBottomBar = currentRoute in primaryTabs
    val activeAmp = maxOf(speakAmp, listenAmp)
    val rgbActive = status == AssistantStatus.SPEAKING ||
        status == AssistantStatus.LISTENING ||
        status == AssistantStatus.THINKING ||
        voiceCallActive

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentRoute != "voice_call",
        drawerContent = {
            LumiDrawerContent(
                ownerName = prefs.ownerName,
                onNavigate = { route ->
                    scope.launch { drawerState.close() }
                    if (route in primaryTabs) navigateSingleTop(route) else navigateFeature(route)
                },
                onReplayOnboarding = {
                    scope.launch { drawerState.close() }
                    viewModel.updatePreferences { it.copy(onboardingCompleted = false) }
                }
            )
        }
    ) {
        RgbEdgeLightingOverlay(
            isActive = rgbActive,
            amplitude = activeAmp,
            mode = prefs.rgbLightingMode
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Wallpaper & pearl/aurora backdrop
                LumiWallpaperBackdrop(
                    wallpaperStyle = prefs.wallpaperStyle,
                    themeStyle = prefs.themeStyle
                )

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showBottomBar) {
                            LumiBottomBar(
                                currentRoute = currentRoute,
                                voiceCallActive = voiceCallActive,
                                onSelectTab = { tab -> navigateSingleTop(tab) },
                                onOpenMic = { navController.navigate("voice_call") { launchSingleTop = true } }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .statusBarsPadding()
                            .imePadding()
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = "home"
                        ) {
                            composable("home") {
                                HomeDashboardScreen(
                                    viewModel = viewModel,
                                    onOpenMenu = { scope.launch { drawerState.open() } },
                                    onOpenSettings = { navigateSingleTop("settings") },
                                    onOpenVoiceCall = { navController.navigate("voice_call") { launchSingleTop = true } },
                                    onNavigateFeature = { featureRoute -> navigateFeature(featureRoute) }
                                )
                            }
                            composable("chat") {
                                ChatScreen(
                                    viewModel = viewModel,
                                    onOpenVoiceCall = { navController.navigate("voice_call") { launchSingleTop = true } }
                                )
                            }
                            composable("voice_call") {
                                VoiceCallScreen(
                                    viewModel = viewModel,
                                    onCollapse = { navController.popBackStack() },
                                    onEnded = { navController.popBackStack() }
                                )
                            }
                            composable("settings") {
                                SettingsHubScreen(
                                    viewModel = viewModel,
                                    onNavigateRoute = { route -> navigateFeature(route) }
                                )
                            }
                            composable("updates") {
                                UpdatesScreen(viewModel = viewModel)
                            }
                            composable("permissions") {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    FeatureTopBar("Permissions Center", "Android Runtime & Service Access") {
                                        navController.popBackStack()
                                    }
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        PermissionsPage()
                                    }
                                }
                            }
                            composable("screen_reader") {
                                ScreenReaderScreen(viewModel = viewModel) { navController.popBackStack() }
                            }
                            composable("memory_vault") {
                                MemoryVaultScreen(viewModel = viewModel) { navController.popBackStack() }
                            }
                            composable("language") {
                                LanguageScreen(viewModel = viewModel) { navController.popBackStack() }
                            }
                            composable("device_control") {
                                DeviceControlScreen(viewModel = viewModel) { navController.popBackStack() }
                            }
                            composable("coding_assistant") {
                                CodingAssistantScreen(viewModel = viewModel) { navController.popBackStack() }
                            }
                            composable("ai_camera") {
                                AiCameraScreen(viewModel = viewModel) { navController.popBackStack() }
                            }
                            composable("youtube_assistant") {
                                YouTubeAssistantScreen(viewModel = viewModel) { navController.popBackStack() }
                            }
                            composable("file_manager") {
                                FileManagerScreen(viewModel = viewModel) { navController.popBackStack() }
                            }
                            composable("app_manager") {
                                AppManagerScreen(viewModel = viewModel) { navController.popBackStack() }
                            }
                            composable("automation_center") {
                                AutomationAndMessagingScreen(viewModel = viewModel) { navController.popBackStack() }
                            }
                            composable("emergency_center") {
                                EmergencyCenterScreen(viewModel = viewModel) { navController.popBackStack() }
                            }
                        }

                        // Collapsed live call indicator pill
                        AnimatedVisibility(
                            visible = voiceCallActive && currentRoute != "voice_call",
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 64.dp)
                        ) {
                            Surface(
                                onClick = { navController.navigate("voice_call") { launchSingleTop = true } },
                                shape = RoundedCornerShape(50),
                                color = LumiPurple,
                                shadowElevation = 8.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = LumiCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Voice Call Active • Tap to Return",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Non-blocking toast banner
                        AnimatedVisibility(
                            visible = toastBanner != null,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, LumiPink.copy(alpha = 0.6f)),
                                shadowElevation = 8.dp
                            ) {
                                Text(
                                    text = toastBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LumiWallpaperBackdrop(
    wallpaperStyle: WallpaperStyle,
    themeStyle: AppThemeStyle
) {
    val drawableRes = when (wallpaperStyle) {
        WallpaperStyle.PURE_PEARL -> null
        WallpaperStyle.LAVENDER_SILK -> R.drawable.img_wall_lavender_1796627624561
        WallpaperStyle.CYBER_PRISM -> R.drawable.img_wall_prism_1796627624867
        WallpaperStyle.SAKURA_CLOUDS -> R.drawable.img_wall_sakura_1796627626091
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (drawableRes != null) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.background.copy(
                            alpha = if (themeStyle == AppThemeStyle.CUTE_PEARL) 0.72f else 0.78f
                        )
                    )
            )
        } else {
            val gradientColors = if (themeStyle == AppThemeStyle.CUTE_PEARL) {
                listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFF8F5FF),
                    Color(0xFFFDF2F8).copy(alpha = 0.6f)
                )
            } else {
                listOf(
                    Color(0xFF0E0B1D),
                    Color(0xFF171230),
                    Color(0xFF1F163D)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(gradientColors))
            )
        }
    }
}

@Composable
private fun LumiBottomBar(
    currentRoute: String,
    voiceCallActive: Boolean,
    onSelectTab: (String) -> Unit,
    onOpenMic: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "micOrbGlow")
    val pulse by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "micPulse"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = "HOME",
                    icon = Icons.Rounded.Home,
                    selected = currentRoute == "home",
                    testTag = "nav_home",
                    onClick = { onSelectTab("home") }
                )
                BottomNavItem(
                    label = "CHAT",
                    icon = Icons.Rounded.ChatBubble,
                    selected = currentRoute == "chat",
                    testTag = "nav_chat",
                    onClick = { onSelectTab("chat") }
                )

                // Spacer reserved under the elevated central Mic button
                Spacer(modifier = Modifier.width(68.dp))

                BottomNavItem(
                    label = "SETTINGS",
                    icon = Icons.Rounded.Settings,
                    selected = currentRoute == "settings",
                    testTag = "nav_settings",
                    onClick = { onSelectTab("settings") }
                )
                BottomNavItem(
                    label = "UPDATES",
                    icon = Icons.Rounded.Star,
                    selected = currentRoute == "updates",
                    testTag = "nav_updates",
                    onClick = { onSelectTab("updates") }
                )
            }
        }

        // Elevated Center Microphone Orb with Pink-Purple RGB Glow
        Box(
            modifier = Modifier
                .offset(y = (-14).dp)
                .scale(if (voiceCallActive) pulse else 1f)
                .size(68.dp)
                .shadow(16.dp, CircleShape, ambientColor = LumiPink, spotColor = LumiPurple)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(LumiPink, LumiPurple, LumiCyan)
                    )
                )
                .clickable(onClick = onOpenMic)
                .testTag("nav_microphone_orb"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.25f), Color.Transparent)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Microphone Voice Call",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val tint = if (selected) LumiPurple else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint
        )
    }
}

@Composable
private fun LumiDrawerContent(
    ownerName: String,
    onNavigate: (String) -> Unit,
    onReplayOnboarding: () -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.width(300.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.img_lumi_icon_custom),
                    contentDescription = "LUMI AI",
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("LUMI AI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (ownerName.isBlank()) "Created by AABIT BOSS" else "Owner: $ownerName",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumiPurple
                    )
                }
            }
            HorizontalDivider(color = LavenderBorder)

            NavigationDrawerItem(
                label = { Text("Voice Call Interface") },
                icon = { Icon(Icons.Rounded.Call, contentDescription = null) },
                selected = false,
                onClick = { onNavigate("voice_call") }
            )
            NavigationDrawerItem(
                label = { Text("AI Chat") },
                icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                selected = false,
                onClick = { onNavigate("chat") }
            )
            NavigationDrawerItem(
                label = { Text("Permissions Center") },
                icon = { Icon(Icons.Rounded.Security, contentDescription = null) },
                selected = false,
                onClick = { onNavigate("permissions") }
            )
            NavigationDrawerItem(
                label = { Text("Setup Wizard (Onboarding)") },
                icon = { Icon(Icons.Rounded.Replay, contentDescription = null) },
                selected = false,
                onClick = onReplayOnboarding
            )

            HorizontalDivider(color = LavenderBorder, modifier = Modifier.padding(vertical = 4.dp))
            Text("ALL FEATURES", style = MaterialTheme.typography.labelSmall, color = LumiPurple, modifier = Modifier.padding(horizontal = 12.dp))

            val quickFeatures = listOf(
                "screen_reader" to "Screen Reader",
                "memory_vault" to "Memory Vault",
                "language" to "Language Switcher",
                "device_control" to "Device Control",
                "coding_assistant" to "Coding Assistant",
                "ai_camera" to "AI Camera",
                "youtube_assistant" to "YouTube Assistant",
                "file_manager" to "File Manager",
                "app_manager" to "App Manager",
                "automation_center" to "Automation & SMS",
                "emergency_center" to "Emergency Center"
            )
            quickFeatures.forEach { (route, title) ->
                NavigationDrawerItem(
                    label = { Text(title) },
                    selected = false,
                    onClick = { onNavigate(route) }
                )
            }
        }
    }
}
