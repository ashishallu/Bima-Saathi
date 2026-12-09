package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.seed.LocalizedCopy
import com.example.ui.components.GlassAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.MonumentSilhouette
import com.example.ui.theme.CoolSilverText
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.PeriwinkleAccent
import com.example.ui.theme.PlatinumInk
import com.example.ui.theme.PlatinumPillFill
import com.example.ui.theme.fontFamilyForScript

/**
 * First-launch 6-language onboarding screen styled in the cohesive Industrial Dark Liquid Glass theme.
 */
@Composable
fun LanguageSelectionScreen(
    initialSelected: AppLanguage = AppLanguage.EN,
    onContinue: (AppLanguage) -> Unit
) {
    var selectedLanguage by remember { mutableStateOf(initialSelected) }
    val activeFont = fontFamilyForScript(selectedLanguage.code)

    GlassAmbientBackground(orbCenterYFraction = 0.40f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Editorial Dark Liquid Glass Header
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    text = LocalizedCopy.chooseLanguageHeader(selectedLanguage),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = activeFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp
                    ),
                    color = IceWhiteText
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${LocalizedCopy.homeTitle(selectedLanguage)} • ${LocalizedCopy.ngoName(selectedLanguage)}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = activeFont,
                        fontWeight = FontWeight.Medium
                    ),
                    color = PeriwinkleAccent
                )
            }

            // Scrollable Smoked-Glass Language Radio Cards
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppLanguage.entries.forEach { lang ->
                    val isSelected = selectedLanguage == lang
                    val cardFont = fontFamilyForScript(lang.code)

                    GlassCard(
                        cornerRadius = 20.dp,
                        elevated = isSelected,
                        onClick = { selectedLanguage = lang },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("first_lang_card_${lang.code.lowercase()}")
                    ) {
                        Surface(
                            color = if (isSelected) PeriwinkleAccent.copy(alpha = 0.14f) else Color.Transparent,
                            border = if (isSelected) BorderStroke(1.5.dp, PeriwinkleAccent.copy(alpha = 0.85f)) else null,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedLanguage = lang },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = PeriwinkleAccent,
                                        unselectedColor = CoolSilverText.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier.testTag("first_lang_radio_${lang.code.lowercase()}")
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lang.nativeName,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = cardFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp
                                        ),
                                        color = IceWhiteText
                                    )
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CoolSilverText
                                    )
                                }
                                MonumentSilhouette(
                                    language = lang,
                                    tint = if (isSelected) {
                                        PeriwinkleAccent.copy(alpha = 0.55f)
                                    } else {
                                        Color.White.copy(alpha = 0.22f)
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // Bottom Floating Pearl-White Pill Continue CTA
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = { onContinue(selectedLanguage) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PlatinumPillFill,
                        contentColor = PlatinumInk
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("language_continue_button")
                ) {
                    Text(
                        text = LocalizedCopy.continueLabel(selectedLanguage),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = activeFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    )
                }
            }
        }
    }
}
