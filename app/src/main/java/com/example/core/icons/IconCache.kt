package com.example.core.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserManager
import android.util.LruCache
import com.example.core.data.local.AppEntry
import com.example.core.theme.IconShapeMask
import com.example.core.theme.IconStyleTreatment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class IconCache(
    private val context: Context,
    private val iconPackManager: IconPackManager = IconPackManager(context)
) {

    private val targetSizePx = 168

    @Volatile
    private var activeIconPackPackage: String? = null

    @Volatile
    private var activeTreatment: IconStyleTreatment = IconStyleTreatment.ORIGINAL

    @Volatile
    private var activeShapeMask: IconShapeMask = IconShapeMask.DEFAULT

    private val _styleSignature = MutableStateFlow("none|ORIGINAL|DEFAULT")
    val styleSignature: StateFlow<String> = _styleSignature.asStateFlow()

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

    private val wallpaperDir = File(context.filesDir, "wallpapers").apply {
        if (!exists()) mkdirs()
    }

    fun updateIconStyling(
        iconPackPackage: String?,
        treatment: IconStyleTreatment,
        shapeMask: IconShapeMask
    ) {
        val normalizedPack = iconPackPackage?.takeIf { it.isNotBlank() }
        val packSig = iconPackManager.getPackVersionSignature(normalizedPack)
        val nextSig = "$packSig|${treatment.name}|${shapeMask.name}"
        if (nextSig != _styleSignature.value) {
            activeIconPackPackage = normalizedPack
            activeTreatment = treatment
            activeShapeMask = shapeMask
            _styleSignature.value = nextSig
        }
    }

    fun refreshActivePackSignature(iconPackPackage: String? = activeIconPackPackage) {
        val normalizedPack = iconPackPackage?.takeIf { it.isNotBlank() } ?: return
        iconPackManager.invalidatePack(normalizedPack)
        if (activeIconPackPackage != normalizedPack) return
        val packSig = iconPackManager.getPackVersionSignature(normalizedPack)
        val nextSig = "$packSig|${activeTreatment.name}|${activeShapeMask.name}"
        memoryCache.evictAll()
        _styleSignature.value = if (nextSig != _styleSignature.value) {
            nextSig
        } else {
            "$packSig@${System.currentTimeMillis()}|${activeTreatment.name}|${activeShapeMask.name}"
        }
    }

    fun invalidateIconPack(packPackage: String) {
        iconPackManager.invalidatePack(packPackage)
        if (activeIconPackPackage == packPackage) {
            refreshActivePackSignature(packPackage)
        }
    }

    private fun cacheKeyFor(app: AppEntry): String {
        val sig = _styleSignature.value
        val customParts = buildList {
            if (!app.customIconUri.isNullOrBlank()) add("uri:${app.customIconUri}")
            if (!app.customPackIconSpec.isNullOrBlank()) add("pack:${app.customPackIconSpec}")
            if (!app.customIconShape.isNullOrBlank()) add("shape:${app.customIconShape}")
        }
        return if (customParts.isNotEmpty()) {
            "${app.componentKey}::${customParts.joinToString("::")}::$sig"
        } else {
            "${app.componentKey}::$sig"
        }
    }

    fun getFromMemory(app: AppEntry): Bitmap? {
        return memoryCache.get(cacheKeyFor(app))
    }

    fun getFromMemory(key: String): Bitmap? {
        return memoryCache.get(key)
    }

    fun invalidateApp(componentKey: String) {
        val snapshot = memoryCache.snapshot().keys
        for (k in snapshot) {
            if (k == componentKey || k.startsWith("$componentKey::")) {
                memoryCache.remove(k)
            }
        }
    }

    fun invalidatePackage(packageName: String) {
        val prefix = "$packageName/"
        val snapshot = memoryCache.snapshot().keys
        for (k in snapshot) {
            if (k.startsWith(prefix)) {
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

    suspend fun saveCustomIconBitmap(componentKey: String, bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        try {
            val scaled = if (bitmap.width == targetSizePx && bitmap.height == targetSizePx) {
                bitmap
            } else {
                Bitmap.createScaledBitmap(bitmap, targetSizePx, targetSizePx, true)
            }
            val file = File(customIconsDir, "shortcut_${hashKey(componentKey)}.png")
            saveToDisk(file, scaled)
            invalidateApp(componentKey)
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun convertDrawableToBitmap(drawable: Drawable): Bitmap = drawableToBitmap(drawable)

    suspend fun saveFolderCoverFromUri(folderId: String, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val raw = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val scaled = Bitmap.createScaledBitmap(raw, 256, 256, true)
            val file = File(customIconsDir, "folder_${hashKey(folderId)}_${System.currentTimeMillis()}.png")
            customIconsDir.listFiles()?.forEach { old ->
                if (old.name.startsWith("folder_${hashKey(folderId)}_")) old.delete()
            }
            saveToDisk(file, scaled)
            memoryCache.put("folder_cover::${file.absolutePath}", scaled)
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadFolderCoverBitmap(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val cacheKey = "folder_cover::$path"
        memoryCache.get(cacheKey)?.let { return@withContext it }
        try {
            val file = File(path)
            if (file.exists()) {
                val bmp = BitmapFactory.decodeFile(file.absolutePath)
                if (bmp != null) {
                    memoryCache.put(cacheKey, bmp)
                    return@withContext bmp
                }
            }
        } catch (_: Exception) {
        }
        null
    }

    suspend fun listPackDrawables(packPackage: String, limit: Int = 180): List<String> =
        withContext(Dispatchers.IO) {
            iconPackManager.listPackDrawables(packPackage, limit)
        }

    suspend fun searchPackDrawables(packPackage: String, query: String, limit: Int = 180): List<String> =
        withContext(Dispatchers.IO) {
            iconPackManager.searchPackDrawables(packPackage, query, limit)
        }

    suspend fun loadPackIconBitmap(packSpec: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (packSpec.isNullOrBlank() || !packSpec.contains("::")) return@withContext null
        val cacheKey = "pack_icon::$packSpec"
        memoryCache.get(cacheKey)?.let { return@withContext it }
        val packPkg = packSpec.substringBefore("::")
        val drawableName = packSpec.substringAfter("::")
        val drawable = iconPackManager.loadPackDrawableByName(packPkg, drawableName) ?: return@withContext null
        val bmp = drawableToBitmap(drawable)
        memoryCache.put(cacheKey, bmp)
        bmp
    }

    suspend fun saveCustomWallpaperFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val raw = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            // Cap max dimension cleanly for smooth GPU rendering on S24 FE
            val maxDim = 2400
            val finalBitmap = if (raw.width > maxDim || raw.height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height)
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * ratio).toInt().coerceAtLeast(1),
                    (raw.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else raw
            val file = File(wallpaperDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
            wallpaperDir.listFiles()?.forEach { old -> if (old.name.startsWith("custom_wallpaper_")) old.delete() }
            FileOutputStream(file).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getOrLoadIcon(app: AppEntry): Bitmap = withContext(Dispatchers.IO) {
        val key = cacheKeyFor(app)
        memoryCache.get(key)?.let { return@withContext it }

        val currentPack = activeIconPackPackage
        val currentTreatment = activeTreatment
        val currentShape = activeShapeMask

        // 1. Check disk cache for this exact styled key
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

        // 2. Resolve base icon (custom user photo -> per-app icon pack pick -> external icon pack -> system icon -> tactical fallback)
        val baseBitmap = resolveUnmaskedBaseBitmap(app, currentPack)

        // 3. Apply tactical icon treatment and per-app (or global) shape mask
        val resolvedShape = app.customIconShape
            ?.takeIf { it.isNotBlank() }
            ?.let { IconShapeMask.fromName(it) }
            ?: currentShape
        var styled = applyIconTreatment(baseBitmap, currentTreatment)
        styled = applyShapeMask(styled, resolvedShape)

        memoryCache.put(key, styled)
        saveToDisk(diskFile, styled)

        styled
    }

    suspend fun loadUnmaskedBaseIcon(app: AppEntry): Bitmap = withContext(Dispatchers.IO) {
        val base = resolveUnmaskedBaseBitmap(app, activeIconPackPackage)
        applyIconTreatment(base, activeTreatment)
    }

    private suspend fun resolveUnmaskedBaseBitmap(app: AppEntry, currentPack: String?): Bitmap {
        var baseBitmap: Bitmap? = null
        if (!app.customIconUri.isNullOrBlank()) {
            val customFile = File(app.customIconUri)
            if (customFile.exists()) {
                try {
                    baseBitmap = BitmapFactory.decodeFile(customFile.absolutePath)
                } catch (_: Exception) {
                }
            }
        }

        if (baseBitmap == null && !app.customPackIconSpec.isNullOrBlank()) {
            baseBitmap = loadPackIconBitmap(app.customPackIconSpec)
        }

        if (baseBitmap == null) {
            baseBitmap = if (!app.webUrl.isNullOrBlank()) {
                createTacticalWebIcon(app.customLabel ?: app.label, app.webUrl)
            } else {
                resolvePackOrSystemIcon(app, currentPack)
                    ?: createTacticalFallbackIcon(app.customLabel ?: app.label, app.componentKey)
            }
        }
        return baseBitmap
    }

    private fun resolvePackOrSystemIcon(app: AppEntry, packPackage: String?): Bitmap? {
        val parts = app.componentKey.split("/")
        val pkg = parts.getOrNull(0)
        val act = parts.getOrNull(1)

        if (packPackage != null && pkg != null && act != null) {
            val packDrawable = iconPackManager.resolvePackDrawable(packPackage, pkg, act)
            if (packDrawable != null) {
                return drawableToBitmap(packDrawable)
            }
        }

        val systemBitmap = resolveSystemIcon(app) ?: return null
        if (packPackage != null) {
            val masked = iconPackManager.applyPackMaskIfAvailable(packPackage, systemBitmap, targetSizePx)
            if (masked != null) return masked
        }
        return systemBitmap
    }

    private fun resolveSystemIcon(app: AppEntry): Bitmap? {
        try {
            val pm: PackageManager = context.packageManager
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
            val userHandle = if (app.userSerial == 0L) {
                Process.myUserHandle()
            } else {
                userManager?.getUserForSerialNumber(app.userSerial) ?: Process.myUserHandle()
            }

            // Pinned Android shortcuts / Chrome PWAs: query LauncherApps directly for shortcut artwork
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && app.isPwaOrShortcut && !app.shortcutId.isNullOrBlank() && launcherApps != null) {
                try {
                    val query = LauncherApps.ShortcutQuery().apply {
                        setPackage(app.packageName)
                        setShortcutIds(listOf(app.shortcutId))
                        setQueryFlags(
                            LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
                                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                        )
                    }
                    val shortcutInfo = launcherApps.getShortcuts(query, userHandle)?.firstOrNull()
                    if (shortcutInfo != null) {
                        val shortcutDrawable = launcherApps.getShortcutIconDrawable(
                            shortcutInfo,
                            context.resources.displayMetrics.densityDpi
                        )
                        if (shortcutDrawable != null) {
                            return drawableToBitmap(shortcutDrawable)
                        }
                    }
                } catch (_: Exception) {
                }
            }

            val parts = app.componentKey.split("/")
            if (parts.size >= 2) {
                val pkg = parts[0]
                val act = parts[1]
                val componentName = ComponentName(pkg, act)

                if (launcherApps != null && !app.isPwaOrShortcut) {
                    val activityList = launcherApps.getActivityList(pkg, userHandle)
                    val matching = activityList.find { it.componentName == componentName }
                    if (matching != null) {
                        val drawable = matching.getBadgedIcon(context.resources.displayMetrics.densityDpi)
                        return drawableToBitmap(drawable)
                    }
                }

                if (!app.isPwaOrShortcut) {
                    val drawable = pm.getActivityIcon(componentName)
                    return drawableToBitmap(drawable)
                }
            }

            if (app.packageName.isNotBlank()) {
                val appIcon = pm.getApplicationIcon(app.packageName)
                return drawableToBitmap(appIcon)
            }
        } catch (_: Exception) {
        }
        return null
    }

    fun applyIconTreatment(source: Bitmap, treatment: IconStyleTreatment): Bitmap {
        if (treatment == IconStyleTreatment.ORIGINAL) return source

        val out = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        when (treatment) {
            IconStyleTreatment.MONOCHROME_ASH -> {
                val cm = ColorMatrix().apply {
                    setSaturation(0f)
                }
                val contrast = ColorMatrix(
                    floatArrayOf(
                        1.15f, 0f, 0f, 0f, 10f,
                        0f, 1.15f, 0f, 0f, 10f,
                        0f, 0f, 1.15f, 0f, 10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                cm.postConcat(contrast)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(cm)
                }
                val scaled = Bitmap.createScaledBitmap(source, targetSizePx, targetSizePx, true)
                canvas.drawBitmap(scaled, 0f, 0f, paint)
            }

            IconStyleTreatment.BLOOD_OATH_DUOTONE -> {
                // Desaturate + push reds while keeping deep obsidian shadows
                val gray = ColorMatrix().apply { setSaturation(0f) }
                val crimson = ColorMatrix(
                    floatArrayOf(
                        1.25f, 0f, 0f, 0f, 22f,
                        0.28f, 0f, 0f, 0f, -10f,
                        0.28f, 0f, 0f, 0f, -10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                gray.postConcat(crimson)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(gray)
                }
                val scaled = Bitmap.createScaledBitmap(source, targetSizePx, targetSizePx, true)
                canvas.drawBitmap(scaled, 0f, 0f, paint)
            }

            IconStyleTreatment.OBSIDIAN_BADGE -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(16, 18, 20)
                }
                val rect = RectF(4f, 4f, targetSizePx - 4f, targetSizePx - 4f)
                canvas.drawRoundRect(rect, 32f, 32f, bgPaint)

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = Color.rgb(78, 75, 81)
                }
                canvas.drawRoundRect(rect, 32f, 32f, borderPaint)

                val innerSize = (targetSizePx * 0.72f).toInt()
                val pad = (targetSizePx - innerSize) / 2f
                val scaled = Bitmap.createScaledBitmap(source, innerSize, innerSize, true)
                canvas.drawBitmap(scaled, pad, pad, Paint(Paint.ANTI_ALIAS_FLAG))
            }

            IconStyleTreatment.ORIGINAL -> return source
        }
        return out
    }

    fun applyShapeMask(source: Bitmap, mask: IconShapeMask): Bitmap {
        if (mask == IconShapeMask.DEFAULT) return source

        val out = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val w = targetSizePx.toFloat()
        val h = targetSizePx.toFloat()
        val path = Path()

        val inset = 4f
        val left = inset
        val top = inset
        val right = w - inset
        val bottom = h - inset
        val cx = w / 2f
        val cy = h / 2f
        val s = right - left

        when (mask) {
            IconShapeMask.CIRCLE -> {
                path.addCircle(cx, cy, s / 2f, Path.Direction.CW)
            }
            IconShapeMask.FLOWER -> {
                // 4-lobe soft clover/flower matching classic Android icon shapes
                val rx = s * 0.30f
                path.moveTo(cx, top)
                path.cubicTo(cx + rx * 0.72f, top, right - s * 0.14f, top + s * 0.08f, right - s * 0.14f, cy - rx * 0.62f)
                path.cubicTo(right, cy - rx * 0.35f, right, cy + rx * 0.35f, right - s * 0.14f, cy + rx * 0.62f)
                path.cubicTo(right - s * 0.14f, bottom - s * 0.08f, cx + rx * 0.72f, bottom, cx, bottom)
                path.cubicTo(cx - rx * 0.72f, bottom, left + s * 0.14f, bottom - s * 0.08f, left + s * 0.14f, cy + rx * 0.62f)
                path.cubicTo(left, cy + rx * 0.35f, left, cy - rx * 0.35f, left + s * 0.14f, cy - rx * 0.62f)
                path.cubicTo(left + s * 0.14f, top + s * 0.08f, cx - rx * 0.72f, top, cx, top)
                path.close()
            }
            IconShapeMask.HEX -> {
                path.moveTo(cx, top)
                path.lineTo(right, top + s * 0.25f)
                path.lineTo(right, bottom - s * 0.25f)
                path.lineTo(cx, bottom)
                path.lineTo(left, bottom - s * 0.25f)
                path.lineTo(left, top + s * 0.25f)
                path.close()
            }
            IconShapeMask.PEBBLE -> {
                // Organic smooth rounded pebble (slightly wider right-top, softer bottom-left)
                path.moveTo(cx, top)
                path.cubicTo(right - s * 0.04f, top, right, top + s * 0.14f, right, cy)
                path.cubicTo(right, bottom - s * 0.08f, right - s * 0.16f, bottom, cx, bottom)
                path.cubicTo(left + s * 0.10f, bottom, left, bottom - s * 0.18f, left, cy + s * 0.02f)
                path.cubicTo(left, top + s * 0.12f, left + s * 0.14f, top, cx, top)
                path.close()
            }
            IconShapeMask.SQUARE -> {
                path.addRoundRect(RectF(left, top, right, bottom), s * 0.06f, s * 0.06f, Path.Direction.CW)
            }
            IconShapeMask.SQUARE_TAPERED -> {
                // Scalloped / tapered edge square
                val wav = s * 0.045f
                val corner = s * 0.16f
                path.moveTo(left + corner, top)
                path.quadTo(cx - s * 0.18f, top + wav, cx, top)
                path.quadTo(cx + s * 0.18f, top + wav, right - corner, top)
                path.quadTo(right, top, right, top + corner)
                path.quadTo(right - wav, cy - s * 0.18f, right, cy)
                path.quadTo(right - wav, cy + s * 0.18f, right, bottom - corner)
                path.quadTo(right, bottom, right - corner, bottom)
                path.quadTo(cx + s * 0.18f, bottom - wav, cx, bottom)
                path.quadTo(cx - s * 0.18f, bottom - wav, left + corner, bottom)
                path.quadTo(left, bottom, left, bottom - corner)
                path.quadTo(left + wav, cy + s * 0.18f, left, cy)
                path.quadTo(left + wav, cy - s * 0.18f, left, top + corner)
                path.quadTo(left, top, left + corner, top)
                path.close()
            }
            IconShapeMask.SQUIRCLE -> {
                path.addRoundRect(RectF(left, top, right, bottom), s * 0.28f, s * 0.28f, Path.Direction.CW)
            }
            IconShapeMask.TEARDROP -> {
                // Classic Pixel teardrop: 3 rounded corners + sharp bottom-right corner
                val r = s * 0.50f
                val sr = s * 0.12f
                path.addRoundRect(
                    RectF(left, top, right, bottom),
                    floatArrayOf(r, r, r, r, sr, sr, r, r),
                    Path.Direction.CW
                )
            }
            IconShapeMask.TOUCHWIZ -> {
                // Smooth Samsung-style super-ellipse squircle
                path.moveTo(cx, top)
                path.cubicTo(right - s * 0.08f, top, right, top + s * 0.08f, right, cy)
                path.cubicTo(right, bottom - s * 0.08f, right - s * 0.08f, bottom, cx, bottom)
                path.cubicTo(left + s * 0.08f, bottom, left, bottom - s * 0.08f, left, cy)
                path.cubicTo(left, top + s * 0.08f, left + s * 0.08f, top, cx, top)
                path.close()
            }
            IconShapeMask.VESSEL,
            IconShapeMask.CUT_CORNER -> {
                val cut = s * 0.22f
                path.moveTo(left + cut, top)
                path.lineTo(right - cut, top)
                path.lineTo(right, top + cut)
                path.lineTo(right, bottom - cut)
                path.lineTo(right - cut, bottom)
                path.lineTo(left + cut, bottom)
                path.lineTo(left, bottom - cut)
                path.lineTo(left, top + cut)
                path.close()
            }
            IconShapeMask.DEFAULT -> return source
        }

        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, maskPaint)

        val scaled = if (source.width == targetSizePx && source.height == targetSizePx) source
        else Bitmap.createScaledBitmap(source, targetSizePx, targetSizePx, true)
        val srcInPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(scaled, 0f, 0f, srcInPaint)
        return out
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
