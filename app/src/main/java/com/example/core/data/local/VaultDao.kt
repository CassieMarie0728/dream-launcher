package com.example.core.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {
    // --- Code Snippets ---
    @Query("SELECT * FROM code_snippets ORDER BY isFavorite DESC, updatedAt DESC")
    fun observeAllSnippets(): Flow<List<CodeSnippetEntity>>

    @Query("SELECT * FROM code_snippets ORDER BY updatedAt DESC")
    suspend fun getAllSnippets(): List<CodeSnippetEntity>

    @Query("SELECT * FROM code_snippets WHERE id = :id")
    suspend fun getSnippetById(id: String): CodeSnippetEntity?

    @Query("SELECT * FROM code_snippets WHERE syncDirty = 1 ORDER BY updatedAt ASC")
    suspend fun getDirtySnippets(): List<CodeSnippetEntity>

    @Upsert
    suspend fun upsertSnippet(snippet: CodeSnippetEntity)

    @Upsert
    suspend fun upsertSnippets(snippets: List<CodeSnippetEntity>)

    @Query("DELETE FROM code_snippets WHERE id = :id")
    suspend fun deleteSnippetById(id: String)

    @Query(
        "UPDATE code_snippets SET githubSha = :sha, githubPath = :path, syncedAt = :syncedAt, syncDirty = 0 WHERE id = :id"
    )
    suspend fun markSnippetSynced(id: String, sha: String, path: String, syncedAt: Long)

    @Query("UPDATE code_snippets SET syncDirty = 1")
    suspend fun markAllSnippetsDirty()

    // --- Prompt Entries ---
    @Query("SELECT * FROM prompt_entries ORDER BY isFavorite DESC, updatedAt DESC")
    fun observeAllPrompts(): Flow<List<PromptEntryEntity>>

    @Query("SELECT * FROM prompt_entries ORDER BY updatedAt DESC")
    suspend fun getAllPrompts(): List<PromptEntryEntity>

    @Query("SELECT * FROM prompt_entries WHERE id = :id")
    suspend fun getPromptById(id: String): PromptEntryEntity?

    @Query("SELECT * FROM prompt_entries WHERE syncDirty = 1 ORDER BY updatedAt ASC")
    suspend fun getDirtyPrompts(): List<PromptEntryEntity>

    @Upsert
    suspend fun upsertPrompt(prompt: PromptEntryEntity)

    @Upsert
    suspend fun upsertPrompts(prompts: List<PromptEntryEntity>)

    @Query("DELETE FROM prompt_entries WHERE id = :id")
    suspend fun deletePromptById(id: String)

    @Query(
        "UPDATE prompt_entries SET githubSha = :sha, githubPath = :path, syncedAt = :syncedAt, syncDirty = 0 WHERE id = :id"
    )
    suspend fun markPromptSynced(id: String, sha: String, path: String, syncedAt: Long)

    @Query("UPDATE prompt_entries SET syncDirty = 1")
    suspend fun markAllPromptsDirty()
}
