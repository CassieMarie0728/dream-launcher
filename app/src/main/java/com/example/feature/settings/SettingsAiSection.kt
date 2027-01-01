package com.example.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ai.AiDreamedTheme
import com.example.core.ai.AiPersonalityHelper
import com.example.core.ai.AiPersonalityPreset
import com.example.core.ai.ChaosAiEngine
import com.example.core.ai.OpenRouterClient
import com.example.core.theme.GridConfig
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
internal fun SettingsAiEngineSection(
    grid: GridConfig,
    layoutStyle: String,
    onUpdateGrid: (GridConfig) -> Unit,
    onDreamTheme: (prompt: String, onResult: (Result<AiDreamedTheme>) -> Unit) -> Unit = { _, _ -> },
    onTestPersonality: (
        presetId: String,
        customInstructions: String,
        onResult: (Result<Pair<String, String>>) -> Unit
    ) -> Unit = { _, _, _ -> }
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val context = LocalContext.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"
    var showDreamerDialog by remember { mutableStateOf(false) }
    val diagnostics = remember(context, grid.openRouterApiKey) {
        ChaosAiEngine(appContext = context.applicationContext)
            .inspectDiagnostics(grid.openRouterApiKey)
    }

    SectionHeader(title = "CHAOS AI ENGINE & OPENROUTER FALLBACK", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            ToggleSetting(
                title = "ENABLE AI TRIAGE & THEME DREAMER",
                checked = grid.enableAiFeatures,
                onCheckedChange = { onUpdateGrid(grid.copy(enableAiFeatures = it)) }
            )

            Spacer(modifier = Modifier.height(8.dp))
            AiDiagnosticsBox(diagnostics = diagnostics)

            Spacer(modifier = Modifier.height(10.dp))
            Text("AI PROVIDER ARCHITECTURE", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))

            listOf(
                Triple("AUTO", "DUAL-CORE (RECOMMENDED)", "Gemini Free Tier primary -> OpenRouter Free models fallback on quota limit"),
                Triple("GEMINI_ONLY", "GEMINI FREE TIER ONLY", "Strictly Google AI Logic free tier (Hydrogen & Flash-Lite)"),
                Triple("OPENROUTER_ONLY", "OPENROUTER ONLY", "Route all launcher requests through OpenRouter free models")
            ).forEach { (modeId, title, desc) ->
                val isSelected = grid.aiProviderMode == modeId
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(CutCornerShape(8.dp))
                        .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.22f) else blackoutStyle.bgColor)
                        .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.6f), CutCornerShape(8.dp))
                        .clickable { onUpdateGrid(grid.copy(aiProviderMode = modeId)) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("ai_mode_$modeId"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, color = blackoutStyle.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            Text(desc, color = blackoutStyle.textMutedColor, fontSize = 9.sp)
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = blackoutStyle.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("OPENROUTER FREE FALLBACK MODEL", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))

            OpenRouterClient.FREE_MODELS.forEach { model ->
                val isSelected = grid.openRouterModelId == model.id
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .clip(CutCornerShape(6.dp))
                        .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.18f) else blackoutStyle.bgColor)
                        .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.45f), CutCornerShape(6.dp))
                        .clickable { onUpdateGrid(grid.copy(openRouterModelId = model.id)) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("openrouter_model_${model.displayName.take(8).lowercase()}"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(model.displayName, color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(model.description, color = blackoutStyle.textMutedColor, fontSize = 8.5.sp)
                        }
                        if (isSelected) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = blackoutStyle.accentColor, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
            Text(
                text = "If a selected model is retired or busy, Blackout automatically falls back to openrouter/free.",
                color = blackoutStyle.textMutedColor,
                fontSize = 8.5.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text("OPENROUTER API KEY", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))

            OutlinedTextField(
                value = grid.openRouterApiKey,
                onValueChange = { onUpdateGrid(grid.copy(openRouterApiKey = it)) },
                placeholder = { Text("sk-or-v1-... (optional, or inject via Secrets panel)", fontSize = 10.sp) },
                singleLine = true,
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Key, contentDescription = null, tint = blackoutStyle.accentColor, modifier = Modifier.size(16.dp))
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = blackoutStyle.textPrimaryColor,
                    unfocusedTextColor = blackoutStyle.textPrimaryColor,
                    focusedBorderColor = blackoutStyle.accentColor,
                    unfocusedBorderColor = GunmetalGray.copy(alpha = 0.6f),
                    focusedContainerColor = blackoutStyle.bgColor,
                    unfocusedContainerColor = blackoutStyle.bgColor
                ),
                shape = CutCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("openrouter_api_key_input")
            )
            Text(
                text = "Used automatically if Gemini hits free quota limits. Zero charges on :free models.",
                color = blackoutStyle.textMutedColor,
                fontSize = 9.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = { showDreamerDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                shape = CutCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_theme_dreamer_button")
            ) {
                Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("THEME DREAMER (PROMPT-TO-PALETTE)", fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    AiPersonalityCard(
        grid = grid,
        layoutStyle = layoutStyle,
        onUpdateGrid = onUpdateGrid,
        onTestPersonality = onTestPersonality
    )

    if (showDreamerDialog) {
        ThemeDreamerDialog(
            onDismiss = { showDreamerDialog = false },
            onDreamTheme = onDreamTheme
        )
    }
}

@Composable
private fun AiPersonalityCard(
    grid: GridConfig,
    layoutStyle: String,
    onUpdateGrid: (GridConfig) -> Unit,
    onTestPersonality: (
        presetId: String,
        customInstructions: String,
        onResult: (Result<Pair<String, String>>) -> Unit
    ) -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"
    val activePreset = remember(grid.aiPersonalityPreset) {
        AiPersonalityPreset.fromId(grid.aiPersonalityPreset)
    }
    var isTesting by remember { mutableStateOf(false) }
    var previewReply by remember { mutableStateOf<Pair<String, String>?>(null) }
    var previewError by remember { mutableStateOf<String?>(null) }

    SectionHeader(title = "AI PERSONALITY & VOICE", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = null,
                    tint = blackoutStyle.accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SHAPE HOW CHAOS AI TALKS",
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Applies across App Explainer, Code & Prompt Vaults, Shelf Digest, Dust Verdicts, and more. JSON & code syntax stay protected.",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 9.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AiPersonalityPreset.entries.forEach { preset ->
                val isSelected = activePreset == preset
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .clip(CutCornerShape(7.dp))
                        .background(
                            if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.22f)
                            else blackoutStyle.bgColor
                        )
                        .border(
                            1.dp,
                            if (isSelected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.5f),
                            CutCornerShape(7.dp)
                        )
                        .clickable {
                            onUpdateGrid(grid.copy(aiPersonalityPreset = preset.id))
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("ai_personality_${preset.id.lowercase()}"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.label.uppercase(),
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = preset.subtitle,
                                color = blackoutStyle.textMutedColor,
                                fontSize = 9.sp
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected personality",
                                tint = blackoutStyle.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (activePreset == AiPersonalityPreset.CUSTOM) "CUSTOM PERSONALITY INSTRUCTIONS" else "EXTRA STYLE NOTE (OPTIONAL)",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${grid.aiCustomPersonality.length}/${AiPersonalityHelper.MAX_CUSTOM_LENGTH}",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 9.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))

            OutlinedTextField(
                value = grid.aiCustomPersonality,
                onValueChange = { next ->
                    onUpdateGrid(
                        grid.copy(
                            aiCustomPersonality = next.take(AiPersonalityHelper.MAX_CUSTOM_LENGTH)
                        )
                    )
                },
                placeholder = {
                    Text(
                        text = if (activePreset == AiPersonalityPreset.CUSTOM)
                            "e.g., Chaotic pirate captain who knows PowerShell & calls me Cap'n"
                        else
                            "Add extra slang, tone tweaks, or quirks on top of ${activePreset.label}...",
                        fontSize = 10.sp
                    )
                },
                minLines = 2,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = blackoutStyle.textPrimaryColor,
                    unfocusedTextColor = blackoutStyle.textPrimaryColor,
                    focusedBorderColor = blackoutStyle.accentColor,
                    unfocusedBorderColor = GunmetalGray.copy(alpha = 0.6f),
                    focusedContainerColor = blackoutStyle.bgColor,
                    unfocusedContainerColor = blackoutStyle.bgColor
                ),
                shape = CutCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_custom_personality_input")
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "QUICK VIBE STARTERS",
                color = blackoutStyle.textMutedColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            AiPersonalityPreset.sampleCustomVibes.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pair.forEach { sample ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(6.dp))
                                .background(blackoutStyle.bgColor)
                                .border(1.dp, GunmetalGray.copy(alpha = 0.45f), CutCornerShape(6.dp))
                                .clickable {
                                    onUpdateGrid(
                                        grid.copy(
                                            aiPersonalityPreset = AiPersonalityPreset.CUSTOM.id,
                                            aiCustomPersonality = sample
                                        )
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = sample,
                                color = blackoutStyle.textMutedColor,
                                fontSize = 8.5.sp,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    if (!isTesting) {
                        isTesting = true
                        previewError = null
                        previewReply = null
                        onTestPersonality(grid.aiPersonalityPreset, grid.aiCustomPersonality) { res ->
                            isTesting = false
                            res.onSuccess { previewReply = it }
                                .onFailure { previewError = it.localizedMessage ?: "Preview failed." }
                        }
                    }
                },
                enabled = !isTesting && grid.enableAiFeatures,
                colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                shape = CutCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("test_ai_personality_button")
            ) {
                if (isTesting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CHECKING VIBE...", fontSize = 11.sp, fontWeight = FontWeight.Black)
                } else {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("TEST VIBE", fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }

            if (previewReply != null) {
                val (replyText, provider) = previewReply!!
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(8.dp))
                        .background(blackoutStyle.bgColor)
                        .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.7f), CutCornerShape(8.dp))
                        .padding(10.dp)
                        .testTag("ai_personality_preview_result")
                ) {
                    Text(
                        text = "\"$replyText\"",
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "via $provider • ${activePreset.label}",
                        color = blackoutStyle.accentColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (previewError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = previewError!!,
                    color = Color(0xFFD32F2F),
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun AiDiagnosticsBox(diagnostics: com.example.core.ai.AiRuntimeDiagnostics) {
    val blackoutStyle = LocalBlackoutStyle.current
    val okColor = Color(0xFF4CAF50)
    val warnColor = Color(0xFFD32F2F)
    val amberColor = Color(0xFFFFB300)

    val firebaseStatusText = when {
        diagnostics.firebaseAppsCount > 0 -> "Ready (${diagnostics.firebaseAppsCount} app)"
        diagnostics.hasGoogleAppIdRes && diagnostics.hasFirebaseOptions -> "Config found (not started)"
        !diagnostics.hasGoogleAppIdRes -> "Missing google_app_id"
        else -> "FirebaseOptions unavailable"
    }
    val firebaseStatusColor = when {
        diagnostics.firebaseAppsCount > 0 -> okColor
        diagnostics.hasGoogleAppIdRes && diagnostics.hasFirebaseOptions -> amberColor
        else -> warnColor
    }
    val openRouterColor = when {
        diagnostics.openRouterReady -> okColor
        else -> amberColor
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(8.dp))
            .background(blackoutStyle.bgColor)
            .border(1.dp, GunmetalGray.copy(alpha = 0.55f), CutCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("ai_diagnostics_box"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "AI DIAGNOSTICS",
            color = blackoutStyle.textMutedColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black
        )
        DiagnosticStatusRow(
            label = "BUILD",
            value = diagnostics.buildType.uppercase(),
            valueColor = blackoutStyle.textPrimaryColor
        )
        DiagnosticStatusRow(
            label = "FIREBASE",
            value = firebaseStatusText,
            valueColor = firebaseStatusColor
        )
        Text(
            text = "google_app_id=${diagnostics.hasGoogleAppIdRes} • opts=${diagnostics.hasFirebaseOptions}",
            color = blackoutStyle.textMutedColor,
            fontSize = 8.5.sp
        )
        DiagnosticStatusRow(
            label = "OPENROUTER",
            value = diagnostics.openRouterSource,
            valueColor = openRouterColor
        )
    }
}

@Composable
private fun DiagnosticStatusRow(
    label: String,
    value: String,
    valueColor: Color
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = blackoutStyle.textMutedColor,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ThemeDreamerDialog(
    onDismiss: () -> Unit,
    onDreamTheme: (prompt: String, onResult: (Result<AiDreamedTheme>) -> Unit) -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    var prompt by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val samplePrompts = listOf(
        "Cyberpunk Neon Rain",
        "Scorched Manuscript",
        "Deep Ocean Abyss",
        "Tokyo Midnight Synth",
        "Minimalist Slate Monolith"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.8f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = blackoutStyle.surfaceColor,
            shape = CutCornerShape(14.dp),
            border = BorderStroke(1.dp, blackoutStyle.accentColor),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clickable(enabled = false) {}
                .padding(vertical = 24.dp)
                .testTag("theme_dreamer_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = blackoutStyle.accentColor, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "THEME DREAMER",
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily
                    )
                }
                Text(
                    text = "Describe an aesthetic vibe. Gemini / OpenRouter will generate a balanced, high-contrast launcher palette.",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("e.g., 90s industrial cyberpunk", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = blackoutStyle.textPrimaryColor,
                        unfocusedTextColor = blackoutStyle.textPrimaryColor,
                        focusedBorderColor = blackoutStyle.accentColor,
                        unfocusedBorderColor = GunmetalGray.copy(alpha = 0.6f),
                        focusedContainerColor = blackoutStyle.bgColor,
                        unfocusedContainerColor = blackoutStyle.bgColor
                    ),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_dreamer_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    samplePrompts.take(3).forEach { sample ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CutCornerShape(6.dp))
                                .background(blackoutStyle.bgColor)
                                .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(6.dp))
                                .clickable { prompt = sample }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(sample, color = blackoutStyle.textMutedColor, fontSize = 9.sp, maxLines = 1)
                        }
                    }
                }

                if (statusText != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(statusText!!, color = blackoutStyle.accentColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                if (errorText != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorText!!, color = Color(0xFFD32F2F), fontSize = 10.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                    ) {
                        Text("Cancel", color = blackoutStyle.textMutedColor)
                    }

                    Button(
                        onClick = {
                            if (prompt.isNotBlank() && !isLoading) {
                                isLoading = true
                                errorText = null
                                statusText = "Dreaming palette via Gemini / OpenRouter..."
                                onDreamTheme(prompt) { result ->
                                    isLoading = false
                                    result.onSuccess {
                                        statusText = "Applied ${it.title} (${it.providerUsed})"
                                        onDismiss()
                                    }.onFailure { err ->
                                        errorText = err.localizedMessage ?: "Generation failed."
                                        statusText = null
                                    }
                                }
                            }
                        },
                        enabled = prompt.isNotBlank() && !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier.testTag("theme_dreamer_generate_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(if (isLoading) "DREAMING..." else "APPLY THEME", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
