package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.local.AppEntry
import com.example.core.data.local.LauncherDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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

    // Both should be in Unsorted initially
    var unsorted = appDao.observeUnsortedApps().first()
    assertEquals(2, unsorted.size)

    // Move app1 to folder -> should immediately be evicted from Unsorted
    val testFolderId = "folder-tools-123"
    appDao.moveAppsToFolderAndEvict(listOf(app1.componentKey), testFolderId)

    unsorted = appDao.observeUnsortedApps().first()
    assertEquals(1, unsorted.size)
    assertEquals(app2.componentKey, unsorted[0].componentKey)

    // Verify it is inside the folder
    val inFolder = appDao.observeAppsInFolder(testFolderId).first()
    assertEquals(1, inFolder.size)
    assertEquals(app1.componentKey, inFolder[0].componentKey)

    // Evict back to Unsorted
    appDao.evictAppsBackToUnsorted(listOf(app1.componentKey))
    unsorted = appDao.observeUnsortedApps().first()
    assertEquals(2, unsorted.size)
  }
}
