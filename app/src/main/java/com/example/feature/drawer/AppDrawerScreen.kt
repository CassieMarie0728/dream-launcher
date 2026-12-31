package com.example.feature.drawer

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.ai.AiCategoryProposal
import com.example.core.ai.AiCommandResult
import com.example.core.ai.AiLauncherAction
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.ShelfItemEntity
import com.example.core.data.repository.UndoAction
import com.example.core.rss.RssArticle
import com.example.core.search.CommandResultKind
import com.example.core.search.CommandSearchHelper
import com.example.core.theme.BadgePlacement
import com.example.core.theme.DrawerSortMode
import com.example.core.theme.GridConfig
import com.example.core.theme.NotificationBadgeMode
import com.example.feature.home.components.AppIconItem
import com.example.feature.home.components.FolderIconItem
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.launch

enum class DrawerTab {
    UNSORTED,
    ALL,
    FOLDERS
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    unsortedApps: List<AppEntry>,
    allApps: List<AppEntry>,
    folders: List<FolderEntity>,
    folderAppsMap: Map<String, List<AppEntry>>,
    gridConfig: GridConfig,
    appAlertCounts: Map<String, Int> = emptyMap(),
    shelfItems: List<ShelfItemEntity> = emptyList(),
    rssArticles: List<RssArticle> = emptyList(),
    lastUndoAction: UndoAction?,
    undoCount: Int = if (lastUndoAction != null) 1 else 0,
    onToggleViewMode: () -> Unit,
    onUpdateSortMode: (String) -> Unit = {},
    onToggleFavoriteApps: (keys: List<String>, favorite: Boolean) -> Unit = { _, _ -> },
    onApplyCategorySuggestions: (Map<String, List<String>>) -> Unit = {},
    onAutoCategorizeWithAi: (((Result<List<AiCategoryProposal>>) -> Unit) -> Unit)? = null,
    onRunAiCommandSearch: ((query: String, onResult: (Result<AiCommandResult>) -> Unit) -> Unit)? = null,
    onExecuteAiLauncherAction: (AiLauncherAction) -> Unit = {},
    onUndo: () -> Unit,
    onDismissUndo: () -> Unit,
    onOpenWebLinkCreator: () -> Unit,
    onOpenUrl: (String) -> Unit = {},
    onOpenShelf: () -> Unit = {},
    onOpenBlitzSort: () -> Unit = {},
    onAddShelfItem: ((title: String, content: String, url: String?) -> Unit)? = null,
    dustRadarCount: Int = 0,
    onOpenDustRadar: (() -> Unit)? = null,
    onAppClick: (AppEntry) -> Unit,
    onAppFreeformClick: (AppEntry) -> Unit = onAppClick,
    onAppLongClick: (AppEntry) -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
    onFolderLongClick: (FolderEntity) -> Unit,
    onMoveAppsToFolder: (keys: List<String>, folderId: String) -> Unit,
    onEvictAppsBackToUnsorted: (keys: List<String>) -> Unit,
    onCreateFolderAndMove: (keys: List<String>, folderName: String) -> Unit,
    onHideAppsToVault: (keys: List<String>) -> Unit,
    onCloseDrawer: () -> Unit,
    initialTab: DrawerTab = DrawerTab.UNSORTED,
    focusSearchOnOpen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(initialTab) }
    var selectedFolderTabId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var filterFavoritesOnly by remember { mutableStateOf(false) }
    var filterWorkProfileOnly by remember { mutableStateOf(false) }
    var selectedTagFilter by remember { mutableStateOf<String?>(null) }
    var showSuggestionsDialog by remember { mutableStateOf(false) }
    var isAiSearching by remember { mutableStateOf(false) }
    var aiCommandResult by remember { mutableStateOf<AiCommandResult?>(null) }
    var aiCommandError by remember { mutableStateOf<String?>(null) }
    var randomRerollNonce by remember { mutableStateOf(0) }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            aiCommandResult = null
            aiCommandError = null
            isAiSearching = false
        }
    }

    val allAppsByKey = remember(allApps) { allApps.associateBy { it.componentKey } }

    fun triggerAiCommandSearch() {
        val q = searchQuery.trim()
        if (q.length < 3 || isAiSearching || onRunAiCommandSearch == null) return
        isAiSearching = true
        aiCommandError = null
        onRunAiCommandSearch(q) { res ->
            isAiSearching = false
            res.onSuccess { parsed ->
                aiCommandResult = parsed
            }.onFailure { err ->
                aiCommandError = err.localizedMessage ?: "AI command search failed"
            }
        }
    }

    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(initialTab, focusSearchOnOpen, gridConfig.autoFocusSearchKeyboard) {
        activeTab = initialTab
        if (focusSearchOnOpen || gridConfig.autoFocusSearchKeyboard) {
            searchFocusRequester.requestFocus()
        }
    }

    val selectedKeys = remember { mutableStateListOf<String>() }
    var showFolderPickerDialog by remember { mutableStateOf(false) }

    val foldersById = remember(folders) { folders.associateBy { it.folderId } }
    val activeBadgeMode = remember(gridConfig.badgeMode) { NotificationBadgeMode.fromName(gridConfig.badgeMode) }
    val activeBadgePlacement = remember(gridConfig.badgePlacement) { BadgePlacement.fromId(gridConfig.badgePlacement) }
    val activeSortMode = remember(gridConfig.drawerSortMode) { DrawerSortMode.fromId(gridConfig.drawerSortMode) }
    val isListView = gridConfig.drawerViewMode == "LIST"
    val drawerCols = gridConfig.drawerColumns.coerceIn(3, 6)

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    BackHandler {
        when {
            showSuggestionsDialog -> showSuggestionsDialog = false
            selectedKeys.isNotEmpty() -> selectedKeys.clear()
            searchQuery.isNotEmpty() -> searchQuery = ""
            selectedFolderTabId != null -> selectedFolderTabId = null
            filterFavoritesOnly || filterWorkProfileOnly || selectedTagFilter != null -> {
                filterFavoritesOnly = false
                filterWorkProfileOnly = false
                selectedTagFilter = null
            }
            else -> onCloseDrawer()
        }
    }

    val hasWorkProfileApps by remember(allApps) {
        derivedStateOf { allApps.any { it.userSerial != 0L } }
    }

    val availableTags by remember(activeTab, unsortedApps, allApps) {
        derivedStateOf {
            val source = if (activeTab == DrawerTab.UNSORTED) unsortedApps else allApps
            source.flatMap { app ->
                app.customTags.orEmpty()
                    .split(',', ';')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            }.distinct().sortedBy { it.lowercase() }
        }
    }

    val filteredApps by remember(
        activeTab,
        selectedFolderTabId,
        folderAppsMap,
        unsortedApps,
        allApps,
        searchQuery,
        filterFavoritesOnly,
        filterWorkProfileOnly,
        selectedTagFilter,
        activeSortMode
    ) {
        derivedStateOf {
            val source = when {
                selectedFolderTabId != null -> folderAppsMap[selectedFolderTabId].orEmpty()
                activeTab == DrawerTab.UNSORTED -> unsortedApps
                else -> allApps
            }
            val q = searchQuery.trim().lowercase()
            val tagNeedle = selectedTagFilter?.lowercase()

            val matched = source.filter { app ->
                val matchesFav = !filterFavoritesOnly || app.isFavorite
                val matchesWork = !filterWorkProfileOnly || app.userSerial != 0L
                val matchesTag = if (tagNeedle == null) {
                    true
                } else {
                    app.customTags.orEmpty()
                        .split(',', ';')
                        .any { it.trim().lowercase() == tagNeedle }
                }
                val matchesSearch = if (q.isEmpty()) {
                    true
                } else {
                    app.labelLower.contains(q) ||
                        (app.customLabel?.lowercase()?.contains(q) == true) ||
                        (app.searchAliases?.lowercase()?.contains(q) == true) ||
                        (app.customTags?.lowercase()?.contains(q) == true) ||
                        (app.notes?.lowercase()?.contains(q) == true) ||
                        (app.webUrl?.lowercase()?.contains(q) == true)
                }
                matchesFav && matchesWork && matchesTag && matchesSearch
            }

            when (activeSortMode) {
                DrawerSortMode.ALPHA -> matched.sortedBy { (it.customLabel ?: it.label).lowercase() }
                DrawerSortMode.MOST_USED -> matched.sortedWith(
                    compareByDescending<AppEntry> { it.usageCount }
                        .thenBy { (it.customLabel ?: it.label).lowercase() }
                )
                DrawerSortMode.RECENT -> matched.sortedWith(
                    compareByDescending<AppEntry> { it.lastInstalledAt }
                        .thenBy { (it.customLabel ?: it.label).lowercase() }
                )
            }
        }
    }

    val filteredFolders by remember(folders, searchQuery) {
        derivedStateOf {
            val ordered = folders.sortedBy { if (it.parentFolderId == null) 0 else 1 }
            if (searchQuery.isBlank()) {
                ordered
            } else {
                val q = searchQuery.trim().lowercase()
                ordered.filter { it.name.lowercase().contains(q) }
            }
        }
    }

    val instantCommandResult = remember(
        searchQuery,
        gridConfig.labsQuickNoteCaptureEnabled,
        gridConfig.labsExtraSearchToolsEnabled,
        randomRerollNonce
    ) {
        CommandSearchHelper.evaluateInstantCommand(
            raw = searchQuery,
            enableQuickNote = gridConfig.labsQuickNoteCaptureEnabled,
            enableExtraTools = gridConfig.labsExtraSearchToolsEnabled,
            randomSeed = null
        )
    }

    val matchedShelfItems by remember(shelfItems, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            if (q.length < 2) emptyList()
            else shelfItems.filter {
                it.title.lowercase().contains(q) ||
                    it.content.lowercase().contains(q) ||
                    (it.url?.lowercase()?.contains(q) == true)
            }
        }
    }

    val matchedRssArticles by remember(rssArticles, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            if (q.length < 2) emptyList()
            else rssArticles.filter {
                it.title.lowercase().contains(q) || it.source.lowercase().contains(q)
            }
        }
    }

    val alphaIndexMap by remember(filteredApps) {
        derivedStateOf {
            val map = mutableMapOf<Char, Int>()
            filteredApps.forEachIndexed { idx, app ->
                val ch = (app.customLabel ?: app.label).trim().firstOrNull()?.uppercaseChar()
                if (ch != null && ch in 'A'..'Z' && !map.containsKey(ch)) {
                    map[ch] = idx
                }
            }
            map
        }
    }

    val categorySuggestions by remember(unsortedApps, showSuggestionsDialog) {
        derivedStateOf {
            if (showSuggestionsDialog) CategorySuggestionHelper.suggestCategories(unsortedApps)
            else emptyList()
        }
    }

    val blackoutStyle = LocalBlackoutStyle.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(blackoutStyle.bgColor)
            .statusBarsPadding()
            .testTag("app_drawer_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: Back / Search / View Toggle / Add Web Link
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (selectedKeys.isNotEmpty()) selectedKeys.clear()
                        else onCloseDrawer()
                    },
                    modifier = Modifier.testTag("drawer_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = GhostSkinWhite
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (activeTab == DrawerTab.ALL) {
                                "Search all ${allApps.size} apps, tags & aliases..."
                            } else {
                                "Search ${unsortedApps.size} unsorted..."
                            },
                            color = AftermathAsh.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = blackoutStyle.textMutedColor
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = blackoutStyle.textPrimaryColor,
                        unfocusedTextColor = blackoutStyle.textPrimaryColor,
                        focusedBorderColor = blackoutStyle.accentColor,
                        unfocusedBorderColor = GunmetalGray.copy(alpha = 0.6f),
                        focusedContainerColor = blackoutStyle.surfaceColor,
                        unfocusedContainerColor = blackoutStyle.surfaceColor.copy(alpha = 0.8f)
                    ),
                    shape = CutCornerShape(8.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            when {
                                instantCommandResult?.kind == CommandResultKind.DIRECT_URL -> {
                                    val url = instantCommandResult.answerText
                                    searchQuery = ""
                                    focusManager.clearFocus()
                                    onOpenUrl(url)
                                }
                                activeTab != DrawerTab.FOLDERS && filteredApps.size == 1 -> {
                                    val single = filteredApps.first()
                                    focusManager.clearFocus()
                                    onAppClick(single)
                                }
                                gridConfig.enableAiFeatures &&
                                    onRunAiCommandSearch != null &&
                                    searchQuery.trim().split(' ').count { it.isNotBlank() } >= 2 &&
                                    filteredApps.isEmpty() -> {
                                    focusManager.clearFocus()
                                    triggerAiCommandSearch()
                                }
                                else -> focusManager.clearFocus()
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .focusRequester(searchFocusRequester)
                        .testTag("drawer_search_input")
                )

                IconButton(
                    onClick = onToggleViewMode,
                    modifier = Modifier.testTag("drawer_view_mode_toggle")
                ) {
                    Icon(
                        imageVector = if (isListView) Icons.Default.GridView else Icons.AutoMirrored.Filled.ViewList,
                        contentDescription = if (isListView) "Switch to Grid View" else "Switch to List View",
                        tint = GhostSkinWhite
                    )
                }

                IconButton(
                    onClick = onOpenWebLinkCreator,
                    modifier = Modifier.testTag("drawer_add_web_link_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = "Add Web Link",
                        tint = blackoutStyle.accentColor
                    )
                }
            }

            // Segmented Tab Selector with Live Eviction Count
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(CutCornerShape(8.dp))
                    .background(blackoutStyle.surfaceColor)
                    .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(8.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DrawerTabButton(
                    title = "UNSORTED (${unsortedApps.size})",
                    isSelected = activeTab == DrawerTab.UNSORTED && selectedFolderTabId == null,
                    onClick = {
                        selectedFolderTabId = null
                        activeTab = DrawerTab.UNSORTED
                    },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(4.dp))

                DrawerTabButton(
                    title = "ALL (${allApps.size})",
                    isSelected = activeTab == DrawerTab.ALL && selectedFolderTabId == null,
                    onClick = {
                        selectedFolderTabId = null
                        activeTab = DrawerTab.ALL
                    },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(4.dp))

                DrawerTabButton(
                    title = "FOLDERS (${folders.size})",
                    isSelected = activeTab == DrawerTab.FOLDERS,
                    onClick = {
                        selectedFolderTabId = null
                        activeTab = DrawerTab.FOLDERS
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Optional swipeable Folder Tabs bar for one-handed navigation across 1,000+ apps
            if (gridConfig.showDrawerFolderTabs && folders.isNotEmpty() && activeTab != DrawerTab.FOLDERS) {
                val orderedTabFolders = remember(folders) {
                    folders.sortedWith(
                        compareBy<FolderEntity> { if (it.parentFolderId == null) 0 else 1 }
                            .thenBy { it.name.lowercase() }
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_folder_tabs_row")
                ) {
                    items(orderedTabFolders, key = { "ftab_${it.folderId}" }) { folder ->
                        val isSel = selectedFolderTabId == folder.folderId
                        val count = folderAppsMap[folder.folderId]?.size ?: 0
                        DrawerFilterChip(
                            label = "${folder.name} ($count)",
                            isSelected = isSel,
                            accentColor = folder.accentColorHex?.let { parseHexColor(it, blackoutStyle.accentColor) }
                                ?: blackoutStyle.accentColor,
                            onClick = {
                                selectedFolderTabId = if (isSel) null else folder.folderId
                            },
                            modifier = Modifier.testTag("drawer_folder_tab_${folder.folderId}")
                        )
                    }
                    val activeFolder = selectedFolderTabId?.let { foldersById[it] }
                    if (activeFolder != null) {
                        item(key = "ftab_open_overlay") {
                            DrawerFilterChip(
                                label = "OPEN FULL",
                                isSelected = false,
                                accentColor = blackoutStyle.accentColor,
                                onClick = { onFolderClick(activeFolder) },
                                modifier = Modifier.testTag("drawer_folder_tab_open_full")
                            )
                        }
                    }
                }
            }

            // Sort, Filter & Reviewable Suggestion Strip
            if (activeTab != DrawerTab.FOLDERS) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (activeTab == DrawerTab.UNSORTED && selectedFolderTabId == null && unsortedApps.isNotEmpty()) {
                        item(key = "blitz_sort") {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(6.dp))
                                    .background(blackoutStyle.accentColor)
                                    .clickable { onOpenBlitzSort() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("drawer_blitz_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = GhostSkinWhite,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "BLITZ",
                                        color = GhostSkinWhite,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }

                        if (gridConfig.labsDustRadarEnabled && onOpenDustRadar != null && dustRadarCount > 0) {
                            item(key = "dust_radar_chip") {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CutCornerShape(6.dp))
                                        .background(Color(0xFF15181C))
                                        .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.65f), CutCornerShape(6.dp))
                                        .clickable { onOpenDustRadar() }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("drawer_dust_radar_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "DUST ($dustRadarCount)",
                                        color = blackoutStyle.accentColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }

                        item(key = "suggest_folders") {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(6.dp))
                                    .background(blackoutStyle.accentColor.copy(alpha = 0.2f))
                                    .border(1.dp, blackoutStyle.accentColor, CutCornerShape(6.dp))
                                    .clickable { showSuggestionsDialog = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("drawer_suggest_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = blackoutStyle.accentColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "SUGGEST",
                                        color = blackoutStyle.textPrimaryColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }

                        if (gridConfig.enableAiFeatures && onAutoCategorizeWithAi != null) {
                            item(key = "ai_auto_sort") {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CutCornerShape(6.dp))
                                        .background(blackoutStyle.accentColor.copy(alpha = 0.32f))
                                        .border(1.dp, blackoutStyle.accentColor, CutCornerShape(6.dp))
                                        .clickable { showSuggestionsDialog = true }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("drawer_ai_sort_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = blackoutStyle.accentColor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "AI SORT",
                                            color = blackoutStyle.textPrimaryColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(DrawerSortMode.entries, key = { it.id }) { mode ->
                        val isSelected = activeSortMode == mode
                        DrawerFilterChip(
                            label = mode.label,
                            isSelected = isSelected,
                            accentColor = blackoutStyle.accentColor,
                            onClick = { onUpdateSortMode(mode.id) },
                            modifier = Modifier.testTag("drawer_sort_${mode.id.lowercase()}")
                        )
                    }

                    item(key = "filter_fav") {
                        DrawerFilterChip(
                            label = "★ Favs",
                            isSelected = filterFavoritesOnly,
                            accentColor = Color(0xFFFFC107),
                            onClick = { filterFavoritesOnly = !filterFavoritesOnly },
                            modifier = Modifier.testTag("drawer_filter_favorites")
                        )
                    }

                    if (hasWorkProfileApps || filterWorkProfileOnly) {
                        item(key = "filter_work") {
                            DrawerFilterChip(
                                label = "Work / Dual",
                                isSelected = filterWorkProfileOnly,
                                accentColor = Color(0xFF38BDF8),
                                onClick = { filterWorkProfileOnly = !filterWorkProfileOnly },
                                modifier = Modifier.testTag("drawer_filter_work_profile")
                            )
                        }
                    }

                    items(availableTags, key = { "tag_$it" }) { tag ->
                        val selected = selectedTagFilter.equals(tag, ignoreCase = true)
                        DrawerFilterChip(
                            label = "#$tag",
                            isSelected = selected,
                            accentColor = blackoutStyle.accentColor,
                            onClick = {
                                selectedTagFilter = if (selected) null else tag
                            }
                        )
                    }
                }
            }

            // Session Undo Banner
            AnimatedVisibility(visible = lastUndoAction != null && selectedKeys.isEmpty()) {
                if (lastUndoAction != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(CutCornerShape(8.dp))
                            .background(blackoutStyle.accentColor.copy(alpha = 0.14f))
                            .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.7f), CutCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lastUndoAction.summary,
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (undoCount > 1) {
                                Text(
                                    text = "$undoCount undo steps saved locally",
                                    color = blackoutStyle.textMutedColor,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(4.dp))
                                    .background(blackoutStyle.accentColor)
                                    .clickable(onClick = onUndo)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("drawer_undo_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Undo",
                                    tint = GhostSkinWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (undoCount > 1) "UNDO ($undoCount)" else "UNDO",
                                    color = GhostSkinWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(onClick = onDismissUndo) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Dismiss",
                                    tint = AftermathAsh,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Unified Command Search HUD (Inline Math, Unit Conversion, Folders, Shelf, RSS & Web Search)
            if (searchQuery.isNotBlank() && selectedKeys.isEmpty()) {
                val showAiBar = gridConfig.enableAiFeatures &&
                    onRunAiCommandSearch != null &&
                    searchQuery.trim().length >= 3 &&
                    instantCommandResult == null
                CommandHudPanel(
                    searchQuery = searchQuery,
                    instantResult = instantCommandResult,
                    matchedFolders = if (activeTab != DrawerTab.FOLDERS) filteredFolders else emptyList(),
                    matchedShelfItems = matchedShelfItems,
                    matchedRssArticles = matchedRssArticles,
                    onOpenFolder = { folder -> onFolderClick(folder) },
                    onOpenShelf = onOpenShelf,
                    onOpenUrl = onOpenUrl,
                    onSaveQuickNote = onAddShelfItem?.let { addFn ->
                        { title, content, url ->
                            addFn(title, content, url)
                            Toast.makeText(context, "Saved to Home Shelf", Toast.LENGTH_SHORT).show()
                            if (instantCommandResult?.kind == CommandResultKind.QUICK_NOTE) {
                                searchQuery = ""
                            }
                        }
                    },
                    onRerollRandom = { randomRerollNonce += 1 },
                    aiCommandSlot = if (showAiBar) {
                        {
                            AiCommandResultsCard(
                                query = searchQuery.trim(),
                                isLoading = isAiSearching,
                                result = aiCommandResult,
                                errorMessage = aiCommandError,
                                allAppsByKey = allAppsByKey,
                                foldersById = foldersById,
                                onTriggerSearch = { triggerAiCommandSearch() },
                                onDismiss = {
                                    aiCommandResult = null
                                    aiCommandError = null
                                },
                                onOpenApp = { app, preferFreeform ->
                                    if (preferFreeform) onAppFreeformClick(app) else onAppClick(app)
                                },
                                onOpenFolder = { folder -> onFolderClick(folder) },
                                onRunAction = { action ->
                                    if (action.actionId == "RUN_AI_AUTO_SORT") {
                                        showSuggestionsDialog = true
                                    } else {
                                        onExecuteAiLauncherAction(action)
                                    }
                                }
                            )
                        }
                    } else null
                )
            }

            // Main Content Area
            if (activeTab == DrawerTab.FOLDERS) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 90.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    items(
                        items = filteredFolders,
                        key = { it.folderId }
                    ) { folder ->
                        val appsInFolder = folderAppsMap[folder.folderId] ?: emptyList()
                        val folderAlertCount = appsInFolder.sumOf { appAlertCounts[it.packageName] ?: 0 }
                        val subCount = folders.count { it.parentFolderId == folder.folderId }
                        FolderIconItem(
                            folder = folder,
                            appsInside = appsInFolder,
                            subFoldersCount = subCount,
                            iconSizeDp = 64f,
                            labelSizeSp = 12f,
                            showLabel = true,
                            alertCount = folderAlertCount,
                            badgeMode = activeBadgeMode,
                            badgePlacement = activeBadgePlacement,
                            globalBadgeColorHex = gridConfig.badgeColorHex,
                            onClick = { onFolderClick(folder) },
                            onLongClick = { onFolderLongClick(folder) }
                        )
                    }

                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(94.dp)
                                .clip(CutCornerShape(12.dp))
                                .background(blackoutStyle.surfaceColor.copy(alpha = 0.5f))
                                .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.45f), CutCornerShape(12.dp))
                                .clickable { showFolderPickerDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.CreateNewFolder,
                                    contentDescription = "New Folder",
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "+ NEW FOLDER",
                                    color = GhostSkinWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                // Apps Grid or List with optional Alphabetical Jump Rail (active during ALPHA sort)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    val showRail = activeSortMode == DrawerSortMode.ALPHA &&
                        gridConfig.showAlphaJumpRail &&
                        alphaIndexMap.size > 3
                    val rightRailPadding = if (showRail) 26.dp else 8.dp

                    if (filteredApps.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No apps match current search or filters.",
                                color = AftermathAsh,
                                fontSize = 12.sp
                            )
                        }
                    } else if (isListView) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(start = 12.dp, end = rightRailPadding, top = 6.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = filteredApps,
                                key = { it.componentKey },
                                contentType = { "app_list_row" }
                            ) { app ->
                                val isSelected = selectedKeys.contains(app.componentKey)
                                val folderName = app.folderId?.let { foldersById[it]?.name }

                                DrawerAppListRow(
                                    app = app,
                                    folderName = folderName,
                                    isSelected = isSelected,
                                    alertCount = appAlertCounts[app.packageName] ?: 0,
                                    badgeMode = activeBadgeMode,
                                    globalBadgeColorHex = gridConfig.badgeColorHex,
                                    showProfileBadge = gridConfig.showProfileBadges,
                                    onClick = {
                                        if (selectedKeys.isNotEmpty()) {
                                            if (isSelected) selectedKeys.remove(app.componentKey)
                                            else selectedKeys.add(app.componentKey)
                                        } else {
                                            onAppClick(app)
                                        }
                                    },
                                    onLongClick = {
                                        if (selectedKeys.isEmpty()) {
                                            selectedKeys.add(app.componentKey)
                                        } else {
                                            onAppLongClick(app)
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(drawerCols),
                            contentPadding = PaddingValues(start = 8.dp, end = rightRailPadding, top = 8.dp, bottom = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = filteredApps,
                                key = { it.componentKey },
                                contentType = { "app_icon" }
                            ) { app ->
                                val isSelected = selectedKeys.contains(app.componentKey)

                                Box(
                                    modifier = Modifier
                                        .height(if (gridConfig.showDrawerLabels) 88.dp else 68.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.25f)
                                            else Color.Transparent
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 0.dp,
                                            color = if (isSelected) blackoutStyle.accentColor else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                ) {
                                    AppIconItem(
                                        app = app,
                                        iconSizeDp = 50f,
                                        labelSizeSp = 11f,
                                        showLabel = gridConfig.showDrawerLabels,
                                        alertCount = appAlertCounts[app.packageName] ?: 0,
                                        badgeMode = activeBadgeMode,
                                        badgePlacement = activeBadgePlacement,
                                        globalBadgeColorHex = gridConfig.badgeColorHex,
                                        showProfileBadge = gridConfig.showProfileBadges,
                                        onClick = {
                                            if (selectedKeys.isNotEmpty()) {
                                                if (isSelected) selectedKeys.remove(app.componentKey)
                                                else selectedKeys.add(app.componentKey)
                                            } else {
                                                onAppClick(app)
                                            }
                                        },
                                        onLongClick = {
                                            if (selectedKeys.isEmpty()) {
                                                selectedKeys.add(app.componentKey)
                                            } else {
                                                onAppLongClick(app)
                                            }
                                        }
                                    )

                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(18.dp)
                                                .background(blackoutStyle.accentColor, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = GhostSkinWhite,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Alphabetical Jump Rail
                    if (showRail) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 2.dp, top = 8.dp, bottom = 80.dp)
                                .fillMaxHeight()
                                .width(22.dp)
                                .clip(CutCornerShape(6.dp))
                                .background(blackoutStyle.surfaceColor.copy(alpha = 0.75f)),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            alphaIndexMap.keys.sorted().forEach { letter ->
                                Text(
                                    text = letter.toString(),
                                    color = AftermathAsh,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable {
                                            val targetIdx = alphaIndexMap[letter] ?: 0
                                            coroutineScope.launch {
                                                if (isListView) listState.scrollToItem(targetIdx)
                                                else gridState.scrollToItem(targetIdx)
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bulk Selection Action Bar pinned to bottom
        AnimatedVisibility(
            visible = selectedKeys.isNotEmpty(),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val allSelectedFav = selectedKeys.all { k ->
                allApps.find { it.componentKey == k }?.isFavorite == true
            }

            Surface(
                color = blackoutStyle.surfaceColor,
                shape = CutCornerShape(topStart = 16.dp, topEnd = 16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${selectedKeys.size} SELECTED",
                            color = GhostSkinWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                        Row {
                            Text(
                                text = "Select All",
                                color = AftermathAsh,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        selectedKeys.clear()
                                        selectedKeys.addAll(filteredApps.map { it.componentKey })
                                    }
                                    .padding(end = 12.dp, top = 2.dp)
                            )
                            Text(
                                text = "Clear",
                                color = AftermathAsh,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { selectedKeys.clear() }
                                    .padding(top = 2.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                    ) {
                        Button(
                            onClick = {
                                onToggleFavoriteApps(selectedKeys.toList(), !allSelectedFav)
                                selectedKeys.clear()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF282214)),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier.testTag("bulk_star_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Toggle Favorite",
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (allSelectedFav) "UNSTAR" else "STAR",
                                color = GhostSkinWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                onHideAppsToVault(selectedKeys.toList())
                                selectedKeys.clear()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier.testTag("bulk_hide_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = "Hide in Vault",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("HIDE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        if (activeTab == DrawerTab.ALL) {
                            Button(
                                onClick = {
                                    onEvictAppsBackToUnsorted(selectedKeys.toList())
                                    selectedKeys.clear()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                                shape = CutCornerShape(8.dp)
                            ) {
                                Text("UNSORT", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = { showFolderPickerDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier.testTag("bulk_move_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DriveFileMove,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("MOVE TO FOLDER", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Folder Picker Modal Dialog
        if (showFolderPickerDialog) {
            FolderPickerModal(
                folders = folders,
                targetKeys = selectedKeys.toList(),
                onSelectFolder = { folderId ->
                    onMoveAppsToFolder(selectedKeys.toList(), folderId)
                    selectedKeys.clear()
                    showFolderPickerDialog = false
                },
                onCreateNewFolder = { name ->
                    onCreateFolderAndMove(selectedKeys.toList(), name)
                    selectedKeys.clear()
                    showFolderPickerDialog = false
                },
                onDismiss = { showFolderPickerDialog = false }
            )
        }

        // Reviewable Category Suggestions Modal
        if (showSuggestionsDialog) {
            CategorySuggestionDialog(
                suggestions = categorySuggestions,
                existingFolders = folders,
                unsortedApps = unsortedApps,
                enableAiFeatures = gridConfig.enableAiFeatures,
                onAutoCategorizeWithAi = onAutoCategorizeWithAi,
                onApplySuggestions = onApplyCategorySuggestions,
                onDismiss = { showSuggestionsDialog = false }
            )
        }
    }
}

@Composable
private fun DrawerFilterChip(
    label: String,
    isSelected: Boolean,
    accentColor: Color = LocalBlackoutStyle.current.accentColor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(6.dp))
            .background(if (isSelected) accentColor.copy(alpha = 0.25f) else blackoutStyle.surfaceColor)
            .border(
                width = 1.dp,
                color = if (isSelected) accentColor else GunmetalGray.copy(alpha = 0.55f),
                shape = CutCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawerAppListRow(
    app: AppEntry,
    folderName: String?,
    isSelected: Boolean,
    alertCount: Int = 0,
    badgeMode: NotificationBadgeMode = NotificationBadgeMode.COUNT,
    globalBadgeColorHex: String = "#981518",
    showProfileBadge: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }
    val styleSig = if (iconCache != null) {
        iconCache.styleSignature.collectAsState().value
    } else ""

    var bitmap by remember(app.componentKey, app.customIconUri, app.customPackIconSpec, app.customIconShape, styleSig) {
        mutableStateOf(iconCache?.getFromMemory(app))
    }

    LaunchedEffect(app.componentKey, app.customIconUri, app.customPackIconSpec, app.customIconShape, styleSig) {
        val loaded = iconCache?.getOrLoadIcon(app)
        if (loaded != null) bitmap = loaded
    }

    val blackoutStyle = LocalBlackoutStyle.current
    val displayLabel = app.customLabel ?: app.label
    val resolvedBadgeColor = remember(app.customBadgeColorHex, globalBadgeColorHex, blackoutStyle.accentColor) {
        parseHexColor(app.customBadgeColorHex ?: globalBadgeColorHex, blackoutStyle.accentColor)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(8.dp))
            .background(
                if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.25f)
                else blackoutStyle.surfaceColor.copy(alpha = 0.72f)
            )
            .border(
                width = 1.dp,
                color = if (isSelected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.4f),
                shape = CutCornerShape(8.dp)
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = displayLabel,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(GhostSkinWhite.copy(alpha = 0.08f))
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (app.isFavorite) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Favorite",
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = displayLabel,
                    color = blackoutStyle.labelColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = blackoutStyle.labelFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showProfileBadge && app.userSerial != 0L) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF0F172A), CutCornerShape(4.dp))
                            .border(1.dp, Color(0xFF38BDF8), CutCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text("WORK", color = Color(0xFF38BDF8), fontSize = 8.sp, fontWeight = FontWeight.Black)
                    }
                }
                if (alertCount > 0 && badgeMode != NotificationBadgeMode.OFF) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(resolvedBadgeColor, CutCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (badgeMode == NotificationBadgeMode.DOT) "•" else alertCount.toString(),
                            color = GhostSkinWhite,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                if (!app.webUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(blackoutStyle.accentColor.copy(alpha = 0.25f), CutCornerShape(4.dp))
                            .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.7f), CutCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text("WEB", color = blackoutStyle.accentColor, fontSize = 8.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            if (folderName != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = folderName,
                        color = AftermathAsh,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Text(
                    text = app.webUrl ?: "Unsorted • ${app.packageName}",
                    color = AftermathAsh.copy(alpha = 0.7f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!app.customTags.isNullOrBlank()) {
                val formattedTags = app.customTags.split(',', ';')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString("  ") { "#$it" }
                if (formattedTags.isNotEmpty()) {
                    Text(
                        text = formattedTags,
                        color = AftermathAsh.copy(alpha = 0.9f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            if (!app.notes.isNullOrBlank()) {
                Text(
                    text = app.notes,
                    color = blackoutStyle.accentColor.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(blackoutStyle.accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = GhostSkinWhite,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun DrawerTabButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Box(
        modifier = modifier
            .clip(CutCornerShape(6.dp))
            .background(
                if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.25f)
                else Color.Transparent
            )
            .border(
                width = if (isSelected) 1.dp else 0.dp,
                color = if (isSelected) blackoutStyle.accentColor else Color.Transparent,
                shape = CutCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FolderPickerModal(
    folders: List<FolderEntity>,
    targetKeys: List<String>,
    onSelectFolder: (folderId: String) -> Unit,
    onCreateNewFolder: (folderName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    var newFolderName by remember { mutableStateOf("") }
    var destinationFilter by remember { mutableStateOf("") }
    var isCreatingNew by remember { mutableStateOf(folders.isEmpty()) }

    val visibleFolders = remember(folders, destinationFilter) {
        if (destinationFilter.isBlank()) folders
        else folders.filter { it.name.lowercase().contains(destinationFilter.trim().lowercase()) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = blackoutStyle.surfaceColor,
            shape = CutCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clickable(enabled = false) {}
                .padding(2.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "MOVE ${targetKeys.size} ITEM${if (targetKeys.size == 1) "" else "S"} TO FOLDER",
                    color = GhostSkinWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Filed items will be evicted from the Unsorted drawer view immediately.",
                    color = AftermathAsh,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )

                if (isCreatingNew) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        placeholder = { Text("Enter folder name...", color = AftermathAsh) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = blackoutStyle.textPrimaryColor,
                            unfocusedTextColor = blackoutStyle.textPrimaryColor,
                            focusedBorderColor = blackoutStyle.accentColor,
                            unfocusedBorderColor = GunmetalGray
                        ),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (folders.isNotEmpty()) {
                            Button(
                                onClick = { isCreatingNew = false },
                                colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                                shape = CutCornerShape(8.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Text("Back to Folders")
                            }
                        }

                        Button(
                            onClick = {
                                if (newFolderName.isNotBlank()) {
                                    onCreateNewFolder(newFolderName.trim())
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                            shape = CutCornerShape(8.dp)
                        ) {
                            Text("CREATE & MOVE")
                        }
                    }
                } else {
                    if (folders.size > 4) {
                        OutlinedTextField(
                            value = destinationFilter,
                            onValueChange = { destinationFilter = it },
                            placeholder = { Text("Filter destination folders...", color = blackoutStyle.textMutedColor, fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = blackoutStyle.textPrimaryColor,
                                unfocusedTextColor = blackoutStyle.textPrimaryColor,
                                focusedBorderColor = blackoutStyle.accentColor,
                                unfocusedBorderColor = GunmetalGray
                            ),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .padding(bottom = 12.dp)
                    ) {
                        items(visibleFolders, key = { it.folderId }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(CutCornerShape(8.dp))
                                    .background(blackoutStyle.bgColor)
                                    .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(8.dp))
                                    .clickable { onSelectFolder(folder.folderId) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = folder.name,
                                    color = GhostSkinWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { isCreatingNew = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                            shape = CutCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+ New Folder")
                        }

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            shape = CutCornerShape(8.dp)
                        ) {
                            Text("Cancel", color = AftermathAsh)
                        }
                    }
                }
            }
        }
    }
}
