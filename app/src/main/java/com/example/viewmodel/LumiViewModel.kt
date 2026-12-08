package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.media.AudioManager
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.FirestoreRepository
import com.example.data.LumiAiRepository
import com.example.data.PreferencesRepository
import com.example.data.WeatherRepository
import com.example.data.local.LocalChatEntity
import com.example.data.local.LocalEmergencyContactEntity
import com.example.data.local.LocalMemoryEntity
import com.example.data.local.LumiDatabase
import com.example.model.AppThemeStyle
import com.example.model.AssistantStatus
import com.example.model.AvatarMode
import com.example.model.CharacterStyle
import com.example.model.EmergencyContact
import com.example.model.LumiEmotion
import com.example.model.LumiLanguage
import com.example.model.LumiPreferences
import com.example.model.MemoryItem
import com.example.model.RgbLightingMode
import com.example.model.UserProfile
import com.example.model.VoiceStyle
import com.example.model.WallpaperStyle
import com.example.model.WeatherState
import com.example.service.LumiAccessibilityService
import com.example.service.LumiVoiceForegroundService
import com.example.util.DeviceActionHelper
import com.example.util.InstalledAppInfo
import com.example.voice.ElevenLabsClient
import com.example.voice.LocalVoiceCommand
import com.example.voice.LumiCommandRouter
import com.example.voice.LumiVoiceEngine
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "LumiViewModel"

class LumiViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = PreferencesRepository(appContext)
    private val db = LumiDatabase.getInstance(appContext)
    private val dao = db.lumiDao()
    private val aiRepo = LumiAiRepository()
    private val weatherRepo = WeatherRepository(appContext)

    private fun safeFirebaseAuth(): FirebaseAuth? {
        if (FirebaseApp.getApps(appContext).isEmpty()) return null
        return runCatching { Firebase.auth }.getOrNull()
    }

    private val firestoreDb: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }
    private val firestoreRepo: FirestoreRepository by lazy {
        FirestoreRepository(firestoreDb)
    }

    val voiceEngine = LumiVoiceEngine(appContext, viewModelScope)

    val preferences: StateFlow<LumiPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LumiPreferences())

    val localMemories: StateFlow<List<LocalMemoryEntity>> = dao.observeMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chatMessages: StateFlow<List<LocalChatEntity>> = dao.observeChats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val localEmergencyContacts: StateFlow<List<LocalEmergencyContactEntity>> = dao.observeEmergencyContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _cloudMemories = MutableStateFlow<List<MemoryItem>>(emptyList())
    val cloudMemories: StateFlow<List<MemoryItem>> = _cloudMemories.asStateFlow()

    private val _cloudEmergencyContacts = MutableStateFlow<List<EmergencyContact>>(emptyList())
    val cloudEmergencyContacts: StateFlow<List<EmergencyContact>> = _cloudEmergencyContacts.asStateFlow()

    private val _currentUser = MutableStateFlow<FirebaseUser?>(safeFirebaseAuth()?.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _assistantStatus = MutableStateFlow(AssistantStatus.READY)
    val assistantStatus: StateFlow<AssistantStatus> = _assistantStatus.asStateFlow()

    private val _currentEmotion = MutableStateFlow(LumiEmotion.HAPPY)
    val currentEmotion: StateFlow<LumiEmotion> = _currentEmotion.asStateFlow()

    private val _weatherState = MutableStateFlow(WeatherState())
    val weatherState: StateFlow<WeatherState> = _weatherState.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _geminiConnectionStatus = MutableStateFlow("Ready to test via Firebase AI Logic")
    val geminiConnectionStatus: StateFlow<String> = _geminiConnectionStatus.asStateFlow()

    private val _elevenLabsStatus = MutableStateFlow("Optional natural voice engine")
    val elevenLabsStatus: StateFlow<String> = _elevenLabsStatus.asStateFlow()

    private val _voiceCallActive = MutableStateFlow(false)
    val voiceCallActive: StateFlow<Boolean> = _voiceCallActive.asStateFlow()

    private val _voiceCallMuted = MutableStateFlow(false)
    val voiceCallMuted: StateFlow<Boolean> = _voiceCallMuted.asStateFlow()

    private val _speakerphoneOn = MutableStateFlow(true)
    val speakerphoneOn: StateFlow<Boolean> = _speakerphoneOn.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _toastBanner = MutableStateFlow<String?>(null)
    val toastBanner: StateFlow<String?> = _toastBanner.asStateFlow()

    private val _pendingNavRoute = MutableStateFlow<String?>(null)
    val pendingNavRoute: StateFlow<String?> = _pendingNavRoute.asStateFlow()

    private var cloudSyncJobs: List<Job> = emptyList()

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        _currentUser.value = user
        if (user != null) {
            startCloudSync(user.uid)
        } else {
            stopCloudSync()
        }
    }

    init {
        safeFirebaseAuth()?.let { auth ->
            auth.addAuthStateListener(authListener)
            auth.currentUser?.uid?.let { startCloudSync(it) }
        }

        viewModelScope.launch {
            preferences.collect { prefs ->
                voiceEngine.updatePreferences(prefs)
                _currentEmotion.value = prefs.emotion
                if (prefs.silentMode && _assistantStatus.value != AssistantStatus.SILENT) {
                    _assistantStatus.value = AssistantStatus.SILENT
                } else if (!prefs.silentMode && _assistantStatus.value == AssistantStatus.SILENT) {
                    _assistantStatus.value = AssistantStatus.READY
                }
            }
        }

        viewModelScope.launch {
            voiceEngine.isSpeaking.collect { speaking ->
                if (speaking) {
                    _assistantStatus.value = AssistantStatus.SPEAKING
                } else if (_isThinking.value) {
                    _assistantStatus.value = AssistantStatus.THINKING
                } else if (voiceEngine.isListening.value) {
                    _assistantStatus.value = AssistantStatus.LISTENING
                } else if (preferences.value.silentMode) {
                    _assistantStatus.value = AssistantStatus.SILENT
                } else {
                    _assistantStatus.value = AssistantStatus.READY
                }
            }
        }

        viewModelScope.launch {
            voiceEngine.isListening.collect { listening ->
                if (listening && !voiceEngine.isSpeaking.value) {
                    _assistantStatus.value = AssistantStatus.LISTENING
                } else if (!listening && !voiceEngine.isSpeaking.value && !_isThinking.value) {
                    _assistantStatus.value = if (preferences.value.silentMode) AssistantStatus.SILENT else AssistantStatus.READY
                }
            }
        }

        refreshWeather()
        refreshInstalledApps()
    }

    private fun startCloudSync(uid: String) {
        stopCloudSync()
        val memJob = viewModelScope.launch {
            firestoreRepo.observeMemories(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Cloud memories error", fsError ?: error)
                    _aiError.value = (fsError ?: error).localizedMessage ?: "Cloud sync error"
                }
                .collect { _cloudMemories.value = it }
        }
        val ecJob = viewModelScope.launch {
            firestoreRepo.observeEmergencyContacts(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Cloud emergency contacts error", fsError ?: error)
                }
                .collect { _cloudEmergencyContacts.value = it }
        }
        cloudSyncJobs = listOf(memJob, ecJob)
    }

    private fun stopCloudSync() {
        cloudSyncJobs.forEach { it.cancel() }
        cloudSyncJobs = emptyList()
        _cloudMemories.value = emptyList()
        _cloudEmergencyContacts.value = emptyList()
    }

    fun clearBanner() {
        _toastBanner.value = null
    }

    fun consumePendingNavRoute() {
        _pendingNavRoute.value = null
    }

    fun clearError() {
        _aiError.value = null
    }

    fun refreshWeather() {
        viewModelScope.launch {
            _weatherState.value = _weatherState.value.copy(isLoading = true)
            _weatherState.value = weatherRepo.fetchLiveWeather()
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = DeviceActionHelper.queryLaunchableApps(appContext)
        }
    }

    fun updatePreferences(transform: (LumiPreferences) -> LumiPreferences) {
        viewModelScope.launch {
            prefsRepo.update(transform)
            syncProfileToCloudIfSignedIn()
        }
    }

    private fun syncProfileToCloudIfSignedIn() {
        val uid = safeFirebaseAuth()?.currentUser?.uid ?: return
        val prefs = preferences.value
        viewModelScope.launch {
            firestoreRepo.upsertUserProfile(
                UserProfile(
                    userId = uid,
                    ownerName = prefs.ownerName.ifBlank { "Owner" },
                    preferredLanguage = prefs.language.name,
                    preferredVoice = prefs.voiceStyle.displayName,
                    characterStyle = prefs.characterStyle.displayName,
                    wakePhrase = prefs.wakePhrase,
                    avatarMode = prefs.avatarMode.name
                )
            )
        }
    }

    fun testGeminiConnection() {
        viewModelScope.launch {
            _geminiConnectionStatus.value = "Testing Firebase AI Logic..."
            val result = aiRepo.testConnection()
            result.onSuccess { msg ->
                _geminiConnectionStatus.value = "Connected: $msg"
                _aiError.value = null
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Gemini connection failed"
                _geminiConnectionStatus.value = "Error: $msg"
                _aiError.value = msg
            }
        }
    }

    fun testElevenLabsConnection(apiKey: String, voiceId: String) {
        viewModelScope.launch {
            _elevenLabsStatus.value = "Connecting to ElevenLabs..."
            val res = ElevenLabsClient.verifyConnection(apiKey, voiceId)
            res.onSuccess { info ->
                _elevenLabsStatus.value = info.message
                prefsRepo.update {
                    it.copy(
                        elevenLabsEnabled = true,
                        elevenLabsApiKey = apiKey.trim(),
                        elevenLabsVoiceId = info.resolvedVoiceId
                    )
                }
            }.onFailure { err ->
                _elevenLabsStatus.value = err.localizedMessage ?: "ElevenLabs connection failed"
            }
        }
    }

    fun testNaturalVoice() {
        val prefs = preferences.value
        val sample = when (prefs.language) {
            LumiLanguage.HINDI -> "नमस्ते बॉस! मैं लूमी हूँ, आपकी पर्सनल एआई साथी। मुझे आबित बॉस ने बनाया है।"
            LumiLanguage.NEPALI -> "नमस्ते बस! म लुमी हुँ, तपाईंको एआई साथी। मलाई आबित बसले बनाउनुभएको हो।"
            LumiLanguage.HINGLISH -> "Hello Boss! Main LUMI hoon, aapki AI companion. Mujhe AABIT BOSS ne banaya hai!"
            LumiLanguage.ENGLISH -> "Hello Boss! I am LUMI AI, your personal companion. I was created by AABIT BOSS."
        }
        voiceEngine.speak(sample, prefs)
    }

    fun startVoiceCallSession(speakGreeting: Boolean = true) {
        _voiceCallActive.value = true
        _voiceCallMuted.value = false
        voiceEngine.setSpeakerphoneOn(_speakerphoneOn.value)
        runCatching { LumiVoiceForegroundService.start(appContext) }

        val prefs = preferences.value
        if (prefs.silentMode) {
            updatePreferences { it.copy(silentMode = false) }
        }
        if (speakGreeting) {
            val greeting = when (prefs.language) {
                LumiLanguage.HINDI -> "नमस्ते बॉस! बताइए, मैं आपकी क्या मदद कर सकती हूँ?"
                LumiLanguage.NEPALI -> "नमस्ते बस! भन्नुहोस्, म तपाईंलाई कसरी मद्दत गरूँ?"
                LumiLanguage.HINGLISH -> "Hello Boss! Batao main aapki kya help kar sakti hoon?"
                LumiLanguage.ENGLISH -> "Hello Boss! How can I help you today?"
            }
            voiceEngine.speak(greeting, prefs.copy(silentMode = false)) {
                if (_voiceCallActive.value && !_voiceCallMuted.value) {
                    startContinuousVoiceCapture()
                }
            }
        } else {
            startContinuousVoiceCapture()
        }
    }

    private fun startContinuousVoiceCapture() {
        voiceEngine.startListening(
            continuous = true,
            onTranscript = { transcript ->
                handleUserMessage(transcript, speakReply = true)
            },
            onError = { errMsg ->
                _toastBanner.value = errMsg
            }
        )
    }

    fun toggleCallMute() {
        val next = !_voiceCallMuted.value
        _voiceCallMuted.value = next
        voiceEngine.setMuted(next)
    }

    fun toggleSpeakerphone() {
        val next = !_speakerphoneOn.value
        _speakerphoneOn.value = next
        voiceEngine.setSpeakerphoneOn(next)
    }

    fun endVoiceCallSession() {
        _voiceCallActive.value = false
        _voiceCallMuted.value = false
        voiceEngine.stopAll()
        runCatching { LumiVoiceForegroundService.stop(appContext) }
        _assistantStatus.value = if (preferences.value.silentMode) AssistantStatus.SILENT else AssistantStatus.READY
    }

    fun handleUserMessage(
        rawText: String,
        speakReply: Boolean = true,
        onNavigateRoute: ((String) -> Unit)? = null
    ) {
        val input = rawText.trim()
        if (input.isEmpty()) return
        val prefs = preferences.value

        // Check low-latency local voice commands first
        val localCmd = LumiCommandRouter.match(input, prefs.wakePhrase)

        // If in silent mode, ONLY wake phrase activates LUMI
        if (prefs.silentMode && localCmd !is LocalVoiceCommand.WakeFromSilent) {
            _toastBanner.value = "Silent Mode active. Say \"${prefs.wakePhrase}\" to wake LUMI."
            return
        }

        viewModelScope.launch {
            dao.insertChat(
                LocalChatEntity(
                    role = "user",
                    text = input,
                    language = prefs.language.name,
                    emotion = _currentEmotion.value.name
                )
            )
        }

        if (localCmd != null) {
            executeLocalCommand(localCmd, speakReply, onNavigateRoute)
            return
        }

        // Route to Gemini AI streaming
        viewModelScope.launch {
            _isThinking.value = true
            _assistantStatus.value = AssistantStatus.THINKING
            _aiError.value = null
            _streamingReply.value = ""

            val history = chatMessages.value.takeLast(12).map { it.role to it.text }
            val memSummary = localMemories.value.take(10).joinToString("; ") { "${it.title}: ${it.content}" }

            try {
                var rawFull = ""
                aiRepo.streamConversation(
                    userMessage = input,
                    history = history,
                    ownerName = prefs.ownerName,
                    language = prefs.language,
                    memoriesSummary = memSummary,
                    preferredModelId = prefs.geminiModelId
                ).collect { accumulated ->
                    rawFull = accumulated
                    val (emo, clean) = LumiAiRepository.parseEmotionAndCleanText(accumulated)
                    _currentEmotion.value = emo
                    _streamingReply.value = clean
                }

                val (finalEmotion, finalClean) = LumiAiRepository.parseEmotionAndCleanText(rawFull)
                _currentEmotion.value = finalEmotion
                _streamingReply.value = ""
                _isThinking.value = false

                dao.insertChat(
                    LocalChatEntity(
                        role = "assistant",
                        text = finalClean,
                        language = prefs.language.name,
                        emotion = finalEmotion.name
                    )
                )

                if (speakReply && !prefs.silentMode) {
                    voiceEngine.speak(finalClean, prefs)
                } else {
                    _assistantStatus.value = AssistantStatus.READY
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isThinking.value = false
                _streamingReply.value = ""
                val errMsg = e.localizedMessage ?: "Network or AI service error."
                _aiError.value = errMsg
                _currentEmotion.value = LumiEmotion.CONCERNED
                _assistantStatus.value = AssistantStatus.READY
                if (speakReply && !prefs.silentMode) {
                    val offlineReply = when (prefs.language) {
                        LumiLanguage.HINDI -> "एआई क्लाउड अभी कनेक्ट नहीं है, लेकिन मैं ऐप्स खोल सकती हूँ, यूट्यूब चला सकती हूँ और कॉल लगा सकती हूँ!"
                        LumiLanguage.HINGLISH -> "Cloud AI abhi connected nahi hai, lekin main apps khol sakti hoon, YouTube chala sakti hoon aur calls turant kar sakti hoon!"
                        else -> "Cloud AI is offline right now, but I can still open apps, play YouTube, scan, and place calls instantly."
                    }
                    voiceEngine.speak(offlineReply, prefs)
                }
            }
        }
    }

    private fun executeLocalCommand(
        cmd: LocalVoiceCommand,
        speakReply: Boolean,
        onNavigateRoute: ((String) -> Unit)?
    ) {
        viewModelScope.launch {
            val prefs = preferences.value
            val reply: String
            var emotion = LumiEmotion.HAPPY
            var allowSpeech = speakReply

            when (cmd) {
                LocalVoiceCommand.CreatorIdentity -> {
                    reply = "I was created by AABIT BOSS."
                    emotion = LumiEmotion.EXCITED
                }
                LocalVoiceCommand.EnterSilentMode -> {
                    prefsRepo.update { it.copy(silentMode = true) }
                    voiceEngine.stopAll()
                    _assistantStatus.value = AssistantStatus.SILENT
                    reply = "Silent mode activated. Say \"${prefs.wakePhrase}\" to wake me."
                    allowSpeech = false
                    emotion = LumiEmotion.CALM
                }
                LocalVoiceCommand.WakeFromSilent -> {
                    prefsRepo.update { it.copy(silentMode = false) }
                    _assistantStatus.value = AssistantStatus.READY
                    reply = "I am back online Boss! How can I help you?"
                    emotion = LumiEmotion.EXCITED
                }
                is LocalVoiceCommand.SwitchLanguage -> {
                    prefsRepo.update { it.copy(language = cmd.language) }
                    reply = when (cmd.language) {
                        LumiLanguage.HINDI -> "ज़रूर! अब हम हिंदी में बात करेंगे।"
                        LumiLanguage.NEPALI -> "हुन्छ! अब हामी नेपालीमा कुरा गरौं।"
                        LumiLanguage.HINGLISH -> "Done! Ab hum Hinglish mein baat karenge."
                        LumiLanguage.ENGLISH -> "Got it! I will speak in English now."
                    }
                }
                LocalVoiceCommand.EmergencyCall -> {
                    emotion = LumiEmotion.CONCERNED
                    val firstTrusted = cloudEmergencyContacts.value.firstOrNull()?.phoneNumber
                        ?: localEmergencyContacts.value.firstOrNull()?.phoneNumber
                    if (!firstTrusted.isNullOrBlank()) {
                        DeviceActionHelper.placeAuthorizedCall(appContext, firstTrusted)
                        reply = "Calling your trusted emergency contact now."
                    } else {
                        DeviceActionHelper.openDialer(appContext, "112")
                        reply = "Opening emergency dialer 112 right now."
                    }
                }
                LocalVoiceCommand.OpenPhoneDialer -> {
                    DeviceActionHelper.openDialer(appContext)
                    reply = "Opening phone dialer."
                }
                is LocalVoiceCommand.CallContact -> {
                    val digitsOnly = cmd.targetName.filter { it.isDigit() || it == '+' }
                    if (digitsOnly.length >= 3 && cmd.targetName.replace(" ", "").all { it.isDigit() || it == '+' }) {
                        DeviceActionHelper.placeAuthorizedCall(appContext, digitsOnly)
                        reply = "Calling $digitsOnly now."
                    } else {
                        val matches = DeviceActionHelper.searchContacts(appContext, cmd.targetName)
                        val first = matches.firstOrNull()
                        if (first != null) {
                            DeviceActionHelper.placeAuthorizedCall(appContext, first.phoneNumber)
                            reply = "Calling ${first.name} now."
                        } else {
                            val emergencyMatch = localEmergencyContacts.value.firstOrNull {
                                it.name.contains(cmd.targetName, ignoreCase = true) ||
                                    it.relationship.contains(cmd.targetName, ignoreCase = true)
                            }
                            if (emergencyMatch != null) {
                                DeviceActionHelper.placeAuthorizedCall(appContext, emergencyMatch.phoneNumber)
                                reply = "Calling ${emergencyMatch.name} now."
                            } else {
                                DeviceActionHelper.openDialer(appContext)
                                reply = "Opened phone dialer for ${cmd.targetName}."
                                emotion = LumiEmotion.APOLOGETIC
                            }
                        }
                    }
                }
                is LocalVoiceCommand.OpenYouTubeSearch -> {
                    DeviceActionHelper.openYouTube(appContext, cmd.query)
                    reply = if (cmd.query.isBlank()) "Opening YouTube." else "Playing ${cmd.query} on YouTube."
                    emotion = LumiEmotion.EXCITED
                }
                is LocalVoiceCommand.OpenApp -> {
                    val launchedLabel = launchAppByVoiceQuery(cmd.appName)
                    if (launchedLabel != null) {
                        reply = "Opening $launchedLabel."
                        emotion = LumiEmotion.EXCITED
                    } else {
                        reply = "${cmd.appName} app phone mein nahi mila."
                        emotion = LumiEmotion.APOLOGETIC
                    }
                }
                LocalVoiceCommand.OpenScanner -> {
                    onNavigateRoute?.invoke("ai_camera") ?: run { _pendingNavRoute.value = "ai_camera" }
                    reply = "Opening AI Camera Scanner."
                    emotion = LumiEmotion.EXCITED
                }
                LocalVoiceCommand.OpenSettings -> {
                    onNavigateRoute?.invoke("settings") ?: run { _pendingNavRoute.value = "settings" }
                    reply = "Opening LUMI Settings."
                }
                is LocalVoiceCommand.ToggleFlashlight -> {
                    val ok = DeviceActionHelper.setFlashlight(appContext, cmd.enabled)
                    reply = if (ok) {
                        if (cmd.enabled) "Torch light on kar di hai." else "Torch light off kar di hai."
                    } else {
                        "Flashlight control unavailable on this device."
                    }
                }
                is LocalVoiceCommand.AdjustVolume -> {
                    val dir = if (cmd.direction > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                    DeviceActionHelper.adjustVolume(appContext, dir)
                    reply = if (cmd.direction > 0) "Volume badha diya." else "Volume kam kar diya."
                }
                is LocalVoiceCommand.MediaControl -> {
                    val key = if (cmd.action == "next") KeyEvent.KEYCODE_MEDIA_NEXT else KeyEvent.KEYCODE_MEDIA_PAUSE
                    DeviceActionHelper.sendMediaKey(appContext, key)
                    reply = if (cmd.action == "next") "Next track." else "Music paused."
                }
                LocalVoiceCommand.ReadVisibleScreen -> {
                    val snap = LumiAccessibilityService.instance?.captureCurrentScreen()
                    reply = if (snap != null && snap.visibleTexts.isNotEmpty()) {
                        "Screen content: ${snap.visibleTexts.take(6).joinToString(", ")}"
                    } else {
                        "Please enable LUMI Accessibility Service to read other apps."
                    }
                }
                is LocalVoiceCommand.QuickGreeting -> {
                    reply = when (cmd.kind) {
                        "hello" -> when (prefs.language) {
                            LumiLanguage.HINDI -> "नमस्ते बॉस! बताइए आज मैं आपकी क्या मदद कर सकती हूँ?"
                            LumiLanguage.NEPALI -> "नमस्ते बस! भन्नुहोस् आज के मद्दत गरूँ?"
                            LumiLanguage.HINGLISH -> "Hello Boss! Bolo kya kaam karoon aapke liye?"
                            LumiLanguage.ENGLISH -> "Hello Boss! What can I do for you?"
                        }
                        "how_are_you" -> when (prefs.language) {
                            LumiLanguage.HINDI -> "मैं बिल्कुल बढ़िया हूँ बॉस! हमेशा आपकी मदद के लिए तैयार हूँ।"
                            else -> "Main bilkul mast hoon Boss! Bolo kaunsa kaam karna hai?"
                        }
                        "identity" -> "Main LUMI AI hoon, aapki personal assistant! Mujhe AABIT BOSS ne banaya hai."
                        else -> "Welcome Boss! Kuch aur kaam ho to batao."
                    }
                    emotion = LumiEmotion.PLAYFUL
                }
            }

            _currentEmotion.value = emotion
            dao.insertChat(
                LocalChatEntity(
                    role = "assistant",
                    text = reply,
                    language = preferences.value.language.name,
                    emotion = emotion.name
                )
            )
            if (allowSpeech && !preferences.value.silentMode) {
                voiceEngine.speak(reply, preferences.value)
            }
        }
    }

    private fun launchAppByVoiceQuery(rawName: String): String? {
        val q = rawName.trim().lowercase()
        val apps = _installedApps.value.ifEmpty {
            DeviceActionHelper.queryLaunchableApps(appContext).also { _installedApps.value = it }
        }
        val aliasPackages = mapOf(
            "whatsapp" to "com.whatsapp",
            "wa" to "com.whatsapp",
            "instagram" to "com.instagram.android",
            "insta" to "com.instagram.android",
            "youtube" to "com.google.android.youtube",
            "yt" to "com.google.android.youtube",
            "chrome" to "com.android.chrome",
            "browser" to "com.android.chrome",
            "spotify" to "com.spotify.music",
            "facebook" to "com.facebook.katana",
            "fb" to "com.facebook.katana",
            "telegram" to "org.telegram.messenger",
            "maps" to "com.google.android.apps.maps",
            "gmail" to "com.google.android.gm",
            "play store" to "com.android.vending",
            "playstore" to "com.android.vending",
            "termux" to "com.termux"
        )

        aliasPackages[q]?.let { pkg ->
            if (DeviceActionHelper.launchApp(appContext, pkg)) {
                return apps.firstOrNull { it.packageName == pkg }?.label ?: rawName
            }
        }
        if (q == "settings" || q == "setting") {
            DeviceActionHelper.openSystemSettings(appContext, Settings.ACTION_SETTINGS)
            return "Android Settings"
        }

        val match = apps.firstOrNull { it.label.equals(q, ignoreCase = true) }
            ?: apps.firstOrNull { it.label.lowercase().startsWith(q) }
            ?: apps.firstOrNull { it.label.lowercase().contains(q) || q.contains(it.label.lowercase()) }
            ?: apps.firstOrNull { it.packageName.lowercase().contains(q) }

        if (match != null && DeviceActionHelper.launchApp(appContext, match.packageName)) {
            return match.label
        }
        return null
    }

    fun addMemory(title: String, content: String, category: String, pinned: Boolean) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            dao.insertMemory(
                LocalMemoryEntity(
                    title = title.trim(),
                    content = content.trim(),
                    category = category.ifBlank { "General" },
                    pinned = pinned
                )
            )
            if (safeFirebaseAuth()?.currentUser != null) {
                val res = firestoreRepo.addMemory(title, content, category, pinned)
                res.onFailure { _aiError.value = it.localizedMessage }
            }
        }
    }

    fun deleteLocalMemory(id: Long, cloudId: String? = null) {
        viewModelScope.launch {
            dao.deleteMemoryById(id)
            if (!cloudId.isNullOrBlank() && safeFirebaseAuth()?.currentUser != null) {
                firestoreRepo.deleteMemory(cloudId)
            }
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            dao.clearAllMemories()
            if (safeFirebaseAuth()?.currentUser != null) {
                firestoreRepo.clearAllMemories()
            }
        }
    }

    fun addEmergencyContact(name: String, phone: String, relationship: String) {
        if (name.isBlank() || phone.isBlank()) return
        viewModelScope.launch {
            dao.insertEmergencyContact(
                LocalEmergencyContactEntity(
                    name = name.trim(),
                    phoneNumber = phone.trim(),
                    relationship = relationship.ifBlank { "Family" }
                )
            )
            if (safeFirebaseAuth()?.currentUser != null) {
                firestoreRepo.addEmergencyContact(name, phone, relationship)
            }
        }
    }

    fun deleteEmergencyContact(localId: Long, cloudId: String? = null) {
        viewModelScope.launch {
            dao.deleteEmergencyContact(localId)
            if (!cloudId.isNullOrBlank() && safeFirebaseAuth()?.currentUser != null) {
                firestoreRepo.deleteEmergencyContact(cloudId)
            }
        }
    }

    suspend fun analyzeVisionImage(bitmap: Bitmap, prompt: String): Result<String> {
        return aiRepo.analyzeImage(bitmap, prompt)
    }

    suspend fun runCodingQuery(language: String, taskType: String, prompt: String, contextCode: String): Result<String> {
        return aiRepo.runCodingAssistant(language, taskType, prompt, contextCode)
    }

    suspend fun generateQuickAssist(prompt: String): Result<String> {
        return aiRepo.generateQuickAssist(prompt)
    }

    fun setCharacterStyle(style: CharacterStyle) = updatePreferences { it.copy(characterStyle = style) }
    fun setVoiceStyle(style: VoiceStyle) = updatePreferences { it.copy(voiceStyle = style) }
    fun setAvatarMode(mode: AvatarMode) = updatePreferences { it.copy(avatarMode = mode) }
    fun setRgbMode(mode: RgbLightingMode) = updatePreferences { it.copy(rgbLightingMode = mode) }
    fun setWallpaperStyle(style: WallpaperStyle) = updatePreferences { it.copy(wallpaperStyle = style) }
    fun setThemeStyle(style: AppThemeStyle) = updatePreferences { it.copy(themeStyle = style) }
    fun setLanguage(lang: LumiLanguage) = updatePreferences { it.copy(language = lang) }
    fun setEmotionPreview(emotion: LumiEmotion) {
        _currentEmotion.value = emotion
        updatePreferences { it.copy(emotion = emotion) }
    }

    override fun onCleared() {
        super.onCleared()
        safeFirebaseAuth()?.removeAuthStateListener(authListener)
        stopCloudSync()
        voiceEngine.destroy()
    }
}
