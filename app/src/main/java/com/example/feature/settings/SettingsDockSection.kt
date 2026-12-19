package com.example.feature.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.GridConfig
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor
import kotlin.math.roundToInt

@Composable
internal fun SettingsDockSection(
    grid: GridConfig,
    layoutStyle: String,
    onUpdateGrid: (GridConfig) -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"

    SectionHeader(title = "DOCK & SEARCH BAR CUSTOMIZATION", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            ToggleSetting("SHOW DOCK BAR", grid.showDock) {
                onUpdateGrid(grid.copy(showDock = it))
            }

            if (grid.showDock) {
                SliderSetting(
                    title = "DOCK SLOTS PER PAGE",
                    value = "${grid.dockSlotsPerPage} slots",
                    current = grid.dockSlotsPerPage.toFloat(),
                    range = 3f..6f,
                    steps = 2
                ) {
                    onUpdateGrid(grid.copy(dockSlotsPerPage = it.roundToInt().coerceIn(3, 6)))
                }

                SliderSetting(
                    title = "DOCK ROW HEIGHT",
                    value = "${grid.dockHeightDp.roundToInt()} dp",
                    current = grid.dockHeightDp,
                    range = 56f..112f
                ) {
                    onUpdateGrid(grid.copy(dockHeightDp = it))
                }

                SliderSetting(
                    title = "DOCK BACKGROUND OPACITY",
                    value = "${(grid.dockBgAlpha * 100f).roundToInt()}%",
                    current = grid.dockBgAlpha,
                    range = 0f..1f
                ) {
                    onUpdateGrid(grid.copy(dockBgAlpha = it))
                }

                ToggleSetting("SHOW DOCK APP LABELS", grid.showDockLabels) {
                    onUpdateGrid(grid.copy(showDockLabels = it))
                }

                ToggleSetting("SHOW SHELF & DRAWER BUTTONS", grid.showDockActionButtons) {
                    onUpdateGrid(grid.copy(showDockActionButtons = it))
                }

                ToggleSetting("SEARCH BAR IN DOCK", grid.showDockSearchBar) {
                    onUpdateGrid(grid.copy(showDockSearchBar = it))
                }

                if (grid.showDockSearchBar) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("DOCK SEARCH POSITION", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ABOVE" to "Above Icons", "BELOW" to "Below Icons").forEach { (pos, label) ->
                            val isSelected = grid.dockSearchPosition == pos
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(6.dp))
                                    .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.bgColor)
                                    .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                                    .clickable { onUpdateGrid(grid.copy(dockSearchPosition = pos)) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = blackoutStyle.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("DOCK BACKGROUND TINT", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isDefaultTint = grid.dockBgColorHex.isNullOrBlank()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(if (isDefaultTint) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.bgColor)
                            .border(1.dp, if (isDefaultTint) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                            .clickable { onUpdateGrid(grid.copy(dockBgColorHex = null)) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Theme", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    listOf("#0B0F0F", "#1A1C1E", "#2A0E10", "#101B26", "#2A2B2E").forEach { hex ->
                        val isSelected = grid.dockBgColorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex, blackoutStyle.accentColor))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) blackoutStyle.textPrimaryColor else GunmetalGray,
                                    shape = CircleShape
                                )
                                .clickable { onUpdateGrid(grid.copy(dockBgColorHex = hex)) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected dock tint $hex",
                                    tint = blackoutStyle.textPrimaryColor,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
