package com.example.core.theme

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import java.io.File

object CustomFontStorage {

    private const val DIR_NAME = "custom_fonts"
    private const val MAX_FONT_BYTES = 16L * 1024L * 1024L // 16 MB safety guard

    private fun fontsDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Checks common TrueType / OpenType SFNT header signatures so non-font files fail fast.
     */
    fun isValidFontHeader(header: ByteArray): Boolean {
        if (header.size < 4) return false
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF
        val b3 = header[3].toInt() and 0xFF
        // TrueType 1.0: 00 01 00 00
        if (b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00) return true
        // OpenType CFF: "OTTO"
        if (b0 == 'O'.code && b1 == 'T'.code && b2 == 'T'.code && b3 == 'O'.code) return true
        // Apple TrueType: "true"
        if (b0 == 't'.code && b1 == 'r'.code && b2 == 'u'.code && b3 == 'e'.code) return true
        // PostScript Type 1 sfnt: "typ1"
        if (b0 == 't'.code && b1 == 'y'.code && b2 == 'p'.code && b3 == '1'.code) return true
        // TrueType collection: "ttcf"
        if (b0 == 't'.code && b1 == 't'.code && b2 == 'c'.code && b3 == 'f'.code) return true
        return false
    }

    fun sanitizeFontFileName(rawName: String?, fallbackSlot: String): String {
        val base = (rawName ?: fallbackSlot)
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .trim()
        val ext = base.substringAfterLast('.', missingDelimiterValue = "ttf").lowercase()
        val safeExt = if (ext == "otf" || ext == "ttf" || ext == "ttc") ext else "ttf"
        val stem = base
            .substringBeforeLast('.', missingDelimiterValue = base)
            .replace(Regex("[^A-Za-z0-9_-]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { fallbackSlot.lowercase() }
        return "${fallbackSlot.lowercase()}__${stem}.$safeExt"
    }

    fun displayFontName(path: String?): String? {
        if (path.isNullOrBlank()) return null
        val name = File(path).name
        val stripped = name
            .substringAfter("__", missingDelimiterValue = name)
            .substringBeforeLast('.', missingDelimiterValue = name)
            .replace('_', ' ')
            .trim()
        return stripped.takeIf { it.isNotBlank() } ?: name
    }

    fun importFontFromUri(
        context: Context,
        uri: Uri,
        slot: String,
        previousPath: String? = null
    ): String? {
        return runCatching {
            val resolver = context.contentResolver
            val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
            val fileName = sanitizeFontFileName(displayName, slot)
            val destFile = File(fontsDir(context), fileName)

            val input = resolver.openInputStream(uri) ?: return null
            var totalBytes = 0L
            input.use { ins ->
                destFile.outputStream().use { out ->
                    val buffer = ByteArray(8192)
                    var read = ins.read(buffer)
                    var checkedHeader = false
                    while (read >= 0) {
                        if (!checkedHeader && read >= 4) {
                            if (!isValidFontHeader(buffer)) {
                                destFile.delete()
                                return null
                            }
                            checkedHeader = true
                        }
                        totalBytes += read
                        if (totalBytes > MAX_FONT_BYTES) {
                            destFile.delete()
                            return null
                        }
                        out.write(buffer, 0, read)
                        read = ins.read(buffer)
                    }
                    if (!checkedHeader) {
                        destFile.delete()
                        return null
                    }
                }
            }

            // Validate that Android can actually parse the typeface before accepting
            val typeface = runCatching { Typeface.createFromFile(destFile) }.getOrNull()
            if (typeface == null) {
                destFile.delete()
                return null
            }

            if (!previousPath.isNullOrBlank() && previousPath != destFile.absolutePath) {
                deleteCustomFont(previousPath)
            }
            destFile.absolutePath
        }.getOrNull()
    }

    fun deleteCustomFont(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    fun loadCustomFontFamily(path: String?): FontFamily? {
        if (path.isNullOrBlank()) return null
        return runCatching {
            val file = File(path)
            if (!file.exists() || !file.canRead()) return null
            val typeface = Typeface.createFromFile(file) ?: return null
            FontFamily(typeface)
        }.getOrNull()
    }
}
