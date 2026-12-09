package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.fontFamilyForScript

/**
 * First-launch 6-language selection screen modeled closely after the reference UI:
 * Royal-blue header bar, frosted glass language radio cards with regional monuments
 * (Hindi, Telugu, Tamil, English, Marathi, Kannada), and bottom Continue button.
 */
@Composable
fun LanguageSelectionScreen(
    initialSelected: AppLanguage = AppLanguage.EN,
    onContinue: (AppLanguage) -> Unit
) {
    var selectedLanguage by remember { mutableStateOf(initialSelected) }
    val activeFont = fontFamilyForScript(selectedLanguage.code)

    GlassAmbientBackground {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Royal Blue Top Header Band matching the attached visual style
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1565C0), Color(0xFF1E75D8))
                        )
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Column(modifier = Modifier.widthIn(max = 600.dp)) {
                    Text(
                        text = LocalizedCopy.chooseLanguageHeader(selectedLanguage),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = activeFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp
                        ),
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${LocalizedCopy.homeTitle(selectedLanguage)} • ${LocalizedCopy.ngoName(selectedLanguage)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = activeFont),
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            // Scrollable Language List
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose Language",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                // Exact ordered languages: Hindi, Telugu, Tamil, English, Marathi, Kannada
                AppLanguage.entries.forEach { lang ->
                    val isSelected = selectedLanguage == lang
                    val cardFont = fontFamilyForScript(lang.code)

                    GlassCard(
                        cornerRadius = 16.dp,
                        elevated = isSelected,
                        onClick = { selectedLanguage = lang },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("first_lang_card_${lang.code.lowercase()}")
                    ) {
                        Surface(
                            color = if (isSelected) RoyalBluePrimary.copy(alpha = 0.08f) else Color.Transparent,
                            border = if (isSelected) BorderStroke(1.8.dp, RoyalBluePrimary) else null,
                            shape = RoundedCornerShape(16.dp),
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
                                        selectedColor = RoyalBluePrimary,
                                        unselectedColor = MaterialTheme.colorScheme.outline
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
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                MonumentSilhouette(
                                    language = lang,
                                    tint = if (isSelected) {
                                        RoyalBluePrimary.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Pinned Continue Button
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = { onContinue(selectedLanguage) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalBluePrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .height(54.dp)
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
}
