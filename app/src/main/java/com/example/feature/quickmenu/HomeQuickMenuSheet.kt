package com.example.feature.quickmenu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
fun HomeQuickMenuSheet(
    isLayoutLocked: Boolean,
    isRearrangeMode: Boolean,
    onToggleLayoutLocked: () -> Unit,
    onToggleRearrangeMode: () -> Unit,
    onOpenShelf: () -> Unit,
    onAddWebLink: () -> Unit,
    onAddWidgetClock: () -> Unit,
    onManagePages: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenHiddenVault: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenGridTuning: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    onOpenWorkspaceProfiles: () -> Unit = {}
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val accent = blackoutStyle.accentColor
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(onClick = onDismiss)
            .testTag("home_quick_menu_sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = blackoutStyle.surfaceColor,
            shape = CutCornerShape(topStart = 20.dp, topEnd = 20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, accent),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CHAOS COMMAND QUICK MENU",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = blackoutStyle.titleFontFamily,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (isLayoutLocked) "Home layout is LOCKED" else "Tactical workspace configuration",
                            color = if (isLayoutLocked) accent else blackoutStyle.textMutedColor,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = AftermathAsh)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                QuickMenuItem(
                    icon = if (isLayoutLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    title = if (isLayoutLocked) "Unlock Home Layout" else "Lock Home Layout",
                    subtitle = if (isLayoutLocked) "Allow removing or placing Home items" else "Prevent accidental Home page changes",
                    accentColor = accent,
                    onClick = {
                        onToggleLayoutLocked()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.OpenWith,
                    title = if (isRearrangeMode) "Exit Rearrange Mode" else "Rearrange Home Grid",
                    subtitle = if (isLayoutLocked) "Unlocks layout and lets you drag & swap items" else "Drag icons, folders, and widgets on the grid",
                    accentColor = accent,
                    onClick = {
                        onToggleRearrangeMode()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.Bookmarks,
                    title = "Open Home Shelf",
                    subtitle = "Notes, rabbit holes, and Android Share links",
                    accentColor = accent,
                    onClick = {
                        onOpenShelf()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.Language,
                    title = "Add Website Shortcut",
                    subtitle = "Create named URL shortcut on Home or Folder",
                    accentColor = accent,
                    onClick = {
                        onAddWebLink()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.AccessTime,
                    title = "Add Android Widget / Clock",
                    subtitle = "Bind system & app widgets or add Blackout Clock",
                    accentColor = accent,
                    onClick = {
                        onAddWidgetClock()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.Layers,
                    title = "Manage Home Pages",
                    subtitle = "Add, reorder, set default landing, or delete",
                    accentColor = accent,
                    onClick = {
                        onManagePages()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.Folder,
                    title = "Folder Library & Eviction",
                    subtitle = "Manage custom folders & evict from Unsorted",
                    accentColor = accent,
                    onClick = {
                        onOpenFolders()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.VisibilityOff,
                    title = "Hidden Vault",
                    subtitle = "Concealed apps & stealth PIN lock",
                    accentColor = accent,
                    onClick = {
                        onOpenHiddenVault()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.Style,
                    title = "Workspace Profiles",
                    subtitle = "Save & 1-tap switch complete Home, Theme & Folder setups",
                    accentColor = accent,
                    onClick = {
                        onOpenWorkspaceProfiles()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.Palette,
                    title = "Theme, Grid & Backups",
                    subtitle = "Presets, Grid/List drawer, JSON export & restore",
                    accentColor = accent,
                    onClick = {
                        onOpenSettings()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(CutCornerShape(8.dp))
            .background(Color(0xFF0F1113))
            .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CutCornerShape(6.dp))
                .background(accentColor.copy(alpha = 0.2f))
                .border(1.dp, accentColor.copy(alpha = 0.7f), CutCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GhostSkinWhite,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = GhostSkinWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = AftermathAsh,
                fontSize = 11.sp
            )
        }
    }
}
