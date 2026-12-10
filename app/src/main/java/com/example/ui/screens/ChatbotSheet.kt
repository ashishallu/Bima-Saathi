package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessageItem
import com.example.data.model.ExtractedPolicyDraft
import com.example.data.seed.LocalizedCopy
import com.example.ui.components.GlassAmbientBackground
import com.example.ui.components.GlassCircleButton
import com.example.ui.theme.CoolSilverText
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.PeriwinkleAccent
import com.example.ui.theme.PlatinumBubbleBottom
import com.example.ui.theme.PlatinumBubbleTop
import com.example.ui.theme.PlatinumInk
import com.example.ui.theme.PlatinumMutedInk
import com.example.ui.theme.PlatinumPillFill
import com.example.ui.theme.UrgentCrimson
import com.example.ui.theme.fontFamilyForScript

/**
 * Industrial Flagship Dark Liquid-Glass Insurance Advisor Chat:
 * - Smooth IME keyboard lift (`navigationBars.union(ime)` + `adjustResize`) so the input bar always
 *   floats cleanly above the software keyboard with instant auto-scroll.
 * - Editorial luxury header with live advisor indicator, circular specular glass controls,
 *   3D liquid-chrome emblem stage, rich formatted markdown bubbles, and pearl-white pill composer.
 */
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
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var langMenuExpanded by remember { mutableStateOf(false) }

    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isKeyboardOpen = imeBottomPx > 0

    val infiniteTransition = rememberInfiniteTransition(label = "chatbot_orb_pulse")
    val orbBreath by infiniteTransition.animateFloat(
        initialValue = 0.985f,
        targetValue = if (isStreaming) 1.045f else 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isStreaming) 1200 else 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )
    val emblemBreath by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = if (isStreaming) 1.06f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isStreaming) 950 else 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblem_scale"
    )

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
    val hasOnlyWelcome = messages.isEmpty() || (messages.size == 1 && messages.first().id == "welcome_chat")

    val submitCurrentMessage = {
        val clean = inputText.trim()
        if (clean.isNotBlank() && !isStreaming) {
            onSendMessage(clean)
            inputText = ""
        }
    }

    LaunchedEffect(visibleMessages.size, isStreaming, isKeyboardOpen) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    GlassAmbientBackground(
        orbCenterYFraction = if (isKeyboardOpen) 0.34f else 0.50f,
        orbScale = orbBreath
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Editorial Industrial Top Header
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCircleButton(
                    onClick = onDismiss,
                    size = 46.dp,
                    modifier = Modifier.testTag("chatbot_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Close Chatbot",
                        tint = IceWhiteText,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = LocalizedCopy.chatbotTitle(uiLanguage),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = scriptFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.5.sp,
                            letterSpacing = (-0.2).sp
                        ),
                        color = IceWhiteText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(ForestSecondary)
                        )
                        Text(
                            text = advisorSubtitle(uiLanguage, isStreaming),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp
                            ),
                            color = PeriwinkleAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box {
                    GlassCircleButton(
                        onClick = { langMenuExpanded = true },
                        size = 46.dp,
                        modifier = Modifier.testTag("chatbot_language_pill")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = "Language",
                                tint = PeriwinkleAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = uiLanguage.code,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                ),
                                color = IceWhiteText
                            )
                        }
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

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
            )

            // Main Conversation Feed + Collapsible Sculptural Emblem Stage
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = 14.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
            ) {
                items(visibleMessages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        msg = msg,
                        uiLanguage = uiLanguage,
                        scriptFont = scriptFont,
                        onSaveExtractedPolicy = onSaveExtractedPolicy,
                        onOpenUrl = { url ->
                            try { uriHandler.openUri(url) } catch (_: Exception) {}
                        }
                    )
                }

                // Hero 3D Sculptural Chrome Emblem + Quick-Start Suggestions (collapses smoothly when keyboard opens)
                if (hasOnlyWelcome) {
                    item(key = "hero_emblem_stage") {
                        AnimatedVisibility(
                            visible = !isKeyboardOpen,
                            enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                            exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 18.dp, bottom = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(96.dp)
                                        .scale(emblemBreath)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    Color(0xFF33394A),
                                                    Color(0xFF1F2330)
                                                )
                                            )
                                        )
                                        .border(
                                            width = 1.4.dp,
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    Color(0x88FFFFFF),
                                                    Color(0x289CB4EE),
                                                    Color(0x50FFFFFF)
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                        .padding(6.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_chatbot_emblem_1796843104637),
                                        contentDescription = "Bima Saathi Emblem",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }

                                Spacer(Modifier.height(14.dp))

                                Text(
                                    text = chatbotReadyLine(uiLanguage, isStreaming),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = scriptFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.5.sp
                                    ),
                                    color = PeriwinkleAccent,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )

                                Spacer(Modifier.height(20.dp))

                                // Sleek Translucent Frosted Quick-Start Pills
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp)
                                ) {
                                    FrostedPromptPill(
                                        label = LocalizedCopy.uploadPaperLabel(uiLanguage),
                                        scriptFont = scriptFont,
                                        accent = true,
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.testTag("chatbot_upload_photo_chip")
                                    )
                                    LocalizedCopy.chatbotQuickPrompts(uiLanguage).take(3).forEach { q ->
                                        FrostedPromptPill(
                                            label = q,
                                            scriptFont = scriptFont,
                                            accent = false,
                                            onClick = { onSendMessage(q) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (isStreaming) {
                    item(key = "streaming_status_indicator") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_chatbot_emblem_1796843104637),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(26.dp)
                                    .scale(emblemBreath)
                                    .clip(CircleShape)
                                    .border(1.dp, Color(0x66FFFFFF), CircleShape)
                            )
                            Text(
                                text = chatbotReadyLine(uiLanguage, isStreaming = true),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = scriptFont),
                                color = PeriwinkleAccent
                            )
                        }
                    }
                }
            }

            // Floating Pearl-White Pill Input Composer — lifts seamlessly with keyboard via navigationBars.union(ime)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                ObsidianBase.copy(alpha = 0.88f),
                                ObsidianBase.copy(alpha = 0.96f)
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = PlatinumPillFill,
                    border = BorderStroke(
                        1.1.dp,
                        Brush.linearGradient(listOf(Color.White, Color(0xB3C7D0E4)))
                    ),
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Paperclip / Scan Policy Paper Button
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isStreaming,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chatbot_upload_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AttachFile,
                                contentDescription = LocalizedCopy.uploadPaperLabel(uiLanguage),
                                tint = PlatinumMutedInk,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        // Borderless Multi-Line Clean Input Field with IME Send Support
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = LocalizedCopy.chatbotPlaceholder(uiLanguage),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = scriptFont,
                                        fontSize = 15.5.sp
                                    ),
                                    color = PlatinumMutedInk.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = scriptFont,
                                    fontSize = 15.5.sp,
                                    lineHeight = 21.sp,
                                    color = PlatinumInk
                                ),
                                cursorBrush = SolidColor(ObsidianBase),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Send
                                ),
                                keyboardActions = KeyboardActions(
                                    onSend = { submitCurrentMessage() }
                                ),
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chatbot_text_input")
                            )
                        }

                        Spacer(Modifier.width(6.dp))

                        // Obsidian Circular Send Action Button with Smooth State Color
                        val canSend = inputText.isNotBlank() && !isStreaming
                        val sendContainerColor by animateColorAsState(
                            targetValue = if (canSend) Color(0xFF141824) else Color(0xFF394054),
                            animationSpec = tween(180),
                            label = "send_btn_color"
                        )
                        Surface(
                            onClick = { submitCurrentMessage() },
                            enabled = canSend,
                            shape = CircleShape,
                            color = sendContainerColor,
                            modifier = Modifier
                                .size(46.dp)
                                .testTag("chatbot_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isStreaming) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(19.dp),
                                        strokeWidth = 2.dp,
                                        color = IceWhiteText
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send question",
                                        tint = if (canSend) Color.White else Color.White.copy(alpha = 0.55f),
                                        modifier = Modifier.size(19.dp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    msg: ChatMessageItem,
    uiLanguage: AppLanguage,
    scriptFont: androidx.compose.ui.text.font.FontFamily,
    onSaveExtractedPolicy: (String, ExtractedPolicyDraft) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val isUser = msg.isUser
    val bubbleShape = if (isUser) {
        RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 6.dp)
    } else {
        RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 22.dp)
    }

    val formattedText = remember(msg.text) { formatRichChatText(msg.text) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (!isUser) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(start = 2.dp, bottom = 5.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_chatbot_emblem_1796843104637),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .border(0.8.dp, Color(0x66FFFFFF), CircleShape)
                )
                Text(
                    text = LocalizedCopy.homeTitle(uiLanguage),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = scriptFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    ),
                    color = CoolSilverText
                )
            }
        }

        val bgBrush = if (isUser) {
            Brush.verticalGradient(
                colors = listOf(Color(0xE6344874), Color(0xF023304F))
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(PlatinumBubbleTop, PlatinumBubbleBottom)
            )
        }
        val rimBrush = if (isUser) {
            Brush.linearGradient(listOf(Color(0x70B4C9FF), Color(0x22FFFFFF)))
        } else {
            Brush.linearGradient(listOf(Color(0xD9FFFFFF), Color(0x48FFFFFF)))
        }

        Surface(
            shape = bubbleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, rimBrush),
            shadowElevation = if (isUser) 6.dp else 10.dp,
            modifier = Modifier.widthIn(max = 500.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(bgBrush, bubbleShape)
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                if (!msg.imageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = msg.imageUri,
                        contentDescription = LocalizedCopy.uploadPaperLabel(uiLanguage),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 220.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                }

                Text(
                    text = formattedText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = scriptFont,
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    ),
                    color = if (isUser) IceWhiteText else PlatinumInk
                )

                val extracted = msg.extractedPolicy
                if (extracted != null) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = Color(0xFF1D2230),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ForestSecondary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chatbot_extracted_card_${msg.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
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
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            ExtractedFieldRow(LocalizedCopy.insuranceProviderLabel(uiLanguage), extracted.insurer, scriptFont)
                            ExtractedFieldRow(LocalizedCopy.policyTypeLabel(uiLanguage), "${extracted.schemeCode} • ${extracted.schemeName}", scriptFont)
                            ExtractedFieldRow(LocalizedCopy.policyNumberLabel(uiLanguage), extracted.policyNumber, scriptFont)
                            ExtractedFieldRow(LocalizedCopy.memberLabel(uiLanguage), extracted.memberName, scriptFont)
                            ExtractedFieldRow(LocalizedCopy.nomineeLabel(uiLanguage), extracted.nomineeName, scriptFont)
                            ExtractedFieldRow(LocalizedCopy.sumInsuredLabel(uiLanguage), extracted.sumInsured, scriptFont)
                            ExtractedFieldRow(LocalizedCopy.premiumLabel(uiLanguage), extracted.premium, scriptFont)
                            if (extracted.startDate.isNotBlank() || extracted.endDate.isNotBlank()) {
                                ExtractedFieldRow(
                                    LocalizedCopy.validityLabel(uiLanguage),
                                    "${extracted.startDate} → ${extracted.endDate}".trim(),
                                    scriptFont
                                )
                            }
                            if (extracted.exclusions.isNotEmpty()) {
                                Text(
                                    text = "${LocalizedCopy.exclusionsLabel(uiLanguage)}: ${extracted.exclusions.joinToString("; ")}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                    color = UrgentCrimson
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = { onSaveExtractedPolicy(msg.id, extracted) },
                                enabled = !msg.policySaved,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForestSecondary,
                                    contentColor = Color(0xFF042619),
                                    disabledContainerColor = ForestSecondary.copy(alpha = 0.40f)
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
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (msg.citations.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = LocalizedCopy.liveSourcesLabel(uiLanguage),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = scriptFont),
                        color = if (isUser) PeriwinkleAccent else Color(0xFF0F5E44),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        msg.citations.take(4).forEach { (title, url) ->
                            Surface(
                                onClick = { onOpenUrl(url) },
                                shape = RoundedCornerShape(50),
                                color = if (isUser) Color.White.copy(alpha = 0.14f) else Color(0xFF1E2433).copy(alpha = 0.10f),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isUser) Color.White.copy(alpha = 0.28f) else Color(0xFF1E2433).copy(alpha = 0.22f)
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Public,
                                        contentDescription = null,
                                        tint = if (isUser) IceWhiteText else PlatinumInk,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = title.take(28),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUser) IceWhiteText else PlatinumInk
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

/**
 * Cleanly formats **bold** spans and bullet prefixes into polished typography without raw markdown clutter.
 */
private fun formatRichChatText(raw: String): AnnotatedString {
    val cleaned = raw
        .replace(Regex("(?m)^\\s*[*-]\\s+"), "• ")
        .trim()
    return buildAnnotatedString {
        var idx = 0
        while (idx < cleaned.length) {
            val boldStart = cleaned.indexOf("**", idx)
            if (boldStart == -1) {
                append(cleaned.substring(idx))
                break
            }
            if (boldStart > idx) {
                append(cleaned.substring(idx, boldStart))
            }
            val boldEnd = cleaned.indexOf("**", boldStart + 2)
            if (boldEnd == -1) {
                append(cleaned.substring(boldStart + 2))
                break
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(cleaned.substring(boldStart + 2, boldEnd))
            }
            idx = boldEnd + 2
        }
    }
}

@Composable
private fun FrostedPromptPill(
    label: String,
    scriptFont: androidx.compose.ui.text.font.FontFamily,
    accent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (accent) ForestSecondary.copy(alpha = 0.22f) else Color(0x70343A4C)
            )
            .border(
                width = 1.dp,
                color = if (accent) ForestSecondary.copy(alpha = 0.65f) else Color(0x40FFFFFF),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = scriptFont,
                fontWeight = if (accent) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (accent) Color(0xFFA7F3D0) else IceWhiteText
        )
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
            color = CoolSilverText,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = scriptFont,
                fontWeight = FontWeight.SemiBold
            ),
            color = IceWhiteText
        )
    }
}

private fun advisorSubtitle(lang: AppLanguage, isStreaming: Boolean): String = if (isStreaming) {
    when (lang) {
        AppLanguage.TE -> "సమాధానం సిద్ధం చేస్తోంది..."
        AppLanguage.HI -> "उत्तर तैयार कर रहा है..."
        AppLanguage.TA -> "பதில் தயாராகிறது..."
        AppLanguage.KN -> "ಉತ್ತರ ಸಿದ್ಧಪಡಿಸುತ್ತಿದೆ..."
        AppLanguage.MR -> "उत्तर तयार करत आहे..."
        AppLanguage.EN -> "Typing response..."
    }
} else {
    when (lang) {
        AppLanguage.TE -> "బీమా సలహాదారు • ఆన్‌లైన్"
        AppLanguage.HI -> "बीमा सलाहकार • ऑनलाइन"
        AppLanguage.TA -> "காப்பீட்டு ஆலோசகர் • ஆன்லைன்"
        AppLanguage.KN -> "ವಿಮಾ ಸಲಹೆಗಾರ • ಆನ್‌ಲೈನ್"
        AppLanguage.MR -> "विमा सल्लागार • ऑनलाइन"
        AppLanguage.EN -> "Insurance Advisor • Online"
    }
}

private fun chatbotReadyLine(lang: AppLanguage, isStreaming: Boolean): String = if (isStreaming) {
    when (lang) {
        AppLanguage.TE -> "మీ ప్రశ్నను పరిశీలిస్తోంది..."
        AppLanguage.HI -> "आपके प्रश्न की जाँच हो रही है..."
        AppLanguage.TA -> "உங்கள் கேள்வியை ஆராய்கிறது..."
        AppLanguage.KN -> "ನಿಮ್ಮ ಪ್ರಶ್ನೆಯನ್ನು ಪರಿಶೀಲಿಸುತ್ತಿದೆ..."
        AppLanguage.MR -> "तुमच्या प्रश्नाची तपासणी करत आहे..."
        AppLanguage.EN -> "Reviewing policy details..."
    }
} else {
    when (lang) {
        AppLanguage.TE -> "పాలసీలు & క్లెయిమ్‌ల కోసం సిద్ధంగా ఉంది"
        AppLanguage.HI -> "पॉलिसियों और क्लेम सहायता के लिए तैयार"
        AppLanguage.TA -> "பாலிசிகள் & கோரிக்கை உதவிக்குத் தயார்"
        AppLanguage.KN -> "ಪಾಲಿಸಿಗಳು ಮತ್ತು ಕ್ಲೈಮ್ ಸಹಾಯಕ್ಕೆ ಸಿದ್ಧ"
        AppLanguage.MR -> "पॉलिसी आणि क्लेम मदतीसाठी तयार"
        AppLanguage.EN -> "Ready to assist with your policies & claims"
    }
}
