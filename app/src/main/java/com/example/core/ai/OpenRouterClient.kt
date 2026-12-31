package com.example.core.ai

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class OpenRouterModelOption(
    val id: String,
    val displayName: String,
    val description: String
)

data class OpenRouterResponse(
    val text: String,
    val modelUsed: String,
    val totalTokens: Int = 0
)

/**
 * Lightweight client for OpenRouter free models (OpenAI-compatible REST API).
 * Used as automatic fallback when Gemini free quota is exhausted.
 */
class OpenRouterClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val TAG = "OpenRouterClient"
        const val BASE_URL = "https://openrouter.ai/api/v1/chat/completions"
        const val MODELS_URL = "https://openrouter.ai/api/v1/models"
        const val AUTO_FREE_ROUTER = "openrouter/free"
        private const val LIVE_MODELS_CACHE_TTL_MS = 30 * 60 * 1000L

        @Volatile
        private var cachedLiveFreeModels: List<String> = emptyList()

        @Volatile
        private var cachedLiveFreeModelsAtMs: Long = 0L

        private val RETIRED_FREE_MODELS = setOf(
            "meta-llama/llama-3.3-70b-instruct:free",
            "google/gemini-2.0-flash-lite-preview-02-05:free"
        )

        val FREE_MODELS = listOf(
            OpenRouterModelOption(
                id = AUTO_FREE_ROUTER,
                displayName = "Auto Free Router (Recommended)",
                description = "Automatically selects an active zero-cost OpenRouter model"
            ),
            OpenRouterModelOption(
                id = "deepseek/deepseek-r1:free",
                displayName = "DeepSeek R1 (Free)",
                description = "Strong open reasoning model (auto-fallback if busy)"
            ),
            OpenRouterModelOption(
                id = "qwen/qwen-2.5-coder-32b-instruct:free",
                displayName = "Qwen 2.5 Coder 32B (Free)",
                description = "Great for code snippets & JSON (auto-fallback if busy)"
            ),
            OpenRouterModelOption(
                id = "mistralai/mistral-7b-instruct:free",
                displayName = "Mistral 7B (Free)",
                description = "Compact fast model (auto-fallback if busy)"
            )
        )

        fun normalizeModelId(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty() || trimmed in RETIRED_FREE_MODELS) {
                return AUTO_FREE_ROUTER
            }
            return trimmed
        }

        internal fun buildCandidateModels(requestedModelId: String): List<String> {
            val primary = normalizeModelId(requestedModelId)
            return (listOf(primary, AUTO_FREE_ROUTER) + FREE_MODELS.map { it.id }).distinct()
        }

        internal fun isRetryableModelError(httpCode: Int, errorMsg: String): Boolean {
            val lower = errorMsg.lowercase()
            val isModelAvailabilityIssue = listOf(
                "unavailable for free",
                "paid version",
                "no endpoints found",
                "not a valid model",
                "invalid model",
                "not found",
                "deprecated",
                "rate limit",
                "overloaded",
                "temporarily",
                "provider returned error",
                "no allowed providers",
                "credits"
            ).any { it in lower }
            if (isModelAvailabilityIssue) {
                return true
            }
            if (httpCode == 401 || httpCode == 403) {
                return false
            }
            return httpCode in setOf(402, 404, 408, 429, 500, 502, 503, 504)
        }

        internal fun parseLiveFreeModels(rawJson: String, maxCount: Int = 6): List<String> {
            return runCatching {
                val root = JSONObject(rawJson)
                val data = root.optJSONArray("data") ?: return emptyList()
                buildList {
                    for (i in 0 until data.length()) {
                        val item = data.optJSONObject(i) ?: continue
                        val id = item.optString("id").trim()
                        if (id.isEmpty() || id in RETIRED_FREE_MODELS) continue
                        val pricing = item.optJSONObject("pricing")
                        val promptPrice = pricing?.optString("prompt")?.toDoubleOrNull()
                        val completionPrice = pricing?.optString("completion")?.toDoubleOrNull()
                        val isZeroCost = (promptPrice == 0.0 && completionPrice == 0.0) || id.endsWith(":free")
                        if (isZeroCost && id.endsWith(":free")) {
                            add(id)
                        }
                        if (size >= maxCount) break
                    }
                }
            }.getOrDefault(emptyList())
        }

        internal fun isJsonFormatUnsupported(errorMsg: String): Boolean {
            val lower = errorMsg.lowercase()
            return "response_format" in lower ||
                "json_object" in lower ||
                "structured output" in lower ||
                "json mode" in lower
        }
    }

    suspend fun complete(
        apiKey: String,
        systemPrompt: String?,
        userPrompt: String,
        modelId: String = AUTO_FREE_ROUTER,
        temperature: Double = 0.3,
        jsonMode: Boolean = false
    ): Result<OpenRouterResponse> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("OpenRouter API key is not configured."))
        }

        val staticCandidates = buildCandidateModels(modelId)
        val attempted = mutableSetOf<String>()
        var lastError: Exception? = null

        suspend fun tryCandidateList(list: List<String>): OpenRouterResponse? {
            for (candidate in list) {
                if (!attempted.add(candidate)) continue
                var tryJsonMode = jsonMode
                var attempts = 0
                while (attempts < 2) {
                    attempts++
                    val outcome = executeSingleRequest(
                        apiKey = apiKey,
                        systemPrompt = systemPrompt,
                        userPrompt = userPrompt,
                        modelId = candidate,
                        temperature = temperature,
                        jsonMode = tryJsonMode
                    )
                    when (outcome) {
                        is SingleAttemptResult.Success -> {
                            if (outcome.response.text.isNotBlank()) {
                                return outcome.response
                            }
                            lastError = IOException("[$candidate] Empty response")
                            break // try next model
                        }
                        is SingleAttemptResult.Failure -> {
                            lastError = IOException("[$candidate] ${outcome.message}")
                            if (tryJsonMode && isJsonFormatUnsupported(outcome.message)) {
                                Log.w(TAG, "Model $candidate rejected jsonMode; retrying plain text")
                                tryJsonMode = false
                                continue
                            }
                            if (isRetryableModelError(outcome.httpCode, outcome.message)) {
                                Log.w(TAG, "Model $candidate unavailable (${outcome.httpCode}); trying next free fallback")
                                break // try next model
                            }
                            throw lastError!!
                        }
                    }
                }
            }
            return null
        }

        try {
            tryCandidateList(staticCandidates)?.let { return@withContext Result.success(it) }

            val liveFallbacks = fetchLiveFreeModels(apiKey)
            if (liveFallbacks.isNotEmpty()) {
                tryCandidateList(liveFallbacks)?.let { return@withContext Result.success(it) }
            }
        } catch (authOrFatal: Exception) {
            return@withContext Result.failure(authOrFatal)
        }

        Result.failure(lastError ?: IOException("All OpenRouter free models failed."))
    }

    private fun fetchLiveFreeModels(apiKey: String): List<String> {
        val now = System.currentTimeMillis()
        if (cachedLiveFreeModels.isNotEmpty() && now - cachedLiveFreeModelsAtMs < LIVE_MODELS_CACHE_TTL_MS) {
            return cachedLiveFreeModels
        }
        return runCatching {
            val req = Request.Builder()
                .url(MODELS_URL)
                .addHeader("Authorization", "Bearer ${apiKey.trim()}")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val parsed = parseLiveFreeModels(resp.body?.string().orEmpty())
                if (parsed.isNotEmpty()) {
                    cachedLiveFreeModels = parsed
                    cachedLiveFreeModelsAtMs = now
                }
                parsed
            }
        }.getOrDefault(emptyList())
    }

    private sealed class SingleAttemptResult {
        data class Success(val response: OpenRouterResponse) : SingleAttemptResult()
        data class Failure(val httpCode: Int, val message: String) : SingleAttemptResult()
    }

    private fun executeSingleRequest(
        apiKey: String,
        systemPrompt: String?,
        userPrompt: String,
        modelId: String,
        temperature: Double,
        jsonMode: Boolean
    ): SingleAttemptResult {
        return try {
            val root = JSONObject()
            root.put("model", modelId)
            root.put("temperature", temperature)
            if (jsonMode) {
                root.put("response_format", JSONObject().put("type", "json_object"))
            }

            val messages = JSONArray()
            if (!systemPrompt.isNullOrBlank()) {
                messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
            }
            messages.put(JSONObject().put("role", "user").put("content", userPrompt))
            root.put("messages", messages)

            val body = root.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(BASE_URL)
                .addHeader("Authorization", "Bearer ${apiKey.trim()}")
                .addHeader("HTTP-Referer", "https://blackouthome.app")
                .addHeader("X-Title", "Blackout Home Launcher")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorMsg = parseErrorMessage(responseBody) ?: "HTTP ${response.code}: ${response.message}"
                    Log.w(TAG, "OpenRouter call failed for $modelId: $errorMsg")
                    return SingleAttemptResult.Failure(response.code, errorMsg)
                }

                val json = JSONObject(responseBody)
                val choices = json.optJSONArray("choices")
                if (choices == null || choices.length() == 0) {
                    return SingleAttemptResult.Failure(502, "Empty response choices from OpenRouter ($modelId)")
                }
                val firstChoice = choices.getJSONObject(0)
                val msg = firstChoice.optJSONObject("message")
                val content = msg?.optString("content").orEmpty().trim()
                val usedModel = json.optString("model", modelId)
                val usage = json.optJSONObject("usage")
                val tokens = usage?.optInt("total_tokens", 0) ?: 0

                SingleAttemptResult.Success(
                    OpenRouterResponse(text = content, modelUsed = usedModel, totalTokens = tokens)
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "OpenRouter network error for $modelId", e)
            SingleAttemptResult.Failure(0, e.message ?: "Network error")
        }
    }

    private fun parseErrorMessage(jsonStr: String): String? {
        return runCatching {
            val obj = JSONObject(jsonStr)
            val err = obj.optJSONObject("error")
            err?.optString("message") ?: obj.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }
}
