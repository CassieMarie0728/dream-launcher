package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.HomePageEntity
import com.example.core.data.local.HomeItemEntity
import com.example.core.theme.GridConfig
import com.example.core.theme.ThemePreset
import com.example.core.theme.VoidBlackPreset
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as LauncherApp).container
    private val repo = container.appsSyncRepository
    private val db = container.database
    private val settings = container.settingsDataStore

    val themePreset: StateFlow<ThemePreset> = settings.themePresetFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VoidBlackPreset)

    val gridConfig: StateFlow<GridConfig> = settings.gridConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GridConfig())

    val unsortedApps: StateFlow<List<AppEntry>> = repo.unsortedApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allApps: StateFlow<List<AppEntry>> = repo.allApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dockApps: StateFlow<List<AppEntry>> = repo.dockApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderEntity>> = repo.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homePages: StateFlow<List<HomePageEntity>> = repo.homePages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHomeItems: StateFlow<List<HomeItemEntity>> = db.homeDao().observeAllHomeItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalAppsCount: StateFlow<Int> = db.appDao().observeTotalAppsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val unsortedAppsCount: StateFlow<Int> = db.appDao().observeUnsortedAppsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val folderAppsMap: StateFlow<Map<String, List<AppEntry>>> = allApps.combine(folders) { apps, _ ->
        apps.filter { it.folderId != null }.groupBy { it.folderId!! }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun moveAppsToFolderAndEvict(keys: List<String>, folderId: String) {
        viewModelScope.launch {
            repo.moveAppsToFolderAndEvict(keys, folderId)
        }
    }

    fun evictAppsBackToUnsorted(keys: List<String>) {
        viewModelScope.launch {
            repo.evictAppsBackToUnsorted(keys)
        }
    }

    fun createFolderAndMove(keys: List<String>, folderName: String) {
        viewModelScope.launch {
            val folderId = repo.createFolder(folderName)
            if (keys.isNotEmpty()) {
                repo.moveAppsToFolderAndEvict(keys, folderId)
            }
        }
    }

    fun updateFolder(folder: FolderEntity) {
        viewModelScope.launch {
            repo.updateFolder(folder)
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            repo.deleteFolder(folderId)
        }
    }

    fun addHomePage(label: String? = null) {
        viewModelScope.launch {
            repo.addPage(label)
        }
    }

    fun deleteHomePage(pageId: String) {
        viewModelScope.launch {
            repo.deletePage(pageId)
        }
    }

    fun updateTheme(presetId: String) {
        viewModelScope.launch {
            settings.updateThemePreset(presetId)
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

    fun cycleClockStyle() {
        viewModelScope.launch {
            val current = gridConfig.value.clockWidgetStyle
            val next = when (current) {
                "DIGITAL_TACTICAL" -> "TYPEWRITER"
                "TYPEWRITER" -> "CYBER_NIXIE"
                "CYBER_NIXIE" -> "DIGITAL_TACTICAL"
                else -> "DIGITAL_TACTICAL"
            }
            settings.updateClockStyle(next)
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

    fun launchApp(app: AppEntry) {
        viewModelScope.launch {
            repo.launchApp(app)
        }
    }

    fun openAppDetails(app: AppEntry) {
        viewModelScope.launch {
            repo.openAppDetails(app)
        }
    }

    fun addItemToHomePage(pageId: String, app: AppEntry, row: Int, col: Int) {
        viewModelScope.launch {
            val item = HomeItemEntity(
                itemId = UUID.randomUUID().toString(),
                pageId = pageId,
                itemType = "APP",
                refId = app.componentKey,
                gridRow = row,
                gridCol = col
            )
            repo.addItemToPage(item)
        }
    }

    fun addFolderToHomePage(pageId: String, folderId: String, row: Int, col: Int) {
        viewModelScope.launch {
            val item = HomeItemEntity(
                itemId = UUID.randomUUID().toString(),
                pageId = pageId,
                itemType = "FOLDER",
                refId = folderId,
                gridRow = row,
                gridCol = col
            )
            repo.addItemToPage(item)
        }
    }

    fun removeItemFromHome(itemId: String) {
        viewModelScope.launch {
            repo.removeItemFromPage(itemId)
        }
    }

    fun toggleDockPin(app: AppEntry) {
        viewModelScope.launch {
            val isPinned = !app.pinnedToDock
            val newOrder = if (isPinned) dockApps.value.size else -1
            db.appDao().updateDockStatus(app.componentKey, isPinned, newOrder)
        }
    }
}
