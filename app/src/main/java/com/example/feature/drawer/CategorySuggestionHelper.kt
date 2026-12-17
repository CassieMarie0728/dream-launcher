package com.example.feature.drawer

import com.example.core.data.local.AppEntry

data class CategorySuggestionGroup(
    val categoryName: String,
    val apps: List<AppEntry>
)

object CategorySuggestionHelper {

    private data class CategoryRule(
        val name: String,
        val keywords: List<String>
    )

    private val rules = listOf(
        CategoryRule(
            name = "Browsers & Web",
            keywords = listOf(
                "browser", "chrome", "firefox", "fenix", "brave", "torproject", "duckduckgo",
                "opera", "vivaldi", "edge", "kiwi", "cromite", "mull", "weblink", "webkit"
            )
        ),
        CategoryRule(
            name = "Comms & Social",
            keywords = listOf(
                "signal", "telegram", "whatsapp", "discord", "slack", "messenger", "messages",
                "sms", "mms", "dialer", "phone", "contacts", "proton", "gmail", "mail",
                "thunderbird", "reddit", "mastodon", "bluesky", "instagram", "twitter",
                "chat", "zoom", "teams", "skype", "element", "matrix"
            )
        ),
        CategoryRule(
            name = "Tools & Terminal",
            keywords = listOf(
                "termux", "terminal", "ssh", "juicessh", "connectbot", "shell", "tasker",
                "macrodroid", "explorer", "mixplorer", "solidexplorer", "totalcommander",
                "sdm", "maid", "wireguard", "vpn", "ping", "wifiman", "devcheck", "cpuz",
                "cpu_z", "battery", "accubattery", "fdroid", "syncthing", "bitwarden",
                "keepass", "authenticator", "kustom", "kwgt", "klwp", "shader", "github",
                "aide", "quickedit", "edit", "adb", "calculator", "files"
            )
        ),
        CategoryRule(
            name = "Media & Audio",
            keywords = listOf(
                "spotify", "music", "audio", "vlc", "youtube", "newpipe", "kodi", "plex",
                "jellyfin", "soundcloud", "bandcamp", "podcast", "pocketcasts", "shazam",
                "poweramp", "musicolet", "symfonium", "neutron", "player", "stream", "twitch",
                "tachiyomi", "mihon", "manga", "audible", "kindle", "radio", "video"
            )
        ),
        CategoryRule(
            name = "Camera & Photos",
            keywords = listOf(
                "camera", "opencamera", "blackmagic", "snapseed", "lightroom", "photo",
                "gallery", "gcam", "vsco", "imgur", "scanner"
            )
        ),
        CategoryRule(
            name = "Productivity & Notes",
            keywords = listOf(
                "obsidian", "notion", "anki", "notes", "keep", "docs", "sheets", "slides",
                "drive", "dropbox", "calendar", "todo", "ticktick", "tasks", "trello",
                "linear", "jira", "office", "pdf", "reader", "markdown"
            )
        ),
        CategoryRule(
            name = "Finance & Shopping",
            keywords = listOf(
                "bank", "chase", "venmo", "cashapp", "paypal", "wise", "revolut", "wallet",
                "coinbase", "metamask", "fidelity", "robinhood", "amazon", "ebay", "etsy",
                "shop", "uber", "lyft", "doordash", "instacart"
            )
        ),
        CategoryRule(
            name = "Games & Emulators",
            keywords = listOf(
                "retroarch", "aethersx2", "dolphin", "ppsspp", "citra", "yuzu", "duckstation",
                "drastic", "steam", "limelight", "moonlight", "xbox", "playstation", "nintendo",
                "roblox", "minecraft", "subwaysurf", "subway", "chess", "game", "arcade", "emu"
            )
        )
    )

    fun suggestCategoryForApp(app: AppEntry): String? {
        val haystack = buildString {
            append(app.packageName.lowercase())
            append(' ')
            append((app.customLabel ?: app.label).lowercase())
            if (!app.searchAliases.isNullOrBlank()) {
                append(' ')
                append(app.searchAliases.lowercase())
            }
            if (!app.customTags.isNullOrBlank()) {
                append(' ')
                append(app.customTags.lowercase())
            }
        }

        for (rule in rules) {
            if (rule.keywords.any { kw -> haystack.contains(kw) }) {
                return rule.name
            }
        }
        return null
    }

    fun suggestCategories(apps: List<AppEntry>): List<CategorySuggestionGroup> {
        val grouped = linkedMapOf<String, MutableList<AppEntry>>()
        for (app in apps) {
            val cat = suggestCategoryForApp(app) ?: continue
            grouped.getOrPut(cat) { mutableListOf() }.add(app)
        }
        return grouped.entries
            .map { (cat, list) ->
                CategorySuggestionGroup(
                    categoryName = cat,
                    apps = list.sortedBy { (it.customLabel ?: it.label).lowercase() }
                )
            }
            .sortedWith(
                compareByDescending<CategorySuggestionGroup> { it.apps.size }
                    .thenBy { it.categoryName }
            )
    }
}
