package com.example.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "code_snippets")
data class CodeSnippetEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val language: String = "kotlin",
    val code: String,
    val description: String = "",
    val tags: String = "", // comma-separated
    val folderName: String = "",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val githubSha: String? = null,
    val githubPath: String? = null,
    val syncedAt: Long = 0L,
    val syncDirty: Boolean = true
)

@Entity(tableName = "prompt_entries")
data class PromptEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val body: String,
    val bodyFormat: String = "NORMAL", // NORMAL | JSON
    val variablesJson: String = "[]", // JSON array of variable names
    val imageUri: String? = null, // persisted local copy under filesDir/prompt_refs/
    val tags: String = "", // comma-separated
    val collectionName: String = "",
    val promptType: String = "TEXT", // TEXT | IMAGE | CODE | SYSTEM
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val githubSha: String? = null,
    val githubPath: String? = null,
    val syncedAt: Long = 0L,
    val syncDirty: Boolean = true
)
