package com.example.core.data.repository

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.os.UserManager
import android.widget.Toast
import com.example.core.data.local.AppDao
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderDao
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.HomeDao
import com.example.core.data.local.HomePageEntity
import com.example.core.data.local.HomeItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.UUID

class AppsSyncRepository(
    private val context: Context,
    private val appDao: AppDao,
    private val folderDao: FolderDao,
    private val homeDao: HomeDao
) {
    val unsortedApps: Flow<List<AppEntry>> = appDao.observeUnsortedApps()
    val allApps: Flow<List<AppEntry>> = appDao.observeAllApps()
    val dockApps: Flow<List<AppEntry>> = appDao.observeDockApps()
    val folders: Flow<List<FolderEntity>> = folderDao.observeAllFolders()
    val homePages: Flow<List<HomePageEntity>> = homeDao.observeAllPages()

    fun appsInFolder(folderId: String): Flow<List<AppEntry>> = appDao.observeAppsInFolder(folderId)
    fun homeItemsForPage(pageId: String): Flow<List<HomeItemEntity>> = homeDao.observeItemsForPage(pageId)

    suspend fun syncInstalledApps(forceDemoIfEmpty: Boolean = true) = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager

        val scannedApps = mutableListOf<AppEntry>()
        val existingAppsMap = appDao.observeAllApps().first().associateBy { it.componentKey }

        try {
            if (launcherApps != null && userManager != null) {
                val profiles = userManager.userProfiles
                for (profile in profiles) {
                    val userSerial = userManager.getSerialNumberForUser(profile)
                    val activityList: List<LauncherActivityInfo> = launcherApps.getActivityList(null, profile)
                    for (info in activityList) {
                        val pkg = info.applicationInfo.packageName
                        // Avoid listing ourselves as a child app inside our own drawer if not wanted, or keep it
                        val act = info.name
                        val label = info.label?.toString() ?: pkg
                        val key = "$pkg/$act/$userSerial"

                        val existing = existingAppsMap[key]
                        val entry = AppEntry(
                            componentKey = key,
                            packageName = pkg,
                            activityName = act,
                            userSerial = userSerial,
                            label = label,
                            labelLower = label.lowercase(),
                            isPwaOrShortcut = false,
                            customLabel = existing?.customLabel,
                            customIconUri = existing?.customIconUri,
                            folderId = existing?.folderId,
                            isEvictedFromMainDrawer = existing?.isEvictedFromMainDrawer ?: false,
                            isHidden = existing?.isHidden ?: false,
                            lastInstalledAt = System.currentTimeMillis(),
                            usageCount = existing?.usageCount ?: 0,
                            pinnedToDock = existing?.pinnedToDock ?: false,
                            dockOrder = existing?.dockOrder ?: -1
                        )
                        scannedApps.add(entry)
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback to PackageManager query
        }

        // If LauncherApps returned nothing (e.g. restricted profile), try PM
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
                        customLabel = existing?.customLabel,
                        customIconUri = existing?.customIconUri,
                        folderId = existing?.folderId,
                        isEvictedFromMainDrawer = existing?.isEvictedFromMainDrawer ?: false,
                        isHidden = existing?.isHidden ?: false,
                        lastInstalledAt = System.currentTimeMillis(),
                        usageCount = existing?.usageCount ?: 0,
                        pinnedToDock = existing?.pinnedToDock ?: false,
                        dockOrder = existing?.dockOrder ?: -1
                    )
                )
            }
        }

        // If there are very few apps installed (typical in emulator or clean setup), seed realistic sample apps
        // so the user can test high-volume 1,000+ app management, drawer scrolling, eviction, and bulk moving!
        if (scannedApps.size < 10 && forceDemoIfEmpty) {
            val demoList = generateRealisticApps(existingAppsMap)
            scannedApps.addAll(demoList)
        }

        if (scannedApps.isNotEmpty()) {
            appDao.upsertAll(scannedApps)
        }

        // Initialize default starter pages and dock if empty
        ensureStarterPagesAndDock(scannedApps)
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

            // Starter folders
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

                // Place a few items onto Page 0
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

                // Pick first 4 apps to put on Page 0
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

        // Ensure default dock apps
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
    }

    suspend fun moveAppsToFolderAndEvict(keys: List<String>, folderId: String) = withContext(Dispatchers.IO) {
        appDao.moveAppsToFolderAndEvict(keys, folderId)
    }

    suspend fun evictAppsBackToUnsorted(keys: List<String>) = withContext(Dispatchers.IO) {
        appDao.evictAppsBackToUnsorted(keys)
    }

    suspend fun createFolder(
        name: String,
        shapeStyle: String = "CUT_CORNER",
        accentColorHex: String = "#981518",
        backgroundColorHex: String = "#0B0F0F",
        innerColumns: Int = 4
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
            innerColumns = innerColumns
        )
        folderDao.upsert(folder)
        folderId
    }

    suspend fun updateFolder(folder: FolderEntity) = withContext(Dispatchers.IO) {
        folderDao.upsert(folder)
    }

    suspend fun deleteFolder(folderId: String) = withContext(Dispatchers.IO) {
        // First return all apps in this folder to unsorted
        val appsInFolder = appDao.observeAppsInFolder(folderId).first()
        val keys = appsInFolder.map { it.componentKey }
        if (keys.isNotEmpty()) {
            appDao.evictAppsBackToUnsorted(keys)
        }
        // Remove folder home items
        homeDao.deleteItemsByRef(folderId)
        folderDao.deleteById(folderId)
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

    suspend fun deletePage(pageId: String) = withContext(Dispatchers.IO) {
        homeDao.deleteItemsByPage(pageId)
        homeDao.deletePage(pageId)
    }

    suspend fun addItemToPage(item: HomeItemEntity) = withContext(Dispatchers.IO) {
        homeDao.upsertItem(item)
    }

    suspend fun removeItemFromPage(itemId: String) = withContext(Dispatchers.IO) {
        homeDao.deleteItem(itemId)
    }

    suspend fun launchApp(app: AppEntry): Boolean {
        return try {
            appDao.incrementUsage(app.componentKey)
            val parts = app.componentKey.split("/")
            if (parts.size >= 2) {
                val pkg = parts[0]
                val act = parts[1]
                val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                if (launcherApps != null) {
                    val component = ComponentName(pkg, act)
                    launcherApps.startMainActivity(component, Process.myUserHandle(), null, null)
                    return true
                }

                val intent = Intent().apply {
                    setComponent(ComponentName(pkg, act))
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                }
                context.startActivity(intent)
                true
            } else {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    true
                } else {
                    Toast.makeText(context, "Opening ${app.label}...", Toast.LENGTH_SHORT).show()
                    false
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot launch ${app.label}: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            false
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
                    customLabel = existing?.customLabel,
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
