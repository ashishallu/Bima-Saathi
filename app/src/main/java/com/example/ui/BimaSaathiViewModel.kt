package com.example.ui

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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
import com.example.data.gmail.ClaimEmailStatus
import com.example.data.gmail.ClaimEmailWorkflowState
import com.example.data.gmail.GmailAuthOutcome
import com.example.data.gmail.GmailClaimService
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
import com.example.data.model.LivePolicyShowcase
import com.example.data.model.PolicyRecord
import com.example.data.model.ReminderCallItem
import com.example.data.model.RuralPolicyCatalog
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
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.lang.ref.WeakReference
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
    val isAgentSpeaking: StateFlow<Boolean> = liveTransport.isSpeaking
    val isVoiceListening: StateFlow<Boolean> = liveTransport.isListening
    val voiceAmplitude: StateFlow<Float> = liveTransport.voiceAmplitude

    private val _isVoiceProcessing = MutableStateFlow(false)
    val isVoiceProcessing: StateFlow<Boolean> = combine(
        _isVoiceProcessing,
        liveTransport.isToolBusy
    ) { localBusy, toolBusy -> localBusy || toolBusy }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    private val _callCountdownSeconds = MutableStateFlow<Int?>(null)
    val callCountdownSeconds: StateFlow<Int?> = _callCountdownSeconds.asStateFlow()

    private val _claimEmailState = MutableStateFlow(ClaimEmailWorkflowState())
    val claimEmailState: StateFlow<ClaimEmailWorkflowState> = _claimEmailState.asStateFlow()

    private val _livePolicyShowcase = MutableStateFlow<LivePolicyShowcase?>(null)
    val livePolicyShowcase: StateFlow<LivePolicyShowcase?> = _livePolicyShowcase.asStateFlow()

    private var lastAutoShowcaseTopic: String = ""
    private var lastAutoShowcaseAtMs: Long = 0L
    private var autoShowcaseJob: Job? = null

    private var appContextRef: Context? = null
    private var hostActivityRef: WeakReference<Activity>? = null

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
    private var countdownJob: Job? = null
    private var emailPollingJob: Job? = null
    private var currentCallCaseId: String? = null
    private var currentCallOption2Active: Boolean = false

    init {
        liveTransport.databaseContextProvider = { buildDatabaseContextSummary() }
        liveTransport.onToolLanguageChanged = { newLang ->
            setUiLanguage(newLang)
        }
        liveTransport.onLiveTranscript = { speaker, delta ->
            helplineEngine.appendLiveTranscript(speaker, delta)
            if (speaker == "Caller") {
                val latestCallerLine = helplineEngine.state.value.transcript
                    .lastOrNull()
                    ?.removePrefix("Caller:")
                    ?.trim()
                    .orEmpty()
                if (looksLikeOption2OrClaimSpeech(latestCallerLine)) {
                    currentCallOption2Active = true
                }
                maybeTriggerLivePolicyShowcase(latestCallerLine, helplineEngine.state.value.language)
            }
        }
        liveTransport.onSearchWebPolicies = { query, lang ->
            fetchAndDisplayLivePolicies(query, lang)
        }
        liveTransport.onCheckActiveClaims = {
            currentCallOption2Active = true
            checkActiveClaimsForVoiceTool()
        }
        liveTransport.onSaveClaimProgress = { existingCaseNo, isNewCase, category, summary, details ->
            currentCallOption2Active = true
            saveClaimProgressFromVoiceTool(existingCaseNo, isNewCase, category, summary, details)
        }
        liveTransport.onRequestPolicyEmail = { existingCaseNo, category, summary, details ->
            currentCallOption2Active = true
            requestPolicyDocumentsViaEmail(existingCaseNo, category, summary, details)
        }
        liveTransport.onCheckInsurerEmailReply = { caseNoHint ->
            checkInsurerEmailReplyFromTool(caseNoHint)
        }
        liveTransport.onHandsFreeSpeechCaptured = { wavBytes ->
            viewModelScope.launch {
                processHandsFreeVadWav(wavBytes)
            }
        }
    }

    fun clearLivePolicyShowcase() {
        _livePolicyShowcase.value = null
    }

    private suspend fun fetchAndDisplayLivePolicies(query: String, lang: AppLanguage): String {
        val cleanQuery = query.trim().ifBlank { "Rural insurance schemes in India" }
        lastAutoShowcaseTopic = RuralPolicyCatalog.detectPolicyTopicOrNull(cleanQuery) ?: cleanQuery.lowercase()
        lastAutoShowcaseAtMs = System.currentTimeMillis()
        // Immediately show curated cards with subtle loading state so the claimant never waits on a blank screen
        val instantPreview = RuralPolicyCatalog.fallbackShowcaseForQuery(cleanQuery, lang).copy(isLoading = true)
        _livePolicyShowcase.value = instantPreview

        val liveShowcase = geminiServices.fetchLivePolicyShowcase(cleanQuery, lang, checklists.value)
        _livePolicyShowcase.value = liveShowcase
        return RuralPolicyCatalog.formatForVoiceAgent(liveShowcase, lang)
    }

    private fun maybeTriggerLivePolicyShowcase(callerUtterance: String, lang: AppLanguage) {
        val detectedTopic = RuralPolicyCatalog.detectPolicyTopicOrNull(callerUtterance) ?: return
        val now = System.currentTimeMillis()
        if (detectedTopic == lastAutoShowcaseTopic && (now - lastAutoShowcaseAtMs) < 18_000L) return
        lastAutoShowcaseTopic = detectedTopic
        lastAutoShowcaseAtMs = now
        autoShowcaseJob?.cancel()
        autoShowcaseJob = viewModelScope.launch {
            delay(450L)
            val cur = _livePolicyShowcase.value
            if (cur == null || !cur.isLoading) {
                val preview = RuralPolicyCatalog.fallbackShowcaseForQuery(detectedTopic, lang).copy(isLoading = true)
                _livePolicyShowcase.value = preview
                val liveShowcase = geminiServices.fetchLivePolicyShowcase(detectedTopic, lang, checklists.value)
                _livePolicyShowcase.value = liveShowcase
            }
        }
    }

    fun bindAppContext(context: Context) {
        appContextRef = context.applicationContext
    }

    private fun buildDatabaseContextSummary(): String {
        val prof = userProfile.value
        val savedPols = policies.value.take(6).joinToString("\n") { p ->
            "- Policy ${p.policyNumber} | ${p.schemeName} (${p.insurer}) | Member: ${p.memberName} | Sum Insured: ${p.sumInsured} | Valid: ${p.startDate} to ${p.endDate} | Coverage: ${p.coverageDetails}"
        }
        val activeCaseList = cases.value.filter { CaseStatus.fromName(it.status).isActive() }
        val activeCasesSummary = activeCaseList.take(5).joinToString("\n\n") { c ->
            formatCaseMemoryBlock(c)
        }
        val chkSummary = checklists.value.take(11).joinToString("\n") { chk ->
            "- ${chk.schemeCode}: ${chk.schemeName} (${chk.claimType}) | Deadline: ${chk.deadlineRule} | Docs: ${chk.mandatoryDocs.joinToString(", ")}"
        }
        return buildString {
            appendLine("USER PROFILE:")
            appendLine("Name: ${prof.fullName} | Village: ${prof.village}, ${prof.district} | Mobile: ${prof.aadhaarLinkedMobile} | Masked Aadhaar: ${prof.maskedAadhaar()}")
            appendLine("Primary Insurer: ${prof.insuranceProvider} | Policy Type: ${prof.policyType} | Policy No: ${prof.policyNumber}")
            if (savedPols.isNotBlank()) {
                appendLine("\nSAVED POLICIES:\n$savedPols")
            }
            if (activeCasesSummary.isNotBlank()) {
                appendLine("\nACTIVE CLAIM CASES ON FILE (${activeCaseList.size} active — MUST ASK CALLER ON OPTION 2 IF CALLING ABOUT THIS CASE BEFORE STARTING A NEW ONE):\n$activeCasesSummary")
            } else {
                appendLine("\nACTIVE CLAIM CASES ON FILE: None.")
            }
            if (chkSummary.isNotBlank()) {
                appendLine("\nVERIFIED SCHEME CHECKLISTS:\n$chkSummary")
            }
        }
    }

    private fun nextMissingIntakeStepForCase(c: ClaimCase): String {
        val status = CaseStatus.fromName(c.status)
        if (status != CaseStatus.INTAKE && status != CaseStatus.DETAILS_PENDING) {
            return when (status) {
                CaseStatus.DOCUMENTS_PENDING -> "All intake details already collected & email sent to insurer. Call `check_insurer_email_reply(caseNumber='${c.caseNumber}')` to check for an update."
                CaseStatus.READY_TO_PRINT -> "Claim paperwork is already prepared and saved in Recent Documents. Share verified eligible amount and remaining required hospital/original documents."
                else -> "Case is currently in status ${status.label}. Provide a clear status update."
            }
        }
        val isLivestock = c.schemeCode == "E" || c.claimType.contains("LIVESTOCK", ignoreCase = true)
        val hasIncident = c.incidentDescription.isNotBlank() && !c.incidentDescription.startsWith("Voice claim conversation", ignoreCase = true)
        val hasPlace = c.eventPlace.isNotBlank() || !c.answers["Hospital / Place"].isNullOrBlank()
        val hasDate = !c.answers["Event / Visit Date"].isNullOrBlank() || !c.answers["Event / Surgery Date"].isNullOrBlank()
        val hasBill = !c.answers["Estimated Bill / Loss"].isNullOrBlank()
        val hasPayment = !c.answers["Payment Method"].isNullOrBlank()
        return if (isLivestock) {
            when {
                !hasIncident -> "Step 1: Ask ONLY which animal and what caused the death."
                c.answers["Additional Details"].isNullOrBlank() -> "Step 2: Ask ONLY the ear tag / RFID number."
                !hasDate -> "Step 3: Ask ONLY the date and time of death."
                else -> "Step 4: Ask ONLY whether a veterinary doctor or post-mortem has been arranged, then call `request_policy_documents_via_email`."
            }
        } else {
            when {
                !hasIncident -> "Step 1: Ask ONLY the reason for the hospital visit or the medical condition/surgery."
                !hasPlace -> "Step 2: Ask ONLY which hospital and city it is."
                !hasDate -> "Step 3: Ask ONLY when the hospital visit, admission, or surgery happened."
                !hasBill -> "Step 4: Ask ONLY the estimated or total hospital bill amount."
                !hasPayment -> "Step 5: Ask ONLY how they paid or plan to pay (cashless, cash, or partial)."
                else -> "All 5 details are already collected! Immediately call `request_policy_documents_via_email(existingCaseNumber='${c.caseNumber}', ...)`."
            }
        }
    }

    private fun formatCaseMemoryBlock(c: ClaimCase): String = buildString {
        appendLine("Case ID: ${c.caseNumber} | Status: ${c.status} | Type: ${c.claimType}")
        if (c.incidentDescription.isNotBlank()) appendLine("  Reason / Incident: ${c.incidentDescription}")
        if (c.eventPlace.isNotBlank()) appendLine("  Hospital / Place: ${c.eventPlace}")
        if (c.eventDate.isNotBlank()) appendLine("  Event Date: ${c.eventDate}")
        val collectedKeys = listOf(
            "Hospital / Place",
            "Event / Visit Date",
            "Estimated Bill / Loss",
            "Payment Method",
            "Additional Details",
            "Total Coverage",
            "Used Coverage",
            "Remaining Available Coverage",
            "Eligible Claim Amount (You Can Avail)",
            "Procedure / Claim Eligibility",
            "Last Call Conversation"
        )
        collectedKeys.forEach { k ->
            val v = c.answers[k]
            if (!v.isNullOrBlank()) {
                appendLine("  $k: $v")
            }
        }
        val missingDocs = c.documentStatuses.filterValues { it == "MISSING" }.keys
        val verifiedDocs = c.documentStatuses.filterValues { it == "VERIFIED" || it == "RECEIVED" }.keys
        if (verifiedDocs.isNotEmpty()) appendLine("  Received/Verified Docs: ${verifiedDocs.joinToString(", ")}")
        if (missingDocs.isNotEmpty()) appendLine("  Still Required Docs: ${missingDocs.joinToString(", ")}")
        appendLine("  NEXT ACTION IF CALLER CONTINUES THIS CASE: ${nextMissingIntakeStepForCase(c)}")
    }.trimEnd()

    private fun looksLikeOption2OrClaimSpeech(text: String): Boolean {
        val lower = text.lowercase().trim()
        if (lower.isBlank()) return false
        return lower == "2" ||
            lower == "two" ||
            "రెండు" in text || "rendu" in lower ||
            "दो" in text ||
            "இரண்டு" in text ||
            "ಎರಡು" in text ||
            "दोन" in text ||
            "claim" in lower || "क्लेम" in text || "క్లెయిమ్" in text || "కోரிக்கை" in text || "ಕ್ಲೈಮ್" in text ||
            "surgery" in lower || "hospital" in lower || "buffalo died" in lower || "crop loss" in lower
    }

    private fun checkActiveClaimsForVoiceTool(): String {
        val active = cases.value.filter { CaseStatus.fromName(it.status).isActive() }
        if (active.isEmpty()) {
            return "NO_ACTIVE_CLAIMS: The caller has no active or in-progress claims on file. Start a brand new claim intake asking ONLY Step 1 (one short question)."
        }
        val latest = active.first()
        currentCallCaseId = latest.id
        return buildString {
            appendLine("ACTIVE_CLAIMS_FOUND (${active.size}):")
            active.take(3).forEachIndexed { idx, c ->
                appendLine("--- Active Claim #${idx + 1} ---")
                appendLine(formatCaseMemoryBlock(c))
            }
            appendLine()
            appendLine("MANDATORY NEXT STEP: Mention Case ID ${latest.caseNumber} and its brief reason/status, and ask ONLY if the caller is calling about this active claim. Wait for YES or NO. If YES, continue seamlessly using the saved details above without re-asking anything already answered. If NO, treat as a brand new separate case (pass isNewCase='true' on save_claim_progress) and start from Step 1.")
        }
    }

    private suspend fun saveClaimProgressFromVoiceTool(
        existingCaseNumber: String,
        isNewCase: Boolean,
        claimCategory: String,
        incidentSummary: String,
        collectedDetails: Map<String, String>
    ): String {
        val profile = userProfile.value
        val activeLang = helplineEngine.state.value.language
        val schemeCode = when {
            claimCategory.contains("HEALTH", ignoreCase = true) || claimCategory.contains("SURGERY", ignoreCase = true) -> "G"
            claimCategory.contains("LIVESTOCK", ignoreCase = true) || claimCategory.contains("BUFFALO", ignoreCase = true) -> "E"
            claimCategory.contains("CROP", ignoreCase = true) -> "C"
            claimCategory.contains("LIFE", ignoreCase = true) -> "A"
            else -> "K"
        }

        val matchedExisting = if (isNewCase) {
            null
        } else {
            cases.value.firstOrNull {
                existingCaseNumber.isNotBlank() && it.caseNumber.equals(existingCaseNumber.trim(), ignoreCase = true)
            } ?: currentCallCaseId?.let { id -> cases.value.firstOrNull { it.id == id } }
        }

        val savedCase = if (matchedExisting != null) {
            val mergedAnswers = matchedExisting.answers.toMutableMap().apply {
                collectedDetails.forEach { (k, v) ->
                    if (v.isNotBlank()) put(k, v.trim())
                }
            }
            val updated = matchedExisting.copy(
                schemeCode = if (matchedExisting.schemeCode == "K" && schemeCode != "K") schemeCode else matchedExisting.schemeCode,
                claimType = if (matchedExisting.claimType.isBlank() || matchedExisting.claimType.startsWith("OTHER")) {
                    if (profile.policyType.isNotBlank()) "$claimCategory — ${profile.policyType}" else claimCategory
                } else matchedExisting.claimType,
                incidentDescription = incidentSummary.trim().ifBlank { matchedExisting.incidentDescription },
                eventPlace = collectedDetails["Hospital / Place"]?.trim()?.takeIf { it.isNotBlank() } ?: matchedExisting.eventPlace,
                eventDate = collectedDetails["Event / Visit Date"]?.trim()?.takeIf { it.isNotBlank() } ?: matchedExisting.eventDate,
                answers = mergedAnswers,
                language = activeLang.code,
                history = (matchedExisting.history + "Voice helpline updated claim progress (${collectedDetails.keys.joinToString(", ").ifBlank { "incident" }})").takeLast(20)
            )
            repository.upsertCase(updated)
            updated
        } else {
            val famId = families.value.firstOrNull()?.id ?: "fam_self"
            val polId = policies.value.firstOrNull()?.id ?: "pol_self"
            val caseNumber = "BS-2026-${(1000 + (System.currentTimeMillis() % 8999))}"
            val caseId = "case_${UUID.randomUUID().toString().take(8)}"
            val cleanClaimType = if (profile.policyType.isNotBlank()) "$claimCategory — ${profile.policyType}" else claimCategory
            val extraProfileAnswers = buildMap {
                if (profile.policyNumber.isNotBlank()) put("Policy Number", profile.policyNumber)
                if (profile.insuranceProvider.isNotBlank()) put("Insurance Provider", profile.insuranceProvider)
            }
            val created = ClaimCase(
                id = caseId,
                userId = currentUserId,
                caseNumber = caseNumber,
                familyId = famId,
                policyId = polId,
                claimantName = profile.fullName.trim(),
                claimantMobile = profile.aadhaarLinkedMobile.trim(),
                schemeCode = schemeCode,
                claimType = cleanClaimType,
                status = CaseStatus.DETAILS_PENDING.name,
                eventDate = collectedDetails["Event / Visit Date"]?.trim().orEmpty(),
                eventPlace = collectedDetails["Hospital / Place"]?.trim().orEmpty(),
                incidentDescription = incidentSummary.trim(),
                answers = collectedDetails + extraProfileAnswers,
                documentStatuses = emptyMap(),
                submissionChannel = "Email: ${GmailClaimService.DEMO_INSURER_EMAIL}",
                consentToStore = true,
                language = activeLang.code,
                history = listOf("Voice helpline opened active claim case $caseNumber and saved initial details")
            )
            repository.upsertCase(created)
            created
        }

        currentCallCaseId = savedCase.id
        appContextRef?.let { ctx ->
            viewModelScope.launch { FirestoreCloudSync.syncIfSignedIn(ctx, repository, uiLanguage.value) }
        }

        val nextStep = nextMissingIntakeStepForCase(savedCase)
        return "PROGRESS_SAVED for Case ID ${savedCase.caseNumber} (Status: ${savedCase.status}). " +
            "Saved so far: ${formatCaseMemoryBlock(savedCase)}\n" +
            "NEXT SINGLE QUESTION TO ASK NOW: $nextStep"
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
            _livePolicyShowcase.value?.let { currentShowcase ->
                val topic = currentShowcase.queryTopic.ifBlank { currentShowcase.title }
                val localizedPreview = RuralPolicyCatalog.fallbackShowcaseForQuery(topic, lang).copy(isLoading = true)
                _livePolicyShowcase.value = localizedPreview
                autoShowcaseJob?.cancel()
                autoShowcaseJob = viewModelScope.launch {
                    val refreshed = geminiServices.fetchLivePolicyShowcase(topic, lang, checklists.value)
                    _livePolicyShowcase.value = refreshed
                }
            }
            val alreadyActiveInSameLang = helplineEngine.state.value.callActive &&
                helplineEngine.state.value.language == lang
            if (!alreadyActiveInSameLang) {
                val activePrompt = helplineEngine.syncLanguage(lang)
                if (activePrompt != null) {
                    liveTransport.reconnectForLanguage(lang, activePrompt)
                }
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

    fun startHelplineCall(skipCountdown: Boolean = false) {
        countdownJob?.cancel()
        autoShowcaseJob?.cancel()
        _livePolicyShowcase.value = null
        lastAutoShowcaseTopic = ""
        currentCallCaseId = null
        currentCallOption2Active = false
        val lang = uiLanguage.value
        val greeting = helplineEngine.startCall(
            callingFromAnotherPhone = _callingFromAnotherPhone.value,
            callerPhone = _callerPhoneInput.value,
            initialLanguage = lang
        )
        if (skipCountdown) {
            _callCountdownSeconds.value = null
            startCallTimer()
            liveTransport.connectVoiceOrFallback(greeting, explicitLanguage = lang)
            return
        }

        countdownJob = viewModelScope.launch {
            // Start pre-connecting the Gemini Live WebSocket in parallel during the 3-second countdown
            // so the voice agent is already integrated and responds swiftly with zero latency at 0!
            val preConnectDeferred = async {
                liveTransport.preConnectVoiceSession(greeting, lang)
            }
            for (sec in 3 downTo 1) {
                _callCountdownSeconds.value = sec
                delay(1_000L)
            }
            val liveConnected = preConnectDeferred.await()
            if (liveConnected) {
                // Prevent duplicate greeting bubble: Gemini Live's spoken transcription populates bubble #1 cleanly
                helplineEngine.clearPreSeededGreetingForLiveStream()
            }
            _callCountdownSeconds.value = null
            startCallTimer()
            liveTransport.activateConnectedCall(greeting, lang)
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
            countdownJob?.cancel()
            _callCountdownSeconds.value = null
            timerJob?.cancel()
            liveTransport.disconnect()
            helplineEngine.simulateDropCall()
            _toastBanner.value = LocalizedCopy.toastCallDropped(uiLanguage.value)
        }
    }

    fun sendCallInput(input: String, isKeypad: Boolean = false) {
        viewModelScope.launch {
            val activeLang = helplineEngine.state.value.language
            val slower = helplineEngine.state.value.isSlowSpeech
            val trimmed = input.trim()
            if (trimmed.isBlank()) return@launch
            if (looksLikeOption2OrClaimSpeech(trimmed)) {
                currentCallOption2Active = true
            }

            if (!isKeypad && liveTransport.transportMode.value == TransportMode.LIVE_VOICE_AUDIO) {
                helplineEngine.appendLiveTranscript("Caller", trimmed)
                maybeTriggerLivePolicyShowcase(trimmed, activeLang)
                if (liveTransport.sendDirectLiveUserTurn(trimmed, activeLang)) {
                    return@launch
                }
            }

            val routeToVoiceAi = !isKeypad && helplineEngine.shouldRouteToGeminiVoiceAnswer(trimmed)
            if (routeToVoiceAi) {
                maybeTriggerLivePolicyShowcase(trimmed, activeLang)
                val matchedChecklist = helplineEngine.findChecklistForQuery(trimmed)
                val fallbackPrompt = helplineEngine.recordCallerQuestionTurn(trimmed)
                repository.setPreferredLanguage(activeLang, markChosen = true)

                _isVoiceProcessing.value = true
                val res = geminiServices.answerVoiceHelplineQuestion(
                    userQuestion = trimmed,
                    language = activeLang,
                    matchedChecklist = matchedChecklist,
                    allChecklists = checklists.value,
                    slower = slower
                )
                val finalVoiceReply = res.getOrNull()?.takeIf { it.isNotBlank() } ?: run {
                    if (matchedChecklist != null) {
                        val rawChk = helplineEngine.get_checklist(matchedChecklist.schemeCode).message
                        if (activeLang != AppLanguage.EN) {
                            geminiServices.polishVoiceReplyFast(rawChk, activeLang, slower)
                        } else rawChk
                    } else {
                        fallbackPrompt
                    }
                }
                _isVoiceProcessing.value = false

                helplineEngine.appendLiveTranscript("Bima Saathi", finalVoiceReply)
                liveTransport.sendTypedOrKeypadTurn(trimmed, finalVoiceReply, activeLang)
            } else {
                val rawReply = helplineEngine.handleCallerInput(trimmed, isKeypad)
                val updatedLang = helplineEngine.state.value.language
                repository.setPreferredLanguage(updatedLang, markChosen = true)

                val finalReply = if (updatedLang != AppLanguage.EN && containsSubstantialEnglish(rawReply)) {
                    _isVoiceProcessing.value = true
                    val translated = geminiServices.polishVoiceReplyFast(rawReply, updatedLang, slower)
                    _isVoiceProcessing.value = false
                    helplineEngine.replaceLastBotTranscript(translated)
                    translated
                } else {
                    rawReply
                }

                if (finalReply.isNotBlank()) {
                    liveTransport.sendTypedOrKeypadTurn(trimmed, finalReply, updatedLang)
                }
            }

            if (helplineEngine.state.value.step == CallStep.SUMMARY_ENDED) {
                timerJob?.cancel()
                liveTransport.disconnect()
            }
        }
    }

    private suspend fun processHandsFreeVadWav(wavBytes: ByteArray) {
        val activeLang = helplineEngine.state.value.language
        try {
            if (wavBytes.size <= 44 || !helplineEngine.state.value.callActive) return
            _isVoiceProcessing.value = true
            val transcription = geminiServices.transcribeAudioInLanguage(wavBytes, activeLang)
            _isVoiceProcessing.value = false

            val spokenText = transcription.getOrNull()?.trim().orEmpty()
            if (spokenText.isNotBlank()) {
                sendCallInput(spokenText, isKeypad = false)
            }
        } finally {
            _isVoiceProcessing.value = false
            liveTransport.setVadProcessingPause(false)
        }
    }

    // ==================== GMAIL CLAIM POLICY REQUEST & REPLY COVERAGE WORKFLOW ====================

    suspend fun requestPolicyDocumentsViaEmail(
        existingCaseNumber: String = "",
        claimCategory: String,
        incidentSummary: String,
        collectedDetails: Map<String, String>
    ): String {
        val profile = userProfile.value
        val activeLang = helplineEngine.state.value.language
        val schemeCode = when {
            claimCategory.contains("HEALTH", ignoreCase = true) || claimCategory.contains("SURGERY", ignoreCase = true) -> "G"
            claimCategory.contains("LIVESTOCK", ignoreCase = true) || claimCategory.contains("BUFFALO", ignoreCase = true) -> "E"
            claimCategory.contains("CROP", ignoreCase = true) -> "C"
            claimCategory.contains("LIFE", ignoreCase = true) -> "A"
            else -> "K"
        }

        // Reuse the active in-progress case ID if one was already opened during intake or resumed!
        val existingCase = cases.value.firstOrNull {
            existingCaseNumber.isNotBlank() && it.caseNumber.equals(existingCaseNumber.trim(), ignoreCase = true)
        } ?: currentCallCaseId?.let { id -> cases.value.firstOrNull { it.id == id } }

        val famId = existingCase?.familyId?.ifBlank { null } ?: families.value.firstOrNull()?.id ?: "fam_self"
        val polId = existingCase?.policyId?.ifBlank { null } ?: policies.value.firstOrNull()?.id ?: "pol_self"
        val caseNumber = existingCase?.caseNumber ?: "BS-2026-${(1000 + (System.currentTimeMillis() % 8999))}"
        val caseId = existingCase?.id ?: "case_${UUID.randomUUID().toString().take(8)}"

        val initialDocs = when (schemeCode) {
            "G" -> mapOf(
                "Policy Schedule & Coverage Statement (Insurer Email)" to "MISSING",
                "Hospital Discharge Summary & Surgery Notes" to "MISSING",
                "Itemized Hospital Bill & Receipts" to "MISSING",
                "Claimant ID & Cancelled Cheque" to "RECEIVED"
            )
            "E" -> mapOf(
                "Livestock Policy Certificate & Tag Record (Insurer Email)" to "MISSING",
                "Veterinary Post-Mortem Report" to "MISSING",
                "Ear Tag Photo with Dead Animal" to "MISSING",
                "Claimant ID & Bank Passbook" to "RECEIVED"
            )
            else -> mapOf(
                "Insurance Policy Copy (Insurer Email)" to "MISSING",
                "Supporting Incident Proof" to "MISSING",
                "Claimant ID & Bank Details" to "RECEIVED"
            )
        }

        val cleanClaimType = if (profile.policyType.isNotBlank()) {
            "$claimCategory — ${profile.policyType}"
        } else {
            claimCategory
        }
        val extraProfileAnswers = buildMap {
            if (profile.policyNumber.isNotBlank()) put("Policy Number", profile.policyNumber)
            if (profile.insuranceProvider.isNotBlank()) put("Insurance Provider", profile.insuranceProvider)
            put("Policy Paper Email Requested To", GmailClaimService.DEMO_INSURER_EMAIL)
        }
        val mergedAnswers = (existingCase?.answers.orEmpty() + collectedDetails + extraProfileAnswers)
        val mergedIncident = incidentSummary.trim().ifBlank { existingCase?.incidentDescription.orEmpty() }
        val mergedPlace = collectedDetails["Hospital / Place"]?.trim()?.takeIf { it.isNotBlank() }
            ?: existingCase?.eventPlace?.takeIf { it.isNotBlank() }
            ?: profile.village
        val mergedDate = collectedDetails["Event / Visit Date"]?.trim()?.takeIf { it.isNotBlank() }
            ?: collectedDetails["Event / Surgery Date"]?.trim()?.takeIf { it.isNotBlank() }
            ?: existingCase?.eventDate?.takeIf { it.isNotBlank() }
            ?: DemoSeedData.formatIsoDate(simulatedNowEpochMs.value)

        val newCase = ClaimCase(
            id = caseId,
            userId = currentUserId,
            caseNumber = caseNumber,
            familyId = famId,
            policyId = polId,
            claimantName = profile.fullName.trim(),
            claimantMobile = profile.aadhaarLinkedMobile.trim(),
            schemeCode = schemeCode,
            claimType = cleanClaimType,
            status = CaseStatus.DOCUMENTS_PENDING.name,
            eventDate = mergedDate,
            eventPlace = mergedPlace,
            incidentDescription = mergedIncident,
            answers = mergedAnswers,
            documentStatuses = existingCase?.documentStatuses?.takeIf { it.isNotEmpty() } ?: initialDocs,
            submissionChannel = "Email: ${GmailClaimService.DEMO_INSURER_EMAIL}",
            consentToStore = true,
            language = activeLang.code,
            history = (existingCase?.history.orEmpty() + "Voice helpline collected claim details & drafted policy request email to ${GmailClaimService.DEMO_INSURER_EMAIL}").takeLast(25)
        )
        currentCallCaseId = caseId
        repository.upsertCase(newCase)
        appContextRef?.let { ctx ->
            viewModelScope.launch { FirestoreCloudSync.syncIfSignedIn(ctx, repository, uiLanguage.value) }
        }

        val (subject, body) = GmailClaimService.buildPolicyRequestEmail(
            profile = profile,
            caseNumber = caseNumber,
            claimCategory = claimCategory,
            incidentSummary = mergedIncident,
            collectedDetails = collectedDetails
        )

        val baseState = ClaimEmailWorkflowState(
            status = ClaimEmailStatus.SENDING,
            senderEmail = GmailClaimService.NGO_SENDER_EMAIL,
            recipientEmail = GmailClaimService.DEMO_INSURER_EMAIL,
            caseId = caseId,
            caseNumber = caseNumber,
            claimCategory = claimCategory,
            incidentSummary = mergedIncident,
            collectedDetails = collectedDetails,
            subject = subject,
            draftedBody = body
        )
        _claimEmailState.value = baseState

        val token = GmailClaimService.currentAccessTokenOrNull()
            ?: hostActivityRef?.get()?.let { act -> GmailClaimService.trySilentGmailAuthorization(act) }
        if (token == null) {
            _claimEmailState.value = baseState.copy(status = ClaimEmailStatus.NEEDS_GMAIL_AUTH)
            return "Case $caseNumber created with all details. Please approve the one-time NGO desk Gmail access for ${GmailClaimService.NGO_SENDER_EMAIL} on screen so I can send the document request to ${GmailClaimService.DEMO_INSURER_EMAIL} automatically."
        }

        val sendRes = GmailClaimService.sendPolicyRequestEmail(
            accessToken = token,
            toEmail = GmailClaimService.DEMO_INSURER_EMAIL,
            subject = subject,
            bodyText = body
        )
        return sendRes.fold(
            onSuccess = { (msgId, threadId) ->
                _claimEmailState.value = baseState.copy(
                    status = ClaimEmailStatus.WAITING_FOR_REPLY,
                    sentMessageId = msgId,
                    threadId = threadId,
                    sentAtEpochMs = System.currentTimeMillis(),
                    errorMessage = null
                )
                startInsurerReplyPolling()
                "Policy-document request email for case $caseNumber has been sent from our NGO desk (${GmailClaimService.NGO_SENDER_EMAIL}) to ${GmailClaimService.DEMO_INSURER_EMAIL}. I am now watching automatically for the reply so I can calculate how much claim you can get and save your completed paperwork in Recent Documents."
            },
            onFailure = { err ->
                _claimEmailState.value = baseState.copy(
                    status = ClaimEmailStatus.NEEDS_GMAIL_AUTH,
                    errorMessage = err.localizedMessage
                )
                "Case $caseNumber created. Please approve the one-time NGO desk Gmail prompt for ${GmailClaimService.NGO_SENDER_EMAIL} on screen so I can send the request to ${GmailClaimService.DEMO_INSURER_EMAIL}."
            }
        )
    }

    fun warmUpGmailAuthSilently(activity: Activity) {
        appContextRef = activity.applicationContext
        hostActivityRef = WeakReference(activity)
        if (GmailClaimService.hasValidInMemoryToken()) return
        viewModelScope.launch {
            try {
                GmailClaimService.trySilentGmailAuthorization(activity)
            } catch (_: Exception) {
            }
        }
    }

    fun authorizeGmailAndSendPendingEmail(
        activity: Activity,
        onNeedsConsent: (PendingIntent) -> Unit
    ) {
        appContextRef = activity.applicationContext
        hostActivityRef = WeakReference(activity)
        viewModelScope.launch {
            val outcome = GmailClaimService.requestGmailAuthorization(activity)
            when (outcome) {
                is GmailAuthOutcome.Authorized -> sendPendingClaimEmailWithToken(outcome.accessToken)
                is GmailAuthOutcome.NeedsConsent -> onNeedsConsent(outcome.pendingIntent)
                is GmailAuthOutcome.Failed -> {
                    _claimEmailState.value = _claimEmailState.value.copy(
                        status = ClaimEmailStatus.ERROR,
                        errorMessage = outcome.message
                    )
                    _toastBanner.value = outcome.message
                }
            }
        }
    }

    fun onGmailAuthorizationResult(context: Context, data: Intent?) {
        appContextRef = context.applicationContext
        viewModelScope.launch {
            val res = GmailClaimService.handleAuthorizationActivityResult(context, data)
            res.onSuccess { token ->
                val cur = _claimEmailState.value
                if (cur.status == ClaimEmailStatus.WAITING_FOR_REPLY || cur.threadId.isNotBlank()) {
                    checkInsurerEmailReplyNow(context)
                } else if (cur.draftedBody.isNotBlank()) {
                    sendPendingClaimEmailWithToken(token)
                } else {
                    _toastBanner.value = "Gmail connected for claim requests."
                }
            }.onFailure { err ->
                _claimEmailState.value = _claimEmailState.value.copy(
                    status = ClaimEmailStatus.NEEDS_GMAIL_AUTH,
                    errorMessage = err.localizedMessage ?: "Gmail authorization cancelled."
                )
            }
        }
    }

    private suspend fun sendPendingClaimEmailWithToken(token: String) {
        val cur = _claimEmailState.value
        if (cur.draftedBody.isBlank()) return
        _claimEmailState.value = cur.copy(status = ClaimEmailStatus.SENDING, errorMessage = null)
        val res = GmailClaimService.sendPolicyRequestEmail(
            accessToken = token,
            toEmail = cur.recipientEmail,
            subject = cur.subject,
            bodyText = cur.draftedBody
        )
        res.onSuccess { (msgId, threadId) ->
            _claimEmailState.value = cur.copy(
                status = ClaimEmailStatus.WAITING_FOR_REPLY,
                sentMessageId = msgId,
                threadId = threadId,
                sentAtEpochMs = System.currentTimeMillis(),
                errorMessage = null
            )
            val activeLang = helplineEngine.state.value.language
            val confirmText = when (activeLang) {
                AppLanguage.HI -> "${cur.recipientEmail} पर पॉलिसी दस्तावेज़ अनुरोध ईमेल भेज दिया गया है। जवाब आते ही मैं आपकी क्लेम राशि की गणना करके पूरा दस्तावेज़ 'हाल के दस्तावेज़' में सहेज दूँगी।"
                AppLanguage.TE -> "${cur.recipientEmail} కు పాలసీ పత్రాల అభ్యర్థన ఇమెయిల్ పంపబడింది. సమాధానం రాగానే మీకు ఎంత క్లెయిమ్ వస్తుందో లెక్కించి పూర్తి డాక్యుమెంట్‌ను 'ఇటీవలి పత్రాలు'లో సేవ్ చేస్తాను."
                AppLanguage.TA -> "${cur.recipientEmail} க்கு பாலிசி ஆவணக் கோரிக்கை மின்னஞ்சல் அனுப்பப்பட்டது. பதில் வந்தவுடன் உங்கள் கோரிக்கை தொகையைக் கணக்கிட்டு முழு ஆவணத்தை 'சமீபத்திய ஆவணங்கள்' பகுதியில் சேமிப்பேன்."
                AppLanguage.KN -> "${cur.recipientEmail} ಗೆ ಪಾಲಿಸಿ ದಾಖಲೆ ವಿನಂತಿ ಇಮೇಲ್ ಕಳುಹಿಸಲಾಗಿದೆ. ಉತ್ತರ ಬಂದ ತಕ್ಷಣ ನಿಮ್ಮ ಕ್ಲೈಮ್ ಮೊತ್ತವನ್ನು ಲೆಕ್ಕಹಾಕಿ ಪೂರ್ಣ ದಾಖಲೆಯನ್ನು 'ಇತ್ತೀಚಿನ ದಾಖಲೆಗಳು' ನಲ್ಲಿ ಉಳಿಸುತ್ತೇನೆ."
                AppLanguage.MR -> "${cur.recipientEmail} वर पॉलिसी कागदपत्रांची विनंती पाठवली आहे. उत्तर आल्यावर मी तुमची दावा रक्कम मोजून पूर्ण दस्तऐवज 'अलीकडील कागदपत्रे' मध्ये जतन करेन."
                AppLanguage.EN -> "I have sent the policy document request email to ${cur.recipientEmail}. I am automatically watching for the reply to calculate how much claim you can avail and save your completed paperwork in Recent Documents."
            }
            helplineEngine.appendLiveTranscript("Bima Saathi", confirmText)
            liveTransport.announceProactiveUpdate(confirmText, activeLang)
            startInsurerReplyPolling()
        }.onFailure { err ->
            _claimEmailState.value = cur.copy(
                status = ClaimEmailStatus.ERROR,
                errorMessage = err.localizedMessage ?: "Failed to send email."
            )
        }
    }

    fun openFallbackEmailComposer(context: Context) {
        val cur = _claimEmailState.value
        val opened = GmailClaimService.openFallbackEmailComposer(
            context = context,
            toEmail = cur.recipientEmail,
            subject = cur.subject,
            body = cur.draftedBody
        )
        if (!opened) {
            _toastBanner.value = "No email app found on this device. Please authorize Gmail above."
        }
    }

    private fun startInsurerReplyPolling() {
        emailPollingJob?.cancel()
        emailPollingJob = viewModelScope.launch {
            repeat(150) {
                delay(8_000L)
                val cur = _claimEmailState.value
                if (cur.status != ClaimEmailStatus.WAITING_FOR_REPLY) return@launch
                val token = GmailClaimService.currentAccessTokenOrNull()
                    ?: hostActivityRef?.get()?.let { act -> GmailClaimService.trySilentGmailAuthorization(act) }
                    ?: return@launch
                val found = checkInsurerEmailReplyInternal(token, announceIfFound = true)
                if (found) return@launch
            }
        }
    }

    fun checkInsurerEmailReplyNow(context: Context) {
        appContextRef = context.applicationContext
        viewModelScope.launch {
            val token = GmailClaimService.currentAccessTokenOrNull()
                ?: hostActivityRef?.get()?.let { act -> GmailClaimService.trySilentGmailAuthorization(act) }
            if (token == null) {
                _claimEmailState.value = _claimEmailState.value.copy(status = ClaimEmailStatus.NEEDS_GMAIL_AUTH)
                return@launch
            }
            val found = checkInsurerEmailReplyInternal(token, announceIfFound = true)
            if (!found) {
                _toastBanner.value = LocalizedCopy.waitingForReplyLabel(uiLanguage.value)
            }
        }
    }

    private suspend fun checkInsurerEmailReplyFromTool(caseNumberHint: String = ""): String {
        var cur = _claimEmailState.value

        // Hydrate from persisted active case if caller called back later or reopened the app!
        val matchedCase = cases.value.firstOrNull {
            caseNumberHint.isNotBlank() && it.caseNumber.equals(caseNumberHint.trim(), ignoreCase = true)
        } ?: currentCallCaseId?.let { id -> cases.value.firstOrNull { it.id == id } }
            ?: cases.value.firstOrNull { CaseStatus.fromName(it.status).isActive() }

        if (matchedCase != null && (cur.caseNumber.isBlank() || (caseNumberHint.isNotBlank() && !cur.caseNumber.equals(caseNumberHint.trim(), ignoreCase = true)))) {
            // If this saved case was ALREADY processed with insurer reply, return its saved payout update right away!
            val savedEligible = matchedCase.answers["Eligible Claim Amount (You Can Avail)"]
            if (!savedEligible.isNullOrBlank()) {
                val totalCov = matchedCase.answers["Total Coverage"].orEmpty()
                val usedCov = matchedCase.answers["Used Coverage"].orEmpty()
                val remCov = matchedCase.answers["Remaining Available Coverage"].orEmpty()
                val eligText = matchedCase.answers["Procedure / Claim Eligibility"].orEmpty()
                return "Case ${matchedCase.caseNumber} already received the insurer's reply! " +
                    "Total Coverage: $totalCov, Used Coverage: $usedCov, Remaining Available: $remCov, Eligible Claim Amount You Can Avail: $savedEligible. " +
                    "Eligibility: $eligText. The completed Claim Packet PDF is saved in Recent Documents."
            }
            cur = ClaimEmailWorkflowState(
                status = ClaimEmailStatus.WAITING_FOR_REPLY,
                senderEmail = GmailClaimService.NGO_SENDER_EMAIL,
                recipientEmail = GmailClaimService.DEMO_INSURER_EMAIL,
                caseId = matchedCase.id,
                caseNumber = matchedCase.caseNumber,
                claimCategory = matchedCase.claimType,
                incidentSummary = matchedCase.incidentDescription,
                collectedDetails = matchedCase.answers,
                sentAtEpochMs = 0L
            )
            _claimEmailState.value = cur
        }

        if (cur.status == ClaimEmailStatus.REPLY_PROCESSED && cur.coverageAnalysis != null) {
            val ca = cur.coverageAnalysis
            return "Insurer reply already processed for Case ${cur.caseNumber}. Total Coverage: ${ca.totalCoverage}, Used Coverage: ${ca.usedCoverage}, Remaining Available: ${ca.remainingCoverage}, Eligible Claim Amount You Can Avail: ${ca.eligibleClaimAmount}. Eligibility: ${ca.procedureOrClaimEligibility}. Completed claim paperwork PDF is saved in Recent Documents."
        }
        val token = GmailClaimService.currentAccessTokenOrNull()
            ?: hostActivityRef?.get()?.let { act -> GmailClaimService.trySilentGmailAuthorization(act) }
            ?: return "Please approve the Gmail prompt on screen so I can check for replies from ${GmailClaimService.DEMO_INSURER_EMAIL} for Case ${cur.caseNumber}."
        val found = checkInsurerEmailReplyInternal(token, announceIfFound = false)
        return if (found) {
            val ca = _claimEmailState.value.coverageAnalysis
            "Insurer reply and documents received from ${GmailClaimService.DEMO_INSURER_EMAIL} for Case ${cur.caseNumber}! " +
                "Total Coverage: ${ca?.totalCoverage}, Used Coverage: ${ca?.usedCoverage}, Remaining Available: ${ca?.remainingCoverage}, Eligible Claim Amount You Can Avail: ${ca?.eligibleClaimAmount}. " +
                "Eligibility: ${ca?.procedureOrClaimEligibility}. Completed claim paperwork PDF is now saved in Recent Documents in the app!"
        } else {
            "No reply has arrived yet from ${GmailClaimService.DEMO_INSURER_EMAIL} for Case ${cur.caseNumber}. I am keeping watch automatically and will calculate your eligible claim amount and save the completed paperwork in Recent Documents as soon as it arrives."
        }
    }

    private suspend fun checkInsurerEmailReplyInternal(
        accessToken: String,
        announceIfFound: Boolean
    ): Boolean {
        val cur = _claimEmailState.value
        _claimEmailState.value = cur.copy(status = ClaimEmailStatus.CHECKING_REPLY, errorMessage = null)

        val replyRes = GmailClaimService.checkForInsurerReply(
            accessToken = accessToken,
            threadId = cur.threadId,
            sentMessageId = cur.sentMessageId,
            caseNumber = cur.caseNumber,
            insurerEmail = cur.recipientEmail,
            sentAtEpochMs = cur.sentAtEpochMs
        )
        val reply = replyRes.getOrElse { err ->
            _claimEmailState.value = cur.copy(
                status = ClaimEmailStatus.WAITING_FOR_REPLY,
                errorMessage = err.localizedMessage
            )
            return false
        }
        if (reply == null) {
            _claimEmailState.value = cur.copy(status = ClaimEmailStatus.WAITING_FOR_REPLY)
            return false
        }

        val activeLang = if (helplineEngine.state.value.callActive) helplineEngine.state.value.language else uiLanguage.value
        val analysisRes = geminiServices.analyzeInsurerEmailReply(
            reply = reply,
            profile = userProfile.value,
            claimCategory = cur.claimCategory.ifBlank { "HEALTH_SURGERY" },
            incidentSummary = cur.incidentSummary,
            collectedDetails = cur.collectedDetails,
            language = activeLang
        )
        val analysis = analysisRes.getOrElse { err ->
            _claimEmailState.value = cur.copy(
                status = ClaimEmailStatus.ERROR,
                errorMessage = err.localizedMessage ?: "Failed to analyze insurer reply."
            )
            return false
        }

        // 1. Persist every received Gmail attachment permanently on disk AND in the app database for future use
        val savedAttachments = mutableListOf<Triple<String, File, String>>() // (originalName, file, mimeType)
        val todayLabel = DemoSeedData.formatIsoDate(simulatedNowEpochMs.value)
        appContextRef?.let { ctx ->
            withContext(Dispatchers.IO) {
                val attDir = File(ctx.filesDir, "claim_documents/${cur.caseNumber.ifBlank { "case" }}_attachments").apply { mkdirs() }
                reply.attachments.forEach { att ->
                    try {
                        val safeName = att.filename.replace(Regex("[^A-Za-z0-9._-]"), "_")
                            .ifBlank { "insurer_doc_${System.currentTimeMillis()}.pdf" }
                        val savedFile = File(attDir, safeName)
                        savedFile.writeBytes(att.bytes)
                        savedAttachments.add(Triple(att.filename, savedFile, att.mimeType.ifBlank { "application/pdf" }))
                    } catch (_: Exception) {
                    }
                }
            }
        }
        val savedAttachmentNames = savedAttachments.map { it.first }

        // 2. Permanently store/update the verified PolicyRecord in the database so future claims & voice calls remember it
        val resolvedSchemeCode = when {
            analysis.claimCategory.contains("LIVESTOCK", ignoreCase = true) -> "E"
            analysis.claimCategory.contains("CROP", ignoreCase = true) -> "C"
            analysis.claimCategory.contains("LIFE", ignoreCase = true) -> "A"
            else -> "G"
        }
        val existingCase = cases.value.firstOrNull { it.id == cur.caseId }
        val resolvedPolicyNumber = analysis.policyNumber.takeIf { it.isNotBlank() && !it.equals("Not provided", ignoreCase = true) }
            ?: userProfile.value.policyNumber
        val savedPolicy = if (resolvedPolicyNumber.isNotBlank() || analysis.schemeName.isNotBlank() || analysis.insurerName.isNotBlank()) {
            val policyId = "pol_gmail_${(resolvedPolicyNumber.ifBlank { cur.caseNumber }).replace(Regex("[^A-Za-z0-9_-]"), "_").take(40)}"
            val polRecord = PolicyRecord(
                id = policyId,
                userId = currentUserId,
                familyId = existingCase?.familyId?.ifBlank { "fam_self" } ?: families.value.firstOrNull()?.id ?: "fam_self",
                memberName = existingCase?.claimantName?.ifBlank { userProfile.value.fullName }.orEmpty().ifBlank { "Policyholder" },
                insurer = analysis.insurerName.ifBlank { userProfile.value.insuranceProvider.ifBlank { "Insurer Desk" } },
                schemeCode = resolvedSchemeCode,
                schemeName = analysis.schemeName.ifBlank { cur.claimCategory.ifBlank { "Insurance Policy" } },
                policyNumber = resolvedPolicyNumber.ifBlank { cur.caseNumber },
                sumInsured = analysis.totalCoverage.ifBlank { analysis.remainingCoverage },
                exclusions = analysis.exclusionsOrNotes,
                coverageDetails = buildString {
                    append("Total Coverage: ${analysis.totalCoverage} | Used: ${analysis.usedCoverage} | Remaining: ${analysis.remainingCoverage}")
                    if (analysis.eligibleClaimAmount.isNotBlank()) append(" | Eligible Claim: ${analysis.eligibleClaimAmount}")
                    if (analysis.procedureOrClaimEligibility.isNotBlank()) append("\n${analysis.procedureOrClaimEligibility}")
                    append("\nRetrieved from: ${reply.from}")
                },
                humanConfirmed = true,
                lostPolicyFlag = false
            )
            repository.upsertPolicy(polRecord)
            polRecord
        } else {
            policies.value.firstOrNull { it.id == existingCase?.policyId }
        }

        // 3. Build clean, deduplicated document checklist (mark insurer email policy request as VERIFIED)
        val updatedDocs = linkedMapOf<String, String>()
        (existingCase?.documentStatuses ?: emptyMap()).forEach { (docName, status) ->
            val lower = docName.lowercase()
            if (lower.contains("insurer email") || lower.contains("policy schedule") || lower.contains("policy copy") || lower.contains("policy certificate")) {
                updatedDocs[docName] = "VERIFIED"
            } else {
                updatedDocs[docName] = status
            }
        }
        fun hasSimilarKey(candidate: String): Boolean {
            val norm = candidate.lowercase().replace(Regex("[^a-z0-9]"), "")
            return updatedDocs.keys.any { existing ->
                val exNorm = existing.lowercase().replace(Regex("[^a-z0-9]"), "")
                exNorm == norm || (norm.length >= 10 && (exNorm.contains(norm) || norm.contains(exNorm)))
            }
        }
        analysis.fetchedDocuments.forEach { docLabel ->
            if (docLabel.isNotBlank()) updatedDocs[docLabel] = "VERIFIED"
        }
        savedAttachmentNames.forEach { fileName ->
            updatedDocs["Insurer Attachment: $fileName"] = "VERIFIED"
        }
        analysis.missingDocuments.forEach { docLabel ->
            if (docLabel.isNotBlank() && !hasSimilarKey(docLabel)) {
                updatedDocs[docLabel] = "MISSING"
            }
        }
        if (updatedDocs.isEmpty()) {
            updatedDocs["Insurer Policy Papers (Fetched via Email)"] = "VERIFIED"
        }

        val enrichedAnswers = (existingCase?.answers ?: cur.collectedDetails) + buildMap {
            put("Total Coverage", analysis.totalCoverage)
            put("Used Coverage", analysis.usedCoverage)
            put("Remaining Available Coverage", analysis.remainingCoverage)
            put("Eligible Claim Amount (You Can Avail)", analysis.eligibleClaimAmount)
            put("Procedure / Claim Eligibility", analysis.procedureOrClaimEligibility)
            if (savedAttachmentNames.isNotEmpty()) {
                put("Collected Insurer Attachments", savedAttachmentNames.joinToString(", "))
            }
            if (analysis.exclusionsOrNotes.isNotEmpty()) {
                put("Policy Exclusions / Co-pay Notes", analysis.exclusionsOrNotes.joinToString(" | "))
            }
            put("Insurer Email Source", "${reply.from} (${reply.subject})")
        }
        val resolvedClaimType = when {
            analysis.schemeName.isNotBlank() -> analysis.schemeName
            existingCase?.claimType?.isNotBlank() == true -> existingCase.claimType
            else -> analysis.claimCategory.ifBlank { "Insurance Claim" }
        }
        val updatedCase = (existingCase ?: ClaimCase(
            id = cur.caseId.ifBlank { "case_${UUID.randomUUID().toString().take(8)}" },
            userId = currentUserId,
            caseNumber = cur.caseNumber.ifBlank { "BS-2026-EMAIL" },
            familyId = families.value.firstOrNull()?.id ?: "fam_self",
            claimantName = userProfile.value.fullName.trim(),
            claimantMobile = userProfile.value.aadhaarLinkedMobile.trim(),
            schemeCode = resolvedSchemeCode,
            claimType = resolvedClaimType
        )).copy(
            policyId = savedPolicy?.id ?: existingCase?.policyId.orEmpty(),
            schemeCode = resolvedSchemeCode,
            claimType = resolvedClaimType,
            status = CaseStatus.READY_TO_PRINT.name,
            helperApproved = true,
            answers = enrichedAnswers,
            documentStatuses = updatedDocs,
            language = activeLang.code,
            history = (existingCase?.history ?: emptyList()) +
                "Fetched insurer documents from ${reply.from}; Total: ${analysis.totalCoverage}, Used: ${analysis.usedCoverage}, Remaining: ${analysis.remainingCoverage}, Eligible Claim: ${analysis.eligibleClaimAmount}"
        )
        repository.upsertCase(updatedCase)

        // 4. Record EVERY retrieved Gmail attachment permanently in the Documents database (for future use)
        val baseTimestamp = System.currentTimeMillis()
        savedAttachments.forEachIndexed { idx, (origName, file, mime) ->
            repository.recordGeneratedDocument(
                GeneratedDocumentRecord(
                    id = "doc_gmail_${updatedCase.caseNumber}_$idx",
                    caseId = updatedCase.id,
                    title = origName.substringBeforeLast('.').ifBlank { origName },
                    subtitle = "Insurer Document • ${analysis.insurerName.ifBlank { reply.from }}",
                    schemeCode = updatedCase.schemeCode,
                    filePath = file.absolutePath,
                    createdDateLabel = todayLabel,
                    createdEpochMs = baseTimestamp - ((idx + 1) * 1000L),
                    helperApproved = true,
                    mimeType = mime,
                    sourceType = "INSURER_EMAIL_DOC",
                    sourceEmail = reply.from,
                    extractedSummary = analysis.procedureOrClaimEligibility.take(400),
                    policyNumber = resolvedPolicyNumber
                )
            )
        }

        // 5. Translate into chosen regional language if non-English, then generate executive Bilingual PDF & pin at top of Recent Documents
        val bilingualTranslation = if (activeLang != AppLanguage.EN) {
            val verifiedList = updatedDocs.filterValues { it == "VERIFIED" || it == "RECEIVED" }.keys.toList()
            val missingList = updatedDocs.filterValues { it != "VERIFIED" && it != "RECEIVED" }.keys.toList()
            geminiServices.translateClaimPacketForPdf(
                language = activeLang,
                claimType = resolvedClaimType,
                incidentDescription = updatedCase.incidentDescription,
                eligibilityExplanation = analysis.procedureOrClaimEligibility,
                detailsMap = cur.collectedDetails,
                exclusions = analysis.exclusionsOrNotes,
                verifiedDocs = verifiedList,
                missingDocs = missingList
            )
        } else null

        var pdfPath = ""
        val subtitleWithEligible = buildString {
            val baseType = analysis.schemeName.ifBlank { updatedCase.claimType }
            append(baseType)
            if (analysis.eligibleClaimAmount.isNotBlank()) {
                append(" • ")
                append(LocalizedCopy.eligibleClaimShortLabel(activeLang))
                append(": ")
                append(analysis.eligibleClaimAmount)
            }
        }
        appContextRef?.let { ctx ->
            val fam = families.value.firstOrNull { it.id == updatedCase.familyId }
            val pol = savedPolicy ?: policies.value.firstOrNull { it.id == updatedCase.policyId }
            val task = tasks.value.firstOrNull { it.caseId == updatedCase.id && it.assignedRole == "VERIFIER" }
            val pdfFile = withContext(Dispatchers.IO) {
                ClaimPacketPdfGenerator.generateClaimPacketPdf(
                    context = ctx,
                    claimCase = updatedCase,
                    family = fam,
                    policy = pol,
                    verifierTask = task,
                    bilingualTranslation = bilingualTranslation
                )
            }
            pdfPath = pdfFile.absolutePath
            repository.recordGeneratedDocument(
                GeneratedDocumentRecord(
                    id = "doc_claim_${updatedCase.caseNumber}",
                    caseId = updatedCase.id,
                    title = "${updatedCase.caseNumber} • Claim Packet",
                    subtitle = subtitleWithEligible,
                    schemeCode = updatedCase.schemeCode,
                    filePath = pdfFile.absolutePath,
                    createdDateLabel = todayLabel,
                    createdEpochMs = baseTimestamp,
                    helperApproved = true,
                    mimeType = "application/pdf",
                    sourceType = "CLAIM_PACKET",
                    sourceEmail = reply.from,
                    extractedSummary = analysis.procedureOrClaimEligibility.take(400),
                    policyNumber = resolvedPolicyNumber
                )
            )
            // Back up newly retrieved policy, case, Gmail attachments & generated PDF to Firestore if connected
            viewModelScope.launch {
                FirestoreCloudSync.syncIfSignedIn(ctx, repository, activeLang)
            }
        }

        _claimEmailState.value = cur.copy(
            status = ClaimEmailStatus.REPLY_PROCESSED,
            replyBodyPreview = reply.bodyText.take(400),
            coverageAnalysis = analysis,
            generatedPdfFilePath = pdfPath,
            savedAttachmentNames = savedAttachmentNames,
            errorMessage = null
        )

        _toastBanner.value = LocalizedCopy.claimPaperworkSavedToRecentToast(activeLang, analysis.eligibleClaimAmount)

        if (announceIfFound && helplineEngine.state.value.callActive) {
            val spoken = analysis.spokenSummaryInLanguage.ifBlank {
                "Insurer documents received! Your eligible claim amount is ${analysis.eligibleClaimAmount} out of ${analysis.remainingCoverage} remaining coverage. Your completed claim paperwork is now saved in Recent Documents."
            }
            helplineEngine.appendLiveTranscript("Bima Saathi", spoken)
            liveTransport.announceProactiveUpdate(spoken, activeLang)
        }
        return true
    }

    fun openGeneratedClaimPacketPdf(context: Context): File? {
        appContextRef = context.applicationContext
        val cur = _claimEmailState.value
        if (cur.generatedPdfFilePath.isNotBlank()) {
            val existing = File(cur.generatedPdfFilePath)
            if (existing.exists()) return existing
        }
        val claimCase = cases.value.firstOrNull { it.id == cur.caseId } ?: return null
        val file = generateClaimPdf(context, claimCase)
        _claimEmailState.value = cur.copy(generatedPdfFilePath = file.absolutePath)
        return file
    }

    fun showMicUnavailableNotice() {
        val activeLang = helplineEngine.state.value.language
        val notice = LocalizedCopy.micUnavailableNotice(activeLang)
        _toastBanner.value = notice
        liveTransport.speakReply(notice, activeLang)
    }

    private fun containsSubstantialEnglish(text: String): Boolean {
        val englishWords = Regex("\\b[a-z]{4,}\\b").findAll(text).count()
        return englishWords >= 3
    }

    fun hangUpCall() {
        countdownJob?.cancel()
        autoShowcaseJob?.cancel()
        _callCountdownSeconds.value = null
        _livePolicyShowcase.value = null
        lastAutoShowcaseTopic = ""
        val transcriptSnapshot = helplineEngine.state.value.transcript
        val activeLang = helplineEngine.state.value.language
        val callCaseIdSnapshot = currentCallCaseId
        val wasOption2Call = currentCallOption2Active
        currentCallCaseId = null
        currentCallOption2Active = false

        // Keep emailPollingJob alive in the background if we are waiting for ashishallu4@gmail.com to reply,
        // so the completed claim paperwork automatically appears in Recent Documents on Home!
        timerJob?.cancel()
        liveTransport.disconnect()
        viewModelScope.launch {
            persistMidCallClaimMemoryIfNeeded(
                transcript = transcriptSnapshot,
                activeLang = activeLang,
                callCaseId = callCaseIdSnapshot,
                wasOption2Call = wasOption2Call
            )
            if (helplineEngine.state.value.callActive) {
                helplineEngine.endCallCleanly()
            }
        }
    }

    /**
     * Guarantees that if the caller started a claim (Option 2) and hung up mid-conversation,
     * their spoken context and Case ID are saved permanently so the next call resumes seamlessly!
     */
    private suspend fun persistMidCallClaimMemoryIfNeeded(
        transcript: List<String>,
        activeLang: AppLanguage,
        callCaseId: String?,
        wasOption2Call: Boolean
    ) {
        val callerLines = transcript
            .filter { it.startsWith("Caller:", ignoreCase = true) }
            .map { it.removePrefix("Caller:").trim() }
            .filter { it.isNotBlank() }
        if (callerLines.isEmpty()) return

        val compactConversation = transcript
            .takeLast(8)
            .joinToString(" | ") { it.trim().take(160) }
            .take(900)

        if (callCaseId != null) {
            val existing = cases.value.firstOrNull { it.id == callCaseId } ?: return
            val updated = existing.copy(
                answers = existing.answers + ("Last Call Conversation" to compactConversation),
                history = (existing.history + "Call ended; saved conversation memory for follow-up").takeLast(25)
            )
            repository.upsertCase(updated)
            appContextRef?.let { ctx -> FirestoreCloudSync.syncIfSignedIn(ctx, repository, uiLanguage.value) }
            return
        }

        // Caller started Option 2 / claim intake and hung up before save_claim_progress fired!
        val substantiveCallerLines = callerLines.filter { line ->
            val l = line.lowercase()
            l != "2" && l != "two" && l != "rendu" && l != "రెండు" && l != "दो" && l != "दोन" && line.length > 2
        }
        if (wasOption2Call && substantiveCallerLines.isNotEmpty()) {
            val profile = userProfile.value
            val caseNumber = "BS-2026-${(1000 + (System.currentTimeMillis() % 8999))}"
            val caseId = "case_${UUID.randomUUID().toString().take(8)}"
            val inferredIncident = substantiveCallerLines.joinToString("; ").take(320)
            val inferredCategory = when {
                inferredIncident.contains("buffalo", ignoreCase = true) || inferredIncident.contains("cow", ignoreCase = true) -> "LIVESTOCK_DEATH"
                inferredIncident.contains("crop", ignoreCase = true) || inferredIncident.contains("flood", ignoreCase = true) -> "CROP"
                else -> "HEALTH_SURGERY"
            }
            val schemeCode = when (inferredCategory) {
                "LIVESTOCK_DEATH" -> "E"
                "CROP" -> "C"
                else -> "G"
            }
            val draftCase = ClaimCase(
                id = caseId,
                userId = currentUserId,
                caseNumber = caseNumber,
                familyId = families.value.firstOrNull()?.id ?: "fam_self",
                policyId = policies.value.firstOrNull()?.id ?: "pol_self",
                claimantName = profile.fullName.trim(),
                claimantMobile = profile.aadhaarLinkedMobile.trim(),
                schemeCode = schemeCode,
                claimType = if (profile.policyType.isNotBlank()) "$inferredCategory — ${profile.policyType}" else inferredCategory,
                status = CaseStatus.DETAILS_PENDING.name,
                incidentDescription = inferredIncident,
                answers = buildMap {
                    if (profile.policyNumber.isNotBlank()) put("Policy Number", profile.policyNumber)
                    if (profile.insuranceProvider.isNotBlank()) put("Insurance Provider", profile.insuranceProvider)
                    put("Last Call Conversation", compactConversation)
                },
                submissionChannel = "Email: ${GmailClaimService.DEMO_INSURER_EMAIL}",
                consentToStore = true,
                language = activeLang.code,
                history = listOf("Caller hung up mid-intake; auto-saved active draft case $caseNumber for seamless callback resume")
            )
            repository.upsertCase(draftCase)
            appContextRef?.let { ctx -> FirestoreCloudSync.syncIfSignedIn(ctx, repository, uiLanguage.value) }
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
        countdownJob?.cancel()
        emailPollingJob?.cancel()
        timerJob?.cancel()
        repository.stopListeners()
        liveTransport.shutdown()
    }
}
