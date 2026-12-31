package com.example.core.vault

import android.util.Base64
import com.example.BuildConfig
import com.example.core.data.local.CodeSnippetEntity
import com.example.core.data.local.PromptEntryEntity
import com.example.core.data.local.ShelfItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

data class VaultRepoConfig(
    val owner: String = "",
    val repo: String = "",
    val branch: String = "main",
    val autoSync: Boolean = true,
    val tokenOverride: String = ""
) {
    val isConnected: Boolean get() = owner.isNotBlank() && repo.isNotBlank()
    val slug: String get() = if (isConnected) "$owner/$repo" else "Not connected"
}

data class GitHubRepoStatus(
    val fullName: String,
    val isPrivate: Boolean,
    val defaultBranch: String,
    val htmlUrl: String
)

data class GitHubPushResult(
    val path: String,
    val sha: String
)

data class GitHubSyncSummary(
    val pushedCount: Int = 0,
    val failedCount: Int = 0,
    val message: String
)

object GitHubVaultPaths {
    private val nonSlugRegex = Regex("[^a-z0-9]+")

    fun sanitizeSegment(raw: String, fallback: String): String {
        val cleaned = raw.trim().lowercase(Locale.US)
            .replace("..", "")
            .replace(nonSlugRegex, "-")
            .trim('-')
            .take(48)
        return cleaned.ifBlank { fallback }
    }

    fun buildSnippetPath(snippet: CodeSnippetEntity): String {
        val folder = sanitizeSegment(snippet.folderName, "general")
        val title = sanitizeSegment(snippet.title, "snippet")
        val shortId = sanitizeSegment(snippet.id.take(8), "id")
        val ext = CodeLanguage.fromId(snippet.language).extension
        return "snippets/$folder/$title-$shortId.$ext"
    }

    fun buildPromptPath(prompt: PromptEntryEntity): String {
        val collection = sanitizeSegment(prompt.collectionName, "general")
        val title = sanitizeSegment(prompt.title, "prompt")
        val shortId = sanitizeSegment(prompt.id.take(8), "id")
        return "prompts/$collection/$title-$shortId.json"
    }

    fun serializeSnippetIndex(snippets: List<CodeSnippetEntity>): String {
        val arr = JSONArray()
        snippets.sortedByDescending { it.updatedAt }.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("title", s.title)
                    put("language", s.language)
                    put("description", s.description)
                    put("tags", s.tags)
                    put("folderName", s.folderName)
                    put("isFavorite", s.isFavorite)
                    put("createdAt", s.createdAt)
                    put("updatedAt", s.updatedAt)
                    put("path", s.githubPath ?: buildSnippetPath(s))
                }
            )
        }
        return JSONObject().apply {
            put("version", 1)
            put("type", "blackout_code_vault")
            put("updatedAt", System.currentTimeMillis())
            put("snippets", arr)
        }.toString(2)
    }

    fun serializePromptFile(prompt: PromptEntryEntity): String {
        val vars = JSONArray(PromptVariableHelper.decodeVariablesJson(prompt.variablesJson))
        return JSONObject().apply {
            put("version", 1)
            put("id", prompt.id)
            put("title", prompt.title)
            put("description", prompt.description)
            put("body", prompt.body)
            put("bodyFormat", prompt.bodyFormat)
            put("variables", vars)
            put("tags", prompt.tags)
            put("collectionName", prompt.collectionName)
            put("promptType", prompt.promptType)
            put("isFavorite", prompt.isFavorite)
            put("createdAt", prompt.createdAt)
            put("updatedAt", prompt.updatedAt)
        }.toString(2)
    }

    fun parsePromptFile(rawJson: String, path: String, sha: String): PromptEntryEntity? {
        return runCatching {
            val obj = JSONObject(rawJson)
            val id = obj.optString("id").trim().ifBlank { return null }
            val title = obj.optString("title").trim().ifBlank { "Untitled Prompt" }
            val body = obj.optString("body", "")
            val varsArr = obj.optJSONArray("variables") ?: JSONArray()
            val varsList = buildList {
                for (i in 0 until varsArr.length()) {
                    val v = varsArr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
            PromptEntryEntity(
                id = id,
                title = title,
                description = obj.optString("description", ""),
                body = body,
                bodyFormat = obj.optString("bodyFormat", "NORMAL").uppercase().let {
                    if (it == "JSON") "JSON" else "NORMAL"
                },
                variablesJson = PromptVariableHelper.encodeVariablesJson(varsList),
                tags = obj.optString("tags", ""),
                collectionName = obj.optString("collectionName", ""),
                promptType = obj.optString("promptType", "TEXT").uppercase().let {
                    if (it in setOf("TEXT", "IMAGE", "CODE", "SYSTEM")) it else "TEXT"
                },
                isFavorite = obj.optBoolean("isFavorite", false),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                githubSha = sha,
                githubPath = path,
                syncedAt = System.currentTimeMillis(),
                syncDirty = false
            )
        }.getOrNull()
    }

    fun parseSnippetIndex(rawJson: String): List<JSONObject> {
        return runCatching {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("snippets") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializePromptIndex(prompts: List<PromptEntryEntity>): String {
        val arr = JSONArray()
        prompts.sortedByDescending { it.updatedAt }.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("promptType", p.promptType)
                    put("collectionName", p.collectionName)
                    put("isFavorite", p.isFavorite)
                    put("updatedAt", p.updatedAt)
                    put("path", p.githubPath ?: buildPromptPath(p))
                }
            )
        }
        return JSONObject().apply {
            put("version", 1)
            put("type", "blackout_prompt_vault")
            put("updatedAt", System.currentTimeMillis())
            put("prompts", arr)
        }.toString(2)
    }

    fun buildShelfItemPath(item: ShelfItemEntity): String {
        val title = sanitizeSegment(item.title, "item")
        val shortId = sanitizeSegment(item.shelfId.take(8), "id")
        return "shelf/$title-$shortId.json"
    }

    fun serializeShelfItemFile(item: ShelfItemEntity): String {
        return JSONObject().apply {
            put("version", 1)
            put("shelfId", item.shelfId)
            put("title", item.title)
            put("content", item.content)
            if (!item.url.isNullOrBlank()) put("url", item.url)
            put("isPinned", item.isPinned)
            put("isArchived", item.isArchived)
            put("createdAt", item.createdAt)
        }.toString(2)
    }

    fun parseShelfItemFile(rawJson: String): ShelfItemEntity? {
        return runCatching {
            val obj = JSONObject(rawJson)
            val id = obj.optString("shelfId").trim().ifBlank { return null }
            val title = obj.optString("title").trim().ifBlank { "Saved Item" }
            val rawUrl = obj.optString("url").trim().takeIf { it.isNotEmpty() && it != "null" }
            ShelfItemEntity(
                shelfId = id,
                title = title,
                content = obj.optString("content", ""),
                url = rawUrl,
                isPinned = obj.optBoolean("isPinned", false),
                isArchived = obj.optBoolean("isArchived", false),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }.getOrNull()
    }

    fun serializeShelfIndex(items: List<ShelfItemEntity>): String {
        val arr = JSONArray()
        items.sortedWith(compareByDescending<ShelfItemEntity> { it.isPinned }.thenByDescending { it.createdAt })
            .forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("shelfId", item.shelfId)
                        put("title", item.title)
                        if (!item.url.isNullOrBlank()) put("url", item.url)
                        put("isPinned", item.isPinned)
                        put("isArchived", item.isArchived)
                        put("createdAt", item.createdAt)
                        put("path", buildShelfItemPath(item))
                    }
                )
            }
        return JSONObject().apply {
            put("version", 1)
            put("type", "blackout_home_shelf")
            put("updatedAt", System.currentTimeMillis())
            put("items", arr)
        }.toString(2)
    }
}

class GitHubVaultSync(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val API_BASE = "https://api.github.com"
        private const val SNIPPET_INDEX_PATH = "snippets-index.json"
        private const val PROMPT_INDEX_PATH = "prompts-index.json"
        private const val SHELF_INDEX_PATH = "shelf-index.json"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

        private val BUILD_CONFIG_TOKEN_CANDIDATES = listOf(
            "GITHUB_FG_TOKEN",
            "GITHUB_FINE_GRAINED_TOKEN",
            "GITHUB_TOKEN",
            "GITHUB_CLASSIC_TOKEN",
            "GH_TOKEN"
        )

        private fun sanitizeSecret(raw: String?): String? {
            val trimmed = raw?.trim().orEmpty()
            return if (trimmed.isEmpty() || trimmed.endsWith("_DEFAULT_VALUE")) null else trimmed
        }

        private fun readBuildConfigField(name: String): String? {
            val direct = when (name) {
                "GITHUB_FG_TOKEN" -> BuildConfig.GITHUB_FG_TOKEN
                "GITHUB_TOKEN" -> BuildConfig.GITHUB_TOKEN
                else -> null
            }
            if (direct != null) {
                return sanitizeSecret(direct)
            }
            return runCatching {
                sanitizeSecret(BuildConfig::class.java.getField(name).get(null) as? String)
            }.getOrNull()
        }

        fun resolveSecretTokenSource(): String? {
            for (name in BUILD_CONFIG_TOKEN_CANDIDATES) {
                val value = readBuildConfigField(name)
                if (!value.isNullOrBlank()) return name
            }
            return null
        }

        fun resolveToken(overrideToken: String?): String {
            if (!overrideToken.isNullOrBlank()) return overrideToken.trim()
            for (name in BUILD_CONFIG_TOKEN_CANDIDATES) {
                val value = readBuildConfigField(name)
                if (!value.isNullOrBlank()) return value
            }
            return ""
        }
    }

    private fun encodePath(path: String): String =
        path.split("/")
            .filter { it.isNotBlank() && it != ".." && it != "." }
            .joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }

    private fun baseRequest(url: String, token: String): Request.Builder =
        Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("Authorization", "Bearer $token")

    private fun requireValidRepo(config: VaultRepoConfig): Pair<String, String> {
        val owner = config.owner.trim()
        val repo = config.repo.trim()
        require(owner.isNotBlank() && repo.isNotBlank()) { "Repository owner and name are required." }
        require(owner.matches(Regex("^[a-zA-Z0-9._-]+$"))) { "Invalid GitHub owner name." }
        require(repo.matches(Regex("^[a-zA-Z0-9._-]+$"))) { "Invalid GitHub repository name." }
        return owner to repo
    }

    private fun requireToken(config: VaultRepoConfig): String {
        val token = resolveToken(config.tokenOverride)
        require(token.isNotBlank()) {
            "No GitHub token found. Add GITHUB_FG_TOKEN or GITHUB_TOKEN in AI Studio Secrets, or paste one in Repo Settings."
        }
        return token
    }

    suspend fun verifyRepository(config: VaultRepoConfig): Result<GitHubRepoStatus> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (owner, repo) = requireValidRepo(config)
                val token = requireToken(config)
                val req = baseRequest("$API_BASE/repos/$owner/$repo", token).get().build()
                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val apiMsg = runCatching { JSONObject(bodyStr).optString("message") }.getOrNull()
                        throw IllegalStateException("GitHub ${resp.code}: ${apiMsg?.ifBlank { "Repo check failed" } ?: "Repo check failed"}")
                    }
                    val obj = JSONObject(bodyStr)
                    GitHubRepoStatus(
                        fullName = obj.optString("full_name", "$owner/$repo"),
                        isPrivate = obj.optBoolean("private", false),
                        defaultBranch = obj.optString("default_branch", "main"),
                        htmlUrl = obj.optString("html_url", "https://github.com/$owner/$repo")
                    )
                }
            }
        }

    suspend fun createPrivateRepository(
        repoName: String,
        description: String,
        tokenOverride: String?
    ): Result<GitHubRepoStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = repoName.trim()
            require(cleanName.matches(Regex("^[a-zA-Z0-9._-]+$"))) { "Use letters, numbers, hyphens, dots, or underscores." }
            val token = resolveToken(tokenOverride)
            require(token.isNotBlank()) { "No GitHub token available to create a private repository." }
            val payload = JSONObject().apply {
                put("name", cleanName)
                put("description", description)
                put("private", true)
                put("auto_init", true)
            }.toString()
            val req = baseRequest("$API_BASE/user/repos", token)
                .post(payload.toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val apiMsg = runCatching { JSONObject(bodyStr).optString("message") }.getOrNull()
                    throw IllegalStateException("GitHub ${resp.code}: ${apiMsg?.ifBlank { "Create repo failed" } ?: "Create repo failed"}")
                }
                val obj = JSONObject(bodyStr)
                GitHubRepoStatus(
                    fullName = obj.optString("full_name", cleanName),
                    isPrivate = obj.optBoolean("private", true),
                    defaultBranch = obj.optString("default_branch", "main"),
                    htmlUrl = obj.optString("html_url", "")
                )
            }
        }
    }

    private fun getFileInfo(
        owner: String,
        repo: String,
        path: String,
        branch: String,
        token: String
    ): Pair<String, String>? {
        val encoded = encodePath(path)
        val encodedBranch = URLEncoder.encode(branch.ifBlank { "main" }, "UTF-8")
        val req = baseRequest("$API_BASE/repos/$owner/$repo/contents/$encoded?ref=$encodedBranch", token)
            .get()
            .build()
        return client.newCall(req).execute().use { resp ->
            if (resp.code == 404) return null
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("GitHub GET ${resp.code} for $path")
            }
            val obj = JSONObject(bodyStr)
            val sha = obj.optString("sha", "")
            val b64 = obj.optString("content", "").replace("\n", "").replace("\r", "")
            val decoded = if (b64.isNotEmpty()) {
                String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8)
            } else {
                ""
            }
            sha to decoded
        }
    }

    private fun putFile(
        owner: String,
        repo: String,
        path: String,
        branch: String,
        content: String,
        commitMessage: String,
        knownSha: String?,
        token: String
    ): GitHubPushResult {
        val existingSha = knownSha ?: getFileInfo(owner, repo, path, branch, token)?.first
        val b64 = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val payload = JSONObject().apply {
            put("message", commitMessage.take(120))
            put("content", b64)
            put("branch", branch.ifBlank { "main" })
            if (!existingSha.isNullOrBlank()) {
                put("sha", existingSha)
            }
        }.toString()
        val encoded = encodePath(path)
        val req = baseRequest("$API_BASE/repos/$owner/$repo/contents/$encoded", token)
            .put(payload.toRequestBody(JSON_MEDIA))
            .build()
        return client.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                // Retry once on 409/422 if SHA went stale
                if ((resp.code == 409 || resp.code == 422) && knownSha != null) {
                    val freshSha = getFileInfo(owner, repo, path, branch, token)?.first
                    if (freshSha != null && freshSha != knownSha) {
                        return putFile(owner, repo, path, branch, content, commitMessage, freshSha, token)
                    }
                }
                val apiMsg = runCatching { JSONObject(bodyStr).optString("message") }.getOrNull()
                throw IllegalStateException("GitHub ${resp.code}: ${apiMsg?.ifBlank { "Upload failed" } ?: "Upload failed"}")
            }
            val newSha = JSONObject(bodyStr).optJSONObject("content")?.optString("sha", "").orEmpty()
            GitHubPushResult(path = path, sha = newSha)
        }
    }

    suspend fun pushSnippet(
        config: VaultRepoConfig,
        snippet: CodeSnippetEntity,
        allSnippets: List<CodeSnippetEntity>? = null
    ): Result<GitHubPushResult> = withContext(Dispatchers.IO) {
        runCatching {
            val (owner, repo) = requireValidRepo(config)
            val token = requireToken(config)
            val path = snippet.githubPath?.takeIf { it.isNotBlank() } ?: GitHubVaultPaths.buildSnippetPath(snippet)
            val result = putFile(
                owner = owner,
                repo = repo,
                path = path,
                branch = config.branch,
                content = snippet.code,
                commitMessage = "Save snippet: ${snippet.title}",
                knownSha = snippet.githubSha,
                token = token
            )
            if (allSnippets != null) {
                val updated = allSnippets.map { if (it.id == snippet.id) it.copy(githubPath = result.path) else it }
                putFile(
                    owner = owner,
                    repo = repo,
                    path = SNIPPET_INDEX_PATH,
                    branch = config.branch,
                    content = GitHubVaultPaths.serializeSnippetIndex(updated),
                    commitMessage = "Update snippets index",
                    knownSha = null,
                    token = token
                )
            }
            result
        }
    }

    suspend fun deleteRemoteFile(
        config: VaultRepoConfig,
        path: String?,
        sha: String?,
        message: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank() || !config.isConnected) return@withContext Result.success(Unit)
        runCatching {
            val (owner, repo) = requireValidRepo(config)
            val token = requireToken(config)
            val targetSha = sha ?: getFileInfo(owner, repo, path, config.branch, token)?.first ?: return@runCatching
            val payload = JSONObject().apply {
                put("message", message.take(120))
                put("sha", targetSha)
                put("branch", config.branch.ifBlank { "main" })
            }.toString()
            val encoded = encodePath(path)
            val req = baseRequest("$API_BASE/repos/$owner/$repo/contents/$encoded", token)
                .delete(payload.toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 404) {
                    throw IllegalStateException("GitHub DELETE ${resp.code}")
                }
            }
        }
    }

    suspend fun pushPrompt(
        config: VaultRepoConfig,
        prompt: PromptEntryEntity,
        allPrompts: List<PromptEntryEntity>? = null
    ): Result<GitHubPushResult> = withContext(Dispatchers.IO) {
        runCatching {
            val (owner, repo) = requireValidRepo(config)
            val token = requireToken(config)
            val path = prompt.githubPath?.takeIf { it.isNotBlank() } ?: GitHubVaultPaths.buildPromptPath(prompt)
            val result = putFile(
                owner = owner,
                repo = repo,
                path = path,
                branch = config.branch,
                content = GitHubVaultPaths.serializePromptFile(prompt),
                commitMessage = "Save prompt: ${prompt.title}",
                knownSha = prompt.githubSha,
                token = token
            )
            if (allPrompts != null) {
                val updated = allPrompts.map { if (it.id == prompt.id) it.copy(githubPath = result.path) else it }
                putFile(
                    owner = owner,
                    repo = repo,
                    path = PROMPT_INDEX_PATH,
                    branch = config.branch,
                    content = GitHubVaultPaths.serializePromptIndex(updated),
                    commitMessage = "Update prompts index",
                    knownSha = null,
                    token = token
                )
            }
            result
        }
    }

    suspend fun pullSnippets(config: VaultRepoConfig): Result<List<CodeSnippetEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (owner, repo) = requireValidRepo(config)
                val token = requireToken(config)
                val indexInfo = getFileInfo(owner, repo, SNIPPET_INDEX_PATH, config.branch, token)
                    ?: return@runCatching emptyList()
                val entries = GitHubVaultPaths.parseSnippetIndex(indexInfo.second)
                entries.mapNotNull { meta ->
                    val path = meta.optString("path").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val fileInfo = getFileInfo(owner, repo, path, config.branch, token) ?: return@mapNotNull null
                    CodeSnippetEntity(
                        id = meta.optString("id").ifBlank { return@mapNotNull null },
                        title = meta.optString("title", "Untitled Snippet"),
                        language = meta.optString("language", "kotlin"),
                        code = fileInfo.second,
                        description = meta.optString("description", ""),
                        tags = meta.optString("tags", ""),
                        folderName = meta.optString("folderName", ""),
                        isFavorite = meta.optBoolean("isFavorite", false),
                        createdAt = meta.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = meta.optLong("updatedAt", System.currentTimeMillis()),
                        githubSha = fileInfo.first,
                        githubPath = path,
                        syncedAt = System.currentTimeMillis(),
                        syncDirty = false
                    )
                }
            }
        }

    suspend fun pullPrompts(config: VaultRepoConfig): Result<List<PromptEntryEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (owner, repo) = requireValidRepo(config)
                val token = requireToken(config)
                val indexInfo = getFileInfo(owner, repo, PROMPT_INDEX_PATH, config.branch, token)
                    ?: return@runCatching emptyList()
                val root = JSONObject(indexInfo.second)
                val arr = root.optJSONArray("prompts") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val meta = arr.optJSONObject(i) ?: continue
                        val path = meta.optString("path").takeIf { it.isNotBlank() } ?: continue
                        val fileInfo = getFileInfo(owner, repo, path, config.branch, token) ?: continue
                        GitHubVaultPaths.parsePromptFile(fileInfo.second, path, fileInfo.first)?.let { add(it) }
                    }
                }
            }
        }

    suspend fun pushShelfItem(
        config: VaultRepoConfig,
        item: ShelfItemEntity,
        allItems: List<ShelfItemEntity>? = null
    ): Result<GitHubPushResult> = withContext(Dispatchers.IO) {
        runCatching {
            val (owner, repo) = requireValidRepo(config)
            val token = requireToken(config)
            val path = GitHubVaultPaths.buildShelfItemPath(item)
            val result = putFile(
                owner = owner,
                repo = repo,
                path = path,
                branch = config.branch,
                content = GitHubVaultPaths.serializeShelfItemFile(item),
                commitMessage = "Save shelf item: ${item.title}",
                knownSha = null,
                token = token
            )
            if (allItems != null) {
                putFile(
                    owner = owner,
                    repo = repo,
                    path = SHELF_INDEX_PATH,
                    branch = config.branch,
                    content = GitHubVaultPaths.serializeShelfIndex(allItems),
                    commitMessage = "Update shelf index",
                    knownSha = null,
                    token = token
                )
            }
            result
        }
    }

    suspend fun deleteShelfItemRemote(
        config: VaultRepoConfig,
        shelfId: String,
        remainingItems: List<ShelfItemEntity>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!config.isConnected) return@withContext Result.success(Unit)
        runCatching {
            val (owner, repo) = requireValidRepo(config)
            val token = requireToken(config)
            val indexInfo = getFileInfo(owner, repo, SHELF_INDEX_PATH, config.branch, token)
            val targetPath = indexInfo?.second?.let { raw ->
                runCatching {
                    val arr = JSONObject(raw).optJSONArray("items") ?: return@runCatching null
                    (0 until arr.length())
                        .asSequence()
                        .mapNotNull { arr.optJSONObject(it) }
                        .firstOrNull { it.optString("shelfId") == shelfId }
                        ?.optString("path")
                        ?.takeIf { it.isNotBlank() }
                }.getOrNull()
            }
            if (targetPath != null) {
                deleteRemoteFile(config, targetPath, null, "Delete shelf item")
            }
            putFile(
                owner = owner,
                repo = repo,
                path = SHELF_INDEX_PATH,
                branch = config.branch,
                content = GitHubVaultPaths.serializeShelfIndex(remainingItems),
                commitMessage = "Update shelf index",
                knownSha = indexInfo?.first,
                token = token
            )
            Unit
        }
    }

    suspend fun pullShelfItems(config: VaultRepoConfig): Result<List<ShelfItemEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (owner, repo) = requireValidRepo(config)
                val token = requireToken(config)
                val indexInfo = getFileInfo(owner, repo, SHELF_INDEX_PATH, config.branch, token)
                    ?: return@runCatching emptyList()
                val root = JSONObject(indexInfo.second)
                val arr = root.optJSONArray("items") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val meta = arr.optJSONObject(i) ?: continue
                        val path = meta.optString("path").takeIf { it.isNotBlank() } ?: continue
                        val fileInfo = getFileInfo(owner, repo, path, config.branch, token) ?: continue
                        GitHubVaultPaths.parseShelfItemFile(fileInfo.second)?.let { add(it) }
                    }
                }
            }
        }
}
