package com.example.feature.widgets

import android.appwidget.AppWidgetProviderInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.theme.DashboardCardType
import com.example.core.theme.GridConfig
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
fun WidgetPickerSheet(
    gridConfig: GridConfig,
    onPickBuiltInClock: () -> Unit,
    onPickDashboardCard: (DashboardCardType) -> Unit,
    onPickAndroidWidget: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val blackoutStyle = LocalBlackoutStyle.current
    val context = LocalContext.current
    val pm = context.packageManager
    val widgetManager = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.widgetHostManager
    }

    val allProviders = remember(widgetManager) {
        widgetManager?.getInstalledProviders() ?: emptyList()
    }

    var searchQuery by remember { mutableStateOf("") }

    val filteredProviders = remember(allProviders, searchQuery) {
        if (searchQuery.isBlank()) allProviders
        else {
            val q = searchQuery.trim().lowercase()
            allProviders.filter { info ->
                val label = info.loadLabel(pm).lowercase()
                val pkg = info.provider.packageName.lowercase()
                label.contains(q) || pkg.contains(q)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .testTag("widget_picker_sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = blackoutStyle.surfaceColor,
            shape = CutCornerShape(topStart = 20.dp, topEnd = 20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(540.dp)
                .clickable(enabled = false) {}
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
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
                            text = "ADD WIDGET TO HOME",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = blackoutStyle.titleFontFamily
                        )
                        Text(
                            text = "${allProviders.size} system & app widgets available",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = blackoutStyle.textMutedColor)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search widgets or app names...", color = blackoutStyle.textMutedColor, fontSize = 12.sp) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = blackoutStyle.accentColor) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = blackoutStyle.textPrimaryColor,
                        unfocusedTextColor = blackoutStyle.textPrimaryColor,
                        focusedBorderColor = blackoutStyle.accentColor,
                        unfocusedBorderColor = GunmetalGray,
                        focusedContainerColor = blackoutStyle.bgColor,
                        unfocusedContainerColor = blackoutStyle.bgColor
                    ),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    // Built-in Tactical Clock Widget Option
                    if (searchQuery.isBlank() || "blackout clock".contains(searchQuery.trim().lowercase())) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(10.dp))
                                    .background(blackoutStyle.accentColor.copy(alpha = 0.12f))
                                    .border(1.dp, blackoutStyle.accentColor, CutCornerShape(10.dp))
                                    .clickable {
                                        onPickBuiltInClock()
                                        onDismiss()
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CutCornerShape(8.dp))
                                        .background(blackoutStyle.accentColor.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = null,
                                        tint = blackoutStyle.accentColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Blackout Tactical Clock",
                                        color = blackoutStyle.textPrimaryColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Built-in • Digital / Typewriter / Nixie / Minimal / Radar / Binary (5×2)",
                                        color = blackoutStyle.textMutedColor,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    // Built-in Tactical Dashboard Cards
                    DashboardCardType.entries.forEach { cardType ->
                        val q = searchQuery.trim().lowercase()
                        if (q.isBlank() || cardType.title.lowercase().contains(q) || cardType.subtitle.lowercase().contains(q)) {
                            item(key = "card_${cardType.name}") {
                                val cardIcon = when (cardType) {
                                    DashboardCardType.TELEMETRY -> Icons.Default.Memory
                                    DashboardCardType.EVICTION -> Icons.Default.Dashboard
                                    DashboardCardType.SHELF -> Icons.Default.Bookmarks
                                    DashboardCardType.RSS -> Icons.Default.RssFeed
                                    DashboardCardType.MEDIA -> Icons.Default.MusicNote
                                    DashboardCardType.CONTROLS -> Icons.Default.Tune
                                    DashboardCardType.FOCUS -> Icons.Default.Timer
                                    DashboardCardType.FREQUENT -> Icons.Default.Whatshot
                                    DashboardCardType.CALENDAR -> Icons.Default.CalendarMonth
                                    DashboardCardType.WEATHER -> Icons.Default.Cloud
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CutCornerShape(10.dp))
                                        .background(blackoutStyle.bgColor)
                                        .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.65f), CutCornerShape(10.dp))
                                        .clickable {
                                            onPickDashboardCard(cardType)
                                            onDismiss()
                                        }
                                        .padding(14.dp)
                                        .testTag("pick_dashboard_${cardType.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CutCornerShape(8.dp))
                                            .background(blackoutStyle.accentColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = cardIcon,
                                            contentDescription = null,
                                            tint = blackoutStyle.accentColor,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cardType.title,
                                            color = blackoutStyle.textPrimaryColor,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Dashboard Card • ${cardType.subtitle}",
                                            color = blackoutStyle.textMutedColor,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredProviders.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (allProviders.isEmpty()) "No external Android widgets detected on this profile." else "No matching widgets found.",
                                    color = AftermathAsh,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    } else {
                        items(filteredProviders, key = { it.provider.flattenToString() }) { info ->
                            val label = remember(info) { info.loadLabel(pm) }
                            val appName = remember(info) {
                                try {
                                    val ai = pm.getApplicationInfo(info.provider.packageName, 0)
                                    pm.getApplicationLabel(ai).toString()
                                } catch (_: Exception) {
                                    info.provider.packageName
                                }
                            }
                            val span = remember(info, gridConfig) {
                                widgetManager?.estimateSpan(info, gridConfig.columns, gridConfig.rows) ?: (2 to 2)
                            }
                            val iconBitmap = remember(info) {
                                try {
                                    val drawable = info.loadIcon(context, context.resources.displayMetrics.densityDpi)
                                        ?: info.loadPreviewImage(context, context.resources.displayMetrics.densityDpi)
                                    if (drawable is BitmapDrawable && drawable.bitmap != null) {
                                        drawable.bitmap
                                    } else if (drawable != null) {
                                        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                                        val canvas = Canvas(bmp)
                                        drawable.setBounds(0, 0, 96, 96)
                                        drawable.draw(canvas)
                                        bmp
                                    } else null
                                } catch (_: Exception) {
                                    null
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(10.dp))
                                    .background(Color(0xFF0F1113))
                                    .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(10.dp))
                                    .clickable {
                                        onPickAndroidWidget(info)
                                        onDismiss()
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap.asImageBitmap(),
                                            contentDescription = label,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Widgets,
                                            contentDescription = null,
                                            tint = AftermathAsh,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        color = GhostSkinWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$appName • ${span.first}×${span.second} cells",
                                        color = AftermathAsh,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
