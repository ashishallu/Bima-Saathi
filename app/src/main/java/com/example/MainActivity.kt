package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.GeminiServices
import com.example.ai.LiveHelplineTransport
import com.example.data.firebase.configureAppCheck
import com.example.data.model.GeneratedDocumentRecord
import com.example.data.repository.BimaSaathiRepository
import com.example.data.seed.LocalizedCopy
import com.example.domain.HelplineEngine
import com.example.pdf.ClaimPacketPdfGenerator
import com.example.ui.BimaSaathiViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AppRoute
import com.example.ui.screens.CaseDetailScreen
import com.example.ui.screens.ChatbotSheet
import com.example.ui.screens.ChecklistManagerScreen
import com.example.ui.screens.DemoSmsInboxScreen
import com.example.ui.screens.DocumentsVaultSheet
import com.example.ui.screens.FamiliesPoliciesScreen
import com.example.ui.screens.HelperDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.PhoneCallScreen
import com.example.ui.screens.ProfileSheet
import com.example.ui.screens.VerifierTaskScreen
import com.example.ui.theme.BimaSaathiTheme
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.UrgentCrimson
import com.example.ui.theme.fontFamilyForScript
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            BimaSaathiTheme {
                BimaSaathiRoot()
            }
        }
    }
}

private enum class ActiveOverlay {
    NONE,
    PHONE_CALL,
    PROFILE,
    CHATBOT,
    DOCUMENTS_VAULT,
    MODULE_SUBSCREEN
}

@Composable
private fun BimaSaathiRoot(currentUserId: String = "local_bima_workspace") {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val vm: BimaSaathiViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val repo = BimaSaathiRepository.createLocalWorkspace(
                    context = appContext,
                    userId = currentUserId
                )
                val engine = HelplineEngine(repo)
                val gemini = GeminiServices()
                val transport = LiveHelplineTransport(appContext, engine)
                BimaSaathiViewModel(repo, engine, gemini, transport, currentUserId)
            }
        }
    )

    val hasChosenLanguage by vm.hasChosenLanguage.collectAsStateWithLifecycle()
    val uiLanguage by vm.uiLanguage.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val generatedDocuments by vm.generatedDocuments.collectAsStateWithLifecycle()
    val families by vm.families.collectAsStateWithLifecycle()
    val policies by vm.policies.collectAsStateWithLifecycle()
    val cases by vm.cases.collectAsStateWithLifecycle()
    val checklists by vm.checklists.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val smsMessages by vm.smsMessages.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val simulatedNow by vm.simulatedNowEpochMs.collectAsStateWithLifecycle()
    val droppedCall by vm.droppedCall.collectAsStateWithLifecycle()
    val reminderCalls by vm.reminderCalls.collectAsStateWithLifecycle()
    val helperLoggedIn by vm.helperLoggedIn.collectAsStateWithLifecycle()
    val verifierLoggedIn by vm.verifierLoggedIn.collectAsStateWithLifecycle()
    val callState by vm.callState.collectAsStateWithLifecycle()
    val transportMode by vm.transportMode.collectAsStateWithLifecycle()
    val transportStatusNote by vm.transportStatusNote.collectAsStateWithLifecycle()
    val isMuted by vm.isMuted.collectAsStateWithLifecycle()
    val isAgentSpeaking by vm.isAgentSpeaking.collectAsStateWithLifecycle()
    val isVoiceListening by vm.isVoiceListening.collectAsStateWithLifecycle()
    val isVoiceProcessing by vm.isVoiceProcessing.collectAsStateWithLifecycle()
    val voiceAmplitude by vm.voiceAmplitude.collectAsStateWithLifecycle()
    val callTimerSeconds by vm.callTimerSeconds.collectAsStateWithLifecycle()
    val callCountdownSeconds by vm.callCountdownSeconds.collectAsStateWithLifecycle()
    val claimEmailState by vm.claimEmailState.collectAsStateWithLifecycle()
    val livePolicyShowcase by vm.livePolicyShowcase.collectAsStateWithLifecycle()
    val policyExtractionState by vm.policyExtractionState.collectAsStateWithLifecycle()
    val groundedCheckState by vm.groundedCheckState.collectAsStateWithLifecycle()
    val caseAnalysisState by vm.caseAnalysisState.collectAsStateWithLifecycle()
    val duplicatePolicyLetter by vm.duplicatePolicyLetter.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by vm.isChatStreaming.collectAsStateWithLifecycle()
    val cloudUserEmail by vm.cloudUserEmail.collectAsStateWithLifecycle()
    val cloudSyncBusy by vm.cloudSyncBusy.collectAsStateWithLifecycle()
    val cloudSyncStatus by vm.cloudSyncStatus.collectAsStateWithLifecycle()
    val toastBanner by vm.toastBanner.collectAsStateWithLifecycle()
    val syncError by vm.syncError.collectAsStateWithLifecycle()

    var activeOverlay by remember { mutableStateOf(ActiveOverlay.NONE) }
    var subModuleRoute by remember { mutableStateOf(AppRoute.ABOUT) }
    var selectedCaseId by remember { mutableStateOf<String?>(null) }
    var homePreviewDoc by remember { mutableStateOf<Pair<GeneratedDocumentRecord, File>?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(appContext) {
        vm.bindAppContext(appContext)
        context.findHostActivity()?.let { act ->
            vm.warmUpGmailAuthSilently(act)
        }
    }

    LaunchedEffect(toastBanner, syncError) {
        val msg = toastBanner ?: syncError
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    val unreadSms = smsMessages.count { !it.readFlag }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (!hasChosenLanguage) {
                LanguageSelectionScreen(
                    initialSelected = uiLanguage,
                    onContinue = { chosenLang ->
                        vm.selectInitialLanguageAndContinue(chosenLang)
                    }
                )
            } else {
                when (activeOverlay) {
                    ActiveOverlay.NONE -> HomeScreen(
                        uiLanguage = uiLanguage,
                        userProfile = userProfile,
                        recentDocuments = generatedDocuments,
                        droppedCall = droppedCall,
                        claimEmailState = claimEmailState,
                        onSelectLanguage = vm::setUiLanguage,
                        onOpenProfile = { activeOverlay = ActiveOverlay.PROFILE },
                        onDialHelpline = { activeOverlay = ActiveOverlay.PHONE_CALL },
                        onResumeDroppedCall = {
                            vm.resumePreviousCall()
                            activeOverlay = ActiveOverlay.PHONE_CALL
                        },
                        onCheckInsurerReply = { vm.checkInsurerEmailReplyNow(context) },
                        onOpenClaimPdf = {
                            val file = vm.openGeneratedClaimPacketPdf(context)
                            if (file != null) {
                                val doc = generatedDocuments.firstOrNull { it.filePath == file.absolutePath }
                                    ?: GeneratedDocumentRecord(
                                        id = "claim_email_pdf",
                                        caseId = claimEmailState.caseId,
                                        title = "${claimEmailState.caseNumber} • Claim Packet",
                                        subtitle = claimEmailState.claimCategory,
                                        schemeCode = if (claimEmailState.claimCategory.contains("LIVESTOCK", ignoreCase = true)) "E" else "G",
                                        filePath = file.absolutePath,
                                        helperApproved = true
                                    )
                                homePreviewDoc = doc to file
                            }
                        },
                        onOpenDocument = { doc ->
                            val file = vm.openOrCreateDocumentPdf(context, doc)
                            if (file != null) {
                                homePreviewDoc = doc to file
                            }
                        },
                        onViewAllDocuments = { activeOverlay = ActiveOverlay.DOCUMENTS_VAULT },
                        onOpenChatbot = { activeOverlay = ActiveOverlay.CHATBOT }
                    )

                    ActiveOverlay.PROFILE -> ProfileSheet(
                        uiLanguage = uiLanguage,
                        userProfile = userProfile,
                        cloudUserEmail = cloudUserEmail,
                        cloudSyncBusy = cloudSyncBusy,
                        cloudSyncStatus = cloudSyncStatus,
                        onSelectLanguage = vm::setUiLanguage,
                        onSaveProfile = { updated -> vm.saveUserProfile(updated, context) },
                        onConnectFirebaseCloud = { activity -> vm.connectAndSyncFirebaseCloud(activity) },
                        onDisconnectFirebaseCloud = vm::disconnectFirebaseCloud,
                        onDismiss = { activeOverlay = ActiveOverlay.NONE }
                    )

                    ActiveOverlay.CHATBOT -> ChatbotSheet(
                        uiLanguage = uiLanguage,
                        messages = chatMessages,
                        isStreaming = isChatStreaming,
                        onSelectLanguage = vm::setUiLanguage,
                        onSendMessage = vm::sendChatMessage,
                        onUploadPhoto = { uri, note -> vm.sendChatPhotoMessage(context, uri, note) },
                        onSaveExtractedPolicy = { msgId, draft -> vm.saveExtractedPolicyFromChat(msgId, draft, context) },
                        onDismiss = { activeOverlay = ActiveOverlay.NONE }
                    )

                    ActiveOverlay.PHONE_CALL -> PhoneCallScreen(
                        callState = callState,
                        transportMode = transportMode,
                        transportStatusNote = transportStatusNote,
                        isMuted = isMuted,
                        isAgentSpeaking = isAgentSpeaking,
                        isVoiceListening = isVoiceListening,
                        isVoiceProcessing = isVoiceProcessing,
                        voiceAmplitude = voiceAmplitude,
                        callTimerSeconds = callTimerSeconds,
                        callCountdownSeconds = callCountdownSeconds,
                        claimEmailState = claimEmailState,
                        livePolicyShowcase = livePolicyShowcase,
                        droppedCall = droppedCall,
                        uiLanguage = uiLanguage,
                        autoConnectOnOpen = true,
                        onSelectLanguage = vm::setUiLanguage,
                        onBack = { activeOverlay = ActiveOverlay.NONE },
                        onStartCall = { vm.startHelplineCall() },
                        onResumeDroppedCall = vm::resumePreviousCall,
                        onDiscardDroppedCall = vm::discardDroppedCall,
                        onSendInput = vm::sendCallInput,
                        onDismissPolicyShowcase = vm::clearLivePolicyShowcase,
                        onAuthorizeGmailAndSend = { activity, onConsent ->
                            vm.authorizeGmailAndSendPendingEmail(activity, onConsent)
                        },
                        onGmailConsentResult = { data ->
                            vm.onGmailAuthorizationResult(context, data)
                        },
                        onCheckInsurerReply = { vm.checkInsurerEmailReplyNow(context) },
                        onOpenFallbackEmail = { vm.openFallbackEmailComposer(context) },
                        onOpenClaimPdf = {
                            val file = vm.openGeneratedClaimPacketPdf(context)
                            if (file != null) {
                                val doc = generatedDocuments.firstOrNull { it.filePath == file.absolutePath }
                                    ?: GeneratedDocumentRecord(
                                        id = "claim_email_pdf",
                                        caseId = claimEmailState.caseId,
                                        title = "Claim Packet — ${claimEmailState.caseNumber}",
                                        subtitle = claimEmailState.claimCategory,
                                        schemeCode = if (claimEmailState.claimCategory.contains("LIVESTOCK", ignoreCase = true)) "E" else "G",
                                        filePath = file.absolutePath,
                                        helperApproved = true
                                    )
                                homePreviewDoc = doc to file
                            }
                        },
                        onMicUnavailable = vm::showMicUnavailableNotice,
                        onToggleMute = vm::toggleMute,
                        onHangUp = vm::hangUpCall
                    )

                    ActiveOverlay.DOCUMENTS_VAULT -> DocumentsVaultSheet(
                        uiLanguage = uiLanguage,
                        documents = generatedDocuments,
                        cases = cases,
                        unreadSmsCount = unreadSms,
                        onGeneratePdfForCase = { claimCase -> vm.generateClaimPdf(context, claimCase) },
                        onOpenOrCreateDocPdf = { doc -> vm.openOrCreateDocumentPdf(context, doc) },
                        onOpenModuleRoute = { route, caseId ->
                            if (caseId != null) selectedCaseId = caseId
                            subModuleRoute = route
                            activeOverlay = ActiveOverlay.MODULE_SUBSCREEN
                        },
                        onDismiss = { activeOverlay = ActiveOverlay.NONE }
                    )

                    ActiveOverlay.MODULE_SUBSCREEN -> {
                        BackHandler { activeOverlay = ActiveOverlay.DOCUMENTS_VAULT }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            if (subModuleRoute != AppRoute.CASE_DETAIL) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { activeOverlay = ActiveOverlay.DOCUMENTS_VAULT },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("submodule_back_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Vault")
                                        }
                                        Spacer(Modifier.width(4.dp))
                                        val moduleKey = when (subModuleRoute) {
                                            AppRoute.SMS_INBOX -> "SMS"
                                            AppRoute.FAMILIES -> "FAMILIES"
                                            AppRoute.HELPER_DASHBOARD -> "HELPER"
                                            AppRoute.VERIFIER -> "VERIFIER"
                                            AppRoute.CHECKLISTS -> "CHECKLISTS"
                                            else -> "ABOUT"
                                        }
                                        Text(
                                            text = LocalizedCopy.moduleLabel(moduleKey, uiLanguage),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when (subModuleRoute) {
                                    AppRoute.SMS_INBOX -> DemoSmsInboxScreen(
                                        smsMessages = smsMessages,
                                        reminderCalls = reminderCalls,
                                        simulatedNowEpochMs = simulatedNow,
                                        onMarkRead = vm::markSmsRead,
                                        onSimulateDateOffset = vm::simulateDateOffset
                                    )

                                    AppRoute.HELPER_DASHBOARD -> HelperDashboardScreen(
                                        helperLoggedIn = helperLoggedIn,
                                        cases = cases,
                                        tasks = tasks,
                                        auditLogs = auditLogs,
                                        onLoginHelper = vm::loginHelper,
                                        onLogoutStaff = vm::logoutStaff,
                                        onOpenCase = { id ->
                                            selectedCaseId = id
                                            subModuleRoute = AppRoute.CASE_DETAIL
                                        },
                                        onApproveLostPhoneNumberChange = vm::approveLostPhoneNumberChange,
                                        onCompleteHelperTask = vm::completeHelperTask
                                    )

                                    AppRoute.CASE_DETAIL -> CaseDetailScreen(
                                        cases = cases,
                                        selectedCaseId = selectedCaseId,
                                        helperLoggedIn = helperLoggedIn,
                                        caseAnalysisState = caseAnalysisState,
                                        onSelectCaseId = { selectedCaseId = it },
                                        onBack = { activeOverlay = ActiveOverlay.DOCUMENTS_VAULT },
                                        onToggleDocStatus = vm::toggleDocumentStatus,
                                        onRequestChanges = vm::requestChangesOnCase,
                                        onAssignVerifier = vm::assignVerifierTask,
                                        onApproveForPdf = vm::approveCaseForPdf,
                                        onRecordSubmitConsent = vm::recordSubmissionConsent,
                                        onSubmitWithRef = vm::submitCaseWithRef,
                                        onSimulateInsurer = vm::simulateInsurerOutcome,
                                        onAnalyzeReadiness = vm::analyzeCaseReadiness,
                                        onGeneratePdf = { c -> vm.generateClaimPdf(context, c) }
                                    )

                                    AppRoute.FAMILIES -> FamiliesPoliciesScreen(
                                        families = families,
                                        policies = policies,
                                        extractionState = policyExtractionState,
                                        duplicatePolicyLetter = duplicatePolicyLetter,
                                        onAddFamily = vm::addFamily,
                                        onDeleteFamily = vm::deleteFamily,
                                        onExtractPolicyUri = vm::extractPolicyFromUri,
                                        onClearExtraction = vm::clearPolicyExtraction,
                                        onSaveConfirmedPolicy = vm::saveConfirmedPolicy,
                                        onFetchDigiLockerSimulated = vm::fetchDigiLockerSimulated,
                                        onGenerateDuplicateLetter = vm::generateDuplicatePolicyLetter,
                                        onClearDuplicateLetter = vm::clearDuplicateLetter
                                    )

                                    AppRoute.VERIFIER -> VerifierTaskScreen(
                                        verifierLoggedIn = verifierLoggedIn,
                                        tasks = tasks,
                                        simulatedNowEpochMs = simulatedNow,
                                        onLoginVerifier = vm::loginVerifier,
                                        onLogoutStaff = vm::logoutStaff,
                                        onAcceptVisit = vm::acceptVerifierTask,
                                        onSubmitReport = vm::submitVerifierReport
                                    )

                                    AppRoute.CHECKLISTS -> ChecklistManagerScreen(
                                        checklists = checklists,
                                        groundedCheckState = groundedCheckState,
                                        onVerifyViaGoogleSearch = vm::verifyChecklistWithGoogleSearch,
                                        onClearGroundedCheck = vm::clearGroundedCheck,
                                        onToggleVerified = vm::toggleChecklistVerified,
                                        onSaveChecklist = vm::saveChecklist
                                    )

                                    else -> AboutScreen()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    homePreviewDoc?.let { (doc, file) ->
        val scriptFont = fontFamilyForScript(uiLanguage.code)
        val isPdfFile = doc.mimeType.contains("pdf", ignoreCase = true) || file.extension.equals("pdf", ignoreCase = true)
        AlertDialog(
            onDismissRequest = { homePreviewDoc = null },
            title = {
                Text(
                    text = LocalizedCopy.localizedDocTitle(doc, uiLanguage),
                    fontFamily = scriptFont
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${LocalizedCopy.localizedDocSubtitle(doc, uiLanguage)}\n${LocalizedCopy.pdfFileReadyLabel(uiLanguage, file.name, file.length())}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptFont)
                    )
                    if (doc.extractedSummary.isNotBlank()) {
                        Text(
                            text = doc.extractedSummary,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (doc.helperApproved) {
                            LocalizedCopy.docApprovedStatus(uiLanguage)
                        } else {
                            LocalizedCopy.docDraftWarning(uiLanguage)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                        color = if (doc.helperApproved) ForestSecondary else UrgentCrimson
                    )
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { ClaimPacketPdfGenerator.openDocument(context, file, doc.mimeType) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestSecondary,
                            contentColor = androidx.compose.ui.graphics.Color(0xFF042619)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(LocalizedCopy.openPdfLabel(uiLanguage), fontFamily = scriptFont, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isPdfFile) {
                            OutlinedButton(
                                onClick = { ClaimPacketPdfGenerator.printPdf(context, file) },
                                enabled = doc.helperApproved,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(LocalizedCopy.printLabel(uiLanguage), fontFamily = scriptFont)
                            }
                        }
                        OutlinedButton(
                            onClick = { ClaimPacketPdfGenerator.shareDocument(context, file, doc.mimeType) },
                            enabled = doc.helperApproved,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(LocalizedCopy.shareLabel(uiLanguage), fontFamily = scriptFont)
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { homePreviewDoc = null }) {
                    Text(LocalizedCopy.closeLabel(uiLanguage), fontFamily = scriptFont)
                }
            }
        )
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
