package com.example.core.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Default drawer view: sorted apps vanish from here immediately
    @Query("SELECT * FROM apps WHERE isEvictedFromMainDrawer = 0 AND isHidden = 0 ORDER BY labelLower ASC")
    fun observeUnsortedApps(): Flow<List<AppEntry>>

    // Toggleable full list for sanity checks or finding anything fast
    @Query("SELECT * FROM apps WHERE isHidden = 0 ORDER BY labelLower ASC")
    fun observeAllApps(): Flow<List<AppEntry>>

    @Query("SELECT * FROM apps WHERE folderId = :folderId AND isHidden = 0 ORDER BY labelLower ASC")
    fun observeAppsInFolder(folderId: String): Flow<List<AppEntry>>

    @Query("SELECT * FROM apps WHERE pinnedToDock = 1 AND isHidden = 0 ORDER BY dockOrder ASC")
    fun observeDockApps(): Flow<List<AppEntry>>

    @Query("SELECT * FROM apps WHERE isHidden = 1 ORDER BY labelLower ASC")
    fun observeHiddenApps(): Flow<List<AppEntry>>

    @Query("SELECT * FROM apps")
    suspend fun getAllIncludingHidden(): List<AppEntry>

    @Query("SELECT * FROM apps WHERE packageName = :packageName AND userSerial = :userSerial AND isPwaOrShortcut = 0")
    suspend fun getPackageEntries(packageName: String, userSerial: Long): List<AppEntry>

    @Query("DELETE FROM apps WHERE packageName = :packageName AND userSerial = :userSerial AND isPwaOrShortcut = 0")
    suspend fun deletePackageForUser(packageName: String, userSerial: Long)

    @Query("UPDATE apps SET isHidden = :hidden WHERE componentKey IN (:keys)")
    suspend fun setAppsHidden(keys: List<String>, hidden: Boolean)

    // Bulk move + instant eviction in one SQL statement
    @Query("UPDATE apps SET folderId = :folderId, isEvictedFromMainDrawer = 1 WHERE componentKey IN (:keys)")
    suspend fun moveAppsToFolderAndEvict(keys: List<String>, folderId: String)

    // One-tap return to Unsorted
    @Query("UPDATE apps SET folderId = NULL, isEvictedFromMainDrawer = 0 WHERE componentKey IN (:keys)")
    suspend fun evictAppsBackToUnsorted(keys: List<String>)

    @Query("UPDATE apps SET pinnedToDock = :pinned, dockOrder = :order WHERE componentKey = :key")
    suspend fun updateDockStatus(key: String, pinned: Boolean, order: Int)

    @Query("UPDATE apps SET usageCount = usageCount + 1, lastLaunchedAt = :launchedAt WHERE componentKey = :key")
    suspend fun incrementUsage(key: String, launchedAt: Long = System.currentTimeMillis())

    @Query("UPDATE apps SET customLabel = :label WHERE componentKey = :key")
    suspend fun updateCustomLabel(key: String, label: String?)

    @Query("UPDATE apps SET customLabel = :customLabel, notes = :notes, searchAliases = :aliases, customIconUri = :customIconUri, customPackIconSpec = :customPackIconSpec, isFavorite = :isFavorite, customTags = :customTags, customBadgeColorHex = :customBadgeColorHex WHERE componentKey = :key")
    suspend fun updateAppMetadata(
        key: String,
        customLabel: String?,
        notes: String?,
        aliases: String?,
        customIconUri: String?,
        customPackIconSpec: String?,
        isFavorite: Boolean,
        customTags: String?,
        customBadgeColorHex: String?
    )

    @Query("UPDATE apps SET isFavorite = :favorite WHERE componentKey IN (:keys)")
    suspend fun setAppsFavorite(keys: List<String>, favorite: Boolean)

    @Query("UPDATE apps SET isLocked = :locked WHERE componentKey = :key")
    suspend fun setAppLocked(key: String, locked: Boolean)

    @Query("UPDATE apps SET preferFreeform = :preferFreeform WHERE componentKey = :key")
    suspend fun setAppPreferFreeform(key: String, preferFreeform: Boolean)

    @Query("UPDATE apps SET customLabel = :customLabel, customIconUri = :customIconUri, customPackIconSpec = :customPackIconSpec, customIconShape = :customIconShape WHERE componentKey = :key")
    suspend fun updateAppIconCustomization(
        key: String,
        customLabel: String?,
        customIconUri: String?,
        customPackIconSpec: String?,
        customIconShape: String?
    )

    @Query("SELECT COUNT(*) FROM apps WHERE isHidden = 0")
    fun observeTotalAppsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM apps WHERE isEvictedFromMainDrawer = 0 AND isHidden = 0")
    fun observeUnsortedAppsCount(): Flow<Int>

    @Query("SELECT * FROM apps WHERE componentKey = :key LIMIT 1")
    suspend fun getByKey(key: String): AppEntry?

    @Query("SELECT * FROM apps WHERE componentKey IN (:keys)")
    suspend fun getByKeys(keys: List<String>): List<AppEntry>

    @Upsert
    suspend fun upsertAll(entries: List<AppEntry>)

    @Upsert
    suspend fun upsert(entry: AppEntry)

    @Query("DELETE FROM apps WHERE componentKey = :componentKey")
    suspend fun deleteByKey(componentKey: String)

    @Query("DELETE FROM apps")
    suspend fun deleteAll()
}
