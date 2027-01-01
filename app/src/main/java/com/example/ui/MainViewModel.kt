package com.example.ui

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LauncherApp
import com.example.MainActivity
import com.example.core.ai.AiAppExplanation
import com.example.core.ai.AiCategoryProposal
import com.example.core.ai.AiCodeFormatResult
import com.example.core.ai.AiCodeMetadata
import com.example.core.ai.AiCommandResult
import com.example.core.ai.AiDreamedTheme
import com.example.core.ai.AiDustRadarReport
import com.example.core.ai.AiPageMoodPlan
import com.example.core.ai.AiPromptIdentity
import com.example.core.ai.AiShelfDigest
import com.example.core.ai.AiTextResult
import com.example.core.ai.ChaosAiEngine
import com.example.core.ai.analyzeDustyApps
import com.example.core.ai.cleanAndFormatCodeWithDetection
import com.example.core.ai.dreamPageMood
import com.example.core.ai.explainMyShelf
import com.example.core.ai.interpretCommandQuery
import com.example.core.ai.optimizePromptBody
import com.example.core.ai.suggestCodeMetadata
import com.example.core.ai.suggestPromptIdentity
import com.example.core.ai.transformCodeSnippet
import com.example.core.mcp.McpHttpClient
import com.example.core.mcp.McpServerConfig
import com.example.core.mcp.McpServerTestResult
import com.example.core.search.DustCollectorHelper
import com.example.core.search.DustyAppItem
import com.example.core.data.local.AppEntry
import com.example.core.data.local.CodeSnippetEntity
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.FolderMemberEntity
import com.example.core.data.local.HomeItemEntity
import com.example.core.data.local.HomePageEntity
import com.example.core.data.local.PromptEntryEntity
import com.example.core.data.local.ShelfItemEntity
import com.example.core.vault.GitHubRepoStatus
import com.example.core.vault.PromptImageStorage
import com.example.core.vault.VaultRepoConfig
import com.example.core.data.repository.BackupManager
import com.example.core.data.repository.BackupPreviewReport
import com.example.core.data.repository.ProfileSnapshotsManager
import com.example.core.data.repository.UndoAction
import com.example.core.data.repository.UndoHistoryManager
import com.example.core.data.repository.WorkspaceProfileMeta
import com.example.core.icons.InstalledIconPack
import com.example.core.rss.RssArticle
import com.example.core.theme.ClockStyle
import com.example.core.theme.CustomFontStorage
import com.example.core.theme.DashboardCardType
import com.example.core.theme.GridConfig
import com.example.core.theme.IconShapeMask
import com.example.core.theme.IconStyleTreatment
import com.example.core.theme.PageMood
import com.example.core.theme.QuickthemeExtractor
import com.example.core.theme.ThemePreset
import com.example.core.theme.VoidBlackPreset
import com.example.core.theme.WallpaperMode
import com.example.core.theme.decodePageMoods
import com.example.core.theme.encodePageMoods
import com.example.core.widgets.GridCollisionHelper
import com.example.notifications.BlackoutNotificationListenerService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class FocusTimerState(
    val durationSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val completedSessions: Int = 0
) {
    val progressFraction: Float
        get() = if (durationSeconds > 0) {
            ((durationSeconds - remainingSeconds).toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

data class PendingWidgetPlacement(
    val appWidgetId: Int,
    val providerInfo: AppWidgetProviderInfo,
    val pageId: String,
    val gridRow: Int,
    val gridCol: Int,
    val rowSpan: Int,
    val colSpan: Int,
    val replacingItemId: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as LauncherApp).container
    private val repo = container.appsSyncRepository
    private val db = container.database
    private val settings = container.settingsDataStore
    private val vaultDao = db.vaultDao()
    private val gitHubVaultSync = container.gitHubVaultSync
    val widgetManager = container.widgetHostManager
    val aiEngine = ChaosAiEngine(appContext = application.applicationContext)
    private val mcpClient = McpHttpClient()

    val mcpServers: StateFlow<List<McpServerConfig>> = settings.mcpServersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val codeSnippets: StateFlow<List<CodeSnippetEntity>> = vaultDao.observeAllSnippets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val promptEntries: StateFlow<List<PromptEntryEntity>> = vaultDao.observeAllPrompts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val codeRepoConfig: StateFlow<VaultRepoConfig> = settings.codeRepoConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VaultRepoConfig())

    val promptRepoConfig: StateFlow<VaultRepoConfig> = settings.promptRepoConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VaultRepoConfig())

    val shelfRepoConfig: StateFlow<VaultRepoConfig> = settings.shelfRepoConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VaultRepoConfig())

    private val _isCodeSyncing = MutableStateFlow(false)
    val isCodeSyncing: StateFlow<Boolean> = _isCodeSyncing.asStateFlow()

    private val _isPromptSyncing = MutableStateFlow(false)
    val isPromptSyncing: StateFlow<Boolean> = _isPromptSyncing.asStateFlow()

    private val _isShelfSyncing = MutableStateFlow(false)
    val isShelfSyncing: StateFlow<Boolean> = _isShelfSyncing.asStateFlow()

    private val _codeSyncMessage = MutableStateFlow<String?>(null)
    val codeSyncMessage: StateFlow<String?> = _codeSyncMessage.asStateFlow()

    private val _promptSyncMessage = MutableStateFlow<String?>(null)
    val promptSyncMessage: StateFlow<String?> = _promptSyncMessage.asStateFlow()

    private val _shelfSyncMessage = MutableStateFlow<String?>(null)
    val shelfSyncMessage: StateFlow<String?> = _shelfSyncMessage.asStateFlow()

    val themePreset: StateFlow<ThemePreset> = settings.themePresetFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VoidBlackPreset)

    val hasCustomPalette: StateFlow<Boolean> = settings.hasCustomPaletteFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val gridConfig: StateFlow<GridConfig> = settings.gridConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GridConfig())

    val unsortedApps: StateFlow<List<AppEntry>> = repo.unsortedApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allApps: StateFlow<List<AppEntry>> = repo.allApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hiddenApps: StateFlow<List<AppEntry>> = repo.hiddenApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hasVaultPin: StateFlow<Boolean> = settings.hasVaultPinFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val appAlertCounts: StateFlow<Map<String, Int>> = combine(
        settings.appAlertCountsFlow,
        BlackoutNotificationListenerService.liveNotificationCounts
    ) { manualOrInstallAlerts, systemNotifications ->
        val merged = manualOrInstallAlerts.toMutableMap()
        systemNotifications.forEach { (pkg, count) ->
            if (count > 0) {
                merged[pkg] = (merged[pkg] ?: 0) + count
            }
        }
        merged
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _isNotificationListenerEnabled = MutableStateFlow(
        BlackoutNotificationListenerService.isNotificationAccessEnabled(application)
    )
    val isNotificationListenerEnabled: StateFlow<Boolean> = _isNotificationListenerEnabled.asStateFlow()

    val dockApps: StateFlow<List<AppEntry>> = repo.dockApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderEntity>> = repo.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folderMembers: StateFlow<List<FolderMemberEntity>> = repo.folderMembers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homePages: StateFlow<List<HomePageEntity>> = repo.homePages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHomeItems: StateFlow<List<HomeItemEntity>> = db.homeDao().observeAllHomeItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shelfItems: StateFlow<List<ShelfItemEntity>> = repo.shelfItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedShelfItems: StateFlow<List<ShelfItemEntity>> = repo.archivedShelfItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalAppsCount: StateFlow<Int> = db.appDao().observeTotalAppsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val unsortedAppsCount: StateFlow<Int> = db.appDao().observeUnsortedAppsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val folderAppsMap: StateFlow<Map<String, List<AppEntry>>> = combine(
        allApps,
        folders,
        folderMembers
    ) { apps, folderList, members ->
        val appsByKey = apps.associateBy { it.componentKey }
        val extraByFolder = members.groupBy { it.folderId }
        val primaryByFolder = apps.filter { it.folderId != null }.groupBy { it.folderId!! }

        folderList.associate { folder ->
            val primary = primaryByFolder[folder.folderId].orEmpty()
            val extra = extraByFolder[folder.folderId].orEmpty()
                .mapNotNull { appsByKey[it.componentKey] }
            val combined = (primary + extra).distinctBy { it.componentKey }

            val sorted = if (folder.sortMode.equals("MANUAL", ignoreCase = true) && !folder.manualOrderKeys.isNullOrBlank()) {
                val orderIndex = folder.manualOrderKeys.split(",")
                    .mapIndexed { idx, k -> k.trim() to idx }
                    .toMap()
                combined.sortedWith(
                    compareBy<AppEntry>(
                        { orderIndex[it.componentKey] ?: Int.MAX_VALUE },
                        { (it.customLabel ?: it.label).lowercase() }
                    )
                )
            } else {
                combined.sortedBy { (it.customLabel ?: it.label).lowercase() }
            }
            folder.folderId to sorted
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _undoStack = MutableStateFlow<List<UndoAction>>(emptyList())
    val undoStack: StateFlow<List<UndoAction>> = _undoStack.asStateFlow()
    val lastUndoAction: StateFlow<UndoAction?> = _undoStack
        .map { it.lastOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _installedIconPacks = MutableStateFlow<List<InstalledIconPack>>(emptyList())
    val installedIconPacks: StateFlow<List<InstalledIconPack>> = _installedIconPacks.asStateFlow()

    private val _rssArticles = MutableStateFlow<List<RssArticle>>(emptyList())
    val rssArticles: StateFlow<List<RssArticle>> = _rssArticles.asStateFlow()

    private val _isRefreshingRss = MutableStateFlow(false)
    val isRefreshingRss: StateFlow<Boolean> = _isRefreshingRss.asStateFlow()

    private val _rssError = MutableStateFlow<String?>(null)
    val rssError: StateFlow<String?> = _rssError.asStateFlow()

    private val _focusTimer = MutableStateFlow(FocusTimerState())
    val focusTimer: StateFlow<FocusTimerState> = _focusTimer.asStateFlow()
    private var focusTimerJob: Job? = null

    private val _workspaceProfiles = MutableStateFlow<List<WorkspaceProfileMeta>>(emptyList())
    val workspaceProfiles: StateFlow<List<WorkspaceProfileMeta>> = _workspaceProfiles.asStateFlow()

    private var lastSyncedRssRaw: String? = null
    private var pendingWidgetPlacement: PendingWidgetPlacement? = null
    private var isReconfiguringExistingWidget = false

    init {
        viewModelScope.launch {
            gridConfig.collect { cfg ->
                container.iconCache.updateIconStyling(
                    iconPackPackage = cfg.iconPackPackage,
                    treatment = IconStyleTreatment.fromName(cfg.iconTreatment),
                    shapeMask = IconShapeMask.fromName(cfg.iconShapeMask)
                )
                aiEngine.updatePersonality(
                    presetId = cfg.aiPersonalityPreset,
                    customInstructions = cfg.aiCustomPersonality
                )
                if (cfg.rssFeedsRaw != lastSyncedRssRaw) {
                    lastSyncedRssRaw = cfg.rssFeedsRaw
                    if (cfg.rssFeedsRaw.isNotBlank()) {
                        refreshRssFeeds(cfg.rssFeedsRaw)
                    } else {
                        _rssArticles.value = emptyList()
                        _rssError.value = null
                    }
                }
            }
        }
        refreshIconPacks()
        refreshNotificationListenerStatus()
        refreshWorkspaceProfiles()
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                UndoHistoryManager.loadStack(getApplication())
            }
            if (loaded.isNotEmpty() && _undoStack.value.isEmpty()) {
                _undoStack.value = loaded
            }
        }
    }

    fun refreshRssFeeds(rawOverride: String? = null) {
        val raw = rawOverride ?: gridConfig.value.rssFeedsRaw
        if (raw.isBlank()) {
            _rssArticles.value = emptyList()
            _rssError.value = null
            return
        }
        viewModelScope.launch {
            _isRefreshingRss.value = true
            _rssError.value = null
            val res = container.rssFeedRepository.fetchFeeds(raw)
            _rssArticles.value = res.articles
            _rssError.value = res.errorMessage
            _isRefreshingRss.value = false
        }
    }

    fun updateRssFeedsRaw(raw: String) {
        viewModelScope.launch {
            settings.updateRssFeedsRaw(raw)
        }
    }

    fun refreshNotificationListenerStatus() {
        _isNotificationListenerEnabled.value =
            BlackoutNotificationListenerService.isNotificationAccessEnabled(getApplication())
    }

    fun openNotificationAccessSettings() {
        BlackoutNotificationListenerService.openNotificationAccessSettings(getApplication())
    }

    fun refreshIconPacks() {
        viewModelScope.launch {
            _installedIconPacks.value = container.iconPackManager.scanInstalledIconPacks()
            container.iconCache.refreshActivePackSignature(gridConfig.value.iconPackPackage)
        }
    }

    fun setCustomWallpaperFromUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = container.iconCache.saveCustomWallpaperFromUri(uri)
            if (savedPath != null) {
                val updated = gridConfig.value.copy(
                    wallpaperMode = WallpaperMode.CUSTOM.name,
                    customWallpaperPath = savedPath
                )
                settings.updateGridConfig(updated)
            }
        }
    }

    fun clearCustomWallpaper() {
        viewModelScope.launch {
            val updated = gridConfig.value.copy(
                wallpaperMode = WallpaperMode.SOLID.name,
                customWallpaperPath = null
            )
            settings.updateGridConfig(updated)
        }
    }

    fun applyQuickthemeFromWallpaper(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val path = gridConfig.value.customWallpaperPath
            val extracted = withContext(Dispatchers.IO) {
                QuickthemeExtractor.extractFromFile(path)
            }
            if (extracted != null) {
                settings.setCustomPaletteOverrides(
                    bgHex = extracted.bgHex,
                    surfaceHex = extracted.surfaceHex,
                    accentHex = extracted.accentHex,
                    textPrimaryHex = extracted.textPrimaryHex,
                    textMutedHex = extracted.textMutedHex
                )
                settings.updateGridConfig(
                    gridConfig.value.copy(badgeColorHex = extracted.accentHex)
                )
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun updatePageMood(pageId: String, mood: PageMood?) {
        viewModelScope.launch {
            val current = gridConfig.value
            val map = decodePageMoods(current.pageMoodsJson).toMutableMap()
            val hasAnySetting = mood != null && (
                !mood.accentHex.isNullOrBlank() ||
                    mood.dimAlpha != null ||
                    !mood.moodTitle.isNullOrBlank() ||
                    (!mood.labelVibe.isNullOrBlank() && mood.labelVibe != "DEFAULT") ||
                    (!mood.iconVibe.isNullOrBlank() && mood.iconVibe != "DEFAULT") ||
                    !mood.summary.isNullOrBlank() ||
                    mood.enableWidgetStacks ||
                    (!mood.pageIndicatorStyle.isNullOrBlank() && !mood.pageIndicatorStyle.equals("DOTS", ignoreCase = true))
                )
            if (!hasAnySetting) {
                map.remove(pageId)
            } else {
                map[pageId] = mood!!
            }
            settings.updateGridConfig(current.copy(pageMoodsJson = encodePageMoods(map)))
        }
    }

    fun importCustomFontFromUri(slot: String, uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val current = gridConfig.value
            val previousPath = if (slot == "TITLE") current.customTitleFontPath else current.customLabelFontPath
            val savedPath = withContext(Dispatchers.IO) {
                CustomFontStorage.importFontFromUri(getApplication(), uri, slot, previousPath)
            }
            if (savedPath != null) {
                val updated = if (slot == "TITLE") {
                    current.copy(customTitleFontPath = savedPath)
                } else {
                    current.copy(customLabelFontPath = savedPath)
                }
                settings.updateGridConfig(updated)
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun clearCustomFont(slot: String) {
        viewModelScope.launch {
            val current = gridConfig.value
            val path = if (slot == "TITLE") current.customTitleFontPath else current.customLabelFontPath
            withContext(Dispatchers.IO) {
                CustomFontStorage.deleteCustomFont(path)
            }
            val updated = if (slot == "TITLE") {
                current.copy(customTitleFontPath = null)
            } else {
                current.copy(customLabelFontPath = null)
            }
            settings.updateGridConfig(updated)
        }
    }

    fun hideAppsToVault(keys: List<String>) {
        viewModelScope.launch {
            repo.hideAppsToVault(keys)
        }
    }

    fun unhideAppsFromVault(keys: List<String>) {
        viewModelScope.launch {
            repo.unhideAppsFromVault(keys)
        }
    }

    fun setVaultPin(pin: String?) {
        viewModelScope.launch {
            settings.setVaultPin(pin)
        }
    }

    suspend fun verifyVaultPin(pin: String): Boolean {
        return settings.verifyVaultPin(pin)
    }

    private fun pushUndo(action: UndoAction?) {
        if (action == null) return
        val updated = UndoHistoryManager.pushToStack(_undoStack.value, action)
        _undoStack.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            UndoHistoryManager.saveStack(getApplication(), updated)
        }
    }

    fun moveAppsToFolderAndEvict(keys: List<String>, folderId: String) {
        viewModelScope.launch {
            val undo = repo.moveAppsToFolderAndEvictWithUndo(keys, folderId)
            pushUndo(undo)
        }
    }

    fun evictAppsBackToUnsorted(keys: List<String>) {
        viewModelScope.launch {
            val undo = repo.evictAppsBackToUnsortedWithUndo(keys)
            pushUndo(undo)
        }
    }

    fun createFolderAndMove(keys: List<String>, folderName: String) {
        viewModelScope.launch {
            val folderId = repo.createFolder(folderName)
            if (keys.isNotEmpty()) {
                val undo = repo.moveAppsToFolderAndEvictWithUndo(keys, folderId)
                pushUndo(undo)
            }
        }
    }

    fun performUndo() {
        val current = _undoStack.value
        val action = current.lastOrNull() ?: return
        val remaining = current.dropLast(1)
        _undoStack.value = remaining
        viewModelScope.launch {
            repo.performUndo(action)
            withContext(Dispatchers.IO) {
                UndoHistoryManager.saveStack(getApplication(), remaining)
            }
        }
    }

    fun dismissUndo() {
        val current = _undoStack.value
        if (current.isEmpty()) return
        val remaining = current.dropLast(1)
        _undoStack.value = remaining
        viewModelScope.launch(Dispatchers.IO) {
            UndoHistoryManager.saveStack(getApplication(), remaining)
        }
    }

    fun clearAllUndo() {
        _undoStack.value = emptyList()
        viewModelScope.launch(Dispatchers.IO) {
            UndoHistoryManager.clearStack(getApplication())
        }
    }

    fun updateFolder(folder: FolderEntity) {
        viewModelScope.launch {
            repo.updateFolder(folder)
        }
    }

    fun createSubFolder(parentFolderId: String, name: String) {
        viewModelScope.launch {
            val parent = folders.value.find { it.folderId == parentFolderId }
            repo.createFolder(
                name = name.ifBlank { "Sub-Folder" },
                shapeStyle = parent?.shapeStyle ?: "CUT_CORNER",
                accentColorHex = parent?.accentColorHex ?: "#981518",
                backgroundColorHex = parent?.backgroundColorHex ?: "#0B0F0F",
                innerColumns = parent?.innerColumns ?: 4,
                parentFolderId = parentFolderId
            )
        }
    }

    fun createIndependentFolderCopy(sourceFolderId: String, onCreated: (FolderEntity) -> Unit = {}) {
        viewModelScope.launch {
            val created = repo.createIndependentFolderCopy(sourceFolderId)
            if (created != null) {
                onCreated(created)
            }
        }
    }

    fun linkAppsToFolder(keys: List<String>, folderId: String) {
        viewModelScope.launch {
            repo.linkAppsToFolder(keys, folderId)
        }
    }

    fun removeAppFromFolder(componentKey: String, folderId: String) {
        viewModelScope.launch {
            repo.removeAppFromFolder(componentKey, folderId)
        }
    }

    fun updateFolderSortMode(folder: FolderEntity, sortMode: String) {
        viewModelScope.launch {
            val keysIfSwitchingToManual = if (sortMode == "MANUAL" && folder.manualOrderKeys.isNullOrBlank()) {
                folderAppsMap.value[folder.folderId]?.joinToString(",") { it.componentKey }
            } else {
                folder.manualOrderKeys
            }
            repo.updateFolder(folder.copy(sortMode = sortMode, manualOrderKeys = keysIfSwitchingToManual))
        }
    }

    fun updateFolderManualOrder(folder: FolderEntity, orderedKeys: List<String>) {
        viewModelScope.launch {
            repo.updateFolder(
                folder.copy(
                    sortMode = "MANUAL",
                    manualOrderKeys = orderedKeys.joinToString(",")
                )
            )
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            val undo = repo.deleteFolderWithUndo(folderId)
            pushUndo(undo)
        }
    }

    fun createWebLink(
        title: String,
        url: String,
        folderId: String?,
        pageIdToPlace: String?,
        row: Int = 3,
        col: Int = 0
    ) {
        viewModelScope.launch {
            repo.createWebLink(title, url, folderId, pageIdToPlace, row, col)
        }
    }

    fun updateAppMetadata(
        componentKey: String,
        customLabel: String?,
        notes: String?,
        aliases: String?,
        customIconUri: String?,
        customPackIconSpec: String?,
        isFavorite: Boolean,
        customTags: String?,
        customBadgeColorHex: String?,
        isLocked: Boolean? = null,
        preferFreeform: Boolean? = null
    ) {
        viewModelScope.launch {
            repo.updateAppMetadata(
                componentKey = componentKey,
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
            container.iconCache.invalidateApp(componentKey)
        }
    }

    fun updateAppIconCustomization(
        componentKey: String,
        customLabel: String?,
        customIconUri: String?,
        customPackIconSpec: String?,
        customIconShape: String?
    ) {
        viewModelScope.launch {
            repo.updateAppIconCustomization(
                componentKey = componentKey,
                customLabel = customLabel,
                customIconUri = customIconUri,
                customPackIconSpec = customPackIconSpec,
                customIconShape = customIconShape
            )
            container.iconCache.invalidateApp(componentKey)
        }
    }

    fun setAppLocked(componentKey: String, locked: Boolean) {
        viewModelScope.launch {
            repo.setAppLocked(componentKey, locked)
        }
    }

    fun setAppPreferFreeform(componentKey: String, preferFreeform: Boolean) {
        viewModelScope.launch {
            repo.setAppPreferFreeform(componentKey, preferFreeform)
        }
    }

    fun setFolderLocked(folderId: String, locked: Boolean) {
        viewModelScope.launch {
            repo.setFolderLocked(folderId, locked)
        }
    }

    fun setAppsFavorite(keys: List<String>, favorite: Boolean) {
        viewModelScope.launch {
            repo.setAppsFavorite(keys, favorite)
        }
    }

    fun updateDrawerSortMode(mode: String) {
        viewModelScope.launch {
            settings.updateDrawerSortMode(mode)
        }
    }

    fun applyCategorySuggestions(categoryToKeys: Map<String, List<String>>) {
        if (categoryToKeys.isEmpty()) return
        viewModelScope.launch {
            val allPrevStates = mutableListOf<Pair<String, String?>>()
            var totalMoved = 0
            val existingByName = folders.value.associateBy { it.name.trim().lowercase() }.toMutableMap()

            for ((categoryName, keys) in categoryToKeys) {
                val distinctKeys = keys.distinct()
                if (distinctKeys.isEmpty()) continue
                val existing = existingByName[categoryName.trim().lowercase()]
                val folderId = if (existing != null) {
                    existing.folderId
                } else {
                    val createdId = repo.createFolder(name = categoryName)
                    existingByName[categoryName.trim().lowercase()] = FolderEntity(
                        folderId = createdId,
                        name = categoryName
                    )
                    createdId
                }
                val undo = repo.moveAppsToFolderAndEvictWithUndo(distinctKeys, folderId)
                if (undo is UndoAction.AppsMoved) {
                    allPrevStates.addAll(undo.previousStates)
                    totalMoved += distinctKeys.size
                }
            }

            if (totalMoved > 0) {
                pushUndo(
                    UndoAction.AppsMoved(
                        previousStates = allPrevStates,
                        description = "Auto-filed $totalMoved item${if (totalMoved == 1) "" else "s"} across ${categoryToKeys.size} folders"
                    )
                )
            }
        }
    }

    fun addShelfItem(title: String, content: String, url: String?) {
        viewModelScope.launch {
            val saved = repo.addShelfItem(title, content, url)
            val cfg = shelfRepoConfig.value
            if (cfg.isConnected && cfg.autoSync) {
                pushSingleShelfItemInternal(cfg, saved)
            }
        }
    }

    fun updateShelfItem(item: ShelfItemEntity, title: String, content: String, url: String?) {
        viewModelScope.launch {
            val updated = repo.updateShelfItem(item, title, content, url)
            val cfg = shelfRepoConfig.value
            if (cfg.isConnected && cfg.autoSync) {
                pushSingleShelfItemInternal(cfg, updated)
            }
        }
    }

    fun toggleShelfPin(item: ShelfItemEntity) {
        viewModelScope.launch {
            repo.toggleShelfPin(item)
            val cfg = shelfRepoConfig.value
            if (cfg.isConnected && cfg.autoSync) {
                repo.getShelfItemById(item.shelfId)?.let { pushSingleShelfItemInternal(cfg, it) }
            }
        }
    }

    fun archiveShelfItem(shelfId: String) {
        viewModelScope.launch {
            repo.archiveShelfItem(shelfId)
            val cfg = shelfRepoConfig.value
            if (cfg.isConnected && cfg.autoSync) {
                repo.getShelfItemById(shelfId)?.let { pushSingleShelfItemInternal(cfg, it) }
            }
        }
    }

    fun unarchiveShelfItem(shelfId: String) {
        viewModelScope.launch {
            repo.unarchiveShelfItem(shelfId)
            val cfg = shelfRepoConfig.value
            if (cfg.isConnected && cfg.autoSync) {
                repo.getShelfItemById(shelfId)?.let { pushSingleShelfItemInternal(cfg, it) }
            }
        }
    }

    fun deleteShelfItem(shelfId: String) {
        viewModelScope.launch {
            repo.deleteShelfItem(shelfId)
            val cfg = shelfRepoConfig.value
            if (cfg.isConnected && cfg.autoSync) {
                val remaining = repo.getAllShelfItems()
                gitHubVaultSync.deleteShelfItemRemote(cfg, shelfId, remaining)
            }
        }
    }

    fun updateShelfRepoConfig(config: VaultRepoConfig) {
        viewModelScope.launch {
            settings.updateShelfRepoConfig(config)
            _shelfSyncMessage.value = if (config.isConnected) {
                "Connected to ${config.slug}"
            } else {
                "Shelf GitHub repo disconnected"
            }
        }
    }

    private suspend fun pushSingleShelfItemInternal(cfg: VaultRepoConfig, item: ShelfItemEntity) {
        _isShelfSyncing.value = true
        try {
            val all = repo.getAllShelfItems()
            gitHubVaultSync.pushShelfItem(cfg, item, all)
                .onSuccess {
                    _shelfSyncMessage.value = "Backed up \"${item.title}\" to ${cfg.slug}"
                }
                .onFailure { err ->
                    _shelfSyncMessage.value = "Backup failed: ${err.message}"
                }
        } finally {
            _isShelfSyncing.value = false
        }
    }

    fun syncAllShelfItems() {
        val cfg = shelfRepoConfig.value
        if (!cfg.isConnected || _isShelfSyncing.value) return
        viewModelScope.launch {
            _isShelfSyncing.value = true
            _shelfSyncMessage.value = "Syncing shelf to GitHub..."
            try {
                val all = repo.getAllShelfItems()
                if (all.isEmpty()) {
                    _shelfSyncMessage.value = "Shelf is empty."
                    return@launch
                }
                var ok = 0
                var fail = 0
                all.forEachIndexed { idx, item ->
                    val includeIndex = idx == all.lastIndex
                    val res = gitHubVaultSync.pushShelfItem(cfg, item, if (includeIndex) all else null)
                    res.onSuccess { ok++ }.onFailure { fail++ }
                }
                _shelfSyncMessage.value = if (fail == 0) {
                    "Synced $ok shelf item(s) to ${cfg.slug}"
                } else {
                    "Synced $ok, $fail failed (check token/repo)."
                }
            } finally {
                _isShelfSyncing.value = false
            }
        }
    }

    fun pullShelfItems() {
        val cfg = shelfRepoConfig.value
        if (!cfg.isConnected || _isShelfSyncing.value) return
        viewModelScope.launch {
            _isShelfSyncing.value = true
            _shelfSyncMessage.value = "Pulling shelf items from GitHub..."
            try {
                gitHubVaultSync.pullShelfItems(cfg)
                    .onSuccess { pulled ->
                        if (pulled.isNotEmpty()) {
                            repo.upsertShelfItems(pulled)
                        }
                        _shelfSyncMessage.value = "Restored ${pulled.size} shelf item(s) from ${cfg.slug}"
                    }
                    .onFailure { err ->
                        _shelfSyncMessage.value = "Pull failed: ${err.message}"
                    }
            } finally {
                _isShelfSyncing.value = false
            }
        }
    }

    fun openUrl(url: String) {
        repo.openUrl(url)
    }

    fun addHomePage(label: String? = null) {
        viewModelScope.launch {
            repo.addPage(label)
        }
    }

    fun renameHomePage(pageId: String, label: String) {
        viewModelScope.launch {
            repo.renamePage(pageId, label)
        }
    }

    fun moveHomePage(pageId: String, delta: Int) {
        viewModelScope.launch {
            repo.movePage(pageId, delta)
        }
    }

    fun setDefaultLandingPage(pageId: String) {
        viewModelScope.launch {
            repo.setDefaultLandingPage(pageId)
        }
    }

    fun deleteHomePage(pageId: String, migrateToPage0: Boolean) {
        viewModelScope.launch {
            repo.deletePage(pageId, migrateToPage0)
        }
    }

    fun updateTheme(presetId: String) {
        viewModelScope.launch {
            settings.updateThemePreset(presetId)
        }
    }

    fun setCustomPaletteOverrides(
        bgHex: String?,
        surfaceHex: String?,
        accentHex: String?,
        textPrimaryHex: String?,
        textMutedHex: String?
    ) {
        viewModelScope.launch {
            settings.setCustomPaletteOverrides(
                bgHex = bgHex,
                surfaceHex = surfaceHex,
                accentHex = accentHex,
                textPrimaryHex = textPrimaryHex,
                textMutedHex = textMutedHex
            )
        }
    }

    fun resetCustomThemeColors() {
        viewModelScope.launch {
            settings.resetCustomThemeColors()
        }
    }

    fun updateLayoutStyle(style: String) {
        viewModelScope.launch {
            settings.updateSettingsLayoutStyle(style)
        }
    }

    fun updateTexture(texture: String) {
        viewModelScope.launch {
            settings.updateTextureOverlay(texture)
        }
    }

    fun updateGridConfig(config: GridConfig) {
        viewModelScope.launch {
            settings.updateGridConfig(config)
        }
    }

    fun toggleDrawerViewMode() {
        viewModelScope.launch {
            val next = if (gridConfig.value.drawerViewMode == "LIST") "GRID" else "LIST"
            settings.updateDrawerViewMode(next)
        }
    }

    fun toggleLayoutLocked() {
        viewModelScope.launch {
            settings.toggleLayoutLocked()
        }
    }

    fun cycleClockStyle() {
        viewModelScope.launch {
            val styles = ClockStyle.entries
            val current = ClockStyle.fromId(gridConfig.value.clockWidgetStyle)
            val nextIdx = (styles.indexOf(current) + 1) % styles.size
            settings.updateClockStyle(styles[nextIdx].id)
        }
    }

    fun placeBuiltInClockOnPage(pageId: String, preferredRow: Int, preferredCol: Int): Boolean {
        val cfg = gridConfig.value
        val itemsOnPage = allHomeItems.value.filter { it.pageId == pageId }
        val slot = GridCollisionHelper.findBestSlotForSpan(
            itemsOnPage = itemsOnPage,
            gridRows = cfg.rows,
            gridCols = cfg.columns,
            preferredRow = preferredRow,
            preferredCol = preferredCol,
            desiredRowSpan = 2,
            desiredColSpan = cfg.columns.coerceAtMost(5)
        ) ?: return false

        viewModelScope.launch {
            repo.addItemToPage(
                HomeItemEntity(
                    itemId = UUID.randomUUID().toString(),
                    pageId = pageId,
                    itemType = "CLOCK",
                    refId = "built_in_clock",
                    gridRow = slot.row,
                    gridCol = slot.col,
                    rowSpan = slot.rowSpan,
                    colSpan = slot.colSpan
                )
            )
        }
        return true
    }

    fun placeDashboardCardOnPage(
        cardType: DashboardCardType,
        pageId: String,
        preferredRow: Int,
        preferredCol: Int
    ): Boolean {
        val cfg = gridConfig.value
        val itemsOnPage = allHomeItems.value.filter { it.pageId == pageId }
        val slot = GridCollisionHelper.findBestSlotForSpan(
            itemsOnPage = itemsOnPage,
            gridRows = cfg.rows,
            gridCols = cfg.columns,
            preferredRow = preferredRow,
            preferredCol = preferredCol,
            desiredRowSpan = cardType.defaultRowSpan.coerceAtMost(cfg.rows),
            desiredColSpan = cardType.defaultColSpan.coerceAtMost(cfg.columns)
        ) ?: return false

        viewModelScope.launch {
            repo.addItemToPage(
                HomeItemEntity(
                    itemId = UUID.randomUUID().toString(),
                    pageId = pageId,
                    itemType = cardType.itemType,
                    refId = cardType.name.lowercase(),
                    gridRow = slot.row,
                    gridCol = slot.col,
                    rowSpan = slot.rowSpan,
                    colSpan = slot.colSpan
                )
            )
        }
        return true
    }

    fun prepareNativeWidgetPlacement(
        providerInfo: AppWidgetProviderInfo,
        pageId: String,
        preferredRow: Int,
        preferredCol: Int,
        replacingItem: HomeItemEntity? = null
    ): PendingWidgetPlacement? {
        val cfg = gridConfig.value
        val itemsOnPage = allHomeItems.value.filter {
            it.pageId == pageId && it.itemId != replacingItem?.itemId
        }
        val (estCols, estRows) = widgetManager.estimateSpan(providerInfo, cfg.columns, cfg.rows)
        val slot = GridCollisionHelper.findBestSlotForSpan(
            itemsOnPage = itemsOnPage,
            gridRows = cfg.rows,
            gridCols = cfg.columns,
            preferredRow = replacingItem?.gridRow ?: preferredRow,
            preferredCol = replacingItem?.gridCol ?: preferredCol,
            desiredRowSpan = replacingItem?.rowSpan ?: estRows,
            desiredColSpan = replacingItem?.colSpan ?: estCols
        ) ?: return null

        val appWidgetId = widgetManager.allocateAppWidgetId()
        val pending = PendingWidgetPlacement(
            appWidgetId = appWidgetId,
            providerInfo = providerInfo,
            pageId = pageId,
            gridRow = slot.row,
            gridCol = slot.col,
            rowSpan = slot.rowSpan,
            colSpan = slot.colSpan,
            replacingItemId = replacingItem?.itemId
        )
        pendingWidgetPlacement = pending
        isReconfiguringExistingWidget = false
        return pending
    }

    fun handleWidgetBindPermissionResult(granted: Boolean, activity: Activity?) {
        val pending = pendingWidgetPlacement ?: return
        if (!granted) {
            widgetManager.deleteAppWidgetId(pending.appWidgetId)
            pendingWidgetPlacement = null
            return
        }
        proceedAfterWidgetBound(pending, activity)
    }

    fun proceedAfterWidgetBound(pending: PendingWidgetPlacement, activity: Activity?) {
        if (pending.providerInfo.configure != null && activity != null) {
            val launched = widgetManager.launchConfigureActivity(
                activity = activity,
                appWidgetId = pending.appWidgetId,
                requestCode = MainActivity.REQUEST_CODE_CONFIGURE_WIDGET
            )
            if (!launched) {
                commitPendingWidget()
            }
        } else {
            commitPendingWidget()
        }
    }

    fun reconfigureExistingWidget(appWidgetId: Int, activity: Activity?) {
        if (activity == null) return
        isReconfiguringExistingWidget = true
        widgetManager.launchConfigureActivity(
            activity = activity,
            appWidgetId = appWidgetId,
            requestCode = MainActivity.REQUEST_CODE_CONFIGURE_WIDGET
        )
    }

    fun onWidgetConfigureResult(success: Boolean) {
        if (isReconfiguringExistingWidget) {
            isReconfiguringExistingWidget = false
            return
        }
        val pending = pendingWidgetPlacement ?: return
        if (success) {
            commitPendingWidget()
        } else {
            widgetManager.deleteAppWidgetId(pending.appWidgetId)
            pendingWidgetPlacement = null
        }
    }

    private fun commitPendingWidget() {
        val pending = pendingWidgetPlacement ?: return
        pendingWidgetPlacement = null
        viewModelScope.launch {
            if (pending.replacingItemId != null) {
                repo.removeItemFromPage(pending.replacingItemId)
            }
            repo.addItemToPage(
                HomeItemEntity(
                    itemId = UUID.randomUUID().toString(),
                    pageId = pending.pageId,
                    itemType = "WIDGET",
                    refId = pending.appWidgetId.toString(),
                    gridRow = pending.gridRow,
                    gridCol = pending.gridCol,
                    rowSpan = pending.rowSpan,
                    colSpan = pending.colSpan
                )
            )
        }
    }

    fun updateHomeItemGeometry(updated: HomeItemEntity) {
        viewModelScope.launch {
            repo.addItemToPage(updated)
        }
    }

    fun removeWidgetItem(item: HomeItemEntity) {
        viewModelScope.launch {
            if (item.itemType == "WIDGET") {
                val id = item.refId.toIntOrNull()
                if (id != null && id > 0) {
                    widgetManager.deleteAppWidgetId(id)
                }
            }
            repo.removeItemFromPage(item.itemId)
        }
    }

    fun seedStressTestApps() {
        viewModelScope.launch {
            repo.seedStressTestApps(120)
        }
    }

    fun clearStressTestApps() {
        viewModelScope.launch {
            repo.clearStressTestApps()
        }
    }

    fun rescanApps() {
        viewModelScope.launch {
            repo.syncInstalledApps(forceDemoIfEmpty = false)
        }
    }

    fun clearIconCache() {
        container.iconCache.clear()
    }

    fun launchApp(app: AppEntry, forceFreeform: Boolean = false) {
        viewModelScope.launch {
            settings.clearAppAlert(app.packageName)
            repo.launchApp(app, forceFreeform = forceFreeform)
        }
    }

    fun flagAppAlert(packageName: String) {
        viewModelScope.launch {
            settings.incrementAppAlert(packageName)
        }
    }

    fun clearAppAlert(packageName: String) {
        viewModelScope.launch {
            settings.clearAppAlert(packageName)
        }
    }

    fun clearAllAppAlerts() {
        viewModelScope.launch {
            settings.clearAllAppAlerts()
        }
    }

    fun openAppDetails(app: AppEntry) {
        viewModelScope.launch {
            repo.openAppDetails(app)
        }
    }

    fun addItemToHomePage(pageId: String, app: AppEntry, row: Int, col: Int) {
        viewModelScope.launch {
            val itemsOnPage = allHomeItems.value.filter { it.pageId == pageId }
            val cfg = gridConfig.value
            val slot = GridCollisionHelper.findBestSlotForSpan(
                itemsOnPage = itemsOnPage,
                gridRows = cfg.rows,
                gridCols = cfg.columns,
                preferredRow = row,
                preferredCol = col,
                desiredRowSpan = 1,
                desiredColSpan = 1
            ) ?: return@launch

            val itemType = if (app.isPwaOrShortcut || !app.webUrl.isNullOrBlank()) "SHORTCUT" else "APP"
            val item = HomeItemEntity(
                itemId = UUID.randomUUID().toString(),
                pageId = pageId,
                itemType = itemType,
                refId = app.componentKey,
                gridRow = slot.row,
                gridCol = slot.col
            )
            repo.addItemToPage(item)
        }
    }

    fun addFolderToHomePage(pageId: String, folderId: String, row: Int, col: Int) {
        viewModelScope.launch {
            val itemsOnPage = allHomeItems.value.filter { it.pageId == pageId }
            val cfg = gridConfig.value
            val slot = GridCollisionHelper.findBestSlotForSpan(
                itemsOnPage = itemsOnPage,
                gridRows = cfg.rows,
                gridCols = cfg.columns,
                preferredRow = row,
                preferredCol = col,
                desiredRowSpan = 1,
                desiredColSpan = 1
            ) ?: return@launch

            val item = HomeItemEntity(
                itemId = UUID.randomUUID().toString(),
                pageId = pageId,
                itemType = "FOLDER",
                refId = folderId,
                gridRow = slot.row,
                gridCol = slot.col
            )
            repo.addItemToPage(item)
        }
    }

    fun moveOrSwapHomeItem(sourceItem: HomeItemEntity, targetRow: Int, targetCol: Int): Boolean {
        val cfg = gridConfig.value
        val itemsOnPage = allHomeItems.value.filter { it.pageId == sourceItem.pageId }
        val clampedRow = targetRow.coerceIn(0, (cfg.rows - sourceItem.rowSpan).coerceAtLeast(0))
        val clampedCol = targetCol.coerceIn(0, (cfg.columns - sourceItem.colSpan).coerceAtLeast(0))

        // If same spot, no-op
        if (clampedRow == sourceItem.gridRow && clampedCol == sourceItem.gridCol) return true

        // 1. Direct collision-free move
        if (GridCollisionHelper.canPlaceOrResize(
                itemsOnPage = itemsOnPage,
                ignoreItemId = sourceItem.itemId,
                gridRows = cfg.rows,
                gridCols = cfg.columns,
                targetRow = clampedRow,
                targetCol = clampedCol,
                rowSpan = sourceItem.rowSpan,
                colSpan = sourceItem.colSpan
            )
        ) {
            viewModelScope.launch {
                repo.addItemToPage(sourceItem.copy(gridRow = clampedRow, gridCol = clampedCol))
            }
            return true
        }

        // 2. Atomic swap if both are 1x1 items
        if (sourceItem.rowSpan == 1 && sourceItem.colSpan == 1) {
            val occupant = itemsOnPage.find {
                it.itemId != sourceItem.itemId &&
                    it.rowSpan == 1 &&
                    it.colSpan == 1 &&
                    it.gridRow == clampedRow &&
                    it.gridCol == clampedCol
            }
            if (occupant != null) {
                viewModelScope.launch {
                    repo.upsertItemsOnPage(
                        listOf(
                            sourceItem.copy(gridRow = clampedRow, gridCol = clampedCol),
                            occupant.copy(gridRow = sourceItem.gridRow, gridCol = sourceItem.gridCol)
                        )
                    )
                }
                return true
            }
        }
        return false
    }

    fun setHomeItemSwipeUpAction(item: HomeItemEntity, targetKey: String?) {
        viewModelScope.launch {
            repo.addItemToPage(item.copy(swipeUpTargetKey = targetKey))
        }
    }

    fun triggerHomeItemSwipeUp(item: HomeItemEntity): Boolean {
        val target = item.swipeUpTargetKey ?: return false
        if (target == "OPEN_FIRST_IN_FOLDER" && item.itemType == "FOLDER") {
            val firstApp = folderAppsMap.value[item.refId]?.firstOrNull() ?: return false
            launchApp(firstApp)
            return true
        }
        val app = allApps.value.find { it.componentKey == target } ?: return false
        launchApp(app)
        return true
    }

    fun removeItemFromHome(itemId: String) {
        viewModelScope.launch {
            repo.removeItemFromPage(itemId)
        }
    }

    fun toggleDockPin(app: AppEntry) {
        viewModelScope.launch {
            repo.toggleDockPinNormalized(app)
        }
    }

    fun moveDockApp(componentKey: String, delta: Int) {
        viewModelScope.launch {
            repo.moveDockApp(componentKey, delta)
        }
    }

    fun deletePinnedShortcut(app: AppEntry) {
        viewModelScope.launch {
            repo.deletePinnedShortcut(app)
        }
    }

    suspend fun generateBackupJson(): String {
        return BackupManager.exportToJson(
            apps = allApps.value + hiddenApps.value,
            folders = folders.value,
            pages = homePages.value,
            homeItems = allHomeItems.value,
            shelfItems = shelfItems.value,
            gridConfig = gridConfig.value,
            themePresetId = themePreset.value.id,
            folderMembers = folderMembers.value,
            themePreset = themePreset.value
        )
    }

    fun inspectBackupJson(json: String): BackupPreviewReport? {
        return try {
            val installedKeys = allApps.value.filter { it.webUrl.isNullOrBlank() }.map { it.componentKey }.toSet()
            BackupManager.inspectBackup(json, installedKeys)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun applyBackupJson(json: String) {
        val parsed = BackupManager.parseBackup(json)
        if (parsed.themePresetId != null) {
            settings.updateThemePreset(parsed.themePresetId)
        }
        if (parsed.settingsLayoutStyle != null) {
            settings.updateSettingsLayoutStyle(parsed.settingsLayoutStyle)
        }
        if (parsed.textureOverlay != null) {
            settings.updateTextureOverlay(parsed.textureOverlay)
        }
        if (
            parsed.customBgHex != null ||
            parsed.customSurfaceHex != null ||
            parsed.customAccentHex != null ||
            parsed.customTextPrimaryHex != null ||
            parsed.customTextMutedHex != null
        ) {
            settings.setCustomPaletteOverrides(
                bgHex = parsed.customBgHex,
                surfaceHex = parsed.customSurfaceHex,
                accentHex = parsed.customAccentHex,
                textPrimaryHex = parsed.customTextPrimaryHex,
                textMutedHex = parsed.customTextMutedHex
            )
        }
        if (parsed.gridConfig != null) {
            val currentLocalKey = gridConfig.value.openRouterApiKey
            val mergedGrid = if (parsed.gridConfig.openRouterApiKey.isBlank() && currentLocalKey.isNotBlank()) {
                parsed.gridConfig.copy(openRouterApiKey = currentLocalKey)
            } else {
                parsed.gridConfig
            }
            settings.updateGridConfig(mergedGrid)
        }
        repo.restoreFromBackup(parsed)
    }

    private val _homePressEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val homePressEvents: SharedFlow<Unit> = _homePressEvents.asSharedFlow()

    fun onHomeButtonPressed() {
        _homePressEvents.tryEmit(Unit)
    }

    fun selectFocusDuration(minutes: Int) {
        val secs = (minutes.coerceIn(1, 180)) * 60
        focusTimerJob?.cancel()
        focusTimerJob = null
        val prevCompleted = _focusTimer.value.completedSessions
        _focusTimer.value = FocusTimerState(
            durationSeconds = secs,
            remainingSeconds = secs,
            isRunning = false,
            completedSessions = prevCompleted
        )
    }

    fun toggleFocusTimer() {
        val current = _focusTimer.value
        if (current.isRunning) {
            focusTimerJob?.cancel()
            focusTimerJob = null
            _focusTimer.value = current.copy(isRunning = false)
            return
        }
        val startRemaining = if (current.remainingSeconds <= 0) current.durationSeconds else current.remainingSeconds
        _focusTimer.value = current.copy(remainingSeconds = startRemaining, isRunning = true)
        focusTimerJob?.cancel()
        focusTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val snap = _focusTimer.value
                if (!snap.isRunning) break
                val nextRem = (snap.remainingSeconds - 1).coerceAtLeast(0)
                if (nextRem == 0) {
                    _focusTimer.value = snap.copy(
                        remainingSeconds = 0,
                        isRunning = false,
                        completedSessions = snap.completedSessions + 1
                    )
                    break
                } else {
                    _focusTimer.value = snap.copy(remainingSeconds = nextRem)
                }
            }
        }
    }

    fun resetFocusTimer() {
        focusTimerJob?.cancel()
        focusTimerJob = null
        val current = _focusTimer.value
        _focusTimer.value = current.copy(
            remainingSeconds = current.durationSeconds,
            isRunning = false
        )
    }

    fun refreshWorkspaceProfiles() {
        viewModelScope.launch {
            _workspaceProfiles.value = ProfileSnapshotsManager.listProfiles(getApplication())
        }
    }

    fun saveCurrentAsProfile(name: String) {
        viewModelScope.launch {
            val json = generateBackupJson()
            ProfileSnapshotsManager.saveProfile(
                context = getApplication(),
                name = name,
                backupJson = json,
                themeId = themePreset.value.id,
                folderCount = folders.value.size,
                pageCount = homePages.value.size.coerceAtLeast(1)
            )
            _workspaceProfiles.value = ProfileSnapshotsManager.listProfiles(getApplication())
        }
    }

    fun applyWorkspaceProfile(profileId: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val json = ProfileSnapshotsManager.loadProfileJson(getApplication(), profileId)
            if (json.isNullOrBlank()) {
                onDone(false)
                return@launch
            }
            applyBackupJson(json)
            onDone(true)
        }
    }

    fun deleteWorkspaceProfile(profileId: String) {
        viewModelScope.launch {
            ProfileSnapshotsManager.deleteProfile(getApplication(), profileId)
            _workspaceProfiles.value = ProfileSnapshotsManager.listProfiles(getApplication())
        }
    }

    fun explainAppWithAi(
        app: AppEntry,
        onResult: (Result<AiAppExplanation>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            val res = aiEngine.explainApp(
                app = app,
                openRouterKey = cfg.openRouterApiKey,
                preferredOpenRouterModel = cfg.openRouterModelId,
                mode = cfg.aiProviderMode
            )
            onResult(res)
        }
    }

    fun autoCategorizeAppsWithAi(
        apps: List<AppEntry>,
        onResult: (Result<List<AiCategoryProposal>>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            val folderNames = folders.value.map { it.name }
            val res = aiEngine.autoCategorizeApps(
                apps = apps,
                existingFolderNames = folderNames,
                openRouterKey = cfg.openRouterApiKey,
                preferredOpenRouterModel = cfg.openRouterModelId,
                mode = cfg.aiProviderMode
            )
            onResult(res)
        }
    }

    fun dreamThemeWithAi(
        prompt: String,
        onResult: (Result<AiDreamedTheme>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            val res = aiEngine.dreamTheme(
                prompt = prompt,
                openRouterKey = cfg.openRouterApiKey,
                preferredOpenRouterModel = cfg.openRouterModelId,
                mode = cfg.aiProviderMode
            )
            onResult(res)
        }
    }

    fun testAiPersonality(
        presetId: String,
        customInstructions: String,
        onResult: (Result<Pair<String, String>>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            val res = aiEngine.previewPersonality(
                presetId = presetId,
                customInstructions = customInstructions,
                openRouterKey = cfg.openRouterApiKey,
                preferredOpenRouterModel = cfg.openRouterModelId,
                mode = cfg.aiProviderMode
            )
            onResult(res)
        }
    }

    fun runAiCommandSearch(
        query: String,
        apps: List<AppEntry>,
        currentFolders: List<FolderEntity>,
        onResult: (Result<AiCommandResult>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            val res = aiEngine.interpretCommandQuery(
                query = query,
                allApps = apps,
                folders = currentFolders,
                openRouterKey = cfg.openRouterApiKey,
                preferredOpenRouterModel = cfg.openRouterModelId,
                mode = cfg.aiProviderMode
            )
            onResult(res)
        }
    }

    fun explainShelfWithAi(
        items: List<ShelfItemEntity>,
        onResult: (Result<AiShelfDigest>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            val folderNames = folders.value.map { it.name }
            val res = aiEngine.explainMyShelf(
                items = items,
                existingFolderNames = folderNames,
                openRouterKey = cfg.openRouterApiKey,
                preferredOpenRouterModel = cfg.openRouterModelId,
                mode = cfg.aiProviderMode
            )
            onResult(res)
        }
    }

    fun dreamPageMoodWithAi(
        pageLabel: String,
        placedAppLabels: List<String>,
        prompt: String,
        onResult: (Result<AiPageMoodPlan>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            val res = aiEngine.dreamPageMood(
                pageLabel = pageLabel,
                placedAppLabels = placedAppLabels,
                prompt = prompt,
                openRouterKey = cfg.openRouterApiKey,
                preferredOpenRouterModel = cfg.openRouterModelId,
                mode = cfg.aiProviderMode
            )
            onResult(res)
        }
    }

    fun analyzeDustyAppsWithAi(
        dustyApps: List<DustyAppItem>,
        onResult: (Result<AiDustRadarReport>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            val res = aiEngine.analyzeDustyApps(
                dustyApps = dustyApps,
                openRouterKey = cfg.openRouterApiKey,
                preferredOpenRouterModel = cfg.openRouterModelId,
                mode = cfg.aiProviderMode
            )
            onResult(res)
        }
    }

    fun markAppKeptFromDustRadar(app: AppEntry) {
        val updatedTags = DustCollectorHelper.appendKeptTag(app.customTags)
        updateAppMetadata(
            componentKey = app.componentKey,
            customLabel = app.customLabel,
            notes = app.notes,
            aliases = app.searchAliases,
            customIconUri = app.customIconUri,
            customPackIconSpec = app.customPackIconSpec,
            isFavorite = app.isFavorite,
            customTags = updatedTags,
            customBadgeColorHex = app.customBadgeColorHex,
            isLocked = app.isLocked,
            preferFreeform = app.preferFreeform
        )
    }

    fun archiveAppsFromDustRadar(componentKeys: List<String>) {
        if (componentKeys.isEmpty()) return
        val existingArchive = folders.value.firstOrNull { it.name.equals("Archive", ignoreCase = true) }
        if (existingArchive != null) {
            moveAppsToFolderAndEvict(componentKeys, existingArchive.folderId)
        } else {
            createFolderAndMove(componentKeys, "Archive")
        }
    }

    // --- Code Vault & Prompt Vault ---

    fun saveCodeSnippet(snippet: CodeSnippetEntity) {
        viewModelScope.launch {
            val dirty = snippet.copy(updatedAt = System.currentTimeMillis(), syncDirty = true)
            vaultDao.upsertSnippet(dirty)
            val cfg = codeRepoConfig.value
            if (cfg.isConnected && cfg.autoSync) {
                pushSingleSnippetInternal(cfg, dirty)
            }
        }
    }

    fun toggleSnippetFavorite(snippet: CodeSnippetEntity) {
        saveCodeSnippet(snippet.copy(isFavorite = !snippet.isFavorite))
    }

    fun deleteCodeSnippet(snippet: CodeSnippetEntity) {
        viewModelScope.launch {
            vaultDao.deleteSnippetById(snippet.id)
            val cfg = codeRepoConfig.value
            if (cfg.isConnected && cfg.autoSync && !snippet.githubPath.isNullOrBlank()) {
                gitHubVaultSync.deleteRemoteFile(
                    config = cfg,
                    path = snippet.githubPath,
                    sha = snippet.githubSha,
                    message = "Delete snippet: ${snippet.title}"
                )
            }
        }
    }

    fun savePromptEntry(prompt: PromptEntryEntity) {
        viewModelScope.launch {
            val dirty = prompt.copy(updatedAt = System.currentTimeMillis(), syncDirty = true)
            vaultDao.upsertPrompt(dirty)
            val cfg = promptRepoConfig.value
            if (cfg.isConnected && cfg.autoSync) {
                pushSinglePromptInternal(cfg, dirty)
            }
        }
    }

    fun togglePromptFavorite(prompt: PromptEntryEntity) {
        savePromptEntry(prompt.copy(isFavorite = !prompt.isFavorite))
    }

    fun deletePromptEntry(prompt: PromptEntryEntity) {
        viewModelScope.launch {
            vaultDao.deletePromptById(prompt.id)
            PromptImageStorage.deleteIfOwned(getApplication(), prompt.imageUri)
            val cfg = promptRepoConfig.value
            if (cfg.isConnected && cfg.autoSync && !prompt.githubPath.isNullOrBlank()) {
                gitHubVaultSync.deleteRemoteFile(
                    config = cfg,
                    path = prompt.githubPath,
                    sha = prompt.githubSha,
                    message = "Delete prompt: ${prompt.title}"
                )
            }
        }
    }

    fun updateCodeRepoConfig(config: VaultRepoConfig) {
        viewModelScope.launch {
            val previous = codeRepoConfig.value
            settings.updateCodeRepoConfig(config)
            if (previous.owner != config.owner || previous.repo != config.repo || previous.branch != config.branch) {
                vaultDao.markAllSnippetsDirty()
            }
        }
    }

    fun updatePromptRepoConfig(config: VaultRepoConfig) {
        viewModelScope.launch {
            val previous = promptRepoConfig.value
            settings.updatePromptRepoConfig(config)
            if (previous.owner != config.owner || previous.repo != config.repo || previous.branch != config.branch) {
                vaultDao.markAllPromptsDirty()
            }
        }
    }

    fun testGitHubRepo(config: VaultRepoConfig, onResult: (Result<GitHubRepoStatus>) -> Unit) {
        viewModelScope.launch {
            onResult(gitHubVaultSync.verifyRepository(config))
        }
    }

    fun createPrivateGitHubRepo(
        repoName: String,
        description: String,
        tokenOverride: String?,
        onResult: (Result<GitHubRepoStatus>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(gitHubVaultSync.createPrivateRepository(repoName, description, tokenOverride))
        }
    }

    private suspend fun pushSingleSnippetInternal(cfg: VaultRepoConfig, snippet: CodeSnippetEntity) {
        _isCodeSyncing.value = true
        try {
            val all = vaultDao.getAllSnippets()
            gitHubVaultSync.pushSnippet(cfg, snippet, all)
                .onSuccess { res ->
                    vaultDao.markSnippetSynced(snippet.id, res.sha, res.path, System.currentTimeMillis())
                    _codeSyncMessage.value = "Backed up \"${snippet.title}\" to ${cfg.slug}"
                }
                .onFailure { err ->
                    _codeSyncMessage.value = "Backup failed: ${err.message}"
                }
        } finally {
            _isCodeSyncing.value = false
        }
    }

    private suspend fun pushSinglePromptInternal(cfg: VaultRepoConfig, prompt: PromptEntryEntity) {
        _isPromptSyncing.value = true
        try {
            val all = vaultDao.getAllPrompts()
            gitHubVaultSync.pushPrompt(cfg, prompt, all)
                .onSuccess { res ->
                    vaultDao.markPromptSynced(prompt.id, res.sha, res.path, System.currentTimeMillis())
                    _promptSyncMessage.value = "Backed up \"${prompt.title}\" to ${cfg.slug}"
                }
                .onFailure { err ->
                    _promptSyncMessage.value = "Backup failed: ${err.message}"
                }
        } finally {
            _isPromptSyncing.value = false
        }
    }

    fun syncAllCodeSnippets(forceAll: Boolean = false) {
        val cfg = codeRepoConfig.value
        if (!cfg.isConnected || _isCodeSyncing.value) return
        viewModelScope.launch {
            _isCodeSyncing.value = true
            _codeSyncMessage.value = "Syncing code vault..."
            try {
                val all = vaultDao.getAllSnippets()
                val targets = if (forceAll) all else all.filter { it.syncDirty }
                if (targets.isEmpty()) {
                    _codeSyncMessage.value = "All ${all.size} snippet(s) already backed up."
                    return@launch
                }
                var ok = 0
                var fail = 0
                targets.forEachIndexed { idx, s ->
                    val includeIndex = idx == targets.lastIndex
                    val res = gitHubVaultSync.pushSnippet(cfg, s, if (includeIndex) vaultDao.getAllSnippets() else null)
                    res.onSuccess { pushed ->
                        vaultDao.markSnippetSynced(s.id, pushed.sha, pushed.path, System.currentTimeMillis())
                        ok++
                    }.onFailure {
                        fail++
                    }
                }
                _codeSyncMessage.value = if (fail == 0) {
                    "Synced $ok snippet(s) to ${cfg.slug}"
                } else {
                    "Synced $ok, $fail failed (check token/repo)."
                }
            } finally {
                _isCodeSyncing.value = false
            }
        }
    }

    fun pullCodeSnippets() {
        val cfg = codeRepoConfig.value
        if (!cfg.isConnected || _isCodeSyncing.value) return
        viewModelScope.launch {
            _isCodeSyncing.value = true
            _codeSyncMessage.value = "Pulling snippets from GitHub..."
            try {
                gitHubVaultSync.pullSnippets(cfg)
                    .onSuccess { pulled ->
                        if (pulled.isNotEmpty()) {
                            vaultDao.upsertSnippets(pulled)
                        }
                        _codeSyncMessage.value = "Restored ${pulled.size} snippet(s) from ${cfg.slug}"
                    }
                    .onFailure { err ->
                        _codeSyncMessage.value = "Pull failed: ${err.message}"
                    }
            } finally {
                _isCodeSyncing.value = false
            }
        }
    }

    fun syncAllPrompts(forceAll: Boolean = false) {
        val cfg = promptRepoConfig.value
        if (!cfg.isConnected || _isPromptSyncing.value) return
        viewModelScope.launch {
            _isPromptSyncing.value = true
            _promptSyncMessage.value = "Syncing prompt vault..."
            try {
                val all = vaultDao.getAllPrompts()
                val targets = if (forceAll) all else all.filter { it.syncDirty }
                if (targets.isEmpty()) {
                    _promptSyncMessage.value = "All ${all.size} prompt(s) already backed up."
                    return@launch
                }
                var ok = 0
                var fail = 0
                targets.forEachIndexed { idx, p ->
                    val includeIndex = idx == targets.lastIndex
                    val res = gitHubVaultSync.pushPrompt(cfg, p, if (includeIndex) vaultDao.getAllPrompts() else null)
                    res.onSuccess { pushed ->
                        vaultDao.markPromptSynced(p.id, pushed.sha, pushed.path, System.currentTimeMillis())
                        ok++
                    }.onFailure {
                        fail++
                    }
                }
                _promptSyncMessage.value = if (fail == 0) {
                    "Synced $ok prompt(s) to ${cfg.slug}"
                } else {
                    "Synced $ok, $fail failed (check token/repo)."
                }
            } finally {
                _isPromptSyncing.value = false
            }
        }
    }

    fun pullPrompts() {
        val cfg = promptRepoConfig.value
        if (!cfg.isConnected || _isPromptSyncing.value) return
        viewModelScope.launch {
            _isPromptSyncing.value = true
            _promptSyncMessage.value = "Pulling prompts from GitHub..."
            try {
                gitHubVaultSync.pullPrompts(cfg)
                    .onSuccess { pulled ->
                        if (pulled.isNotEmpty()) {
                            vaultDao.upsertPrompts(pulled)
                        }
                        _promptSyncMessage.value = "Restored ${pulled.size} prompt(s) from ${cfg.slug}"
                    }
                    .onFailure { err ->
                        _promptSyncMessage.value = "Pull failed: ${err.message}"
                    }
            } finally {
                _isPromptSyncing.value = false
            }
        }
    }

    fun suggestCodeMetadataWithAi(
        code: String,
        language: String,
        onResult: (Result<AiCodeMetadata>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            onResult(
                aiEngine.suggestCodeMetadata(
                    code = code,
                    currentLanguage = language,
                    openRouterKey = cfg.openRouterApiKey,
                    preferredOpenRouterModel = cfg.openRouterModelId,
                    mode = cfg.aiProviderMode
                )
            )
        }
    }

    fun cleanAndFormatCodeWithAi(
        code: String,
        language: String,
        onResult: (Result<AiCodeFormatResult>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            onResult(
                aiEngine.cleanAndFormatCodeWithDetection(
                    code = code,
                    currentLanguage = language,
                    openRouterKey = cfg.openRouterApiKey,
                    preferredOpenRouterModel = cfg.openRouterModelId,
                    mode = cfg.aiProviderMode
                )
            )
        }
    }

    fun transformCodeWithAi(
        code: String,
        language: String,
        instruction: String,
        onResult: (Result<AiTextResult>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            onResult(
                aiEngine.transformCodeSnippet(
                    code = code,
                    language = language,
                    instruction = instruction,
                    openRouterKey = cfg.openRouterApiKey,
                    preferredOpenRouterModel = cfg.openRouterModelId,
                    mode = cfg.aiProviderMode
                )
            )
        }
    }

    fun suggestPromptIdentityWithAi(
        body: String,
        bodyFormat: String,
        onResult: (Result<AiPromptIdentity>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            onResult(
                aiEngine.suggestPromptIdentity(
                    body = body,
                    bodyFormat = bodyFormat,
                    openRouterKey = cfg.openRouterApiKey,
                    preferredOpenRouterModel = cfg.openRouterModelId,
                    mode = cfg.aiProviderMode
                )
            )
        }
    }

    fun optimizePromptWithAi(
        body: String,
        bodyFormat: String,
        promptType: String,
        onResult: (Result<AiTextResult>) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = gridConfig.value
            onResult(
                aiEngine.optimizePromptBody(
                    body = body,
                    bodyFormat = bodyFormat,
                    promptType = promptType,
                    openRouterKey = cfg.openRouterApiKey,
                    preferredOpenRouterModel = cfg.openRouterModelId,
                    mode = cfg.aiProviderMode
                )
            )
        }
    }

    fun saveMcpServer(server: McpServerConfig) {
        viewModelScope.launch {
            val current = mcpServers.value
            val idx = current.indexOfFirst { it.id == server.id }
            val updated = if (idx >= 0) {
                current.toMutableList().apply { set(idx, server) }
            } else {
                current + server
            }
            settings.updateMcpServers(updated)
        }
    }

    fun deleteMcpServer(serverId: String) {
        viewModelScope.launch {
            settings.updateMcpServers(mcpServers.value.filterNot { it.id == serverId })
        }
    }

    fun importMcpServers(imported: List<McpServerConfig>) {
        viewModelScope.launch {
            val byName = mcpServers.value.associateBy { it.name.lowercase() }.toMutableMap()
            imported.forEach { s -> byName[s.name.lowercase()] = s }
            settings.updateMcpServers(byName.values.toList())
        }
    }

    fun testMcpServer(
        server: McpServerConfig,
        onResult: (Result<McpServerTestResult>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(mcpClient.connectAndListTools(server))
        }
    }

    fun callMcpTool(
        server: McpServerConfig,
        toolName: String,
        argsJson: String,
        onResult: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(mcpClient.callTool(server, toolName, argsJson))
        }
    }
}
