package com.example.core.ai

import com.example.core.vault.CodeLanguage
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

data class AiCodeMetadata(
    val title: String,
    val description: String,
    val language: String,
    val tags: String,
    val folderName: String,
    val providerUsed: String
)

data class AiTextResult(
    val text: String,
    val providerUsed: String
)

data class AiPromptIdentity(
    val title: String,
    val description: String,
    val promptType: String,
    val tags: String,
    val collectionName: String,
    val providerUsed: String
)

object ChaosAiVaultParsers {
    private val VALID_PROMPT_TYPES = setOf("TEXT", "IMAGE", "CODE", "SYSTEM")

    fun parseCodeMetadata(rawJson: String, fallbackLang: String, providerUsed: String): AiCodeMetadata {
        val obj = JSONObject(rawJson.trim())
        val tagsVal = obj.opt("tags")
        val tagsStr = when (tagsVal) {
            is JSONArray -> buildList {
                for (i in 0 until tagsVal.length()) {
                    val t = tagsVal.optString(i).trim()
                    if (t.isNotEmpty()) add(t)
                }
            }.joinToString(", ")
            is String -> tagsVal.trim()
            else -> ""
        }
        val detected = CodeLanguage.fromId(obj.optString("language", fallbackLang)).id
        return AiCodeMetadata(
            title = obj.optString("title", "Code Snippet").trim().ifBlank { "Code Snippet" }.take(64),
            description = obj.optString("description", "").trim().take(200),
            language = detected,
            tags = tagsStr.take(120),
            folderName = obj.optString("folderName", "").trim().take(32),
            providerUsed = providerUsed
        )
    }

    fun parsePromptIdentity(rawJson: String, providerUsed: String): AiPromptIdentity {
        val obj = JSONObject(rawJson.trim())
        val tagsVal = obj.opt("tags")
        val tagsStr = when (tagsVal) {
            is JSONArray -> buildList {
                for (i in 0 until tagsVal.length()) {
                    val t = tagsVal.optString(i).trim()
                    if (t.isNotEmpty()) add(t)
                }
            }.joinToString(", ")
            is String -> tagsVal.trim()
            else -> ""
        }
        val rawType = obj.optString("promptType", "TEXT").trim().uppercase()
        val type = if (rawType in VALID_PROMPT_TYPES) rawType else "TEXT"
        return AiPromptIdentity(
            title = obj.optString("title", "Untitled Prompt").trim().ifBlank { "Untitled Prompt" }.take(64),
            description = obj.optString("description", "").trim().take(200),
            promptType = type,
            tags = tagsStr.take(120),
            collectionName = obj.optString("collectionName", "").trim().take(32),
            providerUsed = providerUsed
        )
    }
}

suspend fun ChaosAiEngine.suggestCodeMetadata(
    code: String,
    currentLanguage: String,
    openRouterKey: String?,
    preferredOpenRouterModel: String?,
    mode: String = "AUTO"
): Result<AiCodeMetadata> {
    if (code.isBlank()) return Result.failure(IllegalArgumentException("Enter some code first."))
    val systemPrompt = """
Analyze the code snippet and return concise metadata ONLY as valid JSON (no markdown fences):
{"title":"3-6 word clear title","description":"one short sentence","language":"kotlin|javascript|typescript|python|bash|json|sql|html|css|rust|go|yaml|markdown|text","tags":["tag1","tag2","tag3"],"folderName":"short category name"}
""".trimIndent()
    return try {
        val (raw, provider) = executeWithDualCore(
            systemPrompt = systemPrompt,
            userPrompt = "Current language hint: $currentLanguage\n\nCode:\n${code.take(4000)}",
            openRouterKey = openRouterKey,
            preferredOpenRouterModel = preferredOpenRouterModel,
            mode = mode,
            jsonMode = true
        )
        Result.success(ChaosAiVaultParsers.parseCodeMetadata(cleanJsonFences(raw), currentLanguage, provider))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun ChaosAiEngine.transformCodeSnippet(
    code: String,
    language: String,
    instruction: String,
    openRouterKey: String?,
    preferredOpenRouterModel: String?,
    mode: String = "AUTO"
): Result<AiTextResult> {
    if (code.isBlank()) return Result.failure(IllegalArgumentException("Enter some code first."))
    val systemPrompt = """
You are a senior developer helping organize a personal code snippet vault.
Follow the user's instruction accurately. If asked to refactor/clean/comment code, return ONLY the updated raw code without markdown code fences.
If asked to explain, return a crisp 2-4 bullet plain-text explanation.
""".trimIndent()
    return try {
        val (raw, provider) = executeWithDualCore(
            systemPrompt = systemPrompt,
            userPrompt = "Language: $language\nInstruction: $instruction\n\nCode:\n${code.take(5000)}",
            openRouterKey = openRouterKey,
            preferredOpenRouterModel = preferredOpenRouterModel,
            mode = mode,
            jsonMode = false
        )
        val cleaned = raw.trim()
            .removePrefix("```$language").removePrefix("```")
            .removeSuffix("```").trim()
        Result.success(AiTextResult(text = cleaned, providerUsed = provider))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun ChaosAiEngine.suggestPromptIdentity(
    body: String,
    bodyFormat: String,
    openRouterKey: String?,
    preferredOpenRouterModel: String?,
    mode: String = "AUTO"
): Result<AiPromptIdentity> {
    if (body.isBlank()) return Result.failure(IllegalArgumentException("Write your prompt body first."))
    val systemPrompt = """
Analyze the AI prompt and return metadata ONLY as valid JSON (no markdown fences):
{"title":"3-6 word catchy title","description":"one short sentence describing what it produces","promptType":"TEXT|IMAGE|CODE|SYSTEM","tags":["tag1","tag2","tag3"],"collectionName":"workflow or collection name"}
""".trimIndent()
    return try {
        val (raw, provider) = executeWithDualCore(
            systemPrompt = systemPrompt,
            userPrompt = "Format: $bodyFormat\n\nPrompt:\n${body.take(4000)}",
            openRouterKey = openRouterKey,
            preferredOpenRouterModel = preferredOpenRouterModel,
            mode = mode,
            jsonMode = true
        )
        Result.success(ChaosAiVaultParsers.parsePromptIdentity(cleanJsonFences(raw), provider))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun ChaosAiEngine.optimizePromptBody(
    body: String,
    bodyFormat: String,
    promptType: String,
    openRouterKey: String?,
    preferredOpenRouterModel: String?,
    mode: String = "AUTO"
): Result<AiTextResult> {
    if (body.isBlank()) return Result.failure(IllegalArgumentException("Write your prompt body first."))
    val systemPrompt = """
You are a prompt engineer refining a reusable prompt for a personal Prompt Vault.
- Make it clearer, sharper, and higher-signal while keeping the user's intent.
- Preserve every {{variable}} placeholder token EXACTLY as written.
- If Format is JSON, return ONLY valid JSON with no markdown fences.
- If Format is NORMAL, return ONLY the improved prompt text with no preamble.
- Tailor style for promptType=$promptType (IMAGE = vivid visual descriptors, composition, lighting, style; CODE = constraints, edge cases, format; TEXT/SYSTEM = role, goal, constraints, output format).
""".trimIndent()
    return try {
        val (raw, provider) = executeWithDualCore(
            systemPrompt = systemPrompt,
            userPrompt = "Prompt to optimize:\n${body.take(5000)}",
            openRouterKey = openRouterKey,
            preferredOpenRouterModel = preferredOpenRouterModel,
            mode = mode,
            jsonMode = bodyFormat.equals("JSON", ignoreCase = true)
        )
        val cleaned = if (bodyFormat.equals("JSON", ignoreCase = true)) {
            cleanJsonFences(raw)
        } else {
            raw.trim()
        }
        Result.success(AiTextResult(text = cleaned, providerUsed = provider))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
