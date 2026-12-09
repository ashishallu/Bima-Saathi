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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DemoSmsMessage
import com.example.data.model.ReminderCallItem
import com.example.data.seed.DemoSeedData
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.UrgentCrimson
import com.example.ui.theme.UrgentCrimsonContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DemoSmsInboxScreen(
    smsMessages: List<DemoSmsMessage>,
    reminderCalls: List<ReminderCallItem>,
    simulatedNowEpochMs: Long,
    onMarkRead: (DemoSmsMessage) -> Unit,
    onSimulateDateOffset: (Int) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }

    val filteredSms = remember(smsMessages, selectedFilter) {
        when (selectedFilter) {
            "ALL" -> smsMessages
            "CALLS" -> emptyList()
            else -> smsMessages.filter { it.category == selectedFilter }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
            Text("Demo SMS Inbox & Reminders", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "Simulated Date: ${DemoSeedData.formatIsoDate(simulatedNowEpochMs)} • OTPs are sent ONLY to the registered mobile number.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "ALL" to "All SMS",
                    "OTP" to "OTPs",
                    "RENEWAL_REMINDER" to "Renewals",
                    "DEADLINE_REMINDER" to "Deadlines",
                    "CALLS" to "Reminder Calls (${reminderCalls.size})"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("sms_filter_$key")
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistChip(onClick = { onSimulateDateOffset(1) }, label = { Text("+1 Day") })
                AssistChip(onClick = { onSimulateDateOffset(6) }, label = { Text("+6 Days") })
                AssistChip(onClick = { onSimulateDateOffset(29) }, label = { Text("+29 Days") })
                AssistChip(onClick = { onSimulateDateOffset(0) }, label = { Text("Reset Today") })
            }

            Spacer(Modifier.height(10.dp))

            if (selectedFilter == "CALLS") {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(reminderCalls, key = { it.id }) { rem ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("${rem.targetName} • ${rem.mobile} (${rem.language.code})", style = MaterialTheme.typography.titleMedium)
                                Text(rem.reason, style = MaterialTheme.typography.bodyMedium)
                                Text(rem.urgencyLabel, style = MaterialTheme.typography.labelLarge, color = UrgentCrimson)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredSms, key = { it.id }) { sms ->
                        val isOtp = sms.category == "OTP"
                        val expired = isOtp && sms.expiresAtEpochMs > 0L && simulatedNowEpochMs > sms.expiresAtEpochMs
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isOtp) MaterialTheme.colorScheme.primaryContainer
                                else if (sms.category == "DEADLINE_REMINDER") UrgentCrimsonContainer
                                else MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sms_card_${sms.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(sms.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            "To: ${sms.recipientMobile}",
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(sms.body, style = MaterialTheme.typography.bodyMedium)
                                if (isOtp && sms.otpCode.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (expired) "OTP ${sms.otpCode} (EXPIRED)" else "OTP Code: ${sms.otpCode} (Valid 5 min)",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = if (expired) UrgentCrimson else ForestSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Date: ${sms.simulatedDateLabel} • ${sms.category}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    if (!sms.readFlag) {
                                        TextButton(onClick = { onMarkRead(sms) }) {
                                            Text("Mark Read")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
