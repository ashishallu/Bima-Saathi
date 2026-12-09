package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.gmail.ClaimEmailStatus
import com.example.data.gmail.ClaimEmailWorkflowState
import com.example.data.model.AppLanguage
import com.example.data.model.DroppedCallSnapshot
import com.example.data.model.GeneratedDocumentRecord
import com.example.data.model.UserProfileRecord
import com.example.data.seed.LocalizedCopy
import com.example.ui.components.GlassAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.GlassPillCta
import com.example.ui.theme.CoolSilverText
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.PeriwinkleAccent
import com.example.ui.theme.PlatinumInk
import com.example.ui.theme.PlatinumPillFill
import com.example.ui.theme.UrgentCrimson
import com.example.ui.theme.UrgentCrimsonContainer
import com.example.ui.theme.fontFamilyForScript
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
 * Industrial Dark Liquid-Glass Home Screen:
 * 1. Editorial greeting header with frosted circular profile button, live date in cool periwinkle, and language pill
 * 2. Prashanti Balamandira Trust smoked-glass hero card
 * 3. Gleaming capsule GlassPillCta to dial the hands-free voice helpline
 * 4. Live Claim Email & Coverage Status card (when active)
 * 5. Recent Documents glass card (real generated claim packets & stored Gmail insurer docs ONLY — zero dummy data)
 * 6. Floating frosted-glass bottom navigation dock (Home, Voice Helpline, AI Chatbot, Documents Vault)
 */
@Composable
fun HomeScreen(
    uiLanguage: AppLanguage,
    userProfile: UserProfileRecord,
    recentDocuments: List<GeneratedDocumentRecord>,
    droppedCall: DroppedCallSnapshot?,
    claimEmailState: ClaimEmailWorkflowState = ClaimEmailWorkflowState(),
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenProfile: () -> Unit,
    onDialHelpline: () -> Unit,
    onResumeDroppedCall: () -> Unit,
    onCheckInsurerReply: () -> Unit = {},
    onOpenClaimPdf: () -> Unit = {},
    onOpenDocument: (GeneratedDocumentRecord) -> Unit,
    onViewAllDocuments: () -> Unit,
    onOpenChatbot: () -> Unit
) {
    val scriptFont = fontFamilyForScript(uiLanguage.code)
    var langMenuExpanded by remember { mutableStateOf(false) }
    val todayFormatted = remember {
        SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.US).format(Date())
    }

    GlassAmbientBackground(orbCenterYFraction = 0.46f) {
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
                    // 1. Editorial Header: Frosted Profile Avatar + Greeting/Date + Language Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            GlassCircleButton(
                                onClick = onOpenProfile,
                                size = 48.dp,
                                modifier = Modifier.testTag("profile_icon_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = "Open Profile & Aadhaar/Policy Details",
                                    tint = IceWhiteText,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (userProfile.fullName.isNotBlank()) {
                                        userProfile.fullName
                                    } else {
                                        LocalizedCopy.homeTitle(uiLanguage)
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = scriptFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp
                                    ),
                                    color = IceWhiteText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = todayFormatted,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp
                                    ),
                                    color = PeriwinkleAccent
                                )
                            }
                        }

                        Box {
                            GlassCard(
                                cornerRadius = 50.dp,
                                onClick = { langMenuExpanded = true },
                                modifier = Modifier.testTag("home_language_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Language,
                                        contentDescription = "Change language",
                                        tint = PeriwinkleAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = uiLanguage.nativeName,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = scriptFont,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = IceWhiteText
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = CoolSilverText,
                                        modifier = Modifier.size(16.dp)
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
                    }

                    // 2. Prashanti Balamandira Trust Frosted Glass Hero Card
                    GlassCard(
                        cornerRadius = 26.dp,
                        elevated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ngo_title_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(192.dp)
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
                                                Color(0x8C151A26),
                                                Color(0xDE161B27)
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
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                                        shape = RoundedCornerShape(50.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                tint = PeriwinkleAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = LocalizedCopy.homeTitle(uiLanguage),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = scriptFont,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = IceWhiteText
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
                                            fontSize = 22.sp,
                                            lineHeight = 29.sp
                                        ),
                                        color = IceWhiteText
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = LocalizedCopy.homeSubtitle(uiLanguage),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = scriptFont,
                                            fontSize = 13.5.sp
                                        ),
                                        color = CoolSilverText
                                    )
                                }
                            }
                        }

                        // Subtle Frosted Trust Guidance Strip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f))
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = LocalizedCopy.hardRuleBannerShort(uiLanguage),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = scriptFont,
                                    lineHeight = 18.sp
                                ),
                                color = PeriwinkleAccent
                            )
                        }
                    }

                    // 3. Signature Gleaming Glass Pill CTA — Dial Voice Helpline
                    GlassPillCta(
                        onClick = onDialHelpline,
                        accentTint = ForestSecondary,
                        modifier = Modifier.testTag("dial_helpline_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(ForestSecondary.copy(alpha = 0.28f))
                                .border(1.dp, ForestSecondary.copy(alpha = 0.70f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = null,
                                tint = Color(0xFFA7F3D0),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = LocalizedCopy.dialHelplineLabel(uiLanguage),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = scriptFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.5.sp
                                ),
                                color = IceWhiteText
                            )
                            Text(
                                text = LocalizedCopy.dialHelplineSubLabel(uiLanguage),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = scriptFont),
                                color = CoolSilverText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = null,
                            tint = IceWhiteText.copy(alpha = 0.75f),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    if (droppedCall != null) {
                        Surface(
                            onClick = onResumeDroppedCall,
                            color = UrgentCrimsonContainer,
                            border = BorderStroke(1.dp, UrgentCrimson.copy(alpha = 0.50f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_resume_dropped_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.PhoneCallback,
                                    contentDescription = null,
                                    tint = UrgentCrimson,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "${LocalizedCopy.resumeDroppedCallLabel(uiLanguage)} (${droppedCall.language.nativeName})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = scriptFont),
                                    color = IceWhiteText
                                )
                            }
                        }
                    }

                    // 4. Live Claim Email & Coverage Status Glass Card (when active)
                    if (claimEmailState.status != ClaimEmailStatus.IDLE) {
                        val isVerified = claimEmailState.status == ClaimEmailStatus.REPLY_PROCESSED &&
                            claimEmailState.coverageAnalysis != null
                        GlassCard(
                            cornerRadius = 24.dp,
                            elevated = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_claim_email_status_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isVerified) ForestSecondary.copy(alpha = 0.22f)
                                                else PeriwinkleAccent.copy(alpha = 0.20f)
                                            )
                                    ) {
                                        Icon(
                                            imageVector = if (isVerified) Icons.Filled.MarkEmailRead else Icons.Filled.MailOutline,
                                            contentDescription = null,
                                            tint = if (isVerified) ForestSecondary else PeriwinkleAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isVerified) {
                                                LocalizedCopy.coverageVerifiedTitle(uiLanguage)
                                            } else {
                                                LocalizedCopy.claimEmailCardTitle(uiLanguage)
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = scriptFont,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = IceWhiteText
                                        )
                                        Text(
                                            text = "${claimEmailState.caseNumber} • ${claimEmailState.recipientEmail}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CoolSilverText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                when (claimEmailState.status) {
                                    ClaimEmailStatus.SENDING, ClaimEmailStatus.CHECKING_REPLY -> {
                                        LinearProgressIndicator(
                                            color = ForestSecondary,
                                            trackColor = Color.White.copy(alpha = 0.12f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(999.dp))
                                        )
                                    }
                                    ClaimEmailStatus.WAITING_FOR_REPLY -> {
                                        Text(
                                            text = LocalizedCopy.waitingForReplyLabel(uiLanguage),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                            color = PeriwinkleAccent
                                        )
                                        OutlinedButton(
                                            onClick = onCheckInsurerReply,
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("home_check_insurer_reply_button")
                                        ) {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = IceWhiteText)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = LocalizedCopy.checkInsurerReplyLabel(uiLanguage),
                                                fontFamily = scriptFont,
                                                color = IceWhiteText
                                            )
                                        }
                                    }
                                    ClaimEmailStatus.REPLY_PROCESSED -> {
                                        val ca = claimEmailState.coverageAnalysis
                                        if (ca != null) {
                                            Text(
                                                text = "${LocalizedCopy.eligibleClaimBannerTitle(uiLanguage)}: ${ca.eligibleClaimAmount.ifBlank { ca.remainingCoverage }}",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = scriptFont,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = ForestSecondary
                                            )
                                            Text(
                                                text = ca.procedureOrClaimEligibility,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                                color = CoolSilverText,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Button(
                                                onClick = onOpenClaimPdf,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ForestSecondary,
                                                    contentColor = Color(0xFF042619)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("home_open_claim_pdf_button")
                                            ) {
                                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = LocalizedCopy.openClaimPacketLabel(uiLanguage),
                                                    fontFamily = scriptFont,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }

                    // 5. Recent Documents Glass Card (100% Real Data Only)
                    GlassCard(
                        cornerRadius = 24.dp,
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
                                        fontSize = 17.5.sp
                                    ),
                                    color = IceWhiteText
                                )
                                TextButton(
                                    onClick = onViewAllDocuments,
                                    modifier = Modifier.testTag("view_all_documents_button")
                                ) {
                                    Text(
                                        text = LocalizedCopy.viewAllLabel(uiLanguage),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = scriptFont,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = PeriwinkleAccent
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            val topFour = recentDocuments.take(4)
                            if (topFour.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.04f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(PeriwinkleAccent.copy(alpha = 0.14f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.FolderOpen,
                                            contentDescription = null,
                                            tint = PeriwinkleAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = LocalizedCopy.noDocsYetLabel(uiLanguage),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = scriptFont,
                                            lineHeight = 19.sp
                                        ),
                                        color = CoolSilverText,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                topFour.forEachIndexed { idx, doc ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = Color.White.copy(alpha = 0.10f),
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                    val isEmailDoc = doc.sourceType == "INSURER_EMAIL_DOC"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onOpenDocument(doc) }
                                            .padding(vertical = 6.dp, horizontal = 4.dp)
                                            .testTag("recent_doc_item_$idx"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(
                                                    if (isEmailDoc) ForestSecondary.copy(alpha = 0.18f)
                                                    else PeriwinkleAccent.copy(alpha = 0.18f)
                                                )
                                                .border(
                                                    0.8.dp,
                                                    if (isEmailDoc) ForestSecondary.copy(alpha = 0.45f)
                                                    else PeriwinkleAccent.copy(alpha = 0.38f),
                                                    RoundedCornerShape(13.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isEmailDoc) Icons.Filled.MarkEmailRead else Icons.Filled.Description,
                                                contentDescription = null,
                                                tint = if (isEmailDoc) ForestSecondary else PeriwinkleAccent,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = LocalizedCopy.localizedDocTitle(doc, uiLanguage),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = scriptFont,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 14.5.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = IceWhiteText
                                            )
                                            Text(
                                                text = "${LocalizedCopy.localizedDocSubtitle(doc, uiLanguage)} • ${doc.createdDateLabel}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = CoolSilverText
                                            )
                                        }
                                        if (doc.helperApproved) {
                                            Icon(
                                                imageVector = Icons.Filled.VerifiedUser,
                                                contentDescription = "Verified",
                                                tint = ForestSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                            contentDescription = "Open document",
                                            tint = CoolSilverText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom clearance for the Floating Liquid-Glass Dock
                    Spacer(Modifier.height(96.dp))
                }
            }

            // 6. Signature Floating Liquid-Glass Bottom Dock (Modeled on Screenshot 2)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            ) {
                val dockShape = RoundedCornerShape(34.dp)
                Surface(
                    shape = dockShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.1.dp,
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0x66FFFFFF),
                                Color(0x1CFFFFFF),
                                Color(0x40FFFFFF)
                            )
                        )
                    ),
                    shadowElevation = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xC2323848), Color(0xDB202430))
                                ),
                                dockShape
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Active Home White Pearl Pill
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = PlatinumPillFill,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Home,
                                    contentDescription = "Home",
                                    tint = PlatinumInk,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = LocalizedCopy.moduleLabel("HOME", uiLanguage).ifBlank { "Home" },
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = scriptFont,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = PlatinumInk
                                )
                            }
                        }

                        // Voice Helpline Dock Action
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDialHelpline)
                                .testTag("dock_call_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = LocalizedCopy.dialHelplineLabel(uiLanguage),
                                tint = ForestSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // AI Chatbot Sparkle Dock Action (kept testTag = floating_chatbot_fab for compatibility)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenChatbot)
                                .testTag("floating_chatbot_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = LocalizedCopy.chatbotTitle(uiLanguage),
                                tint = PeriwinkleAccent,
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        // Documents Vault Dock Action
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onViewAllDocuments)
                                .testTag("dock_documents_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = LocalizedCopy.documentsAndSupportTitle(uiLanguage),
                                tint = IceWhiteText.copy(alpha = 0.88f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
