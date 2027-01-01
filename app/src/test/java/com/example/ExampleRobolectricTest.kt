package com.example

import android.app.Notification
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.ai.ChaosAiAdvancedParsers
import com.example.core.ai.ChaosAiDustParsers
import com.example.core.ai.ChaosAiEngine
import com.example.core.ai.ChaosAiVaultParsers
import com.example.core.ai.OpenRouterClient
import com.example.core.data.local.AppEntry
import com.example.core.data.local.CODE_VAULT_PAGE_ID
import com.example.core.data.local.CodeSnippetEntity
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.FolderMemberEntity
import com.example.core.data.local.HomeItemEntity
import com.example.core.data.local.HomePageEntity
import com.example.core.data.local.LauncherDatabase
import com.example.core.data.local.PROMPT_VAULT_PAGE_ID
import com.example.core.data.local.PromptEntryEntity
import com.example.core.data.local.ShelfItemEntity
import com.example.core.data.local.isSpecialVaultPage
import com.example.core.data.preferences.SettingsDataStore
import com.example.core.vault.CodeLanguage
import com.example.core.vault.GitHubVaultPaths
import com.example.core.vault.GitHubVaultSync
import com.example.core.vault.PromptVariableHelper
import com.example.core.vault.SyntaxHighlighter
import com.example.core.vault.VaultRepoConfig
import com.example.core.data.repository.AppsSyncRepository
import com.example.core.data.repository.BackupManager
import com.example.core.data.repository.ProfileSnapshotsManager
import com.example.core.data.repository.UndoAction
import com.example.core.data.repository.UndoHistoryManager
import com.example.core.icons.IconCache
import com.example.core.icons.IconPackManager
import com.example.core.mcp.McpConfigCodec
import com.example.core.mcp.McpHttpClient
import com.example.core.mcp.McpServerConfig
import com.example.core.mcp.McpTransport
import com.example.core.rss.RssFeedParser
import com.example.core.rss.RssFeedSource
import com.example.core.search.CommandResultKind
import com.example.core.search.CommandSearchHelper
import com.example.core.search.DustCollectorHelper
import com.example.core.security.VaultSecurity
import com.example.core.telemetry.CalendarAgendaReader
import com.example.core.telemetry.CalendarEventItem
import com.example.core.telemetry.DeviceTelemetryReader
import com.example.core.weather.WeatherClient
import com.example.core.theme.AllThemePresets
import com.example.core.theme.BadgePlacement
import com.example.core.theme.ClockStyle
import com.example.core.theme.CustomFontStorage
import com.example.core.theme.DashboardCardType
import com.example.core.theme.DrawerSortMode
import com.example.core.theme.FontPreset
import com.example.core.theme.GridConfig
import com.example.core.theme.HomeGestureAction
import com.example.core.theme.HomePageTransition
import com.example.core.theme.IconShapeMask
import com.example.core.theme.IconStyleTreatment
import com.example.core.theme.NotificationBadgeMode
import com.example.core.theme.PageIndicatorStyle
import com.example.core.theme.PageMood
import com.example.core.theme.QuickthemeExtractor
import com.example.core.theme.SettingsLayoutStyle
import com.example.core.theme.WallpaperMode
import com.example.core.theme.decodePageMoods
import com.example.core.theme.encodePageMoods
import com.example.core.widgets.GridCollisionHelper
import com.example.core.widgets.WidgetStackHelper
import com.example.core.window.MediaAndDeviceControlsHelper
import com.example.core.window.WindowLaunchHelper
import com.example.ui.FocusTimerState
import com.example.ui.theme.normalizeHexColor
import com.example.feature.drawer.CategorySuggestionHelper
import com.example.feature.drawer.buildBlitzFolderSuggestions
import com.example.feature.edge.buildEdgeLetterIndexMap
import com.example.feature.edge.orderedEdgeLetters
import com.example.feature.folders.filterAddAppsCandidates
import com.example.feature.folders.FolderCoverCatalog
import com.example.feature.folders.FolderCoverMode
import com.example.feature.folders.FolderOpeningStyle
import com.example.feature.folders.FolderSortMode
import com.example.notifications.BlackoutNotificationListenerService
import com.example.receivers.ShortcutPinHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  private lateinit var db: LauncherDatabase

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun teardown() {
    db.close()
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Blackout Home", appName)
  }

  @Test
  fun `verify drawer eviction rule`() = runBlocking {
    val appDao = db.appDao()

    val app1 = AppEntry(
      componentKey = "pkg.one/act.one/0",
      packageName = "pkg.one",
      activityName = "act.one",
      label = "Terminal Alpha",
      labelLower = "terminal alpha"
    )

    val app2 = AppEntry(
      componentKey = "pkg.two/act.two/0",
      packageName = "pkg.two",
      activityName = "act.two",
      label = "Obsidian Notes",
      labelLower = "obsidian notes"
    )

    appDao.upsertAll(listOf(app1, app2))

    var unsorted = appDao.observeUnsortedApps().first()
    assertEquals(2, unsorted.size)

    val testFolderId = "folder-tools-123"
    appDao.moveAppsToFolderAndEvict(listOf(app1.componentKey), testFolderId)

    unsorted = appDao.observeUnsortedApps().first()
    assertEquals(1, unsorted.size)
    assertEquals(app2.componentKey, unsorted[0].componentKey)

    val inFolder = appDao.observeAppsInFolder(testFolderId).first()
    assertEquals(1, inFolder.size)
    assertEquals(app1.componentKey, inFolder[0].componentKey)

    appDao.evictAppsBackToUnsorted(listOf(app1.componentKey))
    unsorted = appDao.observeUnsortedApps().first()
    assertEquals(2, unsorted.size)
  }

  @Test
  fun `verify json backup export and round trip restore`() = runBlocking {
    val folder = FolderEntity(folderId = "f1", name = "Chaos Tools")
    val app = AppEntry(
      componentKey = "pkg.one/act.one/0",
      packageName = "pkg.one",
      activityName = "act.one",
      label = "Termux",
      labelLower = "termux",
      customLabel = "Shell",
      notes = "Linux CLI environment",
      searchAliases = "terminal, bash",
      folderId = "f1",
      isEvictedFromMainDrawer = true
    )
    val webLink = AppEntry(
      componentKey = "web://link-1",
      packageName = "blackout.weblink",
      activityName = "https://example.com",
      label = "Example Link",
      labelLower = "example link",
      isPwaOrShortcut = true,
      webUrl = "https://example.com",
      folderId = "f1",
      isEvictedFromMainDrawer = true
    )
    val page = HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true, label = "Home")
    val homeItem = HomeItemEntity(itemId = "i0", pageId = "p0", itemType = "FOLDER", refId = "f1", gridRow = 2, gridCol = 0)
    val shelfItem = ShelfItemEntity(shelfId = "s1", title = "Rabbit Hole", content = "Check shader docs", url = "https://shader.dev", isPinned = true)

    val json = BackupManager.exportToJson(
      apps = listOf(app, webLink),
      folders = listOf(folder),
      pages = listOf(page),
      homeItems = listOf(homeItem),
      shelfItems = listOf(shelfItem),
      gridConfig = GridConfig(drawerViewMode = "LIST", isLayoutLocked = true),
      themePresetId = "void_black"
    )

    val report = BackupManager.inspectBackup(json, setOf("pkg.one/act.one/0"))
    assertEquals(1, report.folderCount)
    assertEquals(2, report.appAssignmentsCount)
    assertEquals(1, report.webLinksCount)
    assertEquals(1, report.pageCount)
    assertEquals(1, report.homeItemCount)
    assertEquals(1, report.shelfItemCount)
    assertEquals(0, report.missingAppsCount)

    val parsed = BackupManager.parseBackup(json)
    assertNotNull(parsed.gridConfig)
    assertEquals("LIST", parsed.gridConfig?.drawerViewMode)
    assertEquals(true, parsed.gridConfig?.isLayoutLocked)
    assertEquals("Chaos Tools", parsed.folders.first().name)
    assertEquals("Linux CLI environment", parsed.appRecords.first().notes)
    assertEquals("https://example.com", parsed.appRecords[1].webUrl)
    assertEquals("Rabbit Hole", parsed.shelfItems.first().title)
  }

  @Test
  fun `verify widget collision math and slot finding`() {
    val existing = listOf(
      HomeItemEntity(itemId = "clock", pageId = "p0", itemType = "CLOCK", refId = "c", gridRow = 0, gridCol = 0, rowSpan = 2, colSpan = 5),
      HomeItemEntity(itemId = "app1", pageId = "p0", itemType = "APP", refId = "a1", gridRow = 2, gridCol = 0, rowSpan = 1, colSpan = 1)
    )

    // Overlapping existing clock at (1, 1) must be rejected
    assertFalse(
      GridCollisionHelper.canPlaceOrResize(
        itemsOnPage = existing,
        ignoreItemId = null,
        gridRows = 6,
        gridCols = 5,
        targetRow = 1,
        targetCol = 1,
        rowSpan = 2,
        colSpan = 2
      )
    )

    // Resizing clock itself (ignoreItemId = "clock") to 3 rows overlaps app1 at (2, 0), so must fail
    assertFalse(
      GridCollisionHelper.canPlaceOrResize(
        itemsOnPage = existing,
        ignoreItemId = "clock",
        gridRows = 6,
        gridCols = 5,
        targetRow = 0,
        targetCol = 0,
        rowSpan = 3,
        colSpan = 5
      )
    )

    // Finding best slot for a 3x2 widget should skip rows 0..2 col 0 and find a clean slot
    val slot = GridCollisionHelper.findBestSlotForSpan(
      itemsOnPage = existing,
      gridRows = 6,
      gridCols = 5,
      preferredRow = 0,
      preferredCol = 0,
      desiredRowSpan = 2,
      desiredColSpan = 3
    )
    assertNotNull(slot)
    assertTrue(
      GridCollisionHelper.canPlaceOrResize(
        itemsOnPage = existing,
        ignoreItemId = null,
        gridRows = 6,
        gridCols = 5,
        targetRow = slot!!.row,
        targetCol = slot.col,
        rowSpan = slot.rowSpan,
        colSpan = slot.colSpan
      )
    )
  }

  @Test
  fun `verify swipe up target persistence and gesture backup round trip`() = runBlocking {
    val homeDao = db.homeDao()
    val item = HomeItemEntity(
      itemId = "folder_home_1",
      pageId = "p0",
      itemType = "FOLDER",
      refId = "f1",
      gridRow = 2,
      gridCol = 1,
      swipeUpTargetKey = "OPEN_FIRST_IN_FOLDER"
    )
    homeDao.upsertItem(item)

    val loaded = homeDao.observeAllHomeItems().first().find { it.itemId == "folder_home_1" }
    assertNotNull(loaded)
    assertEquals("OPEN_FIRST_IN_FOLDER", loaded?.swipeUpTargetKey)

    val cfg = GridConfig(
      swipeUpGesture = HomeGestureAction.OPEN_DRAWER_SEARCH.name,
      swipeDownGesture = HomeGestureAction.OPEN_QUICK_MENU.name,
      doubleTapGesture = HomeGestureAction.TOGGLE_LAYOUT_LOCK.name
    )
    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = listOf(item),
      shelfItems = emptyList(),
      gridConfig = cfg,
      themePresetId = "void_black"
    )

    val parsed = BackupManager.parseBackup(json)
    assertEquals(HomeGestureAction.OPEN_DRAWER_SEARCH.name, parsed.gridConfig?.swipeUpGesture)
    assertEquals(HomeGestureAction.OPEN_QUICK_MENU.name, parsed.gridConfig?.swipeDownGesture)
    assertEquals(HomeGestureAction.TOGGLE_LAYOUT_LOCK.name, parsed.gridConfig?.doubleTapGesture)
    assertEquals("OPEN_FIRST_IN_FOLDER", parsed.homeItems.first().swipeUpTargetKey)
  }

  @Test
  fun `verify home item 1x1 swap eligibility and multi-cell block`() = runBlocking {
    val homeDao = db.homeDao()
    val appA = HomeItemEntity(itemId = "a", pageId = "p0", itemType = "APP", refId = "kA", gridRow = 2, gridCol = 0)
    val appB = HomeItemEntity(itemId = "b", pageId = "p0", itemType = "APP", refId = "kB", gridRow = 2, gridCol = 1)
    val clock = HomeItemEntity(itemId = "c", pageId = "p0", itemType = "CLOCK", refId = "clk", gridRow = 0, gridCol = 0, rowSpan = 2, colSpan = 5)
    val items = listOf(appA, appB, clock)
    homeDao.upsertItems(items)

    // Direct move of 1x1 appA onto 1x1 appB is blocked by collision...
    assertFalse(
      GridCollisionHelper.canPlaceOrResize(items, appA.itemId, 6, 5, 2, 1, 1, 1)
    )
    // ...so a 1x1 atomic swap is valid and updates both positions cleanly
    val occupant = items.find { it.itemId != appA.itemId && it.rowSpan == 1 && it.colSpan == 1 && it.gridRow == 2 && it.gridCol == 1 }
    assertNotNull(occupant)
    homeDao.upsertItems(
      listOf(
        appA.copy(gridRow = 2, gridCol = 1),
        occupant!!.copy(gridRow = 2, gridCol = 0)
      )
    )
    val updated = homeDao.observeAllHomeItems().first().associateBy { it.itemId }
    assertEquals(1, updated["a"]?.gridCol)
    assertEquals(0, updated["b"]?.gridCol)

    // Moving a 1x1 item onto a 2x5 clock is blocked and NOT swappable
    val clockOccupant = items.find { it.itemId != appA.itemId && it.rowSpan == 1 && it.colSpan == 1 && it.gridRow == 0 && it.gridCol == 0 }
    assertEquals(null, clockOccupant)
  }

  @Test
  fun `verify icon pack appfilter xml parser and icon treatments`() {
    val xml = """
      <resources>
        <iconback img1="iconback_tile" />
        <iconmask img1="iconmask_cut" />
        <iconupon img1="iconupon_gloss" />
        <scale factor="0.78" />
        <item component="ComponentInfo{com.termux/com.termux.app.TermuxActivity}" drawable="ic_termux_crimson" />
        <item component="ComponentInfo{org.mozilla.firefox/org.mozilla.firefox.App}" drawable="ic_firefox_stealth" />
      </resources>
    """.trimIndent()

    val parsed = IconPackManager.parseAppFilterXml(xml)
    assertEquals("ic_termux_crimson", parsed.componentMap["com.termux/com.termux.app.TermuxActivity"])
    assertEquals("ic_firefox_stealth", parsed.packageFallbackMap["org.mozilla.firefox"])
    assertEquals(listOf("iconback_tile"), parsed.iconBacks)
    assertEquals("iconmask_cut", parsed.iconMask)
    assertEquals("iconupon_gloss", parsed.iconUpon)
    assertEquals(0.78f, parsed.scale)

    val context = ApplicationProvider.getApplicationContext<Context>()
    val cache = IconCache(context)
    val base = cache.createTacticalWebIcon("Shader", "https://shadertoy.com")
    val duotone = cache.applyIconTreatment(base, IconStyleTreatment.BLOOD_OATH_DUOTONE)
    val masked = cache.applyShapeMask(duotone, IconShapeMask.HEX)
    assertEquals(168, masked.width)
    assertEquals(168, masked.height)
  }

  @Test
  fun `verify font icon pack and wallpaper effects backup round trip`() {
    val cfg = GridConfig(
      fontPreset = FontPreset.JETBRAINS_MONO.name,
      iconPackPackage = "com.blackout.crimson.icons",
      iconTreatment = IconStyleTreatment.MONOCHROME_ASH.name,
      iconShapeMask = IconShapeMask.CUT_CORNER.name,
      wallpaperMode = WallpaperMode.SYSTEM.name,
      wallpaperBlurDp = 12f,
      wallpaperGrayscale = true,
      wallpaperVignette = 0.65f
    )
    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = cfg,
      themePresetId = "void_black"
    )

    val parsed = BackupManager.parseBackup(json).gridConfig
    assertNotNull(parsed)
    assertEquals(FontPreset.JETBRAINS_MONO.name, parsed?.fontPreset)
    assertEquals("com.blackout.crimson.icons", parsed?.iconPackPackage)
    assertEquals(IconStyleTreatment.MONOCHROME_ASH.name, parsed?.iconTreatment)
    assertEquals(IconShapeMask.CUT_CORNER.name, parsed?.iconShapeMask)
    assertEquals(WallpaperMode.SYSTEM.name, parsed?.wallpaperMode)
    assertEquals(12f, parsed?.wallpaperBlurDp)
    assertEquals(true, parsed?.wallpaperGrayscale)
    assertEquals(0.65f, parsed?.wallpaperVignette)
  }

  @Test
  fun `verify hidden vault dao isolation and salted pin verification`() = runBlocking {
    val appDao = db.appDao()
    val secretApp = AppEntry(
      componentKey = "pkg.secret/act.main/0",
      packageName = "pkg.secret",
      activityName = "act.main",
      label = "Signal",
      labelLower = "signal",
      folderId = "comms",
      isEvictedFromMainDrawer = true,
      pinnedToDock = true
    )
    val normalApp = AppEntry(
      componentKey = "pkg.normal/act.main/0",
      packageName = "pkg.normal",
      activityName = "act.main",
      label = "Calculator",
      labelLower = "calculator"
    )
    appDao.upsertAll(listOf(secretApp, normalApp))

    // Hide secretApp into Vault
    appDao.setAppsHidden(listOf(secretApp.componentKey), true)

    assertEquals(1, appDao.observeAllApps().first().size)
    assertEquals(1, appDao.observeUnsortedApps().first().size)
    assertEquals(0, appDao.observeAppsInFolder("comms").first().size)
    assertEquals(0, appDao.observeDockApps().first().size)

    val hidden = appDao.observeHiddenApps().first()
    assertEquals(1, hidden.size)
    assertEquals(secretApp.componentKey, hidden.first().componentKey)
    // Full snapshot preserves hidden items across package rescans
    assertEquals(2, appDao.getAllIncludingHidden().size)

    // Unhide restores folder & dock visibility cleanly
    appDao.setAppsHidden(listOf(secretApp.componentKey), false)
    assertEquals(0, appDao.observeHiddenApps().first().size)
    assertEquals(1, appDao.observeAppsInFolder("comms").first().size)
    assertEquals(1, appDao.observeDockApps().first().size)

    // Salted SHA-256 PIN verification
    val salt = VaultSecurity.generateSalt()
    val hash = VaultSecurity.hashPin("4829", salt)
    assertFalse(hash == "4829")
    assertTrue(VaultSecurity.verifyPin("4829", salt, hash))
    assertFalse(VaultSecurity.verifyPin("0000", salt, hash))
  }

  @Test
  fun `verify dashboard cards telemetry reader and status badge persistence`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. Telemetry snapshot bounds check
    val snapshot = DeviceTelemetryReader.readSnapshot(context)
    assertTrue(snapshot.batteryPercent in 0..100)
    assertTrue(snapshot.ramTotalGb >= 0f)
    assertTrue(snapshot.storageTotalGb >= 0f)
    assertTrue(snapshot.networkLabel.isNotBlank())

    // 2. Dashboard Card grid placement & BackupManager round-trip
    val homeDao = db.homeDao()
    val card = HomeItemEntity(
      itemId = "dash_tel_1",
      pageId = "p0",
      itemType = DashboardCardType.TELEMETRY.itemType,
      refId = "telemetry",
      gridRow = 0,
      gridCol = 0,
      rowSpan = DashboardCardType.TELEMETRY.defaultRowSpan,
      colSpan = DashboardCardType.TELEMETRY.defaultColSpan
    )
    homeDao.upsertItem(card)
    val loadedCard = homeDao.observeAllHomeItems().first().find { it.itemId == "dash_tel_1" }
    assertEquals(DashboardCardType.TELEMETRY.itemType, loadedCard?.itemType)

    val cfg = GridConfig(
      badgeMode = NotificationBadgeMode.DOT.name,
      showDockInboxBadge = false
    )
    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = listOf(card),
      shelfItems = emptyList(),
      gridConfig = cfg,
      themePresetId = "void_black"
    )
    val parsed = BackupManager.parseBackup(json)
    assertEquals(NotificationBadgeMode.DOT.name, parsed.gridConfig?.badgeMode)
    assertEquals(false, parsed.gridConfig?.showDockInboxBadge)
    assertEquals(DashboardCardType.TELEMETRY.itemType, parsed.homeItems.first().itemType)

    // 3. Status alert increment & clear lifecycle
    val settings = SettingsDataStore(context)
    settings.clearAllAppAlerts()
    settings.incrementAppAlert("com.termux")
    settings.incrementAppAlert("com.termux")
    settings.incrementAppAlert("org.mozilla.firefox")

    var alerts = settings.appAlertCountsFlow.first()
    assertEquals(2, alerts["com.termux"])
    assertEquals(1, alerts["org.mozilla.firefox"])

    settings.clearAppAlert("com.termux")
    alerts = settings.appAlertCountsFlow.first()
    assertEquals(null, alerts["com.termux"])
    assertEquals(1, alerts["org.mozilla.firefox"])

    settings.clearAllAppAlerts()
    assertEquals(0, settings.appAlertCountsFlow.first().size)
  }

  @Test
  fun `verify notification listener filters ongoing and summary notifications`() {
    val entries = listOf(
      "com.whatsapp" to Notification.FLAG_AUTO_CANCEL,
      "com.whatsapp" to Notification.FLAG_AUTO_CANCEL,
      "com.whatsapp" to Notification.FLAG_GROUP_SUMMARY,
      "com.spotify.music" to Notification.FLAG_ONGOING_EVENT,
      "org.thoughtcrime.securesms" to 0,
      "com.aistudio.blackouthome.vxkzt" to 0
    )

    val counts = BlackoutNotificationListenerService.aggregateNotificationFlags(
      entries = entries,
      ownPackage = "com.aistudio.blackouthome.vxkzt"
    )

    assertEquals(2, counts["com.whatsapp"])
    assertEquals(null, counts["com.spotify.music"])
    assertEquals(1, counts["org.thoughtcrime.securesms"])
    assertEquals(null, counts["com.aistudio.blackouthome.vxkzt"])
  }

  @Test
  fun `verify folder covers opening styles manual order members and nesting cycle guard`() = runBlocking {
    val rootFolder = FolderEntity(
      folderId = "f_root",
      name = "Root Ops",
      coverMode = FolderCoverMode.STACKED.id,
      coverSymbol = "TERMINAL",
      coverPackIconName = "com.pack.red::ic_ops",
      backgroundColorHex = "#101720",
      cornerRadiusDp = 22f,
      openingStyle = FolderOpeningStyle.FULL_PAGE.id,
      sortMode = FolderSortMode.MANUAL.id,
      manualOrderKeys = "pkg.b/act/0,pkg.a/act/0"
    )
    val subFolder = FolderEntity(
      folderId = "f_sub",
      name = "Sub Ops",
      parentFolderId = "f_root"
    )
    val leafFolder = FolderEntity(
      folderId = "f_leaf",
      name = "Leaf Ops",
      parentFolderId = "f_sub"
    )
    val allFolders = listOf(rootFolder, subFolder, leafFolder)

    // Cycle protection: root cannot become a child of itself or its descendants
    assertTrue(FolderCoverCatalog.wouldCreateCycle("f_root", "f_root", allFolders))
    assertTrue(FolderCoverCatalog.wouldCreateCycle("f_root", "f_leaf", allFolders))
    assertFalse(FolderCoverCatalog.wouldCreateCycle("f_leaf", "f_root", allFolders))

    // DAO & Backup round trip for folder styling + independent members
    db.folderDao().upsertAll(allFolders)
    val memberDao = db.folderMemberDao()
    val member = FolderMemberEntity(folderId = "f_sub", componentKey = "pkg.a/act/0", sortOrder = 0)
    memberDao.upsert(member)

    val loadedMembers = memberDao.getMembersForFolder("f_sub")
    assertEquals(1, loadedMembers.size)
    assertEquals("pkg.a/act/0", loadedMembers.first().componentKey)

    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = allFolders,
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = GridConfig(),
      themePresetId = "void_black",
      folderMembers = loadedMembers
    )
    val parsed = BackupManager.parseBackup(json)
    val parsedRoot = parsed.folders.find { it.folderId == "f_root" }
    assertNotNull(parsedRoot)
    assertEquals(FolderCoverMode.STACKED.id, parsedRoot?.coverMode)
    assertEquals("TERMINAL", parsedRoot?.coverSymbol)
    assertEquals("com.pack.red::ic_ops", parsedRoot?.coverPackIconName)
    assertEquals("#101720", parsedRoot?.backgroundColorHex)
    assertEquals(22f, parsedRoot?.cornerRadiusDp)
    assertEquals(FolderOpeningStyle.FULL_PAGE.id, parsedRoot?.openingStyle)
    assertEquals(FolderSortMode.MANUAL.id, parsedRoot?.sortMode)
    assertEquals("pkg.b/act/0,pkg.a/act/0", parsedRoot?.manualOrderKeys)
    assertEquals("f_root", parsed.folders.find { it.folderId == "f_sub" }?.parentFolderId)
    assertEquals(1, parsed.folderMembers.size)
    assertEquals("pkg.a/act/0", parsed.folderMembers.first().componentKey)
  }

  @Test
  fun `verify per app icon pack override favorite tags badge config and suggestions`() = runBlocking {
    val appDao = db.appDao()
    val workTermux = AppEntry(
      componentKey = "com.termux/act/10",
      packageName = "com.termux",
      activityName = "act",
      userSerial = 10L,
      label = "Termux",
      labelLower = "termux"
    )
    val browserApp = AppEntry(
      componentKey = "org.mozilla.fenix/act/0",
      packageName = "org.mozilla.fenix",
      activityName = "act",
      label = "Firefox Nightly",
      labelLower = "firefox nightly"
    )
    val miscApp = AppEntry(
      componentKey = "com.unknown.mystery/act/0",
      packageName = "com.unknown.mystery",
      activityName = "act",
      label = "Zeta Blob",
      labelLower = "zeta blob"
    )
    appDao.upsertAll(listOf(workTermux, browserApp, miscApp))

    // Update metadata via DAO
    appDao.updateAppMetadata(
      key = workTermux.componentKey,
      customLabel = "Work Shell",
      notes = "Work profile SSH client",
      aliases = "ssh, bash",
      customIconUri = null,
      customPackIconSpec = "com.crimson.pack::ic_terminal_alt",
      isFavorite = true,
      customTags = "work, daily",
      customBadgeColorHex = "#00BCD4"
    )
    appDao.setAppsFavorite(listOf(browserApp.componentKey), true)

    val loadedWork = appDao.getByKey(workTermux.componentKey)
    assertNotNull(loadedWork)
    assertEquals("com.crimson.pack::ic_terminal_alt", loadedWork?.customPackIconSpec)
    assertEquals(true, loadedWork?.isFavorite)
    assertEquals("work, daily", loadedWork?.customTags)
    assertEquals("#00BCD4", loadedWork?.customBadgeColorHex)
    assertEquals(10L, loadedWork?.userSerial)
    assertEquals(true, appDao.getByKey(browserApp.componentKey)?.isFavorite)

    // Backup round-trip includes Batch #2 app & GridConfig fields even for unsorted favorited apps
    val cfg = GridConfig(
      drawerSortMode = DrawerSortMode.MOST_USED.id,
      showProfileBadges = false,
      badgePlacement = BadgePlacement.BOTTOM_START.id,
      badgeColorHex = "#FFC107"
    )
    val json = BackupManager.exportToJson(
      apps = appDao.observeAllApps().first(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = cfg,
      themePresetId = "void_black"
    )
    val parsed = BackupManager.parseBackup(json)
    assertEquals(DrawerSortMode.MOST_USED.id, parsed.gridConfig?.drawerSortMode)
    assertEquals(false, parsed.gridConfig?.showProfileBadges)
    assertEquals(BadgePlacement.BOTTOM_START.id, parsed.gridConfig?.badgePlacement)
    assertEquals("#FFC107", parsed.gridConfig?.badgeColorHex)

    val parsedWork = parsed.appRecords.find { it.componentKey == workTermux.componentKey }
    assertNotNull(parsedWork)
    assertEquals("com.crimson.pack::ic_terminal_alt", parsedWork?.customPackIconSpec)
    assertEquals(true, parsedWork?.isFavorite)
    assertEquals("work, daily", parsedWork?.customTags)
    assertEquals("#00BCD4", parsedWork?.customBadgeColorHex)

    // Category suggestions helper groups known apps deterministically and skips unknown ones
    val suggestions = CategorySuggestionHelper.suggestCategories(listOf(loadedWork!!, browserApp, miscApp))
    assertEquals(2, suggestions.size)
    assertTrue(suggestions.any { it.categoryName == "Tools & Terminal" && it.apps.any { a -> a.componentKey == workTermux.componentKey } })
    assertTrue(suggestions.any { it.categoryName == "Browsers & Web" && it.apps.any { a -> a.componentKey == browserApp.componentKey } })
    assertFalse(suggestions.any { group -> group.apps.any { it.componentKey == miscApp.componentKey } })
  }

  @Test
  fun `verify custom theme palette dual fonts label shadows burnt paper and sidebar layout persistence`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val settings = SettingsDataStore(context)

    // Hex normalization guard
    assertEquals("#FF6D00", normalizeHexColor(" ff6d00 "))
    assertEquals("#80981518", normalizeHexColor("#80981518"))
    assertEquals(null, normalizeHexColor("not-a-color"))

    // Reset baseline preset and apply custom theme color overrides + sidebar + burnt paper
    settings.updateThemePreset("void_black")
    assertFalse(settings.hasCustomPaletteFlow.first())

    settings.updateSettingsLayoutStyle(SettingsLayoutStyle.SIDEBAR.id)
    settings.updateTextureOverlay("BURNT_PAPER")
    settings.setCustomPaletteOverrides(
      bgHex = "#121016",
      surfaceHex = "#24191D",
      accentHex = "#FF6D00",
      textPrimaryHex = "#EAE0C8",
      textMutedHex = "#9E8C76"
    )

    assertTrue(settings.hasCustomPaletteFlow.first())
    val activeTheme = settings.themePresetFlow.first()
    assertEquals("#121016", activeTheme.bgHex)
    assertEquals("#24191D", activeTheme.surfaceHex)
    assertEquals("#FF6D00", activeTheme.accentHex)
    assertEquals("#EAE0C8", activeTheme.textPrimaryHex)
    assertEquals("#9E8C76", activeTheme.textMutedHex)
    assertEquals(SettingsLayoutStyle.SIDEBAR.id, activeTheme.settingsLayoutStyle)
    assertEquals("BURNT_PAPER", activeTheme.textureOverlay)

    // Dual fonts + label shadow + custom label color persistence
    val updatedGrid = GridConfig(
      titleFontPreset = FontPreset.OSWALD.name,
      fontPreset = FontPreset.RAJDHANI.name,
      labelShadowEnabled = false,
      labelColorHex = "#FFD7D7"
    )
    settings.updateGridConfig(updatedGrid)
    val loadedGrid = settings.gridConfigFlow.first()
    assertEquals(FontPreset.OSWALD.name, loadedGrid.titleFontPreset)
    assertEquals(FontPreset.RAJDHANI.name, loadedGrid.fontPreset)
    assertFalse(loadedGrid.labelShadowEnabled)
    assertEquals("#FFD7D7", loadedGrid.labelColorHex)

    // Backup export + parse preserves custom palette, layout style, texture overlay, dual fonts & label styling
    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = loadedGrid,
      themePresetId = activeTheme.id,
      themePreset = activeTheme
    )
    val parsed = BackupManager.parseBackup(json)
    assertEquals(SettingsLayoutStyle.SIDEBAR.id, parsed.settingsLayoutStyle)
    assertEquals("BURNT_PAPER", parsed.textureOverlay)
    assertEquals("#121016", parsed.customBgHex)
    assertEquals("#24191D", parsed.customSurfaceHex)
    assertEquals("#FF6D00", parsed.customAccentHex)
    assertEquals("#EAE0C8", parsed.customTextPrimaryHex)
    assertEquals("#9E8C76", parsed.customTextMutedHex)
    assertEquals(FontPreset.OSWALD.name, parsed.gridConfig?.titleFontPreset)
    assertEquals(FontPreset.RAJDHANI.name, parsed.gridConfig?.fontPreset)
    assertEquals(false, parsed.gridConfig?.labelShadowEnabled)
    assertEquals("#FFD7D7", parsed.gridConfig?.labelColorHex)

    // Reset custom theme colors reverts cleanly to preset defaults
    settings.resetCustomThemeColors()
    assertFalse(settings.hasCustomPaletteFlow.first())
    assertEquals("#0B0F0F", settings.themePresetFlow.first().bgHex)
  }

  @Test
  fun `verify multi-page dock customization reorder shortcut pinning and backup`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val settings = SettingsDataStore(context)

    // 1. Dock GridConfig persistence + BackupManager round-trip
    val dockGrid = GridConfig(
      dockSlotsPerPage = 5,
      showDockLabels = true,
      showDockSearchBar = true,
      dockSearchPosition = "BELOW",
      dockHeightDp = 96f,
      dockBgAlpha = 0.45f,
      dockBgColorHex = "#2A0E10",
      showDockActionButtons = false
    )
    settings.updateGridConfig(dockGrid)
    val loadedGrid = settings.gridConfigFlow.first()
    assertEquals(5, loadedGrid.dockSlotsPerPage)
    assertTrue(loadedGrid.showDockLabels)
    assertTrue(loadedGrid.showDockSearchBar)
    assertEquals("BELOW", loadedGrid.dockSearchPosition)
    assertEquals(96f, loadedGrid.dockHeightDp)
    assertEquals(0.45f, loadedGrid.dockBgAlpha)
    assertEquals("#2A0E10", loadedGrid.dockBgColorHex)
    assertFalse(loadedGrid.showDockActionButtons)

    val pinnedShortcut = ShortcutPinHelper.buildPinnedShortcutEntry(
      packageName = "com.android.chrome",
      shortcutId = "pwa_hackernews",
      originalLabel = "Hacker News",
      customLabel = "HN",
      userSerial = 0L,
      customIconUri = "/data/user/0/custom/sc.png",
      pinToDock = false,
      dockOrder = -1
    )
    val json = BackupManager.exportToJson(
      apps = listOf(pinnedShortcut),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = loadedGrid,
      themePresetId = "void_black"
    )
    val parsed = BackupManager.parseBackup(json)
    assertEquals(5, parsed.gridConfig?.dockSlotsPerPage)
    assertEquals(true, parsed.gridConfig?.showDockLabels)
    assertEquals(true, parsed.gridConfig?.showDockSearchBar)
    assertEquals("BELOW", parsed.gridConfig?.dockSearchPosition)
    assertEquals(96f, parsed.gridConfig?.dockHeightDp)
    assertEquals(0.45f, parsed.gridConfig?.dockBgAlpha)
    assertEquals("#2A0E10", parsed.gridConfig?.dockBgColorHex)
    assertEquals(false, parsed.gridConfig?.showDockActionButtons)
    assertEquals(1, parsed.appRecords.size)
    assertEquals("pwa_hackernews", parsed.appRecords.first().shortcutId)
    assertEquals("HN", parsed.appRecords.first().customLabel)

    // 2. Dock reorder & dense unpin normalization
    val repo = AppsSyncRepository(
      context = context,
      appDao = db.appDao(),
      folderDao = db.folderDao(),
      folderMemberDao = db.folderMemberDao(),
      homeDao = db.homeDao(),
      shelfDao = db.shelfDao()
    )
    val appA = AppEntry("pkg.a/act/0", "pkg.a", "act", label = "A", labelLower = "a", pinnedToDock = true, dockOrder = 0)
    val appB = AppEntry("pkg.b/act/0", "pkg.b", "act", label = "B", labelLower = "b", pinnedToDock = true, dockOrder = 1)
    val appC = AppEntry("pkg.c/act/0", "pkg.c", "act", label = "C", labelLower = "c", pinnedToDock = true, dockOrder = 2)
    db.appDao().upsertAll(listOf(appA, appB, appC))

    repo.moveDockApp(appC.componentKey, -1) // Swap C and B -> A, C, B
    var dockList = db.appDao().observeDockApps().first()
    assertEquals(listOf("pkg.a/act/0", "pkg.c/act/0", "pkg.b/act/0"), dockList.map { it.componentKey })
    assertEquals(listOf(0, 1, 2), dockList.map { it.dockOrder })

    repo.toggleDockPinNormalized(dockList[1]) // Unpin C -> A (0), B (1)
    dockList = db.appDao().observeDockApps().first()
    assertEquals(listOf("pkg.a/act/0", "pkg.b/act/0"), dockList.map { it.componentKey })
    assertEquals(listOf(0, 1), dockList.map { it.dockOrder })

    // 3. Collision-free pinned shortcut placement across pages
    val p0 = HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)
    val p1 = HomePageEntity(pageId = "p1", pageOrder = 1, isDefaultLanding = false)
    val occupiedP0 = listOf(
      HomeItemEntity("w0", "p0", "CLOCK", "clk", gridRow = 0, gridCol = 0, rowSpan = 2, colSpan = 5),
      HomeItemEntity("i1", "p0", "APP", "x1", gridRow = 2, gridCol = 0, rowSpan = 1, colSpan = 1),
      HomeItemEntity("i2", "p0", "APP", "x2", gridRow = 3, gridCol = 0, rowSpan = 1, colSpan = 1)
    )
    val placed = ShortcutPinHelper.findPlacementForPinnedShortcut(
      componentKey = pinnedShortcut.componentKey,
      preferredPageId = "p0",
      pages = listOf(p0, p1),
      allItems = occupiedP0,
      gridConfig = GridConfig(columns = 5, rows = 6)
    )
    assertNotNull(placed)
    assertEquals("p0", placed?.pageId)
    assertTrue(
      GridCollisionHelper.canPlaceOrResize(
        itemsOnPage = occupiedP0,
        ignoreItemId = null,
        gridRows = 6,
        gridCols = 5,
        targetRow = placed!!.gridRow,
        targetCol = placed.gridCol,
        rowSpan = 1,
        colSpan = 1
      )
    )
  }

  @Test
  fun `verify rss parser freeform bounds and per-app per-folder pin locks`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. RSS & Atom XML Parsing + Feed source encoding
    val rssXml = """
      <rss version="2.0">
        <channel>
          <title>Blackout Wire</title>
          <item>
            <title>Zero-Day Mitigated</title>
            <link>https://example.org/post-1</link>
            <pubDate>Tue, 10 Dec 2026 12:00:00 GMT</pubDate>
          </item>
        </channel>
      </rss>
    """.trimIndent()
    val rssArticles = RssFeedParser.parse(rssXml, fallbackSource = "Fallback")
    assertEquals(1, rssArticles.size)
    assertEquals("Zero-Day Mitigated", rssArticles.first().title)
    assertEquals("https://example.org/post-1", rssArticles.first().link)
    assertEquals("Blackout Wire", rssArticles.first().source)

    val atomXml = """
      <feed xmlns="http://www.w3.org/2005/Atom">
        <title>Kernel Log</title>
        <entry>
          <title>Scheduler Tuning Notes</title>
          <link rel="alternate" href="https://kernel.example/atom-1" />
          <updated>2026-12-10T10:30:00Z</updated>
        </entry>
      </feed>
    """.trimIndent()
    val atomArticles = RssFeedParser.parse(atomXml, fallbackSource = "AtomFallback")
    assertEquals(1, atomArticles.size)
    assertEquals("Scheduler Tuning Notes", atomArticles.first().title)
    assertEquals("https://kernel.example/atom-1", atomArticles.first().link)
    assertEquals("Kernel Log", atomArticles.first().source)

    val encodedFeeds = RssFeedParser.encodeFeedSources(
      listOf(
        RssFeedSource("https://hnrss.org/frontpage", "Hacker News"),
        RssFeedSource("https://lobste.rs/rss", "lobste.rs")
      )
    )
    val decodedFeeds = RssFeedParser.parseFeedSources(encodedFeeds)
    assertEquals(2, decodedFeeds.size)
    assertEquals("Hacker News", decodedFeeds[0].label)
    assertEquals("https://lobste.rs/rss", decodedFeeds[1].url)

    // 2. Freeform floating window bounds & options bundle
    val bounds = WindowLaunchHelper.computeFreeformBounds(1080, 2340)
    assertTrue(bounds.width() > 360 && bounds.width() < 1080)
    assertTrue(bounds.height() > 420 && bounds.height() < 2340)
    assertTrue(bounds.left > 0 && bounds.top > 0)
    val bundle = WindowLaunchHelper.buildFreeformActivityOptionsBundle(context)
    assertNotNull(bundle)
    assertEquals(5, bundle?.getInt("android.activity.windowingMode"))

    // 3. Per-App & Per-Folder PIN Lock + Freeform DAO & Backup round-trip
    val app = AppEntry(
      componentKey = "com.signal.app/act/0",
      packageName = "com.signal.app",
      activityName = "act",
      label = "Signal",
      labelLower = "signal"
    )
    val folder = FolderEntity(
      folderId = "vault_ops",
      name = "Private Ops"
    )
    db.appDao().upsertAll(listOf(app))
    db.folderDao().upsertAll(listOf(folder))

    db.appDao().setAppLocked(app.componentKey, true)
    db.appDao().setAppPreferFreeform(app.componentKey, true)
    db.folderDao().setFolderLocked(folder.folderId, true)

    val loadedApp = db.appDao().getByKey(app.componentKey)
    val loadedFolder = db.folderDao().observeAllFolders().first().find { it.folderId == folder.folderId }
    assertTrue(loadedApp?.isLocked == true)
    assertTrue(loadedApp?.preferFreeform == true)
    assertTrue(loadedFolder?.isLocked == true)

    val settings = SettingsDataStore(context)
    val updatedGrid = GridConfig(
      rssFeedsRaw = encodedFeeds,
      enableFreeformActions = false
    )
    settings.updateGridConfig(updatedGrid)
    val loadedCfg = settings.gridConfigFlow.first()
    assertEquals(encodedFeeds, loadedCfg.rssFeedsRaw)
    assertFalse(loadedCfg.enableFreeformActions)

    val rssCard = HomeItemEntity(
      itemId = "dash_rss_1",
      pageId = "p0",
      itemType = DashboardCardType.RSS.itemType,
      refId = "rss",
      gridRow = 0,
      gridCol = 0,
      rowSpan = DashboardCardType.RSS.defaultRowSpan,
      colSpan = DashboardCardType.RSS.defaultColSpan
    )
    val json = BackupManager.exportToJson(
      apps = listOf(loadedApp!!),
      folders = listOf(loadedFolder!!),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = listOf(rssCard),
      shelfItems = emptyList(),
      gridConfig = loadedCfg,
      themePresetId = "void_black"
    )
    val parsed = BackupManager.parseBackup(json)
    assertEquals(encodedFeeds, parsed.gridConfig?.rssFeedsRaw)
    assertEquals(false, parsed.gridConfig?.enableFreeformActions)
    assertTrue(parsed.appRecords.first().isLocked)
    assertTrue(parsed.appRecords.first().preferFreeform)
    assertTrue(parsed.folders.first().isLocked)
    assertEquals(DashboardCardType.RSS.itemType, parsed.homeItems.first().itemType)
  }

  @Test
  fun `verify command search math unit conversion urls and expanded gestures backup`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. Inline Math & Percentage
    val mulResult = CommandSearchHelper.evaluateInstantCommand("148 * 1.08")
    assertEquals(CommandResultKind.MATH, mulResult?.kind)
    assertEquals("159.84", mulResult?.answerText)

    val parenResult = CommandSearchHelper.evaluateInstantCommand("(25 + 15) / 4")
    assertEquals(CommandResultKind.MATH, parenResult?.kind)
    assertEquals("10", parenResult?.answerText)

    val powResult = CommandSearchHelper.evaluateInstantCommand("2 ^ 8")
    assertEquals(CommandResultKind.MATH, powResult?.kind)
    assertEquals("256", powResult?.answerText)

    val pctResult = CommandSearchHelper.evaluateInstantCommand("15% of 240")
    assertEquals(CommandResultKind.MATH, pctResult?.kind)
    assertEquals("36", pctResult?.answerText)

    // Plain number should not trigger math HUD
    assertNull(CommandSearchHelper.evaluateInstantCommand("2026"))

    // 2. Unit conversions
    val tempResult = CommandSearchHelper.evaluateInstantCommand("72 f to c")
    assertEquals(CommandResultKind.UNIT_CONVERSION, tempResult?.kind)
    assertEquals("22.222222", tempResult?.copyValue)
    assertTrue(tempResult?.answerText?.endsWith("°C") == true)

    val distResult = CommandSearchHelper.evaluateInstantCommand("5 mi to km")
    assertEquals(CommandResultKind.UNIT_CONVERSION, distResult?.kind)
    assertEquals("8.04672 km", distResult?.answerText)

    val dataResult = CommandSearchHelper.evaluateInstantCommand("4 gb to mb")
    assertEquals(CommandResultKind.UNIT_CONVERSION, dataResult?.kind)
    assertEquals("4096 mb", dataResult?.answerText)

    // 3. Direct URL detection & Quick web search builder
    val urlResult = CommandSearchHelper.evaluateInstantCommand("news.ycombinator.com")
    assertEquals(CommandResultKind.DIRECT_URL, urlResult?.kind)
    assertEquals("https://news.ycombinator.com", urlResult?.answerText)

    assertEquals(
      "https://duckduckgo.com/?q=blackout%20launcher",
      CommandSearchHelper.buildSearchUrl("DUCKDUCKGO", "blackout launcher")
    )
    assertEquals(
      "https://github.com/search?q=jetpack%20compose",
      CommandSearchHelper.buildSearchUrl("GITHUB", "jetpack compose")
    )

    // 4. Expanded Home Gesture SettingsDataStore & Backup round-trip
    val settings = SettingsDataStore(context)
    val gestureGrid = GridConfig(
      swipeUpGesture = HomeGestureAction.EXPAND_NOTIFICATIONS.name,
      swipeDownGesture = HomeGestureAction.TOGGLE_FLASHLIGHT.name,
      doubleTapGesture = HomeGestureAction.LAUNCH_APP.name,
      swipeUpAppKey = "com.termux/act/0",
      swipeDownAppKey = "org.mozilla.fenix/act/0",
      doubleTapAppKey = "com.signal.app/act/0"
    )
    settings.updateGridConfig(gestureGrid)
    val loadedCfg = settings.gridConfigFlow.first()
    assertEquals(HomeGestureAction.EXPAND_NOTIFICATIONS.name, loadedCfg.swipeUpGesture)
    assertEquals(HomeGestureAction.TOGGLE_FLASHLIGHT.name, loadedCfg.swipeDownGesture)
    assertEquals(HomeGestureAction.LAUNCH_APP.name, loadedCfg.doubleTapGesture)
    assertEquals("com.termux/act/0", loadedCfg.swipeUpAppKey)
    assertEquals("org.mozilla.fenix/act/0", loadedCfg.swipeDownAppKey)
    assertEquals("com.signal.app/act/0", loadedCfg.doubleTapAppKey)

    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = loadedCfg,
      themePresetId = "void_black"
    )
    val parsed = BackupManager.parseBackup(json)
    assertEquals(HomeGestureAction.EXPAND_NOTIFICATIONS.name, parsed.gridConfig?.swipeUpGesture)
    assertEquals(HomeGestureAction.TOGGLE_FLASHLIGHT.name, parsed.gridConfig?.swipeDownGesture)
    assertEquals(HomeGestureAction.LAUNCH_APP.name, parsed.gridConfig?.doubleTapGesture)
    assertEquals("com.termux/act/0", parsed.gridConfig?.swipeUpAppKey)
    assertEquals("org.mozilla.fenix/act/0", parsed.gridConfig?.swipeDownAppKey)
    assertEquals("com.signal.app/act/0", parsed.gridConfig?.doubleTapAppKey)
  }

  @Test
  fun `verify new dashboard cards media controls focus timer frequent apps and backup`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. All 4 new DashboardCardType entries resolve cleanly by itemType
    assertEquals(DashboardCardType.MEDIA, DashboardCardType.fromItemType("DASHBOARD_MEDIA"))
    assertEquals(DashboardCardType.CONTROLS, DashboardCardType.fromItemType("DASHBOARD_CONTROLS"))
    assertEquals(DashboardCardType.FOCUS, DashboardCardType.fromItemType("DASHBOARD_FOCUS"))
    assertEquals(DashboardCardType.FREQUENT, DashboardCardType.fromItemType("DASHBOARD_FREQUENT"))

    // 2. Media snapshot & ringer label read safely under Robolectric
    val mediaSnap = MediaAndDeviceControlsHelper.readMediaDeckSnapshot(context)
    assertTrue(mediaSnap.volumeMax >= 1)
    assertTrue(mediaSnap.outputRouteLabel.isNotBlank())
    val ringerLabel = MediaAndDeviceControlsHelper.readRingerModeLabel(context)
    assertTrue(ringerLabel in setOf("RING", "VIBRATE", "SILENT"))

    // 3. Countdown formatting & FocusTimerState progress math
    assertEquals("25:00", MediaAndDeviceControlsHelper.formatCountdown(25 * 60))
    assertEquals("00:09", MediaAndDeviceControlsHelper.formatCountdown(9))
    assertEquals("00:00", MediaAndDeviceControlsHelper.formatCountdown(-5))
    val timerSnap = FocusTimerState(durationSeconds = 100, remainingSeconds = 25, isRunning = true, completedSessions = 2)
    assertEquals(0.75f, timerSnap.progressFraction, 0.001f)

    // 4. Top frequent apps ranking excludes hidden apps and respects usageCount + favorite tie-break
    val candidates = listOf(
      AppEntry("pkg.hidden/act/0", "pkg.hidden", "act", label = "Secret", labelLower = "secret", usageCount = 99, isHidden = true),
      AppEntry("pkg.low/act/0", "pkg.low", "act", label = "Low", labelLower = "low", usageCount = 2),
      AppEntry("pkg.favzero/act/0", "pkg.favzero", "act", label = "FavZero", labelLower = "favzero", usageCount = 0, isFavorite = true),
      AppEntry("pkg.top/act/0", "pkg.top", "act", label = "Top", labelLower = "top", usageCount = 42),
      AppEntry("pkg.mid/act/0", "pkg.mid", "act", label = "Mid", labelLower = "mid", usageCount = 12),
      AppEntry("pkg.other/act/0", "pkg.other", "act", label = "Other", labelLower = "other", usageCount = 0)
    )
    val ranked = MediaAndDeviceControlsHelper.selectTopFrequentApps(candidates, limit = 5)
    assertEquals(listOf("pkg.top/act/0", "pkg.mid/act/0", "pkg.low/act/0", "pkg.favzero/act/0", "pkg.other/act/0"), ranked.map { it.componentKey })

    // 5. Room + BackupManager round-trip for new Dashboard card HomeItemEntity records
    val cardItems = listOf(
      HomeItemEntity("card_media", "p0", DashboardCardType.MEDIA.itemType, "media", 0, 0, 2, 5),
      HomeItemEntity("card_ctrl", "p0", DashboardCardType.CONTROLS.itemType, "controls", 2, 0, 2, 5),
      HomeItemEntity("card_focus", "p1", DashboardCardType.FOCUS.itemType, "focus", 0, 0, 2, 5),
      HomeItemEntity("card_freq", "p1", DashboardCardType.FREQUENT.itemType, "frequent", 2, 0, 2, 5)
    )
    cardItems.forEach { db.homeDao().upsertItem(it) }
    val loadedIds = db.homeDao().observeAllHomeItems().first().map { it.itemType }.toSet()
    assertTrue("DASHBOARD_MEDIA" in loadedIds)
    assertTrue("DASHBOARD_CONTROLS" in loadedIds)
    assertTrue("DASHBOARD_FOCUS" in loadedIds)
    assertTrue("DASHBOARD_FREQUENT" in loadedIds)

    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = cardItems,
      shelfItems = emptyList(),
      gridConfig = GridConfig(),
      themePresetId = "void_black"
    )
    val parsed = BackupManager.parseBackup(json)
    assertEquals(4, parsed.homeItems.size)
    assertEquals(
      setOf("DASHBOARD_MEDIA", "DASHBOARD_CONTROLS", "DASHBOARD_FOCUS", "DASHBOARD_FREQUENT"),
      parsed.homeItems.map { it.itemType }.toSet()
    )
  }

  @Test
  fun `verify clock studio styles 12h toggle page transitions and new theme presets`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val settings = SettingsDataStore(context)

    // 1. All 6 clock faces & 4 page transitions resolve cleanly
    assertEquals(6, ClockStyle.entries.size)
    assertEquals(ClockStyle.ANALOG_RADAR, ClockStyle.fromId("ANALOG_RADAR"))
    assertEquals(ClockStyle.BINARY_MATRIX, ClockStyle.fromId("BINARY_MATRIX"))
    assertEquals(ClockStyle.MINIMAL_ZEN, ClockStyle.fromId("MINIMAL_ZEN"))

    assertEquals(4, HomePageTransition.entries.size)
    assertEquals(HomePageTransition.CUBE_TILT, HomePageTransition.fromId("CUBE_TILT"))
    assertEquals(HomePageTransition.DEPTH_FADE, HomePageTransition.fromId("DEPTH_FADE"))

    // 2. 5 Theme presets including Amber Terminal and Scorched Manuscript
    assertEquals(5, AllThemePresets.size)
    settings.updateThemePreset("scorched_parchment")
    val scorched = settings.themePresetFlow.first()
    assertEquals("BURNT_PAPER", scorched.textureOverlay)
    assertEquals("SIDEBAR", scorched.settingsLayoutStyle)
    assertEquals("#E86A33", scorched.accentHex)

    settings.updateThemePreset("amber_terminal")
    val amber = settings.themePresetFlow.first()
    assertEquals("#FFB300", amber.accentHex)

    // 3. Persist clockWidgetStyle, use12HourClock, pageTransitionStyle & reducedMotion + Backup round-trip
    val styledGrid = GridConfig(
      clockWidgetStyle = ClockStyle.BINARY_MATRIX.id,
      use12HourClock = true,
      pageTransitionStyle = HomePageTransition.CUBE_TILT.id,
      reducedMotion = false
    )
    settings.updateGridConfig(styledGrid)
    val loadedGrid = settings.gridConfigFlow.first()
    assertEquals(ClockStyle.BINARY_MATRIX.id, loadedGrid.clockWidgetStyle)
    assertTrue(loadedGrid.use12HourClock)
    assertEquals(HomePageTransition.CUBE_TILT.id, loadedGrid.pageTransitionStyle)
    assertFalse(loadedGrid.reducedMotion)

    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = loadedGrid,
      themePresetId = amber.id,
      themePreset = amber
    )
    val parsed = BackupManager.parseBackup(json)
    assertEquals(ClockStyle.BINARY_MATRIX.id, parsed.gridConfig?.clockWidgetStyle)
    assertEquals(true, parsed.gridConfig?.use12HourClock)
    assertEquals(HomePageTransition.CUBE_TILT.id, parsed.gridConfig?.pageTransitionStyle)
    assertEquals("amber_terminal", parsed.themePresetId)
  }

  @Test
  fun `verify workspace profile snapshots save list load rename parse and delete`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // Clear any pre-existing test profiles
    ProfileSnapshotsManager.listProfiles(context).forEach {
      ProfileSnapshotsManager.deleteProfile(context, it.id)
    }

    val sampleJson = BackupManager.exportToJson(
      apps = emptyList(),
      folders = listOf(FolderEntity(folderId = "f_work", name = "Deep Work")),
      pages = listOf(
        HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true),
        HomePageEntity(pageId = "p1", pageOrder = 1, isDefaultLanding = false)
      ),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = GridConfig(clockWidgetStyle = ClockStyle.TYPEWRITER.id),
      themePresetId = "amber_terminal"
    )

    val savedMeta = ProfileSnapshotsManager.saveProfile(
      context = context,
      name = "Night Ops",
      backupJson = sampleJson,
      themeId = "amber_terminal",
      folderCount = 1,
      pageCount = 2
    )
    assertEquals("Night Ops", savedMeta.name)
    assertEquals("amber_terminal", savedMeta.themeId)
    assertEquals(1, savedMeta.folderCount)
    assertEquals(2, savedMeta.pageCount)

    val listed = ProfileSnapshotsManager.listProfiles(context)
    assertEquals(1, listed.size)
    assertEquals(savedMeta.id, listed.first().id)

    val loadedJson = ProfileSnapshotsManager.loadProfileJson(context, savedMeta.id)
    assertNotNull(loadedJson)
    val parsed = BackupManager.parseBackup(loadedJson!!)
    assertEquals("amber_terminal", parsed.themePresetId)
    assertEquals(ClockStyle.TYPEWRITER.id, parsed.gridConfig?.clockWidgetStyle)
    assertEquals("Deep Work", parsed.folders.first().name)

    ProfileSnapshotsManager.renameProfile(context, savedMeta.id, "Deep Night")
    val renamedList = ProfileSnapshotsManager.listProfiles(context)
    assertEquals("Deep Night", renamedList.first().name)

    ProfileSnapshotsManager.deleteProfile(context, savedMeta.id)
    assertEquals(0, ProfileSnapshotsManager.listProfiles(context).size)
  }

  @Test
  fun `verify shelf item edit archive restore and active isolation`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = AppsSyncRepository(
      context = context,
      appDao = db.appDao(),
      folderDao = db.folderDao(),
      folderMemberDao = db.folderMemberDao(),
      homeDao = db.homeDao(),
      shelfDao = db.shelfDao()
    )

    repo.addShelfItem(title = "Shader Links", content = "Initial draft", url = "https://shadertoy.com", pinned = true)
    val activeInitial = repo.shelfItems.first()
    assertEquals(1, activeInitial.size)
    val created = activeInitial.first()
    assertEquals("Shader Links", created.title)
    assertTrue(created.isPinned)

    // Edit note inline
    repo.updateShelfItem(created, title = "Raymarch Notes", content = "SDF blending math", url = "https://iquilezles.org")
    val edited = repo.shelfItems.first().first()
    assertEquals("Raymarch Notes", edited.title)
    assertEquals("SDF blending math", edited.content)
    assertEquals("https://iquilezles.org", edited.url)
    assertTrue(edited.isPinned)

    // Archive hides it from active shelf and reveals it in archive flow
    repo.archiveShelfItem(edited.shelfId)
    assertEquals(0, repo.shelfItems.first().size)
    val archived = repo.archivedShelfItems.first()
    assertEquals(1, archived.size)
    assertEquals(edited.shelfId, archived.first().shelfId)

    // Restore brings it back to active shelf
    repo.unarchiveShelfItem(edited.shelfId)
    assertEquals(0, repo.archivedShelfItems.first().size)
    assertEquals(1, repo.shelfItems.first().size)
    assertEquals("Raymarch Notes", repo.shelfItems.first().first().title)

    // Delete removes permanently
    repo.deleteShelfItem(edited.shelfId)
    assertEquals(0, repo.shelfItems.first().size)
    assertEquals(0, repo.archivedShelfItems.first().size)
  }

  @Test
  fun `verify home page rename blank fallback length clamp and backup round trip`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = AppsSyncRepository(
      context = context,
      appDao = db.appDao(),
      folderDao = db.folderDao(),
      folderMemberDao = db.folderMemberDao(),
      homeDao = db.homeDao(),
      shelfDao = db.shelfDao()
    )

    val pageId = repo.addPage("Initial")
    repo.renamePage(pageId, "  Work Ops  ")
    assertEquals("Work Ops", repo.homePages.first().first { it.pageId == pageId }.label)

    // Blank name falls back cleanly to Page N
    repo.renamePage(pageId, "   ")
    assertEquals("Page 1", repo.homePages.first().first { it.pageId == pageId }.label)

    // Long name clamps to 24 characters
    repo.renamePage(pageId, "Command Center Tactical Dashboard Extended")
    val clamped = repo.homePages.first().first { it.pageId == pageId }.label
    assertEquals(24, clamped?.length)

    // Backup preserves custom page label
    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = repo.homePages.first(),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = GridConfig(),
      themePresetId = "amber_terminal"
    )
    val parsed = BackupManager.parseBackup(json)
    assertEquals(clamped, parsed.pages.first { it.pageId == pageId }.label)
  }

  @Test
  fun `verify folder add apps picker defaults to unsorted and supports include filed opt in`() {
    val unsortedAlpha = AppEntry("a/act/0", "a", "act", label = "Alpha", labelLower = "alpha", notes = "mystery note")
    val unsortedBeta = AppEntry("b/act/0", "b", "act", label = "Beta", labelLower = "beta", searchAliases = "radar")
    val filedOther = AppEntry("c/act/0", "c", "act", label = "Gamma", labelLower = "gamma", folderId = "f_other", isEvictedFromMainDrawer = true)
    val alreadyInside = AppEntry("d/act/0", "d", "act", label = "Delta", labelLower = "delta", folderId = "f_target", isEvictedFromMainDrawer = true)
    val hiddenApp = AppEntry("e/act/0", "e", "act", label = "Vaulted", labelLower = "vaulted", isHidden = true)

    val all = listOf(filedOther, unsortedBeta, hiddenApp, alreadyInside, unsortedAlpha)
    val existingKeys = setOf("d/act/0")

    // Default mode: Unsorted only, excludes hidden & existing folder members
    val defaultCandidates = filterAddAppsCandidates(
      allApps = all,
      existingMemberKeys = existingKeys,
      includeAlreadyFiled = false,
      query = ""
    )
    assertEquals(listOf("a/act/0", "b/act/0"), defaultCandidates.map { it.componentKey })

    // Opt-in include already-filed: unsorted still sorted ahead of already-filed
    val withFiled = filterAddAppsCandidates(
      allApps = all,
      existingMemberKeys = existingKeys,
      includeAlreadyFiled = true,
      query = ""
    )
    assertEquals(listOf("a/act/0", "b/act/0", "c/act/0"), withFiled.map { it.componentKey })

    // Search matches personal notes & search aliases
    val aliasMatch = filterAddAppsCandidates(all, existingKeys, includeAlreadyFiled = false, query = "radar")
    assertEquals(listOf("b/act/0"), aliasMatch.map { it.componentKey })
    val noteMatch = filterAddAppsCandidates(all, existingKeys, includeAlreadyFiled = false, query = "mystery")
    assertEquals(listOf("a/act/0"), noteMatch.map { it.componentKey })
  }

  @Test
  fun `verify persistent multi step undo stack serialization cap and round trip`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    UndoHistoryManager.clearStack(context)

    val moveAction = UndoAction.AppsMoved(
      previousStates = listOf("a/act/0" to null, "b/act/0" to "f_old"),
      description = "Filed 2 items into Tools"
    )
    val deletedFolder = FolderEntity(
      folderId = "f_del",
      name = "Chaos Archive",
      accentColorHex = "#E86A33",
      backgroundColorHex = "#111214",
      coverMode = "SYMBOL",
      coverSymbol = "STAR",
      isLocked = true
    )
    val deletedHomeItem = HomeItemEntity(
      itemId = "hi_1",
      pageId = "p0",
      itemType = "FOLDER",
      refId = "f_del",
      gridRow = 2,
      gridCol = 3,
      rowSpan = 1,
      colSpan = 1,
      customLabel = "Archive"
    )
    val folderAction = UndoAction.FolderDeleted(
      folder = deletedFolder,
      previousAppKeys = listOf("x/act/0", "y/act/0"),
      previousHomeItems = listOf(deletedHomeItem)
    )

    // Save & reload round-trip preserves order, nulls, folder metadata, and home placements
    val initialStack = listOf(moveAction, folderAction)
    UndoHistoryManager.saveStack(context, initialStack)
    val reloaded = UndoHistoryManager.loadStack(context)
    assertEquals(2, reloaded.size)
    val rMove = reloaded[0] as UndoAction.AppsMoved
    assertEquals("Filed 2 items into Tools", rMove.description)
    assertEquals(listOf("a/act/0" to null, "b/act/0" to "f_old"), rMove.previousStates)
    val rFolder = reloaded[1] as UndoAction.FolderDeleted
    assertEquals("Chaos Archive", rFolder.folder.name)
    assertEquals("#E86A33", rFolder.folder.accentColorHex)
    assertTrue(rFolder.folder.isLocked)
    assertEquals(listOf("x/act/0", "y/act/0"), rFolder.previousAppKeys)
    assertEquals(1, rFolder.previousHomeItems.size)
    assertEquals("Archive", rFolder.previousHomeItems.first().customLabel)

    // Cap enforcement keeps only the most recent MAX_HISTORY_SIZE steps
    var bigStack = emptyList<UndoAction>()
    for (i in 1..30) {
      bigStack = UndoHistoryManager.pushToStack(
        bigStack,
        UndoAction.AppsMoved(listOf("k$i/act/0" to null), "Step $i")
      )
    }
    assertEquals(UndoHistoryManager.MAX_HISTORY_SIZE, bigStack.size)
    assertEquals("Step 6", bigStack.first().summary)
    assertEquals("Step 30", bigStack.last().summary)

    UndoHistoryManager.clearStack(context)
    assertTrue(UndoHistoryManager.loadStack(context).isEmpty())
  }

  @Test
  fun `verify custom font validation naming and search keyboard preference round trip`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. Header signature validation accepts TTF/OTF/TTC and rejects arbitrary files
    assertTrue(CustomFontStorage.isValidFontHeader(byteArrayOf(0x00, 0x01, 0x00, 0x00)))
    assertTrue(CustomFontStorage.isValidFontHeader("OTTO".toByteArray()))
    assertTrue(CustomFontStorage.isValidFontHeader("true".toByteArray()))
    assertTrue(CustomFontStorage.isValidFontHeader("ttcf".toByteArray()))
    assertFalse(CustomFontStorage.isValidFontHeader("PNG!".toByteArray()))
    assertFalse(CustomFontStorage.isValidFontHeader(byteArrayOf(0x00, 0x01)))

    // 2. Safe filename sanitization & friendly display name extraction
    val sanitized = CustomFontStorage.sanitizeFontFileName("My Chaos Font (Bold)!.otf", "TITLE")
    assertTrue(sanitized.startsWith("title__"))
    assertTrue(sanitized.endsWith(".otf"))
    assertEquals("My Chaos Font Bold", CustomFontStorage.displayFontName("/data/custom_fonts/$sanitized"))
    assertNull(CustomFontStorage.displayFontName(null))

    // 3. Invalid font path fails gracefully without crashing
    assertNull(CustomFontStorage.loadCustomFontFamily("/nonexistent/path/font.ttf"))

    // 4. SettingsDataStore persists custom font paths + autoFocusSearchKeyboard
    val settings = SettingsDataStore(context)
    val cfg = GridConfig(
      autoFocusSearchKeyboard = true,
      customTitleFontPath = "/data/custom_fonts/title__display.ttf",
      customLabelFontPath = "/data/custom_fonts/label__body.otf"
    )
    settings.updateGridConfig(cfg)
    val loaded = settings.gridConfigFlow.first()
    assertTrue(loaded.autoFocusSearchKeyboard)
    assertEquals("/data/custom_fonts/title__display.ttf", loaded.customTitleFontPath)
    assertEquals("/data/custom_fonts/label__body.otf", loaded.customLabelFontPath)

    // 5. Backup preserves autoFocusSearchKeyboard flag
    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = loaded,
      themePresetId = "void_black"
    )
    val parsed = BackupManager.parseBackup(json)
    assertEquals(true, parsed.gridConfig?.autoFocusSearchKeyboard)
  }

  @Test
  fun `verify calendar agenda formatter weather parsers and dashboard card persistence`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. New DashboardCardType entries resolve cleanly
    assertEquals(DashboardCardType.CALENDAR, DashboardCardType.fromItemType("DASHBOARD_CALENDAR"))
    assertEquals(DashboardCardType.WEATHER, DashboardCardType.fromItemType("DASHBOARD_WEATHER"))

    // 2. CalendarAgendaReader formatting for today all-day and tomorrow timed events
    val cal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.DECEMBER, 18, 9, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val nowMs = cal.timeInMillis
    val allDayToday = CalendarEventItem(1L, "Ship Day", nowMs, nowMs + 3600_000L, allDay = true)
    assertEquals("TODAY • ALL DAY", CalendarAgendaReader.formatEventWhen(allDayToday, nowMs, use12Hour = true))

    val tmrwCal = java.util.Calendar.getInstance().apply {
      timeInMillis = nowMs
      add(java.util.Calendar.DAY_OF_YEAR, 1)
      set(java.util.Calendar.HOUR_OF_DAY, 14)
      set(java.util.Calendar.MINUTE, 30)
    }
    val tmrwEvent = CalendarEventItem(2L, "Design Sync", tmrwCal.timeInMillis, tmrwCal.timeInMillis + 1800_000L, allDay = false)
    assertEquals("TMRW • 14:30", CalendarAgendaReader.formatEventWhen(tmrwEvent, nowMs, use12Hour = false))

    // 3. Open-Meteo WMO code & JSON parsers
    assertEquals("Clear", WeatherClient.describeWmoCode(0))
    assertEquals("Rain", WeatherClient.describeWmoCode(63))
    assertEquals("Thunderstorm", WeatherClient.describeWmoCode(95))

    val geoJson = """
      {"results":[{"name":"Denver","admin1":"Colorado","country_code":"US","latitude":39.7392,"longitude":-104.9903}]}
    """.trimIndent()
    val cities = WeatherClient.parseGeocodingResponse(geoJson)
    assertEquals(1, cities.size)
    assertEquals("Denver, Colorado, US", cities[0].displayName)
    assertEquals(39.7392, cities[0].latitude, 0.0001)

    val forecastJson = """
      {
        "current": {"temperature_2m": 67.6, "apparent_temperature": 65.2, "relative_humidity_2m": 41, "wind_speed_10m": 8.4, "weather_code": 2},
        "daily": {"temperature_2m_max": [72.1], "temperature_2m_min": [44.8]}
      }
    """.trimIndent()
    val snap = WeatherClient.parseForecastResponse(forecastJson, "Denver, Colorado, US", 39.7392, -104.9903, isFahrenheit = true)
    assertEquals(68, snap?.temperature)
    assertEquals(65, snap?.feelsLike)
    assertEquals(72, snap?.high)
    assertEquals(45, snap?.low)
    assertEquals(41, snap?.humidityPercent)
    assertEquals(8, snap?.windSpeed)
    assertEquals("Partly Cloudy", snap?.conditionLabel)
    assertEquals("°F", snap?.unitSymbol)

    // 4. DataStore + BackupManager round-trip for weather settings
    val settings = SettingsDataStore(context)
    val cfg = GridConfig(
      weatherCityLabel = "Denver, Colorado, US",
      weatherLat = 39.7392,
      weatherLon = -104.9903,
      weatherUseFahrenheit = false
    )
    settings.updateGridConfig(cfg)
    val loaded = settings.gridConfigFlow.first()
    assertEquals("Denver, Colorado, US", loaded.weatherCityLabel)
    assertEquals(39.7392, loaded.weatherLat ?: 0.0, 0.0001)
    assertEquals(-104.9903, loaded.weatherLon ?: 0.0, 0.0001)
    assertFalse(loaded.weatherUseFahrenheit)

    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = loaded,
      themePresetId = "void_black"
    )
    val parsed = BackupManager.parseBackup(json)
    assertEquals("Denver, Colorado, US", parsed.gridConfig?.weatherCityLabel)
    assertEquals(false, parsed.gridConfig?.weatherUseFahrenheit)
  }

  @Test
  fun `verify quicktheme extraction page moods blitz suggestions edge rail and backup`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. Quicktheme pixel extraction
    val fallback = QuickthemeExtractor.extractPaletteFromPixels(intArrayOf())
    assertEquals("#981518", fallback.accentHex)

    val cyanPixels = IntArray(40) { 0xFF00BCD4.toInt() }
    val cyanPalette = QuickthemeExtractor.extractPaletteFromPixels(cyanPixels)
    assertTrue(cyanPalette.accentHex.startsWith("#"))
    val accCyan = android.graphics.Color.parseColor(cyanPalette.accentHex)
    assertTrue(android.graphics.Color.blue(accCyan) > android.graphics.Color.red(accCyan))

    val crimsonPixels = IntArray(40) { 0xFFD32F2F.toInt() }
    val crimsonPalette = QuickthemeExtractor.extractPaletteFromPixels(crimsonPixels)
    val accRed = android.graphics.Color.parseColor(crimsonPalette.accentHex)
    assertTrue(android.graphics.Color.red(accRed) > android.graphics.Color.blue(accRed))

    // 2. Per-Page Moods JSON encode/decode + clamping + empty stripping
    val moodsEncoded = encodePageMoods(
      mapOf(
        "p0" to PageMood(accentHex = "#E86A33", dimAlpha = 0.4f),
        "p1" to PageMood(accentHex = "#38BDF8", dimAlpha = 1.5f),
        "empty" to PageMood(accentHex = null, dimAlpha = null)
      )
    )
    val moodsDecoded = decodePageMoods(moodsEncoded)
    assertEquals(2, moodsDecoded.size)
    assertEquals("#E86A33", moodsDecoded["p0"]?.accentHex)
    assertEquals(0.4f, moodsDecoded["p0"]?.dimAlpha ?: 0f, 0.001f)
    assertEquals(0.85f, moodsDecoded["p1"]?.dimAlpha ?: 0f, 0.001f)
    assertNull(moodsDecoded["empty"])

    // 3. SettingsDataStore + BackupManager round-trip
    val settings = SettingsDataStore(context)
    val customGrid = GridConfig(
      pageMoodsJson = moodsEncoded,
      showDrawerFolderTabs = false,
      enableEdgePanels = false
    )
    settings.updateGridConfig(customGrid)
    val loaded = settings.gridConfigFlow.first()
    assertEquals(moodsEncoded, loaded.pageMoodsJson)
    assertFalse(loaded.showDrawerFolderTabs)
    assertFalse(loaded.enableEdgePanels)

    val backupJson = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = loaded,
      themePresetId = "void_black"
    )
    val parsed = BackupManager.parseBackup(backupJson)
    assertEquals(moodsEncoded, parsed.gridConfig?.pageMoodsJson)
    assertEquals(false, parsed.gridConfig?.showDrawerFolderTabs)
    assertEquals(false, parsed.gridConfig?.enableEdgePanels)

    // 4. Speed-Sort Blitz suggestions helper
    val spotify = AppEntry("com.spotify/a/0", "com.spotify", "a", label = "Spotify", labelLower = "spotify")
    val existingMedia = FolderEntity(folderId = "f_media", name = "Media & Audio")
    val existingWork = FolderEntity(folderId = "f_work", name = "Work")
    val existingNotes = FolderEntity(folderId = "f_notes", name = "Notes")
    val matchedSuggestions = buildBlitzFolderSuggestions(spotify, listOf(existingWork, existingMedia, existingNotes))
    assertEquals("f_media", matchedSuggestions.first().folderId)
    assertTrue(matchedSuggestions.first().isSmartSuggestion)

    val createdSuggestions = buildBlitzFolderSuggestions(spotify, listOf(existingWork))
    assertNull(createdSuggestions.first().folderId)
    assertEquals("Media & Audio", createdSuggestions.first().label)
    assertTrue(createdSuggestions.first().isSmartSuggestion)

    // 5. Edge Quickdrawer A-Z grouping helpers
    val railApps = listOf(
      AppEntry("1", "p1", "a", label = "9GAG", labelLower = "9gag"),
      AppEntry("2", "p2", "a", label = "Alpha", labelLower = "alpha"),
      AppEntry("3", "p3", "a", label = "Apex", labelLower = "apex"),
      AppEntry("4", "p4", "a", label = "Zoom", labelLower = "zoom")
    )
    assertEquals(listOf('A', 'Z', '#'), orderedEdgeLetters(railApps))
    val idxMap = buildEdgeLetterIndexMap(railApps)
    assertEquals(0, idxMap['#'])
    assertEquals(1, idxMap['A'])
    assertEquals(3, idxMap['Z'])
  }

  @Test
  fun `verify dual core ai engine openrouter models and settings persistence`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. Verify OpenRouter Free models catalog & fallback routing
    val freeModels = OpenRouterClient.FREE_MODELS
    assertTrue(freeModels.isNotEmpty())
    assertEquals(OpenRouterClient.AUTO_FREE_ROUTER, freeModels.first().id)
    freeModels.forEach { model ->
      assertTrue(
        "Model ${model.id} must be openrouter/free or end with :free",
        model.id == OpenRouterClient.AUTO_FREE_ROUTER || model.id.endsWith(":free")
      )
      assertTrue("Model ${model.id} must have display name", model.displayName.isNotBlank())
      assertTrue("Model ${model.id} must have description", model.description.isNotBlank())
    }
    assertEquals(
      OpenRouterClient.AUTO_FREE_ROUTER,
      OpenRouterClient.normalizeModelId("meta-llama/llama-3.3-70b-instruct:free")
    )
    assertTrue(
      OpenRouterClient.buildCandidateModels("mistralai/mistral-7b-instruct:free")
        .contains(OpenRouterClient.AUTO_FREE_ROUTER)
    )
    assertTrue(
      OpenRouterClient.isRetryableModelError(
        403,
        "This model is unavailable for free. The paid version is available now"
      )
    )
    assertFalse(OpenRouterClient.isRetryableModelError(401, "Invalid API key"))
    assertTrue(OpenRouterClient.isJsonFormatUnsupported("Model does not support response_format"))
    val liveParsed = OpenRouterClient.parseLiveFreeModels(
      """{"data":[
        {"id":"meta-llama/llama-3.3-70b-instruct:free","pricing":{"prompt":"0","completion":"0"}},
        {"id":"vendor/active-model:free","pricing":{"prompt":"0","completion":"0"}},
        {"id":"vendor/paid-model","pricing":{"prompt":"0.001","completion":"0.002"}}
      ]}"""
    )
    assertEquals(listOf("vendor/active-model:free"), liveParsed)

    // 2. Verify ChaosAiEngine cleanJsonFences logic
    val engine = ChaosAiEngine()
    val fencedJson = "```json\n{\"title\":\"Cyberpunk Neon\",\"accentHex\":\"#FF1493\"}\n```"
    val cleaned = engine.cleanJsonFences(fencedJson)
    assertEquals("{\"title\":\"Cyberpunk Neon\",\"accentHex\":\"#FF1493\"}", cleaned)

    val preambledArray = "Here is the requested output:\n```\n[{\"folderName\":\"Social\"}]\n```\nHope this helps!"
    val cleanedArray = engine.cleanJsonFences(preambledArray)
    assertEquals("[{\"folderName\":\"Social\"}]", cleanedArray)

    // 3. Verify SettingsDataStore AI preferences persistence
    val settingsDataStore = SettingsDataStore(context)
    val customAiConfig = GridConfig(
      enableAiFeatures = true,
      aiProviderMode = "OPENROUTER_ONLY",
      openRouterApiKey = "sk-or-test-key-12345",
      openRouterModelId = "mistralai/mistral-7b-instruct:free"
    )
    settingsDataStore.updateGridConfig(customAiConfig)
    val loaded = settingsDataStore.gridConfigFlow.first()
    assertTrue(loaded.enableAiFeatures)
    assertEquals("OPENROUTER_ONLY", loaded.aiProviderMode)
    assertEquals("sk-or-test-key-12345", loaded.openRouterApiKey)
    assertEquals("mistralai/mistral-7b-instruct:free", loaded.openRouterModelId)

    // 4. Verify BackupManager strips API keys by default and preserves them only with includeSecrets=true
    val safeBackupJson = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = loaded,
      themePresetId = "void_black"
    )
    val safeParsed = BackupManager.parseBackup(safeBackupJson)
    assertNotNull(safeParsed.gridConfig)
    assertEquals(true, safeParsed.gridConfig?.enableAiFeatures)
    assertEquals("OPENROUTER_ONLY", safeParsed.gridConfig?.aiProviderMode)
    assertEquals("", safeParsed.gridConfig?.openRouterApiKey)
    assertEquals("mistralai/mistral-7b-instruct:free", safeParsed.gridConfig?.openRouterModelId)

    val backupWithSecretsJson = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = loaded,
      themePresetId = "void_black",
      includeSecrets = true
    )
    val parsed = BackupManager.parseBackup(backupWithSecretsJson)
    assertEquals("sk-or-test-key-12345", parsed.gridConfig?.openRouterApiKey)
  }

  @Test
  fun `verify ai advanced parsers and extended page mood persistence`() {
    // 1. Command bar parser filters unknown actionIds and keeps preferFreeform flag
    val cmdJson = """
      {
        "summary": "Budgeting apps & terminal split",
        "matchedApps": [
          {"componentKey": "com.termux/a/0", "reason": "Matches terminal request", "preferFreeform": true},
          {"componentKey": "", "reason": "Should be dropped"}
        ],
        "matchedFolders": [
          {"folderId": "f_work", "reason": "Work apps"}
        ],
        "suggestedActions": [
          {"actionId": "open_blitz_sort", "label": "Start Blitz", "detail": "Triage unsorted"},
          {"actionId": "DELETE_EVERYTHING", "label": "Nope"}
        ]
      }
    """.trimIndent()
    val cmdResult = ChaosAiAdvancedParsers.parseCommandResult(cmdJson, "Gemini Free")
    assertEquals("Budgeting apps & terminal split", cmdResult.summary)
    assertEquals(1, cmdResult.matchedApps.size)
    assertTrue(cmdResult.matchedApps.first().preferFreeform)
    assertEquals("com.termux/a/0", cmdResult.matchedApps.first().componentKey)
    assertEquals(1, cmdResult.matchedFolders.size)
    assertEquals(1, cmdResult.suggestedActions.size)
    assertEquals("OPEN_BLITZ_SORT", cmdResult.suggestedActions.first().actionId)

    // 2. Candidate app selection prioritizes notes/aliases/tags and caps size
    val candidateApps = listOf(
      AppEntry("a1", "com.alpha", "a", label = "Alpha", labelLower = "alpha"),
      AppEntry("a2", "com.beta", "a", label = "Beta", labelLower = "beta"),
      AppEntry("a3", "com.gamma", "a", label = "Money Tracker", labelLower = "money tracker", notes = "green budgeting app"),
      AppEntry("a4", "com.delta", "a", label = "Delta", labelLower = "delta", searchAliases = "budget, finance")
    )
    val selected = ChaosAiAdvancedParsers.selectCandidateAppsForCommand("green budgeting app", candidateApps, maxCount = 2)
    assertEquals(2, selected.size)
    assertEquals("a3", selected.first().componentKey)

    // 3. Shelf digest hydrates missing URL/title from source shelf items and drops URL-less promos
    val sourceShelf = listOf(
      ShelfItemEntity(shelfId = "s1", title = "Shader Docs", content = "Bookmark", url = "https://shader.dev"),
      ShelfItemEntity(shelfId = "s2", title = "Plain Note", content = "Buy groceries", url = null)
    )
    val digestJson = """
      {
        "headline": "Graphics & Errands",
        "themes": ["Shaders", "Errands"],
        "actionBullets": ["Read shader docs", "Buy groceries"],
        "linkPromotions": [
          {"shelfId": "s1", "title": "", "url": "", "suggestedFolder": "Dev", "reason": "Reference"},
          {"shelfId": "s2", "title": "Plain Note", "url": "", "suggestedFolder": "Misc", "reason": "No link"}
        ],
        "folderIdeas": ["Graphics"]
      }
    """.trimIndent()
    val digest = ChaosAiAdvancedParsers.parseShelfDigest(digestJson, sourceShelf, "OpenRouter Free")
    assertEquals("Graphics & Errands", digest.headline)
    assertEquals(1, digest.linkPromotions.size)
    assertEquals("https://shader.dev", digest.linkPromotions.first().url)
    assertEquals("Shader Docs", digest.linkPromotions.first().title)

    // 4. Page mood plan normalizes invalid hex/vibes and clamps dimAlpha
    val moodJson = """
      {
        "moodTitle": "Cozy Terminal",
        "accentHex": "not-a-color",
        "dimAlpha": 1.8,
        "labelVibe": "INVALID_STYLE",
        "iconVibe": "tactical_frame",
        "summary": "Calm dark amber framing"
      }
    """.trimIndent()
    val moodPlan = ChaosAiAdvancedParsers.parsePageMoodPlan(moodJson, "cozy coding", "Gemini Free")
    assertEquals("#38BDF8", moodPlan.accentHex)
    assertEquals(0.75f, moodPlan.dimAlpha, 0.001f)
    assertEquals("DEFAULT", moodPlan.labelVibe)
    assertEquals("TACTICAL_FRAME", moodPlan.iconVibe)

    // 5. Extended PageMood JSON round-trip and legacy backwards compatibility
    val encoded = encodePageMoods(
      mapOf(
        "p0" to moodPlan.toPageMood(),
        "p1" to PageMood(accentHex = "#FF3366", dimAlpha = 0.4f)
      )
    )
    val decoded = decodePageMoods(encoded)
    assertEquals("Cozy Terminal", decoded["p0"]?.moodTitle)
    assertEquals("TACTICAL_FRAME", decoded["p0"]?.iconVibe)
    assertEquals("Calm dark amber framing", decoded["p0"]?.summary)
    assertEquals("#FF3366", decoded["p1"]?.accentHex)
    assertNull(decoded["p1"]?.moodTitle)

    val legacyDecoded = decodePageMoods("""{"p2":{"accentHex":"#10B981","dimAlpha":0.2}}""")
    assertEquals("#10B981", legacyDecoded["p2"]?.accentHex)
    assertEquals(0.2f, legacyDecoded["p2"]?.dimAlpha ?: 0f, 0.001f)
    assertNull(legacyDecoded["p2"]?.labelVibe)
    assertFalse(legacyDecoded["p2"]?.enableWidgetStacks ?: true)
    assertNull(legacyDecoded["p2"]?.pageIndicatorStyle)
  }

  @Test
  fun `verify widget stack helper and per page controls persistence`() {
    // 1. Default single-card fallback when metadata is null or unrelated
    assertEquals(listOf("CLOCK"), WidgetStackHelper.decodeStack("CLOCK", null))
    assertEquals(listOf("DASHBOARD_WEATHER"), WidgetStackHelper.decodeStack("DASHBOARD_WEATHER", "legacy_badge"))
    assertTrue(WidgetStackHelper.decodeStack("APP", null).isEmpty())

    // 2. Encode drops invalid entries, deduplicates, caps at 5, and returns null for single item
    assertNull(WidgetStackHelper.encodeStack(listOf("CLOCK")))
    val encoded = WidgetStackHelper.encodeStack(
      listOf(
        "clock",
        "DASHBOARD_WEATHER",
        "CLOCK",
        "NOT_A_CARD",
        "DASHBOARD_CALENDAR",
        "DASHBOARD_FOCUS",
        "DASHBOARD_MEDIA",
        "DASHBOARD_RSS"
      )
    )
    assertNotNull(encoded)
    val decoded = WidgetStackHelper.decodeStack("CLOCK", encoded)
    assertEquals(
      listOf("CLOCK", "DASHBOARD_WEATHER", "DASHBOARD_CALENDAR", "DASHBOARD_FOCUS", "DASHBOARD_MEDIA"),
      decoded
    )
    assertEquals(WidgetStackHelper.MAX_STACK_SIZE, decoded.size)
    assertEquals("WX", WidgetStackHelper.shortLabelFor("DASHBOARD_WEATHER"))
    assertEquals("Local Weather", WidgetStackHelper.labelFor("DASHBOARD_WEATHER"))

    // 3. Per-page stacks & indicator style persist cleanly without accent/dim set
    val encodedMoods = encodePageMoods(
      mapOf(
        "cmd" to PageMood(enableWidgetStacks = true, pageIndicatorStyle = PageIndicatorStyle.SCRUB_BAR.id),
        "focus" to PageMood(enableWidgetStacks = false, pageIndicatorStyle = PageIndicatorStyle.NAMED_PILL.id),
        "dots_only" to PageMood(enableWidgetStacks = false, pageIndicatorStyle = PageIndicatorStyle.DOTS.id)
      )
    )
    val decodedMoods = decodePageMoods(encodedMoods)
    assertEquals(true, decodedMoods["cmd"]?.enableWidgetStacks)
    assertEquals("SCRUB_BAR", decodedMoods["cmd"]?.pageIndicatorStyle)
    assertEquals(false, decodedMoods["focus"]?.enableWidgetStacks)
    assertEquals("NAMED_PILL", decodedMoods["focus"]?.pageIndicatorStyle)
    assertNull(decodedMoods["dots_only"])
  }

  @Test
  fun `verify icon pack studio compatibility helpers`() {
    assertTrue(IconPackManager.isIconPackStudioExportPackage("ginlemon.iconpackstudio.exported"))
    assertTrue(IconPackManager.isIconPackStudioExportPackage("ginlemon.iconpackstudio.exported.custom"))
    assertFalse(IconPackManager.isIconPackStudioExportPackage("ginlemon.iconpackstudio"))
    assertFalse(IconPackManager.isIconPackStudioExportPackage("com.novalauncher.theme"))

    assertEquals("ic_custom_icon", IconPackManager.normalizeDrawableName("ic_custom_icon.png"))
    assertEquals("ic_custom_icon", IconPackManager.normalizeDrawableName("drawable/ic_custom_icon.webp"))

    val ipsStyleXml = """
      <resources>
        <iconback img1="back_tile.png" img2="back_alt.webp" />
        <iconmask img1="mask_shape.png" />
        <iconupon img1="upon_gloss.png" />
        <scale factor="0.82" />
        <item component="ComponentInfo{ com.example.app/com.example.app.MainActivity }" drawable="ic_example_app.png" />
        <item component="ComponentInfo{org.mozilla.firefox/org.mozilla.fenix.HomeActivity}" drawable="ic_firefox.webp" />
      </resources>
    """.trimIndent()

    val parsed = IconPackManager.parseAppFilterXml(ipsStyleXml)
    assertEquals("ic_example_app", parsed.componentMap["com.example.app/com.example.app.MainActivity"])
    assertEquals("ic_firefox", parsed.packageFallbackMap["org.mozilla.firefox"])
    assertEquals(listOf("back_tile", "back_alt"), parsed.iconBacks)
    assertEquals("mask_shape", parsed.iconMask)
    assertEquals("upon_gloss", parsed.iconUpon)
    assertEquals(0.82f, parsed.scale, 0.001f)
  }

  @Test
  fun `verify chaos labs search tools dust radar ai verdicts and backup round trip`() = runBlocking {
    // 1. Quick-note capture with URL extraction & disabled toggle
    val notePlain = CommandSearchHelper.evaluateInstantCommand("> pick up espresso beans")
    assertNotNull(notePlain)
    assertEquals(CommandResultKind.QUICK_NOTE, notePlain!!.kind)
    assertEquals("pick up espresso beans", notePlain.answerText)
    assertNull(notePlain.extractedUrl)

    val noteWithUrl = CommandSearchHelper.evaluateInstantCommand("shelf: read later https://example.com/guide.")
    assertNotNull(noteWithUrl)
    assertEquals(CommandResultKind.QUICK_NOTE, noteWithUrl!!.kind)
    assertEquals("https://example.com/guide", noteWithUrl.extractedUrl)
    assertEquals("read later", noteWithUrl.answerText)

    val noteDisabled = CommandSearchHelper.evaluateInstantCommand("note: ignored", enableQuickNote = false)
    assertNull(noteDisabled)

    // 2. Extra offline search utilities: Volume, Speed, Tip/Split, Random
    val vol = CommandSearchHelper.evaluateInstantCommand("2 cups to ml")
    assertNotNull(vol)
    assertEquals(CommandResultKind.UNIT_CONVERSION, vol!!.kind)
    assertTrue(vol.answerText.contains("ml"))
    assertNull(CommandSearchHelper.evaluateInstantCommand("2 cups to ml", enableExtraTools = false))

    val speed = CommandSearchHelper.evaluateInstantCommand("60 mph to kmh")
    assertNotNull(speed)
    assertEquals(CommandResultKind.UNIT_CONVERSION, speed!!.kind)
    assertTrue(speed.answerText.contains("96.56"))

    val tipSplit = CommandSearchHelper.evaluateInstantCommand("20% tip on 100 / 4")
    assertNotNull(tipSplit)
    assertEquals(CommandResultKind.TIP_SPLIT, tipSplit!!.kind)
    assertTrue(tipSplit.answerText.contains("30"))

    val diceA = CommandSearchHelper.evaluateInstantCommand("roll 2d6+3", randomSeed = 42)
    val diceB = CommandSearchHelper.evaluateInstantCommand("roll 2d6+3", randomSeed = 42)
    assertNotNull(diceA)
    assertEquals(CommandResultKind.RANDOM, diceA!!.kind)
    assertEquals(diceA.answerText, diceB!!.answerText)
    val coin = CommandSearchHelper.evaluateInstantCommand("flip a coin", randomSeed = 7)
    assertNotNull(coin)
    assertEquals(CommandResultKind.RANDOM, coin!!.kind)
    assertTrue(coin.answerText == "HEADS" || coin.answerText == "TAILS")
    val randRange = CommandSearchHelper.evaluateInstantCommand("rand 10..20", randomSeed = 9)
    assertNotNull(randRange)
    val randVal = randRange!!.copyValue.toInt()
    assertTrue(randVal in 10..20)
    assertNull(CommandSearchHelper.evaluateInstantCommand("roll d20", enableExtraTools = false))

    // 3. Dust Collector Radar filtering, sorting, and #kept tagging
    val nowMs = 1_700_000_000_000L
    val dayMs = 86_400_000L
    val dustyOld = AppEntry(
      componentKey = "com.old/Main",
      packageName = "com.old",
      activityName = "Main",
      label = "Old Unused",
      labelLower = "old unused",
      lastInstalledAt = nowMs - 95 * dayMs,
      usageCount = 0
    )
    val dustyRecent = AppEntry(
      componentKey = "com.recent/Main",
      packageName = "com.recent",
      activityName = "Main",
      label = "Recent Unused",
      labelLower = "recent unused",
      lastInstalledAt = nowMs - 35 * dayMs,
      usageCount = 0
    )
    val fresh = dustyRecent.copy(componentKey = "com.fresh/Main", lastInstalledAt = nowMs - 5 * dayMs)
    val usedLegacy = dustyOld.copy(componentKey = "com.used/Main", usageCount = 3, lastLaunchedAt = 0L)
    val staleOpened = dustyOld.copy(
      componentKey = "com.stale/Main",
      usageCount = 2,
      lastLaunchedAt = nowMs - 50 * dayMs
    )
    val recentOpened = dustyOld.copy(
      componentKey = "com.active/Main",
      usageCount = 2,
      lastLaunchedAt = nowMs - 4 * dayMs
    )
    val hidden = dustyOld.copy(componentKey = "com.hidden/Main", isHidden = true)
    val fav = dustyOld.copy(componentKey = "com.fav/Main", isFavorite = true)
    val web = dustyOld.copy(componentKey = "com.web/Main", webUrl = "https://example.com")
    val kept = dustyOld.copy(componentKey = "com.kept/Main", customTags = "utility, #kept")

    val dusty = DustCollectorHelper.findDustyApps(
      allApps = listOf(dustyRecent, fresh, usedLegacy, staleOpened, recentOpened, hidden, fav, web, kept, dustyOld),
      daysThreshold = 30,
      nowMs = nowMs
    )
    assertEquals(listOf("com.old/Main", "com.stale/Main", "com.recent/Main"), dusty.map { it.app.componentKey })
    assertEquals("3mo unused", dusty[0].ageLabel)
    assertEquals("50d since open", dusty[1].ageLabel)
    assertEquals("35d unused", dusty[2].ageLabel)
    assertEquals("#kept", DustCollectorHelper.appendKeptTag(null))
    assertEquals("tools, #kept", DustCollectorHelper.appendKeptTag("tools"))
    assertEquals("tools, #kept", DustCollectorHelper.appendKeptTag("tools, #kept"))

    // 4. AI dust verdicts parser
    val reportObj = ChaosAiDustParsers.parseDustReport(
      """{"verdicts":[{"componentKey":"com.old/Main","verdict":"vault","reason":"Unused game"},{"componentKey":"com.sec/Main","verdict":"UNKNOWN","reason":"Weird"},{"componentKey":"","verdict":"KEEP","reason":"Blank key"}]}""",
      "Gemini Free"
    )
    assertEquals("Gemini Free", reportObj.providerUsed)
    assertEquals(2, reportObj.verdicts.size)
    assertEquals("VAULT", reportObj.verdicts[0].verdict)
    assertEquals("ARCHIVE", reportObj.verdicts[1].verdict)

    val reportArr = ChaosAiDustParsers.parseDustReport(
      """[{"componentKey":"com.keep/Main","verdict":"KEEP","reason":"2FA token app"}]""",
      "OpenRouter"
    )
    assertEquals(1, reportArr.verdicts.size)
    assertEquals("KEEP", reportArr.verdicts[0].verdict)

    // 5. SettingsDataStore & BackupManager round-trip for Labs flags
    val context = ApplicationProvider.getApplicationContext<Context>()
    val settings = SettingsDataStore(context)
    val customGrid = GridConfig(
      labsQuickNoteCaptureEnabled = false,
      labsExtraSearchToolsEnabled = false,
      labsDustRadarEnabled = true,
      labsDustRadarDaysThreshold = 90,
      labsDustRadarAiEnabled = false
    )
    settings.updateGridConfig(customGrid)
    val loaded = settings.gridConfigFlow.first()
    assertFalse(loaded.labsQuickNoteCaptureEnabled)
    assertFalse(loaded.labsExtraSearchToolsEnabled)
    assertTrue(loaded.labsDustRadarEnabled)
    assertEquals(90, loaded.labsDustRadarDaysThreshold)
    assertFalse(loaded.labsDustRadarAiEnabled)

    val backupJson = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = listOf(HomePageEntity(pageId = "p0", pageOrder = 0, isDefaultLanding = true)),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = loaded,
      themePresetId = "void_black"
    )
    val restored = BackupManager.parseBackup(backupJson).gridConfig
    assertNotNull(restored)
    assertFalse(restored!!.labsQuickNoteCaptureEnabled)
    assertFalse(restored.labsExtraSearchToolsEnabled)
    assertTrue(restored.labsDustRadarEnabled)
    assertEquals(90, restored.labsDustRadarDaysThreshold)
    assertFalse(restored.labsDustRadarAiEnabled)

    // Verify incrementUsage records both usageCount and lastLaunchedAt in Room
    val testDb = Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      testDb.appDao().upsert(dustyOld)
      val launchedAt = nowMs - 2 * dayMs
      testDb.appDao().incrementUsage(dustyOld.componentKey, launchedAt)
      val updated = testDb.appDao().getByKey(dustyOld.componentKey)
      assertNotNull(updated)
      assertEquals(1, updated!!.usageCount)
      assertEquals(launchedAt, updated.lastLaunchedAt)
    } finally {
      testDb.close()
    }
  }

  @Test
  fun `verify code vault and prompt vault helpers parsers dao and repo configs`() = runBlocking {
    // 1. SyntaxHighlighter & CodeLanguage
    assertEquals(CodeLanguage.KOTLIN, CodeLanguage.fromId("kotlin"))
    assertEquals(CodeLanguage.PYTHON, CodeLanguage.fromId("python"))
    assertEquals(CodeLanguage.TEXT, CodeLanguage.fromId("unknown_lang"))
    val sampleCode = "fun hello() {\n    val msg = \"hi\"\n    return\n}"
    val (lines, chars) = SyntaxHighlighter.countLinesAndChars(sampleCode)
    assertEquals(4, lines)
    assertEquals(sampleCode.length, chars)
    val annotated = SyntaxHighlighter.highlight(sampleCode, CodeLanguage.KOTLIN)
    assertEquals(sampleCode, annotated.text)
    assertTrue(annotated.spanStyles.isNotEmpty())

    // 2. PromptVariableHelper
    val template = "Write a {{tone}} post about {{topic}} for {{topic}} readers using {{audience}}."
    assertEquals(listOf("tone", "topic", "audience"), PromptVariableHelper.scanVariables(template))
    val encodedVars = PromptVariableHelper.encodeVariablesJson(listOf("tone", "topic", "tone"))
    assertEquals(listOf("tone", "topic"), PromptVariableHelper.decodeVariablesJson(encodedVars))
    assertEquals(
      "Write a bold post about Kotlin for Kotlin readers using {{audience}}.",
      PromptVariableHelper.renderPrompt(template, mapOf("tone" to "bold", "topic" to "Kotlin"))
    )
    assertTrue(PromptVariableHelper.isValidJsonBody("""{"role":"system","task":"summarize"}"""))
    assertFalse(PromptVariableHelper.isValidJsonBody("not json {"))

    // 3. GitHubVaultPaths sanitization & serialization
    assertEquals("my-safe-folder", GitHubVaultPaths.sanitizeSegment("../../my/safe\\folder", "general"))
    assertEquals("general", GitHubVaultPaths.sanitizeSegment("../..", "general"))
    val snippet = CodeSnippetEntity(
      id = "12345678-abcd-ef00",
      title = "Debounce Flow",
      language = "kotlin",
      code = sampleCode,
      description = "Flow helper",
      tags = "kotlin, flow",
      folderName = "Android/Coroutines"
    )
    val snippetPath = GitHubVaultPaths.buildSnippetPath(snippet)
    assertTrue(snippetPath.startsWith("snippets/android-coroutines/debounce-flow-"))
    assertTrue(snippetPath.endsWith(".kt"))
    val snippetIndexJson = GitHubVaultPaths.serializeSnippetIndex(listOf(snippet))
    val parsedIndex = GitHubVaultPaths.parseSnippetIndex(snippetIndexJson)
    assertEquals(1, parsedIndex.size)
    assertEquals("Debounce Flow", parsedIndex[0].optString("title"))

    val prompt = PromptEntryEntity(
      id = "87654321-abcd-ef00",
      title = "Hero Shot",
      description = "Cinematic product render",
      body = "Photo of {{product}} in {{lighting}}",
      bodyFormat = "NORMAL",
      variablesJson = PromptVariableHelper.encodeVariablesJson(listOf("product", "lighting")),
      tags = "photo, studio",
      collectionName = "Midjourney/../Refs",
      promptType = "IMAGE"
    )
    val promptPath = GitHubVaultPaths.buildPromptPath(prompt)
    assertTrue(promptPath.startsWith("prompts/midjourney-refs/hero-shot-"))
    assertTrue(promptPath.endsWith(".json"))
    val promptJson = GitHubVaultPaths.serializePromptFile(prompt)
    val reparsedPrompt = GitHubVaultPaths.parsePromptFile(promptJson, promptPath, "sha123")
    assertNotNull(reparsedPrompt)
    assertEquals("Hero Shot", reparsedPrompt!!.title)
    assertEquals("IMAGE", reparsedPrompt.promptType)
    assertEquals(listOf("product", "lighting"), PromptVariableHelper.decodeVariablesJson(reparsedPrompt.variablesJson))
    assertEquals("sha123", reparsedPrompt.githubSha)
    assertFalse(reparsedPrompt.syncDirty)

    // 4. ChaosAiVaultParsers
    val codeMeta = ChaosAiVaultParsers.parseCodeMetadata(
      """{"title":"Quick Sort","description":"Sorts ints","language":"python","tags":["algo","sort"],"folderName":"Algorithms"}""",
      fallbackLang = "text",
      providerUsed = "Gemini"
    )
    assertEquals("Quick Sort", codeMeta.title)
    assertEquals("python", codeMeta.language)
    assertEquals("algo, sort", codeMeta.tags)
    assertEquals("Algorithms", codeMeta.folderName)

    val promptMeta = ChaosAiVaultParsers.parsePromptIdentity(
      """{"title":"Code Reviewer","description":"Finds bugs","promptType":"INVALID_TYPE","tags":"review, quality","collectionName":"Dev"}""",
      providerUsed = "OpenRouter"
    )
    assertEquals("TEXT", promptMeta.promptType)
    assertEquals("review, quality", promptMeta.tags)
    assertEquals("Dev", promptMeta.collectionName)

    assertEquals(CodeLanguage.POWERSHELL, CodeLanguage.fromId("ps1"))
    assertEquals(CodeLanguage.POWERSHELL, CodeLanguage.fromId("powershell"))
    assertEquals("ps1", CodeLanguage.POWERSHELL.extension)
    val psHighlighted = SyntaxHighlighter.highlight("# Count files\nGet-ChildItem", CodeLanguage.POWERSHELL)
    assertTrue(psHighlighted.spanStyles.isNotEmpty())

    val parsedFmt = ChaosAiVaultParsers.parseCodeFormatResult(
      """{"language":"powershell","code":"# List folders\nGet-ChildItem -Directory"}""",
      fallbackLang = "kotlin",
      providerUsed = "OpenRouter"
    )
    assertEquals("powershell", parsedFmt.detectedLanguage)
    assertEquals("# List folders\nGet-ChildItem -Directory", parsedFmt.formattedCode)

    val rawFallbackFmt = ChaosAiVaultParsers.parseCodeFormatResult(
      "```powershell\nGet-Process\n```",
      fallbackLang = "powershell",
      providerUsed = "OpenRouter"
    )
    assertEquals("powershell", rawFallbackFmt.detectedLanguage)
    assertEquals("Get-Process", rawFallbackFmt.formattedCode)

    // 5. Room VaultDao CRUD & sync markers
    val vaultDao = db.vaultDao()
    vaultDao.upsertSnippet(snippet)
    assertTrue(vaultDao.getDirtySnippets().any { it.id == snippet.id })
    vaultDao.markSnippetSynced(snippet.id, "sha_snip", snippetPath, 123456L)
    assertFalse(vaultDao.getSnippetById(snippet.id)!!.syncDirty)
    vaultDao.markAllSnippetsDirty()
    assertTrue(vaultDao.getSnippetById(snippet.id)!!.syncDirty)
    vaultDao.deleteSnippetById(snippet.id)
    assertNull(vaultDao.getSnippetById(snippet.id))

    vaultDao.upsertPrompt(prompt)
    assertTrue(vaultDao.getDirtyPrompts().any { it.id == prompt.id })
    vaultDao.markPromptSynced(prompt.id, "sha_pr", promptPath, 654321L)
    assertFalse(vaultDao.getPromptById(prompt.id)!!.syncDirty)
    vaultDao.deletePromptById(prompt.id)
    assertNull(vaultDao.getPromptById(prompt.id))

    // 6. Permanent Vault page protection in AppsSyncRepository
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = AppsSyncRepository(
      context = context,
      appDao = db.appDao(),
      folderDao = db.folderDao(),
      folderMemberDao = db.folderMemberDao(),
      homeDao = db.homeDao(),
      shelfDao = db.shelfDao()
    )
    val codePage = HomePageEntity(pageId = CODE_VAULT_PAGE_ID, pageOrder = 1, isDefaultLanding = false, label = "Code")
    val promptPage = HomePageEntity(pageId = PROMPT_VAULT_PAGE_ID, pageOrder = 2, isDefaultLanding = false, label = "Prompts")
    assertTrue(codePage.isSpecialVaultPage())
    assertTrue(promptPage.isSpecialVaultPage())
    db.homeDao().upsertPages(listOf(codePage, promptPage))
    repo.deletePage(CODE_VAULT_PAGE_ID)
    repo.deletePage(PROMPT_VAULT_PAGE_ID)
    val remainingIds = db.homeDao().observeAllPages().first().map { it.pageId }
    assertTrue(CODE_VAULT_PAGE_ID in remainingIds)
    assertTrue(PROMPT_VAULT_PAGE_ID in remainingIds)

    // 7. SettingsDataStore repo configs stay isolated per vault
    val settings = SettingsDataStore(context)
    val codeCfg = VaultRepoConfig(owner = "alice", repo = "my-code-vault", branch = "main", autoSync = true, tokenOverride = "")
    val promptCfg = VaultRepoConfig(owner = "alice", repo = "my-prompt-vault", branch = "dev", autoSync = false, tokenOverride = "")
    val shelfCfg = VaultRepoConfig(owner = "alice", repo = "my-shelf-vault", branch = "main", autoSync = true, tokenOverride = "")
    settings.updateCodeRepoConfig(codeCfg)
    settings.updatePromptRepoConfig(promptCfg)
    settings.updateShelfRepoConfig(shelfCfg)
    assertEquals(codeCfg, settings.codeRepoConfigFlow.first())
    assertEquals(promptCfg, settings.promptRepoConfigFlow.first())
    assertEquals(shelfCfg, settings.shelfRepoConfigFlow.first())

    val shelfItem = ShelfItemEntity(
      shelfId = "abcdef12-3456-7890",
      title = "Cool CLI Article",
      content = "Check out https://example.com/cli",
      url = "https://example.com/cli",
      isPinned = true,
      isArchived = false,
      createdAt = 1700000000000L
    )
    val shelfPath = GitHubVaultPaths.buildShelfItemPath(shelfItem)
    assertTrue(shelfPath.startsWith("shelf/cool-cli-article-"))
    assertTrue(shelfPath.endsWith(".json"))
    val shelfJson = GitHubVaultPaths.serializeShelfItemFile(shelfItem)
    val parsedShelf = GitHubVaultPaths.parseShelfItemFile(shelfJson)
    assertNotNull(parsedShelf)
    assertEquals(shelfItem, parsedShelf)
    val shelfIndex = GitHubVaultPaths.serializeShelfIndex(listOf(shelfItem))
    val shelfIndexJson = org.json.JSONObject(shelfIndex)
    assertEquals("blackout_home_shelf", shelfIndexJson.optString("type"))
    val itemsArr = shelfIndexJson.getJSONArray("items")
    assertEquals(1, itemsArr.length())
    assertEquals(shelfPath, itemsArr.getJSONObject(0).optString("path"))
  }

  @Test
  fun `verify chaos ai diagnostics and github token lookup never leak keys`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val engine = ChaosAiEngine(appContext = context)

    val fakeSecret = "sk-or-test-super-secret-value-987654"
    val withOverride = engine.inspectDiagnostics(fakeSecret)
    assertTrue(withOverride.hasAppContext)
    assertEquals("Saved in Settings", withOverride.openRouterSource)
    assertTrue(withOverride.openRouterReady)
    assertFalse(withOverride.openRouterSource.contains("secret", ignoreCase = true))
    assertFalse(withOverride.toCompactTag().contains("987654"))
    assertFalse(withOverride.toCompactTag().contains("sk-or-test"))

    val withoutOverride = engine.inspectDiagnostics("")
    val allowedSources = setOf("Secrets (BuildConfig)", "Default placeholder", "Empty", "Missing")
    assertTrue(withoutOverride.openRouterSource in allowedSources)
    assertTrue(withoutOverride.buildType.isNotBlank())
    assertTrue(withoutOverride.toCompactTag().contains("build=${withoutOverride.buildType}"))
    assertTrue(withoutOverride.toCompactTag().contains("google_app_id="))
    assertTrue(withoutOverride.toCompactTag().contains("opts="))

    val tokenOverride = "ghp_override_test_token"
    assertEquals(tokenOverride, GitHubVaultSync.resolveToken(tokenOverride))
    val source = GitHubVaultSync.resolveSecretTokenSource()
    assertTrue(source == null || source.contains("GITHUB") || source == "GH_TOKEN")
  }

  @Test
  fun `verify mcp config import export redaction sse parsing and persistence`() = kotlinx.coroutines.runBlocking {
    // 1. Standard mcpServers JSON import distinguishes Streamable HTTP vs desktop-only stdio
    val importJson = """
      {
        "mcpServers": {
          "remote": {
            "url": "https://example.com/mcp",
            "headers": {
              "Authorization": "Bearer secret123",
              "X-Client": "blackout"
            }
          },
          "local": {
            "command": "npx",
            "args": ["-y", "example-mcp-pkg"]
          }
        }
      }
    """.trimIndent()

    val imported = McpConfigCodec.importFromMcpJson(importJson).getOrThrow()
    assertEquals(2, imported.size)

    val remote = imported.first { it.name == "remote" }
    assertEquals(McpTransport.STREAMABLE_HTTP, remote.transport)
    assertTrue(remote.enabled)
    assertTrue(remote.isRunnableOnAndroid)
    assertEquals("https://example.com/mcp", remote.url)
    assertEquals("Bearer secret123", remote.headers["Authorization"])
    assertEquals("blackout", remote.headers["X-Client"])

    val local = imported.first { it.name == "local" }
    assertEquals(McpTransport.STDIO, local.transport)
    assertFalse(local.enabled)
    assertFalse(local.isRunnableOnAndroid)
    assertEquals("npx", local.command)
    assertEquals(listOf("-y", "example-mcp-pkg"), local.args)

    // 2. Sensitive headers are masked in summary and redacted in default JSON export
    val summary = McpConfigCodec.formatHeaderSummary(remote.headers)
    assertTrue(summary.contains("Authorization (set)"))
    assertTrue(summary.contains("X-Client"))
    assertFalse(summary.contains("secret123"))

    val redactedExport = McpConfigCodec.exportToMcpJson(imported, includeSecrets = false)
    assertFalse(redactedExport.contains("secret123"))
    val redactedRoot = org.json.JSONObject(redactedExport)
    val redactedRemote = redactedRoot.getJSONObject("mcpServers").getJSONObject("remote")
    assertEquals("<REDACTED>", redactedRemote.getJSONObject("headers").getString("Authorization"))
    assertEquals("blackout", redactedRemote.getJSONObject("headers").getString("X-Client"))

    val fullExport = McpConfigCodec.exportToMcpJson(imported, includeSecrets = true)
    assertTrue(fullExport.contains("secret123"))

    // 3. Header block parse/format round-trip
    val parsedHeaders = McpConfigCodec.parseHeadersBlock("Authorization: Bearer abc\n# comment\nX-Env: prod")
    assertEquals(mapOf("Authorization" to "Bearer abc", "X-Env" to "prod"), parsedHeaders)
    assertEquals(parsedHeaders, McpConfigCodec.parseHeadersBlock(McpConfigCodec.formatHeadersBlock(parsedHeaders)))

    // 4. Endpoint URL validation accepts http/https and rejects invalid schemes
    assertEquals("https://example.com/mcp", McpConfigCodec.validateEndpointUrl(" https://example.com/mcp "))
    assertEquals("http://localhost:8080/mcp", McpConfigCodec.validateEndpointUrl("http://localhost:8080/mcp"))
    assertNull(McpConfigCodec.validateEndpointUrl("ftp://bad.example.com/mcp"))
    assertNull(McpConfigCodec.validateEndpointUrl("not-a-url"))
    assertNull(McpConfigCodec.validateEndpointUrl("   "))

    // 5. Rejects invalid URL inside JSON import
    val invalidImport = """{"mcpServers":{"bad":{"url":"ftp://nope/mcp"}}}"""
    assertTrue(McpConfigCodec.importFromMcpJson(invalidImport).isFailure)

    // 6. McpHttpClient extracts both plain JSON and SSE text/event-stream JSON-RPC payloads
    val plainPayload = McpHttpClient.extractJsonRpcPayload(
      "application/json",
      """{"jsonrpc":"2.0","id":1,"result":{"protocolVersion":"2025-03-26"}}"""
    )
    assertEquals("2025-03-26", plainPayload.getJSONObject("result").getString("protocolVersion"))

    val sseBody = """
      event: message
      data: {"jsonrpc":"2.0","method":"notifications/progress","params":{}}

      event: message
      data: {"jsonrpc":"2.0","id":2,"result":{"tools":[{"name":"ping"}]}}
    """.trimIndent()
    val ssePayload = McpHttpClient.extractJsonRpcPayload("text/event-stream; charset=utf-8", sseBody)
    assertEquals(2, ssePayload.getInt("id"))
    assertEquals("ping", ssePayload.getJSONObject("result").getJSONArray("tools").getJSONObject(0).getString("name"))

    // 7. formatToolCallResult joins text content blocks cleanly
    val toolResultObj = org.json.JSONObject(
      """
      {
        "content": [
          {"type": "text", "text": "First block"},
          {"type": "text", "text": "Second block"}
        ]
      }
      """.trimIndent()
    )
    assertEquals("First block\n\nSecond block", McpHttpClient.formatToolCallResult(toolResultObj))

    // 8. SettingsDataStore persists and restores MCP servers
    val context = ApplicationProvider.getApplicationContext<Context>()
    val settings = SettingsDataStore(context)
    settings.updateMcpServers(imported)
    val loaded = settings.mcpServersFlow.first()
    assertEquals(2, loaded.size)
    assertEquals(remote, loaded.first { it.name == "remote" })
    assertEquals(local, loaded.first { it.name == "local" })
  }

  @Test
  fun `verify per app icon shapes dao update and backup round trip`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val iconCache = IconCache(context)

    // 1. Suggestion order exposes all 11 shapes
    assertEquals(
      listOf(
        "Default",
        "Circle",
        "Flower",
        "Hexagon",
        "Pebble",
        "Square",
        "Square (tapered)",
        "Squircle",
        "Teardrop",
        "TouchWiz",
        "Vessel"
      ),
      IconShapeMask.suggestionOrder.map { it.label }
    )

    // 2. applyShapeMask succeeds for every shape mask (Robolectric legacy ShadowCanvas ignores xfermode alpha)
    val source = android.graphics.Bitmap.createBitmap(168, 168, android.graphics.Bitmap.Config.ARGB_8888)
    source.eraseColor(android.graphics.Color.RED)
    assertTrue(source === iconCache.applyShapeMask(source, IconShapeMask.DEFAULT))
    IconShapeMask.entries.forEach { mask ->
      val masked = iconCache.applyShapeMask(source, mask)
      assertEquals(168, masked.width)
      assertEquals(168, masked.height)
      if (mask != IconShapeMask.DEFAULT) {
        assertTrue(source !== masked)
      }
    }

    // 3. AppDao.updateAppIconCustomization persists custom label/uri/pack/shape
    val db = Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val entry = AppEntry(
        componentKey = "com.test.app/com.test.Main/0",
        packageName = "com.test.app",
        activityName = "com.test.Main",
        label = "Test App",
        labelLower = "test app"
      )
      db.appDao().upsert(entry)
      db.appDao().updateAppIconCustomization(
        key = entry.componentKey,
        customLabel = "VOID Docs",
        customIconUri = null,
        customPackIconSpec = "com.pack::docs",
        customIconShape = IconShapeMask.TEARDROP.name
      )
      val updated = db.appDao().getByKey(entry.componentKey)!!
      assertEquals("VOID Docs", updated.customLabel)
      assertEquals("com.pack::docs", updated.customPackIconSpec)
      assertEquals(IconShapeMask.TEARDROP.name, updated.customIconShape)

      // 4. BackupManager exports and parses customIconShape cleanly
      val json = BackupManager.exportToJson(
        apps = listOf(updated),
        folders = emptyList(),
        pages = emptyList(),
        homeItems = emptyList(),
        shelfItems = emptyList(),
        gridConfig = GridConfig(),
        themePresetId = "void_black"
      )
      val parsed = BackupManager.parseBackup(json)
      val restored = parsed.appRecords.first { it.componentKey == entry.componentKey }
      assertEquals("VOID Docs", restored.customLabel)
      assertEquals(IconShapeMask.TEARDROP.name, restored.customIconShape)
    } finally {
      db.close()
    }
  }

  @Test
  fun `verify ai personality presets prompt injection datastore and backup round trip`() = kotlinx.coroutines.runBlocking {
    val basePrompt = "You are a concise assistant."

    // 1. TACTICAL with blank custom instructions leaves prompt untouched
    assertEquals(
      basePrompt,
      com.example.core.ai.AiPersonalityHelper.applyPersonality(
        baseSystemPrompt = basePrompt,
        presetId = "TACTICAL",
        customInstructions = "   ",
        jsonMode = false
      )
    )

    // 2. Case-insensitive lookup and safe fallback
    assertEquals(
      com.example.core.ai.AiPersonalityPreset.SARCASTIC_GREMLIN,
      com.example.core.ai.AiPersonalityPreset.fromId("  sarcastic_gremlin ")
    )
    assertEquals(
      com.example.core.ai.AiPersonalityPreset.TACTICAL,
      com.example.core.ai.AiPersonalityPreset.fromId("unknown_preset")
    )

    // 3. Preset directive + custom note combines cleanly
    val combined = com.example.core.ai.AiPersonalityHelper.applyPersonality(
      baseSystemPrompt = basePrompt,
      presetId = com.example.core.ai.AiPersonalityPreset.SARCASTIC_GREMLIN.id,
      customInstructions = "Keep jokes tech-themed.",
      jsonMode = false
    )!!
    assertTrue(combined.contains(basePrompt))
    assertTrue(combined.contains(com.example.core.ai.AiPersonalityPreset.SARCASTIC_GREMLIN.directive))
    assertTrue(combined.contains("Extra style note from user: Keep jokes tech-themed."))
    assertTrue(combined.contains("never let persona break required formatting"))

    // 4. CUSTOM enforces MAX_CUSTOM_LENGTH and trims whitespace
    val oversized = "  " + "x".repeat(650) + "  "
    val sanitized = com.example.core.ai.AiPersonalityHelper.sanitizeCustomInstructions(oversized)
    assertEquals(com.example.core.ai.AiPersonalityHelper.MAX_CUSTOM_LENGTH, sanitized.length)
    val customPrompt = com.example.core.ai.AiPersonalityHelper.applyPersonality(
      baseSystemPrompt = null,
      presetId = com.example.core.ai.AiPersonalityPreset.CUSTOM.id,
      customInstructions = oversized,
      jsonMode = true
    )!!
    assertTrue(customPrompt.contains(sanitized))
    assertTrue(customPrompt.contains("Strictly preserve the required JSON structure"))

    // 5. SettingsDataStore persists and restores AI personality settings
    val context = ApplicationProvider.getApplicationContext<Context>()
    val settings = SettingsDataStore(context)
    val targetConfig = GridConfig(
      aiPersonalityPreset = com.example.core.ai.AiPersonalityPreset.UNHINGED_POET.id,
      aiCustomPersonality = "Speak like a midnight noir raven."
    )
    settings.updateGridConfig(targetConfig)
    val loadedConfig = settings.gridConfigFlow.first()
    assertEquals(com.example.core.ai.AiPersonalityPreset.UNHINGED_POET.id, loadedConfig.aiPersonalityPreset)
    assertEquals("Speak like a midnight noir raven.", loadedConfig.aiCustomPersonality)

    // 6. BackupManager exports and parses AI personality settings cleanly
    val json = BackupManager.exportToJson(
      apps = emptyList(),
      folders = emptyList(),
      pages = emptyList(),
      homeItems = emptyList(),
      shelfItems = emptyList(),
      gridConfig = targetConfig,
      themePresetId = "void_black"
    )
    val parsed = BackupManager.parseBackup(json)
    val parsedGrid = parsed.gridConfig!!
    assertEquals(com.example.core.ai.AiPersonalityPreset.UNHINGED_POET.id, parsedGrid.aiPersonalityPreset)
    assertEquals("Speak like a midnight noir raven.", parsedGrid.aiCustomPersonality)
  }
}
