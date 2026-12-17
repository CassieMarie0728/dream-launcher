package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.HomeItemEntity
import com.example.feature.drawer.AppDrawerScreen
import com.example.feature.drawer.FolderPickerModal
import com.example.feature.folders.FolderInspectorSheet
import com.example.feature.folders.FolderOverlayDialog
import com.example.feature.home.StrictGridPage
import com.example.feature.home.components.DockBar
import com.example.feature.pages.PageManagerSheet
import com.example.feature.quickmenu.HomeQuickMenuSheet
import com.example.feature.settings.SettingsScreen
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BlackoutHomeTheme
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.launch

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val themePreset by viewModel.themePreset.collectAsState()
    val gridConfig by viewModel.gridConfig.collectAsState()
    val unsortedApps by viewModel.unsortedApps.collectAsState()
    val allApps by viewModel.allApps.collectAsState()
    val dockApps by viewModel.dockApps.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val homePages by viewModel.homePages.collectAsState()
    val allHomeItems by viewModel.allHomeItems.collectAsState()
    val totalAppsCount by viewModel.totalAppsCount.collectAsState()
    val unsortedAppsCount by viewModel.unsortedAppsCount.collectAsState()
    val folderAppsMap by viewModel.folderAppsMap.collectAsState()

    val appsMap = remember(allApps) { allApps.associateBy { it.componentKey } }
    val foldersMap = remember(folders) { folders.associateBy { it.folderId } }

    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { homePages.size.coerceAtLeast(1) }
    )

    // UI state sheets
    var isDrawerOpen by remember { mutableStateOf(false) }
    var activeFolderOverlay by remember { mutableStateOf<FolderEntity?>(null) }
    var activeFolderInspector by remember { mutableStateOf<FolderEntity?>(null) }
    var isQuickMenuOpen by remember { mutableStateOf(false) }
    var isPageManagerOpen by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(false) }

    // Contextual App Actions Bottom Sheet
    var contextualAppAction by remember { mutableStateOf<AppEntry?>(null) }
    var showFolderPickerForSingleApp by remember { mutableStateOf(false) }

    // Target empty cell from long press
    var targetedEmptyCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    BlackoutHomeTheme(preset = themePreset) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(parseHexColor(themePreset.bgHex, VoidBlack))
                .testTag("blackout_home_root")
        ) {
            // Optional Subtle Texture Overlay (Grunge Metal / Static Grain)
            if (themePreset.textureOverlay != "NONE") {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = if (themePreset.textureOverlay == "STATIC_GRAIN") 6f else 18f
                    val strokeW = if (themePreset.textureOverlay == "STATIC_GRAIN") 1f else 1.5f
                    val alpha = if (themePreset.textureOverlay == "STATIC_GRAIN") 0.035f else 0.045f

                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = Color.White.copy(alpha = alpha),
                            start = Offset(0f, y),
                            end = Offset(size.width, y + 4f),
                            strokeWidth = strokeW
                        )
                        y += step
                    }
                }
            }

            // Main Home Screen Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Top Indicator row if multiple pages
                if (homePages.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        homePages.indices.forEach { index ->
                            val isSelected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(width = if (isSelected) 16.dp else 6.dp, height = 4.dp)
                                    .clip(CutCornerShape(2.dp))
                                    .background(
                                        if (isSelected) BloodOathRed
                                        else GunmetalGray.copy(alpha = 0.6f)
                                    )
                            )
                        }
                    }
                }

                // Horizontal Pager with Strict Grid Math
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { pageIndex ->
                    val page = homePages.getOrNull(pageIndex)
                    if (page != null) {
                        val pageItems = allHomeItems.filter { it.pageId == page.pageId }

                        StrictGridPage(
                            page = page,
                            items = pageItems,
                            appsMap = appsMap,
                            foldersMap = foldersMap,
                            folderAppsMap = folderAppsMap,
                            config = gridConfig,
                            onAppClick = { app -> viewModel.launchApp(app) },
                            onAppLongClick = { app -> contextualAppAction = app },
                            onFolderClick = { folder -> activeFolderOverlay = folder },
                            onFolderLongClick = { folder -> activeFolderInspector = folder },
                            onItemLongClick = { item ->
                                val app = appsMap[item.refId]
                                if (app != null) contextualAppAction = app
                            },
                            onClockClick = { viewModel.cycleClockStyle() },
                            onEmptyCellLongClick = { row, col ->
                                targetedEmptyCell = row to col
                                isQuickMenuOpen = true
                            }
                        )
                    }
                }

                // Dock Bar
                if (gridConfig.showDock) {
                    DockBar(
                        dockApps = dockApps,
                        iconSizeDp = gridConfig.iconSizeDp.coerceAtMost(50f),
                        onAppClick = { app -> viewModel.launchApp(app) },
                        onAppLongClick = { app -> contextualAppAction = app },
                        onOpenDrawer = { isDrawerOpen = true }
                    )
                }
            }

            // App Drawer Overlay Screen
            AnimatedVisibility(
                visible = isDrawerOpen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                AppDrawerScreen(
                    unsortedApps = unsortedApps,
                    allApps = allApps,
                    folders = folders,
                    folderAppsMap = folderAppsMap,
                    onAppClick = { app ->
                        viewModel.launchApp(app)
                        isDrawerOpen = false
                    },
                    onAppLongClick = { app -> contextualAppAction = app },
                    onFolderClick = { folder -> activeFolderOverlay = folder },
                    onFolderLongClick = { folder -> activeFolderInspector = folder },
                    onMoveAppsToFolder = { keys, folderId ->
                        viewModel.moveAppsToFolderAndEvict(keys, folderId)
                    },
                    onEvictAppsBackToUnsorted = { keys ->
                        viewModel.evictAppsBackToUnsorted(keys)
                    },
                    onCreateFolderAndMove = { keys, folderName ->
                        viewModel.createFolderAndMove(keys, folderName)
                    },
                    onCloseDrawer = { isDrawerOpen = false }
                )
            }

            // Folder Content Overlay Dialog
            if (activeFolderOverlay != null) {
                val folder = activeFolderOverlay!!
                val appsInside = folderAppsMap[folder.folderId] ?: emptyList()

                FolderOverlayDialog(
                    folder = folder,
                    appsInside = appsInside,
                    onAppClick = { app -> viewModel.launchApp(app) },
                    onAppReturnToUnsorted = { app ->
                        viewModel.evictAppsBackToUnsorted(listOf(app.componentKey))
                    },
                    onMoveAppToAnotherFolder = { app ->
                        contextualAppAction = app
                        showFolderPickerForSingleApp = true
                    },
                    onOpenInspector = { f ->
                        activeFolderOverlay = null
                        activeFolderInspector = f
                    },
                    onDismiss = { activeFolderOverlay = null }
                )
            }

            // Folder Style Inspector Sheet
            if (activeFolderInspector != null) {
                FolderInspectorSheet(
                    folder = activeFolderInspector!!,
                    onSave = { updated -> viewModel.updateFolder(updated) },
                    onDelete = { f -> viewModel.deleteFolder(f.folderId) },
                    onDismiss = { activeFolderInspector = null }
                )
            }

            // Quick Menu Sheet
            if (isQuickMenuOpen) {
                HomeQuickMenuSheet(
                    onAddWidgetClock = { viewModel.cycleClockStyle() },
                    onManagePages = { isPageManagerOpen = true },
                    onOpenFolders = { isDrawerOpen = true },
                    onOpenThemes = { isSettingsOpen = true },
                    onOpenGridTuning = { isSettingsOpen = true },
                    onOpenSettings = { isSettingsOpen = true },
                    onDismiss = { isQuickMenuOpen = false }
                )
            }

            // Page Manager Sheet
            if (isPageManagerOpen) {
                PageManagerSheet(
                    pages = homePages,
                    items = allHomeItems,
                    currentPageIndex = pagerState.currentPage,
                    onSelectPage = { index ->
                        coroutineScope.launch { pagerState.animateScrollToPage(index) }
                    },
                    onAddPage = { viewModel.addHomePage() },
                    onDeletePage = { id -> viewModel.deleteHomePage(id) },
                    onDismiss = { isPageManagerOpen = false }
                )
            }

            // Full Settings Screen
            if (isSettingsOpen) {
                SettingsScreen(
                    currentTheme = themePreset,
                    currentGrid = gridConfig,
                    totalAppsCount = totalAppsCount,
                    unsortedAppsCount = unsortedAppsCount,
                    foldersCount = folders.size,
                    onUpdateTheme = { id -> viewModel.updateTheme(id) },
                    onUpdateLayoutStyle = { style -> viewModel.updateLayoutStyle(style) },
                    onUpdateTexture = { texture -> viewModel.updateTexture(texture) },
                    onUpdateGrid = { cfg -> viewModel.updateGridConfig(cfg) },
                    onRescanApps = { viewModel.rescanApps() },
                    onSeedStressApps = { viewModel.seedStressTestApps() },
                    onClearStressApps = { viewModel.clearStressTestApps() },
                    onClearIconCache = { viewModel.clearIconCache() },
                    onClose = { isSettingsOpen = false }
                )
            }

            // Contextual Single-App Action Sheet
            if (contextualAppAction != null) {
                val app = contextualAppAction!!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.75f))
                        .clickable { contextualAppAction = null },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        color = DarkTitaniumSurface,
                        shape = CutCornerShape(topStart = 16.dp, topEnd = 16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = false) {}
                            .navigationBarsPadding()
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = app.label.uppercase(),
                                color = GhostSkinWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "${app.packageName} • ${if (app.isEvictedFromMainDrawer) "Sorted in folder" else "Unsorted"}",
                                color = AftermathAsh,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                            )

                            // Action: Add to Current Home Page
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(6.dp))
                                    .clickable {
                                        val curPage = homePages.getOrNull(pagerState.currentPage)
                                        if (curPage != null) {
                                            val cell = targetedEmptyCell ?: (3 to 0)
                                            viewModel.addItemToHomePage(curPage.pageId, app, cell.first, cell.second)
                                        }
                                        contextualAppAction = null
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = BloodOathRed)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Add to Current Home Page", color = GhostSkinWhite, fontSize = 13.sp)
                            }

                            // Action: Move to Folder
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(6.dp))
                                    .clickable {
                                        showFolderPickerForSingleApp = true
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = Icons.Default.DriveFileMove, contentDescription = null, tint = BloodOathRed)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Move to Folder & Evict", color = GhostSkinWhite, fontSize = 13.sp)
                            }

                            // Action: Pin / Unpin Dock
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(6.dp))
                                    .clickable {
                                        viewModel.toggleDockPin(app)
                                        contextualAppAction = null
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = Icons.Default.Bookmark, contentDescription = null, tint = BloodOathRed)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(if (app.pinnedToDock) "Unpin from Dock" else "Pin to Dock", color = GhostSkinWhite, fontSize = 13.sp)
                            }

                            // Action: App System Details
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(6.dp))
                                    .clickable {
                                        viewModel.openAppDetails(app)
                                        contextualAppAction = null
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = AftermathAsh)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("App System Info", color = GhostSkinWhite, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // Folder Picker modal for single app
            if (showFolderPickerForSingleApp && contextualAppAction != null) {
                val app = contextualAppAction!!
                FolderPickerModal(
                    folders = folders,
                    targetKeys = listOf(app.componentKey),
                    onSelectFolder = { folderId ->
                        viewModel.moveAppsToFolderAndEvict(listOf(app.componentKey), folderId)
                        showFolderPickerForSingleApp = false
                        contextualAppAction = null
                    },
                    onCreateNewFolder = { name ->
                        viewModel.createFolderAndMove(listOf(app.componentKey), name)
                        showFolderPickerForSingleApp = false
                        contextualAppAction = null
                    },
                    onDismiss = { showFolderPickerForSingleApp = false }
                )
            }
        }
    }
}
