package com.example.core.data.repository

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.widget.Toast
import com.example.core.data.local.AppDao
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderDao
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.FolderMemberDao
import com.example.core.data.local.FolderMemberEntity
import com.example.core.data.local.CODE_VAULT_PAGE_ID
import com.example.core.data.local.HomeDao
import com.example.core.data.local.HomeItemEntity
import com.example.core.data.local.HomePageEntity
import com.example.core.data.local.PROMPT_VAULT_PAGE_ID
import com.example.core.data.local.ShelfDao
import com.example.core.data.local.ShelfItemEntity
import com.example.core.window.WindowLaunchHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.UUID

sealed class UndoAction(val summary: String) {
    data class AppsMoved(
        val previousStates: List<Pair<String, String?>>, // componentKey to previous folderId
        val description: String
    ) : UndoAction(description)

    data class FolderDeleted(
        val folder: FolderEntity,
        val previousAppKeys: List<String>,
        val previousHomeItems: List<HomeItemEntity>
    ) : UndoAction("Deleted folder \"${folder.name}\"")
}

class AppsSyncRepository(
    private val context: Context,
    private val appDao: AppDao,
    private val folderDao: FolderDao,
    private val folderMemberDao: FolderMemberDao,
    private val homeDao: HomeDao,
    private val shelfDao: ShelfDao
) {
    val unsortedApps: Flow<List<AppEntry>> = appDao.observeUnsortedApps()
    val allApps: Flow<List<AppEntry>> = appDao.observeAllApps()
    val hiddenApps: Flow<List<AppEntry>> = appDao.observeHiddenApps()
    val dockApps: Flow<List<AppEntry>> = appDao.observeDockApps()
    val folders: Flow<List<FolderEntity>> = folderDao.observeAllFolders()
    val folderMembers: Flow<List<FolderMemberEntity>> = folderMemberDao.observeAllMembers()
    val homePages: Flow<List<HomePageEntity>> = homeDao.observeAllPages()
    val shelfItems: Flow<List<ShelfItemEntity>> = shelfDao.observeActiveShelfItems()
    val archivedShelfItems: Flow<List<ShelfItemEntity>> = shelfDao.observeArchivedShelfItems()

    fun appsInFolder(folderId: String): Flow<List<AppEntry>> = appDao.observeAppsInFolder(folderId)

    suspend fun syncInstalledApps(forceDemoIfEmpty: Boolean = true) = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager

        val scannedApps = mutableListOf<AppEntry>()
        val existingAppsMap = appDao.getAllIncludingHidden().associateBy { it.componentKey }

        try {
            if (launcherApps != null && userManager != null) {
                val profiles = userManager.userProfiles
                for (profile in profiles) {
                    val userSerial = userManager.getSerialNumberForUser(profile)
                    val activityList: List<LauncherActivityInfo> = launcherApps.getActivityList(null, profile)
                    for (info in activityList) {
                        val pkg = info.applicationInfo.packageName
                        val act = info.name
                        val label = info.label?.toString() ?: pkg
                        val key = "$pkg/$act/$userSerial"

                        val existing = existingAppsMap[key]
                        scannedApps.add(
                            AppEntry(
                                componentKey = key,
                                packageName = pkg,
                                activityName = act,
                                userSerial = userSerial,
                                label = label,
                                labelLower = label.lowercase(),
                                isPwaOrShortcut = false,
                                webUrl = existing?.webUrl,
                                customLabel = existing?.customLabel,
                                customIconUri = existing?.customIconUri,
                                notes = existing?.notes,
                                searchAliases = existing?.searchAliases,
                                folderId = existing?.folderId,
                                isEvictedFromMainDrawer = existing?.isEvictedFromMainDrawer ?: false,
                                isHidden = existing?.isHidden ?: false,
                                lastInstalledAt = resolveFirstInstallTime(pm, pkg, existing?.lastInstalledAt),
                                usageCount = existing?.usageCount ?: 0,
                                lastLaunchedAt = existing?.lastLaunchedAt ?: 0L,
                                pinnedToDock = existing?.pinnedToDock ?: false,
                                dockOrder = existing?.dockOrder ?: -1,
                                customPackIconSpec = existing?.customPackIconSpec,
                                isFavorite = existing?.isFavorite ?: false,
                                customTags = existing?.customTags,
                                customBadgeColorHex = existing?.customBadgeColorHex,
                                isLocked = existing?.isLocked ?: false,
                                preferFreeform = existing?.preferFreeform ?: false,
                                customIconShape = existing?.customIconShape
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }

        if (scannedApps.isEmpty()) {
            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val activities = pm.queryIntentActivities(mainIntent, 0)
            for (resolveInfo in activities) {
                val pkg = resolveInfo.activityInfo.packageName
                val act = resolveInfo.activityInfo.name
                val label = resolveInfo.loadLabel(pm).toString()
                val key = "$pkg/$act/0"
                val existing = existingAppsMap[key]
                scannedApps.add(
                    AppEntry(
                        componentKey = key,
                        packageName = pkg,
                        activityName = act,
                        userSerial = 0L,
                        label = label,
                        labelLower = label.lowercase(),
                        isPwaOrShortcut = false,
                        webUrl = existing?.webUrl,
                        customLabel = existing?.customLabel,
                        customIconUri = existing?.customIconUri,
                        notes = existing?.notes,
                        searchAliases = existing?.searchAliases,
                        folderId = existing?.folderId,
                        isEvictedFromMainDrawer = existing?.isEvictedFromMainDrawer ?: false,
                        isHidden = existing?.isHidden ?: false,
                        lastInstalledAt = resolveFirstInstallTime(pm, pkg, existing?.lastInstalledAt),
                        usageCount = existing?.usageCount ?: 0,
                        lastLaunchedAt = existing?.lastLaunchedAt ?: 0L,
                        pinnedToDock = existing?.pinnedToDock ?: false,
                        dockOrder = existing?.dockOrder ?: -1,
                        customPackIconSpec = existing?.customPackIconSpec,
                        isFavorite = existing?.isFavorite ?: false,
                        customTags = existing?.customTags,
                        customBadgeColorHex = existing?.customBadgeColorHex,
                        isLocked = existing?.isLocked ?: false,
                        preferFreeform = existing?.preferFreeform ?: false,
                        customIconShape = existing?.customIconShape
                    )
                )
            }
        }

        val usedDemoFallback = scannedApps.size < 10 && forceDemoIfEmpty
        if (usedDemoFallback) {
            val demoList = generateRealisticApps(existingAppsMap)
            scannedApps.addAll(demoList)
        }

        if (scannedApps.isNotEmpty()) {
            appDao.upsertAll(scannedApps)
        }

        // Prune uninstalled real packages that disappeared while launcher was closed
        if (!usedDemoFallback && scannedApps.isNotEmpty()) {
            val scannedKeys = scannedApps.map { it.componentKey }.toSet()
            val staleRealApps = existingAppsMap.values.filter { existing ->
                !existing.isPwaOrShortcut &&
                    existing.webUrl.isNullOrBlank() &&
                    !existing.packageName.startsWith("sim.") &&
                    !existing.packageName.startsWith("demo.") &&
                    !scannedKeys.contains(existing.componentKey)
            }
            for (stale in staleRealApps) {
                appDao.deleteByKey(stale.componentKey)
                homeDao.deleteItemsByRef(stale.componentKey)
            }
        }

        ensureStarterPagesAndDock(scannedApps)
    }

    suspend fun syncSinglePackage(packageName: String, userHandle: UserHandle) = withContext(Dispatchers.IO) {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return@withContext
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val userSerial = userManager?.getSerialNumberForUser(userHandle) ?: 0L

        val existingMap = appDao.getAllIncludingHidden().associateBy { it.componentKey }
        val activityList = try {
            launcherApps.getActivityList(packageName, userHandle)
        } catch (_: Exception) {
            emptyList()
        }

        val updatedEntries = activityList.map { info ->
            val pkg = info.applicationInfo.packageName
            val act = info.name
            val label = info.label?.toString() ?: pkg
            val key = "$pkg/$act/$userSerial"
            val existing = existingMap[key]
            AppEntry(
                componentKey = key,
                packageName = pkg,
                activityName = act,
                userSerial = userSerial,
                label = label,
                labelLower = label.lowercase(),
                isPwaOrShortcut = false,
                webUrl = existing?.webUrl,
                customLabel = existing?.customLabel,
                customIconUri = existing?.customIconUri,
                notes = existing?.notes,
                searchAliases = existing?.searchAliases,
                folderId = existing?.folderId,
                isEvictedFromMainDrawer = existing?.isEvictedFromMainDrawer ?: false,
                isHidden = existing?.isHidden ?: false,
                lastInstalledAt = resolveFirstInstallTime(context.packageManager, pkg, existing?.lastInstalledAt),
                usageCount = existing?.usageCount ?: 0,
                lastLaunchedAt = existing?.lastLaunchedAt ?: 0L,
                pinnedToDock = existing?.pinnedToDock ?: false,
                dockOrder = existing?.dockOrder ?: -1,
                customPackIconSpec = existing?.customPackIconSpec,
                isFavorite = existing?.isFavorite ?: false,
                customTags = existing?.customTags,
                customBadgeColorHex = existing?.customBadgeColorHex,
                isLocked = existing?.isLocked ?: false,
                preferFreeform = existing?.preferFreeform ?: false,
                customIconShape = existing?.customIconShape
            )
        }

        // Remove any old activity entries for this package that are no longer exported
        val existingPkgEntries = appDao.getPackageEntries(packageName, userSerial)
        val newKeys = updatedEntries.map { it.componentKey }.toSet()
        for (old in existingPkgEntries) {
            if (!newKeys.contains(old.componentKey)) {
                appDao.deleteByKey(old.componentKey)
                homeDao.deleteItemsByRef(old.componentKey)
            }
        }

        if (updatedEntries.isNotEmpty()) {
            appDao.upsertAll(updatedEntries)
        }
    }

    suspend fun removeUninstalledPackage(packageName: String, userHandle: UserHandle) = withContext(Dispatchers.IO) {
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val userSerial = userManager?.getSerialNumberForUser(userHandle) ?: 0L
        val existing = appDao.getPackageEntries(packageName, userSerial)
        for (entry in existing) {
            homeDao.deleteItemsByRef(entry.componentKey)
            folderMemberDao.deleteAllForApp(entry.componentKey)
        }
        appDao.deletePackageForUser(packageName, userSerial)
    }

    suspend fun hideAppsToVault(keys: List<String>) = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext
        appDao.setAppsHidden(keys, true)
    }

    suspend fun unhideAppsFromVault(keys: List<String>) = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext
        appDao.setAppsHidden(keys, false)
    }

    private suspend fun ensureStarterPagesAndDock(availableApps: List<AppEntry>) {
        val existingPages = homeDao.observeAllPages().first()
        if (existingPages.isEmpty()) {
            val page0Id = UUID.randomUUID().toString()
            val page0 = HomePageEntity(
                pageId = page0Id,
                pageOrder = 0,
                isDefaultLanding = true,
                label = "Home"
            )
            val page1Id = UUID.randomUUID().toString()
            val page1 = HomePageEntity(
                pageId = page1Id,
                pageOrder = 1,
                isDefaultLanding = false,
                label = "Tools"
            )
            homeDao.upsertPages(listOf(page0, page1))

            val existingFolders = folderDao.observeAllFolders().first()
            if (existingFolders.isEmpty()) {
                val folder1 = FolderEntity(
                    folderId = UUID.randomUUID().toString(),
                    name = "Core Systems",
                    sortOrder = 0,
                    shapeStyle = "CUT_CORNER",
                    badgeStyle = "DOT",
                    accentColorHex = "#981518",
                    backgroundColorHex = "#0B0F0F",
                    innerColumns = 4
                )
                val folder2 = FolderEntity(
                    folderId = UUID.randomUUID().toString(),
                    name = "Tactical Comms",
                    sortOrder = 1,
                    shapeStyle = "SQUIRCLE",
                    badgeStyle = "COUNT",
                    accentColorHex = "#4E4B51",
                    backgroundColorHex = "#141517",
                    innerColumns = 4
                )
                folderDao.upsertAll(listOf(folder1, folder2))

                val clockItem = HomeItemEntity(
                    itemId = UUID.randomUUID().toString(),
                    pageId = page0Id,
                    itemType = "CLOCK",
                    refId = "built_in_clock",
                    gridRow = 0,
                    gridCol = 0,
                    rowSpan = 2,
                    colSpan = 5
                )

                val folderItem = HomeItemEntity(
                    itemId = UUID.randomUUID().toString(),
                    pageId = page0Id,
                    itemType = "FOLDER",
                    refId = folder1.folderId,
                    gridRow = 2,
                    gridCol = 0,
                    rowSpan = 1,
                    colSpan = 1
                )

                val itemsToAdd = mutableListOf(clockItem, folderItem)
                val topApps = availableApps.take(4)
                topApps.forEachIndexed { index, app ->
                    itemsToAdd.add(
                        HomeItemEntity(
                            itemId = UUID.randomUUID().toString(),
                            pageId = page0Id,
                            itemType = "APP",
                            refId = app.componentKey,
                            gridRow = 2,
                            gridCol = index + 1,
                            rowSpan = 1,
                            colSpan = 1
                        )
                    )
                }

                homeDao.upsertItems(itemsToAdd)
            }
        }

        // Always guarantee both permanent Vault Home pages exist (even for upgrading users)
        val currentPages = homeDao.observeAllPages().first().sortedBy { it.pageOrder }
        val vaultPagesToAdd = mutableListOf<HomePageEntity>()
        var nextOrder = (currentPages.maxOfOrNull { it.pageOrder } ?: -1) + 1
        if (currentPages.none { it.pageId == CODE_VAULT_PAGE_ID }) {
            vaultPagesToAdd.add(
                HomePageEntity(
                    pageId = CODE_VAULT_PAGE_ID,
                    pageOrder = nextOrder++,
                    isDefaultLanding = false,
                    label = "Code"
                )
            )
        }
        if (currentPages.none { it.pageId == PROMPT_VAULT_PAGE_ID }) {
            vaultPagesToAdd.add(
                HomePageEntity(
                    pageId = PROMPT_VAULT_PAGE_ID,
                    pageOrder = nextOrder++,
                    isDefaultLanding = false,
                    label = "Prompts"
                )
            )
        }
        if (vaultPagesToAdd.isNotEmpty()) {
            homeDao.upsertPages(vaultPagesToAdd)
        }

        val dockApps = appDao.observeDockApps().first()
        if (dockApps.isEmpty() && availableApps.isNotEmpty()) {
            val dockCandidates = availableApps.filter { app ->
                val p = app.packageName.lowercase()
                p.contains("phone") || p.contains("dialer") || p.contains("contact") ||
                    p.contains("message") || p.contains("sms") || p.contains("chat") ||
                    p.contains("chrome") || p.contains("browser") || p.contains("camera")
            }.take(4).ifEmpty { availableApps.take(4) }

            dockCandidates.forEachIndexed { index, app ->
                appDao.updateDockStatus(app.componentKey, true, index)
            }
        }

        // Seed starter shelf item if completely empty
        if (shelfDao.observeAllShelfItems().first().isEmpty()) {
            shelfDao.upsert(
                ShelfItemEntity(
                    shelfId = UUID.randomUUID().toString(),
                    title = "Welcome to Chaos Command Shelf",
                    content = "Capture quick notes, unfinished rabbit holes, or share links here from Android's Share menu.",
                    isPinned = true
                )
            )
        }
    }

    suspend fun moveAppsToFolderAndEvictWithUndo(keys: List<String>, folderId: String): UndoAction? = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext null
        val prevApps = appDao.getByKeys(keys)
        val prevStates = prevApps.map { it.componentKey to it.folderId }
        val folderName = folderDao.getFolderById(folderId)?.name ?: "Folder"
        appDao.moveAppsToFolderAndEvict(keys, folderId)
        UndoAction.AppsMoved(
            previousStates = prevStates,
            description = "Filed ${keys.size} item${if (keys.size == 1) "" else "s"} into $folderName"
        )
    }

    suspend fun evictAppsBackToUnsortedWithUndo(keys: List<String>): UndoAction? = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext null
        val prevApps = appDao.getByKeys(keys)
        val prevStates = prevApps.map { it.componentKey to it.folderId }
        appDao.evictAppsBackToUnsorted(keys)
        UndoAction.AppsMoved(
            previousStates = prevStates,
            description = "Returned ${keys.size} item${if (keys.size == 1) "" else "s"} to Unsorted"
        )
    }

    suspend fun performUndo(action: UndoAction) = withContext(Dispatchers.IO) {
        when (action) {
            is UndoAction.AppsMoved -> {
                val toUnsorted = action.previousStates.filter { it.second == null }.map { it.first }
                if (toUnsorted.isNotEmpty()) {
                    appDao.evictAppsBackToUnsorted(toUnsorted)
                }
                val byFolder = action.previousStates.filter { it.second != null }.groupBy { it.second!! }
                byFolder.forEach { (folderId, list) ->
                    appDao.moveAppsToFolderAndEvict(list.map { it.first }, folderId)
                }
            }
            is UndoAction.FolderDeleted -> {
                folderDao.upsert(action.folder)
                if (action.previousAppKeys.isNotEmpty()) {
                    appDao.moveAppsToFolderAndEvict(action.previousAppKeys, action.folder.folderId)
                }
                if (action.previousHomeItems.isNotEmpty()) {
                    homeDao.upsertItems(action.previousHomeItems)
                }
            }
        }
    }

    suspend fun createFolder(
        name: String,
        shapeStyle: String = "CUT_CORNER",
        accentColorHex: String = "#981518",
        backgroundColorHex: String = "#0B0F0F",
        innerColumns: Int = 4,
        parentFolderId: String? = null
    ): String = withContext(Dispatchers.IO) {
        val folderId = UUID.randomUUID().toString()
        val folder = FolderEntity(
            folderId = folderId,
            name = name.ifBlank { "New Folder" },
            sortOrder = 0,
            shapeStyle = shapeStyle,
            badgeStyle = "DOT",
            accentColorHex = accentColorHex,
            backgroundColorHex = backgroundColorHex,
            innerColumns = innerColumns,
            parentFolderId = parentFolderId
        )
        folderDao.upsert(folder)
        folderId
    }

    suspend fun linkAppsToFolder(keys: List<String>, targetFolderId: String) = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext
        val apps = appDao.getByKeys(keys)
        val unfiledKeys = apps.filter { it.folderId == null }.map { it.componentKey }
        if (unfiledKeys.isNotEmpty()) {
            appDao.moveAppsToFolderAndEvict(unfiledKeys, targetFolderId)
        }
        val extraMembers = apps.filter { it.folderId != null && it.folderId != targetFolderId }
            .map { FolderMemberEntity(folderId = targetFolderId, componentKey = it.componentKey) }
        if (extraMembers.isNotEmpty()) {
            folderMemberDao.upsertAll(extraMembers)
        }
    }

    suspend fun removeAppFromFolder(componentKey: String, folderId: String) = withContext(Dispatchers.IO) {
        folderMemberDao.deleteFromFolder(folderId, listOf(componentKey))
        val app = appDao.getByKey(componentKey) ?: return@withContext
        if (app.folderId == folderId) {
            val remainingMemberships = folderMemberDao.getMembershipsForApp(componentKey)
                .filter { it.folderId != folderId }
            val nextPrimary = remainingMemberships.firstOrNull()?.folderId
            if (nextPrimary != null) {
                appDao.moveAppsToFolderAndEvict(listOf(componentKey), nextPrimary)
                folderMemberDao.deleteFromFolder(nextPrimary, listOf(componentKey))
            } else {
                appDao.evictAppsBackToUnsorted(listOf(componentKey))
            }
        }
    }

    suspend fun createIndependentFolderCopy(sourceFolderId: String): FolderEntity? = withContext(Dispatchers.IO) {
        val source = folderDao.getFolderById(sourceFolderId) ?: return@withContext null
        val newFolderId = UUID.randomUUID().toString()
        val copy = source.copy(
            folderId = newFolderId,
            name = "${source.name} Copy"
        )
        folderDao.upsert(copy)

        val primaryKeys = appDao.observeAppsInFolder(sourceFolderId).first().map { it.componentKey }
        val extraKeys = folderMemberDao.getMembersForFolder(sourceFolderId).map { it.componentKey }
        val allKeys = (primaryKeys + extraKeys).distinct()
        if (allKeys.isNotEmpty()) {
            folderMemberDao.upsertAll(
                allKeys.mapIndexed { idx, key ->
                    FolderMemberEntity(folderId = newFolderId, componentKey = key, sortOrder = idx)
                }
            )
        }
        copy
    }

    suspend fun updateFolder(folder: FolderEntity) = withContext(Dispatchers.IO) {
        folderDao.upsert(folder)
    }

    suspend fun deleteFolderWithUndo(folderId: String): UndoAction? = withContext(Dispatchers.IO) {
        val folder = folderDao.getFolderById(folderId) ?: return@withContext null
        val appsInFolder = appDao.observeAppsInFolder(folderId).first()
        val keys = appsInFolder.map { it.componentKey }
        val homeItems = homeDao.observeAllHomeItems().first().filter { it.refId == folderId }

        // Detach any nested child sub-folders up to the deleted folder's parent
        val allFolders = folderDao.observeAllFolders().first()
        val children = allFolders.filter { it.parentFolderId == folderId }
        if (children.isNotEmpty()) {
            folderDao.upsertAll(children.map { it.copy(parentFolderId = folder.parentFolderId) })
        }

        folderMemberDao.deleteAllForFolder(folderId)

        for (app in appsInFolder) {
            val otherFolder = folderMemberDao.getMembershipsForApp(app.componentKey).firstOrNull()?.folderId
            if (otherFolder != null) {
                appDao.moveAppsToFolderAndEvict(listOf(app.componentKey), otherFolder)
                folderMemberDao.deleteFromFolder(otherFolder, listOf(app.componentKey))
            } else {
                appDao.evictAppsBackToUnsorted(listOf(app.componentKey))
            }
        }
        homeDao.deleteItemsByRef(folderId)
        folderDao.deleteById(folderId)
        UndoAction.FolderDeleted(folder, keys, homeItems)
    }

    suspend fun createWebLink(
        title: String,
        rawUrl: String,
        folderId: String? = null,
        pageId: String? = null,
        gridRow: Int = 2,
        gridCol: Int = 0
    ): AppEntry = withContext(Dispatchers.IO) {
        val normalizedUrl = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl.trim()
        } else {
            "https://${rawUrl.trim()}"
        }
        val key = "web://${UUID.randomUUID()}"
        val entry = AppEntry(
            componentKey = key,
            packageName = "blackout.weblink",
            activityName = normalizedUrl,
            label = title.trim().ifBlank { normalizedUrl },
            labelLower = title.trim().ifBlank { normalizedUrl }.lowercase(),
            isPwaOrShortcut = true,
            webUrl = normalizedUrl,
            folderId = folderId,
            isEvictedFromMainDrawer = folderId != null,
            lastInstalledAt = System.currentTimeMillis()
        )
        appDao.upsert(entry)

        if (pageId != null) {
            homeDao.upsertItem(
                HomeItemEntity(
                    itemId = UUID.randomUUID().toString(),
                    pageId = pageId,
                    itemType = "SHORTCUT",
                    refId = key,
                    gridRow = gridRow,
                    gridCol = gridCol
                )
            )
        }
        entry
    }

    suspend fun updateAppMetadata(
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
    ) = withContext(Dispatchers.IO) {
        appDao.updateAppMetadata(
            key = componentKey,
            customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() },
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            aliases = aliases?.trim()?.takeIf { it.isNotEmpty() },
            customIconUri = customIconUri?.takeIf { it.isNotBlank() },
            customPackIconSpec = customPackIconSpec?.takeIf { it.isNotBlank() },
            isFavorite = isFavorite,
            customTags = customTags?.trim()?.takeIf { it.isNotEmpty() },
            customBadgeColorHex = customBadgeColorHex?.trim()?.takeIf { it.isNotEmpty() }
        )
        if (isLocked != null) {
            appDao.setAppLocked(componentKey, isLocked)
        }
        if (preferFreeform != null) {
            appDao.setAppPreferFreeform(componentKey, preferFreeform)
        }
    }

    suspend fun updateAppIconCustomization(
        componentKey: String,
        customLabel: String?,
        customIconUri: String?,
        customPackIconSpec: String?,
        customIconShape: String?
    ) = withContext(Dispatchers.IO) {
        appDao.updateAppIconCustomization(
            key = componentKey,
            customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() },
            customIconUri = customIconUri?.takeIf { it.isNotBlank() },
            customPackIconSpec = customPackIconSpec?.takeIf { it.isNotBlank() },
            customIconShape = customIconShape?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun setAppLocked(componentKey: String, locked: Boolean) = withContext(Dispatchers.IO) {
        appDao.setAppLocked(componentKey, locked)
    }

    suspend fun setAppPreferFreeform(componentKey: String, preferFreeform: Boolean) = withContext(Dispatchers.IO) {
        appDao.setAppPreferFreeform(componentKey, preferFreeform)
    }

    suspend fun setFolderLocked(folderId: String, locked: Boolean) = withContext(Dispatchers.IO) {
        folderDao.setFolderLocked(folderId, locked)
    }

    suspend fun setAppsFavorite(keys: List<String>, favorite: Boolean) = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext
        appDao.setAppsFavorite(keys, favorite)
    }

    suspend fun addShelfItem(title: String, content: String, url: String? = null, pinned: Boolean = false): ShelfItemEntity = withContext(Dispatchers.IO) {
        val item = ShelfItemEntity(
            shelfId = UUID.randomUUID().toString(),
            title = title.trim().ifBlank { if (!url.isNullOrBlank()) "Saved Link" else "Quick Note" },
            content = content.trim(),
            url = url?.trim()?.takeIf { it.isNotEmpty() },
            isPinned = pinned,
            createdAt = System.currentTimeMillis()
        )
        shelfDao.upsert(item)
        item
    }

    suspend fun updateShelfItem(item: ShelfItemEntity, title: String, content: String, url: String?): ShelfItemEntity = withContext(Dispatchers.IO) {
        val updated = item.copy(
            title = title.trim().ifBlank { if (!url.isNullOrBlank()) "Saved Link" else "Quick Note" },
            content = content.trim(),
            url = url?.trim()?.takeIf { it.isNotEmpty() }
        )
        shelfDao.upsert(updated)
        updated
    }

    suspend fun getShelfItemById(shelfId: String): ShelfItemEntity? = withContext(Dispatchers.IO) {
        shelfDao.getById(shelfId)
    }

    suspend fun getAllShelfItems(): List<ShelfItemEntity> = withContext(Dispatchers.IO) {
        shelfDao.getAllItems()
    }

    suspend fun upsertShelfItems(items: List<ShelfItemEntity>) = withContext(Dispatchers.IO) {
        shelfDao.upsertAll(items)
    }

    suspend fun toggleShelfPin(item: ShelfItemEntity) = withContext(Dispatchers.IO) {
        shelfDao.setPinned(item.shelfId, !item.isPinned)
    }

    suspend fun archiveShelfItem(shelfId: String) = withContext(Dispatchers.IO) {
        shelfDao.setArchived(shelfId, true)
    }

    suspend fun unarchiveShelfItem(shelfId: String) = withContext(Dispatchers.IO) {
        shelfDao.setArchived(shelfId, false)
    }

    suspend fun deleteShelfItem(shelfId: String) = withContext(Dispatchers.IO) {
        shelfDao.deleteById(shelfId)
    }

    suspend fun addPage(label: String? = null): String = withContext(Dispatchers.IO) {
        val pages = homeDao.observeAllPages().first()
        val nextOrder = if (pages.isEmpty()) 0 else pages.maxOf { it.pageOrder } + 1
        val newPageId = UUID.randomUUID().toString()
        val newPage = HomePageEntity(
            pageId = newPageId,
            pageOrder = nextOrder,
            isDefaultLanding = false,
            label = label ?: "Page ${nextOrder + 1}"
        )
        homeDao.upsertPage(newPage)
        newPageId
    }

    suspend fun renamePage(pageId: String, newLabel: String) = withContext(Dispatchers.IO) {
        val pages = homeDao.observeAllPages().first()
        val target = pages.find { it.pageId == pageId } ?: return@withContext
        val clean = newLabel.trim().take(24).ifBlank { "Page ${target.pageOrder + 1}" }
        homeDao.upsertPage(target.copy(label = clean))
    }

    suspend fun movePage(pageId: String, delta: Int) = withContext(Dispatchers.IO) {
        val pages = homeDao.observeAllPages().first().sortedBy { it.pageOrder }.toMutableList()
        val idx = pages.indexOfFirst { it.pageId == pageId }
        val targetIdx = idx + delta
        if (idx in pages.indices && targetIdx in pages.indices) {
            val item = pages.removeAt(idx)
            pages.add(targetIdx, item)
            val reordered = pages.mapIndexed { index, p -> p.copy(pageOrder = index) }
            homeDao.upsertPages(reordered)
        }
    }

    suspend fun setDefaultLandingPage(pageId: String) = withContext(Dispatchers.IO) {
        val pages = homeDao.observeAllPages().first()
        val updated = pages.map { it.copy(isDefaultLanding = it.pageId == pageId) }
        homeDao.upsertPages(updated)
    }

    suspend fun deletePage(pageId: String, moveItemsToPage0: Boolean = false) = withContext(Dispatchers.IO) {
        if (pageId == CODE_VAULT_PAGE_ID || pageId == PROMPT_VAULT_PAGE_ID) return@withContext
        if (moveItemsToPage0) {
            val pages = homeDao.observeAllPages().first().sortedBy { it.pageOrder }
            val fallbackPage = pages.firstOrNull { it.pageId != pageId }
            if (fallbackPage != null) {
                val items = homeDao.observeItemsForPage(pageId).first()
                val migrated = items.map { it.copy(pageId = fallbackPage.pageId) }
                if (migrated.isNotEmpty()) {
                    homeDao.upsertItems(migrated)
                }
            } else {
                homeDao.deleteItemsByPage(pageId)
            }
        } else {
            homeDao.deleteItemsByPage(pageId)
        }
        homeDao.deletePage(pageId)

        // Normalize pageOrder
        val remaining = homeDao.observeAllPages().first().sortedBy { it.pageOrder }
        homeDao.upsertPages(remaining.mapIndexed { index, p -> p.copy(pageOrder = index) })
    }

    suspend fun addItemToPage(item: HomeItemEntity) = withContext(Dispatchers.IO) {
        homeDao.upsertItem(item)
    }

    suspend fun upsertItemsOnPage(items: List<HomeItemEntity>) = withContext(Dispatchers.IO) {
        homeDao.upsertItems(items)
    }

    suspend fun removeItemFromPage(itemId: String) = withContext(Dispatchers.IO) {
        homeDao.deleteItem(itemId)
    }

    suspend fun restoreFromBackup(parsed: BackupManager.ParsedBackup) = withContext(Dispatchers.IO) {
        if (parsed.folders.isNotEmpty()) {
            folderDao.upsertAll(parsed.folders)
        }
        if (parsed.folderMembers.isNotEmpty()) {
            folderMemberDao.upsertAll(parsed.folderMembers)
        }

        // Restore app folder assignments, notes, aliases, custom labels, dock pins, and web links
        for (record in parsed.appRecords) {
            val existing = appDao.getByKey(record.componentKey)
            if (existing != null) {
                appDao.upsert(
                    existing.copy(
                        customLabel = record.customLabel,
                        customIconUri = record.customIconUri,
                        notes = record.notes,
                        searchAliases = record.searchAliases,
                        folderId = record.folderId,
                        isEvictedFromMainDrawer = record.isEvictedFromMainDrawer,
                        isHidden = record.isHidden,
                        pinnedToDock = record.pinnedToDock,
                        dockOrder = record.dockOrder,
                        customPackIconSpec = record.customPackIconSpec,
                        isFavorite = record.isFavorite,
                        customTags = record.customTags,
                        customBadgeColorHex = record.customBadgeColorHex,
                        isLocked = record.isLocked,
                        preferFreeform = record.preferFreeform,
                        lastLaunchedAt = maxOf(existing.lastLaunchedAt, record.lastLaunchedAt),
                        customIconShape = record.customIconShape
                    )
                )
            } else if (!record.webUrl.isNullOrBlank() || record.isPwaOrShortcut) {
                // Restore web links and pinned system shortcuts directly
                appDao.upsert(record)
            }
        }

        if (parsed.pages.isNotEmpty()) {
            homeDao.clearAndInsertPages(parsed.pages)
        }
        if (parsed.homeItems.isNotEmpty()) {
            homeDao.upsertItems(parsed.homeItems)
        }
        if (parsed.shelfItems.isNotEmpty()) {
            shelfDao.upsertAll(parsed.shelfItems)
        }
    }

    suspend fun toggleDockPinNormalized(app: AppEntry) = withContext(Dispatchers.IO) {
        val currentDock = appDao.observeDockApps().first().sortedBy { it.dockOrder }
        if (app.pinnedToDock) {
            appDao.updateDockStatus(app.componentKey, false, -1)
            val remaining = currentDock.filter { it.componentKey != app.componentKey }
            remaining.forEachIndexed { idx, entry ->
                if (entry.dockOrder != idx) {
                    appDao.updateDockStatus(entry.componentKey, true, idx)
                }
            }
        } else {
            val existingIdx = currentDock.indexOfFirst { it.componentKey == app.componentKey }
            if (existingIdx < 0) {
                appDao.updateDockStatus(app.componentKey, true, currentDock.size)
            }
        }
    }

    suspend fun moveDockApp(componentKey: String, delta: Int) = withContext(Dispatchers.IO) {
        val currentDock = appDao.observeDockApps().first().sortedBy { it.dockOrder }.toMutableList()
        val idx = currentDock.indexOfFirst { it.componentKey == componentKey }
        val targetIdx = idx + delta
        if (idx in currentDock.indices && targetIdx in currentDock.indices) {
            val moving = currentDock.removeAt(idx)
            currentDock.add(targetIdx, moving)
            currentDock.forEachIndexed { index, entry ->
                appDao.updateDockStatus(entry.componentKey, true, index)
            }
        }
    }

    suspend fun deletePinnedShortcut(app: AppEntry) = withContext(Dispatchers.IO) {
        if (!app.isPwaOrShortcut && app.webUrl.isNullOrBlank()) return@withContext
        homeDao.deleteItemsByRef(app.componentKey)
        folderMemberDao.deleteAllForApp(app.componentKey)
        appDao.deleteByKey(app.componentKey)
    }

    private fun resolveUserHandle(userSerial: Long): UserHandle {
        if (userSerial == 0L) return Process.myUserHandle()
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        return userManager?.getUserForSerialNumber(userSerial) ?: Process.myUserHandle()
    }

    private fun resolveFirstInstallTime(
        pm: PackageManager,
        packageName: String,
        existingInstalledAt: Long?
    ): Long {
        val realInstallTime = runCatching {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0).firstInstallTime
        }.getOrNull()?.takeIf { it > 0L }

        return when {
            existingInstalledAt != null && existingInstalledAt > 0L && realInstallTime != null ->
                minOf(existingInstalledAt, realInstallTime)
            realInstallTime != null -> realInstallTime
            existingInstalledAt != null && existingInstalledAt > 0L -> existingInstalledAt
            else -> System.currentTimeMillis()
        }
    }

    suspend fun launchApp(app: AppEntry, forceFreeform: Boolean = false): Boolean {
        return try {
            appDao.incrementUsage(app.componentKey, System.currentTimeMillis())
            val useFreeform = forceFreeform || app.preferFreeform
            val freeformBundle = if (useFreeform) {
                WindowLaunchHelper.buildFreeformActivityOptionsBundle(context)
            } else {
                null
            }

            // Handle named web links directly
            if (!app.webUrl.isNullOrBlank()) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(app.webUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (useFreeform) {
                        addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                    }
                }
                if (freeformBundle != null) {
                    runCatching { context.startActivity(intent, freeformBundle) }
                        .onFailure { context.startActivity(intent) }
                } else {
                    context.startActivity(intent)
                }
                return true
            }

            // Handle pinned shortcuts via LauncherApps when possible
            val targetUser = resolveUserHandle(app.userSerial)
            if (app.isPwaOrShortcut && !app.shortcutId.isNullOrBlank()) {
                val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                if (launcherApps != null) {
                    launcherApps.startShortcut(app.packageName, app.shortcutId, null, freeformBundle, targetUser)
                    return true
                }
            }

            val parts = app.componentKey.split("/")
            if (parts.size >= 2) {
                val pkg = parts[0]
                val act = parts[1]
                val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                if (launcherApps != null) {
                    val component = ComponentName(pkg, act)
                    if (freeformBundle != null) {
                        val launchedFreeform = runCatching {
                            launcherApps.startMainActivity(component, targetUser, null, freeformBundle)
                        }.isSuccess
                        if (launchedFreeform) return true
                    }
                    launcherApps.startMainActivity(component, targetUser, null, null)
                    return true
                }

                val intent = Intent().apply {
                    setComponent(ComponentName(pkg, act))
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                    if (useFreeform) {
                        addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                    }
                }
                if (freeformBundle != null) {
                    runCatching { context.startActivity(intent, freeformBundle) }
                        .onFailure { context.startActivity(intent) }
                } else {
                    context.startActivity(intent)
                }
                true
            } else {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (useFreeform) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                    }
                    if (freeformBundle != null) {
                        runCatching { context.startActivity(launchIntent, freeformBundle) }
                            .onFailure { context.startActivity(launchIntent) }
                    } else {
                        context.startActivity(launchIntent)
                    }
                    true
                } else {
                    Toast.makeText(context, "Opening ${app.label}...", Toast.LENGTH_SHORT).show()
                    false
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot launch ${app.customLabel ?: app.label}", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun openUrl(url: String) {
        try {
            val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Cannot open URL", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun openAppDetails(app: AppEntry) {
        try {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${app.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Cannot open app settings", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun seedStressTestApps(count: Int = 120) = withContext(Dispatchers.IO) {
        val existing = appDao.observeAllApps().first().associateBy { it.componentKey }
        val generated = generateRealisticApps(existing, count)
        appDao.upsertAll(generated)
    }

    suspend fun clearStressTestApps() = withContext(Dispatchers.IO) {
        val apps = appDao.observeAllApps().first()
        val dummyKeys = apps.filter { it.packageName.startsWith("sim.") || it.packageName.startsWith("demo.") }.map { it.componentKey }
        for (key in dummyKeys) {
            appDao.deleteByKey(key)
        }
    }

    private fun generateRealisticApps(
        existingMap: Map<String, AppEntry>,
        count: Int = 60
    ): List<AppEntry> {
        val sampleNames = listOf(
            "Terminal Pro" to "sim.term.pro",
            "Obsidian Vault" to "sim.md.obsidian",
            "Signal Crypto" to "sim.signal.org",
            "Proton Mail" to "sim.ch.proton.mail",
            "Brave Browser" to "sim.brave.browser",
            "GitHub Mobile" to "sim.com.github.mobile",
            "Spotify Audio" to "sim.com.spotify.music",
            "Discord Chaos" to "sim.com.discord",
            "Telegram Alpha" to "sim.org.telegram.messenger",
            "Termux Shell" to "sim.com.termux",
            "F-Droid Store" to "sim.org.fdroid.fdroid",
            "Nova Settings" to "sim.com.teslacoilsw.launcher",
            "Bitwarden Vault" to "sim.com.x8bit.bitwarden",
            "VLC Player" to "sim.org.videolan.vlc",
            "Subway Surfers" to "sim.com.kiloo.subwaysurf",
            "RetroArch Core" to "sim.com.retroarch",
            "AetherSX2 PS2" to "sim.xyz.aethersx2.android",
            "Steam Link" to "sim.com.valvesoftware.steamlink",
            "Moonlight Stream" to "sim.com.limelight",
            "KeePassDX Pass" to "sim.com.kunzisoft.keepass.free",
            "Snapseed Edit" to "sim.com.niksoftware.snapseed",
            "Shazam Sound" to "sim.com.shazam.android",
            "Pocket Casts" to "sim.au.com.shiftyjelly.pocketcasts",
            "Notion Notes" to "sim.notion.id",
            "AnkiDroid Flash" to "sim.com.ichi2.anki",
            "Syncthing Peer" to "sim.com.nutomic.syncthingandroid",
            "WireGuard VPN" to "sim.com.wireguard.android",
            "Tor Browser" to "sim.org.torproject.torbrowser",
            "DuckDuckGo Privacy" to "sim.com.duckduckgo.mobile.android",
            "Firefox Nightly" to "sim.org.mozilla.fenix",
            "Reddit Boost" to "sim.com.rubenmayayo.reddit",
            "Infinity Client" to "sim.ml.docilealligator.infinityforreddit",
            "Tachiyomi Manga" to "sim.eu.kanade.tachiyomi",
            "NewPipe Stream" to "sim.org.schabi.newpipe",
            "Kodi Center" to "sim.org.xbmc.kodi",
            "Solid Explorer" to "sim.pl.solidexplorer2",
            "MiXplorer File" to "sim.com.mixplorer",
            "SD Maid Cleaner" to "sim.eu.thedarken.sdm",
            "Tasker Automate" to "sim.net.dinglisch.android.taskerm",
            "KWGT Kustom" to "sim.org.kustom.widget",
            "KLWP Live Wall" to "sim.org.kustom.wallpaper",
            "Shader Editor" to "sim.de.markusfisch.android.shadereditor",
            "WiFiman Network" to "sim.com.ubnt.usurvey",
            "Ping Tools" to "sim.ua.com.streamsoft.pingtools",
            "DevCheck Monitor" to "sim.flar2.devcheck",
            "CPU-Z Hardware" to "sim.com.cpuid.cpu_z",
            "Battery Guru" to "sim.paget96.batteryguru",
            "AccuBattery Health" to "sim.com.digibites.accubattery",
            "MacroDroid Flow" to "sim.com.arlosoft.macrodroid",
            "QuickEdit Text" to "sim.com.rhmsoft.edit",
            "AIDE Studio" to "sim.com.aide.ui",
            "JuiceSSH Client" to "sim.com.sonelli.juicessh",
            "ConnectBot SSH" to "sim.org.connectbot",
            "Total Commander" to "sim.com.ghisler.android.TotalCommander",
            "Open Camera" to "sim.net.sourceforge.opencamera",
            "Blackmagic Cam" to "sim.com.blackmagicdesign.camera",
            "Poweramp Music" to "sim.maxmpz.audioplayer",
            "Neutron Player" to "sim.com.neutroncode.mp",
            "Musicolet Player" to "sim.krosbits.musicolet",
            "Symfonium Cast" to "sim.app.symfonium"
        )

        val result = mutableListOf<AppEntry>()
        val totalToMake = count.coerceAtLeast(sampleNames.size)

        for (i in 0 until totalToMake) {
            val base = sampleNames[i % sampleNames.size]
            val suffix = if (i >= sampleNames.size) " #${i / sampleNames.size + 1}" else ""
            val label = "${base.first}$suffix"
            val pkg = if (i >= sampleNames.size) "${base.second}.v${i}" else base.second
            val act = "$pkg.MainActivity"
            val key = "$pkg/$act/0"

            val existing = existingMap[key]
            result.add(
                AppEntry(
                    componentKey = key,
                    packageName = pkg,
                    activityName = act,
                    userSerial = 0L,
                    label = label,
                    labelLower = label.lowercase(),
                    isPwaOrShortcut = false,
                    webUrl = existing?.webUrl,
                    customLabel = existing?.customLabel,
                    customIconUri = existing?.customIconUri,
                    notes = existing?.notes,
                    searchAliases = existing?.searchAliases,
                    folderId = existing?.folderId,
                    isEvictedFromMainDrawer = existing?.isEvictedFromMainDrawer ?: false,
                    isHidden = false,
                    lastInstalledAt = System.currentTimeMillis() - (i * 3600000L),
                    usageCount = existing?.usageCount ?: (totalToMake - i)
                )
            )
        }
        return result
    }
}
