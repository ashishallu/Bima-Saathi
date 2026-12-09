package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CaseStatus
import com.example.data.model.ClaimCase
import com.example.pdf.ClaimPacketPdfGenerator
import com.example.ui.AiTaskState
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.UrgentCrimson
import com.example.ui.theme.UrgentCrimsonContainer
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaseDetailScreen(
    cases: List<ClaimCase>,
    selectedCaseId: String?,
    helperLoggedIn: Boolean,
    caseAnalysisState: AiTaskState<String>,
    onSelectCaseId: (String) -> Unit,
    onBack: () -> Unit,
    onToggleDocStatus: (String, String) -> Unit,
    onRequestChanges: (String, String) -> Unit,
    onAssignVerifier: (String, String, String) -> Unit,
    onApproveForPdf: (String) -> Unit,
    onRecordSubmitConsent: (String) -> Unit,
    onSubmitWithRef: (String, String) -> Unit,
    onSimulateInsurer: (String, CaseStatus, String) -> Unit,
    onAnalyzeReadiness: (ClaimCase) -> Unit,
    onGeneratePdf: (ClaimCase) -> File
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val claimCase = remember(cases, selectedCaseId) {
        cases.firstOrNull { it.id == selectedCaseId } ?: cases.firstOrNull()
    }

    var changeNote by remember { mutableStateOf("") }
    var showChangeDialog by remember { mutableStateOf(false) }
    var insurerRef by remember { mutableStateOf(claimCase?.insurerReferenceNumber ?: "") }
    var simOutcomeText by remember { mutableStateOf("") }
    var generatedPdfFile by remember(claimCase?.id, claimCase?.helperApproved) { mutableStateOf<File?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 860.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("case_detail_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Case Detail & Claim Packet", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            }

            // Quick case selector pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                cases.forEach { item ->
                    FilterChip(
                        selected = item.id == claimCase?.id,
                        onClick = { onSelectCaseId(item.id) },
                        label = { Text(item.caseNumber) }
                    )
                }
            }

            if (claimCase == null) {
                Text("No claim cases found.", style = MaterialTheme.typography.bodyLarge)
                return@Column
            }

            // Overview Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${claimCase.caseNumber} • ${claimCase.claimantName}", style = MaterialTheme.typography.titleLarge)
                        Surface(
                            color = if (claimCase.helperApproved) ForestSecondary else MaterialTheme.colorScheme.tertiaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = claimCase.status,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (claimCase.helperApproved) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(claimCase.claimType, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(4.dp))
                    Text("Event: ${claimCase.eventDate} ${claimCase.eventTime} • ${claimCase.eventPlace}", style = MaterialTheme.typography.bodyMedium)
                    Text("Channel: ${claimCase.submissionChannel}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = UrgentCrimsonContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            claimCase.deadlineLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = UrgentCrimson,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    if (claimCase.duplicateWarning.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Duplicate Warning: ${claimCase.duplicateWarning}", color = UrgentCrimson, style = MaterialTheme.typography.labelLarge)
                    }
                    if (claimCase.rejectionReason.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(color = UrgentCrimsonContainer, shape = MaterialTheme.shapes.small) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Insurer Rejection Reason: ${claimCase.rejectionReason}", fontWeight = FontWeight.Bold, color = UrgentCrimson)
                                Text(
                                    "Grievance Next Steps: (1) Ask insurer for written reason, (2) File appeal with Insurer Grievance Redressal Officer (GRO), (3) Escalate to IRDAI Bima Bharosa portal / Insurance Ombudsman or scheme portal. Helper will confirm official channel.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    if (claimCase.settlementAmount.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Settlement Recorded: ${claimCase.settlementAmount}", color = ForestSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Document Checklist Interactive Toggles
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Document Checklist (Tap to toggle MISSING → RECEIVED → VERIFIED)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    claimCase.documentStatuses.forEach { (doc, status) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(doc, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            AssistChip(
                                onClick = { onToggleDocStatus(claimCase.id, doc) },
                                label = { Text(status) },
                                enabled = CaseStatus.fromName(claimCase.status).isActive(),
                                modifier = Modifier.testTag("doc_toggle_${doc.take(14).replace(" ", "_")}")
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // AI Readiness Analysis (Gemini ThinkingLevel.HIGH)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("AI Case Readiness Review (High Thinking)", style = MaterialTheme.typography.titleMedium)
                        Button(
                            onClick = { onAnalyzeReadiness(claimCase) },
                            modifier = Modifier.testTag("analyze_readiness_button")
                        ) {
                            Icon(Icons.Filled.Psychology, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Analyze")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    when (caseAnalysisState) {
                        is AiTaskState.Idle -> Text("Run Gemini High Thinking to review missing papers, deadline risks, and next steps.", style = MaterialTheme.typography.bodyMedium)
                        is AiTaskState.Loading -> CircularProgressIndicator()
                        is AiTaskState.Success -> Text(caseAnalysisState.data, style = MaterialTheme.typography.bodyMedium)
                        is AiTaskState.Error -> Text("AI note: ${caseAnalysisState.message}", color = UrgentCrimson)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Helper Actions: Assign Verifier, Request Changes, Approve & Generate PDF
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Helper Approval & Claim Packet PDF", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (claimCase.helperApproved) "Helper APPROVED — Watermark removed. Print & Share unlocked."
                        else "NOT APPROVED YET — PDF carries 'DRAFT — NOT APPROVED' watermark and Print/Share are blocked.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (claimCase.helperApproved) ForestSecondary else UrgentCrimson
                    )
                    Spacer(Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { generatedPdfFile = onGeneratePdf(claimCase) },
                            modifier = Modifier.testTag("generate_pdf_button")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Generate PDF")
                        }

                        if (helperLoggedIn && CaseStatus.fromName(claimCase.status).isActive()) {
                            Button(
                                onClick = {
                                    onApproveForPdf(claimCase.id)
                                    generatedPdfFile = onGeneratePdf(claimCase.copy(helperApproved = true, status = CaseStatus.READY_TO_PRINT.name))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ForestSecondary),
                                modifier = Modifier.testTag("approve_case_pdf_button")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Approve for PDF")
                            }

                            OutlinedButton(
                                onClick = { showChangeDialog = true },
                                modifier = Modifier.testTag("request_changes_button")
                            ) {
                                Text("Request Changes")
                            }

                            OutlinedButton(
                                onClick = { onAssignVerifier(claimCase.id, "Dr. Kavita Sharma", "VERIFIER_VET_VISIT") },
                                modifier = Modifier.testTag("assign_verifier_button")
                            ) {
                                Text("Assign Verifier")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val file = generatedPdfFile ?: onGeneratePdf(claimCase)
                                generatedPdfFile = file
                                ClaimPacketPdfGenerator.printPdf(context, file)
                            },
                            enabled = claimCase.helperApproved,
                            modifier = Modifier.testTag("print_pdf_button")
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Print PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val file = generatedPdfFile ?: onGeneratePdf(claimCase)
                                generatedPdfFile = file
                                ClaimPacketPdfGenerator.sharePdf(context, file)
                            },
                            enabled = claimCase.helperApproved,
                            modifier = Modifier.testTag("share_pdf_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Share PDF")
                        }
                    }

                    generatedPdfFile?.let { file ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "PDF generated at ${file.name} (${file.length()} bytes) • Watermark: ${if (claimCase.helperApproved) "NONE (Approved)" else "DRAFT — NOT APPROVED"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Submission & Simulated Insurer Outcome
            if (helperLoggedIn) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Submission & Insurer Simulation", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Submission Consent Recorded: ${if (claimCase.consentToSubmit) "YES" else "NO"}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        if (!claimCase.consentToSubmit) {
                            OutlinedButton(
                                onClick = { onRecordSubmitConsent(claimCase.id) },
                                modifier = Modifier.testTag("record_submit_consent_button")
                            ) {
                                Text("Record Family Submission Consent")
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        OutlinedTextField(
                            value = insurerRef,
                            onValueChange = { insurerRef = it },
                            label = { Text("Insurer Reference Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = { onSubmitWithRef(claimCase.id, insurerRef) },
                            enabled = CaseStatus.fromName(claimCase.status).isActive(),
                            modifier = Modifier.testTag("submit_case_ref_button")
                        ) {
                            Text("Save Ref# & Mark Submitted")
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        Text("Simulate Insurer Response (Judge Demo)", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = simOutcomeText,
                            onValueChange = { simOutcomeText = it },
                            label = { Text("Query / Settlement Amount / Rejection Reason") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSimulateInsurer(claimCase.id, CaseStatus.INSURER_QUERY, simOutcomeText.ifBlank { "Submit clearer crop photo" }) }
                            ) { Text("Simulate Query") }
                            Button(
                                onClick = { onSimulateInsurer(claimCase.id, CaseStatus.SETTLED, simOutcomeText.ifBlank { "Rs 45,000 credited" }) },
                                colors = ButtonDefaults.buttonColors(containerColor = ForestSecondary)
                            ) { Text("Simulate Settled") }
                            Button(
                                onClick = { onSimulateInsurer(claimCase.id, CaseStatus.REJECTED, simOutcomeText.ifBlank { "Waiting period exclusion" }) },
                                colors = ButtonDefaults.buttonColors(containerColor = UrgentCrimson)
                            ) { Text("Simulate Rejected") }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Saved Answers, Transcript & History
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Saved Answers", style = MaterialTheme.typography.titleMedium)
                    claimCase.answers.forEach { (k, v) -> Text("• $k: $v", style = MaterialTheme.typography.bodyMedium) }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("Call Transcript", style = MaterialTheme.typography.titleMedium)
                    claimCase.transcript.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("Case History", style = MaterialTheme.typography.titleMedium)
                    claimCase.history.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showChangeDialog && claimCase != null) {
        AlertDialog(
            onDismissRequest = { showChangeDialog = false },
            title = { Text("Request Changes from Family") },
            text = {
                OutlinedTextField(
                    value = changeNote,
                    onValueChange = { changeNote = it },
                    label = { Text("What document or detail needs fixing?") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (changeNote.isNotBlank()) onRequestChanges(claimCase.id, changeNote)
                    changeNote = ""
                    showChangeDialog = false
                }) { Text("Send Request") }
            },
            dismissButton = {
                TextButton(onClick = { showChangeDialog = false }) { Text("Cancel") }
            }
        )
    }
}
