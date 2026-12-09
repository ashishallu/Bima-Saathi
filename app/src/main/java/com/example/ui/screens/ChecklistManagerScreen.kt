package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.GroundedCheckResult
import com.example.data.model.ChecklistRecord
import com.example.data.model.VerificationStatus
import com.example.ui.AiTaskState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.UrgentCrimson
import com.example.ui.theme.VerifiedGreenContainer
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChecklistManagerScreen(
    checklists: List<ChecklistRecord>,
    groundedCheckState: AiTaskState<GroundedCheckResult>,
    onVerifyViaGoogleSearch: (ChecklistRecord) -> Unit,
    onClearGroundedCheck: () -> Unit,
    onToggleVerified: (ChecklistRecord) -> Unit,
    onSaveChecklist: (ChecklistRecord) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var editingChecklist by remember { mutableStateOf<ChecklistRecord?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 860.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Scheme Checklists (A–K)", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text("All seeded items start NEEDS_CONFIRMATION. Helpers can verify via Google Search or add/edit schemes without code.", style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = {
                        editingChecklist = ChecklistRecord(
                            id = "chk_${UUID.randomUUID().toString().take(6)}",
                            schemeCode = "L",
                            schemeName = "New State Relief Scheme",
                            claimType = "Custom Scheme Intake",
                            category = "OTHER",
                            questions = listOf("What happened and when?"),
                            mandatoryDocs = listOf("Scheme card", "Identity proof"),
                            deadlineRule = "Confirm deadline with helper",
                            submissionChannel = "State Nodal Office",
                            verificationStatus = VerificationStatus.NEEDS_CONFIRMATION.name
                        )
                    },
                    modifier = Modifier.testTag("add_checklist_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Scheme")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Grounded Search Result Card
            when (groundedCheckState) {
                is AiTaskState.Idle -> {}
                is AiTaskState.Loading -> {
                    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator()
                            Spacer(Modifier.width(12.dp))
                            Text("Verifying scheme guidelines via Google Search grounding...")
                        }
                    }
                }
                is AiTaskState.Error -> {
                    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Search check error: ${groundedCheckState.message}", color = UrgentCrimson)
                            TextButton(onClick = onClearGroundedCheck) { Text("Dismiss") }
                        }
                    }
                }
                is AiTaskState.Success -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Google Search Grounded Verification", style = MaterialTheme.typography.titleMedium, color = ForestSecondary)
                            Spacer(Modifier.height(4.dp))
                            Text(groundedCheckState.data.summary, style = MaterialTheme.typography.bodyMedium)
                            if (groundedCheckState.data.sources.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Sources:", fontWeight = FontWeight.Bold)
                                groundedCheckState.data.sources.forEach { (title, url) ->
                                    TextButton(onClick = { try { uriHandler.openUri(url) } catch (_: Exception) {} }) {
                                        Text("$title ($url)")
                                    }
                                }
                            }
                            TextButton(onClick = onClearGroundedCheck) { Text("Close Verification Card") }
                        }
                    }
                }
            }

            checklists.forEach { chk ->
                val isVerified = chk.verificationStatus == VerificationStatus.VERIFIED.name
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag("checklist_card_${chk.schemeCode}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${chk.schemeCode}. ${chk.schemeName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Surface(
                                color = if (isVerified) VerifiedGreenContainer else AmberWarningContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = chk.verificationStatus,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isVerified) ForestSecondary else AmberWarning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text("${chk.claimType} • Category: ${chk.category}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(4.dp))
                        Text("Deadline: ${chk.deadlineRule}", style = MaterialTheme.typography.bodyMedium)
                        Text("Mandatory Docs: ${chk.mandatoryDocs.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                        if (chk.conditionalDocs.isNotEmpty()) {
                            Text("Conditional Docs: ${chk.conditionalDocs.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text("Channel: ${chk.submissionChannel}", style = MaterialTheme.typography.labelMedium)
                        Text("Source: ${chk.sourceName} ${chk.sourceUrl}", style = MaterialTheme.typography.labelMedium)

                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onVerifyViaGoogleSearch(chk) },
                                modifier = Modifier.testTag("verify_search_${chk.schemeCode}")
                            ) {
                                Icon(Icons.Filled.Public, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Verify via Search")
                            }
                            Button(
                                onClick = { onToggleVerified(chk) },
                                modifier = Modifier.testTag("toggle_verified_${chk.schemeCode}")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isVerified) "Mark Needs Check" else "Mark Verified")
                            }
                            OutlinedButton(
                                onClick = { editingChecklist = chk },
                                modifier = Modifier.testTag("edit_checklist_${chk.schemeCode}")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    editingChecklist?.let { draft ->
        var code by remember(draft) { mutableStateOf(draft.schemeCode) }
        var name by remember(draft) { mutableStateOf(draft.schemeName) }
        var type by remember(draft) { mutableStateOf(draft.claimType) }
        var docs by remember(draft) { mutableStateOf(draft.mandatoryDocs.joinToString(", ")) }
        var deadline by remember(draft) { mutableStateOf(draft.deadlineRule) }
        var sourceUrl by remember(draft) { mutableStateOf(draft.sourceUrl) }

        AlertDialog(
            onDismissRequest = { editingChecklist = null },
            title = { Text("Save Scheme Checklist") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Scheme Code") })
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Scheme Name") })
                    OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text("Claim Type") })
                    OutlinedTextField(value = docs, onValueChange = { docs = it }, label = { Text("Mandatory Docs (comma-separated)") })
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Deadline Rule") })
                    OutlinedTextField(value = sourceUrl, onValueChange = { sourceUrl = it }, label = { Text("Official Source URL") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveChecklist(
                        draft.copy(
                            schemeCode = code.trim(),
                            schemeName = name.trim(),
                            claimType = type.trim(),
                            mandatoryDocs = docs.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            deadlineRule = deadline.trim(),
                            sourceUrl = sourceUrl.trim()
                        )
                    )
                    editingChecklist = null
                }) { Text("Save Checklist") }
            },
            dismissButton = { TextButton(onClick = { editingChecklist = null }) { Text("Cancel") } }
        )
    }
}
