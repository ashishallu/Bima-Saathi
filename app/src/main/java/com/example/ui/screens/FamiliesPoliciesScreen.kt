package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.ExtractedPolicyDraft
import com.example.data.model.FamilyRecord
import com.example.data.model.PolicyRecord
import com.example.ui.AiTaskState
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.UrgentCrimson

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamiliesPoliciesScreen(
    families: List<FamilyRecord>,
    policies: List<PolicyRecord>,
    extractionState: AiTaskState<ExtractedPolicyDraft>,
    duplicatePolicyLetter: String?,
    onAddFamily: (String, String, String, String, String, AppLanguage, String, String) -> Unit,
    onDeleteFamily: (String) -> Unit,
    onExtractPolicyUri: (android.content.Context, android.net.Uri) -> Unit,
    onClearExtraction: () -> Unit,
    onSaveConfirmedPolicy: (String, ExtractedPolicyDraft) -> Unit,
    onFetchDigiLockerSimulated: (FamilyRecord) -> Unit,
    onGenerateDuplicateLetter: (FamilyRecord, PolicyRecord?) -> Unit,
    onClearDuplicateLetter: () -> Unit
) {
    val context = LocalContext.current
    var selectedFamilyId by remember(families) { mutableStateOf(families.firstOrNull()?.id ?: "") }
    var showAddFamilyDialog by remember { mutableStateOf(false) }
    var pendingDeleteFamily by remember { mutableStateOf<FamilyRecord?>(null) }
    var digiLockerConsent by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onExtractPolicyUri(context, uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 860.dp)) {
            Image(
                painter = painterResource(id = R.drawable.img_family_support),
                contentDescription = "Rural family receiving NGO policy document help",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Families & Saved Policies", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Button(
                    onClick = { showAddFamilyDialog = true },
                    modifier = Modifier.testTag("add_family_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Family")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Policy Photo AI Extract Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Upload Policy Photo (Zero-Permission Photo Picker + Gemini AI)", style = MaterialTheme.typography.titleMedium)
                    Text("AI reads insurer, policy #, dates & exclusions, then asks a person to confirm before saving.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("upload_policy_photo_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Policy Photo to Extract")
                    }
                    when (extractionState) {
                        is AiTaskState.Idle -> {}
                        is AiTaskState.Loading -> {
                            Spacer(Modifier.height(8.dp))
                            CircularProgressIndicator()
                        }
                        is AiTaskState.Error -> {
                            Spacer(Modifier.height(8.dp))
                            Text(extractionState.message, color = UrgentCrimson)
                        }
                        is AiTaskState.Success -> {
                            ConfirmExtractedPolicyCard(
                                draft = extractionState.data,
                                familyId = selectedFamilyId.ifBlank { families.firstOrNull()?.id ?: "" },
                                onConfirm = onSaveConfirmedPolicy,
                                onDismiss = onClearExtraction
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Family Selector & Cards
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                families.forEach { fam ->
                    FilterChip(
                        selected = fam.id == selectedFamilyId,
                        onClick = { selectedFamilyId = fam.id },
                        label = { Text("${fam.headName} (${fam.language})") }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            families.forEach { fam ->
                val famPolicies = policies.filter { it.familyId == fam.id }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag("family_card_${fam.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${fam.headName} (${fam.language})", style = MaterialTheme.typography.titleLarge)
                                Text("Village: ${fam.village}, ${fam.district} • DOB: ${fam.dob}", style = MaterialTheme.typography.bodyMedium)
                                Text("Registered Mobile: ${fam.registeredMobile} • Nominee: ${fam.nomineeName} (${fam.nomineeMobile})", style = MaterialTheme.typography.bodyMedium)
                                if (fam.deceasedFlag) Text("MARKED DECEASED (Nominee-restricted)", color = UrgentCrimson, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { pendingDeleteFamily = fam },
                                modifier = Modifier.testTag("delete_family_${fam.id}")
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete family data", tint = UrgentCrimson)
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text("Saved Policies (${famPolicies.size})", style = MaterialTheme.typography.titleMedium)
                        famPolicies.forEach { pol ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${pol.schemeName} (${pol.policyNumber})", fontWeight = FontWeight.Bold)
                                    Text("Insurer: ${pol.insurer} • Cover: ${pol.sumInsured}")
                                    Text("Valid: ${pol.startDate} to ${pol.endDate} • Confirmed: ${pol.humanConfirmed}")
                                    Text("Coverage: ${pol.coverageDetails}", style = MaterialTheme.typography.bodyMedium)
                                    if (pol.exclusions.isNotEmpty()) {
                                        Text("Exclusions: ${pol.exclusions.joinToString("; ")}", style = MaterialTheme.typography.labelMedium, color = UrgentCrimson)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        // Lost Policy Assistant
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = digiLockerConsent,
                                onCheckedChange = { digiLockerConsent = it },
                                modifier = Modifier.testTag("digilocker_consent_checkbox_${fam.id}")
                            )
                            Text("Explicit consent: allow simulated DigiLocker fetch", style = MaterialTheme.typography.bodyMedium)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = { onFetchDigiLockerSimulated(fam) },
                                enabled = digiLockerConsent,
                                colors = ButtonDefaults.buttonColors(containerColor = ForestSecondary),
                                modifier = Modifier.testTag("digilocker_fetch_${fam.id}")
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Fetch DigiLocker (Simulated)")
                            }
                            OutlinedButton(
                                onClick = { onGenerateDuplicateLetter(fam, famPolicies.firstOrNull()) },
                                modifier = Modifier.testTag("duplicate_letter_${fam.id}")
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Duplicate Policy Letter")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showAddFamilyDialog) {
        AddFamilyDialog(
            onDismiss = { showAddFamilyDialog = false },
            onSave = { name, village, dist, mob, dob, lang, nomName, nomMob ->
                onAddFamily(name, village, dist, mob, dob, lang, nomName, nomMob)
                showAddFamilyDialog = false
            }
        )
    }

    pendingDeleteFamily?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFamily = null },
            title = { Text("Delete Family Data?") },
            text = { Text("This deletes ${target.headName}, linked policies, cases, and tasks per family privacy request.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFamily(target.id)
                        pendingDeleteFamily = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UrgentCrimson)
                ) { Text("Delete Permanently") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFamily = null }) { Text("Cancel") }
            }
        )
    }

    duplicatePolicyLetter?.let { letter ->
        AlertDialog(
            onDismissRequest = onClearDuplicateLetter,
            title = { Text("Duplicate Policy Request Letter") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(letter, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Button(onClick = onClearDuplicateLetter) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ConfirmExtractedPolicyCard(
    draft: ExtractedPolicyDraft,
    familyId: String,
    onConfirm: (String, ExtractedPolicyDraft) -> Unit,
    onDismiss: () -> Unit
) {
    var insurer by remember(draft) { mutableStateOf(draft.insurer) }
    var schemeName by remember(draft) { mutableStateOf(draft.schemeName) }
    var policyNo by remember(draft) { mutableStateOf(draft.policyNumber) }
    var member by remember(draft) { mutableStateOf(draft.memberName) }
    var endDate by remember(draft) { mutableStateOf(draft.endDate) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Confirm Extracted Policy Details", style = MaterialTheme.typography.titleMedium, color = ForestSecondary)
            OutlinedTextField(value = insurer, onValueChange = { insurer = it }, label = { Text("Insurer") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = schemeName, onValueChange = { schemeName = it }, label = { Text("Scheme Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = policyNo, onValueChange = { policyNo = it }, label = { Text("Policy Number") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = member, onValueChange = { member = it }, label = { Text("Member Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("End Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    onConfirm(
                        familyId,
                        draft.copy(insurer = insurer, schemeName = schemeName, policyNumber = policyNo, memberName = member, endDate = endDate)
                    )
                }) { Text("Human Confirm & Save") }
                TextButton(onClick = onDismiss) { Text("Discard") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddFamilyDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, AppLanguage, String, String) -> Unit
) {
    var head by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("1980-01-01") }
    var lang by remember { mutableStateOf(AppLanguage.EN) }
    var nominee by remember { mutableStateOf("") }
    var nomineeMob by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Family") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = head, onValueChange = { head = it }, label = { Text("Head Name") })
                OutlinedTextField(value = village, onValueChange = { village = it }, label = { Text("Village") })
                OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") })
                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Registered 10-Digit Mobile") })
                OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("DOB (YYYY-MM-DD)") })
                OutlinedTextField(value = nominee, onValueChange = { nominee = it }, label = { Text("Nominee Name") })
                OutlinedTextField(value = nomineeMob, onValueChange = { nomineeMob = it }, label = { Text("Nominee Mobile") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach {
                        FilterChip(selected = lang == it, onClick = { lang = it }, label = { Text(it.code) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (head.isNotBlank() && mobile.filter { it.isDigit() }.length >= 10) {
                        onSave(head, village, district, mobile, dob, lang, nominee, nomineeMob)
                    }
                }
            ) { Text("Register") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
