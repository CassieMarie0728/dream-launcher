package com.example.core.ai

import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.ShelfItemEntity
import com.example.core.theme.PageMood
import com.example.ui.theme.normalizeHexColor
import org.json.JSONArray
import org.json.JSONObject

data class AiMatchedApp(
    val componentKey: String,
    val reason: String,
    val preferFreeform: Boolean = false
)

data class AiMatchedFolder(
    val folderId: String,
    val reason: String
)

data class AiLauncherAction(
    val actionId: String,
    val label: String,
    val detail: String = ""
)

data class AiCommandResult(
    val summary: String,
    val matchedApps: List<AiMatchedApp> = emptyList(),
    val matchedFolders: List<AiMatchedFolder> = emptyList(),
    val suggestedActions: List<AiLauncherAction> = emptyList(),
    val providerUsed: String
)

data class AiShelfPromotion(
    val shelfId: String,
    val title: String,
    val url: String,
    val suggestedFolder: String,
    val reason: String
)

data class AiShelfDigest(
    val headline: String,
    val themes: List<String> = emptyList(),
    val actionBullets: List<String> = emptyList(),
    val linkPromotions: List<AiShelfPromotion> = emptyList(),
    val folderIdeas: List<String> = emptyList(),
    val providerUsed: String
)

data class AiPageMoodPlan(
    val moodTitle: String,
    val accentHex: String,
    val dimAlpha: Float,
    val labelVibe: String,
    val iconVibe: String,
    val summary: String,
    val providerUsed: String
) {
    fun toPageMood(): PageMood = PageMood(
        accentHex = accentHex,
        dimAlpha = dimAlpha.takeIf { it > 0.01f },
        moodTitle = moodTitle,
        labelVibe = labelVibe,
        iconVibe = iconVibe,
        summary = summary
    )
}

object ChaosAiAdvancedParsers {

    val SUPPORTED_ACTION_IDS = setOf(
        "OPEN_SETTINGS",
        "OPEN_SHELF",
        "OPEN_BLITZ_SORT",
        "OPEN_VAULT",
        "OPEN_PAGE_MANAGER",
        "OPEN_PROFILES",
        "OPEN_WEB_LINK_CREATOR",
        "OPEN_DRAWER_UNSORTED",
        "OPEN_DRAWER_ALL",
        "OPEN_DRAWER_FOLDERS",
        "RUN_AI_AUTO_SORT"
    )

    val SUPPORTED_LABEL_VIBES = setOf("DEFAULT", "MONO", "CAPS", "SUBTLE", "HIDDEN")
    val SUPPORTED_ICON_VIBES = setOf("DEFAULT", "MUTED", "TACTICAL_FRAME", "ACCENT_GLOW")

    fun parseCommandResult(rawJson: String, providerUsed: String): AiCommandResult {
        val obj = JSONObject(rawJson)
        val summary = obj.optString("summary", "AI search complete").trim()

        val appsArr = obj.optJSONArray("matchedApps") ?: JSONArray()
        val matchedApps = mutableListOf<AiMatchedApp>()
        for (i in 0 until appsArr.length()) {
            val item = appsArr.optJSONObject(i) ?: continue
            val key = item.optString("componentKey").trim()
            if (key.isEmpty()) continue
            matchedApps.add(
                AiMatchedApp(
                    componentKey = key,
                    reason = item.optString("reason", "Matched query").trim(),
                    preferFreeform = item.optBoolean("preferFreeform", false)
                )
            )
        }

        val foldersArr = obj.optJSONArray("matchedFolders") ?: JSONArray()
        val matchedFolders = mutableListOf<AiMatchedFolder>()
        for (i in 0 until foldersArr.length()) {
            val item = foldersArr.optJSONObject(i) ?: continue
            val id = item.optString("folderId").trim()
            if (id.isEmpty()) continue
            matchedFolders.add(
                AiMatchedFolder(
                    folderId = id,
                    reason = item.optString("reason", "Relevant folder").trim()
                )
            )
        }

        val actionsArr = obj.optJSONArray("suggestedActions") ?: JSONArray()
        val suggestedActions = mutableListOf<AiLauncherAction>()
        for (i in 0 until actionsArr.length()) {
            val item = actionsArr.optJSONObject(i) ?: continue
            val actionId = item.optString("actionId").trim().uppercase()
            if (actionId !in SUPPORTED_ACTION_IDS) continue
            suggestedActions.add(
                AiLauncherAction(
                    actionId = actionId,
                    label = item.optString("label", defaultActionLabel(actionId)).trim(),
                    detail = item.optString("detail", "").trim()
                )
            )
        }

        return AiCommandResult(
            summary = summary,
            matchedApps = matchedApps,
            matchedFolders = matchedFolders,
            suggestedActions = suggestedActions,
            providerUsed = providerUsed
        )
    }

    fun parseShelfDigest(
        rawJson: String,
        sourceItems: List<ShelfItemEntity>,
        providerUsed: String
    ): AiShelfDigest {
        val obj = JSONObject(rawJson)
        val itemsById = sourceItems.associateBy { it.shelfId }

        val themes = mutableListOf<String>()
        val themesArr = obj.optJSONArray("themes") ?: JSONArray()
        for (i in 0 until themesArr.length()) {
            val t = themesArr.optString(i).trim()
            if (t.isNotEmpty()) themes.add(t)
        }

        val bullets = mutableListOf<String>()
        val bulletsArr = obj.optJSONArray("actionBullets") ?: JSONArray()
        for (i in 0 until bulletsArr.length()) {
            val b = bulletsArr.optString(i).trim()
            if (b.isNotEmpty()) bullets.add(b)
        }

        val promotions = mutableListOf<AiShelfPromotion>()
        val promoArr = obj.optJSONArray("linkPromotions") ?: JSONArray()
        for (i in 0 until promoArr.length()) {
            val p = promoArr.optJSONObject(i) ?: continue
            val shelfId = p.optString("shelfId").trim()
            val source = itemsById[shelfId]
            val url = p.optString("url").trim().ifBlank { source?.url.orEmpty() }
            if (url.isBlank()) continue
            promotions.add(
                AiShelfPromotion(
                    shelfId = shelfId,
                    title = p.optString("title").trim().ifBlank { source?.title ?: "Saved Link" },
                    url = url,
                    suggestedFolder = p.optString("suggestedFolder", "Web Links").trim(),
                    reason = p.optString("reason", "Frequently useful link").trim()
                )
            )
        }

        val folderIdeas = mutableListOf<String>()
        val ideasArr = obj.optJSONArray("folderIdeas") ?: JSONArray()
        for (i in 0 until ideasArr.length()) {
            val f = ideasArr.optString(i).trim()
            if (f.isNotEmpty()) folderIdeas.add(f)
        }

        return AiShelfDigest(
            headline = obj.optString("headline", "Your Shelf Digest").trim(),
            themes = themes.take(5),
            actionBullets = bullets.take(6),
            linkPromotions = promotions.take(5),
            folderIdeas = folderIdeas.take(5),
            providerUsed = providerUsed
        )
    }

    fun parsePageMoodPlan(rawJson: String, fallbackPrompt: String, providerUsed: String): AiPageMoodPlan {
        val obj = JSONObject(rawJson)
        val accent = normalizeHexColor(obj.optString("accentHex")) ?: "#38BDF8"
        val dim = obj.optDouble("dimAlpha", 0.25)
            .let { if (it.isNaN()) 0.25 else it }
            .toFloat()
            .coerceIn(0f, 0.75f)
        val rawLabelVibe = obj.optString("labelVibe", "DEFAULT").trim().uppercase()
        val labelVibe = if (rawLabelVibe in SUPPORTED_LABEL_VIBES) rawLabelVibe else "DEFAULT"
        val rawIconVibe = obj.optString("iconVibe", "DEFAULT").trim().uppercase()
        val iconVibe = if (rawIconVibe in SUPPORTED_ICON_VIBES) rawIconVibe else "DEFAULT"

        return AiPageMoodPlan(
            moodTitle = obj.optString("moodTitle", fallbackPrompt.take(24)).trim().ifBlank { "Custom Mood" },
            accentHex = accent,
            dimAlpha = dim,
            labelVibe = labelVibe,
            iconVibe = iconVibe,
            summary = obj.optString("summary", "Tailored page vibe for \"$fallbackPrompt\"").trim(),
            providerUsed = providerUsed
        )
    }

    fun defaultActionLabel(actionId: String): String = when (actionId) {
        "OPEN_SETTINGS" -> "Open Settings"
        "OPEN_SHELF" -> "Open Home Shelf"
        "OPEN_BLITZ_SORT" -> "Start Blitz Sort"
        "OPEN_VAULT" -> "Open Hidden Vault"
        "OPEN_PAGE_MANAGER" -> "Manage Home Pages"
        "OPEN_PROFILES" -> "Workspace Profiles"
        "OPEN_WEB_LINK_CREATOR" -> "Create Web Link"
        "OPEN_DRAWER_UNSORTED" -> "View Unsorted Apps"
        "OPEN_DRAWER_ALL" -> "View All Apps"
        "OPEN_DRAWER_FOLDERS" -> "Browse Folders"
        "RUN_AI_AUTO_SORT" -> "AI Auto-Sort Backlog"
        else -> actionId
    }

    fun selectCandidateAppsForCommand(query: String, allApps: List<AppEntry>, maxCount: Int = 90): List<AppEntry> {
        if (allApps.size <= maxCount) return allApps
        val tokens = query.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 }
            .toSet()

        return allApps.sortedByDescending { app ->
            var score = 0
            val haystack = buildString {
                append(app.labelLower).append(' ')
                app.customLabel?.lowercase()?.let { append(it).append(' ') }
                app.packageName.lowercase().let { append(it).append(' ') }
                app.notes?.lowercase()?.let { append(it).append(' ') }
                app.searchAliases?.lowercase()?.let { append(it).append(' ') }
                app.customTags?.lowercase()?.let { append(it).append(' ') }
            }
            tokens.forEach { t -> if (t in haystack) score += 10 }
            if (!app.notes.isNullOrBlank()) score += 4
            if (!app.customTags.isNullOrBlank()) score += 3
            if (!app.searchAliases.isNullOrBlank()) score += 3
            if (app.isFavorite) score += 2
            score
        }.take(maxCount)
    }
}

/**
 * Natural-language command bar interpreter: matches apps across AI notes/aliases/tags/usage,
 * folders, and launcher actions, including split/floating launch intent.
 */
suspend fun ChaosAiEngine.interpretCommandQuery(
    query: String,
    allApps: List<AppEntry>,
    folders: List<FolderEntity>,
    openRouterKey: String?,
    preferredOpenRouterModel: String?,
    mode: String = "AUTO"
): Result<AiCommandResult> = runCatching {
    val candidates = ChaosAiAdvancedParsers.selectCandidateAppsForCommand(query, allApps, maxCount = 90)
    val systemPrompt = "You are the natural-language command bar brain inside Blackout Home, an Android power launcher. " +
        "Given the user's messy natural-language query, find matching apps (using name, package, notes, aliases, tags, favorite, usageCount), " +
        "matching folders, and relevant launcher actions. " +
        "If the user asks to 'split', 'float', 'pop out', or 'multi-window' an app, set preferFreeform=true on that app. " +
        "Only use componentKey values that appear verbatim in the provided apps list, folderId values from the provided folders list, " +
        "and actionId values from: [${ChaosAiAdvancedParsers.SUPPORTED_ACTION_IDS.joinToString(", ")}]. " +
        "Respond ONLY with a valid JSON object matching:\n" +
        "{\n" +
        "  \"summary\": string (max 18 words),\n" +
        "  \"matchedApps\": [{\"componentKey\": string, \"reason\": string (max 8 words), \"preferFreeform\": boolean}],\n" +
        "  \"matchedFolders\": [{\"folderId\": string, \"reason\": string (max 8 words)}],\n" +
        "  \"suggestedActions\": [{\"actionId\": string, \"label\": string, \"detail\": string}]\n" +
        "}\n" +
        "Limit matchedApps to top 6, matchedFolders to top 3, suggestedActions to top 3. No markdown fences."

    val appsArr = JSONArray()
    candidates.forEach { a ->
        val obj = JSONObject()
        obj.put("componentKey", a.componentKey)
        obj.put("name", a.customLabel ?: a.label)
        obj.put("pkg", a.packageName)
        if (!a.notes.isNullOrBlank()) obj.put("notes", a.notes.take(120))
        if (!a.searchAliases.isNullOrBlank()) obj.put("aliases", a.searchAliases.take(80))
        if (!a.customTags.isNullOrBlank()) obj.put("tags", a.customTags.take(80))
        if (a.usageCount > 0) obj.put("uses", a.usageCount)
        if (a.isFavorite) obj.put("fav", true)
        if (a.isLocked) obj.put("locked", true)
        appsArr.put(obj)
    }

    val foldersArr = JSONArray()
    folders.take(40).forEach { f ->
        val obj = JSONObject()
        obj.put("folderId", f.folderId)
        obj.put("name", f.name)
        foldersArr.put(obj)
    }

    val userPrompt = "User Query: \"$query\"\n\nApps:\n$appsArr\n\nFolders:\n$foldersArr"

    val (rawResponse, provider) = executeWithDualCore(
        systemPrompt = systemPrompt,
        userPrompt = userPrompt,
        openRouterKey = openRouterKey,
        preferredOpenRouterModel = preferredOpenRouterModel,
        mode = mode,
        jsonMode = true
    )

    val cleaned = cleanJsonFences(rawResponse)
    ChaosAiAdvancedParsers.parseCommandResult(cleaned, provider)
}

/**
 * "Explain My Shelf" & Rabbit-Hole Digest: summarizes messy notes & URLs into action bullets,
 * themes, folder ideas, and Web Link promotion candidates.
 */
suspend fun ChaosAiEngine.explainMyShelf(
    items: List<ShelfItemEntity>,
    existingFolderNames: List<String>,
    openRouterKey: String?,
    preferredOpenRouterModel: String?,
    mode: String = "AUTO"
): Result<AiShelfDigest> = runCatching {
    if (items.isEmpty()) {
        return@runCatching AiShelfDigest(
            headline = "Shelf is clean right now",
            actionBullets = listOf("Capture notes or share links from any browser to build a rabbit-hole digest."),
            providerUsed = "Local"
        )
    }

    val sample = items.take(40)
    val systemPrompt = "You are a sharp personal knowledge editor inside Blackout Home Android launcher. " +
        "Summarize the user's messy Quickpage/Shelf notes and saved links into clean, practical action bullets, themes, " +
        "suggested folder names, and URLs worth promoting into permanent Home/Drawer Web Link shortcuts. " +
        "Existing folders: [${existingFolderNames.take(30).joinToString(", ")}]. " +
        "Respond ONLY with a valid JSON object matching:\n" +
        "{\n" +
        "  \"headline\": string (punchy 1-line synthesis, max 14 words),\n" +
        "  \"themes\": [string] (2 to 4 short tags),\n" +
        "  \"actionBullets\": [string] (3 to 5 crisp action-oriented bullets, max 16 words each),\n" +
        "  \"linkPromotions\": [{\"shelfId\": string, \"title\": string, \"url\": string, \"suggestedFolder\": string, \"reason\": string}],\n" +
        "  \"folderIdeas\": [string] (1 to 4 concise folder names)\n" +
        "}\n" +
        "Only include linkPromotions for shelf items that have a URL. No markdown fences."

    val notesArr = JSONArray()
    sample.forEach { n ->
        val obj = JSONObject()
        obj.put("shelfId", n.shelfId)
        obj.put("title", n.title.take(100))
        if (n.content.isNotBlank()) obj.put("content", n.content.take(240))
        if (!n.url.isNullOrBlank()) obj.put("url", n.url)
        if (n.isPinned) obj.put("pinned", true)
        notesArr.put(obj)
    }

    val (rawResponse, provider) = executeWithDualCore(
        systemPrompt = systemPrompt,
        userPrompt = "Shelf Notes & Links:\n$notesArr",
        openRouterKey = openRouterKey,
        preferredOpenRouterModel = preferredOpenRouterModel,
        mode = mode,
        jsonMode = true
    )

    val cleaned = cleanJsonFences(rawResponse)
    ChaosAiAdvancedParsers.parseShelfDigest(cleaned, sample, provider)
}

/**
 * AI Mood-to-Page Setup: generates per-page accent tint, dim level, label vibe, and icon vibe
 * for a specific Home page based on a vibe prompt and what apps live on that page.
 */
suspend fun ChaosAiEngine.dreamPageMood(
    pageLabel: String,
    placedAppLabels: List<String>,
    prompt: String,
    openRouterKey: String?,
    preferredOpenRouterModel: String?,
    mode: String = "AUTO"
): Result<AiPageMoodPlan> = runCatching {
    val systemPrompt = "You are a visual atmosphere designer for Blackout Home, a dark tactical Android launcher. " +
        "Given a single Home page name, apps placed on it, and the user's aesthetic vibe prompt, choose a per-page mood. " +
        "Allowed labelVibe values: DEFAULT, MONO, CAPS, SUBTLE, HIDDEN. " +
        "Allowed iconVibe values: DEFAULT, MUTED, TACTICAL_FRAME, ACCENT_GLOW. " +
        "dimAlpha must be a float between 0.0 and 0.70 (higher for cozy/late-night/focus moods, lower for bright/tactical). " +
        "Respond ONLY with a valid JSON object:\n" +
        "{\n" +
        "  \"moodTitle\": string (2-3 words, e.g. 'Midnight Foundry'),\n" +
        "  \"accentHex\": string (vibrant readable hex accent like '#38BDF8', '#E86A33', '#00D084', '#A78BFA'),\n" +
        "  \"dimAlpha\": number (0.0 to 0.70),\n" +
        "  \"labelVibe\": string,\n" +
        "  \"iconVibe\": string,\n" +
        "  \"summary\": string (max 15 words describing the vibe)\n" +
        "}\n" +
        "No markdown fences."

    val userPrompt = buildString {
        append("Page Name: ").append(pageLabel).append("\n")
        if (placedAppLabels.isNotEmpty()) {
            append("Apps on this page: ").append(placedAppLabels.take(20).joinToString(", ")).append("\n")
        }
        append("Desired Vibe Prompt: \"").append(prompt).append("\"")
    }

    val (rawResponse, provider) = executeWithDualCore(
        systemPrompt = systemPrompt,
        userPrompt = userPrompt,
        openRouterKey = openRouterKey,
        preferredOpenRouterModel = preferredOpenRouterModel,
        mode = mode,
        jsonMode = true
    )

    val cleaned = cleanJsonFences(rawResponse)
    ChaosAiAdvancedParsers.parsePageMoodPlan(cleaned, prompt, provider)
}
