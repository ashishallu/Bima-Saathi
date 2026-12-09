package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessageItem
import com.example.data.model.ExtractedPolicyDraft
import com.example.data.seed.LocalizedCopy
import com.example.ui.components.GlassAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.fontFamilyForScript

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatbotSheet(
    uiLanguage: AppLanguage,
    messages: List<ChatMessageItem>,
    isStreaming: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSendMessage: (String) -> Unit,
    onUploadPhoto: (Uri, String) -> Unit = { _, _ -> },
    onSaveExtractedPolicy: (String, ExtractedPolicyDraft) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val scriptFont = fontFamilyForScript(uiLanguage.code)
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var langMenuExpanded by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadPhoto(uri, inputText)
            inputText = ""
        }
    }

    val visibleMessages = remember(messages, uiLanguage) {
        messages.ifEmpty {
            listOf(
                ChatMessageItem(
                    id = "welcome_preview",
                    isUser = false,
                    text = LocalizedCopy.chatbotWelcome(uiLanguage)
                )
            )
        }
    }

    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    GlassAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chatbot_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Chatbot")
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(RoyalBluePrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.SmartToy, contentDescription = null, tint = RoyalBluePrimary)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = LocalizedCopy.chatbotTitle(uiLanguage),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = LocalizedCopy.chatbotSubtitle(uiLanguage),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = scriptFont),
                            color = ForestSecondary
                        )
                    }
                    Box {
                        OutlinedButton(
                            onClick = { langMenuExpanded = true },
                            shape = CircleShape,
                            modifier = Modifier.testTag("chatbot_language_pill")
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = "Language", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(uiLanguage.code, fontWeight = FontWeight.Bold)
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
                                            fontWeight = if (lang == uiLanguage) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        langMenuExpanded = false
                                        onSelectLanguage(lang)
                                    },
                                    modifier = Modifier.testTag("chatbot_lang_option_${lang.code.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Quick Topic Suggestions & Paper Upload Action
            FlowRow(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistChip(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isStreaming,
                    leadingIcon = {
                        Icon(
                            Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            tint = ForestSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            LocalizedCopy.uploadPaperLabel(uiLanguage),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    },
                    modifier = Modifier.testTag("chatbot_upload_photo_chip")
                )

                val quickPrompts = LocalizedCopy.chatbotQuickPrompts(uiLanguage)
                quickPrompts.forEach { q ->
                    AssistChip(
                        onClick = { onSendMessage(q) },
                        enabled = !isStreaming,
                        label = {
                            Text(
                                q,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = scriptFont)
                            )
                        }
                    )
                }
            }

            // Chat History
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visibleMessages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        GlassCard(
                            cornerRadius = 18.dp,
                            elevated = !msg.isUser,
                            modifier = Modifier.widthIn(max = 520.dp)
                        ) {
                            Surface(
                                color = if (msg.isUser) {
                                    RoyalBluePrimary.copy(alpha = 0.90f)
                                } else {
                                    Color.Transparent
                                },
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    if (!msg.imageUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = msg.imageUri,
                                            contentDescription = LocalizedCopy.uploadPaperLabel(uiLanguage),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 120.dp, max = 220.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                        Spacer(Modifier.height(8.dp))
                                    }

                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptFont),
                                        color = if (msg.isUser) Color.White else MaterialTheme.colorScheme.onSurface
                                    )

                                    val extracted = msg.extractedPolicy
                                    if (extracted != null) {
                                        Spacer(Modifier.height(10.dp))
                                        Surface(
                                            color = ForestSecondary.copy(alpha = 0.10f),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("chatbot_extracted_card_${msg.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Description,
                                                        contentDescription = null,
                                                        tint = ForestSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = LocalizedCopy.extractedDetailsHeader(uiLanguage),
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontFamily = scriptFont,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = ForestSecondary
                                                    )
                                                }
                                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                                ExtractedFieldRow(
                                                    label = LocalizedCopy.insuranceProviderLabel(uiLanguage),
                                                    value = extracted.insurer,
                                                    scriptFont = scriptFont
                                                )
                                                ExtractedFieldRow(
                                                    label = LocalizedCopy.policyTypeLabel(uiLanguage),
                                                    value = "${extracted.schemeCode} • ${extracted.schemeName}",
                                                    scriptFont = scriptFont
                                                )
                                                ExtractedFieldRow(
                                                    label = LocalizedCopy.policyNumberLabel(uiLanguage),
                                                    value = extracted.policyNumber,
                                                    scriptFont = scriptFont
                                                )
                                                ExtractedFieldRow(
                                                    label = LocalizedCopy.memberLabel(uiLanguage),
                                                    value = extracted.memberName,
                                                    scriptFont = scriptFont
                                                )
                                                ExtractedFieldRow(
                                                    label = LocalizedCopy.nomineeLabel(uiLanguage),
                                                    value = extracted.nomineeName,
                                                    scriptFont = scriptFont
                                                )
                                                ExtractedFieldRow(
                                                    label = LocalizedCopy.sumInsuredLabel(uiLanguage),
                                                    value = extracted.sumInsured,
                                                    scriptFont = scriptFont
                                                )
                                                ExtractedFieldRow(
                                                    label = LocalizedCopy.premiumLabel(uiLanguage),
                                                    value = extracted.premium,
                                                    scriptFont = scriptFont
                                                )
                                                if (extracted.startDate.isNotBlank() || extracted.endDate.isNotBlank()) {
                                                    ExtractedFieldRow(
                                                        label = LocalizedCopy.validityLabel(uiLanguage),
                                                        value = "${extracted.startDate} → ${extracted.endDate}".trim(),
                                                        scriptFont = scriptFont
                                                    )
                                                }
                                                if (extracted.exclusions.isNotEmpty()) {
                                                    Text(
                                                        text = "${LocalizedCopy.exclusionsLabel(uiLanguage)}: ${extracted.exclusions.joinToString("; ")}",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                                        color = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                Button(
                                                    onClick = { onSaveExtractedPolicy(msg.id, extracted) },
                                                    enabled = !msg.policySaved,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = ForestSecondary,
                                                        disabledContainerColor = ForestSecondary.copy(alpha = 0.45f)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("chatbot_save_extracted_policy_${msg.id}")
                                                ) {
                                                    Icon(
                                                        if (msg.policySaved) Icons.Filled.CheckCircle else Icons.Filled.Save,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = if (msg.policySaved) {
                                                            LocalizedCopy.savedToProfilePolicyLabel(uiLanguage)
                                                        } else {
                                                            LocalizedCopy.saveToProfilePolicyLabel(uiLanguage)
                                                        },
                                                        fontFamily = scriptFont,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (msg.citations.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = LocalizedCopy.liveSourcesLabel(uiLanguage),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = scriptFont),
                                            color = ForestSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            msg.citations.take(4).forEach { (title, url) ->
                                                AssistChip(
                                                    onClick = {
                                                        try {
                                                            uriHandler.openUri(url)
                                                        } catch (_: Exception) {
                                                        }
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Filled.Public,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            title.take(32),
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    }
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

            // Message Input Bar with Photo Picker & Send
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isStreaming,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ForestSecondary.copy(alpha = 0.14f))
                            .testTag("chatbot_upload_photo_button")
                    ) {
                        Icon(
                            Icons.Filled.AddPhotoAlternate,
                            contentDescription = LocalizedCopy.uploadPaperLabel(uiLanguage),
                            tint = ForestSecondary
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                LocalizedCopy.chatbotPlaceholder(uiLanguage),
                                fontFamily = scriptFont
                            )
                        },
                        maxLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chatbot_text_input")
                    )
                    Surface(
                        onClick = {
                            if (inputText.isNotBlank() && !isStreaming) {
                                onSendMessage(inputText)
                                inputText = ""
                            }
                        },
                        enabled = inputText.isNotBlank() && !isStreaming,
                        shape = CircleShape,
                        color = if (inputText.isNotBlank() && !isStreaming) RoyalBluePrimary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("chatbot_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isStreaming) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = RoyalBluePrimary
                                )
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send question",
                                    tint = if (inputText.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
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
private fun ExtractedFieldRow(
    label: String,
    value: String,
    scriptFont: androidx.compose.ui.text.font.FontFamily
) {
    if (value.isBlank() || value == "Not provided") return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = scriptFont,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
