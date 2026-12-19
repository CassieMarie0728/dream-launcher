package com.example.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.GridConfig
import com.example.core.theme.ThemePreset
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor

/**
 * Compact live Home Screen mockup pinned at the top of Settings so theme, dual/custom fonts,
 * icon sizes, label shadows, dock opacity, and wallpaper dimming update in real time.
 */
@Composable
internal fun SettingsLivePreviewCard(
    currentTheme: ThemePreset,
    grid: GridConfig,
    modifier: Modifier = Modifier
) {
    val style = LocalBlackoutStyle.current
    val previewCols = grid.columns.coerceIn(4, 6)
    val iconVisualDp = (grid.iconSizeDp * 0.44f).coerceIn(20f, 32f).dp
    val labelSp = (grid.labelSizeSp * 0.72f).coerceIn(7f, 10f).sp
    val dockBg = grid.dockBgColorHex?.let { parseHexColor(it, style.surfaceColor) } ?: style.surfaceColor
    val dimAlpha = grid.wallpaperDimAlpha.coerceIn(0f, 0.85f)
    val sampleIcons: List<Pair<String, ImageVector>> = listOf(
        "Comms" to Icons.Default.Chat,
        "Media" to Icons.Default.MusicNote,
        "Vault" to Icons.Default.Folder,
        "Cam" to Icons.Default.CameraAlt,
        "Tools" to Icons.Default.Settings,
        "Shelf" to Icons.Default.Bookmarks
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CutCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        style.bgColor,
                        style.surfaceColor.copy(alpha = 0.85f),
                        style.bgColor
                    )
                )
            )
            .border(1.dp, style.accentColor.copy(alpha = 0.65f), CutCornerShape(12.dp))
            .testTag("settings_live_preview")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = dimAlpha * 0.55f))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header clock & live tag
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (grid.use12HourClock) "9:42 PM" else "21:42",
                        color = style.textPrimaryColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = style.titleFontFamily,
                        style = TextStyle(shadow = style.labelShadow)
                    )
                    Text(
                        text = "LIVE PREVIEW • ${grid.columns}×${grid.rows} • ${currentTheme.textureOverlay.replace('_', ' ')}",
                        color = style.accentColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Sample icon row mirroring columns, iconSizeDp, cellGapDp, labels & shadow
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sampleIcons.take(previewCols).forEachIndexed { idx, (label, icon) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(iconVisualDp)
                                    .clip(CutCornerShape(6.dp))
                                    .background(style.surfaceColor)
                                    .border(
                                        1.dp,
                                        if (idx == 2) style.accentColor else style.textMutedColor.copy(alpha = 0.25f),
                                        CutCornerShape(6.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (idx == 2) style.accentColor else style.textPrimaryColor,
                                    modifier = Modifier.size(iconVisualDp * 0.56f)
                                )
                            }
                            if (grid.showHomeLabels) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = label,
                                    color = style.labelColor,
                                    fontSize = labelSp,
                                    fontFamily = style.labelFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(shadow = style.labelShadow)
                                )
                            }
                        }
                    }
                }

                if (grid.showDock) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CutCornerShape(8.dp))
                            .background(dockBg.copy(alpha = grid.dockBgAlpha.coerceIn(0.15f, 1f)))
                            .border(1.dp, style.accentColor.copy(alpha = 0.35f), CutCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Apps,
                                contentDescription = null,
                                tint = style.accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "DOCK (${grid.dockSlotsPerPage})",
                                color = style.textPrimaryColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = style.labelFontFamily
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (grid.showDockSearchBar) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = style.textMutedColor,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            repeat(3) { i ->
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (i == 0) style.accentColor else style.textMutedColor.copy(alpha = 0.45f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
