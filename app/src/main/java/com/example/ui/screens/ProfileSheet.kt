package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.UserProfileRecord
import com.example.data.seed.LocalizedCopy
import com.example.ui.components.GlassAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.OnForestSecondary
import com.example.ui.theme.PlatinumInk
import com.example.ui.theme.PlatinumPillFill
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.fontFamilyForScript

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSheet(
    uiLanguage: AppLanguage,
    userProfile: UserProfileRecord,
    cloudUserEmail: String?,
    cloudSyncBusy: Boolean,
    cloudSyncStatus: String?,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveProfile: (UserProfileRecord) -> Unit,
    onConnectFirebaseCloud: (Activity) -> Unit,
    onDisconnectFirebaseCloud: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val activity = context as? Activity
    val scriptFont = fontFamilyForScript(uiLanguage.code)

    var fullName by remember(userProfile) { mutableStateOf(userProfile.fullName) }
    var village by remember(userProfile) { mutableStateOf(userProfile.village) }
    var district by remember(userProfile) { mutableStateOf(userProfile.district) }
    var aadhaarNumber by remember(userProfile) { mutableStateOf(userProfile.aadhaarNumber) }
    var showFullAadhaar by remember { mutableStateOf(false) }
    var aadhaarMobile by remember(userProfile) { mutableStateOf(userProfile.aadhaarLinkedMobile) }
    var insuranceProvider by remember(userProfile) { mutableStateOf(userProfile.insuranceProvider) }
    var policyType by remember(userProfile) { mutableStateOf(userProfile.policyType) }
    var policyNumber by remember(userProfile) { mutableStateOf(userProfile.policyNumber) }

    GlassAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Floating Liquid Glass Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("profile_back_button")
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
                    text = LocalizedCopy.profileTitle(uiLanguage),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = scriptFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = IceWhiteText,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Personal & Aadhaar-Linked Identity Details
                GlassCard(cornerRadius = 20.dp, elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Badge, contentDescription = null, tint = RoyalBluePrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                LocalizedCopy.personalAadhaarHeader(uiLanguage),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = scriptFont,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text(LocalizedCopy.fullNameLabel(uiLanguage), fontFamily = scriptFont) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = village,
                                onValueChange = { village = it },
                                label = { Text(LocalizedCopy.villageLabel(uiLanguage), fontFamily = scriptFont) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = district,
                                onValueChange = { district = it },
                                label = { Text(LocalizedCopy.districtLabel(uiLanguage), fontFamily = scriptFont) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = aadhaarNumber,
                            onValueChange = { input -> aadhaarNumber = input.filter { it.isDigit() }.take(12) },
                            label = { Text(LocalizedCopy.aadhaarLabel(uiLanguage), fontFamily = scriptFont) },
                            supportingText = {
                                Text(
                                    LocalizedCopy.aadhaarMaskedHint(
                                        uiLanguage,
                                        UserProfileRecord(aadhaarNumber = aadhaarNumber).maskedAadhaar()
                                    ),
                                    fontFamily = scriptFont
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = if (showFullAadhaar) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showFullAadhaar = !showFullAadhaar }) {
                                    Icon(
                                        if (showFullAadhaar) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Toggle Aadhaar visibility"
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_aadhaar_input")
                        )

                        OutlinedTextField(
                            value = aadhaarMobile,
                            onValueChange = { input -> aadhaarMobile = input.filter { it.isDigit() }.take(10) },
                            label = { Text(LocalizedCopy.aadhaarMobileLabel(uiLanguage), fontFamily = scriptFont) },
                            leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_mobile_input")
                        )
                    }
                }

                // Insurance Provider & Policy Details
                GlassCard(cornerRadius = 20.dp, elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Policy, contentDescription = null, tint = ForestSecondary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                LocalizedCopy.insurancePolicyHeader(uiLanguage),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = scriptFont,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        OutlinedTextField(
                            value = insuranceProvider,
                            onValueChange = { insuranceProvider = it },
                            label = { Text(LocalizedCopy.insuranceProviderLabel(uiLanguage), fontFamily = scriptFont) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_provider_input")
                        )
                        OutlinedTextField(
                            value = policyType,
                            onValueChange = { policyType = it },
                            label = { Text(LocalizedCopy.policyTypeLabel(uiLanguage), fontFamily = scriptFont) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_policy_type_input")
                        )
                        OutlinedTextField(
                            value = policyNumber,
                            onValueChange = { policyNumber = it },
                            label = { Text(LocalizedCopy.policyNumberLabel(uiLanguage), fontFamily = scriptFont) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_policy_number_input")
                        )

                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                onSaveProfile(
                                    UserProfileRecord(
                                        fullName = fullName,
                                        village = village,
                                        district = district,
                                        aadhaarNumber = aadhaarNumber,
                                        aadhaarLinkedMobile = aadhaarMobile,
                                        insuranceProvider = insuranceProvider,
                                        policyType = policyType,
                                        policyNumber = policyNumber
                                    )
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PlatinumPillFill,
                                contentColor = PlatinumInk
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_profile_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                LocalizedCopy.saveDetailsLabel(uiLanguage),
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Quick Language Switch Inside Profile
                GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            LocalizedCopy.chooseLanguageHeader(uiLanguage),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = scriptFont,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = uiLanguage == lang,
                                    onClick = { onSelectLanguage(lang) },
                                    modifier = Modifier.testTag("profile_lang_chip_${lang.code.lowercase()}"),
                                    label = {
                                        Text(
                                            "${lang.nativeName} (${lang.code})",
                                            fontFamily = fontFamilyForScript(lang.code)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Optional Firebase Cloud Sync (Zero Login Required at Startup!)
                GlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("firebase_cloud_sync_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (cloudUserEmail != null) Icons.Filled.CloudDone else Icons.Filled.CloudUpload,
                                contentDescription = null,
                                tint = ForestSecondary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                LocalizedCopy.firebaseSyncHeader(uiLanguage),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = scriptFont,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Text(
                            if (cloudUserEmail != null) {
                                "${LocalizedCopy.firebaseSyncHeader(uiLanguage)}: $cloudUserEmail"
                            } else {
                                LocalizedCopy.firebaseOfflineDesc(uiLanguage)
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = scriptFont),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!cloudSyncStatus.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = cloudSyncStatus,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { if (activity != null) onConnectFirebaseCloud(activity) },
                                enabled = !cloudSyncBusy && activity != null,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForestSecondary,
                                    contentColor = OnForestSecondary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("connect_firebase_sync_button")
                            ) {
                                if (cloudSyncBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = OnForestSecondary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    LocalizedCopy.connectFirebaseButtonLabel(uiLanguage, cloudUserEmail != null),
                                    fontFamily = scriptFont,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (cloudUserEmail != null) {
                                OutlinedButton(
                                    onClick = onDisconnectFirebaseCloud,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(LocalizedCopy.disconnectLabel(uiLanguage), fontFamily = scriptFont)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
