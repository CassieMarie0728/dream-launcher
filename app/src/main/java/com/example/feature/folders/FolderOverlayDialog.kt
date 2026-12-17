package com.example.feature.folders

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.theme.getFolderShape
import com.example.feature.drawer.DrawerAppListRow
import com.example.feature.home.components.AppIconItem
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.parseHexColor

@Composable
fun FolderOverlayDialog(
    folder: FolderEntity,
    appsInside: List<AppEntry>,
    isListView: Boolean,
    onToggleViewMode: () -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onAppReturnToUnsorted: (AppEntry) -> Unit,
    onMoveAppToAnotherFolder: (AppEntry) -> Unit,
    onInspectApp: (AppEntry) -> Unit,
    onOpenInspector: (FolderEntity) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    var selectedAppForAction by remember { mutableStateOf<AppEntry?>(null) }
    var folderSearchQuery by remember { mutableStateOf("") }

    val filteredApps = remember(appsInside, folderSearchQuery) {
        if (folderSearchQuery.isBlank()) appsInside
        else {
            val q = folderSearchQuery.trim().lowercase()
            appsInside.filter {
                it.labelLower.contains(q) ||
                    (it.customLabel?.lowercase()?.contains(q) == true) ||
                    (it.searchAliases?.lowercase()?.contains(q) == true) ||
                    (it.notes?.lowercase()?.contains(q) == true)
            }
        }
    }

    val shape = remember(folder.shapeStyle) { getFolderShape(folder.shapeStyle, 20f) }
    val bgColor = remember(folder.backgroundColorHex, folder.bgOpacity) {
        parseHexColor(folder.backgroundColorHex, DarkTitaniumSurface).copy(alpha = folder.bgOpacity)
    }
    val accentColor = remember(folder.accentColorHex) {
        parseHexColor(folder.accentColorHex, BloodOathRed)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .testTag("folder_overlay_dialog"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = bgColor,
            shape = shape,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, accentColor),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clickable(enabled = false) {}
                .padding(2.dp)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name.uppercase(),
                            color = GhostSkinWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${appsInside.size} items • Folder Scope",
                            color = AftermathAsh,
                            fontSize = 11.sp
                        )
                    }

                    Row {
                        IconButton(onClick = onToggleViewMode) {
                            Icon(
                                imageVector = if (isListView) Icons.Default.GridView else Icons.AutoMirrored.Filled.ViewList,
                                contentDescription = "Toggle Folder Grid/List",
                                tint = GhostSkinWhite
                            )
                        }
                        IconButton(onClick = { onOpenInspector(folder) }) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Customize Folder",
                                tint = accentColor
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = AftermathAsh
                            )
                        }
                    }
                }

                // Folder-only Search Bar when folder has items
                if (appsInside.size > 4) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = folderSearchQuery,
                        onValueChange = { folderSearchQuery = it },
                        placeholder = {
                            Text("Search inside ${folder.name}...", color = AftermathAsh.copy(alpha = 0.7f), fontSize = 12.sp)
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = GhostSkinWhite,
                            unfocusedTextColor = GhostSkinWhite,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = GunmetalGray.copy(alpha = 0.5f)
                        ),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Inner Grid or List
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (appsInside.isEmpty()) "Empty folder. Long-press apps in drawer to move them here." else "No matches in ${folder.name}.",
                            color = AftermathAsh,
                            fontSize = 12.sp
                        )
                    }
                } else if (isListView) {
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((filteredApps.size * 72).coerceAtMost(360).dp)
                    ) {
                        items(filteredApps, key = { it.componentKey }) { app ->
                            DrawerAppListRow(
                                app = app,
                                folderName = null,
                                isSelected = false,
                                onClick = {
                                    onAppClick(app)
                                    onDismiss()
                                },
                                onLongClick = { selectedAppForAction = app }
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(folder.innerColumns.coerceIn(3, 5)),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((kotlin.math.ceil(filteredApps.size / folder.innerColumns.toDouble()) * 84).coerceAtMost(360.0).dp)
                    ) {
                        items(
                            items = filteredApps,
                            key = { it.componentKey }
                        ) { app ->
                            AppIconItem(
                                app = app,
                                iconSizeDp = 48f,
                                labelSizeSp = 10f,
                                showLabel = folder.showLabelsInside,
                                onClick = {
                                    onAppClick(app)
                                    onDismiss()
                                },
                                onLongClick = {
                                    selectedAppForAction = app
                                }
                            )
                        }
                    }
                }
            }
        }

        // Contextual action popup for app inside folder
        if (selectedAppForAction != null) {
            val app = selectedAppForAction!!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { selectedAppForAction = null },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = DarkTitaniumSurface,
                    shape = CutCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = app.customLabel ?: app.label,
                            color = GhostSkinWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(6.dp))
                                .clickable {
                                    onAppReturnToUnsorted(app)
                                    selectedAppForAction = null
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Restore, contentDescription = null, tint = BloodOathRed)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Return to Unsorted", color = GhostSkinWhite, fontSize = 13.sp)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(6.dp))
                                .clickable {
                                    onMoveAppToAnotherFolder(app)
                                    selectedAppForAction = null
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.DriveFileMove, contentDescription = null, tint = AftermathAsh)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Move to Another Folder", color = GhostSkinWhite, fontSize = 13.sp)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(6.dp))
                                .clickable {
                                    onInspectApp(app)
                                    selectedAppForAction = null
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Tune, contentDescription = null, tint = AftermathAsh)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Edit Name, Notes & Icon", color = GhostSkinWhite, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
