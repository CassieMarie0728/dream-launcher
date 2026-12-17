package com.example.core.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, name ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE folderId = :folderId LIMIT 1")
    fun observeFolder(folderId: String): Flow<FolderEntity?>

    @Query("SELECT * FROM folders WHERE folderId = :folderId LIMIT 1")
    suspend fun getFolderById(folderId: String): FolderEntity?

    @Upsert
    suspend fun upsert(folder: FolderEntity)

    @Upsert
    suspend fun upsertAll(folders: List<FolderEntity>)

    @Query("DELETE FROM folders WHERE folderId = :folderId")
    suspend fun deleteById(folderId: String)

    @Query("UPDATE folders SET isLocked = :locked WHERE folderId = :folderId")
    suspend fun setFolderLocked(folderId: String, locked: Boolean)
}
