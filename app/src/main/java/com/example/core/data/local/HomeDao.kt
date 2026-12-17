package com.example.core.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeDao {
    @Query("SELECT * FROM home_pages ORDER BY pageOrder ASC")
    fun observeAllPages(): Flow<List<HomePageEntity>>

    @Query("SELECT * FROM home_items WHERE pageId = :pageId ORDER BY gridRow ASC, gridCol ASC")
    fun observeItemsForPage(pageId: String): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM home_items ORDER BY pageId ASC, gridRow ASC, gridCol ASC")
    fun observeAllHomeItems(): Flow<List<HomeItemEntity>>

    @Upsert
    suspend fun upsertPage(page: HomePageEntity)

    @Upsert
    suspend fun upsertPages(pages: List<HomePageEntity>)

    @Query("DELETE FROM home_pages WHERE pageId = :pageId")
    suspend fun deletePage(pageId: String)

    @Upsert
    suspend fun upsertItem(item: HomeItemEntity)

    @Upsert
    suspend fun upsertItems(items: List<HomeItemEntity>)

    @Query("DELETE FROM home_items WHERE itemId = :itemId")
    suspend fun deleteItem(itemId: String)

    @Query("DELETE FROM home_items WHERE pageId = :pageId")
    suspend fun deleteItemsByPage(pageId: String)

    @Query("DELETE FROM home_items WHERE refId = :refId")
    suspend fun deleteItemsByRef(refId: String)

    @Query("DELETE FROM home_items WHERE pageId = :pageId AND gridRow = :row AND gridCol = :col")
    suspend fun deleteItemAt(pageId: String, row: Int, col: Int)

    @Transaction
    suspend fun clearAndInsertPages(pages: List<HomePageEntity>) {
        deleteAllPages()
        upsertPages(pages)
    }

    @Query("DELETE FROM home_pages")
    suspend fun deleteAllPages()
}
