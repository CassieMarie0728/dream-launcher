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
            .filter { app ->
                !app.isHidden &&
                    !app.isFavorite &&
                    app.webUrl.isNullOrBlank() &&
                    app.usageCount == 0 &&
                    !hasKeptTag(app.customTags) &&
                    app.lastInstalledAt > 0L &&
                    (nowMs - app.lastInstalledAt) >= minAgeMs
            }
            .map { app ->
                val days = ((nowMs - app.lastInstalledAt) / MS_PER_DAY).toInt().coerceAtLeast(safeDays)
                DustyAppItem(
                    app = app,
                    daysSinceInstall = days,
                    ageLabel = formatAgeLabel(days)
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

    private fun formatAgeLabel(days: Int): String = when {
        days >= 365 -> "${days / 365}y+ unused"
        days >= 60 -> "${days / 30}mo unused"
        else -> "${days}d unused"
    }
}
