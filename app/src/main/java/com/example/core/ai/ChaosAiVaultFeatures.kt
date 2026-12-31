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

data class AiCodeFormatResult(
    val detectedLanguage: String,
    val formattedCode: String,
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

    fun parseCodeFormatResult(rawResponse: String, fallbackLang: String, providerUsed: String): AiCodeFormatResult {
        val trimmed = rawResponse.trim()
        val parsed = runCatching {
            val obj = JSONObject(trimmed)
            val codeText = obj.optString("code", "").trimEnd()
            if (codeText.isBlank()) return@runCatching null
            val rawLang = obj.optString("language", "").trim()
            val detected = if (rawLang.isBlank()) {
                CodeLanguage.fromId(fallbackLang).id
            } else {
                CodeLanguage.fromId(rawLang).id
            }
            AiCodeFormatResult(
                detectedLanguage = detected,
                formattedCode = stripCodeFences(codeText),
                providerUsed = providerUsed
            )
        }.getOrNull()
        if (parsed != null) return parsed

        return AiCodeFormatResult(
            detectedLanguage = CodeLanguage.fromId(fallbackLang).id,
            formattedCode = stripCodeFences(trimmed),
            providerUsed = providerUsed
        )
    }

    private fun stripCodeFences(raw: String): String {
        var s = raw.trim()
        if (s.startsWith("```")) {
            val newlineIdx = s.indexOf('\n')
            if (newlineIdx > 0) {
                s = s.substring(newlineIdx + 1)
            } else {
                s = s.removePrefix("```")
            }
        }
        if (s.endsWith("```")) {
            s = s.removeSuffix("```")
        }
        return s.trim()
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
Analyze the code snippet and detect its ACTUAL programming/scripting language directly from the code (do NOT blindly trust the hint).
Return concise metadata ONLY as valid JSON (no markdown fences):
{"title":"3-6 word clear title","description":"one short sentence","language":"kotlin|javascript|typescript|python|bash|powershell|json|sql|html|css|rust|go|yaml|markdown|text","tags":["tag1","tag2","tag3"],"folderName":"short category name"}
""".trimIndent()
    return try {
        val (raw, provider) = executeWithDualCore(
            systemPrompt = systemPrompt,
            userPrompt = "Current selected language hint (may be wrong): $currentLanguage\n\nCode:\n${code.take(4000)}",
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

suspend fun ChaosAiEngine.cleanAndFormatCodeWithDetection(
    code: String,
    currentLanguage: String,
    openRouterKey: String?,
    preferredOpenRouterModel: String?,
    mode: String = "AUTO"
): Result<AiCodeFormatResult> {
    if (code.isBlank()) return Result.failure(IllegalArgumentException("Enter some code first."))
    val systemPrompt = """
You are a senior developer cleaning and formatting a snippet inside a personal Code Vault.
Rules (STRICT):
1. First, detect the ACTUAL programming/scripting language directly from the code syntax. Ignore the current language hint if it does not match the code.
2. NEVER translate, convert, or rewrite the code into a different language (for example, keep PowerShell as PowerShell, Bash as Bash, Kotlin as Kotlin).
3. Clean indentation, spacing, readability, and add brief helpful comments using the detected language's comment syntax without changing behavior.
4. Return ONLY valid JSON (no markdown code fences, no preamble):
{"language":"kotlin|javascript|typescript|python|bash|powershell|json|sql|html|css|rust|go|yaml|markdown|text","code":"the formatted raw code with real newlines escaped as \\n"}
""".trimIndent()
    return try {
        val (raw, provider) = executeWithDualCore(
            systemPrompt = systemPrompt,
            userPrompt = "Current selected language hint (may be wrong — trust the code itself): $currentLanguage\n\nCode:\n${code.take(5000)}",
            openRouterKey = openRouterKey,
            preferredOpenRouterModel = preferredOpenRouterModel,
            mode = mode,
            jsonMode = true
        )
        Result.success(
            ChaosAiVaultParsers.parseCodeFormatResult(
                rawResponse = cleanJsonFences(raw),
                fallbackLang = currentLanguage,
                providerUsed = provider
            )
        )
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
Detect the actual language directly from the code itself and never translate it into a different language.
Follow the user's instruction accurately. If asked to refactor/clean/comment code, return ONLY the updated raw code without markdown code fences.
If asked to explain, return a crisp 2-4 bullet plain-text explanation.
""".trimIndent()
    return try {
        val (raw, provider) = executeWithDualCore(
            systemPrompt = systemPrompt,
            userPrompt = "Hint (may be outdated): $language\nInstruction: $instruction\n\nCode:\n${code.take(5000)}",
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
