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
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.material3.IconButton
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
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.RoyalBluePrimary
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
    var previewFilePair by remember { mutableStateOf<Pair<String, File>?>(null) }
    var previewApproved by remember { mutableStateOf(false) }

    val filteredDocs = remember(documents, activeFilter) {
        when (activeFilter) {
            "APPROVED" -> documents.filter { it.helperApproved }
            "DRAFT" -> documents.filter { !it.helperApproved }
            else -> documents
        }
    }

    GlassAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                shadowElevation = 2.dp,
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
                            .testTag("vault_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home")
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = LocalizedCopy.documentsAndSupportTitle(uiLanguage),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = scriptFont,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Filter chips + Generate from Cases
                GlassCard(cornerRadius = 20.dp, elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = LocalizedCopy.allGeneratedDocsHeader(uiLanguage, filteredDocs.size),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "ALL" to LocalizedCopy.filterAllLabel(uiLanguage),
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

                        Spacer(Modifier.height(10.dp))

                        filteredDocs.forEachIndexed { idx, doc ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val file = onOpenOrCreateDocPdf(doc)
                                        if (file != null) {
                                            previewApproved = doc.helperApproved
                                            previewFilePair = LocalizedCopy.localizedDocTitle(doc, uiLanguage) to file
                                        }
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                                    .testTag("vault_doc_item_$idx"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(RoyalBluePrimary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Description, contentDescription = null, tint = RoyalBluePrimary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = LocalizedCopy.localizedDocTitle(doc, uiLanguage),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = scriptFont,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${LocalizedCopy.localizedDocSubtitle(doc, uiLanguage)} • ${doc.createdDateLabel}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (doc.helperApproved) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = "Approved", tint = ForestSecondary)
                                }
                            }
                        }
                    }
                }

                // Generate new claim packet PDF from any case
                GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${LocalizedCopy.generatePacketLabel(uiLanguage)} (PDF)",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        cases.forEachIndexed { idx, claimCase ->
                            if (idx > 0) Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${claimCase.caseNumber} • ${claimCase.claimantName}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        "${claimCase.claimType} (${claimCase.status})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val file = onGeneratePdfForCase(claimCase)
                                            previewApproved = claimCase.helperApproved
                                            previewFilePair = "${claimCase.caseNumber} • ${LocalizedCopy.claimPacketWord(uiLanguage)}" to file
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

                // Field Helper, Verifier, Checklists, SMS OTP Inbox & Policy Scanner tools
                GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = LocalizedCopy.helperModulesHeader(uiLanguage),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.Bold
                            )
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
            }
        }
    }

    previewFilePair?.let { (docTitle, file) ->
        AlertDialog(
            onDismissRequest = { previewFilePair = null },
            title = { Text(docTitle, fontFamily = scriptFont) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        LocalizedCopy.pdfFileReadyLabel(uiLanguage, file.name, file.length()),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = scriptFont,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        if (previewApproved) {
                            LocalizedCopy.docApprovedStatus(uiLanguage)
                        } else {
                            LocalizedCopy.docDraftWarning(uiLanguage)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                        color = if (previewApproved) ForestSecondary else UrgentCrimson
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { ClaimPacketPdfGenerator.printPdf(context, file) },
                        enabled = previewApproved,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestSecondary)
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(LocalizedCopy.printLabel(uiLanguage), fontFamily = scriptFont)
                    }
                    OutlinedButton(
                        onClick = { ClaimPacketPdfGenerator.sharePdf(context, file) },
                        enabled = previewApproved
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(LocalizedCopy.shareLabel(uiLanguage), fontFamily = scriptFont)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { previewFilePair = null }) {
                    Text(LocalizedCopy.closeLabel(uiLanguage), fontFamily = scriptFont)
                }
            }
        )
    }
}
