package com.example.ai

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.model.AppLanguage
import com.example.data.seed.LocalizedCopy
import com.example.domain.HelplineEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.FunctionCallPart
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveServerContent
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Transcription
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale

enum class TransportMode {
    IDLE,
    LIVE_VOICE_AUDIO,
    TEXT_PLUS_TTS_FALLBACK
}

/**
 * Separates audio transport (Gemini Live API bidirectional voice OR Text+TTS/Live-Audio fallback)
 * from HelplineEngine's server-enforced state machine and tools.
 */
class LiveHelplineTransport(
    private val context: Context,
    private val engine: HelplineEngine
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _transportMode = MutableStateFlow(TransportMode.IDLE)
    val transportMode: StateFlow<TransportMode> = _transportMode.asStateFlow()

    private val _statusNote = MutableStateFlow("")
    val statusNote: StateFlow<String> = _statusNote.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    @OptIn(PublicPreviewAPI::class)
    private var liveSession: LiveSession? = null
    private var liveAudioJob: Job? = null
    private var fallbackAudioJob: Job? = null
    private var activeAudioTrack: AudioTrack? = null

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingTtsSpeech: Pair<String, AppLanguage>? = null

    val hasPendingSpeech: Boolean
        get() = pendingTtsSpeech != null

    var onToolLanguageChanged: ((AppLanguage) -> Unit)? = null
    var onLiveTranscript: ((speaker: String, delta: String) -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
                if (ttsReady) {
                    val queued = pendingTtsSpeech
                    pendingTtsSpeech = null
                    if (queued != null && !_isMuted.value) {
                        speakReply(queued.first, queued.second)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "TTS init skipped: ${e.message}")
        }
    }

    private fun localeForLanguage(language: AppLanguage): Locale = when (language) {
        AppLanguage.EN -> Locale("en", "IN")
        AppLanguage.HI -> Locale("hi", "IN")
        AppLanguage.TE -> Locale("te", "IN")
        AppLanguage.TA -> Locale("ta", "IN")
        AppLanguage.KN -> Locale("kn", "IN")
        AppLanguage.MR -> Locale("mr", "IN")
    }

    @OptIn(PublicPreviewAPI::class)
    private val liveTools by lazy {
        listOf(
            Tool.functionDeclarations(
                listOf(
                    FunctionDeclaration(
                        name = "set_language",
                        description = "Set the caller language (EN, HI, TE, TA, KN, MR)",
                        parameters = mapOf("language" to Schema.string("EN, HI, TE, TA, KN, or MR"))
                    ),
                    FunctionDeclaration(
                        name = "ask_policy_advisor",
                        description = "Scrape official Indian government & insurer portals for live rules and schemes",
                        parameters = mapOf("query" to Schema.string("Caller question about government or insurance policies"))
                    ),
                    FunctionDeclaration(
                        name = "find_by_mobile",
                        description = "Look up a family by registered 10-digit mobile number",
                        parameters = mapOf("mobile" to Schema.string("10-digit registered mobile number"))
                    ),
                    FunctionDeclaration(
                        name = "send_otp",
                        description = "Send 6-digit OTP to the registered mobile in Demo SMS Inbox",
                        parameters = mapOf("mobile" to Schema.string("Registered mobile number"))
                    ),
                    FunctionDeclaration(
                        name = "get_checklist",
                        description = "Get structured documents and deadline checklist for scheme code A-K",
                        parameters = mapOf("schemeCode" to Schema.string("Scheme code A through K"))
                    ),
                    FunctionDeclaration(
                        name = "get_deadlines",
                        description = "Get urgent deadlines first for authenticated family",
                        parameters = mapOf("familyId" to Schema.string("Authenticated family ID"))
                    ),
                    FunctionDeclaration(
                        name = "list_cases",
                        description = "List open and closed cases for authenticated family",
                        parameters = mapOf("familyId" to Schema.string("Authenticated family ID"))
                    ),
                    FunctionDeclaration(
                        name = "get_policy_coverage",
                        description = "Get coverage and exclusions from a saved policy record",
                        parameters = mapOf("policyId" to Schema.string("Saved policy ID"))
                    ),
                    FunctionDeclaration(
                        name = "create_helper_task",
                        description = "Create an NGO helper callback or verification task",
                        parameters = mapOf(
                            "taskType" to Schema.string("Task type e.g. HELPER_CALLBACK"),
                            "title" to Schema.string("Short task title"),
                            "description" to Schema.string("Task details")
                        )
                    ),
                    FunctionDeclaration(
                        name = "end_call_summary",
                        description = "Generate final call summary and end login session",
                        parameters = emptyMap()
                    )
                )
            )
        )
    }

    @OptIn(PublicPreviewAPI::class)
    private fun createLiveModel(
        modelName: String,
        language: AppLanguage,
        initialGreeting: String,
        includeTools: Boolean = true
    ) = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
        modelName = modelName,
        generationConfig = liveGenerationConfig {
            responseModality = ResponseModality.AUDIO
            speechConfig = SpeechConfig(voice = Voice("Aoede"))
            if (includeTools) {
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
            }
        },
        tools = if (includeTools) liveTools else null,
        systemInstruction = content {
            text(
                "You are Bima Saathi, a warm, polite rural insurance voice helpline for Prashanti Balamandira Trust " +
                    "supporting Hindi (हिन्दी), Telugu (తెలుగు), Tamil (தமிழ்), English, Marathi (मराठी), and Kannada (ಕನ್ನಡ).\n" +
                    "RESPOND IN ${language.displayName}. YOU MUST RESPOND UNMISTAKABLY IN ${language.displayName} (${language.nativeName}).\n" +
                    "STRICT LANGUAGE LOCK: The caller selected ONLY ${language.displayName} (${language.nativeName}). " +
                    "Speak with simple village-friendly words, short sentences, one question at a time, and everyday examples. " +
                    (if (language != AppLanguage.EN) {
                        "NEVER speak English sentences or translate back into English—translate every tool output, document list, and rule completely into ${language.displayName}.\n"
                    } else "") +
                    "Begin by speaking aloud cleanly in ${language.displayName}: \"$initialGreeting\".\n" +
                    "HARD RULES: Never sell, recommend, or approve insurance; never predict claim approval or promise payout amounts. " +
                    "If anyone is hurt or in danger, tell them to call 112 or 108 immediately. " +
                    "Never ask for full Aadhaar, bank PIN, card number, or bank OTP aloud. " +
                    "Always call the provided server tools (`ask_policy_advisor`, `get_checklist`, `find_by_mobile`, `send_otp`, `get_deadlines`, `list_cases`, `create_helper_task`, `end_call_summary`) — never invent facts."
            )
        }
    )

    @OptIn(PublicPreviewAPI::class)
    fun connectVoiceOrFallback(initialGreeting: String, explicitLanguage: AppLanguage? = null) {
        val selectedLang = explicitLanguage ?: engine.state.value.language
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        scope.launch {
            closeCurrentSession()
            _isMuted.value = false

            if (!hasMic) {
                _transportMode.value = TransportMode.TEXT_PLUS_TTS_FALLBACK
                _statusNote.value = LocalizedCopy.transportMicOffNote(selectedLang)
                speakReply(initialGreeting, selectedLang)
                return@launch
            }

            try {
                val session = connectWithModelFallback(selectedLang, initialGreeting)
                liveSession = session
                _transportMode.value = TransportMode.LIVE_VOICE_AUDIO
                _statusNote.value = LocalizedCopy.transportLiveActiveNote(selectedLang)

                liveAudioJob = scope.launch {
                    try {
                        session.startAudioConversation(::handleLiveFunctionCall, ::handleLiveTranscription)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Audio conversation stream ended: ${e.message}")
                    }
                }

                // Trigger the model to speak the opening greeting aloud immediately in the selected language.
                delay(220L)
                try {
                    session.send(
                        "Caller connected. RESPOND ONLY IN ${selectedLang.displayName} (${selectedLang.nativeName}). " +
                            "Speak this welcome message aloud right now word for word in ${selectedLang.displayName}: $initialGreeting"
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Initial Live send prompt failed, using fallback speaker: ${e.message}")
                    speakReply(initialGreeting, selectedLang)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini Live API unavailable, switching to fallback transport: ${e.message}")
                _transportMode.value = TransportMode.TEXT_PLUS_TTS_FALLBACK
                _statusNote.value = LocalizedCopy.transportFallbackNote(selectedLang)
                speakReply(initialGreeting, selectedLang)
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun connectWithModelFallback(
        language: AppLanguage,
        initialGreeting: String
    ): LiveSession {
        return try {
            withTimeout(12_000L) {
                createLiveModel(PRIMARY_LIVE_MODEL, language, initialGreeting).connect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (primaryErr: Exception) {
            Log.w(TAG, "Primary Live model $PRIMARY_LIVE_MODEL failed, retrying $FALLBACK_LIVE_MODEL: ${primaryErr.message}")
            withTimeout(12_000L) {
                createLiveModel(FALLBACK_LIVE_MODEL, language, initialGreeting).connect()
            }
        }
    }

    fun reconnectForLanguage(language: AppLanguage, promptToSpeak: String) {
        stopPlaybackAudio()
        pendingTtsSpeech = null
        connectVoiceOrFallback(promptToSpeak, explicitLanguage = language)
    }

    @OptIn(PublicPreviewAPI::class)
    fun sendTypedOrKeypadTurn(userInput: String, serverReply: String, language: AppLanguage) {
        if (_isMuted.value) return
        val session = liveSession
        if (_transportMode.value == TransportMode.LIVE_VOICE_AUDIO && session != null) {
            scope.launch {
                try {
                    session.send(
                        "Caller input: $userInput\n" +
                            "RESPOND ONLY IN ${language.displayName} (${language.nativeName}). " +
                            "Speak this authoritative response naturally in ${language.displayName}: $serverReply"
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Live session send failed, speaking via fallback: ${e.message}")
                    speakReply(serverReply, language)
                }
            }
        } else {
            speakReply(serverReply, language)
        }
    }

    fun speakReply(text: String, language: AppLanguage) {
        if (text.isBlank() || _isMuted.value) return
        speakTts(text, language)
    }

    fun speakTts(text: String, language: AppLanguage) {
        if (text.isBlank() || _isMuted.value) return
        if (!ttsReady) {
            pendingTtsSpeech = text to language
            return
        }
        val engineTts = tts ?: run {
            synthesizeVoiceViaGeminiLive(text, language)
            return
        }
        val locale = localeForLanguage(language)
        val langSupport = try {
            engineTts.setLanguage(locale)
        } catch (_: Exception) {
            TextToSpeech.LANG_NOT_SUPPORTED
        }

        if (langSupport >= TextToSpeech.LANG_AVAILABLE) {
            try {
                fallbackAudioJob?.cancel()
                engineTts.setSpeechRate(if (engine.state.value.isSlowSpeech) 0.72f else 0.95f)
                engineTts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bima_${System.currentTimeMillis()}")
            } catch (e: Exception) {
                Log.w(TAG, "TTS speak failed, trying Gemini audio synthesis: ${e.message}")
                synthesizeVoiceViaGeminiLive(text, language)
            }
        } else {
            // Regional voice pack missing on device/emulator: use Gemini Live native speech synthesis!
            synthesizeVoiceViaGeminiLive(text, language)
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private fun synthesizeVoiceViaGeminiLive(text: String, language: AppLanguage) {
        fallbackAudioJob?.cancel()
        fallbackAudioJob = scope.launch(Dispatchers.IO) {
            var track: AudioTrack? = null
            var session: LiveSession? = null
            try {
                val model = createLiveModel(
                    modelName = FALLBACK_LIVE_MODEL,
                    language = language,
                    initialGreeting = text,
                    includeTools = false
                )
                session = withTimeout(10_000L) { model.connect() }
                session.send(
                    "Read aloud clearly and politely strictly in ${language.displayName} (${language.nativeName}), without adding extra text: $text"
                )

                val minBuf = AudioTrack.getMinBufferSize(
                    24_000,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(24_000)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                activeAudioTrack = track
                track.play()

                withTimeout(25_000L) {
                    session.receive().collect { serverMsg ->
                        if (_isMuted.value) {
                            session.stopReceiving()
                            return@collect
                        }
                        if (serverMsg is LiveServerContent) {
                            serverMsg.content?.parts?.forEach { part ->
                                if (part is InlineDataPart && part.mimeType.startsWith("audio")) {
                                    track.write(part.inlineData, 0, part.inlineData.size)
                                }
                            }
                            if (serverMsg.turnComplete) {
                                session.stopReceiving()
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini fallback speech synthesis failed, falling back to default TTS: ${e.message}")
                withContext(Dispatchers.Main) {
                    try {
                        tts?.setSpeechRate(if (engine.state.value.isSlowSpeech) 0.72f else 0.95f)
                        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bima_fb_${System.currentTimeMillis()}")
                    } catch (_: Exception) {
                    }
                }
            } finally {
                try {
                    session?.close()
                } catch (_: Exception) {
                }
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
                if (activeAudioTrack === track) activeAudioTrack = null
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private fun handleLiveTranscription(input: Transcription?, output: Transcription?) {
        val callerText = input?.text?.takeIf { it.isNotBlank() }
        val botText = output?.text?.takeIf { it.isNotBlank() }
        if (callerText != null || botText != null) {
            scope.launch(Dispatchers.Main) {
                if (callerText != null) onLiveTranscript?.invoke("Caller", callerText)
                if (botText != null) onLiveTranscript?.invoke("Bima Saathi", botText)
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private fun handleLiveFunctionCall(call: FunctionCallPart): FunctionResponsePart {
        val currentLang = engine.state.value.language
        val resultText = runBlocking(Dispatchers.IO) {
            when (call.name) {
                "set_language" -> {
                    val langStr = call.args["language"]?.jsonPrimitive?.content ?: "EN"
                    val parsed = AppLanguage.fromCode(langStr)
                    val res = engine.set_language(parsed.code)
                    scope.launch { onToolLanguageChanged?.invoke(parsed) }
                    res.message
                }
                "ask_policy_advisor" -> {
                    val query = call.args["query"]?.jsonPrimitive?.content ?: ""
                    val scraped = PolicyWebScraper.scrapeRelevantPortals(query, maxPortals = 2)
                    val liveSummary = scraped.filter { it.fetchedLive }
                        .joinToString("\n") { "[${it.title}](${it.url}): ${it.snippet.take(700)}" }
                    liveSummary.ifBlank {
                        "Official scheme portals reachable via PMFBY (14447), JanSuraksha, and NHA (14555). Use get_checklist for exact rules."
                    }
                }
                "find_by_mobile" -> {
                    val mobile = call.args["mobile"]?.jsonPrimitive?.content ?: ""
                    engine.find_by_mobile(mobile).message
                }
                "send_otp" -> {
                    val mobile = call.args["mobile"]?.jsonPrimitive?.content ?: ""
                    engine.send_otp(mobile).message
                }
                "get_checklist" -> {
                    val code = call.args["schemeCode"]?.jsonPrimitive?.content ?: "K"
                    engine.get_checklist(code).message
                }
                "get_deadlines" -> {
                    val famId = call.args["familyId"]?.jsonPrimitive?.content ?: ""
                    engine.get_deadlines(famId).message
                }
                "list_cases" -> {
                    val famId = call.args["familyId"]?.jsonPrimitive?.content ?: ""
                    engine.list_cases(famId).message
                }
                "get_policy_coverage" -> {
                    val polId = call.args["policyId"]?.jsonPrimitive?.content ?: ""
                    engine.get_policy_coverage(polId).message
                }
                "create_helper_task" -> {
                    val type = call.args["taskType"]?.jsonPrimitive?.content ?: "HELPER_CALLBACK"
                    val title = call.args["title"]?.jsonPrimitive?.content ?: "Caller Request"
                    val desc = call.args["description"]?.jsonPrimitive?.content ?: ""
                    engine.create_helper_task(type, title, desc, "", "", urgent = true).message
                }
                "end_call_summary" -> engine.end_call_summary().message
                else -> "Unsupported tool: ${call.name}"
            }
        }
        return FunctionResponsePart(
            call.name,
            JsonObject(
                mapOf(
                    "result" to JsonPrimitive(resultText),
                    "strictReplyLanguage" to JsonPrimitive("${currentLang.displayName} (${currentLang.nativeName})")
                )
            )
        )
    }

    @OptIn(PublicPreviewAPI::class)
    fun toggleMute() {
        val nextMuted = !_isMuted.value
        _isMuted.value = nextMuted
        if (nextMuted) {
            stopPlaybackAudio()
            scope.launch {
                try {
                    liveAudioJob?.cancel()
                    liveSession?.stopAudioConversation()
                } catch (_: Exception) {
                }
            }
        } else {
            val session = liveSession
            if (session != null && _transportMode.value == TransportMode.LIVE_VOICE_AUDIO) {
                liveAudioJob?.cancel()
                liveAudioJob = scope.launch {
                    try {
                        session.startAudioConversation(::handleLiveFunctionCall, ::handleLiveTranscription)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to resume Live audio after unmute: ${e.message}")
                    }
                }
            } else {
                pendingTtsSpeech?.let { (txt, lang) ->
                    pendingTtsSpeech = null
                    speakReply(txt, lang)
                }
            }
        }
    }

    private fun stopPlaybackAudio() {
        fallbackAudioJob?.cancel()
        try {
            activeAudioTrack?.stop()
            activeAudioTrack?.release()
        } catch (_: Exception) {
        } finally {
            activeAudioTrack = null
        }
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun closeCurrentSession() {
        liveAudioJob?.cancel()
        liveAudioJob = null
        try {
            liveSession?.stopAudioConversation()
            liveSession?.close()
        } catch (_: Exception) {
        } finally {
            liveSession = null
        }
    }

    fun disconnect() {
        stopPlaybackAudio()
        pendingTtsSpeech = null
        scope.launch {
            closeCurrentSession()
            _transportMode.value = TransportMode.IDLE
        }
    }

    fun shutdown() {
        disconnect()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val TAG = "LiveHelplineTransport"
        private const val PRIMARY_LIVE_MODEL = "gemini-3.1-flash-live-preview"
        private const val FALLBACK_LIVE_MODEL = "gemini-2.5-flash-native-audio-preview-12-2025"
    }
}
