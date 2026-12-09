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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AuditLogEntry
import com.example.data.model.CaseStatus
import com.example.data.model.ClaimCase
import com.example.data.model.TaskStatus
import com.example.data.model.WorkflowTask
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.UrgentCrimson
import com.example.ui.theme.UrgentCrimsonContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HelperDashboardScreen(
    helperLoggedIn: Boolean,
    cases: List<ClaimCase>,
    tasks: List<WorkflowTask>,
    auditLogs: List<AuditLogEntry>,
    onLoginHelper: (String, String) -> Boolean,
    onLogoutStaff: () -> Unit,
    onOpenCase: (String) -> Unit,
    onApproveLostPhoneNumberChange: (WorkflowTask, String) -> Unit,
    onCompleteHelperTask: (WorkflowTask) -> Unit
) {
    if (!helperLoggedIn) {
        StaffPinLoginCard(
            title = "NGO Helper Dashboard Login",
            subtitle = "Demo Helper: helper@prashantibima.org • PIN: 1234",
            demoEmail = "helper@prashantibima.org",
            demoPin = "1234",
            onLogin = onLoginHelper
        )
        return
    }

    var statusFilter by remember { mutableStateOf("ACTIVE") }
    val newMobileByTask = remember { mutableStateOf(mapOf<String, String>()) }

    val sortedCases = remember(cases, statusFilter) {
        val base = when (statusFilter) {
            "ALL" -> cases
            "ACTIVE" -> cases.filter { CaseStatus.fromName(it.status).isActive() }
            "REVIEW" -> cases.filter { it.status == CaseStatus.HELPER_REVIEW.name || it.status == CaseStatus.READY_TO_PRINT.name }
            "CLOSED" -> cases.filter { CaseStatus.fromName(it.status).isTerminal() || it.status == CaseStatus.SUBMITTED.name }
            else -> cases
        }
        base.sortedWith(
            compareBy<ClaimCase> {
                if ("URGENT" in it.deadlineLabel || "WARNING" in it.deadlineLabel) 0 else 1
            }.thenBy {
                if (it.deadlineEpochMs > 0L) it.deadlineEpochMs else Long.MAX_VALUE
            }
        )
    }

    val helperTasks = remember(tasks) {
        tasks.filter { it.assignedRole == "HELPER" && it.status != TaskStatus.COMPLETED.name }
    }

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
                Column {
                    Text("NGO Helper Dashboard", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Logged in: Meera Reddy (helper@prashantibima.org)", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedButton(onClick = onLogoutStaff, modifier = Modifier.testTag("helper_logout_button")) {
                    Text("Lock Helper")
                }
            }

            Spacer(Modifier.height(12.dp))

            // Open Helper Tasks Queue (Lost phone, Lockouts, Unverified intakes, Scheme K)
            Text("Open Helper Tasks (${helperTasks.size})", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            if (helperTasks.isEmpty()) {
                Text("No pending helper tasks.", style = MaterialTheme.typography.bodyMedium)
            } else {
                helperTasks.forEach { task ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (task.priorityUrgent) UrgentCrimsonContainer else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("helper_task_card_${task.taskType}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("${task.title} [${task.taskType}]", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(task.description, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(8.dp))

                            if (task.taskType == "HELPER_LOST_PHONE") {
                                val draftPhone = newMobileByTask.value[task.id] ?: task.newMobileRequested
                                OutlinedTextField(
                                    value = draftPhone,
                                    onValueChange = { value ->
                                        newMobileByTask.value = newMobileByTask.value + (task.id to value)
                                    },
                                    label = { Text("New Verified 10-Digit Mobile") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                Button(
                                    onClick = { onApproveLostPhoneNumberChange(task, draftPhone) },
                                    modifier = Modifier.testTag("approve_lost_phone_button")
                                ) {
                                    Text("In-Person Verified: Update Mobile")
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (task.caseId.isNotBlank()) {
                                        OutlinedButton(onClick = { onOpenCase(task.caseId) }) {
                                            Text("Open Case")
                                        }
                                    }
                                    Button(onClick = { onCompleteHelperTask(task) }) {
                                        Text("Mark Done")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            // Urgency-Sorted Claim Cases Queue
            Text("Claim Cases Queue (Urgency-Sorted)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "ACTIVE" to "Active",
                    "REVIEW" to "Review / Ready",
                    "CLOSED" to "Submitted / Closed",
                    "ALL" to "All (${cases.size})"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { statusFilter = key },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            sortedCases.forEach { c ->
                val isUrgent = "URGENT" in c.deadlineLabel || "WARNING" in c.deadlineLabel
                Card(
                    onClick = { onOpenCase(c.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUrgent) UrgentCrimsonContainer else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("helper_case_card_${c.caseNumber}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${c.caseNumber} • ${c.claimantName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Surface(
                                color = if (c.helperApproved) ForestSecondary else MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = c.status,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (c.helperApproved) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(c.claimType, style = MaterialTheme.typography.bodyMedium)
                        if (c.duplicateWarning.isNotBlank()) {
                            Text(c.duplicateWarning, style = MaterialTheme.typography.labelMedium, color = UrgentCrimson)
                        }
                        Text(c.deadlineLabel, style = MaterialTheme.typography.labelMedium, color = if (isUrgent) UrgentCrimson else MaterialTheme.colorScheme.secondary)
                        val missingCount = c.documentStatuses.values.count { it == "MISSING" }
                        Text(
                            "Docs missing: $missingCount • Approved for PDF: ${if (c.helperApproved) "YES" else "NO (DRAFT)"}",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Audit Log (${auditLogs.size} events)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            auditLogs.take(12).forEach { log ->
                Text(
                    "• [${log.timestampLabel}] ${log.actor}: ${log.action} — ${log.summary}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun StaffPinLoginCard(
    title: String,
    subtitle: String,
    demoEmail: String,
    demoPin: String,
    onLogin: (String, String) -> Boolean
) {
    var email by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                }
                Spacer(Modifier.height(6.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Staff Email") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_email_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("4-Digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_pin_input")
                )
                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (!onLogin(email, pin)) {
                            error = "Invalid email or PIN. Use $demoEmail / PIN $demoPin."
                        } else {
                            error = null
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("staff_login_submit_button")
                ) {
                    Icon(Icons.Filled.SupportAgent, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Unlock Staff Screen")
                }

                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        email = demoEmail
                        pin = demoPin
                        onLogin(demoEmail, demoPin)
                    },
                    modifier = Modifier
                        .align(Alignment.End)
                        .testTag("staff_quick_fill_button")
                ) {
                    Text("Quick-Fill & Login (Judge Demo)")
                }

                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
