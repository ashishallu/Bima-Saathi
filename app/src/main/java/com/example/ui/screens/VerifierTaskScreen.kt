package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.TaskStatus
import com.example.data.model.WorkflowTask
import com.example.data.seed.DemoSeedData
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.UrgentCrimsonContainer

@Composable
fun VerifierTaskScreen(
    verifierLoggedIn: Boolean,
    tasks: List<WorkflowTask>,
    simulatedNowEpochMs: Long,
    onLoginVerifier: (String, String) -> Boolean,
    onLogoutStaff: () -> Unit,
    onAcceptVisit: (WorkflowTask, String) -> Unit,
    onSubmitReport: (WorkflowTask, String, String, String, String) -> Unit
) {
    if (!verifierLoggedIn) {
        StaffPinLoginCard(
            title = "Verifier Login (Vet / Doctor / Surveyor)",
            subtitle = "Demo Vet: vet@prashantibima.org • PIN: 5678",
            demoEmail = "vet@prashantibima.org",
            demoPin = "5678",
            onLogin = onLoginVerifier
        )
        return
    }

    val verifierTasks = remember(tasks) {
        tasks.filter { it.assignedRole == "VERIFIER" }
    }

    var schedulingTask by remember { mutableStateOf<WorkflowTask?>(null) }
    var reportingTask by remember { mutableStateOf<WorkflowTask?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 840.dp)) {
            Image(
                painter = painterResource(id = R.drawable.img_livestock_crop),
                contentDescription = "Rural veterinary and crop field inspection",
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
                Column {
                    Text("Field Verifier Tasks", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text("Dr. Kavita Sharma • Privacy Rule: only task-needed details shown", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedButton(onClick = onLogoutStaff, modifier = Modifier.testTag("verifier_logout_button")) {
                    Text("Lock Verifier")
                }
            }

            Spacer(Modifier.height(12.dp))

            if (verifierTasks.isEmpty()) {
                Text("No verification tasks assigned.", style = MaterialTheme.typography.bodyLarge)
            } else {
                verifierTasks.forEach { task ->
                    val isDone = task.status == TaskStatus.COMPLETED.name
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (!isDone && task.priorityUrgent) UrgentCrimsonContainer else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("verifier_task_${task.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(task.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Surface(
                                    color = if (isDone) ForestSecondary else MaterialTheme.colorScheme.primaryContainer,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        task.status,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isDone) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(task.description, style = MaterialTheme.typography.bodyMedium)
                            if (task.visitTime.isNotBlank()) {
                                Text("Scheduled Visit: ${task.visitTime}", style = MaterialTheme.typography.labelLarge, color = ForestSecondary)
                            }
                            if (task.observations.isNotBlank()) {
                                Text("Report Date: ${task.reportDate} • Finding/Time: ${task.timeOfDeath}", style = MaterialTheme.typography.bodyMedium)
                                Text("Observations: ${task.observations} (File: ${task.reportAttachedName})", style = MaterialTheme.typography.bodyMedium)
                            }

                            if (!isDone) {
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { schedulingTask = task },
                                        modifier = Modifier.testTag("verifier_schedule_${task.id}")
                                    ) {
                                        Icon(Icons.Filled.Schedule, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Accept & Visit Time")
                                    }
                                    Button(
                                        onClick = { reportingTask = task },
                                        colors = ButtonDefaults.buttonColors(containerColor = ForestSecondary),
                                        modifier = Modifier.testTag("verifier_submit_report_${task.id}")
                                    ) {
                                        Icon(Icons.Filled.AssignmentTurnedIn, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Submit Report")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    schedulingTask?.let { task ->
        var visitTime by remember { mutableStateOf("Today 02:30 PM") }
        AlertDialog(
            onDismissRequest = { schedulingTask = null },
            title = { Text("Accept & Schedule Field Visit") },
            text = {
                OutlinedTextField(
                    value = visitTime,
                    onValueChange = { visitTime = it },
                    label = { Text("Expected Visit Time") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onAcceptVisit(task, visitTime)
                    schedulingTask = null
                }) { Text("Confirm Visit") }
            },
            dismissButton = {
                TextButton(onClick = { schedulingTask = null }) { Text("Cancel") }
            }
        )
    }

    reportingTask?.let { task ->
        var reportDate by remember { mutableStateOf(DemoSeedData.formatIsoDate(simulatedNowEpochMs)) }
        var timeOfDeath by remember { mutableStateOf("06:15 AM") }
        var observations by remember { mutableStateOf("Post-mortem completed; ear tag #NL-4421 verified intact in situ.") }
        var fileName by remember { mutableStateOf("vet_postmortem_NL4421.pdf") }

        AlertDialog(
            onDismissRequest = { reportingTask = null },
            title = { Text("Submit Verification Report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reportDate, onValueChange = { reportDate = it }, label = { Text("Report Date") })
                    OutlinedTextField(value = timeOfDeath, onValueChange = { timeOfDeath = it }, label = { Text("Time of Death / Key Finding") })
                    OutlinedTextField(value = observations, onValueChange = { observations = it }, label = { Text("Observations") })
                    OutlinedTextField(value = fileName, onValueChange = { fileName = it }, label = { Text("Attachment Filename") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReport(task, reportDate, timeOfDeath, observations, fileName)
                    reportingTask = null
                }) { Text("Submit Report") }
            },
            dismissButton = {
                TextButton(onClick = { reportingTask = null }) { Text("Cancel") }
            }
        )
    }
}
