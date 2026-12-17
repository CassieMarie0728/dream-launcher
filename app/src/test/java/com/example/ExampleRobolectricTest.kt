package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.HomeItemEntity
import com.example.core.data.local.HomePageEntity
import com.example.core.data.local.LauncherDatabase
import com.example.core.data.local.ShelfItemEntity
import com.example.core.data.repository.BackupManager
import com.example.core.theme.GridConfig
import com.example.core.theme.HomeGestureAction
import com.example.core.widgets.GridCollisionHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
}
