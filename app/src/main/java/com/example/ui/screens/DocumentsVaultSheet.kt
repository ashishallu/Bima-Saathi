package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MarkunreadMailbox
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ClaimCase
import com.example.data.model.GeneratedDocumentRecord
import com.example.data.seed.LocalizedCopy
import com.example.pdf.ClaimPacketPdfGenerator
import com.example.ui.components.GlassAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.theme.CoolSilverText
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.OnForestSecondary
import com.example.ui.theme.PeriwinkleAccent
import com.example.ui.theme.UrgentCrimson
import com.example.ui.theme.fontFamilyForScript
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentsVaultSheet(
    uiLanguage: AppLanguage,
    documents: List<GeneratedDocumentRecord>,
    cases: List<ClaimCase>,
    unreadSmsCount: Int,
    onGeneratePdfForCase: (ClaimCase) -> File,
    onOpenOrCreateDocPdf: (GeneratedDocumentRecord) -> File?,
    onOpenModuleRoute: (AppRoute, String?) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val scriptFont = fontFamilyForScript(uiLanguage.code)
    var activeFilter by remember { mutableStateOf("ALL") }
    var previewDoc by remember { mutableStateOf<Pair<GeneratedDocumentRecord, File>?>(null) }

    val filteredDocs = remember(documents, activeFilter) {
        when (activeFilter) {
            "APPROVED" -> documents.filter { it.helperApproved }
            "INSURER" -> documents.filter { it.sourceType == "INSURER_EMAIL_DOC" }
            "DRAFT" -> documents.filter { !it.helperApproved }
            else -> documents
        }
    }

    GlassAmbientBackground(orbCenterYFraction = 0.44f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Floating Liquid Glass Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("vault_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = IceWhiteText,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = LocalizedCopy.documentsAndSupportTitle(uiLanguage),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = scriptFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = IceWhiteText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Saved Claim Packets & Retrieved Insurer Email Documents
                GlassCard(cornerRadius = 24.dp, elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = LocalizedCopy.allGeneratedDocsHeader(uiLanguage, filteredDocs.size),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = IceWhiteText
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "ALL" to LocalizedCopy.filterAllLabel(uiLanguage),
                                "INSURER" to "Insurer Mail",
                                "APPROVED" to LocalizedCopy.filterApprovedLabel(uiLanguage),
                                "DRAFT" to LocalizedCopy.filterDraftLabel(uiLanguage)
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = activeFilter == key,
                                    onClick = { activeFilter = key },
                                    label = { Text(label, fontFamily = scriptFont) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        if (filteredDocs.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.FolderOpen,
                                    contentDescription = null,
                                    tint = PeriwinkleAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "No documents saved yet. Claim packets and retrieved insurer email documents will appear here permanently.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                    color = CoolSilverText
                                )
                            }
                        } else {
                            filteredDocs.forEachIndexed { idx, doc ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = Color.White.copy(alpha = 0.10f),
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                                val isEmailDoc = doc.sourceType == "INSURER_EMAIL_DOC"
                                val accentColor = if (isEmailDoc) ForestSecondary else PeriwinkleAccent
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            val file = onOpenOrCreateDocPdf(doc)
                                            if (file != null) {
                                                previewDoc = doc to file
                                            }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .testTag("vault_doc_item_$idx"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(accentColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (isEmailDoc) Icons.Filled.MarkEmailRead else Icons.Filled.PictureAsPdf,
                                            contentDescription = null,
                                            tint = accentColor
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = LocalizedCopy.localizedDocTitle(doc, uiLanguage),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = scriptFont,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = IceWhiteText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${LocalizedCopy.localizedDocSubtitle(doc, uiLanguage)} • ${doc.createdDateLabel}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                            color = CoolSilverText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isEmailDoc && doc.sourceEmail.isNotBlank()) {
                                            Text(
                                                text = "Stored from insurer email • ${doc.sourceEmail}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ForestSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (doc.helperApproved) {
                                        Icon(Icons.Filled.VerifiedUser, contentDescription = "Verified", tint = ForestSecondary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Generate Claim Packet PDF from Active Cases (shown cleanly with empty state if no cases yet)
                GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "${LocalizedCopy.generatePacketLabel(uiLanguage)} (PDF)",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = IceWhiteText
                        )
                        Spacer(Modifier.height(10.dp))
                        if (cases.isEmpty()) {
                            Text(
                                text = "Start a claim via the Voice Helpline to create a real case and generate bilingual claim packets here.",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                color = CoolSilverText
                            )
                        } else {
                            cases.forEachIndexed { idx, claimCase ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = Color.White.copy(alpha = 0.08f),
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${claimCase.caseNumber} • ${claimCase.claimantName.ifBlank { "Claimant" }}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = IceWhiteText
                                        )
                                        Text(
                                            "${claimCase.claimType} (${claimCase.status})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoolSilverText
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val file = onGeneratePdfForCase(claimCase)
                                                previewDoc = GeneratedDocumentRecord(
                                                    id = "gen_${claimCase.caseNumber}",
                                                    caseId = claimCase.id,
                                                    title = "${claimCase.caseNumber} • ${LocalizedCopy.claimPacketWord(uiLanguage)}",
                                                    subtitle = claimCase.claimType,
                                                    schemeCode = claimCase.schemeCode,
                                                    filePath = file.absolutePath,
                                                    helperApproved = claimCase.helperApproved
                                                ) to file
                                            },
                                            modifier = Modifier.testTag("vault_generate_pdf_${claimCase.caseNumber}")
                                        ) {
                                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("PDF")
                                        }
                                        TextButton(
                                            onClick = { onOpenModuleRoute(AppRoute.CASE_DETAIL, claimCase.id) }
                                        ) {
                                            Text(LocalizedCopy.moduleLabel("CASE", uiLanguage), fontFamily = scriptFont)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Field Helper, Verifier, Checklists, SMS Inbox & Policy Scanner tools
                GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = LocalizedCopy.helperModulesHeader(uiLanguage),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = IceWhiteText
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { onOpenModuleRoute(AppRoute.SMS_INBOX, null) },
                                modifier = Modifier.testTag("vault_nav_sms")
                            ) {
                                Icon(Icons.Filled.MarkunreadMailbox, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${LocalizedCopy.moduleLabel("SMS", uiLanguage)} ($unreadSmsCount)", fontFamily = scriptFont)
                            }
                            OutlinedButton(
                                onClick = { onOpenModuleRoute(AppRoute.FAMILIES, null) },
                                modifier = Modifier.testTag("vault_nav_families")
                            ) {
                                Icon(Icons.Filled.FamilyRestroom, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(LocalizedCopy.moduleLabel("FAMILIES", uiLanguage), fontFamily = scriptFont)
                            }
                            OutlinedButton(
                                onClick = { onOpenModuleRoute(AppRoute.HELPER_DASHBOARD, null) },
                                modifier = Modifier.testTag("vault_nav_helper")
                            ) {
                                Icon(Icons.Filled.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(LocalizedCopy.moduleLabel("HELPER", uiLanguage), fontFamily = scriptFont)
                            }
                            OutlinedButton(
                                onClick = { onOpenModuleRoute(AppRoute.VERIFIER, null) },
                                modifier = Modifier.testTag("vault_nav_verifier")
                            ) {
                                Icon(Icons.Filled.MedicalServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(LocalizedCopy.moduleLabel("VERIFIER", uiLanguage), fontFamily = scriptFont)
                            }
                            OutlinedButton(
                                onClick = { onOpenModuleRoute(AppRoute.CHECKLISTS, null) },
                                modifier = Modifier.testTag("vault_nav_checklists")
                            ) {
                                Icon(Icons.Filled.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(LocalizedCopy.moduleLabel("CHECKLISTS", uiLanguage), fontFamily = scriptFont)
                            }
                            OutlinedButton(
                                onClick = { onOpenModuleRoute(AppRoute.ABOUT, null) },
                                modifier = Modifier.testTag("vault_nav_about")
                            ) {
                                Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(LocalizedCopy.moduleLabel("ABOUT", uiLanguage), fontFamily = scriptFont)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    previewDoc?.let { (doc, file) ->
        val isPdfFile = doc.mimeType.contains("pdf", ignoreCase = true) || file.extension.equals("pdf", ignoreCase = true)
        AlertDialog(
            onDismissRequest = { previewDoc = null },
            title = { Text(LocalizedCopy.localizedDocTitle(doc, uiLanguage), fontFamily = scriptFont) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        LocalizedCopy.pdfFileReadyLabel(uiLanguage, file.name, file.length()),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = scriptFont,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    if (doc.extractedSummary.isNotBlank()) {
                        Text(
                            doc.extractedSummary,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        if (doc.helperApproved) {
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
                            contentColor = OnForestSecondary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            if (isPdfFile) Icons.Filled.PictureAsPdf else Icons.Filled.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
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
                TextButton(onClick = { previewDoc = null }) {
                    Text(LocalizedCopy.closeLabel(uiLanguage), fontFamily = scriptFont)
                }
            }
        )
    }
}
