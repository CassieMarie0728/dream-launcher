package com.example.core.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ShelfDao {
    @Query("SELECT * FROM shelf_items WHERE isArchived = 0 ORDER BY isPinned DESC, createdAt DESC")
    fun observeActiveShelfItems(): Flow<List<ShelfItemEntity>>

    @Query("SELECT * FROM shelf_items WHERE isArchived = 1 ORDER BY createdAt DESC")
    fun observeArchivedShelfItems(): Flow<List<ShelfItemEntity>>

    @Query("SELECT * FROM shelf_items ORDER BY isPinned DESC, createdAt DESC")
    fun observeAllShelfItems(): Flow<List<ShelfItemEntity>>

    @Upsert
    suspend fun upsert(item: ShelfItemEntity)

    @Upsert
    suspend fun upsertAll(items: List<ShelfItemEntity>)

    @Query("UPDATE shelf_items SET isPinned = :pinned WHERE shelfId = :shelfId")
    suspend fun setPinned(shelfId: String, pinned: Boolean)

    @Query("UPDATE shelf_items SET isArchived = :archived WHERE shelfId = :shelfId")
    suspend fun setArchived(shelfId: String, archived: Boolean)

    @Query("SELECT * FROM shelf_items WHERE shelfId = :shelfId LIMIT 1")
    suspend fun getById(shelfId: String): ShelfItemEntity?

    @Query("SELECT * FROM shelf_items ORDER BY isPinned DESC, createdAt DESC")
    suspend fun getAllItems(): List<ShelfItemEntity>

    @Query("DELETE FROM shelf_items WHERE shelfId = :shelfId")
    suspend fun deleteById(shelfId: String)
}
