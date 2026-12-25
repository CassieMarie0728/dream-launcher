package com.example.core.ai

import com.example.core.search.DustyAppItem
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

data class AiDustVerdict(
    val componentKey: String,
    val verdict: String, // KEEP, ARCHIVE, VAULT
    val reason: String
)

data class AiDustRadarReport(
    val verdicts: List<AiDustVerdict> = emptyList(),
    val providerUsed: String
)

object ChaosAiDustParsers {
    val VALID_VERDICTS = setOf("KEEP", "ARCHIVE", "VAULT")

    fun parseDustReport(rawJson: String, providerUsed: String): AiDustRadarReport {
        val trimmed = rawJson.trim()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val obj = JSONObject(trimmed)
            obj.optJSONArray("verdicts") ?: JSONArray()
        }
        val out = mutableListOf<AiDustVerdict>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val key = item.optString("componentKey").trim()
            if (key.isEmpty()) continue
            val rawVerdict = item.optString("verdict", "ARCHIVE").trim().uppercase()
            val verdict = if (rawVerdict in VALID_VERDICTS) rawVerdict else "ARCHIVE"
            val reason = item.optString("reason", "Unused for a while").trim()
            out.add(AiDustVerdict(componentKey = key, verdict = verdict, reason = reason))
        }
        return AiDustRadarReport(verdicts = out, providerUsed = providerUsed)
    }
}

suspend fun ChaosAiEngine.analyzeDustyApps(
    dustyApps: List<DustyAppItem>,
    openRouterKey: String?,
    preferredOpenRouterModel: String?,
    mode: String = "AUTO"
): Result<AiDustRadarReport> {
    val batch = dustyApps.take(15)
    if (batch.isEmpty()) {
        return Result.success(AiDustRadarReport(emptyList(), "Local"))
    }
    val appsJson = JSONArray().apply {
        batch.forEach { item ->
            val app = item.app
            put(
                JSONObject().apply {
                    put("componentKey", app.componentKey)
                    put("label", app.customLabel ?: app.label)
                    put("packageName", app.packageName)
                    put("age", item.ageLabel)
                    if (!app.notes.isNullOrBlank()) put("notes", app.notes.take(80))
                    if (!app.customTags.isNullOrBlank()) put("tags", app.customTags.take(60))
                }
            )
        }
    }

    val systemPrompt = """
You are helping an Android power user triage forgotten, unused apps.
Review each app and assign ONE verdict:
- KEEP: essential utility, security/2FA, banking, carrier, backup, or hardware companion rarely opened but risky to hide.
- ARCHIVE: useful occasionally; belongs in an Archive folder out of the way.
- VAULT: niche/distracting/clutter app safe to hide inside the Vault.

Respond ONLY with valid JSON (no markdown fences):
{"verdicts":[{"componentKey":"exact_key_from_input","verdict":"KEEP|ARCHIVE|VAULT","reason":"short 6-10 word reason"}]}
""".trimIndent()

    val userPrompt = "Apps to triage:\n$appsJson"

    return try {
        val (raw, provider) = executeWithDualCore(
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            openRouterKey = openRouterKey,
            preferredOpenRouterModel = preferredOpenRouterModel,
            mode = mode,
            jsonMode = true
        )
        Result.success(ChaosAiDustParsers.parseDustReport(cleanJsonFences(raw), provider))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
