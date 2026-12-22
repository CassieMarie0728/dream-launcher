package com.example.core.widgets

import com.example.core.theme.DashboardCardType

data class StackableCardOption(
    val itemType: String,
    val label: String,
    val shortLabel: String
)

object WidgetStackHelper {
    const val STACK_PREFIX = "STACK:"
    const val MAX_STACK_SIZE = 5
    const val CLOCK_ITEM_TYPE = "CLOCK"

    val supportedOptions: List<StackableCardOption> = buildList {
        add(StackableCardOption(CLOCK_ITEM_TYPE, "Clock Widget", "CLOCK"))
        add(StackableCardOption(DashboardCardType.WEATHER.itemType, "Local Weather", "WX"))
        add(StackableCardOption(DashboardCardType.CALENDAR.itemType, "Calendar Agenda", "CAL"))
        add(StackableCardOption(DashboardCardType.FOCUS.itemType, "Chaos Focus Timer", "FOCUS"))
        add(StackableCardOption(DashboardCardType.MEDIA.itemType, "Media & Audio Deck", "MEDIA"))
        add(StackableCardOption(DashboardCardType.TELEMETRY.itemType, "System Telemetry", "SYS"))
        add(StackableCardOption(DashboardCardType.CONTROLS.itemType, "Hardware Switchboard", "CTRL"))
        add(StackableCardOption(DashboardCardType.EVICTION.itemType, "Eviction & Vault HUD", "HUD"))
        add(StackableCardOption(DashboardCardType.SHELF.itemType, "Home Shelf Feed", "SHELF"))
        add(StackableCardOption(DashboardCardType.RSS.itemType, "RSS / Atom News", "RSS"))
        add(StackableCardOption(DashboardCardType.FREQUENT.itemType, "Top Chaos Rotation", "TOP"))
    }

    private val optionsByType: Map<String, StackableCardOption> =
        supportedOptions.associateBy { it.itemType }

    fun isStackableItemType(itemType: String): Boolean = itemType in optionsByType

    fun decodeStack(primaryItemType: String, encoded: String?): List<String> {
        val fallback = if (isStackableItemType(primaryItemType)) listOf(primaryItemType) else emptyList()
        if (encoded.isNullOrBlank() || !encoded.startsWith(STACK_PREFIX)) {
            return fallback
        }
        val tokens = encoded.removePrefix(STACK_PREFIX)
            .split(",")
            .map { it.trim().uppercase() }
            .filter { it in optionsByType }
            .distinct()
            .take(MAX_STACK_SIZE)

        return tokens.ifEmpty { fallback }
    }

    fun encodeStack(cardTypes: List<String>): String? {
        val cleaned = cardTypes
            .map { it.trim().uppercase() }
            .filter { it in optionsByType }
            .distinct()
            .take(MAX_STACK_SIZE)
        return if (cleaned.size <= 1) null else STACK_PREFIX + cleaned.joinToString(",")
    }

    fun labelFor(itemType: String): String =
        optionsByType[itemType]?.label ?: itemType

    fun shortLabelFor(itemType: String): String =
        optionsByType[itemType]?.shortLabel ?: itemType.take(4).uppercase()
}
