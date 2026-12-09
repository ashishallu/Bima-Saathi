package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.SignalCellularConnectedNoInternet0Bar
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.core.content.ContextCompat
import com.example.ai.TransportMode
import com.example.data.model.AppLanguage
import com.example.data.model.DroppedCallSnapshot
import com.example.data.seed.LocalizedCopy
import com.example.domain.CallSessionUiState
import com.example.domain.CallStep
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.UrgentCrimson
import com.example.ui.theme.UrgentCrimsonContainer
import com.example.ui.theme.fontFamilyForScript
import java.util.Locale

@Composable
fun PhoneCallScreen(
    callState: CallSessionUiState,
    transportMode: TransportMode,
    transportStatusNote: String,
    isMuted: Boolean,
    callTimerSeconds: Int,
    callingFromAnotherPhone: Boolean,
    callerPhoneInput: String,
    droppedCall: DroppedCallSnapshot?,
    uiLanguage: AppLanguage = callState.language,
    autoConnectOnOpen: Boolean = false,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onBack: (() -> Unit)? = null,
    onToggleCallingFromAnotherPhone: (Boolean) -> Unit,
    onCallerPhoneChanged: (String) -> Unit,
    onStartCall: () -> Unit,
    onResumeDroppedCall: () -> Unit,
    onDiscardDroppedCall: () -> Unit,
    onSimulateDropCall: () -> Unit,
    onSendInput: (String, Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onHangUp: () -> Unit
) {
    val context = LocalContext.current
    var textInput by remember { mutableStateOf("") }
    var keypadBuffer by remember { mutableStateOf("") }
    var langMenuExpanded by remember { mutableStateOf(false) }

    val activeLang = if (callState.callActive) callState.language else uiLanguage
    val scriptFont = fontFamilyForScript(activeLang.code)

    if (onBack != null) {
        androidx.activity.compose.BackHandler { onBack() }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        onStartCall()
    }

    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onSendInput(spoken, false)
            }
        }
    }

    val launchVoicePrompt = {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLang.localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, activeLang.localeTag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "${LocalizedCopy.tapToSpeakLabel(activeLang)} (${activeLang.nativeName})")
            }
            speechRecognizerLauncher.launch(intent)
        } catch (_: Exception) {
        }
    }

    val triggerCallWithPermissionCheck = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) onStartCall() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(autoConnectOnOpen, uiLanguage) {
        if (autoConnectOnOpen) {
            if (!callState.callActive && droppedCall == null) {
                triggerCallWithPermissionCheck()
            } else if (callState.callActive && callState.language != uiLanguage) {
                onSelectLanguage(uiLanguage)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (onBack != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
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
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("phone_call_back_button")
                    ) {
                        Icon(
                            androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home"
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${LocalizedCopy.callTopTitle(activeLang)} (${activeLang.nativeName})",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = scriptFont,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        OutlinedButton(
                            onClick = { langMenuExpanded = true },
                            shape = CircleShape,
                            modifier = Modifier.testTag("call_language_pill")
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = "Switch Call Language", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(activeLang.code, fontWeight = FontWeight.Bold)
                            Icon(Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(
                            expanded = langMenuExpanded,
                            onDismissRequest = { langMenuExpanded = false }
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${lang.nativeName} (${lang.displayName})",
                                            fontFamily = fontFamilyForScript(lang.code),
                                            fontWeight = if (lang == activeLang) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        langMenuExpanded = false
                                        onSelectLanguage(lang)
                                    },
                                    modifier = Modifier.testTag("call_lang_option_${lang.code.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp)
        ) {
        val isWide = maxWidth >= 760.dp
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    PhoneControlsPane(
                        callState = callState,
                        activeLang = activeLang,
                        transportMode = transportMode,
                        transportStatusNote = transportStatusNote,
                        isMuted = isMuted,
                        callTimerSeconds = callTimerSeconds,
                        callingFromAnotherPhone = callingFromAnotherPhone,
                        callerPhoneInput = callerPhoneInput,
                        droppedCall = droppedCall,
                        keypadBuffer = keypadBuffer,
                        onKeypadBufferChanged = { keypadBuffer = it },
                        onToggleCallingFromAnotherPhone = onToggleCallingFromAnotherPhone,
                        onCallerPhoneChanged = onCallerPhoneChanged,
                        onStartCall = triggerCallWithPermissionCheck,
                        onResumeDroppedCall = onResumeDroppedCall,
                        onDiscardDroppedCall = onDiscardDroppedCall,
                        onSimulateDropCall = onSimulateDropCall,
                        onSendInput = onSendInput,
                        onToggleMute = onToggleMute,
                        onHangUp = onHangUp
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    TranscriptAndFallbackPane(
                        callState = callState,
                        activeLang = activeLang,
                        textInput = textInput,
                        onTextInputChanged = { textInput = it },
                        onTapToSpeak = launchVoicePrompt,
                        onSendText = {
                            if (textInput.isNotBlank()) {
                                onSendInput(textInput, false)
                                textInput = ""
                            }
                        },
                        onQuickSend = { onSendInput(it, false) }
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PhoneControlsPane(
                    callState = callState,
                    activeLang = activeLang,
                    transportMode = transportMode,
                    transportStatusNote = transportStatusNote,
                    isMuted = isMuted,
                    callTimerSeconds = callTimerSeconds,
                    callingFromAnotherPhone = callingFromAnotherPhone,
                    callerPhoneInput = callerPhoneInput,
                    droppedCall = droppedCall,
                    keypadBuffer = keypadBuffer,
                    onKeypadBufferChanged = { keypadBuffer = it },
                    onToggleCallingFromAnotherPhone = onToggleCallingFromAnotherPhone,
                    onCallerPhoneChanged = onCallerPhoneChanged,
                    onStartCall = triggerCallWithPermissionCheck,
                    onResumeDroppedCall = onResumeDroppedCall,
                    onDiscardDroppedCall = onDiscardDroppedCall,
                    onSimulateDropCall = onSimulateDropCall,
                    onSendInput = onSendInput,
                    onToggleMute = onToggleMute,
                    onHangUp = onHangUp
                )
                Box(modifier = Modifier.height(340.dp)) {
                    TranscriptAndFallbackPane(
                        callState = callState,
                        activeLang = activeLang,
                        textInput = textInput,
                        onTextInputChanged = { textInput = it },
                        onTapToSpeak = launchVoicePrompt,
                        onSendText = {
                            if (textInput.isNotBlank()) {
                                onSendInput(textInput, false)
                                textInput = ""
                            }
                        },
                        onQuickSend = { onSendInput(it, false) }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun PhoneControlsPane(
    callState: CallSessionUiState,
    activeLang: AppLanguage,
    transportMode: TransportMode,
    transportStatusNote: String,
    isMuted: Boolean,
    callTimerSeconds: Int,
    callingFromAnotherPhone: Boolean,
    callerPhoneInput: String,
    droppedCall: DroppedCallSnapshot?,
    keypadBuffer: String,
    onKeypadBufferChanged: (String) -> Unit,
    onToggleCallingFromAnotherPhone: (Boolean) -> Unit,
    onCallerPhoneChanged: (String) -> Unit,
    onStartCall: () -> Unit,
    onResumeDroppedCall: () -> Unit,
    onDiscardDroppedCall: () -> Unit,
    onSimulateDropCall: () -> Unit,
    onSendInput: (String, Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onHangUp: () -> Unit
) {
    val scriptFont = fontFamilyForScript(activeLang.code)
    // Explicit Demo Banner required by prompt
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = LocalizedCopy.demoCallBanner(activeLang),
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = scriptFont),
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(10.dp)
        )
    }

    Spacer(Modifier.height(8.dp))

    // Dropped Call Recovery Banner
    if (droppedCall != null && !callState.callActive) {
        Card(
            colors = CardDefaults.cardColors(containerColor = UrgentCrimsonContainer),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("resume_dropped_call_card")
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    LocalizedCopy.previousCallDroppedTitle(
                        activeLang,
                        droppedCall.language.nativeName,
                        droppedCall.stepLabel
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = scriptFont),
                    color = UrgentCrimson
                )
                Text(
                    LocalizedCopy.previousCallDroppedDesc(activeLang),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptFont)
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onResumeDroppedCall,
                        modifier = Modifier.testTag("resume_call_button")
                    ) {
                        Icon(Icons.Filled.PhoneCallback, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(LocalizedCopy.resumeDroppedCallLabel(activeLang), fontFamily = scriptFont)
                    }
                    TextButton(onClick = onDiscardDroppedCall) {
                        Text(LocalizedCopy.discardLabel(activeLang), fontFamily = scriptFont)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    // Main Phone Card
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = LocalizedCopy.callConnectedStatus(activeLang, callState.callActive),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = scriptFont),
                        color = if (callState.callActive) ForestSecondary else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Step: ${callState.step.name} • ${activeLang.nativeName} (${activeLang.code})",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = scriptFont)
                    )
                }
                val mins = callTimerSeconds / 60
                val secs = callTimerSeconds % 60
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", mins, secs),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (transportStatusNote.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${transportMode.name}: $transportStatusNote",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Spacer(Modifier.height(10.dp))

            // Calling from another phone toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    LocalizedCopy.callingAnotherPhoneLabel(activeLang),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptFont)
                )
                Switch(
                    checked = callingFromAnotherPhone,
                    onCheckedChange = onToggleCallingFromAnotherPhone,
                    modifier = Modifier.testTag("calling_another_phone_switch")
                )
            }
            if (callingFromAnotherPhone) {
                OutlinedTextField(
                    value = callerPhoneInput,
                    onValueChange = onCallerPhoneChanged,
                    label = { Text(LocalizedCopy.callerBorrowedPhoneLabel(activeLang), fontFamily = scriptFont) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
                Text(
                    LocalizedCopy.otpRegisteredOnlyWarning(activeLang),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = scriptFont),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Primary Dial / Mute / Drop / Hangup Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!callState.callActive) {
                    Button(
                        onClick = onStartCall,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestSecondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("dial_start_call_button")
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            LocalizedCopy.dialHelplineLabel(activeLang),
                            fontFamily = scriptFont,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("call_mute_button")
                    ) {
                        Icon(
                            if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = if (isMuted) "Unmute" else "Mute"
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(LocalizedCopy.muteButtonLabel(activeLang, isMuted), fontFamily = scriptFont)
                    }
                    OutlinedButton(
                        onClick = onSimulateDropCall,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("simulate_drop_call_button")
                    ) {
                        Icon(Icons.Filled.SignalCellularConnectedNoInternet0Bar, contentDescription = "Simulate dropped call")
                        Spacer(Modifier.width(4.dp))
                        Text(LocalizedCopy.dropButtonLabel(activeLang), fontFamily = scriptFont)
                    }
                    Button(
                        onClick = onHangUp,
                        colors = ButtonDefaults.buttonColors(containerColor = UrgentCrimson),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hang_up_call_button")
                    ) {
                        Icon(Icons.Filled.CallEnd, contentDescription = "Hang up call")
                        Spacer(Modifier.width(4.dp))
                        Text(LocalizedCopy.hangUpButtonLabel(activeLang), fontFamily = scriptFont)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Keypad Buffer & DTMF Keypad
            val needsMultiDigit = callState.step == CallStep.AUTH_MOBILE_ENTRY || callState.step == CallStep.AUTH_OTP_ENTRY
            if (callState.callActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f)
                    ) {
                        val displayBuffer = if (callState.step == CallStep.AUTH_OTP_ENTRY && keypadBuffer.isNotEmpty()) {
                            "•".repeat(keypadBuffer.length) + " (${keypadBuffer.length}/6)"
                        } else if (keypadBuffer.isEmpty()) {
                            if (needsMultiDigit) LocalizedCopy.keypadTapSendHint(activeLang)
                            else LocalizedCopy.keypadQuickTapHint(activeLang)
                        } else keypadBuffer
                        Text(
                            text = displayBuffer,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = scriptFont),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    if (keypadBuffer.isNotEmpty()) {
                        IconButton(onClick = { onKeypadBufferChanged(keypadBuffer.dropLast(1)) }) {
                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete digit")
                        }
                        Button(
                            onClick = {
                                onSendInput(keypadBuffer, true)
                                onKeypadBufferChanged("")
                            },
                            modifier = Modifier.testTag("keypad_send_button")
                        ) {
                            Text(LocalizedCopy.sendLabel(activeLang), fontFamily = scriptFont)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                val keys = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("*", "0", "#")
                )
                keys.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { digit ->
                            OutlinedButton(
                                onClick = {
                                    if (!needsMultiDigit && digit in listOf("1", "2", "3", "0", "*")) {
                                        onSendInput(digit, true)
                                    } else {
                                        onKeypadBufferChanged(keypadBuffer + digit)
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("keypad_key_$digit")
                            ) {
                                Text(digit, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TranscriptAndFallbackPane(
    callState: CallSessionUiState,
    activeLang: AppLanguage,
    textInput: String,
    onTextInputChanged: (String) -> Unit,
    onTapToSpeak: () -> Unit,
    onSendText: () -> Unit,
    onQuickSend: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val scriptFont = fontFamilyForScript(activeLang.code)

    LaunchedEffect(callState.transcript.size) {
        if (callState.transcript.isNotEmpty()) {
            listState.animateScrollToItem(callState.transcript.lastIndex)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.padding(12.dp).fillMaxSize()) {
            Text(
                LocalizedCopy.liveTranscriptTitle(activeLang),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = scriptFont)
            )
            Spacer(Modifier.height(6.dp))

            // Quick Helpline Voice/Action Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("repeat", "slower", "go back", "0").forEach { cmd ->
                    AssistChip(
                        onClick = { onQuickSend(cmd) },
                        label = { Text(LocalizedCopy.quickCommandLabel(cmd, activeLang), fontFamily = scriptFont) },
                        enabled = callState.callActive,
                        modifier = Modifier.testTag("quick_cmd_${cmd.replace(" ", "_")}")
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.small)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (callState.transcript.isEmpty()) {
                    item {
                        Text(
                            LocalizedCopy.demoCallBanner(activeLang),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptFont)
                        )
                    }
                }
                items(callState.transcript) { line ->
                    val isBot = line.startsWith("Bima Saathi:")
                    Surface(
                        color = if (isBot) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptFont),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onTapToSpeak,
                    enabled = callState.callActive,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("call_speak_voice_button")
                ) {
                    Icon(
                        Icons.Filled.Mic,
                        contentDescription = LocalizedCopy.tapToSpeakLabel(activeLang),
                        tint = if (callState.callActive) ForestSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = textInput,
                    onValueChange = onTextInputChanged,
                    label = { Text(LocalizedCopy.typeReplyHint(activeLang), fontFamily = scriptFont) },
                    singleLine = true,
                    enabled = callState.callActive,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("call_text_input")
                )
                IconButton(
                    onClick = onSendText,
                    enabled = callState.callActive && textInput.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("call_send_text_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send typed reply")
                }
            }
        }
    }
}
