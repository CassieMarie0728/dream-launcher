package com.example.feature.folders

import android.os.Build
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.theme.BadgePlacement
import com.example.core.theme.NotificationBadgeMode
import com.example.core.theme.getFolderShape
import com.example.feature.drawer.DrawerAppListRow
import com.example.feature.home.components.AppIconItem
import com.example.feature.home.components.FolderIconItem
import com.example.feature.vault.VaultPinUnlockDialog
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor

@Composable
fun FolderOverlayDialog(
    initialFolder: FolderEntity,
    allFolders: List<FolderEntity>,
    folderAppsMap: Map<String, List<AppEntry>>,
    allApps: List<AppEntry> = emptyList(),
    appAlertCounts: Map<String, Int> = emptyMap(),
    badgeMode: NotificationBadgeMode = NotificationBadgeMode.COUNT,
    badgePlacement: BadgePlacement = BadgePlacement.TOP_END,
    globalBadgeColorHex: String = "#981518",
    showProfileBadges: Boolean = true,
    isListView: Boolean,
    onToggleViewMode: () -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onRemoveAppFromFolder: (AppEntry, FolderEntity) -> Unit,
    onMoveAppToAnotherFolder: (AppEntry) -> Unit,
    onLinkAppToAnotherFolder: (AppEntry) -> Unit,
    onAddAppsToFolder: (folderId: String, keys: List<String>, linkInsteadOfMove: Boolean) -> Unit = { _, _, _ -> },
    onInspectApp: (AppEntry) -> Unit,
    onOpenInspector: (FolderEntity) -> Unit,
    onToggleSortMode: (FolderEntity, String) -> Unit,
    onUpdateManualOrder: (FolderEntity, List<String>) -> Unit,
    onCreateSubFolder: (parentFolderId: String, name: String) -> Unit,
    hasVaultPin: Boolean = false,
    onVerifyPin: suspend (String) -> Boolean = { true },
    onDismiss: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    var folderStack by remember(initialFolder.folderId) { mutableStateOf(listOf(initialFolder.folderId)) }
    val currentFolderId = folderStack.lastOrNull() ?: initialFolder.folderId
    val foldersById = remember(allFolders) { allFolders.associateBy { it.folderId } }
    val currentFolder = foldersById[currentFolderId] ?: initialFolder

    val appsInside = folderAppsMap[currentFolder.folderId] ?: emptyList()
    val childSubFolders = remember(allFolders, currentFolder.folderId) {
        allFolders.filter { it.parentFolderId == currentFolder.folderId }
    }

    var isReorderMode by remember(currentFolder.folderId) { mutableStateOf(false) }
    var selectedAppForAction by remember { mutableStateOf<AppEntry?>(null) }
    var folderSearchQuery by remember(currentFolder.folderId) { mutableStateOf("") }
    var showSubFolderCreator by remember { mutableStateOf(false) }
    var newSubFolderName by remember { mutableStateOf("") }
    var showAddAppsPicker by remember { mutableStateOf(false) }
    var pendingLockedSubFolder by remember { mutableStateOf<FolderEntity?>(null) }

    BackHandler {
        when {
            pendingLockedSubFolder != null -> pendingLockedSubFolder = null
            showAddAppsPicker -> showAddAppsPicker = false
            showSubFolderCreator -> showSubFolderCreator = false
            selectedAppForAction != null -> selectedAppForAction = null
            isReorderMode -> isReorderMode = false
            folderStack.size > 1 -> folderStack = folderStack.dropLast(1)
            else -> onDismiss()
        }
    }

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

    val openingStyle = remember(currentFolder.openingStyle) {
        FolderOpeningStyle.fromId(currentFolder.openingStyle)
    }
    val sortMode = remember(currentFolder.sortMode) {
        FolderSortMode.fromId(currentFolder.sortMode)
    }

    val containerShape = remember(currentFolder.shapeStyle, currentFolder.cornerRadiusDp, openingStyle) {
        if (openingStyle == FolderOpeningStyle.FULL_PAGE) RectangleShape
        else getFolderShape(currentFolder.shapeStyle, currentFolder.cornerRadiusDp.coerceAtLeast(10f))
    }

    val effectiveAlpha = if (currentFolder.blurEnabled) {
        currentFolder.bgOpacity.coerceAtMost(0.92f)
    } else {
        currentFolder.bgOpacity
    }
    val bgColor = remember(currentFolder.backgroundColorHex, effectiveAlpha, blackoutStyle.surfaceColor) {
        parseHexColor(currentFolder.backgroundColorHex, blackoutStyle.surfaceColor).copy(alpha = effectiveAlpha)
    }
    val accentColor = remember(currentFolder.accentColorHex, blackoutStyle.accentColor) {
        parseHexColor(currentFolder.accentColorHex, blackoutStyle.accentColor)
    }

    val containerModifier = when (openingStyle) {
        FolderOpeningStyle.FULL_PAGE -> Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
        FolderOpeningStyle.COMPACT_POPUP -> Modifier
            .fillMaxWidth(0.84f)
            .padding(vertical = 24.dp)
        FolderOpeningStyle.CARD -> Modifier
            .fillMaxWidth(0.92f)
            .padding(vertical = 16.dp)
    }

    val contentPadding = when (openingStyle) {
        FolderOpeningStyle.COMPACT_POPUP -> 14.dp
        FolderOpeningStyle.CARD -> 18.dp
        FolderOpeningStyle.FULL_PAGE -> 20.dp
    }

    val maxGridHeight = when (openingStyle) {
        FolderOpeningStyle.COMPACT_POPUP -> 260
        FolderOpeningStyle.CARD -> 380
        FolderOpeningStyle.FULL_PAGE -> 900
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (openingStyle == FolderOpeningStyle.FULL_PAGE) 0.94f else 0.80f))
            .clickable(onClick = onDismiss)
            .testTag("folder_overlay_dialog"),
        contentAlignment = Alignment.Center
    ) {
        // Optional acrylic / frosted ambient glow backing when blurEnabled is true
        if (currentFolder.blurEnabled && openingStyle != FolderOpeningStyle.FULL_PAGE) {
            val glowMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(26.dp)
            } else {
                Modifier
            }
            Box(
                modifier = containerModifier
                    .then(glowMod)
                    .clip(containerShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.24f),
                                bgColor.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Surface(
            color = bgColor,
            shape = containerShape,
            border = if (openingStyle == FolderOpeningStyle.FULL_PAGE) null
            else androidx.compose.foundation.BorderStroke(1.5.dp, accentColor),
            modifier = containerModifier
                .clickable(enabled = false) {}
        ) {
            Box(
                modifier = Modifier
                    .then(if (openingStyle == FolderOpeningStyle.FULL_PAGE) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                    .then(
                        if (currentFolder.blurEnabled) {
                            Modifier.background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.08f),
                                        Color.Transparent,
                                        accentColor.copy(alpha = 0.06f)
                                    )
                                )
                            )
                        } else Modifier
                    )
            ) {
                Column(
                    modifier = Modifier
                        .then(if (openingStyle == FolderOpeningStyle.FULL_PAGE) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                        .padding(contentPadding)
                ) {
                    // Breadcrumbs if nested inside sub-folder
                    if (folderStack.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { folderStack = folderStack.dropLast(1) },
                                modifier = Modifier.testTag("folder_back_parent_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to parent folder",
                                    tint = accentColor
                                )
                            }
                            folderStack.forEachIndexed { idx, id ->
                                val crumb = foldersById[id]?.name ?: "Folder"
                                val isLast = idx == folderStack.lastIndex
                                Text(
                                    text = crumb.uppercase(),
                                    color = if (isLast) GhostSkinWhite else AftermathAsh,
                                    fontSize = 10.sp,
                                    fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(enabled = !isLast) {
                                            folderStack = folderStack.take(idx + 1)
                                        }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                )
                                if (!isLast) {
                                    Text("/", color = AftermathAsh, fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentFolder.name.uppercase(),
                                color = blackoutStyle.textPrimaryColor,
                                fontFamily = blackoutStyle.titleFontFamily,
                                fontSize = if (openingStyle == FolderOpeningStyle.COMPACT_POPUP) 15.sp else 17.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subText = buildString {
                                append("${appsInside.size} apps")
                                if (childSubFolders.isNotEmpty()) {
                                    append(" • ${childSubFolders.size} sub")
                                }
                                append(" • ${openingStyle.label}")
                            }
                            Text(
                                text = subText,
                                color = AftermathAsh,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (allApps.isNotEmpty()) {
                                IconButton(
                                    onClick = { showAddAppsPicker = true },
                                    modifier = Modifier.testTag("folder_add_apps_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LibraryAdd,
                                        contentDescription = "Add Apps to Folder",
                                        tint = accentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showSubFolderCreator = true },
                                modifier = Modifier.testTag("folder_add_subfolder_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CreateNewFolder,
                                    contentDescription = "New Sub-Folder",
                                    tint = GhostSkinWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = onToggleViewMode) {
                                Icon(
                                    imageVector = if (isListView) Icons.Default.GridView else Icons.AutoMirrored.Filled.ViewList,
                                    contentDescription = "Toggle Folder Grid/List",
                                    tint = GhostSkinWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { onOpenInspector(currentFolder) },
                                modifier = Modifier.testTag("folder_open_inspector_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Customize Folder",
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = AftermathAsh,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Sort Mode & Manual Reorder Toolbar
                    if (appsInside.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.35f))
                                    .border(1.dp, GunmetalGray.copy(alpha = 0.6f), CutCornerShape(6.dp))
                                    .clickable {
                                        val next = if (sortMode == FolderSortMode.ALPHABETICAL) "MANUAL" else "ALPHABETICAL"
                                        if (next == "ALPHABETICAL") isReorderMode = false
                                        onToggleSortMode(currentFolder, next)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("folder_sort_mode_chip")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.SwapVert,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "SORT: ${sortMode.label.uppercase()}",
                                        color = GhostSkinWhite,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (sortMode == FolderSortMode.MANUAL && folderSearchQuery.isBlank()) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CutCornerShape(6.dp))
                                        .background(if (isReorderMode) accentColor else Color.Black.copy(alpha = 0.35f))
                                        .border(1.dp, if (isReorderMode) accentColor else GunmetalGray.copy(alpha = 0.6f), CutCornerShape(6.dp))
                                        .clickable { isReorderMode = !isReorderMode }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("folder_reorder_toggle_chip")
                                ) {
                                    Text(
                                        text = if (isReorderMode) "DONE REORDERING" else "REORDER APPS",
                                        color = GhostSkinWhite,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Folder-only Search Bar when folder has items
                    if (appsInside.size > 4 && !isReorderMode) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = folderSearchQuery,
                            onValueChange = { folderSearchQuery = it },
                            placeholder = {
                                Text("Search inside ${currentFolder.name}...", color = AftermathAsh.copy(alpha = 0.7f), fontSize = 12.sp)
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

                    // Nested Sub-Folders Strip
                    if (childSubFolders.isNotEmpty() && folderSearchQuery.isBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "SUB-FOLDERS (${childSubFolders.size})",
                            color = AftermathAsh,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(childSubFolders, key = { it.folderId }) { subFolder ->
                                val subApps = folderAppsMap[subFolder.folderId] ?: emptyList()
                                val nestedCount = allFolders.count { it.parentFolderId == subFolder.folderId }
                                val subAlerts = subApps.sumOf { appAlertCounts[it.packageName] ?: 0 }
                                Box(modifier = Modifier.size(width = 72.dp, height = 78.dp)) {
                                    FolderIconItem(
                                        folder = subFolder,
                                        appsInside = subApps,
                                        subFoldersCount = nestedCount,
                                        iconSizeDp = 46f,
                                        labelSizeSp = 10f,
                                        showLabel = true,
                                        alertCount = subAlerts,
                                        badgeMode = badgeMode,
                                        badgePlacement = badgePlacement,
                                        globalBadgeColorHex = globalBadgeColorHex,
                                        onClick = {
                                            if (subFolder.isLocked && hasVaultPin) {
                                                pendingLockedSubFolder = subFolder
                                            } else {
                                                isReorderMode = false
                                                folderStack = folderStack + subFolder.folderId
                                            }
                                        },
                                        onLongClick = { onOpenInspector(subFolder) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val effectiveCols = currentFolder.innerColumns.coerceIn(3, 6)
                    val listOrGridModifier = if (openingStyle == FolderOpeningStyle.FULL_PAGE) {
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    } else {
                        val estHeight = if (isListView) {
                            (filteredApps.size * 72).coerceAtMost(maxGridHeight)
                        } else {
                            (kotlin.math.ceil(filteredApps.size / effectiveCols.toDouble()) * (if (isReorderMode) 118 else 86))
                                .toInt()
                                .coerceAtMost(maxGridHeight)
                        }
                        Modifier
                            .fillMaxWidth()
                            .height(estHeight.coerceAtLeast(140).dp)
                    }

                    // Inner Grid or List
                    if (filteredApps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (appsInside.isEmpty()) {
                                    if (childSubFolders.isNotEmpty()) "Apps live in sub-folders above, or move apps here from Drawer."
                                    else "Empty folder. Long-press apps in Drawer to file here."
                                } else "No matches in ${currentFolder.name}.",
                                color = AftermathAsh,
                                fontSize = 12.sp
                            )
                        }
                    } else if (isListView) {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = listOrGridModifier
                        ) {
                            itemsIndexed(filteredApps, key = { _, a -> a.componentKey }) { index, app ->
                                if (isReorderMode) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CutCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.3f))
                                            .border(1.dp, GunmetalGray.copy(alpha = 0.4f), CutCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = app.customLabel ?: app.label,
                                            color = GhostSkinWhite,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                if (index > 0) {
                                                    val keys = appsInside.map { it.componentKey }.toMutableList()
                                                    val item = keys.removeAt(index)
                                                    keys.add(index - 1, item)
                                                    onUpdateManualOrder(currentFolder, keys)
                                                }
                                            },
                                            enabled = index > 0
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                contentDescription = "Move Earlier",
                                                tint = if (index > 0) GhostSkinWhite else AftermathAsh.copy(alpha = 0.3f)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (index < appsInside.lastIndex) {
                                                    val keys = appsInside.map { it.componentKey }.toMutableList()
                                                    val item = keys.removeAt(index)
                                                    keys.add(index + 1, item)
                                                    onUpdateManualOrder(currentFolder, keys)
                                                }
                                            },
                                            enabled = index < appsInside.lastIndex
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "Move Later",
                                                tint = if (index < appsInside.lastIndex) GhostSkinWhite else AftermathAsh.copy(alpha = 0.3f)
                                            )
                                        }
                                    }
                                } else {
                                    DrawerAppListRow(
                                        app = app,
                                        folderName = null,
                                        isSelected = false,
                                        alertCount = appAlertCounts[app.packageName] ?: 0,
                                        badgeMode = badgeMode,
                                        globalBadgeColorHex = globalBadgeColorHex,
                                        showProfileBadge = showProfileBadges,
                                        onClick = {
                                            onAppClick(app)
                                            onDismiss()
                                        },
                                        onLongClick = { selectedAppForAction = app }
                                    )
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(effectiveCols),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = listOrGridModifier
                        ) {
                            itemsIndexed(
                                items = filteredApps,
                                key = { _, it -> it.componentKey }
                            ) { index, app ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(modifier = Modifier.height(74.dp)) {
                                        AppIconItem(
                                            app = app,
                                            iconSizeDp = 46f,
                                            labelSizeSp = 10f,
                                            showLabel = currentFolder.showLabelsInside,
                                            alertCount = appAlertCounts[app.packageName] ?: 0,
                                            badgeMode = badgeMode,
                                            badgePlacement = badgePlacement,
                                            globalBadgeColorHex = globalBadgeColorHex,
                                            showProfileBadge = showProfileBadges,
                                            onClick = {
                                                if (!isReorderMode) {
                                                    onAppClick(app)
                                                    onDismiss()
                                                }
                                            },
                                            onLongClick = {
                                                if (!isReorderMode) selectedAppForAction = app
                                            }
                                        )
                                    }
                                    if (isReorderMode) {
                                        Row(horizontalArrangement = Arrangement.Center) {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color.Black.copy(alpha = 0.45f))
                                                    .clickable(enabled = index > 0) {
                                                        val keys = appsInside.map { it.componentKey }.toMutableList()
                                                        val moved = keys.removeAt(index)
                                                        keys.add(index - 1, moved)
                                                        onUpdateManualOrder(currentFolder, keys)
                                                    }
                                                    .padding(4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                    contentDescription = "Move Left",
                                                    tint = if (index > 0) GhostSkinWhite else AftermathAsh.copy(alpha = 0.25f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color.Black.copy(alpha = 0.45f))
                                                    .clickable(enabled = index < appsInside.lastIndex) {
                                                        val keys = appsInside.map { it.componentKey }.toMutableList()
                                                        val moved = keys.removeAt(index)
                                                        keys.add(index + 1, moved)
                                                        onUpdateManualOrder(currentFolder, keys)
                                                    }
                                                    .padding(4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = "Move Right",
                                                    tint = if (index < appsInside.lastIndex) GhostSkinWhite else AftermathAsh.copy(alpha = 0.25f),
                                                    modifier = Modifier.size(16.dp)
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
        }

        // Contextual action popup for app inside folder
        if (selectedAppForAction != null) {
            val app = selectedAppForAction!!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { selectedAppForAction = null },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = blackoutStyle.surfaceColor,
                    shape = CutCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = app.customLabel ?: app.label,
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(6.dp))
                                .clickable {
                                    onRemoveAppFromFolder(app, currentFolder)
                                    selectedAppForAction = null
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Restore, contentDescription = null, tint = blackoutStyle.accentColor)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Remove from ${currentFolder.name}", color = blackoutStyle.textPrimaryColor, fontSize = 13.sp)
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
                                    onLinkAppToAnotherFolder(app)
                                    selectedAppForAction = null
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.AddLink, contentDescription = null, tint = AftermathAsh)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Also Link to Another Folder", color = GhostSkinWhite, fontSize = 13.sp)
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

        if (showSubFolderCreator) {
            AlertDialog(
                onDismissRequest = { showSubFolderCreator = false },
                containerColor = blackoutStyle.surfaceColor,
                title = {
                    Text(
                        "NEW SUB-FOLDER IN ${currentFolder.name.uppercase()}",
                        color = blackoutStyle.textPrimaryColor,
                        fontFamily = blackoutStyle.titleFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                },
                text = {
                    OutlinedTextField(
                        value = newSubFolderName,
                        onValueChange = { newSubFolderName = it },
                        placeholder = { Text("Sub-folder name...", color = blackoutStyle.textMutedColor.copy(alpha = 0.6f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = blackoutStyle.textPrimaryColor,
                            unfocusedTextColor = blackoutStyle.textPrimaryColor,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = GunmetalGray
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (newSubFolderName.isNotBlank()) {
                                onCreateSubFolder(currentFolder.folderId, newSubFolderName.trim())
                                newSubFolderName = ""
                                showSubFolderCreator = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor)
                    ) {
                        Text("CREATE", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSubFolderCreator = false }) {
                        Text("Cancel", color = blackoutStyle.textMutedColor)
                    }
                }
            )
        }

        if (showAddAppsPicker) {
            val existingKeys = remember(appsInside) { appsInside.map { it.componentKey }.toSet() }
            FolderAddAppsDialog(
                targetFolder = currentFolder,
                allApps = allApps,
                allFolders = allFolders,
                existingMemberKeys = existingKeys,
                onConfirmAdd = { selectedKeys, linkInstead ->
                    onAddAppsToFolder(currentFolder.folderId, selectedKeys, linkInstead)
                },
                onDismiss = { showAddAppsPicker = false }
            )
        }

        if (pendingLockedSubFolder != null) {
            val targetSub = pendingLockedSubFolder!!
            VaultPinUnlockDialog(
                onVerifyPin = onVerifyPin,
                onUnlocked = {
                    pendingLockedSubFolder = null
                    isReorderMode = false
                    folderStack = folderStack + targetSub.folderId
                },
                onDismiss = { pendingLockedSubFolder = null },
                title = "UNLOCK ${targetSub.name.uppercase()}",
                subtitle = "Enter your Vault PIN to open this sub-folder."
            )
        }
    }
}
