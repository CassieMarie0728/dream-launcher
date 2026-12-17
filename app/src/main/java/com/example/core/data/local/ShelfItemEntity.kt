package com.example.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shelf_items")
data class ShelfItemEntity(
    @PrimaryKey val shelfId: String,
    val title: String,
    val content: String,
    val url: String? = null,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
