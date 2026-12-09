package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ai.TransportMode
import com.example.data.gmail.ClaimEmailStatus
import com.example.data.gmail.ClaimEmailWorkflowState
import com.example.data.model.AppLanguage
import com.example.data.model.DroppedCallSnapshot
import com.example.data.model.LivePolicyShowcase
import com.example.data.model.PolicyOptionCard
import com.example.data.model.RuralPolicyCatalog
import com.example.data.seed.LocalizedCopy
import com.example.domain.CallSessionUiState
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.MarigoldTertiary
import com.example.ui.theme.UrgentCrimson
import com.example.ui.theme.fontFamilyForScript

@Composable
fun PhoneCallScreen(
    callState: CallSessionUiState,
    transportMode: TransportMode,
    transportStatusNote: String,
    isMuted: Boolean,
    callTimerSeconds: Int,
    callCountdownSeconds: Int? = null,
    claimEmailState: ClaimEmailWorkflowState = ClaimEmailWorkflowState(),
    livePolicyShowcase: LivePolicyShowcase? = null,
    droppedCall: DroppedCallSnapshot? = null,
    uiLanguage: AppLanguage = callState.language,
    autoConnectOnOpen: Boolean = true,
    isAgentSpeaking: Boolean = false,
    isVoiceListening: Boolean = false,
    isVoiceProcessing: Boolean = false,
    voiceAmplitude: Float = 0f,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onBack: (() -> Unit)? = null,
    onStartCall: () -> Unit,
    onResumeDroppedCall: () -> Unit = {},
    onDiscardDroppedCall: () -> Unit = {},
    onSendInput: (String, Boolean) -> Unit,
    onDismissPolicyShowcase: () -> Unit = {},
    onAuthorizeGmailAndSend: (Activity, (PendingIntent) -> Unit) -> Unit = { _, _ -> },
    onGmailConsentResult: (Intent?) -> Unit = {},
    onCheckInsurerReply: () -> Unit = {},
    onOpenFallbackEmail: () -> Unit = {},
    onOpenClaimPdf: () -> Unit = {},
    onMicUnavailable: () -> Unit = {},
    onToggleMute: () -> Unit,
    onHangUp: () -> Unit
) {
    val context = LocalContext.current
    val activeLang = if (callState.callActive || callCountdownSeconds != null) callState.language else uiLanguage
    val scriptFont = fontFamilyForScript(activeLang.code)

    var showKeyboardInput by remember { mutableStateOf(false) }
    var textDraft by remember { mutableStateOf("") }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var autoDialedOnce by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            onMicUnavailable()
        }
        onStartCall()
    }

    val gmailConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        onGmailConsentResult(result.data)
    }

    val startCallWithMicPermission: () -> Unit = {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            onStartCall()
        } else {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    var autoTriggeredGmailCaseId by remember { mutableStateOf("") }

    LaunchedEffect(autoConnectOnOpen) {
        if (autoConnectOnOpen && !autoDialedOnce && !callState.callActive && callCountdownSeconds == null) {
            autoDialedOnce = true
            startCallWithMicPermission()
        }
    }

    // Automatically launch Gmail OAuth once when the voice agent finishes collecting claim details
    // so sending to ashishallu4@gmail.com happens with zero extra hunting for buttons.
    LaunchedEffect(claimEmailState.status, claimEmailState.caseId) {
        if (claimEmailState.status == ClaimEmailStatus.NEEDS_GMAIL_AUTH &&
            claimEmailState.caseId.isNotBlank() &&
            autoTriggeredGmailCaseId != claimEmailState.caseId
        ) {
            autoTriggeredGmailCaseId = claimEmailState.caseId
            context.findActivity()?.let { act ->
                onAuthorizeGmailAndSend(act) { pendingIntent ->
                    gmailConsentLauncher.launch(
                        IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    )
                }
            }
        }
    }

    BackHandler(enabled = onBack != null) {
        onBack?.invoke()
    }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0E1B16),
            Color(0xFF132620),
            Color(0xFF0B1412)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ==================== TOP BAR ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .testTag("phone_call_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    }
                    Column {
                        Text(
                            text = LocalizedCopy.callTopTitle(activeLang),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = scriptFont),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (callState.callActive && callCountdownSeconds == null) {
                                formatCallDuration(callTimerSeconds)
                            } else {
                                activeLang.nativeName
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = scriptFont),
                            color = Color(0xFF9DE6C5)
                        )
                    }
                }

                // Language selector pill
                Box {
                    Surface(
                        onClick = { showLanguageMenu = true },
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.testTag("call_language_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = "Language",
                                tint = Color(0xFFFFD08A),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = activeLang.nativeName,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = scriptFont),
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showLanguageMenu,
                        onDismissRequest = { showLanguageMenu = false }
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val itemFont = fontFamilyForScript(lang.code)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${lang.nativeName} (${lang.displayName})",
                                        fontFamily = itemFont,
                                        fontWeight = if (lang == activeLang) FontWeight.Bold else FontWeight.Normal,
                                        color = if (lang == activeLang) ForestSecondary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    showLanguageMenu = false
                                    onSelectLanguage(lang)
                                },
                                modifier = Modifier.testTag("call_lang_option_${lang.code.lowercase()}")
                            )
                        }
                    }
                }
            }

            // ==================== 3-SECOND PRE-CONNECT COUNTDOWN ====================
            if (callCountdownSeconds != null) {
                PreConnectCountdownView(
                    secondsRemaining = callCountdownSeconds,
                    language = activeLang,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("call_countdown_overlay")
                )
            } else {
                // ==================== DROPPED CALL BANNER (ONLY IF NOT ACTIVE) ====================
                if (!callState.callActive && droppedCall != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFFF4E5).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(0xFFFFB74D).copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("resume_call_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = LocalizedCopy.previousCallDroppedTitle(
                                    activeLang,
                                    droppedCall.language.nativeName,
                                    droppedCall.stepLabel
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(
                                    onClick = onDiscardDroppedCall,
                                    modifier = Modifier.testTag("discard_dropped_call_button")
                                ) {
                                    Text(
                                        text = LocalizedCopy.discardLabel(activeLang),
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontFamily = scriptFont
                                    )
                                }
                                Button(
                                    onClick = onResumeDroppedCall,
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestSecondary),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("resume_dropped_call_button")
                                ) {
                                    Text(
                                        text = LocalizedCopy.resumeDroppedCallLabel(activeLang),
                                        fontFamily = scriptFont
                                    )
                                }
                            }
                        }
                    }
                }

                // ==================== LIVE BIDIRECTIONAL VOICE ORB HEADER ====================
                VoicePresenceOrbHeader(
                    callActive = callState.callActive,
                    isMuted = isMuted,
                    isAgentSpeaking = isAgentSpeaking,
                    isVoiceListening = isVoiceListening,
                    isVoiceProcessing = isVoiceProcessing,
                    voiceAmplitude = voiceAmplitude,
                    transportMode = transportMode,
                    transportStatusNote = transportStatusNote,
                    language = activeLang,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                )

                // ==================== CLAIM EMAIL & COVERAGE STATUS CARD ====================
                AnimatedVisibility(
                    visible = claimEmailState.status != ClaimEmailStatus.IDLE,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    ClaimEmailWorkflowCard(
                        state = claimEmailState,
                        language = activeLang,
                        onAuthorizeAndSend = {
                            context.findActivity()?.let { act ->
                                onAuthorizeGmailAndSend(act) { pendingIntent ->
                                    gmailConsentLauncher.launch(
                                        IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                                    )
                                }
                            }
                        },
                        onCheckReply = onCheckInsurerReply,
                        onOpenFallbackEmail = onOpenFallbackEmail,
                        onOpenPdf = onOpenClaimPdf,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                }

                // ==================== LIVE REAL-TIME POLICY OPTIONS SHOWCASE ====================
                AnimatedVisibility(
                    visible = livePolicyShowcase != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    livePolicyShowcase?.let { showcase ->
                        LivePolicyShowcasePanel(
                            showcase = showcase,
                            language = activeLang,
                            onDismiss = onDismissPolicyShowcase,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        )
                    }
                }

                // ==================== CLEAN LIVE CALL TRANSCRIPT ONLY ====================
                LiveTranscriptOnlyCard(
                    transcript = callState.transcript,
                    language = activeLang,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )

                // ==================== OPTIONAL COLLAPSIBLE KEYBOARD INPUT ====================
                AnimatedVisibility(
                    visible = showKeyboardInput && callState.callActive,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = textDraft,
                            onValueChange = { textDraft = it },
                            placeholder = {
                                Text(
                                    text = LocalizedCopy.typeInsteadHint(activeLang),
                                    fontFamily = scriptFont,
                                    color = Color.White.copy(alpha = 0.55f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF5EEAD4),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                focusedContainerColor = Color.White.copy(alpha = 0.08f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.06f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("call_text_input")
                        )
                        IconButton(
                            onClick = {
                                val msg = textDraft.trim()
                                if (msg.isNotBlank()) {
                                    textDraft = ""
                                    onSendInput(msg, false)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ForestSecondary)
                                .testTag("call_send_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // ==================== PROPERLY ALIGNED MODERN BOTTOM CALL DOCK ====================
            Spacer(Modifier.height(10.dp))
            ModernCallControlDock(
                callActive = callState.callActive || callCountdownSeconds != null,
                isMuted = isMuted,
                keyboardVisible = showKeyboardInput,
                language = activeLang,
                onToggleMute = onToggleMute,
                onPrimaryCallToggle = {
                    if (callState.callActive || callCountdownSeconds != null) {
                        onHangUp()
                    } else {
                        startCallWithMicPermission()
                    }
                },
                onToggleKeyboard = { showKeyboardInput = !showKeyboardInput },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun PreConnectCountdownView(
    secondsRemaining: Int,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val scriptFont = fontFamilyForScript(language.code)
    val infiniteTransition = rememberInfiniteTransition(label = "countdown_pulse")
    val ringScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    Column(
        modifier = modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(188.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(176.dp)
                    .scale(ringScale)
                    .clip(CircleShape)
                    .background(Color(0xFF2DD4BF).copy(alpha = 0.14f))
                    .border(1.5.dp, Color(0xFF5EEAD4).copy(alpha = 0.35f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(134.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF1F7A5C), Color(0xFF0F4C3A))
                        )
                    )
                    .border(2.dp, Color(0xFF99F6E4).copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = secondsRemaining.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 58.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color.White,
                    modifier = Modifier.testTag("call_countdown_number")
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = LocalizedCopy.startingConversationLabel(language),
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = scriptFont),
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = LocalizedCopy.preparingVoiceAgentLabel(language),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptFont),
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        LinearProgressIndicator(
            color = Color(0xFF5EEAD4),
            trackColor = Color.White.copy(alpha = 0.14f),
            modifier = Modifier
                .width(180.dp)
                .clip(RoundedCornerShape(999.dp))
        )
    }
}

@Composable
private fun VoicePresenceOrbHeader(
    callActive: Boolean,
    isMuted: Boolean,
    isAgentSpeaking: Boolean,
    isVoiceListening: Boolean,
    isVoiceProcessing: Boolean,
    voiceAmplitude: Float,
    transportMode: TransportMode,
    transportStatusNote: String,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val scriptFont = fontFamilyForScript(language.code)
    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb")
    val idleBreath by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_breath"
    )
    val animatedAmp by animateFloatAsState(
        targetValue = voiceAmplitude.coerceIn(0f, 1f),
        animationSpec = tween(120),
        label = "amp_smooth"
    )

    val orbColor = when {
        !callActive -> Color(0xFF64748B)
        isMuted -> Color(0xFFE57373)
        isAgentSpeaking -> MarigoldTertiary
        isVoiceProcessing -> Color(0xFF38BDF8)
        else -> Color(0xFF10B981)
    }

    val statusText = when {
        !callActive -> LocalizedCopy.callConnectedStatus(language, active = false)
        isMuted -> LocalizedCopy.muteButtonLabel(language, muted = true)
        isAgentSpeaking -> LocalizedCopy.agentSpeakingLabel(language)
        isVoiceProcessing -> LocalizedCopy.processingVoiceLabel(language)
        isVoiceListening || transportMode == TransportMode.LIVE_VOICE_AUDIO ->
            LocalizedCopy.handsFreeListeningLabel(language)
        else -> LocalizedCopy.handsFreeListeningLabel(language)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, orbColor.copy(alpha = 0.32f)),
        modifier = modifier.testTag("voice_orb_header")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(66.dp)
            ) {
                val outerScale = if (callActive && !isMuted) {
                    (idleBreath + animatedAmp * 0.25f).coerceAtMost(1.28f)
                } else 1f
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .scale(outerScale)
                        .clip(CircleShape)
                        .background(orbColor.copy(alpha = 0.22f))
                )
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(orbColor, orbColor.copy(alpha = 0.72f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isVoiceProcessing) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = when {
                                isMuted -> Icons.Filled.MicOff
                                isAgentSpeaking -> Icons.Filled.GraphicEq
                                else -> Icons.Filled.Mic
                            },
                            contentDescription = statusText,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = scriptFont),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val subLine = when {
                    transportMode == TransportMode.LIVE_VOICE_AUDIO ->
                        "Live Voice • ${language.nativeName}"
                    transportStatusNote.isNotBlank() ->
                        transportStatusNote
                    else ->
                        language.nativeName
                }
                Text(
                    text = subLine,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = scriptFont),
                    color = Color(0xFFA7F3D0).copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LivePolicyShowcasePanel(
    showcase: LivePolicyShowcase,
    language: AppLanguage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scriptFont = fontFamilyForScript(language.code)
    var expanded by remember(showcase.queryTopic) { mutableStateOf(true) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF102C24)),
        border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.45f)),
        modifier = modifier.testTag("live_policy_showcase_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF6EE7B7),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = showcase.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = scriptFont),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (showcase.isLiveWebFetched) Color(0xFF10B981).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = RuralPolicyCatalog.statusBadgeLabel(language, showcase.isLoading, showcase.isLiveWebFetched),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = scriptFont,
                                fontSize = 10.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFA7F3D0),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close policy cards",
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (showcase.isLoading) {
                LinearProgressIndicator(
                    color = Color(0xFF5EEAD4),
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            if (showcase.bestRecommendation.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF065F46).copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color(0xFFFCD34D),
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(15.dp)
                        )
                        Text(
                            text = showcase.bestRecommendation,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = scriptFont,
                                lineHeight = 17.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFECFDF5),
                            maxLines = if (expanded) 3 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (expanded && showcase.options.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(showcase.options) { opt ->
                        PolicyOptionMiniCard(
                            option = opt,
                            scriptFont = scriptFont
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicyOptionMiniCard(
    option: PolicyOptionCard,
    scriptFont: androidx.compose.ui.text.font.FontFamily
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (option.isBestPick) Color(0xFF143D32) else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(
            width = 1.dp,
            color = if (option.isBestPick) Color(0xFF34D399).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)
        ),
        modifier = Modifier.width(268.dp)
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (option.isBestPick) Color(0xFFF59E0B).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = option.badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = scriptFont,
                            fontSize = 10.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (option.isBestPick) Color(0xFFFDE68A) else Color(0xFFBAE6FD),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = option.name,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = scriptFont),
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = option.costAndCover,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = scriptFont,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                color = Color(0xFFA7F3D0),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = option.benefits,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = scriptFont,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "→ ${option.howToApply}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = scriptFont,
                    lineHeight = 15.sp
                ),
                color = Color(0xFFBAE6FD),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ClaimEmailWorkflowCard(
    state: ClaimEmailWorkflowState,
    language: AppLanguage,
    onAuthorizeAndSend: () -> Unit,
    onCheckReply: () -> Unit,
    onOpenFallbackEmail: () -> Unit,
    onOpenPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scriptFont = fontFamilyForScript(language.code)
    val isVerified = state.status == ClaimEmailStatus.REPLY_PROCESSED && state.coverageAnalysis != null

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isVerified) Color(0xFF0E3A2F) else Color(0xFF1A2B36)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isVerified) Color(0xFF34D399).copy(alpha = 0.55f) else Color(0xFF7DD3FC).copy(alpha = 0.35f)
        ),
        modifier = modifier.testTag("claim_email_workflow_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isVerified) Icons.Filled.MarkEmailRead else Icons.Filled.MailOutline,
                    contentDescription = null,
                    tint = if (isVerified) Color(0xFF6EE7B7) else Color(0xFF7DD3FC),
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isVerified) {
                            LocalizedCopy.coverageVerifiedTitle(language)
                        } else {
                            LocalizedCopy.claimEmailCardTitle(language)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = scriptFont),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "${state.caseNumber} • ${state.senderEmail} → ${state.recipientEmail}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when (state.status) {
                ClaimEmailStatus.NEEDS_GMAIL_AUTH, ClaimEmailStatus.ERROR -> {
                    if (!state.errorMessage.isNullOrBlank()) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFCA5A5)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onAuthorizeAndSend,
                            colors = ButtonDefaults.buttonColors(containerColor = ForestSecondary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("authorize_gmail_claim_button")
                        ) {
                            Text(
                                text = LocalizedCopy.authorizeAndSendEmailLabel(language),
                                fontFamily = scriptFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenFallbackEmail,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier.testTag("fallback_email_composer_button")
                        ) {
                            Text(
                                text = "Mail App",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                ClaimEmailStatus.SENDING, ClaimEmailStatus.CHECKING_REPLY -> {
                    LinearProgressIndicator(
                        color = Color(0xFF5EEAD4),
                        trackColor = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                    )
                }

                ClaimEmailStatus.WAITING_FOR_REPLY -> {
                    Text(
                        text = LocalizedCopy.waitingForReplyLabel(language),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                        color = Color(0xFFBAE6FD)
                    )
                    OutlinedButton(
                        onClick = onCheckReply,
                        border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("check_insurer_reply_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = Color(0xFF7DD3FC),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = LocalizedCopy.checkInsurerReplyLabel(language),
                            color = Color.White,
                            fontFamily = scriptFont
                        )
                    }
                }

                ClaimEmailStatus.REPLY_PROCESSED -> {
                    val ca = state.coverageAnalysis
                    if (ca != null) {
                        // Prominent Eligible Claim Amount You Can Avail banner
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF065F46).copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = LocalizedCopy.eligibleClaimBannerTitle(language),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = scriptFont),
                                        color = Color(0xFFA7F3D0)
                                    )
                                    Text(
                                        text = ca.eligibleClaimAmount.ifBlank { ca.remainingCoverage },
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = scriptFont),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFF10B981).copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = LocalizedCopy.savedInRecentDocsBadge(language),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = scriptFont,
                                            fontSize = 10.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFD1FAE5),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CoverageMetricTile(
                                label = LocalizedCopy.totalCoverageLabel(language),
                                value = ca.totalCoverage,
                                accent = Color(0xFF93C5FD),
                                scriptFont = scriptFont,
                                modifier = Modifier.weight(1f)
                            )
                            CoverageMetricTile(
                                label = LocalizedCopy.usedCoverageLabel(language),
                                value = ca.usedCoverage,
                                accent = Color(0xFFFCD34D),
                                scriptFont = scriptFont,
                                modifier = Modifier.weight(1f)
                            )
                            CoverageMetricTile(
                                label = LocalizedCopy.availableCoverageLabel(language),
                                value = ca.remainingCoverage,
                                accent = Color(0xFF6EE7B7),
                                scriptFont = scriptFont,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF6EE7B7),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = ca.procedureOrClaimEligibility,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                        Button(
                            onClick = onOpenPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_claim_packet_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = LocalizedCopy.openClaimPacketLabel(language),
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                ClaimEmailStatus.IDLE -> Unit
            }
        }
    }
}

@Composable
private fun CoverageMetricTile(
    label: String,
    value: String,
    accent: Color,
    scriptFont: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = scriptFont),
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = scriptFont),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LiveTranscriptOnlyCard(
    transcript: List<String>,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val scriptFont = fontFamilyForScript(language.code)
    val listState = rememberLazyListState()

    LaunchedEffect(transcript.size, transcript.lastOrNull()) {
        if (transcript.isNotEmpty()) {
            listState.animateScrollToItem(transcript.lastIndex)
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier.testTag("live_transcript_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = LocalizedCopy.liveTranscriptTitle(language),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = scriptFont),
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFD1FAE5)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF34D399))
                )
            }

            if (transcript.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = LocalizedCopy.handsFreeListeningLabel(language),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptFont),
                        color = Color.White.copy(alpha = 0.58f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 6.dp)
                ) {
                    items(transcript) { line ->
                        val isCaller = line.startsWith("Caller:")
                        val cleanBody = line
                            .removePrefix("Caller:")
                            .removePrefix("Bima Saathi:")
                            .trim()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isCaller) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (isCaller) 18.dp else 4.dp,
                                    bottomEnd = if (isCaller) 4.dp else 18.dp
                                ),
                                color = if (isCaller) {
                                    Color(0xFF1F7A5C)
                                } else {
                                    Color.White.copy(alpha = 0.12f)
                                },
                                modifier = Modifier.widthIn(max = 310.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (isCaller) {
                                            when (language) {
                                                AppLanguage.HI -> "कॉलर"
                                                AppLanguage.TE -> "కాలర్"
                                                AppLanguage.TA -> "அழைப்பாளர்"
                                                AppLanguage.KN -> "ಕರೆ ಮಾಡಿದವರು"
                                                AppLanguage.MR -> "कॉलर"
                                                AppLanguage.EN -> "You"
                                            }
                                        } else {
                                            "Bima Saathi"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = scriptFont),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCaller) Color(0xFFA7F3D0) else Color(0xFFFFD08A)
                                    )
                                    Text(
                                        text = cleanBody,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = scriptFont,
                                            lineHeight = 21.sp
                                        ),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernCallControlDock(
    callActive: Boolean,
    isMuted: Boolean,
    keyboardVisible: Boolean,
    language: AppLanguage,
    onToggleMute: () -> Unit,
    onPrimaryCallToggle: () -> Unit,
    onToggleKeyboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scriptFont = fontFamilyForScript(language.code)
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = Color.White.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Mute / Unmute
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onToggleMute,
                    enabled = callActive,
                    shape = CircleShape,
                    color = if (isMuted) Color(0xFFEF4444).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (isMuted) Color(0xFFF87171) else Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("call_mute_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = LocalizedCopy.muteButtonLabel(language, isMuted),
                            tint = if (isMuted) Color(0xFFFCA5A5) else Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Text(
                    text = LocalizedCopy.muteButtonLabel(language, isMuted),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = scriptFont),
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }

            // Center: Prominent End Call or Start Call
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onPrimaryCallToggle,
                    shape = CircleShape,
                    color = if (callActive) UrgentCrimson else ForestSecondary,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(68.dp)
                        .testTag(if (callActive) "hang_up_call_button" else "dial_start_call_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (callActive) Icons.Filled.CallEnd else Icons.Filled.Call,
                            contentDescription = if (callActive) LocalizedCopy.hangUpButtonLabel(language) else LocalizedCopy.dialHelplineLabel(language),
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = if (callActive) LocalizedCopy.hangUpButtonLabel(language) else LocalizedCopy.dialHelplineLabel(language),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = scriptFont),
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }

            // Right: Optional Type / Keyboard toggle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onToggleKeyboard,
                    enabled = callActive,
                    shape = CircleShape,
                    color = if (keyboardVisible) Color(0xFF14B8A6).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (keyboardVisible) Color(0xFF5EEAD4) else Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("call_keyboard_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Keyboard,
                            contentDescription = LocalizedCopy.keyboardToggleLabel(language),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Text(
                    text = LocalizedCopy.keyboardToggleLabel(language),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = scriptFont),
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
    }
}

private fun formatCallDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%02d:%02d".format(m, s)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
