package com.example.core.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Process
import android.util.LruCache
import com.example.core.data.local.AppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class IconCache(private val context: Context) {

    private val targetSizePx = 168

    // ~32 MB in-memory LRU cache
    private val memoryCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount
        }
    }

    private val diskCacheDir = File(context.cacheDir, "icons").apply {
        if (!exists()) mkdirs()
    }

    private val customIconsDir = File(context.filesDir, "custom_icons").apply {
        if (!exists()) mkdirs()
    }

    private fun cacheKeyFor(app: AppEntry): String {
        return if (!app.customIconUri.isNullOrBlank()) {
            "${app.componentKey}::${app.customIconUri}"
        } else {
            app.componentKey
        }
    }

    fun getFromMemory(app: AppEntry): Bitmap? {
        return memoryCache.get(cacheKeyFor(app))
    }

    fun getFromMemory(key: String): Bitmap? {
        return memoryCache.get(key)
    }

    fun invalidateApp(componentKey: String) {
        // Evict any cached entries matching componentKey
        val snapshot = memoryCache.snapshot().keys
        for (k in snapshot) {
            if (k == componentKey || k.startsWith("$componentKey::")) {
                memoryCache.remove(k)
            }
        }
    }

    suspend fun saveCustomIconFromUri(componentKey: String, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val raw = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val scaled = Bitmap.createScaledBitmap(raw, targetSizePx, targetSizePx, true)
            val file = File(customIconsDir, "${hashKey(componentKey)}_${System.currentTimeMillis()}.png")
            saveToDisk(file, scaled)
            invalidateApp(componentKey)
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getOrLoadIcon(app: AppEntry): Bitmap = withContext(Dispatchers.IO) {
        val key = cacheKeyFor(app)
        memoryCache.get(key)?.let { return@withContext it }

        // Check custom icon path first
        if (!app.customIconUri.isNullOrBlank()) {
            val customFile = File(app.customIconUri)
            if (customFile.exists()) {
                try {
                    val customBmp = BitmapFactory.decodeFile(customFile.absolutePath)
                    if (customBmp != null) {
                        memoryCache.put(key, customBmp)
                        return@withContext customBmp
                    }
                } catch (_: Exception) {
                }
            }
        }

        // Check disk cache
        val diskFile = File(diskCacheDir, "${hashKey(key)}.png")
        if (diskFile.exists()) {
            try {
                val bitmap = BitmapFactory.decodeFile(diskFile.absolutePath)
                if (bitmap != null) {
                    memoryCache.put(key, bitmap)
                    return@withContext bitmap
                }
            } catch (_: Exception) {
                diskFile.delete()
            }
        }

        // Resolve from system or create tactical web/app fallback
        val resolved = if (!app.webUrl.isNullOrBlank()) {
            createTacticalWebIcon(app.customLabel ?: app.label, app.webUrl)
        } else {
            resolveSystemIcon(app) ?: createTacticalFallbackIcon(app.customLabel ?: app.label, app.componentKey)
        }

        memoryCache.put(key, resolved)
        saveToDisk(diskFile, resolved)

        resolved
    }

    private fun resolveSystemIcon(app: AppEntry): Bitmap? {
        try {
            val pm: PackageManager = context.packageManager
            val parts = app.componentKey.split("/")
            if (parts.size >= 2) {
                val pkg = parts[0]
                val act = parts[1]
                val componentName = ComponentName(pkg, act)

                val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                if (launcherApps != null) {
                    val userHandle = Process.myUserHandle()
                    val activityList = launcherApps.getActivityList(pkg, userHandle)
                    val matching = activityList.find { it.componentName == componentName }
                    if (matching != null) {
                        val drawable = matching.getBadgedIcon(context.resources.displayMetrics.densityDpi)
                        return drawableToBitmap(drawable)
                    }
                }

                val drawable = pm.getActivityIcon(componentName)
                return drawableToBitmap(drawable)
            }
        } catch (_: Exception) {
        }
        return null
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width == targetSizePx && src.height == targetSizePx) {
                return src
            }
            return Bitmap.createScaledBitmap(src, targetSizePx, targetSizePx, true)
        }

        val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, targetSizePx, targetSizePx)
        drawable.draw(canvas)
        return bitmap
    }

    fun createTacticalWebIcon(label: String, url: String): Bitmap {
        val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, targetSizePx.toFloat(), targetSizePx.toFloat(),
                Color.rgb(34, 14, 16),
                Color.rgb(11, 15, 15),
                Shader.TileMode.CLAMP
            )
        }
        val rect = RectF(6f, 6f, targetSizePx - 6f, targetSizePx - 6f)
        canvas.drawRoundRect(rect, 28f, 28f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.rgb(152, 21, 24)
        }
        canvas.drawRoundRect(rect, 28f, 28f, borderPaint)

        val cleanLabel = label.trim()
        val text = if (cleanLabel.isNotEmpty()) cleanLabel.take(2).uppercase() else "WEB"

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 245, 245)
            textSize = 52f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val bounds = Rect()
        textPaint.getTextBounds(text, 0, text.length, bounds)
        val yPos = (targetSizePx / 2f) - bounds.exactCenterY() - 8f
        canvas.drawText(text, targetSizePx / 2f, yPos, textPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(152, 21, 24)
            textSize = 22f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText("LINK", targetSizePx / 2f, targetSizePx - 26f, badgePaint)

        return bitmap
    }

    fun createTacticalFallbackIcon(label: String, seed: String): Bitmap {
        val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val hash = seed.hashCode()
        val hues = floatArrayOf(0f, 350f, 210f, 180f, 280f, 30f, 150f)
        val baseHue = hues[kotlin.math.abs(hash) % hues.size]

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, targetSizePx.toFloat(), targetSizePx.toFloat(),
                Color.rgb(26, 28, 30),
                Color.rgb(11, 15, 15),
                Shader.TileMode.CLAMP
            )
        }

        val rect = RectF(6f, 6f, targetSizePx - 6f, targetSizePx - 6f)
        val cornerRadius = 24f
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.HSVToColor(floatArrayOf(baseHue, 0.7f, 0.75f))
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)

        val cleanLabel = label.trim()
        val text = when {
            cleanLabel.isEmpty() -> "•"
            cleanLabel.length >= 2 && cleanLabel.contains(" ") -> {
                val words = cleanLabel.split(" ").filter { it.isNotEmpty() }
                if (words.size >= 2) "${words[0].first()}${words[1].first()}".uppercase()
                else cleanLabel.take(2).uppercase()
            }
            cleanLabel.length >= 2 -> cleanLabel.take(2).uppercase()
            else -> cleanLabel.take(1).uppercase()
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 245, 245)
            textSize = 56f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        val bounds = Rect()
        textPaint.getTextBounds(text, 0, text.length, bounds)
        val yPos = (targetSizePx / 2f) - bounds.exactCenterY()
        canvas.drawText(text, targetSizePx / 2f, yPos, textPaint)

        return bitmap
    }

    private fun saveToDisk(file: File, bitmap: Bitmap) {
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        } catch (_: Exception) {
        }
    }

    private fun hashKey(key: String): String {
        return try {
            val md = MessageDigest.getInstance("MD5")
            val bytes = md.digest(key.toByteArray())
            bytes.joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            key.replace(Regex("[^a-zA-Z0-9]"), "_")
        }
    }

    fun clear() {
        memoryCache.evictAll()
        diskCacheDir.deleteRecursively()
        diskCacheDir.mkdirs()
    }
}
