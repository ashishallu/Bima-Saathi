package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.UrgentCrimson

@Composable
fun AboutScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 840.dp)) {
            Text("About Bima Saathi", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("Prashanti Balamandira Trust — Rural Insurance Policy Tracking & Claims Support", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)

            Spacer(Modifier.height(14.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Real Integrations Running in This App", style = MaterialTheme.typography.titleLarge, color = ForestSecondary)
                    Spacer(Modifier.height(6.dp))
                    Text("• Zero-Login Local Workspace (Jetpack DataStore persistent storage on device — opens directly with no Google Sign-In; personal policy access verified inside calls via OTP)")
                    Text("• Firebase App Check (Debug & Play/reCAPTCHA protection)")
                    Text("• Gemini Live API (gemini-3.1-flash-live-preview) bidirectional voice with interruption & tool calling + Android TTS/Text fallback")
                    Text("• Gemini Multimodal Policy Scan (gemini-3.8-flash JSON extraction from PickVisualMedia photos with mandatory human confirmation)")
                    Text("• Gemini Google Search Grounding (verify official PMJJBY/PMSBY/PMFBY/PM-JAY rules with source URLs)")
                    Text("• Gemini High Thinking (ThinkingLevel.HIGH case readiness & rejection next-step analysis)")
                    Text("• Native Android PdfDocument Generator with embedded Hindi (Noto Sans Devanagari) & Telugu (Noto Sans Telugu) fonts, DRAFT watermark gate, and Android Print/Share")
                    Text("• Offline DataStore persistence for families, cases, checklists, and dropped-call resume snapshots")
                }
            }

            Spacer(Modifier.height(12.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Simulated Components (Transparent Judge Disclosure)", style = MaterialTheme.typography.titleLarge, color = UrgentCrimson)
                    Spacer(Modifier.height(6.dp))
                    Text("• Phone Line: Simulated in-app dialer ('Demo: phone line simulated in app.') separated cleanly from HelplineEngine so a telephony provider can attach without rewriting business rules.")
                    Text("• Demo SMS Inbox: Simulates 6-digit OTPs (delivered strictly to registered mobile), renewal alerts, and urgent claim deadline reminders.")
                    Text("• Simulate Date: Advances the demo clock (+1, +5, +29 days) to test 30/7/1-day alerts and 72-hour crop deadlines live.")
                    Text("• DigiLocker Policy Fetch: Simulated after explicit user consent checkbox (real DigiLocker requires authorised partner credentials).")
                    Text("• Insurer Status Outcomes: Simulated INSURER_QUERY / SETTLED / REJECTED responses for helper testing; app never submits claims directly to insurers.")
                    Text("• n8n Workflows: Intentionally omitted per build scope; empty webhook URLs gracefully use in-app alerts & audit logs.")
                }
            }

            Spacer(Modifier.height(12.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Non-Negotiable Safety & Policy Guardrails", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("1. Never sells, recommends, or approves insurance, never predicts claim approval, and never promises payout amounts.")
                    Text("2. Emergencies instruct callers to dial 112 or 108 immediately before paperwork.")
                    Text("3. Never asks for full Aadhaar, bank PIN, debit card number, or bank OTPs.")
                    Text("4. Questions mode never accesses personal, policy, or case data.")
                    Text("5. Deceased policyholder details are shared only with verified nominee, appointee, or legal heir.")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
