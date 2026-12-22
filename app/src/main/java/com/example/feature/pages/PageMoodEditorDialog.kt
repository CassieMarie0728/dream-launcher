package com.example.feature.pages

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ai.AiPageMoodPlan
import com.example.core.data.local.HomePageEntity
import com.example.core.theme.PageIndicatorStyle
import com.example.core.theme.PageMood
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor

@Composable
fun PageMoodEditorDialog(
    targetPage: HomePageEntity,
    existingMood: PageMood?,
    enableAiFeatures: Boolean,
    onDreamPageMood: ((prompt: String, onResult: (Result<AiPageMoodPlan>) -> Unit) -> Unit)?,
    onSaveMood: (PageMood?) -> Unit,
    onDismiss: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    var moodTitle by remember(targetPage.pageId) { mutableStateOf(existingMood?.moodTitle) }
    var moodSummary by remember(targetPage.pageId) { mutableStateOf(existingMood?.summary) }
    var pickedAccent by remember(targetPage.pageId) { mutableStateOf(existingMood?.accentHex) }
    var pickedDim by remember(targetPage.pageId) { mutableFloatStateOf(existingMood?.dimAlpha ?: 0f) }
    var pickedLabelVibe by remember(targetPage.pageId) { mutableStateOf(existingMood?.labelVibe ?: "DEFAULT") }
    var pickedIconVibe by remember(targetPage.pageId) { mutableStateOf(existingMood?.iconVibe ?: "DEFAULT") }
    var enableWidgetStacks by remember(targetPage.pageId) { mutableStateOf(existingMood?.enableWidgetStacks ?: false) }
    var pickedIndicatorStyle by remember(targetPage.pageId) {
        mutableStateOf(PageIndicatorStyle.fromId(existingMood?.pageIndicatorStyle).id)
    }

    var aiPrompt by remember(targetPage.pageId) { mutableStateOf("") }
    var isDreaming by remember { mutableStateOf(false) }
    var providerNote by remember { mutableStateOf<String?>(null) }
    var aiError by remember { mutableStateOf<String?>(null) }

    val accentSwatches = listOf("#981518", "#E86A33", "#FFB300", "#00D084", "#38BDF8", "#A78BFA", "#F472B6")
    val starterVibes = listOf("Late-night cozy coding", "Tactical war room", "Calm focus")
    val labelVibes = listOf(
        "DEFAULT" to "Default",
        "MONO" to "Mono",
        "CAPS" to "CAPS",
        "SUBTLE" to "Subtle",
        "HIDDEN" to "Hidden"
    )
    val iconVibes = listOf(
        "DEFAULT" to "Default",
        "MUTED" to "Muted",
        "TACTICAL_FRAME" to "Framed",
        "ACCENT_GLOW" to "Glow"
    )

    val previewAccent = pickedAccent?.let { parseHexColor(it, blackoutStyle.accentColor) } ?: blackoutStyle.accentColor

    fun triggerAiMood() {
        val clean = aiPrompt.trim()
        if (clean.isEmpty() || isDreaming || onDreamPageMood == null) return
        isDreaming = true
        aiError = null
        providerNote = null
        onDreamPageMood(clean) { res ->
            isDreaming = false
            res.onSuccess { plan ->
                moodTitle = plan.moodTitle
                moodSummary = plan.summary
                pickedAccent = plan.accentHex
                pickedDim = plan.dimAlpha
                pickedLabelVibe = plan.labelVibe
                pickedIconVibe = plan.iconVibe
                providerNote = "via ${plan.providerUsed}"
            }.onFailure { err ->
                aiError = err.localizedMessage ?: "AI mood generation failed"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.76f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = blackoutStyle.surfaceColor,
            shape = CutCornerShape(14.dp),
            border = BorderStroke(1.dp, previewAccent),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clickable(enabled = false) {}
                .testTag("page_mood_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "MOOD FOR ${(targetPage.label ?: "PAGE").uppercase()}",
                    color = blackoutStyle.textPrimaryColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = blackoutStyle.titleFontFamily
                )
                Text(
                    text = "Per-page tint, wallpaper dim, and label/icon vibe — leaves other pages untouched.",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 10.5.sp
                )

                if (enableAiFeatures && onDreamPageMood != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CutCornerShape(10.dp))
                            .background(blackoutStyle.bgColor)
                            .border(1.dp, previewAccent.copy(alpha = 0.65f), CutCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = previewAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AI MOOD-TO-PAGE SETUP",
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = { aiPrompt = it },
                            placeholder = { Text("e.g., late-night cozy coding", fontSize = 11.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = blackoutStyle.textPrimaryColor,
                                unfocusedTextColor = blackoutStyle.textPrimaryColor,
                                focusedBorderColor = previewAccent,
                                unfocusedBorderColor = GunmetalGray.copy(alpha = 0.6f)
                            ),
                            shape = CutCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("page_mood_ai_input")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            starterVibes.forEach { sample ->
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CutCornerShape(5.dp))
                                        .background(blackoutStyle.surfaceColor)
                                        .border(0.75.dp, GunmetalGray.copy(alpha = 0.55f), CutCornerShape(5.dp))
                                        .clickable { aiPrompt = sample }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sample,
                                        color = blackoutStyle.textMutedColor,
                                        fontSize = 9.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { triggerAiMood() },
                            enabled = aiPrompt.isNotBlank() && !isDreaming,
                            colors = ButtonDefaults.buttonColors(containerColor = previewAccent),
                            shape = CutCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("page_mood_ai_generate_button")
                        ) {
                            if (isDreaming) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("DESIGNING MOOD...", fontSize = 10.sp, fontWeight = FontWeight.Black)
                            } else {
                                Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI SET MOOD", fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }

                        if (!moodTitle.isNullOrBlank() || !moodSummary.isNullOrBlank() || providerNote != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = listOfNotNull(moodTitle?.uppercase(), providerNote).joinToString(" • "),
                                color = previewAccent,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black
                            )
                            if (!moodSummary.isNullOrBlank()) {
                                Text(
                                    text = moodSummary!!,
                                    color = blackoutStyle.textMutedColor,
                                    fontSize = 9.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (aiError != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = aiError!!,
                                color = Color(0xFFEF5350),
                                fontSize = 9.5.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("ACCENT TINT", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    accentSwatches.forEach { hex ->
                        val isSel = pickedAccent.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(
                                    width = if (isSel) 2.5.dp else 1.dp,
                                    color = if (isSel) blackoutStyle.textPrimaryColor else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { pickedAccent = if (isSel) null else hex }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("EXTRA PAGE DIMMING", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${(pickedDim * 100).toInt()}%", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
                Slider(
                    value = pickedDim,
                    onValueChange = { pickedDim = it },
                    valueRange = 0f..0.75f,
                    colors = SliderDefaults.colors(
                        thumbColor = previewAccent,
                        activeTrackColor = previewAccent
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text("LABEL VIBE", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    labelVibes.forEach { (id, label) ->
                        val selected = pickedLabelVibe == id
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(6.dp))
                                .background(if (selected) previewAccent.copy(alpha = 0.28f) else blackoutStyle.bgColor)
                                .border(1.dp, if (selected) previewAccent else GunmetalGray.copy(alpha = 0.55f), CutCornerShape(6.dp))
                                .clickable { pickedLabelVibe = id }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Black else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("ICON VIBE", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    iconVibes.forEach { (id, label) ->
                        val selected = pickedIconVibe == id
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(6.dp))
                                .background(if (selected) previewAccent.copy(alpha = 0.28f) else blackoutStyle.bgColor)
                                .border(1.dp, if (selected) previewAccent else GunmetalGray.copy(alpha = 0.55f), CutCornerShape(6.dp))
                                .clickable { pickedIconVibe = id }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Black else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(8.dp))
                        .background(blackoutStyle.bgColor.copy(alpha = 0.7f))
                        .border(1.dp, GunmetalGray.copy(alpha = 0.45f), CutCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "PAGE CONTROLS",
                        color = previewAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Swipeable Widget Stacks",
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Stack up to 5 cards in any clock or dashboard slot on this page",
                                color = blackoutStyle.textMutedColor,
                                fontSize = 10.sp
                            )
                        }
                        Switch(
                            checked = enableWidgetStacks,
                            onCheckedChange = { enableWidgetStacks = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = blackoutStyle.bgColor,
                                checkedTrackColor = previewAccent
                            ),
                            modifier = Modifier.testTag("page_widget_stacks_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "PAGE INDICATOR STYLE",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PageIndicatorStyle.entries.forEach { style ->
                            val selected = pickedIndicatorStyle == style.id
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(6.dp))
                                    .background(if (selected) previewAccent.copy(alpha = 0.28f) else blackoutStyle.surfaceColor)
                                    .border(
                                        1.dp,
                                        if (selected) previewAccent else GunmetalGray.copy(alpha = 0.55f),
                                        CutCornerShape(6.dp)
                                    )
                                    .clickable { pickedIndicatorStyle = style.id }
                                    .testTag("page_indicator_style_${style.id.lowercase()}")
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = style.label,
                                    color = if (selected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Black else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = { onSaveMood(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                    ) {
                        Text("RESET", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                        ) {
                            Text("Cancel", color = blackoutStyle.textMutedColor)
                        }
                        Button(
                            onClick = {
                                val finalDim = pickedDim.takeIf { it > 0.01f }
                                val finalLabel = pickedLabelVibe.takeIf { it != "DEFAULT" }
                                val finalIcon = pickedIconVibe.takeIf { it != "DEFAULT" }
                                val finalIndicator = pickedIndicatorStyle.takeIf { it != PageIndicatorStyle.DOTS.id }
                                val hasAny = pickedAccent != null ||
                                    finalDim != null ||
                                    finalLabel != null ||
                                    finalIcon != null ||
                                    !moodTitle.isNullOrBlank() ||
                                    enableWidgetStacks ||
                                    finalIndicator != null
                                onSaveMood(
                                    if (!hasAny) null
                                    else PageMood(
                                        accentHex = pickedAccent,
                                        dimAlpha = finalDim,
                                        moodTitle = moodTitle,
                                        labelVibe = finalLabel,
                                        iconVibe = finalIcon,
                                        summary = moodSummary,
                                        enableWidgetStacks = enableWidgetStacks,
                                        pageIndicatorStyle = finalIndicator
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = previewAccent),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier.testTag("page_mood_save_button")
                        ) {
                            Text("APPLY", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
