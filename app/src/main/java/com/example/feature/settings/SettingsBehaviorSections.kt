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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.AppEntry
import com.example.core.theme.BadgePlacement
import com.example.core.theme.ClockStyle
import com.example.core.theme.DrawerSortMode
import com.example.core.theme.GridConfig
import com.example.core.theme.HomeGestureAction
import com.example.core.theme.HomePageTransition
import com.example.core.theme.NotificationBadgeMode
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor

@Composable
internal fun SettingsDrawerAndBadgesSection(
    grid: GridConfig,
    layoutStyle: String,
    activeAlertsCount: Int,
    isNotificationAccessEnabled: Boolean,
    onUpdateGrid: (GridConfig) -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onClearAllAlerts: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"

    SectionHeader(title = "APP LIBRARY DRAWER CONTROLS", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("GRID" to "Grid View", "LIST" to "List View").forEach { (mode, label) ->
                    val isSelected = grid.drawerViewMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.bgColor)
                            .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                            .clickable { onUpdateGrid(grid.copy(drawerViewMode = mode)) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = blackoutStyle.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            SliderSetting(
                title = "DRAWER GRID COLUMNS",
                value = "${grid.drawerColumns} cols",
                current = grid.drawerColumns.toFloat(),
                range = 3f..6f,
                steps = 2,
                onValueChange = { onUpdateGrid(grid.copy(drawerColumns = it.toInt())) }
            )
            ToggleSetting(
                title = "SHOW DRAWER GRID LABELS",
                checked = grid.showDrawerLabels,
                onCheckedChange = { onUpdateGrid(grid.copy(showDrawerLabels = it)) }
            )
            ToggleSetting(
                title = "ALPHABETICAL JUMP RAIL",
                checked = grid.showAlphaJumpRail,
                onCheckedChange = { onUpdateGrid(grid.copy(showAlphaJumpRail = it)) }
            )
            ToggleSetting(
                title = "AUTO-OPEN SEARCH KEYBOARD",
                checked = grid.autoFocusSearchKeyboard,
                onCheckedChange = { onUpdateGrid(grid.copy(autoFocusSearchKeyboard = it)) }
            )
            ToggleSetting(
                title = "DRAWER FOLDER TABS",
                checked = grid.showDrawerFolderTabs,
                onCheckedChange = { onUpdateGrid(grid.copy(showDrawerFolderTabs = it)) }
            )
            ToggleSetting(
                title = "EDGE QUICKDRAWER & QUICKPAGE",
                checked = grid.enableEdgePanels,
                onCheckedChange = { onUpdateGrid(grid.copy(enableEdgePanels = it)) }
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text("DEFAULT DRAWER SORT", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DrawerSortMode.entries.forEach { sortMode ->
                    val isSelected = grid.drawerSortMode.equals(sortMode.id, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.bgColor)
                            .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                            .clickable { onUpdateGrid(grid.copy(drawerSortMode = sortMode.id)) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(sortMode.label, color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            ToggleSetting(
                title = "WORK / DUAL PROFILE BADGES",
                checked = grid.showProfileBadges,
                onCheckedChange = { onUpdateGrid(grid.copy(showProfileBadges = it)) }
            )
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    SectionHeader(title = "STATUS BADGES & DASHBOARD CARDS", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CutCornerShape(8.dp))
                    .background(if (isNotificationAccessEnabled) Color(0xFF0F1812) else Color(0xFF1F1112))
                    .border(
                        1.dp,
                        if (isNotificationAccessEnabled) Color(0xFF4CAF50).copy(alpha = 0.7f) else blackoutStyle.accentColor,
                        CutCornerShape(8.dp)
                    )
                    .clickable { onOpenNotificationAccessSettings() }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = if (isNotificationAccessEnabled) Color(0xFF4CAF50) else blackoutStyle.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isNotificationAccessEnabled) "LIVE NOTIFICATION ACCESS ON" else "ENABLE LIVE NOTIFICATION BADGES",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = if (isNotificationAccessEnabled) {
                            "Streaming live unread counts from all installed apps"
                        } else {
                            "Tap to grant Android Notification Access for real-time app badges"
                        },
                        color = blackoutStyle.textMutedColor,
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isNotificationAccessEnabled) "MANAGE" else "GRANT",
                    color = if (isNotificationAccessEnabled) Color(0xFF4CAF50) else blackoutStyle.accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("BADGE DISPLAY STYLE", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            NotificationBadgeMode.entries.forEach { mode ->
                IconPackChoiceRow(
                    title = mode.label,
                    subtitle = mode.subtitle,
                    isSelected = grid.badgeMode == mode.name,
                    onClick = { onUpdateGrid(grid.copy(badgeMode = mode.name)) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("BADGE CORNER PLACEMENT", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BadgePlacement.entries.forEach { placement ->
                    val isSelected = grid.badgePlacement.equals(placement.id, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.bgColor)
                            .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                            .clickable { onUpdateGrid(grid.copy(badgePlacement = placement.id)) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = placement.label,
                            color = if (isSelected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("GLOBAL BADGE COLOR", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "#981518",
                    "#D32F2F",
                    "#FF9800",
                    "#FFC107",
                    "#4CAF50",
                    "#00BCD4",
                    "#7C4DFF",
                    "#F5F5F5"
                ).forEach { hex ->
                    val isSelected = grid.badgeColorHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex, blackoutStyle.accentColor))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) blackoutStyle.textPrimaryColor else GunmetalGray,
                                shape = CircleShape
                            )
                            .clickable { onUpdateGrid(grid.copy(badgeColorHex = hex)) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected badge color",
                                tint = if (hex.equals("#F5F5F5", true)) Color.Black else blackoutStyle.textPrimaryColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            ToggleSetting(
                title = "DOCK INBOX & SHELF BADGES",
                checked = grid.showDockInboxBadge,
                onCheckedChange = { onUpdateGrid(grid.copy(showDockInboxBadge = it)) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenWidgetPicker,
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ADD DASHBOARD CARD", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                if (activeAlertsCount > 0) {
                    Button(
                        onClick = onClearAllAlerts,
                        colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                        shape = CutCornerShape(6.dp)
                    ) {
                        Text("CLEAR ($activeAlertsCount)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsHomeGridSection(
    grid: GridConfig,
    layoutStyle: String,
    onUpdateGrid: (GridConfig) -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"
    SectionHeader(title = "HOME GRID MATH & PADDING", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            SliderSetting("HOME COLUMNS", "${grid.columns} cols", grid.columns.toFloat(), 4f..7f, 2) {
                onUpdateGrid(grid.copy(columns = it.toInt()))
            }
            SliderSetting("HOME ROWS", "${grid.rows} rows", grid.rows.toFloat(), 4f..8f, 3) {
                onUpdateGrid(grid.copy(rows = it.toInt()))
            }
            SliderSetting("HORIZONTAL PADDING", "${grid.horizontalPaddingDp.toInt()} dp", grid.horizontalPaddingDp, 0f..28f) {
                onUpdateGrid(grid.copy(horizontalPaddingDp = it))
            }
            SliderSetting("VERTICAL PADDING", "${grid.verticalPaddingDp.toInt()} dp", grid.verticalPaddingDp, 8f..36f) {
                onUpdateGrid(grid.copy(verticalPaddingDp = it))
            }
            SliderSetting("CELL GAP", "${grid.cellGapDp.toInt()} dp", grid.cellGapDp, 2f..16f) {
                onUpdateGrid(grid.copy(cellGapDp = it))
            }
            SliderSetting("ICON SIZE", "${grid.iconSizeDp.toInt()} dp", grid.iconSizeDp, 42f..64f) {
                onUpdateGrid(grid.copy(iconSizeDp = it))
            }
            SliderSetting("LABEL SIZE", "${grid.labelSizeSp.toInt()} sp", grid.labelSizeSp, 9f..14f) {
                onUpdateGrid(grid.copy(labelSizeSp = it))
            }
            ToggleSetting("SHOW HOME LABELS", grid.showHomeLabels) {
                onUpdateGrid(grid.copy(showHomeLabels = it))
            }
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    SectionHeader(title = "CLOCK & MOTION STUDIO", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("BUILT-IN CLOCK FACE", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            ClockStyle.entries.chunked(3).forEach { rowStyles ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowStyles.forEach { style ->
                        val isSelected = ClockStyle.fromId(grid.clockWidgetStyle) == style
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(6.dp))
                                .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.bgColor)
                                .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                                .clickable { onUpdateGrid(grid.copy(clockWidgetStyle = style.id)) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("clock_style_${style.id.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = style.label,
                                color = if (isSelected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            ToggleSetting("12-HOUR CLOCK (AM / PM)", grid.use12HourClock) {
                onUpdateGrid(grid.copy(use12HourClock = it))
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("HOME PAGE TRANSITION", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HomePageTransition.entries.forEach { transition ->
                    val isSelected = HomePageTransition.fromId(grid.pageTransitionStyle) == transition
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.bgColor)
                            .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                            .clickable { onUpdateGrid(grid.copy(pageTransitionStyle = transition.id)) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag("page_transition_${transition.id.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = transition.label,
                            color = if (isSelected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            ToggleSetting("REDUCED MOTION (INSTANT SWITCH)", grid.reducedMotion) {
                onUpdateGrid(grid.copy(reducedMotion = it))
            }
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    SettingsDockSection(
        grid = grid,
        layoutStyle = layoutStyle,
        onUpdateGrid = onUpdateGrid
    )
}

@Composable
internal fun SettingsGesturesAndVaultSection(
    grid: GridConfig,
    allApps: List<AppEntry> = emptyList(),
    hiddenAppsCount: Int,
    hasVaultPin: Boolean,
    layoutStyle: String,
    onUpdateGrid: (GridConfig) -> Unit,
    onEditGestureSlot: (String) -> Unit,
    onOpenHiddenVault: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"
    fun labelForSlot(actionName: String, appKey: String?): String? {
        val action = HomeGestureAction.fromName(actionName)
        if (action != HomeGestureAction.LAUNCH_APP) return null
        val target = allApps.find { it.componentKey == appKey }
        return if (target != null) "Launch: ${target.customLabel ?: target.label}" else "Launch: Select App"
    }

    SectionHeader(title = "HOME GESTURES & ACTIONS", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            GestureActionRow(
                title = "SWIPE UP ON HOME",
                currentAction = HomeGestureAction.fromName(grid.swipeUpGesture),
                overrideLabel = labelForSlot(grid.swipeUpGesture, grid.swipeUpAppKey)
            ) {
                onEditGestureSlot("SWIPE_UP")
            }
            GestureActionRow(
                title = "SWIPE DOWN ON HOME",
                currentAction = HomeGestureAction.fromName(grid.swipeDownGesture),
                overrideLabel = labelForSlot(grid.swipeDownGesture, grid.swipeDownAppKey)
            ) {
                onEditGestureSlot("SWIPE_DOWN")
            }
            GestureActionRow(
                title = "DOUBLE-TAP EMPTY SPACE",
                currentAction = HomeGestureAction.fromName(grid.doubleTapGesture),
                overrideLabel = labelForSlot(grid.doubleTapGesture, grid.doubleTapAppKey)
            ) {
                onEditGestureSlot("DOUBLE_TAP")
            }
            Spacer(modifier = Modifier.height(6.dp))
            ToggleSetting(
                title = "ENABLE FLOATING WINDOW ACTIONS",
                checked = grid.enableFreeformActions,
                onCheckedChange = { onUpdateGrid(grid.copy(enableFreeformActions = it)) }
            )
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    SectionHeader(title = "HIDDEN VAULT & STEALTH PRIVACY", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$hiddenAppsCount hidden app(s) • ${if (hasVaultPin) "PIN Locked" else "No PIN Set"}",
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Concealed apps are hidden from Drawer, Folders, Dock & Home",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenHiddenVault,
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier.testTag("settings_open_vault_button")
                ) {
                    Icon(
                        imageVector = if (hasVaultPin) Icons.Default.Lock else Icons.Default.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("OPEN VAULT", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun SettingsBackupAndEngineSection(
    totalAppsCount: Int,
    unsortedAppsCount: Int,
    foldersCount: Int,
    layoutStyle: String,
    savedProfilesCount: Int = 0,
    onOpenWorkspaceProfiles: () -> Unit = {},
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onSeedStressApps: () -> Unit,
    onClearStressApps: () -> Unit,
    onRescanApps: () -> Unit,
    onClearIconCache: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"

    SectionHeader(title = "ORGANIZATION BACKUP & RECOVERY", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Export folders, assignments, notes, aliases, web links, home pages, shelf notes, custom palette colors, and font settings as JSON.",
                color = blackoutStyle.textMutedColor,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            Button(
                onClick = onOpenWorkspaceProfiles,
                colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.surfaceColor),
                border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor.copy(alpha = 0.7f)),
                shape = CutCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("open_workspace_profiles_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Style,
                    contentDescription = null,
                    tint = blackoutStyle.accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "SAVED WORKSPACE PROFILES ($savedProfilesCount)",
                    color = blackoutStyle.textPrimaryColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onExportClick,
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_backup_button")
                ) {
                    Icon(imageVector = Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("EXPORT JSON", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onImportClick,
                    colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_backup_button")
                ) {
                    Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("RESTORE JSON", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    SectionHeader(title = "EVICTION & PERFORMANCE (1,000+ ENGINE)", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total Entries & Links:", color = blackoutStyle.textMutedColor, fontSize = 12.sp)
                Text("$totalAppsCount items", color = blackoutStyle.textPrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Unsorted Inbox:", color = blackoutStyle.textMutedColor, fontSize = 12.sp)
                Text("$unsortedAppsCount backlog", color = blackoutStyle.accentColor, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Filed into Folders:", color = blackoutStyle.textMutedColor, fontSize = 12.sp)
                Text("${totalAppsCount - unsortedAppsCount} sorted in $foldersCount folders", color = blackoutStyle.textPrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSeedStressApps,
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SEED 120+ APPS", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onClearStressApps,
                    colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("CLEAR TEST APPS", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRescanApps,
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.surfaceColor),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GunmetalGray),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = blackoutStyle.textPrimaryColor)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("RESCAN APPS", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp)
                }
                Button(
                    onClick = onClearIconCache,
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.surfaceColor),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GunmetalGray),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("CLEAR ICON CACHE", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp)
                }
            }
        }
    }
}
