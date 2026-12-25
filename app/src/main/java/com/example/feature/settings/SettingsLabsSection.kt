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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.GridConfig
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

private val DUST_THRESHOLD_OPTIONS = listOf(7, 14, 30, 90)

@Composable
internal fun SettingsLabsSection(
    grid: GridConfig,
    layoutStyle: String,
    dustRadarCount: Int,
    onUpdateGrid: (GridConfig) -> Unit,
    onOpenDustRadar: () -> Unit
) {
    val style = LocalBlackoutStyle.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"

    SectionHeader(title = "CHAOS LABS", isTerminal = isTerminal)

    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Featherlight experimental tools. All processing stays local unless you explicitly tap an AI button.",
                color = style.textMutedColor,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            ToggleSetting(
                title = "Quick-Note Capture (> note, shelf:)",
                checked = grid.labsQuickNoteCaptureEnabled,
                onCheckedChange = { enabled ->
                    onUpdateGrid(grid.copy(labsQuickNoteCaptureEnabled = enabled))
                }
            )
            Text(
                text = "Capture notes and auto-extracted links directly from the drawer search bar, plus pin instant answers to Shelf.",
                color = style.textMutedColor.copy(alpha = 0.8f),
                fontSize = 10.sp
            )

            Spacer(modifier = Modifier.height(8.dp))
            ToggleSetting(
                title = "Extra Instant Tools (Vol, Speed, Tip, Dice)",
                checked = grid.labsExtraSearchToolsEnabled,
                onCheckedChange = { enabled ->
                    onUpdateGrid(grid.copy(labsExtraSearchToolsEnabled = enabled))
                }
            )
            Text(
                text = "Adds volume & speed unit conversions, tip/split math (e.g. 18% tip on 64 / 3), coin flips, and dice rolls.",
                color = style.textMutedColor.copy(alpha = 0.8f),
                fontSize = 10.sp
            )

            Spacer(modifier = Modifier.height(10.dp))
            ToggleSetting(
                title = "Dust Collector Radar",
                checked = grid.labsDustRadarEnabled,
                onCheckedChange = { enabled ->
                    onUpdateGrid(grid.copy(labsDustRadarEnabled = enabled))
                }
            )
            Text(
                text = "On-demand triage radar for installed apps with zero launches since the threshold below. Excludes favorites, links, Vault, and #kept apps.",
                color = style.textMutedColor.copy(alpha = 0.8f),
                fontSize = 10.sp
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "DUST AGE THRESHOLD",
                color = style.textMutedColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DUST_THRESHOLD_OPTIONS.forEach { days ->
                    val selected = grid.labsDustRadarDaysThreshold == days
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(CutCornerShape(6.dp))
                            .background(
                                if (selected) style.accentColor.copy(alpha = 0.25f) else style.bgColor
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) style.accentColor else GunmetalGray.copy(alpha = 0.5f),
                                shape = CutCornerShape(6.dp)
                            )
                            .clickable {
                                onUpdateGrid(grid.copy(labsDustRadarDaysThreshold = days))
                            }
                            .testTag("labs_dust_days_$days"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${days}d",
                            color = if (selected) style.textPrimaryColor else style.textMutedColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            ToggleSetting(
                title = "AI Dust Verdicts (On Tap)",
                checked = grid.labsDustRadarAiEnabled,
                onCheckedChange = { enabled ->
                    onUpdateGrid(grid.copy(labsDustRadarAiEnabled = enabled))
                }
            )
            Text(
                text = "Enables the optional AI Verdicts button inside Dust Collector Radar (capped at 15 apps per scan).",
                color = style.textMutedColor.copy(alpha = 0.8f),
                fontSize = 10.sp
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CutCornerShape(8.dp))
                    .background(style.bgColor)
                    .border(
                        BorderStroke(1.dp, style.accentColor.copy(alpha = 0.4f)),
                        CutCornerShape(8.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$dustRadarCount dusty app${if (dustRadarCount == 1) "" else "s"} found",
                        color = style.textPrimaryColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${grid.labsDustRadarDaysThreshold}d+ with 0 launches",
                        color = style.textMutedColor,
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenDustRadar,
                    enabled = grid.labsDustRadarEnabled,
                    shape = CutCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = style.accentColor,
                        contentColor = style.textPrimaryColor
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("labs_open_radar_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Radar,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("OPEN RADAR", fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}
