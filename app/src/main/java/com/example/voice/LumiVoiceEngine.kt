package com.example.voice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.audiofx.Visualizer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.model.LumiLanguage
import com.example.model.LumiPreferences
import com.example.model.VoiceStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "LumiVoiceEngine"

class LumiVoiceEngine(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null
    private var visualizer: Visualizer? = null
    private var lipSyncJob: Job? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _listeningAmplitude = MutableStateFlow(0f)
    val listeningAmplitude: StateFlow<Float> = _listeningAmplitude.asStateFlow()

    private val _speakingAmplitude = MutableStateFlow(0f)
    val speakingAmplitude: StateFlow<Float> = _speakingAmplitude.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceEngineStatus = MutableStateFlow("Natural Voice Ready")
    val voiceEngineStatus: StateFlow<String> = _voiceEngineStatus.asStateFlow()

    private var onFinalTranscriptCallback: ((String) -> Unit)? = null
    private var onListeningErrorCallback: ((String) -> Unit)? = null
    private var continuousMode = false
    private var muted = false
    private var latestPrefs = LumiPreferences()

    init {
        initTts()
    }

    fun updatePreferences(prefs: LumiPreferences) {
        latestPrefs = prefs
        if (ttsReady) applyTtsVoice(prefs)
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                applyTtsVoice(latestPrefs)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        startCadenceLipSync()
                    }

                    override fun onDone(utteranceId: String?) {
                        stopLipSync()
                        _isSpeaking.value = false
                        if (continuousMode && !muted) {
                            mainHandler.postDelayed({ startRecognitionInternal() }, 280L)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        stopLipSync()
                        _isSpeaking.value = false
                    }

                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                        _speakingAmplitude.value = (0.45f + ((end - start).coerceAtMost(10) / 18f)).coerceIn(0.3f, 0.95f)
                    }
                })
                _voiceEngineStatus.value = "Natural Neural Voice Ready"
            } else {
                ttsReady = false
                _voiceEngineStatus.value = "System TTS unavailable on device"
            }
        }
    }

    private fun applyTtsVoice(prefs: LumiPreferences) {
        val engine = tts ?: return
        val locale = when (prefs.language) {
            LumiLanguage.HINDI -> Locale("hi", "IN")
            LumiLanguage.NEPALI -> Locale("ne", "NP")
            LumiLanguage.HINGLISH -> Locale("hi", "IN")
            LumiLanguage.ENGLISH -> Locale("en", "IN")
        }
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }
        engine.setPitch(prefs.voiceStyle.pitch)
        engine.setSpeechRate(prefs.voiceStyle.speed)

        // Select the most natural non-robotic voice matching gender & locale
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val desiredMale = prefs.voiceStyle.isMale
        val ranked = voices
            .filter { v ->
                v.locale.language == locale.language ||
                    (prefs.language == LumiLanguage.HINGLISH && v.locale.language in listOf("hi", "en")) ||
                    v.locale.language == "en"
            }
            .sortedByDescending { scoreVoiceNaturalness(it, locale, desiredMale) }

        ranked.firstOrNull()?.let { best ->
            engine.voice = best
            _voiceEngineStatus.value = "Natural Voice: ${best.name.takeLast(18)}"
        }
    }

    private fun scoreVoiceNaturalness(voice: Voice, targetLocale: Locale, wantMale: Boolean): Int {
        var score = 0
        if (voice.locale.language == targetLocale.language) score += 40
        if (voice.locale.country == targetLocale.country) score += 15
        if (voice.quality >= Voice.QUALITY_HIGH) score += 35
        else if (voice.quality >= Voice.QUALITY_NORMAL) score += 15
        if (!voice.isNetworkConnectionRequired) score += 8
        val nameLower = voice.name.lowercase()
        val features = voice.features.joinToString(" ").lowercase()
        if ("neural" in nameLower || "natural" in nameLower || "wavenet" in nameLower || "sfb" in nameLower || "network" in nameLower) {
            score += 25
        }
        val looksMale = "male" in nameLower || "man" in nameLower || "x-iob" in nameLower || "x-iom" in nameLower || "gender=male" in features
        val looksFemale = "female" in nameLower || "woman" in nameLower || "x-sfg" in nameLower || "x-iol" in nameLower || "gender=female" in features
        if (wantMale && looksMale) score += 30
        if (!wantMale && looksFemale) score += 30
        return score
    }

    fun startListening(
        continuous: Boolean,
        onTranscript: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            onError("Microphone permission is required for voice input.")
            return
        }
        continuousMode = continuous
        muted = false
        onFinalTranscriptCallback = onTranscript
        onListeningErrorCallback = onError
        // Barge-in / Speech Interruption
        stopSpeakingOnly()
        mainHandler.post { startRecognitionInternal() }
    }

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
        if (isMuted) {
            stopListeningOnly()
        } else if (continuousMode && !_isSpeaking.value) {
            mainHandler.post { startRecognitionInternal() }
        }
    }

    fun stopAll() {
        continuousMode = false
        muted = false
        stopListeningOnly()
        stopSpeakingOnly()
    }

    fun stopListeningOnly() {
        mainHandler.post {
            _isListening.value = false
            _listeningAmplitude.value = 0f
            runCatching { speechRecognizer?.cancel() }
        }
    }

    fun stopSpeakingOnly() {
        stopLipSync()
        runCatching { tts?.stop() }
        runCatching { visualizer?.enabled = false; visualizer?.release(); visualizer = null }
        runCatching { mediaPlayer?.stop(); mediaPlayer?.release(); mediaPlayer = null }
        _isSpeaking.value = false
        _speakingAmplitude.value = 0f
    }

    private fun startRecognitionInternal() {
        if (muted || _isSpeaking.value) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _isListening.value = false
            onListeningErrorCallback?.invoke("Speech recognition service is not installed on this device.")
            return
        }
        runCatching { speechRecognizer?.destroy() }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
                _partialTranscript.value = ""
            }

            override fun onBeginningOfSpeech() {
                _isListening.value = true
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _listeningAmplitude.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _listeningAmplitude.value = 0.05f
            }

            override fun onError(error: Int) {
                _isListening.value = false
                _listeningAmplitude.value = 0f
                val recoverable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                if (continuousMode && !muted && recoverable && !_isSpeaking.value) {
                    mainHandler.postDelayed({ startRecognitionInternal() }, 320L)
                } else if (!recoverable) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Voice network unavailable."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        else -> "Speech recognizer error ($error)."
                    }
                    onListeningErrorCallback?.invoke(msg)
                }
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                _listeningAmplitude.value = 0f
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
                if (text.isNotEmpty()) {
                    _partialTranscript.value = text
                    onFinalTranscriptCallback?.invoke(text)
                } else if (continuousMode && !muted && !_isSpeaking.value) {
                    mainHandler.postDelayed({ startRecognitionInternal() }, 260L)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) _partialTranscript.value = partial
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, latestPrefs.language.bcp47)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        runCatching { recognizer.startListening(intent) }
            .onFailure {
                _isListening.value = false
                onListeningErrorCallback?.invoke(it.localizedMessage ?: "Failed to start microphone")
            }
    }

    fun speak(text: String, prefs: LumiPreferences = latestPrefs, onFinished: () -> Unit = {}) {
        val cleanText = text.trim()
        if (cleanText.isBlank() || prefs.silentMode) {
            onFinished()
            return
        }
        latestPrefs = prefs
        stopListeningOnly()
        stopSpeakingOnly()

        if (prefs.elevenLabsEnabled && prefs.elevenLabsApiKey.isNotBlank() && prefs.elevenLabsVoiceId.isNotBlank()) {
            scope.launch {
                _isSpeaking.value = true
                val audioResult = ElevenLabsClient.synthesizeToCacheFile(
                    context = context,
                    apiKey = prefs.elevenLabsApiKey,
                    voiceId = prefs.elevenLabsVoiceId,
                    text = cleanText
                )
                audioResult.onSuccess { file ->
                    playAudioFileWithLipSync(file, onFinished)
                }.onFailure { err ->
                    Log.w(TAG, "ElevenLabs failed, falling back to natural device neural TTS", err)
                    _voiceEngineStatus.value = "ElevenLabs fallback: ${err.message?.take(40)}"
                    speakWithDeviceTts(cleanText, prefs, onFinished)
                }
            }
        } else {
            speakWithDeviceTts(cleanText, prefs, onFinished)
        }
    }

    private fun speakWithDeviceTts(text: String, prefs: LumiPreferences, onFinished: () -> Unit) {
        val engine = tts
        if (engine == null || !ttsReady) {
            _isSpeaking.value = false
            onFinished()
            return
        }
        mainHandler.post {
            applyTtsVoice(prefs)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "lumi_${System.currentTimeMillis()}")
        }
    }

    private fun playAudioFileWithLipSync(file: File, onFinished: () -> Unit) {
        mainHandler.post {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .build()
                    )
                    setDataSource(file.absolutePath)
                    setOnPreparedListener { player ->
                        _isSpeaking.value = true
                        attachVisualizerOrFallback(player.audioSessionId)
                        player.start()
                    }
                    setOnCompletionListener {
                        stopLipSync()
                        _isSpeaking.value = false
                        runCatching { file.delete() }
                        onFinished()
                        if (continuousMode && !muted) {
                            mainHandler.postDelayed({ startRecognitionInternal() }, 250L)
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        stopLipSync()
                        _isSpeaking.value = false
                        runCatching { file.delete() }
                        onFinished()
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = mp
            } catch (e: Exception) {
                Log.e(TAG, "MediaPlayer playback error", e)
                stopLipSync()
                _isSpeaking.value = false
                onFinished()
            }
        }
    }

    private fun attachVisualizerOrFallback(audioSessionId: Int) {
        try {
            val vis = Visualizer(audioSessionId).apply {
                captureSize = Visualizer.getCaptureSizeRange()[0]
                setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, samplingRate: Int) {
                        if (waveform == null || waveform.isEmpty()) return
                        var sum = 0.0
                        for (b in waveform) {
                            val centered = ((b.toInt() and 0xFF) - 128) / 128.0
                            sum += centered * centered
                        }
                        val rms = sqrt(sum / waveform.size).toFloat()
                        _speakingAmplitude.value = (rms * 3.8f).coerceIn(0.05f, 1f)
                    }

                    override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, samplingRate: Int) = Unit
                }, Visualizer.getMaxCaptureRate() / 2, true, false)
                enabled = true
            }
            visualizer = vis
        } catch (_: Exception) {
            startCadenceLipSync()
        }
    }

    private fun startCadenceLipSync() {
        lipSyncJob?.cancel()
        lipSyncJob = scope.launch {
            var phase = 0f
            while (isActive && _isSpeaking.value) {
                phase += 0.52f
                val amp = (0.38f + abs(sin(phase)) * 0.48f + abs(sin(phase * 2.3f)) * 0.14f).coerceIn(0.15f, 0.96f)
                _speakingAmplitude.value = amp
                delay(70L)
            }
            _speakingAmplitude.value = 0f
        }
    }

    private fun stopLipSync() {
        lipSyncJob?.cancel()
        lipSyncJob = null
        _speakingAmplitude.value = 0f
    }

    fun setSpeakerphoneOn(enabled: Boolean) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = enabled
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun recordVoiceSignatureSample(): Result<List<Float>> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return@withContext Result.failure(IllegalStateException("Microphone permission required."))
        }
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            return@withContext Result.failure(IllegalStateException("Unable to initialize microphone hardware."))
        }

        val bands = FloatArray(8)
        val buffer = ShortArray(1024)
        return@withContext try {
            recorder.startRecording()
            val frames = 28 // ~1.8 seconds
            for (f in 0 until frames) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    val bucketSize = (read / 8).coerceAtLeast(1)
                    for (b in 0 until 8) {
                        var sum = 0.0
                        val start = b * bucketSize
                        val end = minOf(start + bucketSize, read)
                        for (i in start until end) {
                            sum += abs(buffer[i].toDouble())
                        }
                        bands[b] += (sum / bucketSize).toFloat()
                    }
                }
            }
            recorder.stop()
            recorder.release()

            val norm = sqrt(bands.sumOf { (it * it).toDouble() }).toFloat().coerceAtLeast(1f)
            val vector = bands.map { (it / norm).coerceIn(0f, 1f) }
            if (vector.all { it < 0.01f }) {
                Result.failure(IllegalStateException("No clear speech detected. Please speak into the microphone."))
            } else {
                Result.success(vector)
            }
        } catch (e: Exception) {
            runCatching { recorder.release() }
            Result.failure(e)
        }
    }

    fun compareVoiceSignatures(enrolledCsv: String, sample: List<Float>): Float {
        val enrolled = enrolledCsv.split(",").mapNotNull { it.toFloatOrNull() }
        if (enrolled.size != sample.size || enrolled.isEmpty()) return 0f
        var dot = 0f
        for (i in enrolled.indices) {
            dot += enrolled[i] * sample[i]
        }
        return (dot * 100f).coerceIn(0f, 100f)
    }

    fun destroy() {
        stopAll()
        runCatching { speechRecognizer?.destroy() }
        runCatching { tts?.shutdown() }
    }
}
