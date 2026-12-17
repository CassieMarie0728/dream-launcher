package com.example.core.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderMemberDao {
    @Query("SELECT * FROM folder_members ORDER BY sortOrder ASC")
    fun observeAllMembers(): Flow<List<FolderMemberEntity>>

    @Query("SELECT * FROM folder_members WHERE folderId = :folderId ORDER BY sortOrder ASC")
    suspend fun getMembersForFolder(folderId: String): List<FolderMemberEntity>

    @Query("SELECT * FROM folder_members WHERE componentKey = :componentKey")
    suspend fun getMembershipsForApp(componentKey: String): List<FolderMemberEntity>

    @Upsert
    suspend fun upsertAll(members: List<FolderMemberEntity>)

    @Upsert
    suspend fun upsert(member: FolderMemberEntity)

    @Query("DELETE FROM folder_members WHERE folderId = :folderId AND componentKey IN (:keys)")
    suspend fun deleteFromFolder(folderId: String, keys: List<String>)

    @Query("DELETE FROM folder_members WHERE folderId = :folderId")
    suspend fun deleteAllForFolder(folderId: String)

    @Query("DELETE FROM folder_members WHERE componentKey = :componentKey")
    suspend fun deleteAllForApp(componentKey: String)
}
