package com.example.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

enum class TransportMode {
    IDLE,
    LIVE_VOICE_AUDIO,
    TEXT_PLUS_TTS_FALLBACK
}

/**
 * Full-duplex hands-free bidirectional voice transport for Bima Saathi.
 *
 * Primary path: Gemini Live API (`gemini-3.1-flash-live-preview`) pre-connected during the 3-second
 * countdown with continuous bidirectional audio streaming, embedded database/profile knowledge,
 * live web policy search, and Gmail policy-request / reply-checking function calls.
 *
 * Automatic hands-free fallback: If full-duplex Live audio cannot start on a device, automatically
 * activates continuous hands-free Voice Activity Detection (VAD) via AudioRecord + Gemini speech
 * synthesis (USAGE_MEDIA) + Android TTS fallback — still zero "Tap to Speak" needed!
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

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _voiceAmplitude = MutableStateFlow(0f)
    val voiceAmplitude: StateFlow<Float> = _voiceAmplitude.asStateFlow()

    private val _isToolBusy = MutableStateFlow(false)
    val isToolBusy: StateFlow<Boolean> = _isToolBusy.asStateFlow()

    @OptIn(PublicPreviewAPI::class)
    private var liveSession: LiveSession? = null
    private var liveAudioJob: Job? = null
    private var speakingIndicatorResetJob: Job? = null
    private var turnResponseWatchdogJob: Job? = null
    private var fallbackAudioJob: Job? = null
    private var activeAudioTrack: AudioTrack? = null
    @Volatile
    private var pendingCallerTurnBuffer: StringBuilder = StringBuilder()
    @Volatile
    private var lastNudgedCallerTurn: String = ""

    // Continuous hands-free VAD fallback capture state
    private var vadLoopJob: Job? = null
    private var activeAudioRecord: AudioRecord? = null
    private val vadRunningFlag = AtomicBoolean(false)
    private val vadPausedForProcessing = AtomicBoolean(false)

    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsInitComplete = false
    @Volatile
    private var ttsReady = false
    private var pendingTtsSpeech: Pair<String, AppLanguage>? = null

    val hasPendingSpeech: Boolean
        get() = pendingTtsSpeech != null

    // Callbacks wired by BimaSaathiViewModel
    var onToolLanguageChanged: ((AppLanguage) -> Unit)? = null
    var onLiveTranscript: ((speaker: String, delta: String) -> Unit)? = null
    var onSearchWebPolicies: (suspend (query: String, language: AppLanguage) -> String)? = null
    var onCheckActiveClaims: (suspend () -> String)? = null
    var onSaveClaimProgress: (suspend (existingCaseNumber: String, isNewCase: Boolean, claimCategory: String, incidentSummary: String, details: Map<String, String>) -> String)? = null
    var onRequestPolicyEmail: (suspend (existingCaseNumber: String, claimCategory: String, incidentSummary: String, details: Map<String, String>) -> String)? = null
    var onCheckInsurerEmailReply: (suspend (caseNumberHint: String) -> String)? = null
    var onHandsFreeSpeechCaptured: ((wavBytes: ByteArray) -> Unit)? = null
    var databaseContextProvider: (() -> String)? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsInitComplete = true
                ttsReady = (status == TextToSpeech.SUCCESS)
                if (ttsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                        }
                    })
                }
                val queued = pendingTtsSpeech
                pendingTtsSpeech = null
                if (queued != null && !_isMuted.value) {
                    speakReply(queued.first, queued.second)
                }
            }
        } catch (e: Exception) {
            ttsInitComplete = true
            ttsReady = false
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
                        description = "Switch the active conversation language (EN, HI, TE, TA, KN, MR)",
                        parameters = mapOf("language" to Schema.string("EN, HI, TE, TA, KN, or MR"))
                    ),
                    FunctionDeclaration(
                        name = "search_insurance_web",
                        description = "Search live Indian government portals and insurance companies for policies (e.g., new buffalo/livestock insurance, crop, health, life, advantages, and enrollment process)",
                        parameters = mapOf("query" to Schema.string("Caller question about insurance policies, advantages, or process"))
                    ),
                    FunctionDeclaration(
                        name = "check_active_claims",
                        description = "ALWAYS call this FIRST as soon as the caller chooses Option 2 (insurance claim / claim update) to check if the caller has any active or in-progress claim cases on file, along with their Case ID, already-collected details, next unanswered question, or insurer update status.",
                        parameters = emptyMap()
                    ),
                    FunctionDeclaration(
                        name = "save_claim_progress",
                        description = "Save or update the caller's claim progress immediately after they answer ANY claim intake question so that a Case ID is created/updated right away and full memory is preserved even if the caller hangs up and calls back later.",
                        parameters = mapOf(
                            "existingCaseNumber" to Schema.string("Existing Case ID like BS-2026-1234 if continuing an active case; leave blank if starting a brand new case"),
                            "isNewCase" to Schema.string("Set to 'true' ONLY when explicitly creating a brand new separate case (e.g. caller said NO to existing active claim); otherwise 'false'"),
                            "claimCategory" to Schema.string("HEALTH_SURGERY, LIVESTOCK_DEATH, CROP, LIFE, or OTHER"),
                            "incidentSummary" to Schema.string("Reason for hospital visit / medical condition / surgery / animal death / incident collected so far"),
                            "hospitalOrPlace" to Schema.string("Hospital name & city OR village/place if collected so far"),
                            "eventDate" to Schema.string("Visit, admission, surgery, or incident date if collected so far"),
                            "estimatedBill" to Schema.string("Estimated bill or loss amount if collected so far"),
                            "paymentMethod" to Schema.string("Payment method (cashless, cash, partial, loan) if collected so far"),
                            "extraDetails" to Schema.string("Any additional notes or answers collected so far")
                        )
                    ),
                    FunctionDeclaration(
                        name = "request_policy_documents_via_email",
                        description = "ONLY after collecting the caller's claim details one question at a time (for health: 1. reason/condition, 2. hospital & city, 3. visit/admission date, 4. estimated bill, 5. payment method; for livestock: animal & cause, ear tag, date/time, vet status), send a policy-document & coverage-balance request email to ashishallu4@gmail.com.",
                        parameters = mapOf(
                            "existingCaseNumber" to Schema.string("Existing Case ID like BS-2026-1234 if already created via save_claim_progress; leave blank if none yet"),
                            "claimCategory" to Schema.string("HEALTH_SURGERY, LIVESTOCK_DEATH, CROP, LIFE, or OTHER"),
                            "incidentSummary" to Schema.string("Exact reason for hospital visit / medical condition / surgery / buffalo death / incident"),
                            "hospitalOrPlace" to Schema.string("Hospital name and city OR village/place of incident"),
                            "eventDate" to Schema.string("Date of hospital visit, admission, surgery, death, or incident"),
                            "estimatedBill" to Schema.string("Estimated or total bill / loss amount (e.g. Rs 85,000)"),
                            "paymentMethod" to Schema.string("How the caller paid or plans to pay (e.g. cashless, paid out of pocket, partial, bank loan)"),
                            "extraDetails" to Schema.string("Any additional collected details such as ear tag number, vet post-mortem status, or policy hints")
                        )
                    ),
                    FunctionDeclaration(
                        name = "check_insurer_email_reply",
                        description = "Check Gmail for any reply and attached insurance documents from ashishallu4@gmail.com for an active case, calculate how much claim amount the caller can avail for their condition, complete the claim paperwork PDF, and save it to Recent Documents.",
                        parameters = mapOf(
                            "caseNumber" to Schema.string("Optional Case ID like BS-2026-1234 if checking a specific active claim")
                        )
                    ),
                    FunctionDeclaration(
                        name = "get_checklist",
                        description = "Get verified checklist documents and deadline rules for scheme code A-K",
                        parameters = mapOf("schemeCode" to Schema.string("Scheme code A through K"))
                    ),
                    FunctionDeclaration(
                        name = "create_helper_task",
                        description = "Create an NGO helper callback or field verification task",
                        parameters = mapOf(
                            "taskType" to Schema.string("Task type e.g. HELPER_CALLBACK or VET_VERIFICATION"),
                            "title" to Schema.string("Short task title"),
                            "description" to Schema.string("Task details")
                        )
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
        includeTools: Boolean = true,
        includeTranscription: Boolean = true
    ) = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
        modelName = modelName,
        generationConfig = liveGenerationConfig {
            responseModality = ResponseModality.AUDIO
            speechConfig = SpeechConfig(voice = Voice(VOICE_NAME))
            if (includeTools && includeTranscription) {
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
            }
        },
        tools = if (includeTools) liveTools else null,
        systemInstruction = content {
            if (includeTools) {
                val dbContext = databaseContextProvider?.invoke().orEmpty()
                text(
                    "You are Bima Saathi, a super-fast, warm, natural bidirectional voice assistant for rural Indian families (Prashanti Balamandira Trust).\n" +
                        "STRICT LANGUAGE LOCK: RESPOND 100% STRICTLY IN ${language.displayName} (${language.nativeName}, BCP-47: ${language.localeTag}). " +
                        (if (language != AppLanguage.EN) {
                            "NEVER speak English sentences. Translate every policy name explanation, coverage amount, document list, and email result completely into natural spoken ${language.displayName}.\n"
                        } else "") +
                        "MULTILINGUAL & CODE-MIXED LISTENING (CRITICAL): The caller is speaking ${language.displayName} (${language.nativeName}) and may naturally mix in basic English words (like 'one', 'two', 'crop', 'buffalo', 'insurance', 'hospital', 'surgery', 'claim', 'help'). " +
                        "ALWAYS understand BOTH native ${language.displayName} words (even if phonetically transcribed in Latin script) AND basic English words seamlessly, and ALWAYS reply warmly in ${language.displayName}!\n" +
                        "OPTION RECOGNITION (RESPOND IMMEDIATELY):\n" +
                        "- Option 1 (Policies, Benefits & General Questions): '1', 'one', Telugu 'ఒకటి / okati / wokati', Hindi 'एक / ek', Tamil 'ஒன்று / ondru / onnu', Kannada 'ಒಂದು / ondu', Marathi 'एक / ek'. Immediately greet Option 1 in ${language.displayName} and ask what insurance they want (crop, buffalo/livestock, health, life, or accident).\n" +
                        "- Option 2 (Insurance Claim / Active Claim Update): '2', 'two', Telugu 'రెండు / rendu', Hindi 'दो / do', Tamil 'இரண்டு / irandu / rendu', Kannada 'ಎರಡು / eradu', Marathi 'दोन / don'. IMMEDIATELY call `check_active_claims` BEFORE asking any new claim questions!\n" +
                        "- Do NOT call `set_language` unless the caller explicitly asks to switch to a DIFFERENT language than ${language.displayName}.\n" +
                        "VOICE STYLE: Natural, conversational, swift, clear, concise spoken sentences. Never mention pressing keypad buttons — this is a pure hands-free voice conversation (say 'Say 1' or 'Say 2', never 'Press 1'). NEVER read out a call summary when ending the call.\n\n" +
                        "CONVERSATION MODES:\n" +
                        "1. GENERAL INSURANCE ADVISOR (Option 1 or ANY question about crop, buffalo/livestock, health, life, or accident insurance):\n" +
                        "   - ALWAYS call `search_insurance_web` immediately when the caller asks about ANY insurance policy (like crop insurance, buying a new buffalo, health cover, life cover, or comparing policies). This fetches live real-time data AND displays clear policy cards right on the caller's screen!\n" +
                        "   - Right after receiving the tool result, explain the policies warmly in simple, everyday village-friendly words with ZERO complicated insurance jargon: (a) what policies are available (govt subsidized + company options), (b) how each one benefits them in real life, (c) WHICH ONE IS BEST for them and why, and (d) the easy step-by-step way to apply. Also mention that they can see all the policy cards on their screen right now.\n\n" +
                        "2. INSURANCE CLAIMING & ACTIVE CASE CONTINUITY WORKFLOW (Option 2 or when caller wants to file/check a claim):\n" +
                        "   - STEP 0 — MANDATORY ACTIVE CLAIM MEMORY CHECK (CRITICAL):\n" +
                        "     * As soon as the caller chooses Option 2 or mentions a claim/update, IMMEDIATELY call `check_active_claims`.\n" +
                        "     * IF ONE OR MORE ACTIVE CLAIMS EXIST: Clearly mention the most recent active claim's Case ID (e.g. BS-2026-XXXX), what it is for, and its current stage, then ask ONLY: 'Are you calling about this active claim [Case ID]?' (in ${language.displayName}). STOP & WAIT for YES or NO.\n" +
                        "     * IF CALLER SAYS YES (Continue Existing Case):\n" +
                        "       - NEVER make them re-explain what they already told us! Review every detail already on file for that Case ID.\n" +
                        "       - If intake details are still incomplete (status INTAKE / DETAILS_PENDING), briefly acknowledge what is already saved and ask ONLY the NEXT single unanswered question! After each answer, call `save_claim_progress` with that `existingCaseNumber` and `isNewCase='false'`.\n" +
                        "       - If the insurer document request email was already sent (status DOCUMENTS_PENDING), immediately call `check_insurer_email_reply(caseNumber=...)` and give them the live update.\n" +
                        "       - If the claim packet is already generated (status READY_TO_PRINT), clearly share their verified eligible claim amount, remind them the completed packet is in Recent Documents, and list any remaining original hospital/claimant documents needed.\n" +
                        "     * IF CALLER SAYS NO (New Separate Case): Treat this as a BRAND NEW case! Do not overwrite the older active case. Start fresh from Step 1 below, and on their first answer call `save_claim_progress` with `isNewCase='true'` so a brand new Case ID is created and announced to them.\n" +
                        "     * IF NO ACTIVE CLAIMS EXIST: Start fresh from Step 1 below.\n" +
                        "   - IRONCLAD ONE-QUESTION-AT-A-TIME RULE (CRITICAL): NEVER ask 2 or more questions in the same reply! Ask ONLY ONE short, simple question per turn, then STOP and WAIT for the caller to answer before asking the next question. Keep every turn smooth, calm, and easy to follow.\n" +
                        "   - INCREMENTAL CASE MEMORY SAVING (CRITICAL): Every time the caller answers an intake step, call `save_claim_progress` with the collected details so their Case ID and progress are permanently stored right away—even if the call drops or they hang up mid-conversation!\n" +
                        "   - Use the claimant's saved profile details below (name, policy number, insurer, village, mobile) so you never re-ask details already on file. If the caller already answered a step in this or a previous call, skip it and ask ONLY the next unanswered question.\n" +
                        "   - HEALTH / HOSPITAL / SURGERY CLAIM (STRICT STEP-BY-STEP, 1 QUESTION PER TURN):\n" +
                        "     * Step 1: Ask ONLY the reason for the hospital visit or the medical condition/surgery. (STOP & WAIT -> call `save_claim_progress`)\n" +
                        "     * Step 2: Briefly acknowledge, then ask ONLY which hospital and city it is. (STOP & WAIT -> call `save_claim_progress`)\n" +
                        "     * Step 3: Briefly acknowledge, then ask ONLY when the visit, admission, or surgery happened. (STOP & WAIT -> call `save_claim_progress`)\n" +
                        "     * Step 4: Briefly acknowledge, then ask ONLY the estimated or total hospital bill amount. (STOP & WAIT -> call `save_claim_progress`)\n" +
                        "     * Step 5: Briefly acknowledge, then ask ONLY how they paid or plan to pay (cashless, out of pocket, or partial). (STOP & WAIT)\n" +
                        "   - LIVESTOCK / BUFFALO DEATH CLAIM (STRICT STEP-BY-STEP, 1 QUESTION PER TURN):\n" +
                        "     * Step 1: Ask ONLY which animal and what caused the death. (STOP & WAIT -> call `save_claim_progress`)\n" +
                        "     * Step 2: Ask ONLY the ear tag / RFID number. (STOP & WAIT -> call `save_claim_progress`)\n" +
                        "     * Step 3: Ask ONLY the date and time of death. (STOP & WAIT -> call `save_claim_progress`)\n" +
                        "     * Step 4: Ask ONLY whether a veterinary doctor or post-mortem has been arranged. (STOP & WAIT)\n" +
                        "   - CROP / LIFE / ACCIDENT CLAIM (STRICT 1 QUESTION PER TURN): Step 1 what happened -> Step 2 when it happened -> Step 3 location and estimated loss.\n" +
                        "   - ONCE ALL STEPS ARE COLLECTED: Immediately call `request_policy_documents_via_email` passing `existingCaseNumber` (if already created via `save_claim_progress`) plus every collected field (claimCategory, incidentSummary, hospitalOrPlace, eventDate, estimatedBill, paymentMethod, extraDetails). This sends the email from our authorized NGO desk (alluashish04@gmail.com) to ashishallu4@gmail.com requesting all relevant insurance documents for their reported condition, and watches automatically for the reply.\n" +
                        "   - CHECKING REPLIES & PAPERWORK: Whenever the caller asks to check the reply or says the insurer replied, call `check_insurer_email_reply` immediately. Explain warmly in ${language.displayName} how much claim amount they can avail for their condition (Total Coverage, Used, Remaining, Eligible Claim Amount), and confirm that the completed claim paperwork has been saved in Recent Documents in the app!\n\n" +
                        "SAFETY: If anyone is actively bleeding, unconscious, or in immediate medical danger, tell them to call 112 or 108 first. Never ask for bank PIN, card CVV, or bank OTP.\n\n" +
                        "LOADED DATABASE, USER PROFILE & ACTIVE CLAIMS MEMORY:\n$dbContext\n\n" +
                        "Opening greeting to speak when the call starts: \"$initialGreeting\""
                )
            } else {
                text(
                    "You are a warm, polite Indian voice assistant for Bima Saathi.\n" +
                        "STRICT LANGUAGE LOCK: Speak 100% strictly in ${language.displayName} (${language.nativeName}, BCP-47: ${language.localeTag}).\n" +
                        (if (language != AppLanguage.EN) {
                            "Translate any English phrases naturally into ${language.displayName} as you speak. Do NOT speak English sentences.\n"
                        } else "") +
                        "Speak ONLY the requested message warmly and clearly with zero extra commentary."
                )
            }
        }
    )

    /**
     * Pre-connects the Gemini Live WebSocket during the 3-second countdown so that when the
     * countdown reaches 0, the bidirectional voice agent is already live and responds immediately
     * with zero setup lag.
     */
    @OptIn(PublicPreviewAPI::class)
    suspend fun preConnectVoiceSession(
        initialGreeting: String,
        explicitLanguage: AppLanguage
    ): Boolean {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        stopContinuousVadLoop()
        closeCurrentSession()
        _isMuted.value = false

        if (!hasMic) {
            _transportMode.value = TransportMode.TEXT_PLUS_TTS_FALLBACK
            _statusNote.value = LocalizedCopy.transportMicOffNote(explicitLanguage)
            return false
        }

        return try {
            val session = connectWithModelFallback(explicitLanguage, initialGreeting)
            liveSession = session
            _transportMode.value = TransportMode.LIVE_VOICE_AUDIO
            _statusNote.value = LocalizedCopy.handsFreeListeningLabel(explicitLanguage)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gemini Live pre-connect unavailable, activating hands-free VAD fallback: ${e.message}")
            _transportMode.value = TransportMode.TEXT_PLUS_TTS_FALLBACK
            _statusNote.value = LocalizedCopy.handsFreeListeningLabel(explicitLanguage)
            false
        }
    }

    /**
     * Starts active hands-free audio streaming on the pre-connected Live session (or launches
     * hands-free continuous VAD fallback if Live WebSocket is unavailable) and speaks the greeting.
     */
    @OptIn(PublicPreviewAPI::class)
    fun activateConnectedCall(initialGreeting: String, explicitLanguage: AppLanguage) {
        val session = liveSession
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (session != null && _transportMode.value == TransportMode.LIVE_VOICE_AUDIO && hasMic) {
            var greetingSent = false
            _isListening.value = true
            liveAudioJob?.cancel()
            liveAudioJob = scope.launch {
                try {
                    session.startAudioConversation(::handleLiveFunctionCall, ::handleLiveTranscription)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Live audio conversation ended/failed, switching to hands-free VAD fallback: ${e.message}")
                    closeCurrentSession()
                    if (_transportMode.value == TransportMode.LIVE_VOICE_AUDIO) {
                        _transportMode.value = TransportMode.TEXT_PLUS_TTS_FALLBACK
                        _statusNote.value = LocalizedCopy.handsFreeListeningLabel(explicitLanguage)
                        if (!greetingSent && !_isMuted.value) {
                            speakReply(initialGreeting, explicitLanguage)
                        }
                        startContinuousVadLoop()
                    }
                }
            }

            scope.launch {
                delay(180L)
                if (liveSession === session && _transportMode.value == TransportMode.LIVE_VOICE_AUDIO) {
                    try {
                        _isSpeaking.value = true
                        session.send(
                            "Call connected now. RESPOND ONLY IN ${explicitLanguage.displayName} (${explicitLanguage.nativeName}). " +
                                "Warmly speak this opening greeting right now: $initialGreeting"
                        )
                        greetingSent = true
                        scheduleSpeakingFlagReset(5_500L)
                    } catch (e: Exception) {
                        _isSpeaking.value = false
                        greetingSent = true
                        Log.w(TAG, "Initial Live greeting send failed, speaking via neural fallback: ${e.message}")
                        speakReply(initialGreeting, explicitLanguage)
                    }
                }
            }
        } else {
            _transportMode.value = TransportMode.TEXT_PLUS_TTS_FALLBACK
            _statusNote.value = if (hasMic) {
                LocalizedCopy.handsFreeListeningLabel(explicitLanguage)
            } else {
                LocalizedCopy.transportMicOffNote(explicitLanguage)
            }
            speakReply(initialGreeting, explicitLanguage)
            if (hasMic) {
                startContinuousVadLoop()
            }
        }
    }

    /**
     * Convenience wrapper for immediate connect (used by mid-call language switching and tests).
     */
    fun connectVoiceOrFallback(initialGreeting: String, explicitLanguage: AppLanguage? = null) {
        val selectedLang = explicitLanguage ?: engine.state.value.language
        scope.launch {
            val liveConnected = preConnectVoiceSession(initialGreeting, selectedLang)
            if (liveConnected) {
                engine.clearPreSeededGreetingForLiveStream()
            }
            activateConnectedCall(initialGreeting, selectedLang)
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun connectWithModelFallback(
        language: AppLanguage,
        initialGreeting: String
    ): LiveSession {
        return try {
            withTimeout(10_000L) {
                createLiveModel(
                    modelName = PRIMARY_LIVE_MODEL,
                    language = language,
                    initialGreeting = initialGreeting,
                    includeTools = true,
                    includeTranscription = true
                ).connect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (primaryErr: Exception) {
            Log.w(TAG, "Primary Live model with transcription failed (${primaryErr.message}); retrying without transcription")
            try {
                withTimeout(10_000L) {
                    createLiveModel(
                        modelName = PRIMARY_LIVE_MODEL,
                        language = language,
                        initialGreeting = initialGreeting,
                        includeTools = true,
                        includeTranscription = false
                    ).connect()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (secondErr: Exception) {
                if (language == AppLanguage.KN) throw secondErr
                Log.w(TAG, "Primary Live model $PRIMARY_LIVE_MODEL failed, retrying $FALLBACK_LIVE_MODEL: ${secondErr.message}")
                withTimeout(10_000L) {
                    createLiveModel(
                        modelName = FALLBACK_LIVE_MODEL,
                        language = language,
                        initialGreeting = initialGreeting,
                        includeTools = true,
                        includeTranscription = false
                    ).connect()
                }
            }
        }
    }

    fun reconnectForLanguage(language: AppLanguage, promptToSpeak: String) {
        stopContinuousVadLoop()
        stopPlaybackAudio()
        pendingTtsSpeech = null
        connectVoiceOrFallback(promptToSpeak, explicitLanguage = language)
    }

    /**
     * Injects a real-time update into the active Live voice agent (for example, when a Gmail reply
     * from ashishallu4@gmail.com arrives in the background!) so Bima Saathi announces it aloud immediately.
     */
    @OptIn(PublicPreviewAPI::class)
    fun announceProactiveUpdate(messageInLanguage: String, language: AppLanguage) {
        if (messageInLanguage.isBlank() || _isMuted.value) return
        val session = liveSession
        if (_transportMode.value == TransportMode.LIVE_VOICE_AUDIO && session != null) {
            scope.launch {
                try {
                    _isSpeaking.value = true
                    session.send(
                        "IMPORTANT UPDATE FOR CALLER. RESPOND ONLY IN ${language.displayName} (${language.nativeName}). " +
                            "Announce this clearly and warmly right now: $messageInLanguage"
                    )
                    scheduleSpeakingFlagReset(6_000L)
                } catch (e: Exception) {
                    _isSpeaking.value = false
                    speakReply(messageInLanguage, language)
                }
            }
        } else {
            speakReply(messageInLanguage, language)
        }
    }

    @OptIn(PublicPreviewAPI::class)
    fun sendDirectLiveUserTurn(userInput: String, language: AppLanguage): Boolean {
        val session = liveSession ?: return false
        if (_transportMode.value != TransportMode.LIVE_VOICE_AUDIO) return false
        scope.launch {
            try {
                _isSpeaking.value = true
                session.send(
                    "The caller typed/sent this message during the active voice call: \"$userInput\". " +
                        "RESPOND ONLY IN ${language.displayName} (${language.nativeName}). " +
                        "Follow all Option 1 / Option 2 / Active Claim Memory / one-question-at-a-time rules and call the appropriate tools immediately."
                )
                scheduleSpeakingFlagReset(6_000L)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isSpeaking.value = false
                Log.w(TAG, "Direct Live user turn send failed: ${e.message}")
            }
        }
        return true
    }

    @OptIn(PublicPreviewAPI::class)
    fun sendTypedOrKeypadTurn(userInput: String, serverReply: String, language: AppLanguage) {
        if (_isMuted.value) return
        val session = liveSession
        if (_transportMode.value == TransportMode.LIVE_VOICE_AUDIO && session != null) {
            scope.launch {
                try {
                    _isSpeaking.value = true
                    session.send(
                        "Caller said: $userInput\n" +
                            "RESPOND ONLY IN ${language.displayName} (${language.nativeName}). " +
                            "Speak this response aloud naturally in ${language.displayName}: $serverReply"
                    )
                    scheduleSpeakingFlagReset(5_500L)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _isSpeaking.value = false
                    Log.w(TAG, "Live session send failed, speaking via neural fallback: ${e.message}")
                    speakReply(serverReply, language)
                }
            }
        } else {
            speakReply(serverReply, language)
        }
    }

    fun setVadProcessingPause(paused: Boolean) {
        vadPausedForProcessing.set(paused)
    }

    /**
     * Speaks a helpline reply aloud using Gemini 3.1 Flash Live neural audio (all 6 languages)
     * with automatic Android TTS fallback.
     */
    fun speakReply(text: String, language: AppLanguage) {
        if (text.isBlank() || _isMuted.value) return
        synthesizeVoiceViaGeminiLive(text, language)
    }

    fun speakTts(text: String, language: AppLanguage) {
        if (text.isBlank() || _isMuted.value) return
        speakAndroidTtsFallback(text, language)
    }

    private fun scheduleSpeakingFlagReset(delayMs: Long) {
        speakingIndicatorResetJob?.cancel()
        speakingIndicatorResetJob = scope.launch {
            delay(delayMs)
            if (fallbackAudioJob?.isActive != true) {
                _isSpeaking.value = false
            }
        }
    }

    private fun speakAndroidTtsFallback(text: String, language: AppLanguage): Boolean {
        if (text.isBlank() || _isMuted.value) return false
        if (!ttsInitComplete) {
            pendingTtsSpeech = text to language
            return false
        }
        val engineTts = tts
        if (!ttsReady || engineTts == null) return false

        val locale = localeForLanguage(language)
        val langSupport = try {
            engineTts.setLanguage(locale)
        } catch (_: Exception) {
            TextToSpeech.LANG_NOT_SUPPORTED
        }

        if (langSupport >= TextToSpeech.LANG_AVAILABLE || language == AppLanguage.EN) {
            return try {
                engineTts.setSpeechRate(if (engine.state.value.isSlowSpeech) 0.72f else 0.96f)
                val res = engineTts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bima_${System.currentTimeMillis()}")
                res == TextToSpeech.SUCCESS
            } catch (e: Exception) {
                Log.w(TAG, "Android TTS speak failed: ${e.message}")
                false
            }
        }
        return false
    }

    @OptIn(PublicPreviewAPI::class)
    private fun synthesizeVoiceViaGeminiLive(text: String, language: AppLanguage) {
        fallbackAudioJob?.cancel()
        try {
            tts?.stop()
        } catch (_: Exception) {
        }

        lateinit var currentJob: Job
        currentJob = scope.launch(Dispatchers.IO) {
            var track: AudioTrack? = null
            var session: LiveSession? = null
            var receivedAudio = false
            try {
                _isSpeaking.value = true
                session = connectSynthesisSession(text, language)
                session.send(
                    "Read aloud warmly and clearly strictly in ${language.displayName} (${language.nativeName}), " +
                        "without adding extra commentary: $text"
                )

                val minBuf = AudioTrack.getMinBufferSize(
                    OUTPUT_SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(8192)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(OUTPUT_SAMPLE_RATE_HZ)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                activeAudioTrack = track
                track.play()

                withTimeout(30_000L) {
                    session.receive().collect { serverMsg ->
                        if (_isMuted.value || !isActive) {
                            session.stopReceiving()
                            return@collect
                        }
                        if (serverMsg is LiveServerContent) {
                            serverMsg.content?.parts?.forEach { part ->
                                if (part is InlineDataPart && part.mimeType.startsWith("audio")) {
                                    if (part.inlineData.isNotEmpty()) {
                                        receivedAudio = true
                                        track.write(part.inlineData, 0, part.inlineData.size)
                                    }
                                }
                            }
                            if (serverMsg.turnComplete) {
                                session.stopReceiving()
                            }
                        }
                    }
                }

                if (receivedAudio && !_isMuted.value) {
                    val silenceTail = ByteArray((OUTPUT_SAMPLE_RATE_HZ * 2 * 180) / 1000)
                    track.write(silenceTail, 0, silenceTail.size)
                    delay(220L)
                }

                if (!receivedAudio && !_isMuted.value) {
                    withContext(Dispatchers.Main) {
                        speakAndroidTtsFallback(text, language)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini neural speech synthesis failed, falling back to Android TTS: ${e.message}")
                withContext(Dispatchers.Main) {
                    speakAndroidTtsFallback(text, language)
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
                if (fallbackAudioJob === currentJob) {
                    _isSpeaking.value = false
                }
            }
        }
        fallbackAudioJob = currentJob
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun connectSynthesisSession(text: String, language: AppLanguage): LiveSession {
        return try {
            withTimeout(10_000L) {
                createLiveModel(
                    modelName = PRIMARY_LIVE_MODEL,
                    language = language,
                    initialGreeting = text,
                    includeTools = false,
                    includeTranscription = false
                ).connect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (primaryErr: Exception) {
            if (language == AppLanguage.KN) throw primaryErr
            withTimeout(10_000L) {
                createLiveModel(
                    modelName = FALLBACK_LIVE_MODEL,
                    language = language,
                    initialGreeting = text,
                    includeTools = false,
                    includeTranscription = false
                ).connect()
            }
        }
    }

    // ==================== CONTINUOUS HANDS-FREE VAD FALLBACK ====================

    /**
     * Automatically listens for caller speech in the background (no "Tap to Speak" needed!)
     * when running on the fallback transport. Detects speech onset, buffers utterance with pre-roll,
     * detects pause/silence (~1.05s), and emits WAV bytes automatically for instant transcription & reply.
     */
    @SuppressLint("MissingPermission")
    private fun startContinuousVadLoop() {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic || vadRunningFlag.getAndSet(true)) return

        val minBuf = AudioRecord.getMinBufferSize(
            INPUT_SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            vadRunningFlag.set(false)
            return
        }
        val bufferSize = (minBuf * 2).coerceAtLeast(4096)
        val recorder = createAudioRecord(bufferSize)
        if (recorder == null) {
            vadRunningFlag.set(false)
            return
        }

        activeAudioRecord = recorder
        _isListening.value = true

        vadLoopJob = scope.launch(Dispatchers.IO) {
            val readBuf = ByteArray(1600) // ~50ms frame at 16kHz 16-bit mono
            val preRollFrames = ArrayDeque<ByteArray>(6)
            val utteranceBuffer = ByteArrayOutputStream()
            var inSpeech = false
            var speechStartMs = 0L
            var lastVoiceMs = 0L

            try {
                recorder.startRecording()
                while (isActive && vadRunningFlag.get()) {
                    val read = recorder.read(readBuf, 0, readBuf.size)
                    if (read <= 0) {
                        delay(20L)
                        continue
                    }

                    // Do not capture echo while muted, AI is speaking, or processing a turn
                    if (_isMuted.value || _isSpeaking.value || vadPausedForProcessing.get()) {
                        if (inSpeech) {
                            inSpeech = false
                            utteranceBuffer.reset()
                        }
                        preRollFrames.clear()
                        _voiceAmplitude.value = 0f
                        continue
                    }

                    val rms = computeNormalizedRms(readBuf, read)
                    _voiceAmplitude.value = rms
                    val now = System.currentTimeMillis()
                    val frameCopy = readBuf.copyOf(read)

                    if (!inSpeech) {
                        if (preRollFrames.size >= 5) preRollFrames.removeFirst()
                        preRollFrames.addLast(frameCopy)

                        if (rms >= VAD_SPEECH_START_RMS) {
                            inSpeech = true
                            speechStartMs = now
                            lastVoiceMs = now
                            utteranceBuffer.reset()
                            preRollFrames.forEach { utteranceBuffer.write(it) }
                            preRollFrames.clear()
                        }
                    } else {
                        utteranceBuffer.write(frameCopy)
                        if (rms >= VAD_SPEECH_CONTINUE_RMS) {
                            lastVoiceMs = now
                        }
                        val silenceElapsed = now - lastVoiceMs
                        val speechDuration = now - speechStartMs
                        if (silenceElapsed >= VAD_SILENCE_END_MS || speechDuration >= MAX_UTTERANCE_MS) {
                            inSpeech = false
                            val pcm = utteranceBuffer.toByteArray()
                            utteranceBuffer.reset()
                            if (pcm.size >= MIN_UTTERANCE_PCM_BYTES && speechDuration >= MIN_SPEECH_DURATION_MS) {
                                vadPausedForProcessing.set(true)
                                val wav = encodePcmToWav(pcm, INPUT_SAMPLE_RATE_HZ, 1, 16)
                                withContext(Dispatchers.Main) {
                                    onHandsFreeSpeechCaptured?.invoke(wav)
                                }
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Hands-free VAD capture stopped: ${e.message}")
            } finally {
                try {
                    if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        recorder.stop()
                    }
                } catch (_: Exception) {
                }
                try {
                    recorder.release()
                } catch (_: Exception) {
                }
                if (activeAudioRecord === recorder) activeAudioRecord = null
                vadRunningFlag.set(false)
                _isListening.value = false
                _voiceAmplitude.value = 0f
            }
        }
    }

    private fun stopContinuousVadLoop() {
        vadRunningFlag.set(false)
        vadPausedForProcessing.set(false)
        vadLoopJob?.cancel()
        vadLoopJob = null
        try {
            activeAudioRecord?.let { rec ->
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
                rec.release()
            }
        } catch (_: Exception) {
        } finally {
            activeAudioRecord = null
            _isListening.value = false
            _voiceAmplitude.value = 0f
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(bufferSize: Int): AudioRecord? {
        val sources = listOf(MediaRecorder.AudioSource.VOICE_COMMUNICATION, MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC)
        for (source in sources) {
            try {
                val rec = AudioRecord(
                    source,
                    INPUT_SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize
                )
                if (rec.state == AudioRecord.STATE_INITIALIZED) {
                    return rec
                }
                rec.release()
            } catch (e: Exception) {
                Log.w(TAG, "AudioRecord source $source unavailable: ${e.message}")
            }
        }
        return null
    }

    private fun computeNormalizedRms(pcm16Le: ByteArray, length: Int): Float {
        if (length < 2) return 0f
        var sumSq = 0.0
        val sampleCount = length / 2
        var i = 0
        while (i + 1 < length) {
            val lo = pcm16Le[i].toInt() and 0xFF
            val hi = pcm16Le[i + 1].toInt()
            val sample = (hi shl 8) or lo
            sumSq += (sample * sample).toDouble()
            i += 2
        }
        val rms = sqrt(sumSq / sampleCount.coerceAtLeast(1))
        return (rms / 8000.0).toFloat().coerceIn(0f, 1f)
    }

    private fun encodePcmToWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalDataLen = pcmData.size + 36
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }.array()
        return header + pcmData
    }

    // ==================== LIVE TRANSCRIPTION & TOOL HANDLERS ====================

    @OptIn(PublicPreviewAPI::class)
    private fun handleLiveTranscription(input: Transcription?, output: Transcription?) {
        val callerText = input?.text?.takeIf { it.isNotBlank() }
        val botText = output?.text?.takeIf { it.isNotBlank() }
        if (callerText != null || botText != null) {
            scope.launch(Dispatchers.Main) {
                if (callerText != null) {
                    _isSpeaking.value = false
                    _isListening.value = true
                    onLiveTranscript?.invoke("Caller", callerText)
                    synchronized(pendingCallerTurnBuffer) {
                        if (pendingCallerTurnBuffer.isNotEmpty() &&
                            !pendingCallerTurnBuffer.last().isWhitespace() &&
                            !callerText.first().isWhitespace()
                        ) {
                            pendingCallerTurnBuffer.append(' ')
                        }
                        pendingCallerTurnBuffer.append(callerText)
                    }
                    scheduleTurnResponseWatchdog()
                }
                if (botText != null) {
                    turnResponseWatchdogJob?.cancel()
                    synchronized(pendingCallerTurnBuffer) {
                        pendingCallerTurnBuffer.clear()
                    }
                    lastNudgedCallerTurn = ""
                    _isSpeaking.value = true
                    scheduleSpeakingFlagReset(2_200L)
                    onLiveTranscript?.invoke("Bima Saathi", botText)
                }
            }
        }
    }

    /**
     * Guarantees zero silence on short or regional-language utterances (e.g. Telugu "ఒకటి" / "రెండు",
     * Hindi "एक" / "दो", or code-mixed speech): if Gemini Live transcribes the caller's speech
     * but server-side VAD hesitates to trigger a reply within 2.5s, this sends an explicit
     * turn-complete prompt over the same Live session so the agent responds aloud immediately.
     */
    @OptIn(PublicPreviewAPI::class)
    private fun scheduleTurnResponseWatchdog() {
        turnResponseWatchdogJob?.cancel()
        turnResponseWatchdogJob = scope.launch {
            delay(2_500L)
            if (_isMuted.value || _isSpeaking.value || _isToolBusy.value) return@launch
            val session = liveSession ?: return@launch
            if (_transportMode.value != TransportMode.LIVE_VOICE_AUDIO) return@launch
            val utterance = synchronized(pendingCallerTurnBuffer) {
                pendingCallerTurnBuffer.toString().trim()
            }
            if (utterance.isBlank() || utterance == lastNudgedCallerTurn) return@launch
            lastNudgedCallerTurn = utterance
            val activeLang = engine.state.value.language
            try {
                _isSpeaking.value = true
                session.send(
                    "The caller just spoke to you in ${activeLang.displayName} (possibly mixing basic English words): \"$utterance\". " +
                        "Understand what they meant (remember: '1'/'one'/'ఒకటి'/'okati'/'wokati'/'एक'/'ஒன்று'/'ಒಂದು' means Option 1 Policy Questions; " +
                        "'2'/'two'/'రెండు'/'rendu'/'दो'/'இரண்டு'/'ಎರಡು'/'दोन' means Option 2 Insurance Claim — if Option 2, call `check_active_claims` FIRST to check if they have an active claim to resume!). " +
                        "Respond aloud IMMEDIATELY and warmly strictly in ${activeLang.displayName} (${activeLang.nativeName})! " +
                        "If they asked about any insurance policy (like crop, buffalo/livestock, health, or life), call `search_insurance_web` first so the policy cards appear on screen."
                )
                scheduleSpeakingFlagReset(6_000L)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isSpeaking.value = false
                Log.w(TAG, "Live turn watchdog nudge failed: ${e.message}")
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private fun handleLiveFunctionCall(call: FunctionCallPart): FunctionResponsePart {
        turnResponseWatchdogJob?.cancel()
        val currentLang = engine.state.value.language
        _isToolBusy.value = true
        val resultText = try {
            runBlocking(Dispatchers.IO) {
                when (call.name) {
                    "set_language" -> {
                        val langStr = call.args["language"]?.jsonPrimitive?.content ?: currentLang.code
                        val parsed = AppLanguage.fromCode(langStr)
                        if (parsed == currentLang) {
                            "Already speaking in ${currentLang.displayName} (${currentLang.nativeName}). Continue helping the caller directly in ${currentLang.displayName}."
                        } else {
                            val res = engine.set_language(parsed.code)
                            scope.launch { onToolLanguageChanged?.invoke(parsed) }
                            res.message
                        }
                    }
                    "search_insurance_web" -> {
                        val query = call.args["query"]?.jsonPrimitive?.content ?: ""
                        val handler = onSearchWebPolicies
                        val fetched = if (handler != null) {
                            try {
                                withTimeout(6_200L) { handler.invoke(query, currentLang) }
                            } catch (e: Exception) {
                                Log.w(TAG, "Live policy fetch timed out/failed (${e.message}); returning instant catalog")
                                ""
                            }
                        } else {
                            ""
                        }
                        fetched.ifBlank {
                            val fallback = com.example.data.model.RuralPolicyCatalog.fallbackShowcaseForQuery(query, currentLang)
                            com.example.data.model.RuralPolicyCatalog.formatForVoiceAgent(fallback, currentLang)
                        }
                    }
                    "check_active_claims" -> {
                        val handler = onCheckActiveClaims
                        if (handler != null) {
                            try {
                                withTimeout(6_000L) { handler.invoke() }
                            } catch (e: Exception) {
                                "NO_ACTIVE_CLAIMS: Could not load active claims (${e.localizedMessage.orEmpty()}). Start a new claim intake."
                            }
                        } else {
                            "NO_ACTIVE_CLAIMS: Start a new claim intake asking one question at a time."
                        }
                    }
                    "save_claim_progress" -> {
                        val existingCaseNo = call.args["existingCaseNumber"]?.jsonPrimitive?.content ?: ""
                        val isNewCase = call.args["isNewCase"]?.jsonPrimitive?.content?.equals("true", ignoreCase = true) == true
                        val category = call.args["claimCategory"]?.jsonPrimitive?.content ?: "OTHER"
                        val summary = call.args["incidentSummary"]?.jsonPrimitive?.content ?: ""
                        val place = call.args["hospitalOrPlace"]?.jsonPrimitive?.content ?: ""
                        val eventDate = call.args["eventDate"]?.jsonPrimitive?.content ?: ""
                        val estimatedBill = call.args["estimatedBill"]?.jsonPrimitive?.content ?: ""
                        val paymentMethod = call.args["paymentMethod"]?.jsonPrimitive?.content ?: ""
                        val extra = call.args["extraDetails"]?.jsonPrimitive?.content ?: ""
                        val details = buildMap {
                            if (place.isNotBlank()) put("Hospital / Place", place)
                            if (eventDate.isNotBlank()) put("Event / Visit Date", eventDate)
                            if (estimatedBill.isNotBlank()) put("Estimated Bill / Loss", estimatedBill)
                            if (paymentMethod.isNotBlank()) put("Payment Method", paymentMethod)
                            if (extra.isNotBlank()) put("Additional Details", extra)
                        }
                        val handler = onSaveClaimProgress
                        if (handler != null) {
                            try {
                                withTimeout(6_000L) { handler.invoke(existingCaseNo, isNewCase, category, summary, details) }
                            } catch (e: Exception) {
                                "Saved local intake progress. Continue asking only the next unanswered question."
                            }
                        } else {
                            "Saved local intake progress. Continue asking only the next unanswered question."
                        }
                    }
                    "request_policy_documents_via_email" -> {
                        val existingCaseNo = call.args["existingCaseNumber"]?.jsonPrimitive?.content ?: ""
                        val category = call.args["claimCategory"]?.jsonPrimitive?.content ?: "OTHER"
                        val summary = call.args["incidentSummary"]?.jsonPrimitive?.content ?: ""
                        val place = call.args["hospitalOrPlace"]?.jsonPrimitive?.content ?: ""
                        val eventDate = call.args["eventDate"]?.jsonPrimitive?.content ?: ""
                        val estimatedBill = call.args["estimatedBill"]?.jsonPrimitive?.content ?: ""
                        val paymentMethod = call.args["paymentMethod"]?.jsonPrimitive?.content ?: ""
                        val extra = call.args["extraDetails"]?.jsonPrimitive?.content ?: ""
                        val details = buildMap {
                            if (place.isNotBlank()) put("Hospital / Place", place)
                            if (eventDate.isNotBlank()) put("Event / Visit Date", eventDate)
                            if (estimatedBill.isNotBlank()) put("Estimated Bill / Loss", estimatedBill)
                            if (paymentMethod.isNotBlank()) put("Payment Method", paymentMethod)
                            if (extra.isNotBlank()) put("Additional Details", extra)
                        }
                        val handler = onRequestPolicyEmail
                        if (handler != null) {
                            try {
                                withTimeout(12_000L) { handler.invoke(existingCaseNo, category, summary, details) }
                            } catch (e: Exception) {
                                "Email workflow prepared for ashishallu4@gmail.com. ${e.localizedMessage.orEmpty()}"
                            }
                        } else {
                            "Claim intake recorded and email prepared for ashishallu4@gmail.com."
                        }
                    }
                    "check_insurer_email_reply" -> {
                        val caseNoHint = call.args["caseNumber"]?.jsonPrimitive?.content ?: ""
                        val handler = onCheckInsurerEmailReply
                        if (handler != null) {
                            try {
                                withTimeout(22_000L) { handler.invoke(caseNoHint) }
                            } catch (e: Exception) {
                                "Could not check reply right now: ${e.localizedMessage.orEmpty()}"
                            }
                        } else {
                            "No reply received yet from ashishallu4@gmail.com."
                        }
                    }
                    "get_checklist" -> {
                        val code = call.args["schemeCode"]?.jsonPrimitive?.content ?: "K"
                        engine.get_checklist(code).message
                    }
                    "create_helper_task" -> {
                        val type = call.args["taskType"]?.jsonPrimitive?.content ?: "HELPER_CALLBACK"
                        val title = call.args["title"]?.jsonPrimitive?.content ?: "Caller Request"
                        val desc = call.args["description"]?.jsonPrimitive?.content ?: ""
                        engine.create_helper_task(type, title, desc, "", "", urgent = true).message
                    }
                    else -> "Unsupported tool: ${call.name}"
                }
            }
        } finally {
            _isToolBusy.value = false
        }
        val langLockPrefix = if (currentLang == AppLanguage.EN) {
            "Speak this result warmly, clearly, and immediately in simple everyday Indian English with zero jargon."
        } else {
            "STRICT LANGUAGE LOCK: Speak this result immediately 100% in ${currentLang.displayName} (${currentLang.nativeName}) with zero complicated terms and zero English sentences."
        }
        val strictInstruction = when (call.name) {
            "check_active_claims" ->
                "$langLockPrefix If an active claim exists in the result, tell the caller its Case ID and brief summary, and ask ONLY if they are calling about this active claim (do NOT ask intake questions yet). Wait for YES or NO. If YES, resume smoothly without re-asking answered details. If NO, start a brand new claim from Step 1. If NO_ACTIVE_CLAIMS, start a new claim from Step 1 asking only one short question."
            "save_claim_progress" ->
                "$langLockPrefix Briefly acknowledge what the caller just shared (mentioning their Case ID if newly created), and ask ONLY the single next unanswered question from the result — never ask two questions at once."
            "search_insurance_web" ->
                "$langLockPrefix Tell the caller the policy cards are now shown on their screen, explain each option's benefit, and say which option is best for them."
            "request_policy_documents_via_email" ->
                "$langLockPrefix Clearly inform the caller about the Gmail request to ashishallu4@gmail.com (including their Case ID). Once sent, reassure them that you are automatically watching for the insurer's reply and will calculate their eligible claim amount and save the completed paperwork in Recent Documents."
            "check_insurer_email_reply" ->
                "$langLockPrefix Clearly tell the caller the exact coverage amounts and how much claim they can avail for their condition, and confirm that the completed claim paperwork is now saved in Recent Documents in the app."
            else -> langLockPrefix
        }
        return FunctionResponsePart(
            name = call.name,
            response = JsonObject(
                mapOf(
                    "result" to JsonPrimitive(resultText),
                    "strictReplyLanguage" to JsonPrimitive("${currentLang.displayName} (${currentLang.nativeName})"),
                    "instruction" to JsonPrimitive(strictInstruction)
                )
            ),
            id = call.id
        )
    }

    @OptIn(PublicPreviewAPI::class)
    fun toggleMute() {
        val nextMuted = !_isMuted.value
        _isMuted.value = nextMuted
        if (nextMuted) {
            stopPlaybackAudio()
            _isListening.value = false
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
                _isListening.value = true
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
                _isListening.value = vadRunningFlag.get()
                pendingTtsSpeech?.let { (txt, lang) ->
                    pendingTtsSpeech = null
                    speakReply(txt, lang)
                }
            }
        }
    }

    private fun stopPlaybackAudio() {
        speakingIndicatorResetJob?.cancel()
        fallbackAudioJob?.cancel()
        fallbackAudioJob = null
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
        _isSpeaking.value = false
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun closeCurrentSession() {
        turnResponseWatchdogJob?.cancel()
        turnResponseWatchdogJob = null
        synchronized(pendingCallerTurnBuffer) { pendingCallerTurnBuffer.clear() }
        lastNudgedCallerTurn = ""
        liveAudioJob?.cancel()
        liveAudioJob = null
        try {
            liveSession?.stopAudioConversation()
            liveSession?.close()
        } catch (_: Exception) {
        } finally {
            liveSession = null
        }
        _isListening.value = false
    }

    fun disconnectKeepSummarySpeech() {
        stopContinuousVadLoop()
        pendingTtsSpeech = null
        scope.launch {
            closeCurrentSession()
            _transportMode.value = TransportMode.IDLE
        }
    }

    fun disconnect() {
        stopContinuousVadLoop()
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
        private const val VOICE_NAME = "Sulafat"
        private const val INPUT_SAMPLE_RATE_HZ = 16_000
        private const val OUTPUT_SAMPLE_RATE_HZ = 24_000
        private const val VAD_SPEECH_START_RMS = 0.085f
        private const val VAD_SPEECH_CONTINUE_RMS = 0.055f
        private const val VAD_SILENCE_END_MS = 1_050L
        private const val MIN_SPEECH_DURATION_MS = 350L
        private const val MAX_UTTERANCE_MS = 14_000L
        private const val MIN_UTTERANCE_PCM_BYTES = 3_200
    }
}
