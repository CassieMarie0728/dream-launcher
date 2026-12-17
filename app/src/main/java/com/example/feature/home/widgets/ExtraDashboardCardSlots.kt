package com.example.feature.home.widgets

import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.AppEntry
import com.example.core.theme.BadgePlacement
import com.example.core.theme.NotificationBadgeMode
import com.example.core.window.GestureSystemHelper
import com.example.core.window.MediaAndDeviceControlsHelper
import com.example.core.window.SystemPanelTarget
import com.example.feature.home.components.AppIconItem
import com.example.ui.FocusTimerState
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.delay

@Composable
fun MediaDeckDashboardCard(
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blackoutStyle = LocalBlackoutStyle.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var media by remember { mutableStateOf(MediaAndDeviceControlsHelper.readMediaDeckSnapshot(context)) }

    LaunchedEffect(refreshTick) {
        media = MediaAndDeviceControlsHelper.readMediaDeckSnapshot(context)
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(6_000L)
            media = MediaAndDeviceControlsHelper.readMediaDeckSnapshot(context)
        }
    }

    val volumeFraction = (media.volumeCurrent.toFloat() / media.volumeMax.toFloat()).coerceIn(0f, 1f)

    DashboardCardShell(
        testTag = "dashboard_media_card",
        onClick = { refreshTick++ },
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = media.trackTitle ?: if (media.isPlaying) "ACTIVE AUDIO STREAM" else "MEDIA DECK",
                        color = if (media.trackTitle != null) GhostSkinWhite else blackoutStyle.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${media.outputRouteLabel} • ${media.volumeCurrent}/${media.volumeMax}",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!media.artist.isNullOrBlank()) {
                Text(
                    text = media.artist!!,
                    color = AftermathAsh,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                // Live volume progress indicator when no artist metadata is shown
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CutCornerShape(2.dp))
                        .background(blackoutStyle.bgColor)
                        .border(0.75.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(if (media.isMuted) 0f else volumeFraction)
                            .background(blackoutStyle.accentColor)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaTransportTile(
                    icon = Icons.Default.SkipPrevious,
                    contentDescription = "Previous track",
                    onClick = {
                        MediaAndDeviceControlsHelper.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                        refreshTick++
                    },
                    modifier = Modifier.weight(1f)
                )
                MediaTransportTile(
                    icon = if (media.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (media.isPlaying) "Pause" else "Play",
                    highlighted = true,
                    onClick = {
                        MediaAndDeviceControlsHelper.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                        refreshTick++
                    },
                    modifier = Modifier.weight(1.25f)
                )
                MediaTransportTile(
                    icon = Icons.Default.SkipNext,
                    contentDescription = "Next track",
                    onClick = {
                        MediaAndDeviceControlsHelper.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                        refreshTick++
                    },
                    modifier = Modifier.weight(1f)
                )
                MediaTransportTile(
                    icon = Icons.AutoMirrored.Filled.VolumeDown,
                    contentDescription = "Volume down",
                    onClick = {
                        MediaAndDeviceControlsHelper.adjustMediaVolume(context, -1)
                        refreshTick++
                    },
                    modifier = Modifier.weight(0.9f)
                )
                MediaTransportTile(
                    icon = if (media.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Volume up",
                    onClick = {
                        MediaAndDeviceControlsHelper.adjustMediaVolume(context, 1)
                        refreshTick++
                    },
                    modifier = Modifier.weight(0.9f)
                )
                MediaTransportTile(
                    icon = Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = "Mute toggle",
                    highlighted = media.isMuted,
                    onClick = {
                        MediaAndDeviceControlsHelper.toggleMediaMute(context)
                        refreshTick++
                    },
                    modifier = Modifier.weight(0.85f)
                )
            }
        }
    }
}

@Composable
fun QuickControlsDashboardCard(
    isLayoutLocked: Boolean,
    onToggleLayoutLock: () -> Unit,
    onOpenSearch: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blackoutStyle = LocalBlackoutStyle.current
    var torchOn by remember { mutableStateOf(GestureSystemHelper.isTorchKnownOn()) }
    var ringerLabel by remember { mutableStateOf(MediaAndDeviceControlsHelper.readRingerModeLabel(context)) }

    DashboardCardShell(
        testTag = "dashboard_controls_card",
        onClick = {
            torchOn = GestureSystemHelper.isTorchKnownOn()
            ringerLabel = MediaAndDeviceControlsHelper.readRingerModeLabel(context)
        },
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "HARDWARE SWITCHBOARD",
                        color = blackoutStyle.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily,
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    text = if (isLayoutLocked) "LOCKED" else "UNLOCKED",
                    color = if (isLayoutLocked) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlSwitchTile(
                    icon = if (torchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                    label = if (torchOn) "TORCH ON" else "TORCH",
                    active = torchOn,
                    onClick = {
                        val next = GestureSystemHelper.toggleFlashlight(context)
                        if (next != null) {
                            torchOn = next
                        } else {
                            Toast.makeText(context, "Flashlight unavailable", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                ControlSwitchTile(
                    icon = when (ringerLabel) {
                        "SILENT" -> Icons.Default.VolumeMute
                        "VIBRATE" -> Icons.Default.Vibration
                        else -> Icons.Default.Notifications
                    },
                    label = ringerLabel,
                    active = ringerLabel != "RING",
                    onClick = {
                        ringerLabel = MediaAndDeviceControlsHelper.cycleRingerMode(context)
                    },
                    modifier = Modifier.weight(1f)
                )
                ControlSwitchTile(
                    icon = Icons.Default.Wifi,
                    label = "NET PANEL",
                    active = false,
                    onClick = { MediaAndDeviceControlsHelper.openSystemPanel(context, SystemPanelTarget.INTERNET) },
                    modifier = Modifier.weight(1f)
                )
                ControlSwitchTile(
                    icon = Icons.Default.Bluetooth,
                    label = "BT",
                    active = false,
                    onClick = { MediaAndDeviceControlsHelper.openSystemPanel(context, SystemPanelTarget.BLUETOOTH) },
                    modifier = Modifier.weight(0.8f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlSwitchTile(
                    icon = Icons.Default.Notifications,
                    label = "SHADE",
                    active = false,
                    onClick = {
                        if (!GestureSystemHelper.expandNotificationShade(context)) {
                            Toast.makeText(context, "Shade pull restricted on this OS build", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                ControlSwitchTile(
                    icon = Icons.Default.BrightnessMedium,
                    label = "DISPLAY",
                    active = false,
                    onClick = { MediaAndDeviceControlsHelper.openSystemPanel(context, SystemPanelTarget.DISPLAY) },
                    modifier = Modifier.weight(1f)
                )
                ControlSwitchTile(
                    icon = if (isLayoutLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    label = "GRID LOCK",
                    active = isLayoutLocked,
                    onClick = onToggleLayoutLock,
                    modifier = Modifier.weight(1f)
                )
                ControlSwitchTile(
                    icon = Icons.Default.Search,
                    label = "CMD",
                    active = false,
                    onClick = onOpenSearch,
                    modifier = Modifier.weight(0.8f)
                )
            }
        }
    }
}

@Composable
fun FocusTimerDashboardCard(
    timerState: FocusTimerState,
    onSelectMinutes: (Int) -> Unit,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val haptic = LocalHapticFeedback.current
    val presets = listOf(5, 15, 25, 45)
    val isFinished = timerState.remainingSeconds == 0

    DashboardCardShell(
        testTag = "dashboard_focus_card",
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onToggleRunning()
        },
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isFinished -> "SPRINT COMPLETE"
                            timerState.isRunning -> "FOCUS SPRINT // ACTIVE"
                            else -> "CHAOS FOCUS TIMER"
                        },
                        color = blackoutStyle.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily,
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    text = "${timerState.completedSessions} DONE",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = MediaAndDeviceControlsHelper.formatCountdown(timerState.remainingSeconds),
                    color = if (isFinished) blackoutStyle.accentColor else GhostSkinWhite,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MediaTransportTile(
                        icon = if (timerState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (timerState.isRunning) "Pause timer" else "Start timer",
                        highlighted = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleRunning()
                        },
                        modifier = Modifier.width(56.dp)
                    )
                    MediaTransportTile(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Reset timer",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onReset()
                        },
                        modifier = Modifier.width(48.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CutCornerShape(2.dp))
                        .background(blackoutStyle.bgColor)
                        .border(0.75.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(timerState.progressFraction)
                            .background(blackoutStyle.accentColor)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { mins ->
                        val selected = timerState.durationSeconds == mins * 60
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(5.dp))
                                .background(
                                    if (selected) blackoutStyle.accentColor.copy(alpha = 0.28f) else Color(0xFF0A0C0E)
                                )
                                .border(
                                    1.dp,
                                    if (selected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.5f),
                                    CutCornerShape(5.dp)
                                )
                                .clickable { onSelectMinutes(mins) }
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${mins}M",
                                color = if (selected) GhostSkinWhite else AftermathAsh,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FrequentAppsDashboardCard(
    allApps: List<AppEntry>,
    appAlertCounts: Map<String, Int>,
    badgeMode: NotificationBadgeMode,
    badgePlacement: BadgePlacement,
    globalBadgeColorHex: String,
    showProfileBadges: Boolean,
    onAppClick: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val topApps = remember(allApps) {
        MediaAndDeviceControlsHelper.selectTopFrequentApps(allApps, limit = 5)
    }

    DashboardCardShell(
        testTag = "dashboard_frequent_card",
        onClick = {},
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Whatshot,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "TOP CHAOS ROTATION",
                        color = blackoutStyle.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily,
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    text = "LIVE USAGE RANK",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            if (topApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Launch apps from Home or Drawer to build your Top 5 rotation.",
                        color = AftermathAsh,
                        fontSize = 11.sp
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    topApps.forEach { app ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            AppIconItem(
                                app = app,
                                iconSizeDp = 36f,
                                labelSizeSp = 9f,
                                showLabel = true,
                                badgeText = if ((appAlertCounts[app.packageName] ?: 0) == 0 && app.usageCount > 0) {
                                    "${app.usageCount}×"
                                } else null,
                                alertCount = appAlertCounts[app.packageName] ?: 0,
                                badgeMode = badgeMode,
                                badgePlacement = badgePlacement,
                                globalBadgeColorHex = globalBadgeColorHex,
                                showProfileBadge = showProfileBadges,
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaTransportTile(
    icon: ImageVector,
    contentDescription: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(6.dp))
            .background(if (highlighted) blackoutStyle.accentColor.copy(alpha = 0.28f) else Color(0xFF0A0C0E))
            .border(
                1.dp,
                if (highlighted) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.55f),
                CutCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = GhostSkinWhite,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ControlSwitchTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(6.dp))
            .background(if (active) blackoutStyle.accentColor.copy(alpha = 0.28f) else Color(0xFF0A0C0E))
            .border(
                1.dp,
                if (active) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.55f),
                CutCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) blackoutStyle.accentColor else GhostSkinWhite,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            color = GhostSkinWhite,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
