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

        val FREE_MODELS = listOf(
            OpenRouterModelOption(
                id = "meta-llama/llama-3.3-70b-instruct:free",
                displayName = "Llama 3.3 70B (Free)",
                description = "High intelligence 70B parameter model by Meta"
            ),
            OpenRouterModelOption(
                id = "google/gemini-2.0-flash-lite-preview-02-05:free",
                displayName = "Gemini 2.0 Flash Lite (Free)",
                description = "Ultra-fast low-latency free preview"
            ),
            OpenRouterModelOption(
                id = "deepseek/deepseek-r1:free",
                displayName = "DeepSeek R1 (Free)",
                description = "Strong open reasoning model"
            ),
            OpenRouterModelOption(
                id = "mistralai/mistral-7b-instruct:free",
                displayName = "Mistral 7B (Free)",
                description = "Snappy compact model for quick tasks"
            ),
            OpenRouterModelOption(
                id = "qwen/qwen-2.5-coder-32b-instruct:free",
                displayName = "Qwen 2.5 Coder 32B (Free)",
                description = "Great for structured JSON and categorization"
            )
        )
    }

    suspend fun complete(
        apiKey: String,
        systemPrompt: String?,
        userPrompt: String,
        modelId: String = FREE_MODELS.first().id,
        temperature: Double = 0.3,
        jsonMode: Boolean = false
    ): Result<OpenRouterResponse> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("OpenRouter API key is not configured."))
        }

        try {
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
                    Log.w(TAG, "OpenRouter call failed: $errorMsg")
                    return@withContext Result.failure(IOException(errorMsg))
                }

                val json = JSONObject(responseBody)
                val choices = json.optJSONArray("choices")
                if (choices == null || choices.length() == 0) {
                    return@withContext Result.failure(IOException("Empty response choices from OpenRouter"))
                }
                val firstChoice = choices.getJSONObject(0)
                val msg = firstChoice.optJSONObject("message")
                val content = msg?.optString("content").orEmpty().trim()
                val usedModel = json.optString("model", modelId)
                val usage = json.optJSONObject("usage")
                val tokens = usage?.optInt("total_tokens", 0) ?: 0

                Result.success(OpenRouterResponse(text = content, modelUsed = usedModel, totalTokens = tokens))
            }
        } catch (e: Exception) {
            Log.e(TAG, "OpenRouter network error", e)
            Result.failure(e)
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
