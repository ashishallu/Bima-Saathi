package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.DroppedCallSnapshot
import com.example.data.model.GeneratedDocumentRecord
import com.example.data.model.UserProfileRecord
import com.example.data.seed.LocalizedCopy
import com.example.ui.components.GlassAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.UrgentCrimson
import com.example.ui.theme.UrgentCrimsonContainer
import com.example.ui.theme.fontFamilyForScript

enum class AppRoute(val route: String, val label: String) {
    HOME("home", "Home"),
    PHONE_CALL("phone_call", "Call"),
    SMS_INBOX("sms_inbox", "SMS"),
    HELPER_DASHBOARD("helper_dashboard", "Helper"),
    CASE_DETAIL("case_detail", "Case"),
    FAMILIES("families", "Families"),
    VERIFIER("verifier", "Verifier"),
    CHECKLISTS("checklists", "Checklists"),
    ABOUT("about", "About")
}

/**
 * Clean Single-Page Glass UI Home:
 * 1. Top bar: Quick Language Switcher pill on left + Profile Icon on top right
 * 2. NGO Title Card ("Prashanti Balamandira Trust") with rural farmer/village illustration
 * 3. Dial Helpline button directly below (connects AI Voice Helpline in chosen language)
 * 4. Recent Documents section (latest 3 generated documents + View All button)
 * 5. Floating Chatbot FAB on bottom right
 */
@Composable
fun HomeScreen(
    uiLanguage: AppLanguage,
    userProfile: UserProfileRecord,
    recentDocuments: List<GeneratedDocumentRecord>,
    droppedCall: DroppedCallSnapshot?,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenProfile: () -> Unit,
    onDialHelpline: () -> Unit,
    onResumeDroppedCall: () -> Unit,
    onOpenDocument: (GeneratedDocumentRecord) -> Unit,
    onViewAllDocuments: () -> Unit,
    onOpenChatbot: () -> Unit
) {
    val scriptFont = fontFamilyForScript(uiLanguage.code)
    var langMenuExpanded by remember { mutableStateOf(false) }

    GlassAmbientBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Top Header Bar: Language Switcher (left) + Profile Icon (top right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            GlassCard(
                                cornerRadius = 50.dp,
                                onClick = { langMenuExpanded = true },
                                modifier = Modifier.testTag("home_language_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Language,
                                        contentDescription = "Change language",
                                        tint = RoyalBluePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${uiLanguage.nativeName} (${uiLanguage.code})",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = scriptFont,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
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
                                                "${lang.nativeName} — ${lang.displayName}",
                                                fontFamily = fontFamilyForScript(lang.code),
                                                fontWeight = if (lang == uiLanguage) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            langMenuExpanded = false
                                            onSelectLanguage(lang)
                                        },
                                        modifier = Modifier.testTag("home_lang_option_${lang.code.lowercase()}")
                                    )
                                }
                            }
                        }

                        // Profile Icon on Top Right
                        GlassCard(
                            cornerRadius = 50.dp,
                            elevated = true,
                            modifier = Modifier.testTag("profile_icon_card")
                        ) {
                            IconButton(
                                onClick = onOpenProfile,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("profile_icon_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = "Open Profile & Aadhaar/Policy Details",
                                    tint = RoyalBluePrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    // 2. NGO Title Card ("Prashanti Balamandira Trust") + Farmer Design
                    GlassCard(
                        cornerRadius = 24.dp,
                        elevated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ngo_title_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_village),
                                contentDescription = "Indian rural farmer and village illustration for Prashanti Balamandira Trust",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x55091E3A),
                                                Color(0xCC0B2347)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.20f),
                                        shape = RoundedCornerShape(50.dp)
                                    ) {
                                        Text(
                                            text = LocalizedCopy.homeTitle(uiLanguage),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = scriptFont,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                    if (userProfile.fullName.isNotBlank()) {
                                        Surface(
                                            color = ForestSecondary.copy(alpha = 0.85f),
                                            shape = RoundedCornerShape(50.dp)
                                        ) {
                                            Text(
                                                text = userProfile.fullName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                Column {
                                    Text(
                                        text = LocalizedCopy.ngoName(uiLanguage),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = scriptFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 23.sp,
                                            lineHeight = 30.sp
                                        ),
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = LocalizedCopy.homeSubtitle(uiLanguage),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = scriptFont,
                                            fontSize = 14.sp
                                        ),
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }

                        // Subtle Trust Rule Footer Strip inside the NGO card
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = LocalizedCopy.hardRuleBannerShort(uiLanguage),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = scriptFont,
                                    lineHeight = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }

                    // 3. Dial Helpline Primary Button directly below NGO Card
                    GlassCard(
                        cornerRadius = 22.dp,
                        elevated = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Button(
                                onClick = onDialHelpline,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForestSecondary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .testTag("dial_helpline_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Call,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text(
                                        text = LocalizedCopy.dialHelplineLabel(uiLanguage),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = scriptFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = LocalizedCopy.dialHelplineSubLabel(uiLanguage),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = scriptFont
                                        ),
                                        color = Color.White.copy(alpha = 0.90f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (droppedCall != null) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    onClick = onResumeDroppedCall,
                                    color = UrgentCrimsonContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_resume_dropped_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Filled.PhoneCallback,
                                            contentDescription = null,
                                            tint = UrgentCrimson,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${LocalizedCopy.resumeDroppedCallLabel(uiLanguage)} (${droppedCall.language.nativeName})",
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = scriptFont),
                                            color = UrgentCrimson
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Documents Section: Recently 3 Generated Documents + View All
                    GlassCard(
                        cornerRadius = 22.dp,
                        elevated = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recent_documents_section")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = LocalizedCopy.recentDocumentsTitle(uiLanguage),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = scriptFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(
                                    onClick = onViewAllDocuments,
                                    modifier = Modifier.testTag("view_all_documents_button")
                                ) {
                                    Text(
                                        text = LocalizedCopy.viewAllLabel(uiLanguage),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = scriptFont,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = RoyalBluePrimary
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            val topThree = recentDocuments.take(3)
                            if (topThree.isEmpty()) {
                                Text(
                                    text = LocalizedCopy.noDocsYetLabel(uiLanguage),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptFont),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                topThree.forEachIndexed { idx, doc ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onOpenDocument(doc) }
                                            .padding(vertical = 6.dp, horizontal = 4.dp)
                                            .testTag("recent_doc_item_$idx"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(RoyalBluePrimary.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Description,
                                                contentDescription = null,
                                                tint = RoyalBluePrimary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = LocalizedCopy.localizedDocTitle(doc, uiLanguage),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = scriptFont,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 15.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${LocalizedCopy.localizedDocSubtitle(doc, uiLanguage)} • ${doc.createdDateLabel}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (doc.helperApproved) {
                                            Icon(
                                                imageVector = Icons.Filled.VerifiedUser,
                                                contentDescription = "Helper approved",
                                                tint = ForestSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                            contentDescription = "Open document",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom clearance so Floating Chatbot FAB never overlaps last card
                    Spacer(Modifier.height(84.dp))
                }
            }

            // 5. Floating Chatbot Icon at Bottom Right
            FloatingActionButton(
                onClick = onOpenChatbot,
                shape = CircleShape,
                containerColor = RoyalBluePrimary,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(end = 20.dp, bottom = 20.dp)
                    .size(62.dp)
                    .testTag("floating_chatbot_fab")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = LocalizedCopy.chatbotTitle(uiLanguage),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
