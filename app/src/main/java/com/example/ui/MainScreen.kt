package com.example.ui

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.CODE_VAULT_PAGE_ID
import com.example.core.data.local.CodeSnippetEntity
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.HomeItemEntity
import com.example.core.data.local.PROMPT_VAULT_PAGE_ID
import com.example.core.data.local.PromptEntryEntity
import com.example.core.data.local.isSpecialVaultPage
import com.example.core.theme.BadgePlacement
import com.example.core.theme.FontPreset
import com.example.core.theme.HomeGestureAction
import com.example.core.theme.HomePageTransition
import com.example.core.theme.NotificationBadgeMode
import com.example.core.theme.PageIndicatorStyle
import com.example.core.theme.WallpaperMode
import com.example.core.theme.decodePageMoods
import com.example.core.window.GestureSystemHelper
import com.example.feature.apps.AppInspectorSheet
import com.example.feature.apps.AppUsageQuickDialog
import com.example.feature.apps.EditAppIconSheet
import com.example.feature.apps.SwipeUpActionPickerDialog
import com.example.core.search.DustCollectorHelper
import com.example.feature.drawer.AppDrawerScreen
import com.example.feature.drawer.DrawerTab
import com.example.feature.drawer.DustCollectorRadarScreen
import com.example.feature.drawer.FolderPickerModal
import com.example.feature.drawer.SpeedSortBlitzScreen
import com.example.feature.edge.EdgePanelsOverlay
import com.example.feature.folders.FolderInspectorSheet
import com.example.feature.folders.FolderOverlayDialog
import com.example.feature.home.StrictGridPage
import com.example.feature.home.components.DockBar
import com.example.feature.home.components.PageIndicatorScrubBar
import com.example.feature.pages.PageManagerSheet
import com.example.feature.quickmenu.HomeQuickMenuSheet
import com.example.feature.quickmenu.WorkspaceProfilesSheet
import com.example.feature.settings.SettingsScreen
import com.example.feature.shelf.HomeShelfScreen
import com.example.feature.vault.HiddenVaultScreen
import com.example.feature.vault.VaultPinSetupDialog
import com.example.feature.vault.VaultPinUnlockDialog
import com.example.feature.vault.code.CodeSnippetEditorSheet
import com.example.feature.vault.code.CodeVaultHomePage
import com.example.feature.vault.prompts.PromptEditorSheet
import com.example.feature.vault.prompts.PromptVaultHomePage
import com.example.feature.vault.shared.GitHubRepoConfigDialog
import com.example.feature.weblinks.WebLinkCreatorDialog
import com.example.feature.widgets.WidgetPickerSheet
import com.example.feature.widgets.WidgetResizeDialog
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BlackoutHomeTheme
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.parseHexColor
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity

    val themePreset by viewModel.themePreset.collectAsState()
    val hasCustomPalette by viewModel.hasCustomPalette.collectAsState()
    val gridConfig by viewModel.gridConfig.collectAsState()
    val unsortedApps by viewModel.unsortedApps.collectAsState()
    val allApps by viewModel.allApps.collectAsState()
    val hiddenApps by viewModel.hiddenApps.collectAsState()
    val hasVaultPin by viewModel.hasVaultPin.collectAsState()
    val appAlertCounts by viewModel.appAlertCounts.collectAsState()
    val isNotificationAccessEnabled by viewModel.isNotificationListenerEnabled.collectAsState()
    val dockApps by viewModel.dockApps.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val homePages by viewModel.homePages.collectAsState()
    val allHomeItems by viewModel.allHomeItems.collectAsState()
    val shelfItems by viewModel.shelfItems.collectAsState()
    val archivedShelfItems by viewModel.archivedShelfItems.collectAsState()
    val totalAppsCount by viewModel.totalAppsCount.collectAsState()
    val unsortedAppsCount by viewModel.unsortedAppsCount.collectAsState()
    val folderAppsMap by viewModel.folderAppsMap.collectAsState()
    val undoStack by viewModel.undoStack.collectAsState()
    val lastUndoAction by viewModel.lastUndoAction.collectAsState()
    val installedIconPacks by viewModel.installedIconPacks.collectAsState()
    val rssArticles by viewModel.rssArticles.collectAsState()
    val isRefreshingRss by viewModel.isRefreshingRss.collectAsState()
    val rssError by viewModel.rssError.collectAsState()
    val focusTimer by viewModel.focusTimer.collectAsState()
    val workspaceProfiles by viewModel.workspaceProfiles.collectAsState()
    val codeSnippets by viewModel.codeSnippets.collectAsState()
    val promptEntries by viewModel.promptEntries.collectAsState()
    val codeRepoConfig by viewModel.codeRepoConfig.collectAsState()
    val promptRepoConfig by viewModel.promptRepoConfig.collectAsState()
    val shelfRepoConfig by viewModel.shelfRepoConfig.collectAsState()
    val isCodeSyncing by viewModel.isCodeSyncing.collectAsState()
    val isPromptSyncing by viewModel.isPromptSyncing.collectAsState()
    val isShelfSyncing by viewModel.isShelfSyncing.collectAsState()
    val codeSyncMessage by viewModel.codeSyncMessage.collectAsState()
    val promptSyncMessage by viewModel.promptSyncMessage.collectAsState()
    val shelfSyncMessage by viewModel.shelfSyncMessage.collectAsState()
    val mcpServers by viewModel.mcpServers.collectAsState()

    val appsMap = remember(allApps) { allApps.associateBy { it.componentKey } }
    val foldersMap = remember(folders) { folders.associateBy { it.folderId } }

    val coroutineScope = rememberCoroutineScope()
    val defaultPageIndex = remember(homePages) {
        homePages.indexOfFirst { it.isDefaultLanding }.takeIf { it >= 0 } ?: 0
    }
    val pagerState = rememberPagerState(
        initialPage = defaultPageIndex,
        pageCount = { homePages.size.coerceAtLeast(1) }
    )

    var didInitPage by remember { mutableStateOf(false) }
    LaunchedEffect(homePages.size) {
        if (!didInitPage && homePages.isNotEmpty()) {
            didInitPage = true
            if (defaultPageIndex in homePages.indices) {
                pagerState.scrollToPage(defaultPageIndex)
            }
        }
    }

    // Bind permission launcher for native Android widgets
    val widgetBindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.handleWidgetBindPermissionResult(
            granted = result.resultCode == Activity.RESULT_OK,
            activity = activity
        )
    }

    // UI state sheets
    var isDrawerOpen by remember { mutableStateOf(false) }
    var drawerInitialTab by remember { mutableStateOf(DrawerTab.UNSORTED) }
    var drawerFocusSearch by remember { mutableStateOf(false) }
    var isShelfOpen by remember { mutableStateOf(false) }
    var shelfInitialTab by remember { mutableStateOf("NOTES") }
    var activeFolderOverlay by remember { mutableStateOf<FolderEntity?>(null) }
    var activeFolderInspector by remember { mutableStateOf<FolderEntity?>(null) }
    var activeAppInspector by remember { mutableStateOf<AppEntry?>(null) }
    var activeEditAppIcon by remember { mutableStateOf<AppEntry?>(null) }
    var activeAppUsageDialog by remember { mutableStateOf<AppEntry?>(null) }
    var drawerPendingSelectKey by remember { mutableStateOf<String?>(null) }
    var isQuickMenuOpen by remember { mutableStateOf(false) }
    var isPageManagerOpen by remember { mutableStateOf(false) }
    var isProfilesSheetOpen by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var isBlitzOpen by remember { mutableStateOf(false) }
    var isDustRadarOpen by remember { mutableStateOf(false) }
    var isHiddenVaultOpen by remember { mutableStateOf(false) }
    val dustyApps = remember(allApps, gridConfig.labsDustRadarDaysThreshold) {
        DustCollectorHelper.findDustyApps(allApps, gridConfig.labsDustRadarDaysThreshold)
    }
    var showVaultPinPrompt by remember { mutableStateOf(false) }
    var pendingLockedAppLaunch by remember { mutableStateOf<Pair<AppEntry, Boolean>?>(null) }
    var pendingLockedFolderOpen by remember { mutableStateOf<FolderEntity?>(null) }
    var pendingPinSetupAfterAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Code Vault & Prompt Vault editor / repo dialogs
    var showSnippetEditor by remember { mutableStateOf(false) }
    var editingSnippet by remember { mutableStateOf<CodeSnippetEntity?>(null) }
    var showPromptEditor by remember { mutableStateOf(false) }
    var editingPrompt by remember { mutableStateOf<PromptEntryEntity?>(null) }
    var showCodeRepoDialog by remember { mutableStateOf(false) }
    var showPromptRepoDialog by remember { mutableStateOf(false) }
    var showShelfRepoDialog by remember { mutableStateOf(false) }

    // Rearrange / Drag-and-drop & Swipe-Up action states
    var isRearrangeMode by remember { mutableStateOf(false) }
    var isDraggingHomeItem by remember { mutableStateOf(false) }
    var activeSwipeUpPickerItem by remember { mutableStateOf<HomeItemEntity?>(null) }

    LaunchedEffect(gridConfig.isLayoutLocked) {
        if (gridConfig.isLayoutLocked && isRearrangeMode) {
            isRearrangeMode = false
            isDraggingHomeItem = false
        }
    }

    BackHandler(enabled = isRearrangeMode) {
        isRearrangeMode = false
        isDraggingHomeItem = false
    }

    // Widget sheets
    var isWidgetPickerOpen by remember { mutableStateOf(false) }
    var replacingWidgetItem by remember { mutableStateOf<HomeItemEntity?>(null) }
    var activeWidgetResizeItem by remember { mutableStateOf<HomeItemEntity?>(null) }

    // Web link creator state
    var showWebLinkCreator by remember { mutableStateOf(false) }
    var webLinkInitialTitle by remember { mutableStateOf("") }
    var webLinkInitialUrl by remember { mutableStateOf("") }

    // Contextual App / HomeItem Actions Bottom Sheet
    var contextualAppAction by remember { mutableStateOf<Pair<AppEntry, HomeItemEntity?>?>(null) }
    var contextualFolderAction by remember { mutableStateOf<Pair<FolderEntity, HomeItemEntity?>?>(null) }
    var showFolderPickerForSingleApp by remember { mutableStateOf(false) }
    var linkSingleAppInsteadOfMove by remember { mutableStateOf(false) }

    // Target empty cell from long press
    var targetedEmptyCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(defaultPageIndex, gridConfig.reducedMotion) {
        viewModel.homePressEvents.collect {
            isDrawerOpen = false
            drawerFocusSearch = false
            isShelfOpen = false
            activeFolderOverlay = null
            activeFolderInspector = null
            activeAppInspector = null
            activeEditAppIcon = null
            activeAppUsageDialog = null
            drawerPendingSelectKey = null
            isQuickMenuOpen = false
            isPageManagerOpen = false
            isProfilesSheetOpen = false
            isSettingsOpen = false
            isBlitzOpen = false
            isDustRadarOpen = false
            isHiddenVaultOpen = false
            showVaultPinPrompt = false
            pendingLockedAppLaunch = null
            pendingLockedFolderOpen = null
            pendingPinSetupAfterAction = null
            isRearrangeMode = false
            isDraggingHomeItem = false
            activeSwipeUpPickerItem = null
            isWidgetPickerOpen = false
            replacingWidgetItem = null
            activeWidgetResizeItem = null
            showWebLinkCreator = false
            contextualAppAction = null
            contextualFolderAction = null
            showFolderPickerForSingleApp = false
            targetedEmptyCell = null
            showSnippetEditor = false
            editingSnippet = null
            showPromptEditor = false
            editingPrompt = null
            showCodeRepoDialog = false
            showPromptRepoDialog = false
            showShelfRepoDialog = false
            if (homePages.isNotEmpty() && defaultPageIndex in homePages.indices && pagerState.currentPage != defaultPageIndex) {
                if (gridConfig.reducedMotion) pagerState.scrollToPage(defaultPageIndex)
                else pagerState.animateScrollToPage(defaultPageIndex)
            }
        }
    }

    fun requestOpenHiddenVault() {
        if (hasVaultPin) {
            showVaultPinPrompt = true
        } else {
            isHiddenVaultOpen = true
        }
    }

    fun requestLaunchApp(app: AppEntry, forceFreeform: Boolean = false) {
        if (app.isLocked && hasVaultPin) {
            pendingLockedAppLaunch = app to forceFreeform
        } else {
            viewModel.launchApp(app, forceFreeform = forceFreeform)
        }
    }

    fun requestOpenFolder(folder: FolderEntity) {
        if (folder.isLocked && hasVaultPin) {
            pendingLockedFolderOpen = folder
        } else {
            activeFolderOverlay = folder
        }
    }

    fun executeHomeGesture(action: HomeGestureAction, assignedAppKey: String? = null) {
        when (action) {
            HomeGestureAction.NONE -> {}
            HomeGestureAction.OPEN_DRAWER -> {
                drawerInitialTab = DrawerTab.UNSORTED
                drawerFocusSearch = false
                isDrawerOpen = true
            }
            HomeGestureAction.OPEN_DRAWER_SEARCH -> {
                drawerInitialTab = DrawerTab.ALL
                drawerFocusSearch = true
                isDrawerOpen = true
            }
            HomeGestureAction.OPEN_SHELF -> {
                shelfInitialTab = "NOTES"
                isShelfOpen = true
            }
            HomeGestureAction.OPEN_QUICK_MENU -> isQuickMenuOpen = true
            HomeGestureAction.OPEN_PAGE_MANAGER -> isPageManagerOpen = true
            HomeGestureAction.OPEN_HIDDEN_VAULT -> requestOpenHiddenVault()
            HomeGestureAction.OPEN_SETTINGS -> isSettingsOpen = true
            HomeGestureAction.TOGGLE_LAYOUT_LOCK -> viewModel.toggleLayoutLocked()
            HomeGestureAction.EXPAND_NOTIFICATIONS -> {
                if (!GestureSystemHelper.expandNotificationShade(context)) {
                    Toast.makeText(context, "Unable to expand notification shade on this OS build", Toast.LENGTH_SHORT).show()
                }
            }
            HomeGestureAction.TOGGLE_FLASHLIGHT -> {
                when (GestureSystemHelper.toggleFlashlight(context)) {
                    true -> Toast.makeText(context, "Flashlight ON", Toast.LENGTH_SHORT).show()
                    false -> Toast.makeText(context, "Flashlight OFF", Toast.LENGTH_SHORT).show()
                    null -> Toast.makeText(context, "Flashlight unavailable", Toast.LENGTH_SHORT).show()
                }
            }
            HomeGestureAction.LAUNCH_APP -> {
                val target = assignedAppKey?.let { appsMap[it] }
                if (target != null) {
                    requestLaunchApp(target)
                } else {
                    Toast.makeText(context, "Assign an app in Gesture Settings", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val drawerEnter = if (gridConfig.reducedMotion) EnterTransition.None else (slideInVertically(initialOffsetY = { it }) + fadeIn())
    val drawerExit = if (gridConfig.reducedMotion) ExitTransition.None else (slideOutVertically(targetOffsetY = { it }) + fadeOut())

    val activeFontPreset = remember(gridConfig.fontPreset) { FontPreset.fromName(gridConfig.fontPreset) }
    val activeTitleFontPreset = remember(gridConfig.titleFontPreset) { FontPreset.fromName(gridConfig.titleFontPreset) }
    val activeWallpaperMode = remember(gridConfig.wallpaperMode) { WallpaperMode.fromName(gridConfig.wallpaperMode) }
    var customWallpaperBitmap by remember(gridConfig.customWallpaperPath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(gridConfig.customWallpaperPath, activeWallpaperMode) {
        if (activeWallpaperMode == WallpaperMode.CUSTOM && !gridConfig.customWallpaperPath.isNullOrBlank()) {
            customWallpaperBitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    BitmapFactory.decodeFile(gridConfig.customWallpaperPath)
                } catch (_: Exception) {
                    null
                }
            }
        } else {
            customWallpaperBitmap = null
        }
    }

    val rootBgColor = if (activeWallpaperMode == WallpaperMode.SYSTEM) {
        Color.Transparent
    } else {
        parseHexColor(themePreset.bgHex, VoidBlack)
    }

    BlackoutHomeTheme(
        preset = themePreset,
        titleFontPreset = activeTitleFontPreset,
        fontPreset = activeFontPreset,
        customTitleFontPath = gridConfig.customTitleFontPath,
        customLabelFontPath = gridConfig.customLabelFontPath,
        labelColorHex = gridConfig.labelColorHex,
        labelShadowEnabled = gridConfig.labelShadowEnabled
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(rootBgColor)
                .testTag("blackout_home_root")
        ) {
            if (activeWallpaperMode == WallpaperMode.CUSTOM && customWallpaperBitmap != null) {
                val grayscaleFilter = if (gridConfig.wallpaperGrayscale) {
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                } else null

                Image(
                    bitmap = customWallpaperBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = grayscaleFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (gridConfig.wallpaperBlurDp > 0.5f) {
                                Modifier.blur(gridConfig.wallpaperBlurDp.dp)
                            } else Modifier
                        )
                )
            }

            if (themePreset.textureOverlay != "NONE") {
                if (themePreset.textureOverlay == "BURNT_PAPER") {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF4A3728).copy(alpha = 0.08f),
                                        Color(0xFF2B1D14).copy(alpha = 0.14f),
                                        Color(0xFF0A0605).copy(alpha = 0.42f)
                                    )
                                )
                            )
                    )
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (themePreset.textureOverlay) {
                        "BURNT_PAPER" -> {
                            // Subtle sepia paper fibers
                            var y = 0f
                            var rowIdx = 0
                            while (y < size.height) {
                                val wobble = ((rowIdx * 17) % 9) - 4f
                                drawLine(
                                    color = Color(0xFFD2B48C).copy(alpha = 0.032f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y + wobble),
                                    strokeWidth = 1.2f
                                )
                                y += 14f
                                rowIdx++
                            }
                            // Scorched edge charcoal embers & parchment speckles
                            for (i in 0 until 72) {
                                val rx = ((i * 7919) % 1000) / 1000f
                                val ry = ((i * 6271) % 1000) / 1000f
                                val radius = 2.5f + ((i * 31) % 7)
                                val edgeBias = (kotlin.math.abs(rx - 0.5f) + kotlin.math.abs(ry - 0.5f))
                                val emberAlpha = (0.04f + edgeBias * 0.08f).coerceAtMost(0.14f)
                                drawCircle(
                                    color = if (i % 3 == 0) Color(0xFF6B3E26).copy(alpha = emberAlpha)
                                    else Color(0xFF140D09).copy(alpha = emberAlpha + 0.05f),
                                    radius = radius,
                                    center = Offset(rx * size.width, ry * size.height)
                                )
                            }
                        }

                        else -> {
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
                }
            }

            if (gridConfig.wallpaperVignette > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = gridConfig.wallpaperVignette.coerceIn(0f, 0.9f))
                                )
                            )
                        )
                )
            }

            val pageMoods = remember(gridConfig.pageMoodsJson) { decodePageMoods(gridConfig.pageMoodsJson) }
            val activePageEntity = homePages.getOrNull(pagerState.currentPage)
            val activePageMood = activePageEntity?.let { pageMoods[it.pageId] }
            val totalDimAlpha = (gridConfig.wallpaperDimAlpha + (activePageMood?.dimAlpha ?: 0f)).coerceIn(0f, 0.92f)

            if (totalDimAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = totalDimAlpha))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                val baseAccent = parseHexColor(themePreset.accentHex, BloodOathRed)
                val activeAccent = activePageMood?.accentHex?.let { parseHexColor(it, baseAccent) } ?: baseAccent
                val activeSurface = parseHexColor(themePreset.surfaceHex, DarkTitaniumSurface)
                val activeTextPrimary = parseHexColor(themePreset.textPrimaryHex, GhostSkinWhite)
                val activeTextMuted = parseHexColor(themePreset.textMutedHex, AftermathAsh)
                val activeIndicatorStyle = PageIndicatorStyle.fromId(activePageMood?.pageIndicatorStyle)

                PageIndicatorScrubBar(
                    pages = homePages,
                    currentPageIndex = pagerState.currentPage,
                    pageMoods = pageMoods,
                    activeStyle = activeIndicatorStyle,
                    activeAccent = activeAccent,
                    surfaceColor = activeSurface,
                    textPrimaryColor = activeTextPrimary,
                    textMutedColor = activeTextMuted,
                    isLayoutLocked = gridConfig.isLayoutLocked,
                    reducedMotion = gridConfig.reducedMotion,
                    onJumpToPage = { idx ->
                        coroutineScope.launch {
                            if (gridConfig.reducedMotion) pagerState.scrollToPage(idx)
                            else pagerState.animateScrollToPage(idx)
                        }
                    },
                    onScrubPage = { idx ->
                        coroutineScope.launch {
                            pagerState.scrollToPage(idx)
                        }
                    }
                )

                AnimatedVisibility(
                    visible = isRearrangeMode && homePages.getOrNull(pagerState.currentPage)?.isSpecialVaultPage() != true
                ) {
                    val activeSurface = parseHexColor(themePreset.surfaceHex, DarkTitaniumSurface)
                    val activeTextPrimary = parseHexColor(themePreset.textPrimaryHex, GhostSkinWhite)
                    val activeTextMuted = parseHexColor(themePreset.textMutedHex, AftermathAsh)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(CutCornerShape(8.dp))
                            .background(activeSurface.copy(alpha = 0.92f))
                            .border(1.dp, activeAccent, CutCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "REARRANGE GRID MODE",
                                color = activeTextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Drag icons, folders, or widgets to move or swap",
                                color = activeTextMuted,
                                fontSize = 10.sp
                            )
                        }
                        Button(
                            onClick = {
                                isRearrangeMode = false
                                isDraggingHomeItem = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = activeAccent),
                            shape = CutCornerShape(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("DONE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isDraggingHomeItem,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { pageIndex ->
                    val page = homePages.getOrNull(pageIndex)
                    if (page != null) {
                        val pageItems = allHomeItems.filter { it.pageId == page.pageId }
                        val pageTransition = remember(gridConfig.pageTransitionStyle, gridConfig.reducedMotion) {
                            if (gridConfig.reducedMotion) HomePageTransition.SLIDE
                            else HomePageTransition.fromId(gridConfig.pageTransitionStyle)
                        }
                        val pageModifier = Modifier.graphicsLayer {
                            if (pageTransition == HomePageTransition.SLIDE) return@graphicsLayer
                            val offset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                            val absOffset = abs(offset).coerceIn(0f, 1f)
                            when (pageTransition) {
                                HomePageTransition.DEPTH_FADE -> {
                                    alpha = 1f - absOffset * 0.45f
                                    val s = 1f - absOffset * 0.08f
                                    scaleX = s
                                    scaleY = s
                                }
                                HomePageTransition.CUBE_TILT -> {
                                    cameraDistance = 16f * density
                                    rotationY = offset * -18f
                                    alpha = 1f - absOffset * 0.3f
                                }
                                HomePageTransition.STACK_ZOOM -> {
                                    val s = 1f - absOffset * 0.14f
                                    scaleX = s
                                    scaleY = s
                                    alpha = 1f - absOffset * 0.5f
                                }
                                HomePageTransition.SLIDE -> {}
                            }
                        }

                        val pageMoodForIndex = pageMoods[page.pageId]
                        val vaultAccentOverride = pageMoodForIndex?.accentHex?.let {
                            parseHexColor(it, activeAccent)
                        }

                        when (page.pageId) {
                            CODE_VAULT_PAGE_ID -> {
                                CodeVaultHomePage(
                                    snippets = codeSnippets,
                                    repoConfig = codeRepoConfig,
                                    isSyncing = isCodeSyncing,
                                    lastSyncMessage = codeSyncMessage,
                                    accentOverride = vaultAccentOverride,
                                    onCreateSnippet = {
                                        editingSnippet = null
                                        showSnippetEditor = true
                                    },
                                    onEditSnippet = { snippet ->
                                        editingSnippet = snippet
                                        showSnippetEditor = true
                                    },
                                    onToggleFavorite = { snippet ->
                                        viewModel.toggleSnippetFavorite(snippet)
                                    },
                                    onOpenRepoConfig = { showCodeRepoDialog = true },
                                    onSyncNow = { viewModel.syncAllCodeSnippets() },
                                    modifier = pageModifier
                                )
                            }
                            PROMPT_VAULT_PAGE_ID -> {
                                PromptVaultHomePage(
                                    prompts = promptEntries,
                                    repoConfig = promptRepoConfig,
                                    isSyncing = isPromptSyncing,
                                    lastSyncMessage = promptSyncMessage,
                                    accentOverride = vaultAccentOverride,
                                    onCreatePrompt = {
                                        editingPrompt = null
                                        showPromptEditor = true
                                    },
                                    onEditPrompt = { prompt ->
                                        editingPrompt = prompt
                                        showPromptEditor = true
                                    },
                                    onToggleFavorite = { prompt ->
                                        viewModel.togglePromptFavorite(prompt)
                                    },
                                    onOpenRepoConfig = { showPromptRepoDialog = true },
                                    onSyncNow = { viewModel.syncAllPrompts() },
                                    modifier = pageModifier
                                )
                            }
                            else -> StrictGridPage(
                            page = page,
                            modifier = pageModifier,
                            items = pageItems,
                            appsMap = appsMap,
                            foldersMap = foldersMap,
                            folderAppsMap = folderAppsMap,
                            config = gridConfig,
                            appAlertCounts = appAlertCounts,
                            totalAppsCount = totalAppsCount,
                            unsortedAppsCount = unsortedAppsCount,
                            foldersCount = folders.size,
                            shelfItems = shelfItems,
                            rssArticles = rssArticles,
                            isRefreshingRss = isRefreshingRss,
                            isRearrangeMode = isRearrangeMode,
                            onDraggingChanged = { dragging -> isDraggingHomeItem = dragging },
                            onMoveOrSwapItem = { source, row, col ->
                                viewModel.moveOrSwapHomeItem(source, row, col)
                            },
                            onSwipeUpItem = { item ->
                                val targetKey = item.swipeUpTargetKey
                                val targetApp = when {
                                    targetKey == "OPEN_FIRST_IN_FOLDER" && item.itemType == "FOLDER" ->
                                        folderAppsMap[item.refId]?.firstOrNull()
                                    targetKey != null -> appsMap[targetKey]
                                    else -> null
                                }
                                if (targetApp != null) {
                                    requestLaunchApp(targetApp)
                                } else {
                                    viewModel.triggerHomeItemSwipeUp(item)
                                }
                            },
                            onHomeSwipeUp = {
                                executeHomeGesture(
                                    action = HomeGestureAction.fromName(gridConfig.swipeUpGesture),
                                    assignedAppKey = gridConfig.swipeUpAppKey
                                )
                            },
                            onHomeSwipeDown = {
                                executeHomeGesture(
                                    action = HomeGestureAction.fromName(gridConfig.swipeDownGesture),
                                    assignedAppKey = gridConfig.swipeDownAppKey
                                )
                            },
                            onHomeDoubleTap = {
                                executeHomeGesture(
                                    action = HomeGestureAction.fromName(gridConfig.doubleTapGesture),
                                    assignedAppKey = gridConfig.doubleTapAppKey
                                )
                            },
                            onAppClick = { app -> requestLaunchApp(app) },
                            onAppHomeItemLongClick = { homeItem, app ->
                                contextualAppAction = app to homeItem
                            },
                            onFolderClick = { folder -> requestOpenFolder(folder) },
                            onFolderHomeItemLongClick = { homeItem, folder ->
                                contextualFolderAction = folder to homeItem
                            },
                            onClockClick = { viewModel.cycleClockStyle() },
                            onWidgetLongClick = { homeItem ->
                                if (!gridConfig.isLayoutLocked) {
                                    activeWidgetResizeItem = homeItem
                                } else {
                                    Toast.makeText(context, "Home layout is locked", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onRebindWidgetClick = { homeItem ->
                                if (!gridConfig.isLayoutLocked) {
                                    replacingWidgetItem = homeItem
                                    isWidgetPickerOpen = true
                                }
                            },
                            onOpenDrawerUnsorted = {
                                drawerInitialTab = DrawerTab.UNSORTED
                                drawerFocusSearch = false
                                isDrawerOpen = true
                            },
                            onOpenDrawerFolders = {
                                drawerInitialTab = DrawerTab.FOLDERS
                                drawerFocusSearch = false
                                isDrawerOpen = true
                            },
                            onOpenShelf = {
                                shelfInitialTab = "NOTES"
                                isShelfOpen = true
                            },
                            onOpenRssReader = {
                                shelfInitialTab = "RSS"
                                isShelfOpen = true
                            },
                            onRefreshRss = { viewModel.refreshRssFeeds() },
                            onOpenUrl = { url -> viewModel.openUrl(url) },
                            onOpenVault = { requestOpenHiddenVault() },
                            onEmptyCellLongClick = { row, col ->
                                targetedEmptyCell = row to col
                                isQuickMenuOpen = true
                            },
                            allApps = allApps,
                            focusTimerState = focusTimer,
                            onSelectFocusMinutes = { mins -> viewModel.selectFocusDuration(mins) },
                            onToggleFocusTimer = { viewModel.toggleFocusTimer() },
                            onResetFocusTimer = { viewModel.resetFocusTimer() },
                            onToggleLayoutLock = { viewModel.toggleLayoutLocked() },
                            onOpenCommandSearch = {
                                drawerInitialTab = DrawerTab.ALL
                                drawerFocusSearch = true
                                isDrawerOpen = true
                            },
                            onFrequentAppLongClick = { app -> contextualAppAction = app to null },
                            onSaveWeatherCity = { label, lat, lon ->
                                viewModel.updateGridConfig(
                                    gridConfig.copy(
                                        weatherCityLabel = label,
                                        weatherLat = lat,
                                        weatherLon = lon
                                    )
                                )
                            },
                            onToggleWeatherUnit = { useF ->
                                viewModel.updateGridConfig(gridConfig.copy(weatherUseFahrenheit = useF))
                            },
                            pageMood = pageMoods[page.pageId]
                        )
                        }
                    }
                }

                if (gridConfig.showDock) {
                    DockBar(
                        dockApps = dockApps,
                        gridConfig = gridConfig,
                        shelfCount = shelfItems.size,
                        unsortedCount = unsortedAppsCount,
                        appAlertCounts = appAlertCounts,
                        onAppClick = { app -> requestLaunchApp(app) },
                        onAppLongClick = { app -> contextualAppAction = app to null },
                        onOpenShelf = {
                            shelfInitialTab = "NOTES"
                            isShelfOpen = true
                        },
                        onOpenDrawer = {
                            drawerInitialTab = DrawerTab.UNSORTED
                            drawerFocusSearch = false
                            isDrawerOpen = true
                        },
                        onOpenSearch = {
                            drawerInitialTab = DrawerTab.ALL
                            drawerFocusSearch = true
                            isDrawerOpen = true
                        }
                    )
                }
            }

            // Edge Quickdrawer (Left) & Quickpage Stash (Right)
            val isAnyHomeOverlayOpen = isDrawerOpen || isShelfOpen || isSettingsOpen || isBlitzOpen ||
                isDustRadarOpen || isHiddenVaultOpen || isQuickMenuOpen || isPageManagerOpen ||
                isProfilesSheetOpen || isWidgetPickerOpen || activeFolderOverlay != null ||
                activeFolderInspector != null || activeAppInspector != null || activeEditAppIcon != null ||
                activeAppUsageDialog != null || contextualAppAction != null ||
                contextualFolderAction != null || showWebLinkCreator || showVaultPinPrompt || isRearrangeMode ||
                showSnippetEditor || showPromptEditor || showCodeRepoDialog || showPromptRepoDialog || showShelfRepoDialog

            EdgePanelsOverlay(
                enabled = gridConfig.enableEdgePanels,
                showHandles = !isAnyHomeOverlayOpen,
                allApps = allApps,
                unsortedCount = unsortedAppsCount,
                shelfItems = shelfItems,
                focusTimer = focusTimer,
                onLaunchApp = { app -> requestLaunchApp(app) },
                onOpenSearch = {
                    drawerInitialTab = DrawerTab.ALL
                    drawerFocusSearch = true
                    isDrawerOpen = true
                },
                onOpenBlitzSort = { isBlitzOpen = true },
                onOpenShelf = {
                    shelfInitialTab = "NOTES"
                    isShelfOpen = true
                },
                onOpenSettings = { isSettingsOpen = true },
                onAddQuickNote = { text ->
                    viewModel.addShelfItem(
                        title = text.take(48),
                        content = text,
                        url = null
                    )
                    Toast.makeText(context, "Dropped to Shelf", Toast.LENGTH_SHORT).show()
                },
                onSelectFocusDuration = { mins -> viewModel.selectFocusDuration(mins) },
                onToggleFocusTimer = { viewModel.toggleFocusTimer() },
                onResetFocusTimer = { viewModel.resetFocusTimer() }
            )

            // App Drawer Overlay Screen
            AnimatedVisibility(
                visible = isDrawerOpen,
                enter = drawerEnter,
                exit = drawerExit
            ) {
                AppDrawerScreen(
                    unsortedApps = unsortedApps,
                    allApps = allApps,
                    folders = folders,
                    folderAppsMap = folderAppsMap,
                    gridConfig = gridConfig,
                    appAlertCounts = appAlertCounts,
                    lastUndoAction = lastUndoAction,
                    undoCount = undoStack.size,
                    onToggleViewMode = { viewModel.toggleDrawerViewMode() },
                    onUpdateSortMode = { mode -> viewModel.updateDrawerSortMode(mode) },
                    onToggleFavoriteApps = { keys, fav -> viewModel.setAppsFavorite(keys, fav) },
                    onApplyCategorySuggestions = { map -> viewModel.applyCategorySuggestions(map) },
                    onAutoCategorizeWithAi = { cb -> viewModel.autoCategorizeAppsWithAi(unsortedApps, cb) },
                    onRunAiCommandSearch = { query, cb ->
                        viewModel.runAiCommandSearch(query, allApps, folders, cb)
                    },
                    onExecuteAiLauncherAction = { action ->
                        when (action.actionId) {
                            "OPEN_SETTINGS" -> {
                                isDrawerOpen = false
                                isSettingsOpen = true
                            }
                            "OPEN_SHELF" -> {
                                isDrawerOpen = false
                                shelfInitialTab = "NOTES"
                                isShelfOpen = true
                            }
                            "OPEN_BLITZ_SORT" -> {
                                isDrawerOpen = false
                                isBlitzOpen = true
                            }
                            "OPEN_VAULT" -> {
                                isDrawerOpen = false
                                requestOpenHiddenVault()
                            }
                            "OPEN_PAGE_MANAGER" -> {
                                isDrawerOpen = false
                                isPageManagerOpen = true
                            }
                            "OPEN_PROFILES" -> {
                                isDrawerOpen = false
                                isProfilesSheetOpen = true
                            }
                            "OPEN_WEB_LINK_CREATOR" -> {
                                webLinkInitialTitle = ""
                                webLinkInitialUrl = ""
                                showWebLinkCreator = true
                            }
                            "OPEN_DRAWER_UNSORTED" -> {
                                drawerInitialTab = DrawerTab.UNSORTED
                                drawerFocusSearch = false
                            }
                            "OPEN_DRAWER_ALL" -> {
                                drawerInitialTab = DrawerTab.ALL
                                drawerFocusSearch = false
                            }
                            "OPEN_DRAWER_FOLDERS" -> {
                                drawerInitialTab = DrawerTab.FOLDERS
                                drawerFocusSearch = false
                            }
                            "RUN_AI_AUTO_SORT" -> {
                                drawerInitialTab = DrawerTab.UNSORTED
                                drawerFocusSearch = false
                                Toast.makeText(context, "Tap AI SORT on Unsorted tab to categorize", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onUndo = { viewModel.performUndo() },
                    onDismissUndo = { viewModel.dismissUndo() },
                    onOpenWebLinkCreator = {
                        webLinkInitialTitle = ""
                        webLinkInitialUrl = ""
                        showWebLinkCreator = true
                    },
                    onAppClick = { app ->
                        if (app.isLocked && hasVaultPin) {
                            pendingLockedAppLaunch = app to false
                        } else {
                            viewModel.launchApp(app)
                            isDrawerOpen = false
                        }
                    },
                    onAppFreeformClick = { app ->
                        if (app.isLocked && hasVaultPin) {
                            pendingLockedAppLaunch = app to true
                        } else {
                            viewModel.launchApp(app, forceFreeform = true)
                            isDrawerOpen = false
                        }
                    },
                    onAppLongClick = { app -> contextualAppAction = app to null },
                    onFolderClick = { folder -> requestOpenFolder(folder) },
                    onFolderLongClick = { folder -> contextualFolderAction = folder to null },
                    onMoveAppsToFolder = { keys, folderId ->
                        viewModel.moveAppsToFolderAndEvict(keys, folderId)
                    },
                    onEvictAppsBackToUnsorted = { keys ->
                        viewModel.evictAppsBackToUnsorted(keys)
                    },
                    onCreateFolderAndMove = { keys, folderName ->
                        viewModel.createFolderAndMove(keys, folderName)
                    },
                    onHideAppsToVault = { keys ->
                        viewModel.hideAppsToVault(keys)
                        Toast.makeText(context, "Hidden ${keys.size} app(s) in Vault", Toast.LENGTH_SHORT).show()
                    },
                    onCloseDrawer = {
                        isDrawerOpen = false
                        drawerFocusSearch = false
                        drawerPendingSelectKey = null
                    },
                    pendingSelectKey = drawerPendingSelectKey,
                    onPendingSelectConsumed = { drawerPendingSelectKey = null },
                    initialTab = drawerInitialTab,
                    focusSearchOnOpen = drawerFocusSearch,
                    shelfItems = shelfItems,
                    rssArticles = rssArticles,
                    onOpenUrl = { url -> viewModel.openUrl(url) },
                    onOpenShelf = {
                        isDrawerOpen = false
                        shelfInitialTab = "NOTES"
                        isShelfOpen = true
                    },
                    onOpenBlitzSort = {
                        isDrawerOpen = false
                        isBlitzOpen = true
                    },
                    onAddShelfItem = { title, content, url ->
                        viewModel.addShelfItem(title, content, url)
                    },
                    dustRadarCount = dustyApps.size,
                    onOpenDustRadar = {
                        isDrawerOpen = false
                        isDustRadarOpen = true
                    }
                )
            }

            // Speed-Sort Blitz Mode Screen
            AnimatedVisibility(
                visible = isBlitzOpen,
                enter = drawerEnter,
                exit = drawerExit
            ) {
                SpeedSortBlitzScreen(
                    unsortedApps = unsortedApps,
                    folders = folders,
                    undoCount = undoStack.size,
                    onMoveToFolder = { app, folderId ->
                        viewModel.moveAppsToFolderAndEvict(listOf(app.componentKey), folderId)
                    },
                    onCreateFolderAndMove = { app, folderName ->
                        viewModel.createFolderAndMove(listOf(app.componentKey), folderName)
                    },
                    onSaveNote = { app, newNotes ->
                        viewModel.updateAppMetadata(
                            componentKey = app.componentKey,
                            customLabel = app.customLabel,
                            notes = newNotes.ifBlank { null },
                            aliases = app.searchAliases,
                            customIconUri = app.customIconUri,
                            customPackIconSpec = app.customPackIconSpec,
                            isFavorite = app.isFavorite,
                            customTags = app.customTags,
                            customBadgeColorHex = app.customBadgeColorHex,
                            isLocked = app.isLocked,
                            preferFreeform = app.preferFreeform
                        )
                    },
                    onToggleFavorite = { app, fav ->
                        viewModel.setAppsFavorite(listOf(app.componentKey), fav)
                    },
                    onHideToVault = { app ->
                        viewModel.hideAppsToVault(listOf(app.componentKey))
                        Toast.makeText(context, "Hidden ${app.customLabel ?: app.label} in Vault", Toast.LENGTH_SHORT).show()
                    },
                    onLaunchApp = { app -> requestLaunchApp(app) },
                    onUndo = { viewModel.performUndo() },
                    enableAiFeatures = gridConfig.enableAiFeatures,
                    onExplainAppWithAi = { app, cb -> viewModel.explainAppWithAi(app, cb) },
                    onClose = { isBlitzOpen = false }
                )
            }

            // Dust Collector Radar Screen
            AnimatedVisibility(
                visible = isDustRadarOpen,
                enter = drawerEnter,
                exit = drawerExit
            ) {
                DustCollectorRadarScreen(
                    dustyApps = dustyApps,
                    daysThreshold = gridConfig.labsDustRadarDaysThreshold,
                    enableAiFeatures = gridConfig.enableAiFeatures,
                    aiVerdictsEnabled = gridConfig.labsDustRadarAiEnabled,
                    onKeepApp = { app ->
                        viewModel.markAppKeptFromDustRadar(app)
                        Toast.makeText(context, "Marked ${app.customLabel ?: app.label} as #kept", Toast.LENGTH_SHORT).show()
                    },
                    onArchiveApps = { keys ->
                        viewModel.archiveAppsFromDustRadar(keys)
                        Toast.makeText(context, "Archived ${keys.size} app(s)", Toast.LENGTH_SHORT).show()
                    },
                    onVaultApp = { app ->
                        viewModel.hideAppsToVault(listOf(app.componentKey))
                        Toast.makeText(context, "Hidden ${app.customLabel ?: app.label} in Vault", Toast.LENGTH_SHORT).show()
                    },
                    onLaunchApp = { app -> requestLaunchApp(app) },
                    onAnalyzeWithAi = { list, cb -> viewModel.analyzeDustyAppsWithAi(list, cb) },
                    onClose = { isDustRadarOpen = false }
                )
            }

            // Home Shelf Screen
            AnimatedVisibility(
                visible = isShelfOpen,
                enter = drawerEnter,
                exit = drawerExit
            ) {
                HomeShelfScreen(
                    items = shelfItems,
                    archivedItems = archivedShelfItems,
                    rssFeedsRaw = gridConfig.rssFeedsRaw,
                    rssArticles = rssArticles,
                    isRefreshingRss = isRefreshingRss,
                    rssErrorMessage = rssError,
                    initialTab = shelfInitialTab,
                    onAddShelfItem = { title, content, url -> viewModel.addShelfItem(title, content, url) },
                    onUpdateShelfItem = { item, title, content, url -> viewModel.updateShelfItem(item, title, content, url) },
                    onTogglePin = { item -> viewModel.toggleShelfPin(item) },
                    onArchive = { id -> viewModel.archiveShelfItem(id) },
                    onUnarchive = { id -> viewModel.unarchiveShelfItem(id) },
                    onDelete = { id -> viewModel.deleteShelfItem(id) },
                    onOpenUrl = { url -> viewModel.openUrl(url) },
                    onPromoteUrlToLink = { title, url ->
                        webLinkInitialTitle = title
                        webLinkInitialUrl = url
                        showWebLinkCreator = true
                    },
                    onUpdateRssFeedsRaw = { raw -> viewModel.updateRssFeedsRaw(raw) },
                    onRefreshRssFeeds = { viewModel.refreshRssFeeds() },
                    enableAiFeatures = gridConfig.enableAiFeatures,
                    onExplainShelfWithAi = { items, cb -> viewModel.explainShelfWithAi(items, cb) },
                    repoConfig = shelfRepoConfig,
                    isSyncing = isShelfSyncing,
                    syncMessage = shelfSyncMessage,
                    onOpenRepoConfig = { showShelfRepoDialog = true },
                    onSyncNow = { viewModel.syncAllShelfItems() },
                    onClose = { isShelfOpen = false }
                )
            }

            // Folder Content Overlay Dialog
            if (activeFolderOverlay != null) {
                val initial = foldersMap[activeFolderOverlay!!.folderId] ?: activeFolderOverlay!!

                FolderOverlayDialog(
                    initialFolder = initial,
                    allFolders = folders,
                    folderAppsMap = folderAppsMap,
                    allApps = allApps,
                    appAlertCounts = appAlertCounts,
                    badgeMode = NotificationBadgeMode.fromName(gridConfig.badgeMode),
                    badgePlacement = BadgePlacement.fromId(gridConfig.badgePlacement),
                    globalBadgeColorHex = gridConfig.badgeColorHex,
                    showProfileBadges = gridConfig.showProfileBadges,
                    isListView = gridConfig.drawerViewMode == "LIST",
                    onToggleViewMode = { viewModel.toggleDrawerViewMode() },
                    onAppClick = { app -> requestLaunchApp(app) },
                    onRemoveAppFromFolder = { app, targetFolder ->
                        viewModel.removeAppFromFolder(app.componentKey, targetFolder.folderId)
                    },
                    onMoveAppToAnotherFolder = { app ->
                        contextualAppAction = app to null
                        linkSingleAppInsteadOfMove = false
                        showFolderPickerForSingleApp = true
                    },
                    onLinkAppToAnotherFolder = { app ->
                        contextualAppAction = app to null
                        linkSingleAppInsteadOfMove = true
                        showFolderPickerForSingleApp = true
                    },
                    onAddAppsToFolder = { targetFolderId, keys, linkInstead ->
                        if (linkInstead) {
                            viewModel.linkAppsToFolder(keys, targetFolderId)
                            Toast.makeText(context, "Linked ${keys.size} app(s) into folder", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.moveAppsToFolderAndEvict(keys, targetFolderId)
                            Toast.makeText(context, "Added ${keys.size} app(s) to folder (undo saved)", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onInspectApp = { app -> activeAppInspector = app },
                    onOpenInspector = { f ->
                        activeFolderOverlay = null
                        activeFolderInspector = foldersMap[f.folderId] ?: f
                    },
                    onToggleSortMode = { f, nextSort ->
                        viewModel.updateFolderSortMode(f, nextSort)
                    },
                    onUpdateManualOrder = { f, keys ->
                        viewModel.updateFolderManualOrder(f, keys)
                    },
                    onCreateSubFolder = { parentId, subName ->
                        viewModel.createSubFolder(parentId, subName)
                        Toast.makeText(context, "Sub-folder \"$subName\" created", Toast.LENGTH_SHORT).show()
                    },
                    hasVaultPin = hasVaultPin,
                    onVerifyPin = { pin -> viewModel.verifyVaultPin(pin) },
                    onDismiss = { activeFolderOverlay = null }
                )
            }

            if (activeFolderInspector != null) {
                val targetFolder = foldersMap[activeFolderInspector!!.folderId] ?: activeFolderInspector!!
                FolderInspectorSheet(
                    folder = targetFolder,
                    allFolders = folders,
                    appsInside = folderAppsMap[targetFolder.folderId] ?: emptyList(),
                    installedIconPacks = installedIconPacks,
                    onSave = { updated ->
                        viewModel.updateFolder(updated)
                        if (updated.isLocked && !hasVaultPin) {
                            pendingPinSetupAfterAction = {
                                Toast.makeText(context, "Vault PIN set & folder locked", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onCreateIndependentCopy = { source ->
                        viewModel.createIndependentFolderCopy(source.folderId) { copy ->
                            Toast.makeText(context, "Created independent copy \"${copy.name}\"", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDelete = { f -> viewModel.deleteFolder(f.folderId) },
                    onDismiss = { activeFolderInspector = null }
                )
            }

            if (activeAppInspector != null) {
                val target = appsMap[activeAppInspector!!.componentKey] ?: activeAppInspector!!
                AppInspectorSheet(
                    app = target,
                    installedIconPacks = installedIconPacks,
                    onSave = { customLabel, notes, aliases, customIconUri, customPackIconSpec, isFavorite, customTags, customBadgeColorHex, isLocked, preferFreeform ->
                        viewModel.updateAppMetadata(
                            componentKey = target.componentKey,
                            customLabel = customLabel,
                            notes = notes,
                            aliases = aliases,
                            customIconUri = customIconUri,
                            customPackIconSpec = customPackIconSpec,
                            isFavorite = isFavorite,
                            customTags = customTags,
                            customBadgeColorHex = customBadgeColorHex,
                            isLocked = isLocked,
                            preferFreeform = preferFreeform
                        )
                        if (isLocked && !hasVaultPin) {
                            pendingPinSetupAfterAction = {
                                Toast.makeText(context, "Vault PIN set & app locked", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enableAiFeatures = gridConfig.enableAiFeatures,
                    onExplainAppWithAi = { app, cb -> viewModel.explainAppWithAi(app, cb) },
                    onDismiss = { activeAppInspector = null }
                )
            }

            if (activeEditAppIcon != null) {
                val target = appsMap[activeEditAppIcon!!.componentKey] ?: activeEditAppIcon!!
                EditAppIconSheet(
                    app = target,
                    installedIconPacks = installedIconPacks,
                    onSave = { customLabel, customIconUri, customPackIconSpec, customIconShape ->
                        viewModel.updateAppIconCustomization(
                            componentKey = target.componentKey,
                            customLabel = customLabel,
                            customIconUri = customIconUri,
                            customPackIconSpec = customPackIconSpec,
                            customIconShape = customIconShape
                        )
                    },
                    onOpenAppInfo = { viewModel.openAppDetails(target) },
                    onOpenFullInspector = {
                        activeEditAppIcon = null
                        activeAppInspector = target
                    },
                    onDismiss = { activeEditAppIcon = null }
                )
            }

            if (activeAppUsageDialog != null) {
                val target = appsMap[activeAppUsageDialog!!.componentKey] ?: activeAppUsageDialog!!
                AppUsageQuickDialog(
                    app = target,
                    onOpenAppInfo = {
                        viewModel.openAppDetails(target)
                        activeAppUsageDialog = null
                    },
                    onOpenEditIcon = {
                        activeAppUsageDialog = null
                        activeEditAppIcon = target
                    },
                    onDismiss = { activeAppUsageDialog = null }
                )
            }

            if (showWebLinkCreator) {
                WebLinkCreatorDialog(
                    folders = folders,
                    initialTitle = webLinkInitialTitle,
                    initialUrl = webLinkInitialUrl,
                    onCreateWebLink = { title, url, folderId, pinToHome ->
                        val curPage = if (pinToHome) homePages.getOrNull(pagerState.currentPage) else null
                        val cell = targetedEmptyCell ?: (3 to 0)
                        viewModel.createWebLink(
                            title = title,
                            url = url,
                            folderId = folderId,
                            pageIdToPlace = curPage?.pageId,
                            row = cell.first,
                            col = cell.second
                        )
                    },
                    onDismiss = { showWebLinkCreator = false }
                )
            }

            // Android Widget Picker Sheet
            if (isWidgetPickerOpen) {
                val currentPage = homePages.getOrNull(pagerState.currentPage)
                WidgetPickerSheet(
                    gridConfig = gridConfig,
                    onPickBuiltInClock = {
                        if (currentPage != null) {
                            val cell = targetedEmptyCell ?: (0 to 0)
                            val placed = viewModel.placeBuiltInClockOnPage(currentPage.pageId, cell.first, cell.second)
                            if (!placed) {
                                Toast.makeText(context, "Not enough free grid space on this page", Toast.LENGTH_SHORT).show()
                            }
                        }
                        replacingWidgetItem = null
                    },
                    onPickDashboardCard = { cardType ->
                        if (currentPage != null) {
                            val cell = targetedEmptyCell ?: (0 to 0)
                            val placed = viewModel.placeDashboardCardOnPage(cardType, currentPage.pageId, cell.first, cell.second)
                            if (!placed) {
                                Toast.makeText(context, "Not enough free grid space on this page", Toast.LENGTH_SHORT).show()
                            }
                        }
                        replacingWidgetItem = null
                    },
                    onPickAndroidWidget = { providerInfo ->
                        if (currentPage != null) {
                            val cell = targetedEmptyCell ?: (0 to 0)
                            val pending = viewModel.prepareNativeWidgetPlacement(
                                providerInfo = providerInfo,
                                pageId = currentPage.pageId,
                                preferredRow = cell.first,
                                preferredCol = cell.second,
                                replacingItem = replacingWidgetItem
                            )
                            if (pending == null) {
                                Toast.makeText(context, "No free space on this page for that widget", Toast.LENGTH_SHORT).show()
                            } else {
                                val allowed = viewModel.widgetManager.tryBindWidget(
                                    pending.appWidgetId,
                                    providerInfo.provider
                                )
                                if (allowed) {
                                    viewModel.proceedAfterWidgetBound(pending, activity)
                                } else {
                                    val bindIntent = viewModel.widgetManager.createBindIntent(
                                        pending.appWidgetId,
                                        providerInfo.provider
                                    )
                                    widgetBindLauncher.launch(bindIntent)
                                }
                            }
                        }
                        replacingWidgetItem = null
                    },
                    onDismiss = {
                        isWidgetPickerOpen = false
                        replacingWidgetItem = null
                    }
                )
            }

            // Widget Resize, Move & Remove Dialog
            if (activeWidgetResizeItem != null) {
                val widgetItem = activeWidgetResizeItem!!
                val itemsOnPage = allHomeItems.filter { it.pageId == widgetItem.pageId }
                val nativeWidgetId = widgetItem.refId.toIntOrNull() ?: -1
                val providerInfo = if (widgetItem.itemType == "WIDGET" && nativeWidgetId > 0) {
                    viewModel.widgetManager.getAppWidgetInfo(nativeWidgetId)
                } else null

                WidgetResizeDialog(
                    widgetItem = widgetItem,
                    itemsOnPage = itemsOnPage,
                    gridConfig = gridConfig,
                    hasConfigureActivity = providerInfo?.configure != null,
                    pageStacksEnabled = pageMoods[widgetItem.pageId]?.enableWidgetStacks == true,
                    onSaveGeometry = { updated -> viewModel.updateHomeItemGeometry(updated) },
                    onReconfigureWidget = {
                        if (nativeWidgetId > 0) {
                            viewModel.reconfigureExistingWidget(nativeWidgetId, activity)
                        }
                    },
                    onCycleClockStyle = { viewModel.cycleClockStyle() },
                    onRemoveWidget = { viewModel.removeWidgetItem(widgetItem) },
                    onDismiss = { activeWidgetResizeItem = null }
                )
            }

            if (isQuickMenuOpen) {
                HomeQuickMenuSheet(
                    isLayoutLocked = gridConfig.isLayoutLocked,
                    isRearrangeMode = isRearrangeMode,
                    onToggleLayoutLocked = { viewModel.toggleLayoutLocked() },
                    onToggleRearrangeMode = {
                        if (gridConfig.isLayoutLocked) {
                            viewModel.toggleLayoutLocked()
                            isRearrangeMode = true
                        } else {
                            isRearrangeMode = !isRearrangeMode
                        }
                    },
                    onOpenShelf = {
                        shelfInitialTab = "NOTES"
                        isShelfOpen = true
                    },
                    onAddWebLink = {
                        webLinkInitialTitle = ""
                        webLinkInitialUrl = ""
                        showWebLinkCreator = true
                    },
                    onAddWidgetClock = {
                        replacingWidgetItem = null
                        isWidgetPickerOpen = true
                    },
                    onManagePages = { isPageManagerOpen = true },
                    onOpenFolders = {
                        drawerInitialTab = DrawerTab.FOLDERS
                        drawerFocusSearch = false
                        isDrawerOpen = true
                    },
                    onOpenHiddenVault = { requestOpenHiddenVault() },
                    onOpenThemes = { isSettingsOpen = true },
                    onOpenGridTuning = { isSettingsOpen = true },
                    onOpenWorkspaceProfiles = { isProfilesSheetOpen = true },
                    onOpenSettings = { isSettingsOpen = true },
                    onDismiss = { isQuickMenuOpen = false }
                )
            }

            if (isPageManagerOpen) {
                PageManagerSheet(
                    pages = homePages,
                    items = allHomeItems,
                    appsMap = appsMap,
                    currentPageIndex = pagerState.currentPage,
                    pageMoods = pageMoods,
                    enableAiFeatures = gridConfig.enableAiFeatures,
                    onDreamPageMood = { label, placed, prompt, cb ->
                        viewModel.dreamPageMoodWithAi(label, placed, prompt, cb)
                    },
                    onUpdatePageMood = { id, mood -> viewModel.updatePageMood(id, mood) },
                    onSelectPage = { index ->
                        coroutineScope.launch { pagerState.animateScrollToPage(index) }
                    },
                    onAddPage = { viewModel.addHomePage() },
                    onRenamePage = { id, label -> viewModel.renameHomePage(id, label) },
                    onMovePage = { id, delta -> viewModel.moveHomePage(id, delta) },
                    onSetDefaultLanding = { id -> viewModel.setDefaultLandingPage(id) },
                    onDeletePage = { id, migrate -> viewModel.deleteHomePage(id, migrate) },
                    onDismiss = { isPageManagerOpen = false }
                )
            }

            if (isSettingsOpen) {
                SettingsScreen(
                    currentTheme = themePreset,
                    hasCustomPalette = hasCustomPalette,
                    currentGrid = gridConfig,
                    installedIconPacks = installedIconPacks,
                    totalAppsCount = totalAppsCount,
                    unsortedAppsCount = unsortedAppsCount,
                    foldersCount = folders.size,
                    hiddenAppsCount = hiddenApps.size,
                    hasVaultPin = hasVaultPin,
                    activeAlertsCount = appAlertCounts.values.sum(),
                    isNotificationAccessEnabled = isNotificationAccessEnabled,
                    onOpenHiddenVault = { requestOpenHiddenVault() },
                    onOpenWidgetPicker = {
                        isSettingsOpen = false
                        replacingWidgetItem = null
                        isWidgetPickerOpen = true
                    },
                    onOpenNotificationAccessSettings = { viewModel.openNotificationAccessSettings() },
                    onClearAllAlerts = { viewModel.clearAllAppAlerts() },
                    onUpdateTheme = { id -> viewModel.updateTheme(id) },
                    onSetCustomPaletteOverrides = { bg, surface, accent, textPrimary, textMuted ->
                        viewModel.setCustomPaletteOverrides(bg, surface, accent, textPrimary, textMuted)
                    },
                    onResetCustomThemeColors = { viewModel.resetCustomThemeColors() },
                    onUpdateLayoutStyle = { style -> viewModel.updateLayoutStyle(style) },
                    onUpdateTexture = { texture -> viewModel.updateTexture(texture) },
                    onUpdateGrid = { cfg -> viewModel.updateGridConfig(cfg) },
                    onRefreshIconPacks = { viewModel.refreshIconPacks() },
                    onPickWallpaperUri = { uri -> viewModel.setCustomWallpaperFromUri(uri) },
                    onClearCustomWallpaper = { viewModel.clearCustomWallpaper() },
                    onRescanApps = { viewModel.rescanApps() },
                    onSeedStressApps = { viewModel.seedStressTestApps() },
                    onClearStressApps = { viewModel.clearStressTestApps() },
                    onClearIconCache = { viewModel.clearIconCache() },
                    onGenerateBackupJson = { viewModel.generateBackupJson() },
                    onInspectBackupJson = { json -> viewModel.inspectBackupJson(json) },
                    onApplyBackupJson = { json -> viewModel.applyBackupJson(json) },
                    onClose = { isSettingsOpen = false },
                    allApps = allApps,
                    savedProfilesCount = workspaceProfiles.size,
                    onOpenWorkspaceProfiles = { isProfilesSheetOpen = true },
                    onImportCustomFont = { slot, uri, onResult ->
                        viewModel.importCustomFontFromUri(slot, uri, onResult)
                    },
                    onClearCustomFont = { slot ->
                        viewModel.clearCustomFont(slot)
                    },
                    onApplyQuicktheme = { onResult ->
                        viewModel.applyQuickthemeFromWallpaper(onResult)
                    },
                    onDreamTheme = { prompt, onResult ->
                        viewModel.dreamThemeWithAi(prompt) { res ->
                            res.onSuccess { themed ->
                                viewModel.setCustomPaletteOverrides(
                                    themed.bgHex,
                                    themed.surfaceHex,
                                    themed.accentHex,
                                    themed.textPrimaryHex,
                                    themed.textMutedHex
                                )
                                viewModel.updateGridConfig(
                                    gridConfig.copy(badgeColorHex = themed.badgeColorHex)
                                )
                            }
                            onResult(res)
                        }
                    },
                    onTestPersonality = { presetId, custom, onResult ->
                        viewModel.testAiPersonality(presetId, custom, onResult)
                    },
                    dustRadarCount = dustyApps.size,
                    onOpenDustRadar = {
                        isSettingsOpen = false
                        isDustRadarOpen = true
                    },
                    mcpServers = mcpServers,
                    onSaveMcpServer = { viewModel.saveMcpServer(it) },
                    onDeleteMcpServer = { viewModel.deleteMcpServer(it) },
                    onImportMcpServers = { viewModel.importMcpServers(it) },
                    onTestMcpServer = { server, cb -> viewModel.testMcpServer(server, cb) },
                    onCallMcpTool = { server, tool, args, cb -> viewModel.callMcpTool(server, tool, args, cb) }
                )
            }

            if (isProfilesSheetOpen) {
                WorkspaceProfilesSheet(
                    profiles = workspaceProfiles,
                    onSaveProfile = { name -> viewModel.saveCurrentAsProfile(name) },
                    onApplyProfile = { meta ->
                        viewModel.applyWorkspaceProfile(meta.id) { ok ->
                            if (ok) {
                                isProfilesSheetOpen = false
                                Toast.makeText(context, "Loaded profile \"${meta.name}\"", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Failed to load profile", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onDeleteProfile = { meta ->
                        viewModel.deleteWorkspaceProfile(meta.id)
                        Toast.makeText(context, "Deleted profile \"${meta.name}\"", Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = { isProfilesSheetOpen = false }
                )
            }

            AnimatedVisibility(
                visible = isHiddenVaultOpen,
                enter = drawerEnter,
                exit = drawerExit
            ) {
                HiddenVaultScreen(
                    hiddenApps = hiddenApps,
                    visibleApps = allApps,
                    hasVaultPin = hasVaultPin,
                    onLaunchApp = { app ->
                        viewModel.launchApp(app)
                        isHiddenVaultOpen = false
                    },
                    onHideApps = { keys -> viewModel.hideAppsToVault(keys) },
                    onUnhideApps = { keys -> viewModel.unhideAppsFromVault(keys) },
                    onSetVaultPin = { pin -> viewModel.setVaultPin(pin) },
                    onClose = { isHiddenVaultOpen = false }
                )
            }

            if (showVaultPinPrompt) {
                VaultPinUnlockDialog(
                    onVerifyPin = { pin -> viewModel.verifyVaultPin(pin) },
                    onUnlocked = {
                        showVaultPinPrompt = false
                        isHiddenVaultOpen = true
                    },
                    onDismiss = { showVaultPinPrompt = false }
                )
            }

            if (pendingLockedAppLaunch != null) {
                val (targetApp, forceFreeform) = pendingLockedAppLaunch!!
                VaultPinUnlockDialog(
                    onVerifyPin = { pin -> viewModel.verifyVaultPin(pin) },
                    onUnlocked = {
                        pendingLockedAppLaunch = null
                        viewModel.launchApp(targetApp, forceFreeform = forceFreeform)
                        if (isDrawerOpen) isDrawerOpen = false
                    },
                    onDismiss = { pendingLockedAppLaunch = null },
                    title = "UNLOCK ${(targetApp.customLabel ?: targetApp.label).uppercase()}",
                    subtitle = "Enter your Vault PIN to launch this locked app."
                )
            }

            if (pendingLockedFolderOpen != null) {
                val targetFolder = pendingLockedFolderOpen!!
                VaultPinUnlockDialog(
                    onVerifyPin = { pin -> viewModel.verifyVaultPin(pin) },
                    onUnlocked = {
                        pendingLockedFolderOpen = null
                        activeFolderOverlay = targetFolder
                    },
                    onDismiss = { pendingLockedFolderOpen = null },
                    title = "UNLOCK ${targetFolder.name.uppercase()}",
                    subtitle = "Enter your Vault PIN to open this locked folder."
                )
            }

            if (pendingPinSetupAfterAction != null) {
                val afterSave = pendingPinSetupAfterAction!!
                VaultPinSetupDialog(
                    hasExistingPin = hasVaultPin,
                    onSavePin = { pin ->
                        if (!pin.isNullOrBlank()) {
                            viewModel.setVaultPin(pin)
                            afterSave()
                        }
                        pendingPinSetupAfterAction = null
                    },
                    onDismiss = { pendingPinSetupAfterAction = null }
                )
            }

            if (contextualAppAction != null && !showFolderPickerForSingleApp) {
                val (rawApp, homeItem) = contextualAppAction!!
                val app = appsMap[rawApp.componentKey] ?: rawApp
                val dockIndex = dockApps.indexOfFirst { it.componentKey == app.componentKey }
                val activeBg = parseHexColor(themePreset.bgHex, VoidBlack)
                val activeSurface = parseHexColor(themePreset.surfaceHex, DarkTitaniumSurface)
                val activeAccent = parseHexColor(themePreset.accentHex, BloodOathRed)
                val activeTextPrimary = parseHexColor(themePreset.textPrimaryHex, GhostSkinWhite)
                val activeTextMuted = parseHexColor(themePreset.textMutedHex, AftermathAsh)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.75f))
                        .clickable { contextualAppAction = null },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        color = activeSurface,
                        shape = CutCornerShape(topStart = 16.dp, topEnd = 16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, activeAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = false) {}
                            .navigationBarsPadding()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = (app.customLabel ?: app.label).uppercase(),
                                color = activeTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "${app.webUrl ?: app.packageName} • ${if (app.isEvictedFromMainDrawer) "Sorted in folder" else "Unsorted"}",
                                color = activeTextMuted,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                            )

                            // Quick Action-Launcher-style top actions: App usage, App info, Edit
                            ContextRow(
                                icon = Icons.Default.HourglassBottom,
                                tint = activeTextPrimary,
                                title = if (app.usageCount > 0) "App usage (${app.usageCount} launches)" else "App usage"
                            ) {
                                activeAppUsageDialog = app
                                contextualAppAction = null
                            }
                            HorizontalDivider(color = GunmetalGray.copy(alpha = 0.35f), modifier = Modifier.padding(vertical = 2.dp))

                            if (app.webUrl == null) {
                                ContextRow(
                                    icon = Icons.Default.Info,
                                    tint = activeTextPrimary,
                                    title = "App info"
                                ) {
                                    viewModel.openAppDetails(app)
                                    contextualAppAction = null
                                }
                                HorizontalDivider(color = GunmetalGray.copy(alpha = 0.35f), modifier = Modifier.padding(vertical = 2.dp))
                            }

                            ContextRow(
                                icon = Icons.Default.Edit,
                                tint = activeAccent,
                                title = "Edit"
                            ) {
                                activeEditAppIcon = app
                                contextualAppAction = null
                            }

                            if (isDrawerOpen) {
                                HorizontalDivider(color = GunmetalGray.copy(alpha = 0.35f), modifier = Modifier.padding(vertical = 2.dp))
                                ContextRow(
                                    icon = Icons.Default.CheckBox,
                                    tint = activeAccent,
                                    title = "Select (Bulk Sort / Move)"
                                ) {
                                    drawerPendingSelectKey = app.componentKey
                                    contextualAppAction = null
                                }
                            }
                            HorizontalDivider(color = activeAccent.copy(alpha = 0.4f), modifier = Modifier.padding(vertical = 6.dp))

                            ContextRow(
                                icon = Icons.Default.Tune,
                                tint = activeAccent,
                                title = "Notes, Tags, AI Explain & Lock"
                            ) {
                                activeAppInspector = app
                                contextualAppAction = null
                            }

                            if (gridConfig.enableFreeformActions && app.webUrl == null) {
                                ContextRow(
                                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                                    tint = activeAccent,
                                    title = "Open in Floating Window"
                                ) {
                                    requestLaunchApp(app, forceFreeform = true)
                                    contextualAppAction = null
                                }
                            }

                            ContextRow(
                                icon = Icons.Default.Star,
                                tint = Color(0xFFFFC107),
                                title = if (app.isFavorite) "Remove from Favorites" else "Mark as Favorite"
                            ) {
                                viewModel.setAppsFavorite(listOf(app.componentKey), !app.isFavorite)
                                contextualAppAction = null
                            }

                            ContextRow(
                                icon = if (app.isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                tint = activeAccent,
                                title = if (app.isLocked) "Remove App PIN Lock" else "Lock App with PIN"
                            ) {
                                if (app.isLocked) {
                                    viewModel.setAppLocked(app.componentKey, false)
                                    Toast.makeText(context, "App PIN lock removed", Toast.LENGTH_SHORT).show()
                                } else if (!hasVaultPin) {
                                    pendingPinSetupAfterAction = {
                                        viewModel.setAppLocked(app.componentKey, true)
                                        Toast.makeText(context, "Vault PIN set & app locked", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    viewModel.setAppLocked(app.componentKey, true)
                                    Toast.makeText(context, "App locked behind Vault PIN", Toast.LENGTH_SHORT).show()
                                }
                                contextualAppAction = null
                            }

                            if (homeItem != null) {
                                ContextRow(
                                    icon = Icons.Default.SwipeUp,
                                    tint = activeAccent,
                                    title = if (homeItem.swipeUpTargetKey != null) "Edit Swipe-Up Action (Armed)" else "Set Swipe-Up Action"
                                ) {
                                    activeSwipeUpPickerItem = homeItem
                                    contextualAppAction = null
                                }
                            }

                            if (!gridConfig.isLayoutLocked) {
                                if (homeItem != null) {
                                    ContextRow(
                                        icon = Icons.Default.OpenWith,
                                        tint = activeAccent,
                                        title = "Move / Swap on Home Grid"
                                    ) {
                                        isRearrangeMode = true
                                        contextualAppAction = null
                                    }

                                    ContextRow(
                                        icon = Icons.Default.Delete,
                                        tint = activeAccent,
                                        title = "Remove from Home Page"
                                    ) {
                                        viewModel.removeItemFromHome(homeItem.itemId)
                                        contextualAppAction = null
                                    }
                                } else {
                                    ContextRow(
                                        icon = Icons.Default.Add,
                                        tint = activeAccent,
                                        title = "Place on Current Home Page"
                                    ) {
                                        val curPage = homePages.getOrNull(pagerState.currentPage)
                                        if (curPage != null) {
                                            val cell = targetedEmptyCell ?: (3 to 0)
                                            viewModel.addItemToHomePage(curPage.pageId, app, cell.first, cell.second)
                                        }
                                        contextualAppAction = null
                                    }
                                }
                            }

                            ContextRow(
                                icon = Icons.Default.DriveFileMove,
                                tint = activeAccent,
                                title = "Move to Folder & Evict"
                            ) {
                                linkSingleAppInsteadOfMove = false
                                showFolderPickerForSingleApp = true
                            }

                            ContextRow(
                                icon = Icons.Default.Bookmark,
                                tint = activeAccent,
                                title = if (app.pinnedToDock) "Unpin from Dock" else "Pin to Dock"
                            ) {
                                viewModel.toggleDockPin(app)
                                contextualAppAction = null
                            }

                            if (app.pinnedToDock && dockIndex >= 0 && dockApps.size > 1) {
                                val slotsPerPage = gridConfig.dockSlotsPerPage.coerceIn(3, 6)
                                val pageNum = (dockIndex / slotsPerPage) + 1
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(CutCornerShape(6.dp))
                                        .background(activeBg)
                                        .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(6.dp))
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Dock Order: Slot ${dockIndex + 1}/${dockApps.size} (Page $pageNum)",
                                        color = activeTextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Row {
                                        IconButton(
                                            onClick = { viewModel.moveDockApp(app.componentKey, -1) },
                                            enabled = dockIndex > 0
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Move Left in Dock",
                                                tint = if (dockIndex > 0) activeAccent else GunmetalGray
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.moveDockApp(app.componentKey, 1) },
                                            enabled = dockIndex < dockApps.lastIndex
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = "Move Right in Dock",
                                                tint = if (dockIndex < dockApps.lastIndex) activeAccent else GunmetalGray
                                            )
                                        }
                                    }
                                }
                            }

                            val pkgAlertCount = appAlertCounts[app.packageName] ?: 0
                            ContextRow(
                                icon = if (pkgAlertCount > 0) Icons.Default.NotificationsOff else Icons.Default.NotificationsActive,
                                tint = activeAccent,
                                title = if (pkgAlertCount > 0) "Clear Status Badge ($pkgAlertCount)" else "Flag Attention Badge"
                            ) {
                                if (pkgAlertCount > 0) {
                                    viewModel.clearAppAlert(app.packageName)
                                } else {
                                    viewModel.flagAppAlert(app.packageName)
                                }
                                contextualAppAction = null
                            }

                            ContextRow(
                                icon = Icons.Default.VisibilityOff,
                                tint = activeAccent,
                                title = "Hide in Stealth Vault"
                            ) {
                                viewModel.hideAppsToVault(listOf(app.componentKey))
                                Toast.makeText(context, "${app.customLabel ?: app.label} concealed in Vault", Toast.LENGTH_SHORT).show()
                                contextualAppAction = null
                            }

                            if (app.isPwaOrShortcut || !app.webUrl.isNullOrBlank()) {
                                ContextRow(
                                    icon = Icons.Default.DeleteForever,
                                    tint = activeAccent,
                                    title = "Delete Shortcut Completely"
                                ) {
                                    viewModel.deletePinnedShortcut(app)
                                    contextualAppAction = null
                                }
                            }
                        }
                    }
                }
            }

            if (contextualFolderAction != null) {
                val (folder, homeItem) = contextualFolderAction!!
                val activeSurface = parseHexColor(themePreset.surfaceHex, DarkTitaniumSurface)
                val activeAccent = parseHexColor(themePreset.accentHex, BloodOathRed)
                val activeTextPrimary = parseHexColor(themePreset.textPrimaryHex, GhostSkinWhite)
                val activeTextMuted = parseHexColor(themePreset.textMutedHex, AftermathAsh)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.75f))
                        .clickable { contextualFolderAction = null },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        color = activeSurface,
                        shape = CutCornerShape(topStart = 16.dp, topEnd = 16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, activeAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = false) {}
                            .navigationBarsPadding()
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = folder.name.uppercase(),
                                color = activeTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            ContextRow(
                                icon = Icons.Default.Tune,
                                tint = activeAccent,
                                title = "Customize Folder Style & Cover"
                            ) {
                                activeFolderInspector = folder
                                contextualFolderAction = null
                            }

                            ContextRow(
                                icon = if (folder.isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                tint = activeAccent,
                                title = if (folder.isLocked) "Remove Folder PIN Lock" else "Lock Folder with PIN"
                            ) {
                                if (folder.isLocked) {
                                    viewModel.setFolderLocked(folder.folderId, false)
                                    Toast.makeText(context, "Folder PIN lock removed", Toast.LENGTH_SHORT).show()
                                } else if (!hasVaultPin) {
                                    pendingPinSetupAfterAction = {
                                        viewModel.setFolderLocked(folder.folderId, true)
                                        Toast.makeText(context, "Vault PIN set & folder locked", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    viewModel.setFolderLocked(folder.folderId, true)
                                    Toast.makeText(context, "Folder locked behind Vault PIN", Toast.LENGTH_SHORT).show()
                                }
                                contextualFolderAction = null
                            }

                            ContextRow(
                                icon = Icons.Default.Add,
                                tint = activeTextMuted,
                                title = "Create Independent Copy"
                            ) {
                                viewModel.createIndependentFolderCopy(folder.folderId) { copy ->
                                    Toast.makeText(context, "Created \"${copy.name}\"", Toast.LENGTH_SHORT).show()
                                }
                                contextualFolderAction = null
                            }

                            if (homeItem != null) {
                                ContextRow(
                                    icon = Icons.Default.SwipeUp,
                                    tint = activeAccent,
                                    title = if (homeItem.swipeUpTargetKey != null) "Edit Swipe-Up Action (Armed)" else "Set Swipe-Up Action"
                                ) {
                                    activeSwipeUpPickerItem = homeItem
                                    contextualFolderAction = null
                                }
                            }

                            if (!gridConfig.isLayoutLocked) {
                                if (homeItem != null) {
                                    ContextRow(
                                        icon = Icons.Default.OpenWith,
                                        tint = activeAccent,
                                        title = "Move / Swap on Home Grid"
                                    ) {
                                        isRearrangeMode = true
                                        contextualFolderAction = null
                                    }

                                    ContextRow(
                                        icon = Icons.Default.Delete,
                                        tint = activeAccent,
                                        title = "Remove Linked Placement from Home"
                                    ) {
                                        viewModel.removeItemFromHome(homeItem.itemId)
                                        contextualFolderAction = null
                                    }
                                } else {
                                    ContextRow(
                                        icon = Icons.Default.Add,
                                        tint = activeAccent,
                                        title = "Place Linked Folder on Current Home Page"
                                    ) {
                                        val curPage = homePages.getOrNull(pagerState.currentPage)
                                        if (curPage != null) {
                                            val cell = targetedEmptyCell ?: (3 to 1)
                                            viewModel.addFolderToHomePage(curPage.pageId, folder.folderId, cell.first, cell.second)
                                        }
                                        contextualFolderAction = null
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activeSwipeUpPickerItem != null) {
                val targetHomeItem = activeSwipeUpPickerItem!!
                val displayName = when (targetHomeItem.itemType) {
                    "FOLDER" -> foldersMap[targetHomeItem.refId]?.name ?: "Folder"
                    else -> appsMap[targetHomeItem.refId]?.let { it.customLabel ?: it.label } ?: "Item"
                }
                SwipeUpActionPickerDialog(
                    homeItem = targetHomeItem,
                    itemTitle = displayName,
                    allApps = allApps,
                    onSelectTarget = { key ->
                        viewModel.setHomeItemSwipeUpAction(targetHomeItem, key)
                    },
                    onDismiss = { activeSwipeUpPickerItem = null }
                )
            }

            if (showFolderPickerForSingleApp && contextualAppAction != null) {
                val (app, _) = contextualAppAction!!
                FolderPickerModal(
                    folders = folders,
                    targetKeys = listOf(app.componentKey),
                    onSelectFolder = { folderId ->
                        if (linkSingleAppInsteadOfMove) {
                            viewModel.linkAppsToFolder(listOf(app.componentKey), folderId)
                            Toast.makeText(context, "Linked to folder", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.moveAppsToFolderAndEvict(listOf(app.componentKey), folderId)
                        }
                        showFolderPickerForSingleApp = false
                        linkSingleAppInsteadOfMove = false
                        contextualAppAction = null
                    },
                    onCreateNewFolder = { name ->
                        viewModel.createFolderAndMove(listOf(app.componentKey), name)
                        showFolderPickerForSingleApp = false
                        linkSingleAppInsteadOfMove = false
                        contextualAppAction = null
                    },
                    onDismiss = {
                        showFolderPickerForSingleApp = false
                        linkSingleAppInsteadOfMove = false
                    }
                )
            }

            // Code Vault Snippet Editor
            AnimatedVisibility(visible = showSnippetEditor) {
                val existingFolders = remember(codeSnippets) {
                    codeSnippets.map { it.folderName.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
                }
                CodeSnippetEditorSheet(
                    initial = editingSnippet,
                    existingFolders = existingFolders,
                    enableAiFeatures = gridConfig.enableAiFeatures,
                    onSave = { snippet ->
                        viewModel.saveCodeSnippet(snippet)
                        showSnippetEditor = false
                        editingSnippet = null
                    },
                    onDelete = { snippet ->
                        viewModel.deleteCodeSnippet(snippet)
                        showSnippetEditor = false
                        editingSnippet = null
                    },
                    onAiAutoFillMeta = { code, lang, cb ->
                        viewModel.suggestCodeMetadataWithAi(code, lang, cb)
                    },
                    onAiCleanAndFormat = { code, lang, cb ->
                        viewModel.cleanAndFormatCodeWithAi(code, lang, cb)
                    },
                    onAiTransformCode = { code, lang, instr, cb ->
                        viewModel.transformCodeWithAi(code, lang, instr, cb)
                    },
                    onClose = {
                        showSnippetEditor = false
                        editingSnippet = null
                    }
                )
            }

            // Prompt Vault Editor
            AnimatedVisibility(visible = showPromptEditor) {
                val existingCollections = remember(promptEntries) {
                    promptEntries.map { it.collectionName.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
                }
                PromptEditorSheet(
                    initial = editingPrompt,
                    existingCollections = existingCollections,
                    enableAiFeatures = gridConfig.enableAiFeatures,
                    onSave = { prompt ->
                        viewModel.savePromptEntry(prompt)
                        showPromptEditor = false
                        editingPrompt = null
                    },
                    onDelete = { prompt ->
                        viewModel.deletePromptEntry(prompt)
                        showPromptEditor = false
                        editingPrompt = null
                    },
                    onAiSuggestIdentity = { body, fmt, cb ->
                        viewModel.suggestPromptIdentityWithAi(body, fmt, cb)
                    },
                    onAiOptimizeBody = { body, fmt, type, cb ->
                        viewModel.optimizePromptWithAi(body, fmt, type, cb)
                    },
                    onClose = {
                        showPromptEditor = false
                        editingPrompt = null
                    }
                )
            }

            // Private GitHub Repo Config — Code Vault
            if (showCodeRepoDialog) {
                GitHubRepoConfigDialog(
                    title = "Code Vault GitHub Repo",
                    defaultRepoName = "blackout-code-vault",
                    initialConfig = codeRepoConfig,
                    isSyncing = isCodeSyncing,
                    onSaveConfig = { cfg -> viewModel.updateCodeRepoConfig(cfg) },
                    onTestRepo = { cfg, cb -> viewModel.testGitHubRepo(cfg, cb) },
                    onCreatePrivateRepo = { name, tokenOverride, cb ->
                        viewModel.createPrivateGitHubRepo(
                            repoName = name,
                            description = "Private Code Vault backup from Blackout Home",
                            tokenOverride = tokenOverride,
                            onResult = cb
                        )
                    },
                    onPushAll = { viewModel.syncAllCodeSnippets(forceAll = true) },
                    onPullRestore = { viewModel.pullCodeSnippets() },
                    onDismiss = { showCodeRepoDialog = false }
                )
            }

            // Private GitHub Repo Config — Prompt Vault
            if (showPromptRepoDialog) {
                GitHubRepoConfigDialog(
                    title = "Prompt Vault GitHub Repo",
                    defaultRepoName = "blackout-prompt-vault",
                    initialConfig = promptRepoConfig,
                    isSyncing = isPromptSyncing,
                    onSaveConfig = { cfg -> viewModel.updatePromptRepoConfig(cfg) },
                    onTestRepo = { cfg, cb -> viewModel.testGitHubRepo(cfg, cb) },
                    onCreatePrivateRepo = { name, tokenOverride, cb ->
                        viewModel.createPrivateGitHubRepo(
                            repoName = name,
                            description = "Private Prompt Vault backup from Blackout Home",
                            tokenOverride = tokenOverride,
                            onResult = cb
                        )
                    },
                    onPushAll = { viewModel.syncAllPrompts(forceAll = true) },
                    onPullRestore = { viewModel.pullPrompts() },
                    onDismiss = { showPromptRepoDialog = false }
                )
            }

            // Private GitHub Repo Config — Home Shelf
            if (showShelfRepoDialog) {
                GitHubRepoConfigDialog(
                    title = "Home Shelf GitHub Repo",
                    defaultRepoName = "blackout-shelf-vault",
                    initialConfig = shelfRepoConfig,
                    isSyncing = isShelfSyncing,
                    onSaveConfig = { cfg -> viewModel.updateShelfRepoConfig(cfg) },
                    onTestRepo = { cfg, cb -> viewModel.testGitHubRepo(cfg, cb) },
                    onCreatePrivateRepo = { name, tokenOverride, cb ->
                        viewModel.createPrivateGitHubRepo(
                            repoName = name,
                            description = "Private Home Shelf backup from Blackout Home",
                            tokenOverride = tokenOverride,
                            onResult = cb
                        )
                    },
                    onPushAll = { viewModel.syncAllShelfItems() },
                    onPullRestore = { viewModel.pullShelfItems() },
                    onDismiss = { showShelfRepoDialog = false }
                )
            }
        }
    }
}

@Composable
private fun ContextRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    onClick: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint)
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, color = blackoutStyle.textPrimaryColor, fontSize = 13.sp)
    }
}
