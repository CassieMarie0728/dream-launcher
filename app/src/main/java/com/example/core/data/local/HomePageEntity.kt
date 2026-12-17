package com.example.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "home_pages")
data class HomePageEntity(
    @PrimaryKey val pageId: String, // UUID string
    val pageOrder: Int, // 0 = main landing page with top clock widget slot
    val isDefaultLanding: Boolean = false,
    val label: String? = null
)
