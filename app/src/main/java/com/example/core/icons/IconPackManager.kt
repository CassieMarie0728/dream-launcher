package com.example.core.icons

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import kotlin.math.abs

data class InstalledIconPack(
    val packageName: String,
    val label: String,
    val isIconPackStudioExport: Boolean = false
)

data class ParsedAppFilter(
    val componentMap: Map<String, String> = emptyMap(),
    val packageFallbackMap: Map<String, String> = emptyMap(),
    val iconBacks: List<String> = emptyList(),
    val iconMask: String? = null,
    val iconUpon: String? = null,
    val scale: Float = 1.0f
)

class IconPackManager(private val context: Context) {

    private val cachedFilters = mutableMapOf<String, ParsedAppFilter>()
    private val cachedResources = mutableMapOf<String, Resources>()
    private val cachedUpdateTimes = mutableMapOf<String, Long>()

    fun scanInstalledIconPacks(): List<InstalledIconPack> {
        val pm = context.packageManager
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.anddoes.launcher.THEME",
            "com.gau.go.launcherex.theme",
            "com.teslacoilsw.launcher.THEME",
            "ginlemon.smartlauncher.THEMES",
            "ginlemon.iconpackstudio.THEME"
        )
        val seen = linkedMapOf<String, InstalledIconPack>()
        for (action in actions) {
            try {
                val intent = Intent(action)
                val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                for (info in resolved) {
                    val pkg = info.activityInfo?.packageName ?: continue
                    if (pkg == ICON_PACK_STUDIO_APP_PKG) continue
                    if (!seen.containsKey(pkg)) {
                        val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                        seen[pkg] = InstalledIconPack(
                            packageName = pkg,
                            label = label,
                            isIconPackStudioExport = isIconPackStudioExportPackage(pkg)
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }

        // Explicit fallback lookup for Icon Pack Studio exported packs in case an export omits legacy intents
        for (candidatePkg in listOf(ICON_PACK_STUDIO_EXPORT_PKG)) {
            if (!seen.containsKey(candidatePkg)) {
                try {
                    val appInfo = pm.getApplicationInfo(candidatePkg, 0)
                    val label = pm.getApplicationLabel(appInfo)?.toString()?.takeIf { it.isNotBlank() }
                        ?: "Icon Pack Studio Export"
                    seen[candidatePkg] = InstalledIconPack(
                        packageName = candidatePkg,
                        label = label,
                        isIconPackStudioExport = true
                    )
                } catch (_: Exception) {
                }
            }
        }

        return seen.values.sortedWith(
            compareByDescending<InstalledIconPack> { it.isIconPackStudioExport }
                .thenBy { it.label.lowercase() }
        )
    }

    fun isIconPackStudioInstalled(): Boolean {
        return try {
            context.packageManager.getApplicationInfo(ICON_PACK_STUDIO_APP_PKG, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun launchIconPackStudio(): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(ICON_PACK_STUDIO_APP_PKG)
                ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getPackVersionSignature(packPackage: String?): String {
        val normalized = packPackage?.takeIf { it.isNotBlank() } ?: return "none"
        val updateTime = readLastUpdateTime(normalized)
        return if (updateTime > 0L) "$normalized@$updateTime" else normalized
    }

    fun invalidatePack(packPackage: String) {
        synchronized(this) {
            cachedFilters.remove(packPackage)
            cachedResources.remove(packPackage)
            cachedUpdateTimes.remove(packPackage)
        }
    }

    fun resolvePackDrawable(packPackage: String, pkg: String, activity: String): Drawable? {
        val res = getPackResources(packPackage) ?: return null
        val filter = getOrLoadFilter(packPackage, res)

        val exactKey = "$pkg/$activity"
        val shortKey = if (activity.startsWith(pkg)) {
            "$pkg/${activity.removePrefix(pkg)}"
        } else null

        val drawableName = filter.componentMap[exactKey]
            ?: shortKey?.let { filter.componentMap[it] }
            ?: filter.packageFallbackMap[pkg]
            ?: return null

        return loadDrawableByName(res, packPackage, drawableName)
    }

    fun listPackDrawables(packPackage: String, limit: Int = 180): List<String> {
        val res = getPackResources(packPackage) ?: return emptyList()
        val filter = getOrLoadFilter(packPackage, res)
        return filter.componentMap.values
            .asSequence()
            .filter { it.isNotBlank() }
            .distinct()
            .take(limit)
            .toList()
    }

    fun searchPackDrawables(packPackage: String, query: String, limit: Int = 180): List<String> {
        val res = getPackResources(packPackage) ?: return emptyList()
        val filter = getOrLoadFilter(packPackage, res)
        val q = query.trim().lowercase()
        return filter.componentMap.values
            .asSequence()
            .filter { it.isNotBlank() && (q.isEmpty() || it.lowercase().contains(q)) }
            .distinct()
            .take(limit)
            .toList()
    }

    fun loadPackDrawableByName(packPackage: String, drawableName: String): Drawable? {
        val res = getPackResources(packPackage) ?: return null
        return loadDrawableByName(res, packPackage, drawableName)
    }

    fun applyPackMaskIfAvailable(
        packPackage: String,
        baseBitmap: Bitmap,
        targetSizePx: Int
    ): Bitmap? {
        val res = getPackResources(packPackage) ?: return null
        val filter = getOrLoadFilter(packPackage, res)
        if (filter.iconBacks.isEmpty() && filter.iconMask == null && filter.iconUpon == null) {
            return null
        }

        val out = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // 1. Optional IconBack (deterministically pick among multiple iconbacks if provided)
        val backName = if (filter.iconBacks.isNotEmpty()) {
            filter.iconBacks[abs(baseBitmap.generationId) % filter.iconBacks.size]
        } else null
        if (backName != null) {
            loadDrawableByName(res, packPackage, backName)?.let { back ->
                back.setBounds(0, 0, targetSizePx, targetSizePx)
                back.draw(canvas)
            }
        }

        // 2. Scaled original bitmap
        val scale = filter.scale.coerceIn(0.45f, 1.15f)
        val scaledSize = (targetSizePx * scale).toInt().coerceAtLeast(1)
        val pad = (targetSizePx - scaledSize) / 2f
        val scaledIcon = Bitmap.createScaledBitmap(baseBitmap, scaledSize, scaledSize, true)

        val iconLayer = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val layerCanvas = Canvas(iconLayer)
        layerCanvas.drawBitmap(scaledIcon, pad, pad, Paint(Paint.ANTI_ALIAS_FLAG))

        // 3. Optional IconMask
        filter.iconMask?.let { maskName ->
            loadDrawableByName(res, packPackage, maskName)?.let { mask ->
                val maskBmp = drawableToSizedBitmap(mask, targetSizePx)
                val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                }
                layerCanvas.drawBitmap(maskBmp, 0f, 0f, maskPaint)
            }
        }

        canvas.drawBitmap(iconLayer, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))

        // 4. Optional IconUpon
        filter.iconUpon?.let { uponName ->
            loadDrawableByName(res, packPackage, uponName)?.let { upon ->
                upon.setBounds(0, 0, targetSizePx, targetSizePx)
                upon.draw(canvas)
            }
        }

        return out
    }

    private fun readLastUpdateTime(packPackage: String): Long {
        return try {
            context.packageManager.getPackageInfo(packPackage, 0).lastUpdateTime
        } catch (_: Exception) {
            0L
        }
    }

    private fun ensureFreshCache(packPackage: String) {
        val currentUpdateTime = readLastUpdateTime(packPackage)
        synchronized(this) {
            val cachedTime = cachedUpdateTimes[packPackage]
            if (cachedTime != null && currentUpdateTime != cachedTime) {
                cachedFilters.remove(packPackage)
                cachedResources.remove(packPackage)
            }
            if (currentUpdateTime > 0L) {
                cachedUpdateTimes[packPackage] = currentUpdateTime
            }
        }
    }

    private fun getPackResources(packPackage: String): Resources? {
        ensureFreshCache(packPackage)
        synchronized(this) {
            cachedResources[packPackage]?.let { return it }
        }
        return try {
            val res = context.packageManager.getResourcesForApplication(packPackage)
            synchronized(this) {
                cachedResources[packPackage] = res
            }
            res
        } catch (_: Exception) {
            null
        }
    }

    private fun getOrLoadFilter(packPackage: String, res: Resources): ParsedAppFilter {
        ensureFreshCache(packPackage)
        synchronized(this) {
            cachedFilters[packPackage]?.let { return it }
        }

        val parsed = tryLoadFilterFromResources(packPackage, res)
        synchronized(this) {
            cachedFilters[packPackage] = parsed
        }
        return parsed
    }

    private fun tryLoadFilterFromResources(packPackage: String, res: Resources): ParsedAppFilter {
        // 1. Standard res/xml/appfilter.xml
        try {
            val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
            if (xmlId != 0) {
                val parsed = res.getXml(xmlId).use { parser -> parseAppFilterPullParser(parser) }
                if (parsed.hasEntries()) return parsed
            }
        } catch (_: Exception) {
        }

        // 2. res/raw/appfilter.xml (used by Icon Pack Studio exported APKs and several modern packs)
        try {
            val rawId = res.getIdentifier("appfilter", "raw", packPackage)
            if (rawId != 0) {
                val rawXml = res.openRawResource(rawId).bufferedReader().use { it.readText() }
                val parsed = parseAppFilterXml(rawXml)
                if (parsed.hasEntries()) return parsed
            }
        } catch (_: Exception) {
        }

        // 3. assets/appfilter.xml fallback
        try {
            val assetXml = res.assets.open("appfilter.xml").bufferedReader().use { it.readText() }
            val parsed = parseAppFilterXml(assetXml)
            if (parsed.hasEntries()) return parsed
        } catch (_: Exception) {
        }

        return ParsedAppFilter()
    }

    private fun ParsedAppFilter.hasEntries(): Boolean =
        componentMap.isNotEmpty() || iconBacks.isNotEmpty() || iconMask != null || iconUpon != null

    private fun loadDrawableByName(res: Resources, packPackage: String, name: String): Drawable? {
        val cleanName = normalizeDrawableName(name)
        if (cleanName.isBlank()) return null

        // Try drawable, then mipmap, then assets image fallback
        for (defType in listOf("drawable", "mipmap")) {
            try {
                val id = res.getIdentifier(cleanName, defType, packPackage)
                if (id != 0) {
                    res.getDrawable(id, null)?.let { return it }
                }
            } catch (_: Exception) {
            }
        }

        for (ext in listOf(".png", ".webp", ".jpg")) {
            try {
                res.assets.open("$cleanName$ext").use { stream ->
                    Drawable.createFromStream(stream, cleanName)?.let { return it }
                }
            } catch (_: Exception) {
            }
        }

        return null
    }

    private fun drawableToSizedBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            return if (src.width == sizePx && src.height == sizePx) src
            else Bitmap.createScaledBitmap(src, sizePx, sizePx, true)
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(c)
        return bmp
    }

    companion object {
        const val ICON_PACK_STUDIO_APP_PKG = "ginlemon.iconpackstudio"
        const val ICON_PACK_STUDIO_EXPORT_PKG = "ginlemon.iconpackstudio.exported"

        fun isIconPackStudioExportPackage(packageName: String): Boolean {
            return packageName == ICON_PACK_STUDIO_EXPORT_PKG ||
                packageName.startsWith("$ICON_PACK_STUDIO_EXPORT_PKG.")
        }

        fun normalizeDrawableName(raw: String): String {
            val trimmed = raw.trim()
            return trimmed
                .removeSuffix(".png")
                .removeSuffix(".webp")
                .removeSuffix(".jpg")
                .removeSuffix(".jpeg")
                .substringAfterLast('/')
        }

        fun parseAppFilterXml(xmlText: String): ParsedAppFilter {
            return try {
                val parser = Xml.newPullParser()
                parser.setInput(StringReader(xmlText))
                parseAppFilterPullParser(parser)
            } catch (_: Exception) {
                ParsedAppFilter()
            }
        }

        fun parseAppFilterPullParser(parser: XmlPullParser): ParsedAppFilter {
            val componentMap = mutableMapOf<String, String>()
            val pkgFallback = mutableMapOf<String, String>()
            val iconBacks = mutableListOf<String>()
            var iconMask: String? = null
            var iconUpon: String? = null
            var scale = 1.0f

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG) {
                    when (parser.name?.lowercase()) {
                        "item" -> {
                            val rawComp = parser.getAttributeValue(null, "component")
                            val drawable = parser.getAttributeValue(null, "drawable")
                                ?.let { normalizeDrawableName(it) }
                            if (!rawComp.isNullOrBlank() && !drawable.isNullOrBlank()) {
                                val normalized = extractComponentPath(rawComp)
                                if (normalized != null) {
                                    componentMap[normalized] = drawable
                                    val pkg = normalized.substringBefore("/")
                                    if (!pkgFallback.containsKey(pkg)) {
                                        pkgFallback[pkg] = drawable
                                    }
                                }
                            }
                        }
                        "iconback" -> {
                            for (i in 0 until parser.attributeCount) {
                                val v = parser.getAttributeValue(i)?.let { normalizeDrawableName(it) }
                                if (!v.isNullOrBlank()) iconBacks.add(v)
                            }
                        }
                        "iconmask" -> {
                            val raw = parser.getAttributeValue(null, "img1")
                                ?: parser.getAttributeValue(null, "img")
                            iconMask = raw?.let { normalizeDrawableName(it) } ?: iconMask
                        }
                        "iconupon" -> {
                            val raw = parser.getAttributeValue(null, "img1")
                                ?: parser.getAttributeValue(null, "img")
                            iconUpon = raw?.let { normalizeDrawableName(it) } ?: iconUpon
                        }
                        "scale" -> {
                            scale = parser.getAttributeValue(null, "factor")?.toFloatOrNull() ?: scale
                        }
                    }
                }
                eventType = parser.next()
            }

            return ParsedAppFilter(
                componentMap = componentMap,
                packageFallbackMap = pkgFallback,
                iconBacks = iconBacks,
                iconMask = iconMask,
                iconUpon = iconUpon,
                scale = scale
            )
        }

        private fun extractComponentPath(raw: String): String? {
            // ComponentInfo{com.pkg/com.pkg.MainActivity} -> com.pkg/com.pkg.MainActivity
            val trimmed = raw.trim()
            val start = trimmed.indexOf('{')
            val end = trimmed.lastIndexOf('}')
            val inner = if (start >= 0 && end > start) {
                trimmed.substring(start + 1, end).trim()
            } else {
                trimmed
            }
            return inner.takeIf { it.contains("/") }
        }
    }
}
