package com.example.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiServices
import com.example.ai.GroundedCheckResult
import com.example.ai.LiveHelplineTransport
import com.example.ai.TransportMode
import com.example.data.firebase.FirestoreCloudSync
import com.example.data.model.AppLanguage
import com.example.data.model.AuditLogEntry
import com.example.data.model.CaseStatus
import com.example.data.model.ChatMessageItem
import com.example.data.model.ChecklistRecord
import com.example.data.model.ClaimCase
import com.example.data.model.DemoSmsMessage
import com.example.data.model.DroppedCallSnapshot
import com.example.data.model.ExtractedPolicyDraft
import com.example.data.model.FamilyRecord
import com.example.data.model.GeneratedDocumentRecord
import com.example.data.model.PolicyRecord
import com.example.data.model.ReminderCallItem
import com.example.data.model.TaskStatus
import com.example.data.model.UserProfileRecord
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import com.example.data.model.WorkflowTask
import com.example.data.repository.BimaSaathiRepository
import com.example.data.seed.DemoSeedData
import com.example.data.seed.LocalizedCopy
import com.example.domain.CallSessionUiState
import com.example.domain.CallStep
import com.example.domain.HelplineEngine
import com.example.pdf.ClaimPacketPdfGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

class BimaSaathiViewModel(
    val repository: BimaSaathiRepository,
    val helplineEngine: HelplineEngine,
    val geminiServices: GeminiServices,
    val liveTransport: LiveHelplineTransport,
    val currentUserId: String
) : ViewModel() {

    val families: StateFlow<List<FamilyRecord>> = repository.families
    val policies: StateFlow<List<PolicyRecord>> = repository.policies
    val cases: StateFlow<List<ClaimCase>> = repository.cases
    val checklists: StateFlow<List<ChecklistRecord>> = repository.checklists
    val tasks: StateFlow<List<WorkflowTask>> = repository.tasks
    val smsMessages: StateFlow<List<DemoSmsMessage>> = repository.smsMessages
    val auditLogs: StateFlow<List<AuditLogEntry>> = repository.auditLogs
    val simulatedNowEpochMs: StateFlow<Long> = repository.simulatedNowEpochMs
    val droppedCall: StateFlow<DroppedCallSnapshot?> = repository.droppedCall
    val isSeeding: StateFlow<Boolean> = repository.isSeeding
    val syncError: StateFlow<String?> = repository.syncError

    val hasChosenLanguage: StateFlow<Boolean> = repository.hasChosenLanguage
    val uiLanguage: StateFlow<AppLanguage> = repository.preferredLanguage
    val userProfile: StateFlow<UserProfileRecord> = repository.userProfile
    val generatedDocuments: StateFlow<List<GeneratedDocumentRecord>> = repository.generatedDocuments

    val callState: StateFlow<CallSessionUiState> = helplineEngine.state
    val transportMode: StateFlow<TransportMode> = liveTransport.transportMode
    val transportStatusNote: StateFlow<String> = liveTransport.statusNote
    val isMuted: StateFlow<Boolean> = liveTransport.isMuted

    private val _activeRole = MutableStateFlow(UserRole.CALLER)
    val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

    private val _helperLoggedIn = MutableStateFlow(false)
    val helperLoggedIn: StateFlow<Boolean> = _helperLoggedIn.asStateFlow()

    private val _verifierLoggedIn = MutableStateFlow(false)
    val verifierLoggedIn: StateFlow<Boolean> = _verifierLoggedIn.asStateFlow()

    private val _callTimerSeconds = MutableStateFlow(0)
    val callTimerSeconds: StateFlow<Int> = _callTimerSeconds.asStateFlow()

    private val _callingFromAnotherPhone = MutableStateFlow(false)
    val callingFromAnotherPhone: StateFlow<Boolean> = _callingFromAnotherPhone.asStateFlow()

    private val _callerPhoneInput = MutableStateFlow("9000011111")
    val callerPhoneInput: StateFlow<String> = _callerPhoneInput.asStateFlow()

    private val _policyExtractionState = MutableStateFlow<AiTaskState<ExtractedPolicyDraft>>(AiTaskState.Idle)
    val policyExtractionState: StateFlow<AiTaskState<ExtractedPolicyDraft>> = _policyExtractionState.asStateFlow()

    private val _groundedCheckState = MutableStateFlow<AiTaskState<GroundedCheckResult>>(AiTaskState.Idle)
    val groundedCheckState: StateFlow<AiTaskState<GroundedCheckResult>> = _groundedCheckState.asStateFlow()

    private val _caseAnalysisState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val caseAnalysisState: StateFlow<AiTaskState<String>> = _caseAnalysisState.asStateFlow()

    private val _toastBanner = MutableStateFlow<String?>(null)
    val toastBanner: StateFlow<String?> = _toastBanner.asStateFlow()

    private val _duplicatePolicyLetter = MutableStateFlow<String?>(null)
    val duplicatePolicyLetter: StateFlow<String?> = _duplicatePolicyLetter.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessageItem>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessageItem>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow<String?>(null)
    val cloudSyncStatus: StateFlow<String?> = _cloudSyncStatus.asStateFlow()

    private val _cloudSyncBusy = MutableStateFlow(false)
    val cloudSyncBusy: StateFlow<Boolean> = _cloudSyncBusy.asStateFlow()

    private val _cloudUserEmail = MutableStateFlow(FirestoreCloudSync.currentSignedInLabel())
    val cloudUserEmail: StateFlow<String?> = _cloudUserEmail.asStateFlow()

    val reminderCalls: StateFlow<List<ReminderCallItem>> =
        combine(cases, policies, simulatedNowEpochMs) { _, _, _ ->
            repository.computeReminderCallList()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var timerJob: Job? = null

    init {
        liveTransport.onToolLanguageChanged = { newLang ->
            setUiLanguage(newLang)
        }
        liveTransport.onLiveTranscript = { speaker, delta ->
            helplineEngine.appendLiveTranscript(speaker, delta)
        }
    }

    fun selectInitialLanguageAndContinue(lang: AppLanguage) {
        viewModelScope.launch {
            repository.setPreferredLanguage(lang, markChosen = true)
            _chatMessages.value = listOf(
                ChatMessageItem(
                    id = "welcome_chat",
                    isUser = false,
                    text = LocalizedCopy.chatbotWelcome(lang)
                )
            )
        }
    }

    fun setUiLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            repository.setPreferredLanguage(lang, markChosen = true)
            val currentMessages = _chatMessages.value
            val hasOnlySystemNotices = currentMessages.all {
                it.id == "welcome_chat" || it.id.startsWith("lang_switch_")
            }
            if (currentMessages.isEmpty() || hasOnlySystemNotices) {
                _chatMessages.value = listOf(
                    ChatMessageItem(
                        id = "welcome_chat",
                        isUser = false,
                        text = LocalizedCopy.chatbotWelcome(lang)
                    )
                )
            } else if (currentMessages.lastOrNull()?.id?.startsWith("lang_switch_${lang.code}_") != true) {
                _chatMessages.value = currentMessages + ChatMessageItem(
                    id = "lang_switch_${lang.code}_${System.currentTimeMillis()}",
                    isUser = false,
                    text = LocalizedCopy.languageSwitchedNotice(lang)
                )
            }
            val activePrompt = helplineEngine.syncLanguage(lang)
            if (activePrompt != null) {
                liveTransport.reconnectForLanguage(lang, activePrompt)
            }
        }
    }

    fun saveUserProfile(profile: UserProfileRecord, context: Context) {
        viewModelScope.launch {
            repository.updateUserProfile(profile)
            _toastBanner.value = LocalizedCopy.toastProfileUpdated(uiLanguage.value)
            if (_cloudUserEmail.value != null) {
                FirestoreCloudSync.syncIfSignedIn(context.applicationContext, repository, uiLanguage.value)
            }
        }
    }

    fun connectAndSyncFirebaseCloud(activity: Activity) {
        viewModelScope.launch {
            _cloudSyncBusy.value = true
            _cloudSyncStatus.value = null
            val res = FirestoreCloudSync.signInWithGoogleAndSync(activity, repository, uiLanguage.value)
            _cloudSyncBusy.value = false
            res.onSuccess { msg ->
                _cloudUserEmail.value = FirestoreCloudSync.currentSignedInLabel()
                _cloudSyncStatus.value = msg
                _toastBanner.value = msg
            }.onFailure { err ->
                _cloudSyncStatus.value = err.localizedMessage ?: LocalizedCopy.toastCloudCancelled(uiLanguage.value)
            }
        }
    }

    fun disconnectFirebaseCloud() {
        FirestoreCloudSync.signOutCloud()
        _cloudUserEmail.value = null
        _cloudSyncStatus.value = LocalizedCopy.toastCloudDisconnected(uiLanguage.value)
    }

    fun sendChatMessage(rawQuestion: String) {
        val question = rawQuestion.trim()
        if (question.isBlank() || _isChatStreaming.value) return
        val lang = uiLanguage.value
        if (_chatMessages.value.isEmpty()) {
            _chatMessages.value = listOf(
                ChatMessageItem(
                    id = "welcome_chat",
                    isUser = false,
                    text = LocalizedCopy.chatbotWelcome(lang)
                )
            )
        }
        val userMsg = ChatMessageItem(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = question,
            timestampLabel = DemoSeedData.formatIsoDate(simulatedNowEpochMs.value)
        )
        val botId = "a_${System.currentTimeMillis() + 1}"
        val pendingBotMsg = ChatMessageItem(
            id = botId,
            isUser = false,
            text = "...",
            timestampLabel = DemoSeedData.formatIsoDate(simulatedNowEpochMs.value)
        )
        _chatMessages.value = _chatMessages.value + userMsg + pendingBotMsg
        _chatError.value = null
        _isChatStreaming.value = true

        viewModelScope.launch {
            val res = geminiServices.askPolicyChatbotWithWebScraping(
                userQuestion = question,
                language = lang,
                checklists = checklists.value,
                profile = userProfile.value,
                onStreamingChunk = { partial ->
                    _chatMessages.value = _chatMessages.value.map {
                        if (it.id == botId) it.copy(text = partial) else it
                    }
                }
            )
            _isChatStreaming.value = false
            res.onSuccess { grounded ->
                _chatMessages.value = _chatMessages.value.map {
                    if (it.id == botId) it.copy(text = grounded.summary, citations = grounded.sources) else it
                }
            }.onFailure { err ->
                val errMsg = err.localizedMessage ?: "Unable to fetch policy response right now."
                _chatError.value = errMsg
                val localizedErrPrefix = when (lang) {
                    AppLanguage.EN -> "Sorry, I could not reach live policy servers:"
                    AppLanguage.HI -> "क्षमा करें, अभी लाइव पॉलिसी सर्वर से संपर्क नहीं हो पा रहा है:"
                    AppLanguage.TE -> "క్షమించండి, ప్రస్తుతం లైవ్ పాలసీ సర్వర్‌ను చేరుకోలేకపోయాము:"
                    AppLanguage.TA -> "மன்னிக்கவும், இப்போது நேரலை பாலிசி சேவையகத்தை அணுக முடியவில்லை:"
                    AppLanguage.KN -> "ಕ್ಷಮಿಸಿ, ಸದ್ಯಕ್ಕೆ ಲೈವ್ ಪಾಲಿಸಿ ಸರ್ವರ್ ಸಂಪರ್ಕಿಸಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ:"
                    AppLanguage.MR -> "क्षमा करा, सध्या थेट पॉलिसी सर्व्हरशी संपर्क होऊ शकला नाही:"
                }
                _chatMessages.value = _chatMessages.value.map {
                    if (it.id == botId) it.copy(text = "$localizedErrPrefix $errMsg") else it
                }
            }
        }
    }

    fun sendChatPhotoMessage(context: Context, uri: Uri, optionalNote: String = "") {
        if (_isChatStreaming.value) return
        val lang = uiLanguage.value
        val note = optionalNote.trim()
        if (_chatMessages.value.isEmpty()) {
            _chatMessages.value = listOf(
                ChatMessageItem(
                    id = "welcome_chat",
                    isUser = false,
                    text = LocalizedCopy.chatbotWelcome(lang)
                )
            )
        }
        val dateLbl = DemoSeedData.formatIsoDate(simulatedNowEpochMs.value)
        val userMsg = ChatMessageItem(
            id = "u_img_${System.currentTimeMillis()}",
            isUser = true,
            text = note.ifBlank { LocalizedCopy.uploadedPaperMessage(lang) },
            timestampLabel = dateLbl,
            imageUri = uri.toString()
        )
        val botId = "a_img_${System.currentTimeMillis() + 1}"
        val pendingBotMsg = ChatMessageItem(
            id = botId,
            isUser = false,
            text = LocalizedCopy.analyzingPaperLabel(lang),
            timestampLabel = dateLbl
        )
        _chatMessages.value = _chatMessages.value + userMsg + pendingBotMsg
        _chatError.value = null
        _isChatStreaming.value = true

        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    decodeSampledBitmap(context, uri, maxDim = 1600)
                }
                val res = geminiServices.analyzeInsurancePaperForChatbot(
                    bitmap = bitmap,
                    userQuestion = note,
                    language = lang,
                    checklists = checklists.value
                )
                _isChatStreaming.value = false
                res.onSuccess { analysis ->
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == botId) {
                            msg.copy(
                                text = analysis.explanation,
                                extractedPolicy = analysis.draft
                            )
                        } else msg
                    }
                }.onFailure { err ->
                    val errMsg = err.localizedMessage ?: "Photo extraction failed."
                    _chatError.value = errMsg
                    val prefix = when (lang) {
                        AppLanguage.EN -> "Could not read this insurance paper photo:"
                        AppLanguage.HI -> "इस बीमा कागज़ की फोटो पढ़ने में समस्या आई:"
                        AppLanguage.TE -> "ఈ బీమా కాగితం ఫోటోను చదవడంలో సమస్య వచ్చింది:"
                        AppLanguage.TA -> "இந்த காப்பீட்டு ஆவணப் புகைப்படத்தைப் படிக்க முடியவில்லை:"
                        AppLanguage.KN -> "ಈ ವಿಮಾ ಪತ್ರದ ಫೋಟೋವನ್ನು ಓದಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ:"
                        AppLanguage.MR -> "हा विमा कागदपत्राचा फोटो वाचताना अडचण आली:"
                    }
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == botId) msg.copy(text = "$prefix $errMsg") else msg
                    }
                }
            } catch (e: CancellationException) {
                _isChatStreaming.value = false
                throw e
            } catch (e: Exception) {
                _isChatStreaming.value = false
                val errMsg = e.localizedMessage ?: "Unable to open selected photo."
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == botId) msg.copy(text = errMsg) else msg
                }
            }
        }
    }

    fun saveExtractedPolicyFromChat(messageId: String, draft: ExtractedPolicyDraft, context: Context) {
        viewModelScope.launch {
            val lang = uiLanguage.value
            val famId = families.value.firstOrNull()?.id ?: "fam_primary"
            val policy = PolicyRecord(
                id = "pol_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                familyId = famId,
                memberName = draft.memberName.ifBlank { userProfile.value.fullName },
                insurer = draft.insurer,
                schemeCode = draft.schemeCode,
                schemeName = draft.schemeName,
                policyNumber = draft.policyNumber,
                nomineeName = draft.nomineeName,
                sumInsured = draft.sumInsured,
                premium = draft.premium,
                startDate = draft.startDate.ifBlank { DemoSeedData.formatIsoDate(simulatedNowEpochMs.value) },
                endDate = draft.endDate.ifBlank { "2027-12-01" },
                exclusions = draft.exclusions,
                coverageDetails = draft.coverageDetails,
                humanConfirmed = true
            )
            repository.upsertPolicy(policy)

            val curProfile = userProfile.value
            val cleanInsurer = draft.insurer.takeIf { it.isNotBlank() && it != "Not provided" } ?: curProfile.insuranceProvider
            val cleanScheme = draft.schemeName.takeIf { it.isNotBlank() && it != "Not provided" } ?: curProfile.policyType
            val cleanNumber = draft.policyNumber.takeIf { it.isNotBlank() && it != "Not provided" } ?: curProfile.policyNumber
            val cleanName = if (curProfile.fullName.isBlank() && draft.memberName.isNotBlank() && draft.memberName != "Not provided") {
                draft.memberName
            } else curProfile.fullName
            repository.updateUserProfile(
                curProfile.copy(
                    fullName = cleanName,
                    insuranceProvider = cleanInsurer,
                    policyType = cleanScheme,
                    policyNumber = cleanNumber
                )
            )
            _chatMessages.value = _chatMessages.value.map { msg ->
                if (msg.id == messageId) msg.copy(policySaved = true) else msg
            }
            if (_cloudUserEmail.value != null) {
                FirestoreCloudSync.syncIfSignedIn(context.applicationContext, repository, lang)
            }
            _toastBanner.value = LocalizedCopy.toastExtractedPolicySaved(lang, cleanNumber)
        }
    }

    fun setActiveRole(role: UserRole) {
        _activeRole.value = role
    }

    fun loginHelper(email: String, pin: String): Boolean {
        val ok = email.trim().equals("helper@prashantibima.org", ignoreCase = true) && pin.trim() == "1234"
        if (ok) {
            _helperLoggedIn.value = true
            _activeRole.value = UserRole.HELPER
        }
        return ok
    }

    fun loginVerifier(email: String, pin: String): Boolean {
        val ok = email.trim().equals("vet@prashantibima.org", ignoreCase = true) && pin.trim() == "5678"
        if (ok) {
            _verifierLoggedIn.value = true
            _activeRole.value = UserRole.VERIFIER
        }
        return ok
    }

    fun logoutStaff() {
        _helperLoggedIn.value = false
        _verifierLoggedIn.value = false
        _activeRole.value = UserRole.CALLER
    }

    fun clearBanner() {
        _toastBanner.value = null
    }

    fun setCallingFromAnotherPhone(value: Boolean) {
        _callingFromAnotherPhone.value = value
    }

    fun setCallerPhoneInput(value: String) {
        _callerPhoneInput.value = value
    }

    // ==================== PHONE CALL ACTIONS ====================

    fun startHelplineCall() {
        viewModelScope.launch {
            val lang = uiLanguage.value
            val greeting = helplineEngine.startCall(
                callingFromAnotherPhone = _callingFromAnotherPhone.value,
                callerPhone = _callerPhoneInput.value,
                initialLanguage = lang
            )
            startCallTimer()
            liveTransport.connectVoiceOrFallback(greeting, explicitLanguage = lang)
        }
    }

    fun resumePreviousCall() {
        val snap = droppedCall.value ?: return
        viewModelScope.launch {
            repository.setPreferredLanguage(snap.language, markChosen = true)
            val msg = helplineEngine.resumeDroppedCall(snap)
            startCallTimer()
            liveTransport.connectVoiceOrFallback(msg, explicitLanguage = snap.language)
        }
    }

    fun discardDroppedCall() {
        viewModelScope.launch { repository.clearDroppedCall() }
    }

    fun simulateDropCall() {
        viewModelScope.launch {
            timerJob?.cancel()
            liveTransport.disconnect()
            helplineEngine.simulateDropCall()
            _toastBanner.value = LocalizedCopy.toastCallDropped(uiLanguage.value)
        }
    }

    fun sendCallInput(input: String, isKeypad: Boolean = false) {
        viewModelScope.launch {
            val routeToGemini = !isKeypad && helplineEngine.shouldRouteToGeminiQuestion(input)
            if (routeToGemini) {
                val fallbackPrompt = helplineEngine.recordCallerQuestionTurn(input)
                val activeLang = helplineEngine.state.value.language
                repository.setPreferredLanguage(activeLang, markChosen = true)
                val res = geminiServices.askPolicyChatbotWithWebScraping(
                    userQuestion = input,
                    language = activeLang,
                    checklists = checklists.value,
                    profile = null
                )
                val finalVoiceReply = res.getOrNull()?.summary?.takeIf { it.isNotBlank() } ?: fallbackPrompt
                helplineEngine.appendLiveTranscript("Bima Saathi", finalVoiceReply)
                liveTransport.sendTypedOrKeypadTurn(input, finalVoiceReply, activeLang)
            } else {
                val reply = helplineEngine.handleCallerInput(input, isKeypad)
                val activeLang = helplineEngine.state.value.language
                repository.setPreferredLanguage(activeLang, markChosen = true)
                liveTransport.sendTypedOrKeypadTurn(input, reply, activeLang)
            }

            if (helplineEngine.state.value.step == CallStep.SUMMARY_ENDED) {
                timerJob?.cancel()
                liveTransport.disconnect()
            }
        }
    }

    fun hangUpCall() {
        viewModelScope.launch {
            if (helplineEngine.state.value.callActive) {
                val summary = helplineEngine.end_call_summary().message
                liveTransport.speakReply(summary, helplineEngine.state.value.language)
            }
            timerJob?.cancel()
            liveTransport.disconnect()
        }
    }

    fun toggleMute() {
        liveTransport.toggleMute()
    }

    private fun startCallTimer() {
        timerJob?.cancel()
        _callTimerSeconds.value = 0
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _callTimerSeconds.value += 1
            }
        }
    }

    // ==================== HELPER & CASE WORKFLOW ====================

    fun toggleDocumentStatus(caseId: String, docName: String) {
        viewModelScope.launch {
            val c = cases.value.firstOrNull { it.id == caseId } ?: return@launch
            if (CaseStatus.fromName(c.status).isTerminal()) return@launch
            val current = c.documentStatuses[docName] ?: "MISSING"
            val next = when (current) {
                "MISSING" -> "RECEIVED"
                "RECEIVED" -> "VERIFIED"
                else -> "MISSING"
            }
            val updatedDocs = c.documentStatuses + (docName to next)
            val allReady = updatedDocs.values.none { it == "MISSING" }
            val nextStatus = if (allReady && c.status == CaseStatus.DOCUMENTS_PENDING.name) {
                CaseStatus.HELPER_REVIEW.name
            } else c.status
            repository.upsertCase(
                c.copy(
                    documentStatuses = updatedDocs,
                    status = nextStatus,
                    history = c.history + "Helper set '$docName' -> $next"
                )
            )
        }
    }

    fun requestChangesOnCase(caseId: String, note: String) {
        viewModelScope.launch {
            val c = cases.value.firstOrNull { it.id == caseId } ?: return@launch
            if (CaseStatus.fromName(c.status).isTerminal()) return@launch
            repository.upsertCase(
                c.copy(
                    status = CaseStatus.CHANGES_NEEDED.name,
                    helperApproved = false,
                    history = c.history + "Helper requested changes: $note"
                )
            )
            repository.addSmsMessage(
                DemoSmsMessage(
                    recipientMobile = c.claimantMobile,
                    category = "CASE_UPDATE",
                    title = "Action Needed on ${c.caseNumber}",
                    body = "NGO helper Meera Reddy requested an update on ${c.caseNumber}: $note",
                    simulatedDateLabel = DemoSeedData.formatIsoDate(simulatedNowEpochMs.value)
                )
            )
        }
    }

    fun approveCaseForPdf(caseId: String) {
        viewModelScope.launch {
            val c = cases.value.firstOrNull { it.id == caseId } ?: return@launch
            if (CaseStatus.fromName(c.status).isTerminal()) return@launch
            repository.upsertCase(
                c.copy(
                    status = CaseStatus.READY_TO_PRINT.name,
                    helperApproved = true,
                    history = c.history + "Helper approved claim packet for printing/submission"
                )
            )
            repository.addAuditLog(
                AuditLogEntry(
                    action = "HELPER_APPROVE_CASE",
                    actor = "Meera Reddy (Helper)",
                    targetId = c.caseNumber,
                    summary = "Approved ${c.caseNumber} for printing and submission.",
                    timestampLabel = DemoSeedData.formatIsoDate(simulatedNowEpochMs.value)
                )
            )
            _toastBanner.value = LocalizedCopy.toastApprovedPdf(uiLanguage.value, c.caseNumber)
        }
    }

    fun recordSubmissionConsent(caseId: String) {
        viewModelScope.launch {
            helplineEngine.record_consent(caseId, "SUBMIT", true)
            _toastBanner.value = "Family submission consent recorded."
        }
    }

    fun submitCaseWithRef(caseId: String, insurerRef: String) {
        viewModelScope.launch {
            val c = cases.value.firstOrNull { it.id == caseId } ?: return@launch
            if (!c.consentToSubmit) {
                _toastBanner.value = LocalizedCopy.toastConsentRequired(uiLanguage.value)
                return@launch
            }
            if (insurerRef.isBlank()) {
                _toastBanner.value = LocalizedCopy.toastEnterInsurerRef(uiLanguage.value)
                return@launch
            }
            repository.upsertCase(
                c.copy(
                    status = CaseStatus.SUBMITTED.name,
                    insurerReferenceNumber = insurerRef.trim(),
                    history = c.history + "Submitted via ${c.submissionChannel} (Ref: ${insurerRef.trim()})"
                )
            )
            repository.addAuditLog(
                AuditLogEntry(
                    action = "SUBMIT_CASE_RECORDED",
                    actor = "Meera Reddy (Helper)",
                    targetId = c.caseNumber,
                    summary = "Helper recorded manual submission Ref ${insurerRef.trim()}. (App never files directly with insurer.)",
                    timestampLabel = DemoSeedData.formatIsoDate(simulatedNowEpochMs.value)
                )
            )
        }
    }

    fun simulateInsurerOutcome(caseId: String, outcome: CaseStatus, reasonOrAmount: String) {
        viewModelScope.launch {
            val c = cases.value.firstOrNull { it.id == caseId } ?: return@launch
            if (CaseStatus.fromName(c.status).isTerminal()) return@launch
            val updated = when (outcome) {
                CaseStatus.INSURER_QUERY -> c.copy(
                    status = CaseStatus.INSURER_QUERY.name,
                    history = c.history + "Simulated Insurer Query: $reasonOrAmount"
                )
                CaseStatus.SETTLED -> c.copy(
                    status = CaseStatus.SETTLED.name,
                    settlementAmount = reasonOrAmount.ifBlank { "Settled per insurer" },
                    history = c.history + "Simulated Insurer Settled: $reasonOrAmount"
                )
                CaseStatus.REJECTED -> c.copy(
                    status = CaseStatus.REJECTED.name,
                    rejectionReason = reasonOrAmount.ifBlank { "Missing original document or waiting period exclusion" },
                    history = c.history + "Simulated Insurer Rejected: $reasonOrAmount"
                )
                else -> c
            }
            repository.upsertCase(updated)
            _toastBanner.value = "Simulated insurer moved ${c.caseNumber} to ${outcome.label}."
        }
    }

    fun assignVerifierTask(caseId: String, verifierName: String, role: String) {
        viewModelScope.launch {
            val c = cases.value.firstOrNull { it.id == caseId } ?: return@launch
            helplineEngine.create_verifier_task(
                caseId = c.id,
                familyId = c.familyId,
                verifierRole = role,
                assignedTo = verifierName,
                title = "Field Verification: ${c.caseNumber}",
                description = "Verify incident for ${c.claimantName} (${c.claimType})."
            )
            repository.upsertCase(
                c.copy(
                    assignedVerifier = verifierName,
                    status = CaseStatus.VERIFIER_PENDING.name,
                    history = c.history + "Assigned verifier $verifierName"
                )
            )
        }
    }

    fun approveLostPhoneNumberChange(task: WorkflowTask, newMobile: String) {
        viewModelScope.launch {
            val fam = families.value.firstOrNull { it.id == task.familyId }
            if (fam != null && newMobile.filter { it.isDigit() }.length >= 10) {
                val clean = newMobile.filter { it.isDigit() }.takeLast(10)
                repository.upsertFamily(fam.copy(registeredMobile = clean, failedOtpAttempts = 0L, lockedUntilEpochMs = 0L))
                repository.upsertTask(task.copy(status = TaskStatus.COMPLETED.name, observations = "Updated mobile to $clean after in-person verification"))
                _toastBanner.value = "Updated registered mobile for ${fam.headName} to $clean."
            }
        }
    }

    fun completeHelperTask(task: WorkflowTask) {
        viewModelScope.launch {
            repository.upsertTask(task.copy(status = TaskStatus.COMPLETED.name))
        }
    }

    // ==================== VERIFIER WORKFLOW ====================

    fun acceptVerifierTask(task: WorkflowTask, visitTime: String) {
        viewModelScope.launch {
            repository.upsertTask(
                task.copy(
                    status = TaskStatus.SCHEDULED.name,
                    visitTime = visitTime.ifBlank { "Today 11:30 AM" }
                )
            )
        }
    }

    fun submitVerifierReport(
        task: WorkflowTask,
        reportDate: String,
        timeOfDeath: String,
        observations: String,
        attachedName: String
    ) {
        viewModelScope.launch {
            repository.upsertTask(
                task.copy(
                    status = TaskStatus.COMPLETED.name,
                    reportDate = reportDate,
                    timeOfDeath = timeOfDeath,
                    observations = observations,
                    reportAttachedName = attachedName.ifBlank { "vet_postmortem_report.pdf" }
                )
            )
            val linkedCase = cases.value.firstOrNull { it.id == task.caseId }
            if (linkedCase != null) {
                val updatedDocs = linkedCase.documentStatuses.toMutableMap().apply {
                    keys.filter { "post-mortem" in it.lowercase() || "report" in it.lowercase() || "veterinary" in it.lowercase() }
                        .forEach { put(it, "VERIFIED") }
                    if (isEmpty()) put("Verifier Report", "VERIFIED")
                }
                val nextStatus = if (CaseStatus.fromName(linkedCase.status).isTerminal()) linkedCase.status
                else CaseStatus.HELPER_REVIEW.name
                repository.upsertCase(
                    linkedCase.copy(
                        documentStatuses = updatedDocs,
                        status = nextStatus,
                        answers = linkedCase.answers + mapOf(
                            "Verifier Report Date" to reportDate,
                            "Verifier Time of Death / Key Finding" to timeOfDeath,
                            "Verifier Observations" to observations
                        ),
                        history = linkedCase.history + "Verifier (${task.assignedTo}) submitted report -> moved to HELPER_REVIEW"
                    )
                )
            }
            _toastBanner.value = "Verifier report saved and linked case moved to Helper Review."
        }
    }

    // ==================== FAMILIES, POLICIES & LOST DOCUMENTS ====================

    fun addFamily(
        headName: String,
        village: String,
        district: String,
        mobile: String,
        dob: String,
        language: AppLanguage,
        nomineeName: String,
        nomineeMobile: String
    ) {
        viewModelScope.launch {
            val fam = FamilyRecord(
                id = "fam_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                headName = headName.trim(),
                village = village.trim(),
                district = district.trim(),
                language = language.code,
                registeredMobile = mobile.filter { it.isDigit() }.takeLast(10),
                dob = dob.trim(),
                nomineeName = nomineeName.trim(),
                nomineeMobile = nomineeMobile.filter { it.isDigit() }.takeLast(10),
                members = listOf(mapOf("name" to headName.trim(), "relation" to "Head", "dob" to dob.trim())),
                consentRecorded = true
            )
            repository.upsertFamily(fam)
            _toastBanner.value = "Family ${fam.headName} registered."
        }
    }

    fun deleteFamily(familyId: String) {
        viewModelScope.launch {
            repository.deleteFamilyCascade(familyId)
            _toastBanner.value = "Family data deleted from workspace."
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int = 1600): Bitmap {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val largest = maxOf(w, h)
                if (largest > maxDim) {
                    val scale = maxDim.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val largest = maxOf(raw.width, raw.height)
        return if (largest > maxDim) {
            val scale = maxDim.toFloat() / largest.toFloat()
            Bitmap.createScaledBitmap(
                raw,
                (raw.width * scale).toInt().coerceAtLeast(1),
                (raw.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            raw
        }
    }

    fun extractPolicyFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _policyExtractionState.value = AiTaskState.Loading
            try {
                val bitmap: Bitmap = withContext(Dispatchers.IO) {
                    decodeSampledBitmap(context, uri, maxDim = 1600)
                }
                val res = geminiServices.extractPolicyFromBitmap(bitmap)
                res.onSuccess { draft ->
                    _policyExtractionState.value = AiTaskState.Success(draft)
                }.onFailure { err ->
                    _policyExtractionState.value = AiTaskState.Error(err.localizedMessage ?: "Extraction failed")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _policyExtractionState.value = AiTaskState.Error(e.localizedMessage ?: "Could not decode policy image")
            }
        }
    }

    fun clearPolicyExtraction() {
        _policyExtractionState.value = AiTaskState.Idle
    }

    fun saveConfirmedPolicy(familyId: String, draft: ExtractedPolicyDraft) {
        viewModelScope.launch {
            val policy = PolicyRecord(
                id = "pol_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                familyId = familyId,
                memberName = draft.memberName,
                insurer = draft.insurer,
                schemeCode = draft.schemeCode,
                schemeName = draft.schemeName,
                policyNumber = draft.policyNumber,
                nomineeName = draft.nomineeName,
                sumInsured = draft.sumInsured,
                premium = draft.premium,
                startDate = draft.startDate.ifBlank { DemoSeedData.formatIsoDate(simulatedNowEpochMs.value) },
                endDate = draft.endDate.ifBlank { "2027-12-01" },
                exclusions = draft.exclusions,
                coverageDetails = draft.coverageDetails,
                humanConfirmed = true
            )
            repository.upsertPolicy(policy)
            _policyExtractionState.value = AiTaskState.Idle
            _toastBanner.value = "Confirmed and saved policy ${policy.policyNumber}."
        }
    }

    fun fetchDigiLockerSimulated(family: FamilyRecord) {
        viewModelScope.launch {
            val fetchedPolicy = PolicyRecord(
                id = "pol_digi_${System.currentTimeMillis().toString().takeLast(5)}",
                userId = currentUserId,
                familyId = family.id,
                memberName = family.headName,
                insurer = "DigiLocker Verified Repository (Simulated)",
                schemeCode = "A",
                schemeName = "PMJJBY Digital Certificate (Simulated DigiLocker)",
                policyNumber = "DIGI-PMJJBY-${family.registeredMobile.takeLast(4)}",
                nomineeName = family.nomineeName,
                sumInsured = "Rs 2,00,000",
                premium = "Rs 436 / year",
                startDate = "2026-06-01",
                endDate = "2027-05-31",
                exclusions = listOf("Non-accidental death in first 30 days of enrolment"),
                coverageDetails = "Fetched via simulated DigiLocker flow after explicit user consent. Real DigiLocker requires an authorised partner.",
                humanConfirmed = true,
                lostPolicyFlag = false
            )
            repository.upsertPolicy(fetchedPolicy)
            repository.addAuditLog(
                AuditLogEntry(
                    action = "DIGILOCKER_SIMULATED_FETCH",
                    actor = family.headName,
                    targetId = fetchedPolicy.policyNumber,
                    summary = "Simulated DigiLocker fetch completed with explicit user consent.",
                    timestampLabel = DemoSeedData.formatIsoDate(simulatedNowEpochMs.value)
                )
            )
            _toastBanner.value = "Fetched digital policy via DigiLocker (simulated) after consent."
        }
    }

    fun generateDuplicatePolicyLetter(family: FamilyRecord, policy: PolicyRecord?) {
        val letter = buildString {
            appendLine("DUPLICATE POLICY REQUEST LETTER (DRAFT)")
            appendLine("Date: ${DemoSeedData.formatIsoDate(simulatedNowEpochMs.value)}")
            appendLine("To: ${policy?.insurer ?: "The Branch Manager / Insurer Claims Desk"}")
            appendLine("Subject: Request for Duplicate Policy Copy — Policy No: ${policy?.policyNumber ?: "Locate via Registered Mobile/Passbook Debits"}")
            appendLine()
            appendLine("Respected Sir/Madam,")
            appendLine("I, ${family.headName}, resident of ${family.village}, ${family.district}, hold the above policy (Registered Mobile: ${family.registeredMobile}).")
            appendLine("My original policy bond has been lost/damaged. Kindly issue a duplicate policy document.")
            appendLine("Supporting clues available: Bank passbook premium debit / SMS confirmation / receipt.")
            appendLine("Note: FIR, newspaper notice, or indemnity bond may be required by the insurer; NGO helper will confirm.")
            appendLine()
            appendLine("Signature / Thumb Impression: ______________________")
            appendLine("Assisted by: Prashanti Balamandira Trust — Bima Saathi Helper (${family.headName})")
        }
        _duplicatePolicyLetter.value = letter
    }

    fun clearDuplicateLetter() {
        _duplicatePolicyLetter.value = null
    }

    // ==================== CHECKLISTS & AI GROUNDING / THINKING / PDF ====================

    fun verifyChecklistWithGoogleSearch(checklist: ChecklistRecord) {
        viewModelScope.launch {
            _groundedCheckState.value = AiTaskState.Loading
            val res = geminiServices.verifySchemeWithGoogleSearch(checklist)
            res.onSuccess { _groundedCheckState.value = AiTaskState.Success(it) }
                .onFailure { _groundedCheckState.value = AiTaskState.Error(it.localizedMessage ?: "Search check failed") }
        }
    }

    fun clearGroundedCheck() {
        _groundedCheckState.value = AiTaskState.Idle
    }

    fun toggleChecklistVerified(checklist: ChecklistRecord) {
        viewModelScope.launch {
            val next = if (checklist.verificationStatus == VerificationStatus.VERIFIED.name) {
                VerificationStatus.NEEDS_CONFIRMATION.name
            } else {
                VerificationStatus.VERIFIED.name
            }
            repository.upsertChecklist(
                checklist.copy(
                    verificationStatus = next,
                    lastCheckedDate = DemoSeedData.formatIsoDate(simulatedNowEpochMs.value)
                )
            )
            _toastBanner.value = "${checklist.schemeCode} marked $next."
        }
    }

    fun saveChecklist(checklist: ChecklistRecord) {
        viewModelScope.launch {
            repository.upsertChecklist(checklist)
            _toastBanner.value = "Saved checklist ${checklist.schemeCode} (${checklist.schemeName})."
        }
    }

    fun analyzeCaseReadiness(claimCase: ClaimCase) {
        viewModelScope.launch {
            _caseAnalysisState.value = AiTaskState.Loading
            val chk = checklists.value.firstOrNull { it.schemeCode == claimCase.schemeCode }
            val res = geminiServices.analyzeCaseReadinessHighThinking(claimCase, chk)
            res.onSuccess { _caseAnalysisState.value = AiTaskState.Success(it) }
                .onFailure { _caseAnalysisState.value = AiTaskState.Error(it.localizedMessage ?: "Analysis failed") }
        }
    }

    fun clearCaseAnalysis() {
        _caseAnalysisState.value = AiTaskState.Idle
    }

    fun generateClaimPdf(context: Context, claimCase: ClaimCase): File {
        val fam = families.value.firstOrNull { it.id == claimCase.familyId }
        val pol = policies.value.firstOrNull { it.id == claimCase.policyId }
        val task = tasks.value.firstOrNull { it.caseId == claimCase.id && it.assignedRole == "VERIFIER" }
        val localizedCase = claimCase.copy(language = uiLanguage.value.code)
        val file = ClaimPacketPdfGenerator.generateClaimPacketPdf(context, localizedCase, fam, pol, task)
        viewModelScope.launch {
            repository.recordGeneratedDocument(
                GeneratedDocumentRecord(
                    id = "doc_${claimCase.caseNumber}_${System.currentTimeMillis() % 10000}",
                    caseId = claimCase.id,
                    title = "${claimCase.caseNumber} • Claim Packet",
                    subtitle = claimCase.claimType,
                    schemeCode = claimCase.schemeCode,
                    filePath = file.absolutePath,
                    createdDateLabel = DemoSeedData.formatIsoDate(simulatedNowEpochMs.value),
                    createdEpochMs = System.currentTimeMillis(),
                    helperApproved = claimCase.helperApproved
                )
            )
        }
        return file
    }

    fun openOrCreateDocumentPdf(context: Context, doc: GeneratedDocumentRecord): File? {
        if (doc.filePath.isNotBlank()) {
            val existing = File(doc.filePath)
            if (existing.exists()) return existing
        }
        val linkedCase = cases.value.firstOrNull { it.id == doc.caseId } ?: cases.value.firstOrNull() ?: return null
        return generateClaimPdf(context, linkedCase)
    }

    // ==================== JUDGE DEMO CONTROLS ====================

    fun simulateDateOffset(days: Int) {
        viewModelScope.launch {
            repository.simulateDateOffsetDays(days)
            _toastBanner.value = LocalizedCopy.toastDateSimulated(uiLanguage.value, days)
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetDemoData()
            _toastBanner.value = LocalizedCopy.toastDemoReset(uiLanguage.value)
        }
    }

    fun markSmsRead(sms: DemoSmsMessage) {
        // Optimistic local read update
        viewModelScope.launch {
            repository.addSmsMessage(sms.copy(readFlag = true))
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        repository.stopListeners()
        liveTransport.shutdown()
    }
}
