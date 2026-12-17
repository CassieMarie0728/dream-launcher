package com.example.core.rss

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL

data class RssFeedSource(
    val url: String,
    val label: String
)

data class RssArticle(
    val title: String,
    val link: String,
    val source: String,
    val pubDate: String
)

data class RssFetchResult(
    val articles: List<RssArticle>,
    val errorMessage: String? = null
)

object RssFeedParser {
    const val DEFAULT_STARTER_FEEDS =
        "https://hnrss.org/frontpage|Hacker News\n" +
            "https://www.bleepingcomputer.com/feed/|BleepingComputer\n" +
            "https://krebsonsecurity.com/feed/|Krebs on Security"

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun parseFeedSources(raw: String): List<RssFeedSource> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split("|", limit = 2)
                val url = normalizeUrl(parts[0])
                if (url.isEmpty()) return@mapNotNull null
                val customLabel = parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
                val fallbackLabel = runCatching {
                    URL(url).host.removePrefix("www.").ifBlank { url }
                }.getOrDefault(url)
                RssFeedSource(url = url, label = customLabel ?: fallbackLabel)
            }
            .distinctBy { it.url.lowercase() }
            .toList()
    }

    fun encodeFeedSources(sources: List<RssFeedSource>): String {
        return sources.joinToString("\n") { source ->
            if (source.label.isNotBlank() && source.label != source.url) {
                "${source.url}|${source.label}"
            } else {
                source.url
            }
        }
    }

    fun parse(xml: String, fallbackSource: String, maxItems: Int = 25): List<RssArticle> {
        if (xml.isBlank()) return emptyList()
        val articles = mutableListOf<RssArticle>()
        try {
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml.trim()))

            var feedTitle: String? = null
            var inItem = false
            var inEntry = false
            var inChannelOrFeedHeader = false
            var currentTag = ""

            var itemTitle = ""
            var itemLink = ""
            var itemDate = ""

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT && articles.size < maxItems) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val name = parser.name.orEmpty().lowercase()
                        currentTag = name
                        when (name) {
                            "channel", "feed" -> inChannelOrFeedHeader = true
                            "item" -> {
                                inItem = true
                                inChannelOrFeedHeader = false
                                itemTitle = ""
                                itemLink = ""
                                itemDate = ""
                            }
                            "entry" -> {
                                inEntry = true
                                inChannelOrFeedHeader = false
                                itemTitle = ""
                                itemLink = ""
                                itemDate = ""
                            }
                            "link" -> {
                                if (inEntry) {
                                    val rel = parser.getAttributeValue(null, "rel")?.lowercase()
                                    val href = parser.getAttributeValue(null, "href")?.trim().orEmpty()
                                    if (href.isNotEmpty() && (rel.isNullOrBlank() || rel == "alternate" || itemLink.isEmpty())) {
                                        itemLink = href
                                    }
                                }
                            }
                        }
                    }

                    XmlPullParser.TEXT -> {
                        val text = parser.text.orEmpty()
                        if (inItem || inEntry) {
                            when (currentTag) {
                                "title" -> itemTitle += text
                                "link" -> if (inItem || itemLink.isEmpty()) itemLink += text
                                "pubdate", "updated", "published", "dc:date", "date" -> {
                                    if (itemDate.isEmpty()) itemDate = text
                                }
                            }
                        } else if (inChannelOrFeedHeader && currentTag == "title" && feedTitle == null) {
                            val candidate = cleanText(text)
                            if (candidate.isNotEmpty()) feedTitle = candidate
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        val name = parser.name.orEmpty().lowercase()
                        if ((name == "item" && inItem) || (name == "entry" && inEntry)) {
                            val cleanedTitle = cleanText(itemTitle)
                            val cleanedLink = itemLink.trim()
                            if (cleanedTitle.isNotEmpty() && cleanedLink.isNotEmpty()) {
                                articles.add(
                                    RssArticle(
                                        title = cleanedTitle,
                                        link = normalizeUrl(cleanedLink),
                                        source = feedTitle ?: fallbackSource,
                                        pubDate = cleanText(itemDate).take(32)
                                    )
                                )
                            }
                            inItem = false
                            inEntry = false
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
        }
        return articles
    }

    private fun cleanText(raw: String): String {
        return raw
            .replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}

class RssFeedRepository {
    suspend fun fetchFeeds(rawSources: String): RssFetchResult = withContext(Dispatchers.IO) {
        val sources = RssFeedParser.parseFeedSources(rawSources).take(8)
        if (sources.isEmpty()) {
            return@withContext RssFetchResult(emptyList(), null)
        }

        var hadError = false
        val allArticles = sources.map { source ->
            async {
                fetchSingleFeed(source)
            }
        }.awaitAll().flatMap { result ->
            if (result == null) {
                hadError = true
                emptyList()
            } else {
                result
            }
        }

        val distinct = allArticles.distinctBy { it.link }
        val error = if (distinct.isEmpty() && hadError) {
            "Could not reach configured RSS feeds. Check URLs or connection."
        } else null
        RssFetchResult(articles = distinct, errorMessage = error)
    }

    private fun fetchSingleFeed(source: RssFeedSource): List<RssArticle>? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(source.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "BlackoutHomeLauncher/1.0")
                setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
            }
            val code = conn.responseCode
            if (code !in 200..299) return null
            val xml = conn.inputStream.bufferedReader().use { reader ->
                val buffer = CharArray(8192)
                val sb = StringBuilder()
                var read: Int
                while (reader.read(buffer).also { read = it } != -1 && sb.length < 262_144) {
                    sb.appendRange(buffer, 0, read)
                }
                sb.toString()
            }
            RssFeedParser.parse(xml, fallbackSource = source.label, maxItems = 12)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
