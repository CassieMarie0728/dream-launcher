package com.example.core.ai

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.core.data.local.AppEntry
import com.example.ui.theme.normalizeHexColor
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

data class AiAppExplanation(
    val explanation: String,
    val suggestedTags: List<String> = emptyList(),
    val providerUsed: String
)

data class AiCategoryProposal(
    val folderName: String,
    val reason: String,
    val accentHex: String,
    val componentKeys: List<String>
)

data class AiDreamedTheme(
    val title: String,
    val bgHex: String,
    val surfaceHex: String,
    val accentHex: String,
    val textPrimaryHex: String,
    val textMutedHex: String,
    val badgeColorHex: String,
    val description: String,
    val providerUsed: String
)

data class AiRuntimeDiagnostics(
    val buildType: String,
    val isDebug: Boolean,
    val hasAppContext: Boolean,
    val firebaseAppsCount: Int,
    val hasGoogleAppIdRes: Boolean,
    val hasFirebaseOptions: Boolean,
    val openRouterSource: String
) {
    val firebaseReady: Boolean
        get() = firebaseAppsCount > 0 || (hasGoogleAppIdRes && hasFirebaseOptions)

    val openRouterReady: Boolean
        get() = openRouterSource == "Saved in Settings" || openRouterSource == "Secrets (BuildConfig)"

    fun toCompactTag(): String =
        "build=$buildType, google_app_id=$hasGoogleAppIdRes, opts=$hasFirebaseOptions, apps=$firebaseAppsCount, OR=$openRouterSource"
}

class ChaosAiEngine(
    private val openRouterClient: OpenRouterClient = OpenRouterClient(),
    private val appContext: Context? = null
) {
    companion object {
        private const val TAG = "ChaosAiEngine"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 30_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }

    @Volatile
    private var personalityPreset: String = AiPersonalityPreset.TACTICAL.id

    @Volatile
    private var customPersonality: String = ""

    fun updatePersonality(presetId: String, customInstructions: String) {
        personalityPreset = AiPersonalityPreset.fromId(presetId).id
        customPersonality = AiPersonalityHelper.sanitizeCustomInstructions(customInstructions)
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryGeminiModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val secondaryGeminiModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientGeminiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun ensureFirebaseAppReady() {
        val ctx = appContext ?: return
        if (FirebaseApp.getApps(ctx).isEmpty()) {
            val resId = runCatching {
                ctx.resources.getIdentifier("google_app_id", "string", ctx.packageName)
            }.getOrDefault(0)
            val hasOpts = runCatching { FirebaseOptions.fromResource(ctx) != null }.getOrDefault(false)
            val initialized = try {
                FirebaseApp.initializeApp(ctx)
            } catch (e: Exception) {
                throw IllegalStateException(
                    "FirebaseApp.initializeApp threw ${e.javaClass.simpleName}: ${e.message ?: "unknown"} (google_app_id=${resId != 0}, opts=$hasOpts)",
                    e
                )
            }
            if (initialized == null) {
                throw IllegalStateException(
                    if (resId == 0) {
                        "Firebase config (google_app_id) is missing in this APK build (opts=$hasOpts)."
                    } else {
                        "FirebaseApp failed to initialize in this process (google_app_id=true, opts=$hasOpts)."
                    }
                )
            }
        }
    }

    private fun readBuildConfigOpenRouterRaw(name: String): String? =
        runCatching {
            BuildConfig::class.java.getField(name).get(null) as? String
        }.getOrNull()?.trim()

    private fun isRealSecretValue(value: String?): Boolean {
        val trimmed = value?.trim().orEmpty()
        return trimmed.isNotEmpty() && !trimmed.endsWith("_DEFAULT_VALUE")
    }

    private fun classifyOpenRouterKeySource(userCustomKey: String?): String {
        if (!userCustomKey.isNullOrBlank()) return "Saved in Settings"

        val direct = BuildConfig.OPENROUTER_API_KEY.trim()
        if (isRealSecretValue(direct)) return "Secrets (BuildConfig)"
        var sawPlaceholder = direct.endsWith("_DEFAULT_VALUE")

        for (name in listOf("OPEN_ROUTER_API_KEY", "OPENROUTER_KEY")) {
            val reflected = readBuildConfigOpenRouterRaw(name) ?: continue
            if (isRealSecretValue(reflected)) return "Secrets (BuildConfig)"
            if (reflected.endsWith("_DEFAULT_VALUE")) sawPlaceholder = true
        }

        return when {
            sawPlaceholder -> "Default placeholder"
            direct.isEmpty() -> "Empty"
            else -> "Missing"
        }
    }

    fun inspectDiagnostics(userOpenRouterKey: String?): AiRuntimeDiagnostics {
        val ctx = appContext
        val appsCount = if (ctx != null) {
            runCatching { FirebaseApp.getApps(ctx).size }.getOrDefault(0)
        } else {
            0
        }
        val hasAppIdRes = if (ctx != null) {
            runCatching {
                ctx.resources.getIdentifier("google_app_id", "string", ctx.packageName) != 0
            }.getOrDefault(false)
        } else {
            false
        }
        val hasOptions = if (ctx != null) {
            runCatching { FirebaseOptions.fromResource(ctx) != null }.getOrDefault(false)
        } else {
            false
        }
        return AiRuntimeDiagnostics(
            buildType = BuildConfig.BUILD_TYPE,
            isDebug = BuildConfig.DEBUG,
            hasAppContext = ctx != null,
            firebaseAppsCount = appsCount,
            hasGoogleAppIdRes = hasAppIdRes,
            hasFirebaseOptions = hasOptions,
            openRouterSource = classifyOpenRouterKeySource(userOpenRouterKey)
        )
    }

    private fun resolveOpenRouterKey(userCustomKey: String?): String {
        if (!userCustomKey.isNullOrBlank()) return userCustomKey.trim()

        val direct = BuildConfig.OPENROUTER_API_KEY.trim()
        if (isRealSecretValue(direct)) return direct

        for (name in listOf("OPEN_ROUTER_API_KEY", "OPENROUTER_KEY")) {
            val reflected = readBuildConfigOpenRouterRaw(name)
            if (isRealSecretValue(reflected)) return reflected!!
        }
        return ""
    }

    /**
     * Executes prompt via Gemini Free Tier with split-timeout failover,
     * falling back to OpenRouter free models if rate limits or timeouts hit.
     */
    internal suspend fun executeWithDualCore(
        systemPrompt: String?,
        userPrompt: String,
        openRouterKey: String?,
        preferredOpenRouterModel: String?,
        mode: String = "AUTO",
        jsonMode: Boolean = false
    ): Pair<String, String> {
        val styledSystemPrompt = AiPersonalityHelper.applyPersonality(
            baseSystemPrompt = systemPrompt,
            presetId = personalityPreset,
            customInstructions = customPersonality,
            jsonMode = jsonMode
        )
        val effectiveOpenRouterKey = resolveOpenRouterKey(openRouterKey)
        val selectedOpenRouterModel = preferredOpenRouterModel?.takeIf { it.isNotBlank() }
            ?: OpenRouterClient.FREE_MODELS.first().id

        // Mode 1: OpenRouter Only
        if (mode == "OPENROUTER_ONLY") {
            if (effectiveOpenRouterKey.isBlank()) {
                throw IllegalStateException("OpenRouter is set as primary, but no API key is configured. Add one in Launcher Settings.")
            }
            val res = openRouterClient.complete(
                apiKey = effectiveOpenRouterKey,
                systemPrompt = styledSystemPrompt,
                userPrompt = userPrompt,
                modelId = selectedOpenRouterModel,
                jsonMode = jsonMode
            ).getOrThrow()
            return res.text to "OpenRouter (${shortenModelName(res.modelUsed)})"
        }

        // Mode 2: Try Gemini First (AUTO or GEMINI_ONLY)
        var geminiError: Exception? = null
        var firebaseUnavailable = false
        try {
            ensureFirebaseAppReady()
            val text = withTimeout(PRIMARY_TIMEOUT_MS) {
                val fullPrompt = if (styledSystemPrompt.isNullOrBlank()) userPrompt else "$styledSystemPrompt\n\n$userPrompt"
                primaryGeminiModel.generateContent(fullPrompt).text.orEmpty().trim()
            }
            if (text.isNotBlank()) {
                return text to "Gemini Free"
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out, trying Gemini Flash-Lite fallback", e)
            geminiError = e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (
                msg.contains("FirebaseApp", ignoreCase = true) ||
                msg.contains("google_app_id", ignoreCase = true) ||
                msg.contains("FirebaseOptions", ignoreCase = true) ||
                msg.contains("Firebase config", ignoreCase = true)
            ) {
                firebaseUnavailable = true
            }
            if (!isTransientGeminiFailure(e) && mode != "AUTO") throw e
            Log.w(TAG, "Primary Gemini error; falling back", e)
            geminiError = e
        }

        // Attempt Gemini secondary fallback (skip when FirebaseApp itself is not initialized)
        if (!firebaseUnavailable) {
            try {
                val text = withTimeout(FALLBACK_TIMEOUT_MS) {
                    val fullPrompt = if (styledSystemPrompt.isNullOrBlank()) userPrompt else "$styledSystemPrompt\n\n$userPrompt"
                    secondaryGeminiModel.generateContent(fullPrompt).text.orEmpty().trim()
                }
                if (text.isNotBlank()) {
                    return text to "Gemini Flash-Lite"
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Secondary Gemini model timed out", e)
                geminiError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Secondary Gemini model failed", e)
                geminiError = e
            }
        }

        // Mode 3: Automatic fallback to OpenRouter if enabled and key present
        if (mode == "AUTO" && effectiveOpenRouterKey.isNotBlank()) {
            Log.i(TAG, "Gemini unavailable; seamlessly failing over to OpenRouter ($selectedOpenRouterModel)")
            val openRouterRes = openRouterClient.complete(
                apiKey = effectiveOpenRouterKey,
                systemPrompt = styledSystemPrompt,
                userPrompt = userPrompt,
                modelId = selectedOpenRouterModel,
                jsonMode = jsonMode
            )
            if (openRouterRes.isSuccess) {
                val res = openRouterRes.getOrThrow()
                return res.text to "OpenRouter (${shortenModelName(res.modelUsed)})"
            } else {
                val orError = openRouterRes.exceptionOrNull()
                Log.e(TAG, "OpenRouter fallback also failed", orError)
                throw IllegalStateException(
                    "Gemini: ${geminiError?.message ?: "unavailable"} | OpenRouter: ${orError?.message ?: "failed"}"
                )
            }
        }

        if (firebaseUnavailable && effectiveOpenRouterKey.isBlank()) {
            val diag = inspectDiagnostics(openRouterKey)
            val causeDetail = geminiError?.message?.takeIf { it.isNotBlank() }
                ?: "FirebaseApp is not initialized in this APK build."
            throw IllegalStateException(
                "$causeDetail [${diag.toCompactTag()}] — paste an OpenRouter key in Settings > Chaos AI if this build has no injected Secrets."
            )
        }

        throw geminiError ?: IllegalStateException("Unable to generate response from AI engines.")
    }

    /**
     * Generates a short one-line vibe check so users can preview the active AI personality live.
     */
    suspend fun previewPersonality(
        presetId: String,
        customInstructions: String,
        openRouterKey: String?,
        preferredOpenRouterModel: String?,
        mode: String = "AUTO"
    ): Result<Pair<String, String>> = runCatching {
        val previousPreset = personalityPreset
        val previousCustom = customPersonality
        try {
            updatePersonality(presetId, customInstructions)
            executeWithDualCore(
                systemPrompt = "You are the built-in AI inside Blackout Home, an Android launcher. Reply in one punchy, fun sentence (max 24 words) introducing your vibe. Plain text only, no quotes.",
                userPrompt = "Say hi and let me know you're ready to organize my chaotic phone.",
                openRouterKey = openRouterKey,
                preferredOpenRouterModel = preferredOpenRouterModel,
                mode = mode,
                jsonMode = false
            )
        } finally {
            personalityPreset = previousPreset
            customPersonality = previousCustom
        }
    }

    /**
     * Explains what an unknown app is and why a user might keep or use it in 1 concise sentence.
     */
    suspend fun explainApp(
        app: AppEntry,
        openRouterKey: String?,
        preferredOpenRouterModel: String?,
        mode: String = "AUTO"
    ): Result<AiAppExplanation> = runCatching {
        val systemPrompt = "You are an assistant in Blackout Home Android launcher. " +
            "Your job is to identify mystery installed apps for a user sorting their phone. " +
            "Respond in 1 concise, clear sentence (maximum 22 words) explaining what the app does and its primary value. " +
            "No markdown, no bullet points, no fluff, no quotes. " +
            "Then on a new line output: TAGS: tag1, tag2 (max 3 comma-separated category tags)."

        val userPrompt = buildString {
            append("App Label: ").append(app.customLabel ?: app.label).append("\n")
            append("Package: ").append(app.packageName).append("\n")
            if (!app.notes.isNullOrBlank()) append("Existing Notes: ").append(app.notes).append("\n")
            if (!app.customTags.isNullOrBlank()) append("Tags: ").append(app.customTags).append("\n")
            if (!app.webUrl.isNullOrBlank()) append("Web Link: ").append(app.webUrl).append("\n")
        }

        val (rawResponse, provider) = executeWithDualCore(
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            openRouterKey = openRouterKey,
            preferredOpenRouterModel = preferredOpenRouterModel,
            mode = mode
        )

        val lines = rawResponse.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val tagsLine = lines.find { it.startsWith("TAGS:", ignoreCase = true) }
        val explanationLine = lines.firstOrNull { !it.startsWith("TAGS:", ignoreCase = true) } ?: rawResponse

        val tags = tagsLine?.substringAfter(":")?.split(',', ';')
            ?.map { it.trim().removePrefix("#") }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        AiAppExplanation(
            explanation = explanationLine.trim().removeSurrounding("\""),
            suggestedTags = tags,
            providerUsed = provider
        )
    }

    /**
     * Proposes smart folder groupings for a list of unsorted apps.
     */
    suspend fun autoCategorizeApps(
        apps: List<AppEntry>,
        existingFolderNames: List<String>,
        openRouterKey: String?,
        preferredOpenRouterModel: String?,
        mode: String = "AUTO"
    ): Result<List<AiCategoryProposal>> = runCatching {
        if (apps.isEmpty()) return@runCatching emptyList()

        val sampleApps = apps.take(45)
        val systemPrompt = "You are an expert mobile organizer for Blackout Home. " +
            "Analyze the given list of Android apps and organize them into 2 to 6 logical folders. " +
            "Whenever appropriate, prefer placing apps into these existing folders: [${existingFolderNames.joinToString(", ")}]. " +
            "Respond ONLY with a valid JSON array of objects. No markdown code blocks, no preamble. " +
            "Each object must have:\n" +
            "\"folderName\": string (short folder title, e.g. 'Social & Comms', 'Finance War Room')\n" +
            "\"reason\": string (1 short phrase why these apps belong together)\n" +
            "\"accentHex\": string (hex color like '#FF9800', '#38BDF8', '#4CAF50')\n" +
            "\"componentKeys\": array of strings matching the exact componentKey of the assigned apps."

        val appsJson = JSONArray()
        sampleApps.forEach { a ->
            val obj = JSONObject()
            obj.put("key", a.componentKey)
            obj.put("name", a.customLabel ?: a.label)
            obj.put("pkg", a.packageName)
            appsJson.put(obj)
        }
        val userPrompt = "Unsorted Apps:\n$appsJson"

        val (rawResponse, _) = executeWithDualCore(
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            openRouterKey = openRouterKey,
            preferredOpenRouterModel = preferredOpenRouterModel,
            mode = mode,
            jsonMode = true
        )

        val cleaned = cleanJsonFences(rawResponse)
        val array = if (cleaned.startsWith("[")) JSONArray(cleaned) else JSONObject(cleaned).optJSONArray("folders") ?: JSONArray()
        val proposals = mutableListOf<AiCategoryProposal>()
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val name = item.getString("folderName").trim()
            val reason = item.optString("reason", "Organized by AI")
            val hex = normalizeHexColor(item.optString("accentHex")) ?: "#981518"
            val keysArr = item.optJSONArray("componentKeys") ?: JSONArray()
            val keys = mutableListOf<String>()
            for (k in 0 until keysArr.length()) {
                keys.add(keysArr.getString(k))
            }
            if (keys.isNotEmpty()) {
                proposals.add(
                    AiCategoryProposal(
                        folderName = name,
                        reason = reason,
                        accentHex = hex,
                        componentKeys = keys
                    )
                )
            }
        }
        proposals
    }

    /**
     * Generates a complete launcher color theme from a natural language aesthetic prompt.
     */
    suspend fun dreamTheme(
        prompt: String,
        openRouterKey: String?,
        preferredOpenRouterModel: String?,
        mode: String = "AUTO"
    ): Result<AiDreamedTheme> = runCatching {
        val systemPrompt = "You are a color theory designer for Blackout Home, a dark minimalist Android launcher. " +
            "Generate a complete, high-contrast dark theme palette matching the user's vibe prompt. " +
            "Strict contrast requirement: background must be very dark (#080808 to #1A1A1E), surfaces must be lifted dark (#16161C to #2A2A34), textPrimary must be high contrast light (#F2F4F6 to #FFFFFF), textMuted must be readable (#8F96A0 to #AAB2BD). " +
            "Respond ONLY with a valid JSON object with keys: title, bgHex, surfaceHex, accentHex, textPrimaryHex, textMutedHex, badgeColorHex, description. " +
            "No markdown code blocks, no preamble."

        val (rawResponse, provider) = executeWithDualCore(
            systemPrompt = systemPrompt,
            userPrompt = "Theme Vibe Prompt: \"$prompt\"",
            openRouterKey = openRouterKey,
            preferredOpenRouterModel = preferredOpenRouterModel,
            mode = mode,
            jsonMode = true
        )

        val cleaned = cleanJsonFences(rawResponse)
        val json = JSONObject(cleaned)
        val accent = normalizeHexColor(json.optString("accentHex")) ?: "#981518"
        AiDreamedTheme(
            title = json.optString("title", prompt.take(24)),
            bgHex = normalizeHexColor(json.optString("bgHex")) ?: "#0B0F0F",
            surfaceHex = normalizeHexColor(json.optString("surfaceHex")) ?: "#15191C",
            accentHex = accent,
            textPrimaryHex = normalizeHexColor(json.optString("textPrimaryHex")) ?: "#F2F4F5",
            textMutedHex = normalizeHexColor(json.optString("textMutedHex")) ?: "#9AA3AB",
            badgeColorHex = normalizeHexColor(json.optString("badgeColorHex")) ?: accent,
            description = json.optString("description", "AI-crafted palette for \"$prompt\""),
            providerUsed = provider
        )
    }

    internal fun cleanJsonFences(raw: String): String {
        var s = raw.trim()
        if (s.startsWith("```json")) s = s.removePrefix("```json").trim()
        else if (s.startsWith("```")) s = s.removePrefix("```").trim()
        if (s.endsWith("```")) s = s.removeSuffix("```").trim()
        val startBrace = s.indexOf('{')
        val startBracket = s.indexOf('[')
        if (startBrace >= 0 && (startBracket < 0 || startBrace < startBracket)) {
            val endBrace = s.lastIndexOf('}')
            if (endBrace > startBrace) return s.substring(startBrace, endBrace + 1)
        } else if (startBracket >= 0) {
            val endBracket = s.lastIndexOf(']')
            if (endBracket > startBracket) return s.substring(startBracket, endBracket + 1)
        }
        return s
    }

    private fun shortenModelName(fullId: String): String {
        return fullId.substringAfter("/").removeSuffix(":free")
    }
}
