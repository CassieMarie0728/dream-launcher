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
import android.os.Process
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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

    fun getFromMemory(key: String): Bitmap? {
        return memoryCache.get(key)
    }

    suspend fun getOrLoadIcon(app: AppEntry): Bitmap = withContext(Dispatchers.IO) {
        val key = app.componentKey
        // 1. Check memory cache
        memoryCache.get(key)?.let { return@withContext it }

        // 2. Check disk cache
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

        // 3. Resolve from system LauncherApps / PackageManager
        val resolved = resolveSystemIcon(app) ?: createTacticalFallbackIcon(app.label, app.componentKey)

        // Cache in memory and disk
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

                // Try LauncherApps first for modern Android & work profile awareness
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

                // Fallback to PackageManager
                val drawable = pm.getActivityIcon(componentName)
                return drawableToBitmap(drawable)
            }
        } catch (_: Exception) {
            // App may be uninstalled or a simulated test app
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

    fun createTacticalFallbackIcon(label: String, seed: String): Bitmap {
        val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val hash = seed.hashCode()
        val hues = floatArrayOf(
            0f, 350f, 210f, 180f, 280f, 30f, 150f
        )
        val baseHue = hues[kotlin.math.abs(hash) % hues.size]

        // Dark industrial background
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

        // Accent border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.HSVToColor(floatArrayOf(baseHue, 0.7f, 0.75f))
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)

        // Monogram initial(s)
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
            // Ignore disk cache write errors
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
