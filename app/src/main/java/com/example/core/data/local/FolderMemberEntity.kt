package com.example.core.data.local

import androidx.room.Entity

@Entity(
    tableName = "folder_members",
    primaryKeys = ["folderId", "componentKey"]
)
data class FolderMemberEntity(
    val folderId: String,
    val componentKey: String,
    val sortOrder: Int = 0
)
