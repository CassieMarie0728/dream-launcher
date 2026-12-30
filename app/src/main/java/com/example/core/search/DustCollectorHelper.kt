package com.example.core.search

import com.example.core.data.local.AppEntry

data class DustyAppItem(
    val app: AppEntry,
    val daysSinceInstall: Int,
    val ageLabel: String
)

object DustCollectorHelper {
    const val KEPT_TAG = "#kept"
    private const val MS_PER_DAY = 86_400_000L

    fun findDustyApps(
        allApps: List<AppEntry>,
        daysThreshold: Int,
        nowMs: Long = System.currentTimeMillis()
    ): List<DustyAppItem> {
        val safeDays = daysThreshold.coerceIn(7, 365)
        val minAgeMs = safeDays * MS_PER_DAY
        return allApps
            .asSequence()
            .mapNotNull { app ->
                if (app.isHidden || app.isFavorite || !app.webUrl.isNullOrBlank() || hasKeptTag(app.customTags)) {
                    return@mapNotNull null
                }
                val (referenceMs, wasPreviouslyOpened) = when {
                    app.lastLaunchedAt > 0L -> app.lastLaunchedAt to true
                    app.usageCount == 0 && app.lastInstalledAt > 0L -> app.lastInstalledAt to false
                    else -> return@mapNotNull null
                }
                if ((nowMs - referenceMs) < minAgeMs) return@mapNotNull null
                val days = ((nowMs - referenceMs) / MS_PER_DAY).toInt().coerceAtLeast(safeDays)
                DustyAppItem(
                    app = app,
                    daysSinceInstall = days,
                    ageLabel = formatAgeLabel(days, wasPreviouslyOpened)
                )
            }
            .sortedByDescending { it.daysSinceInstall }
            .toList()
    }

    fun hasKeptTag(customTags: String?): Boolean {
        if (customTags.isNullOrBlank()) return false
        return customTags.split(",")
            .map { it.trim().lowercase() }
            .any { it == KEPT_TAG || it == "kept" }
    }

    fun appendKeptTag(customTags: String?): String {
        val tokens = customTags.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
        if (tokens.none { it.equals(KEPT_TAG, ignoreCase = true) || it.equals("kept", ignoreCase = true) }) {
            tokens.add(KEPT_TAG)
        }
        return tokens.joinToString(", ")
    }

    private fun formatAgeLabel(days: Int, wasPreviouslyOpened: Boolean): String {
        val suffix = if (wasPreviouslyOpened) "since open" else "unused"
        return when {
            days >= 365 -> "${days / 365}y+ $suffix"
            days >= 60 -> "${days / 30}mo $suffix"
            else -> "${days}d $suffix"
        }
    }
}
