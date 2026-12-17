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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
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

@Composable
fun HomeQuickMenuSheet(
    onAddWidgetClock: () -> Unit,
    onManagePages: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenGridTuning: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(onClick = onDismiss)
            .testTag("home_quick_menu_sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = DarkTitaniumSurface,
            shape = CutCornerShape(topStart = 20.dp, topEnd = 20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "BLACKOUT QUICK CONTROLS",
                            color = GhostSkinWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Tactical workspace configuration",
                            color = AftermathAsh,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = AftermathAsh)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                QuickMenuItem(
                    icon = Icons.Default.AccessTime,
                    title = "Clock Slot & Widgets",
                    subtitle = "Cycle Digital, Typewriter, Cyber Nixie styles",
                    accentColor = BloodOathRed,
                    onClick = {
                        onAddWidgetClock()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.Layers,
                    title = "Manage Home Pages",
                    subtitle = "Add, reorder, or delete HorizontalPager pages",
                    accentColor = BloodOathRed,
                    onClick = {
                        onManagePages()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.Folder,
                    title = "Folder Library & Eviction",
                    subtitle = "Manage custom folders & evict from Unsorted",
                    accentColor = BloodOathRed,
                    onClick = {
                        onOpenFolders()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.Palette,
                    title = "Theme & Aesthetic Presets",
                    subtitle = "Void Black, Gunmetal, Stealth Clean + grain",
                    accentColor = BloodOathRed,
                    onClick = {
                        onOpenThemes()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.GridOn,
                    title = "Strict Grid & Padding Sliders",
                    subtitle = "Live tuning for cols x rows, gap, and icon size",
                    accentColor = BloodOathRed,
                    onClick = {
                        onOpenGridTuning()
                        onDismiss()
                    }
                )

                QuickMenuItem(
                    icon = Icons.Default.Settings,
                    title = "Full Launcher Settings",
                    subtitle = "Switch Settings layout style, stress test 1000+ apps",
                    accentColor = BloodOathRed,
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
