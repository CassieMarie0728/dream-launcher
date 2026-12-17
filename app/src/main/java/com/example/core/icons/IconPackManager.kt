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

data class InstalledIconPack(
    val packageName: String,
    val label: String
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

    fun scanInstalledIconPacks(): List<InstalledIconPack> {
        val pm = context.packageManager
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.anddoes.launcher.THEME",
            "com.gau.go.launcherex.theme"
        )
        val seen = linkedMapOf<String, InstalledIconPack>()
        for (action in actions) {
            try {
                val intent = Intent(action)
                val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                for (info in resolved) {
                    val pkg = info.activityInfo?.packageName ?: continue
                    if (!seen.containsKey(pkg)) {
                        val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                        seen[pkg] = InstalledIconPack(packageName = pkg, label = label)
                    }
                }
            } catch (_: Exception) {
            }
        }
        return seen.values.sortedBy { it.label.lowercase() }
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

        // 1. Optional IconBack
        val backName = filter.iconBacks.firstOrNull()
        if (backName != null) {
            loadDrawableByName(res, packPackage, backName)?.let { back ->
                back.setBounds(0, 0, targetSizePx, targetSizePx)
                back.draw(canvas)
            }
        }

        // 2. Scaled original bitmap
        val scale = filter.scale.coerceIn(0.45f, 1.1f)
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

    private fun getPackResources(packPackage: String): Resources? {
        cachedResources[packPackage]?.let { return it }
        return try {
            val res = context.packageManager.getResourcesForApplication(packPackage)
            cachedResources[packPackage] = res
            res
        } catch (_: Exception) {
            null
        }
    }

    private fun getOrLoadFilter(packPackage: String, res: Resources): ParsedAppFilter {
        cachedFilters[packPackage]?.let { return it }

        val parsed = try {
            val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
            if (xmlId != 0) {
                parseAppFilterPullParser(res.getXml(xmlId))
            } else {
                val assetXml = res.assets.open("appfilter.xml").bufferedReader().use { it.readText() }
                parseAppFilterXml(assetXml)
            }
        } catch (_: Exception) {
            ParsedAppFilter()
        }

        cachedFilters[packPackage] = parsed
        return parsed
    }

    private fun loadDrawableByName(res: Resources, packPackage: String, name: String): Drawable? {
        return try {
            val id = res.getIdentifier(name, "drawable", packPackage)
            if (id != 0) res.getDrawable(id, null) else null
        } catch (_: Exception) {
            null
        }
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
                                val v = parser.getAttributeValue(i)
                                if (!v.isNullOrBlank()) iconBacks.add(v)
                            }
                        }
                        "iconmask" -> {
                            iconMask = parser.getAttributeValue(null, "img1")
                                ?: parser.getAttributeValue(null, "img")
                                ?: iconMask
                        }
                        "iconupon" -> {
                            iconUpon = parser.getAttributeValue(null, "img1")
                                ?: parser.getAttributeValue(null, "img")
                                ?: iconUpon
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
                trimmed.substring(start + 1, end)
            } else {
                trimmed
            }
            return inner.takeIf { it.contains("/") }
        }
    }
}
