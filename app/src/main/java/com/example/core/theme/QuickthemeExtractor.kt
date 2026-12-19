package com.example.core.theme

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlin.math.abs

data class ExtractedPalette(
    val bgHex: String,
    val surfaceHex: String,
    val accentHex: String,
    val textPrimaryHex: String,
    val textMutedHex: String
)

/**
 * Pure offline wallpaper color extractor (Action Launcher-inspired "Quicktheme").
 * Downscales the image, buckets dominant hues by saturation & luminance, and produces
 * a readable dark-mode palette with guaranteed high contrast text.
 */
object QuickthemeExtractor {

    fun extractFromFile(path: String?): ExtractedPalette? {
        if (path.isNullOrBlank()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 128 || bounds.outHeight / sampleSize > 128) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = BitmapFactory.decodeFile(path, opts) ?: return null
            val scaled = Bitmap.createScaledBitmap(raw, 48, 48, true)
            if (scaled !== raw) raw.recycle()
            val pixels = IntArray(scaled.width * scaled.height)
            scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
            scaled.recycle()
            extractPaletteFromPixels(pixels)
        }.getOrNull()
    }

    /**
     * Pure JVM-safe palette extraction from ARGB pixel ints.
     */
    fun extractPaletteFromPixels(pixels: IntArray): ExtractedPalette {
        if (pixels.isEmpty()) {
            return ExtractedPalette("#0B0F0F", "#15191C", "#981518", "#F2F4F5", "#9AA3AB")
        }

        // 12 hue buckets (30° each) scoring pixels weighted by saturation and mid-luminance
        val hueWeights = DoubleArray(12)
        val hueR = DoubleArray(12)
        val hueG = DoubleArray(12)
        val hueB = DoubleArray(12)

        var totalR = 0.0
        var totalG = 0.0
        var totalB = 0.0
        var count = 0

        for (px in pixels) {
            val a = (px ushr 24) and 0xFF
            if (a < 128) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF

            totalR += r
            totalG += g
            totalB += b
            count++

            val rf = r / 255.0
            val gf = g / 255.0
            val bf = b / 255.0
            val max = maxOf(rf, gf, bf)
            val min = minOf(rf, gf, bf)
            val delta = max - min
            if (delta < 0.08) continue

            val sat = if (max > 0.0) delta / max else 0.0
            val lum = (max + min) / 2.0
            if (sat < 0.2 || lum < 0.14 || lum > 0.88) continue

            val hueDeg = when (max) {
                rf -> 60.0 * (((gf - bf) / delta) % 6.0)
                gf -> 60.0 * (((bf - rf) / delta) + 2.0)
                else -> 60.0 * (((rf - gf) / delta) + 4.0)
            }.let { if (it < 0.0) it + 360.0 else it }

            val bucket = ((hueDeg / 30.0).toInt()).coerceIn(0, 11)
            val midBonus = 1.0 - abs(lum - 0.52)
            val weight = (sat * 1.4) + (midBonus * 0.6)
            hueWeights[bucket] += weight
            hueR[bucket] += r * weight
            hueG[bucket] += g * weight
            hueB[bucket] += b * weight
        }

        val avgR = if (count > 0) (totalR / count).toInt() else 14
        val avgG = if (count > 0) (totalG / count).toInt() else 16
        val avgB = if (count > 0) (totalB / count).toInt() else 18

        // Pick dominant vivid hue bucket for accent
        var bestBucket = -1
        var bestWeight = 0.0
        for (i in 0 until 12) {
            if (hueWeights[i] > bestWeight) {
                bestWeight = hueWeights[i]
                bestBucket = i
            }
        }

        val (accR, accG, accB) = if (bestBucket >= 0 && bestWeight > 0.0) {
            val w = hueWeights[bestBucket]
            Triple(
                (hueR[bestBucket] / w).toInt().coerceIn(0, 255),
                (hueG[bestBucket] / w).toInt().coerceIn(0, 255),
                (hueB[bestBucket] / w).toInt().coerceIn(0, 255)
            )
        } else {
            // Neutral monochrome wallpaper fallback: warm crimson-steel accent
            Triple(180, 62, 66)
        }

        // Ensure accent pops cleanly against a dark base
        val boostedAccent = boostChannelLuminance(accR, accG, accB, minLum = 0.34, maxLum = 0.72)

        // Subtle wallpaper-tinted dark background & lifted surface
        val bgR = (avgR * 0.14).toInt().coerceIn(6, 22)
        val bgG = (avgG * 0.14).toInt().coerceIn(6, 22)
        val bgB = (avgB * 0.14).toInt().coerceIn(8, 26)

        val surfR = (bgR + 14 + (boostedAccent.first * 0.05).toInt()).coerceIn(18, 42)
        val surfG = (bgG + 14 + (boostedAccent.second * 0.05).toInt()).coerceIn(18, 42)
        val surfB = (bgB + 16 + (boostedAccent.third * 0.05).toInt()).coerceIn(20, 46)

        return ExtractedPalette(
            bgHex = toHex(bgR, bgG, bgB),
            surfaceHex = toHex(surfR, surfG, surfB),
            accentHex = toHex(boostedAccent.first, boostedAccent.second, boostedAccent.third),
            textPrimaryHex = "#F4F5F6",
            textMutedHex = "#A2AAB2"
        )
    }

    private fun boostChannelLuminance(r: Int, g: Int, b: Int, minLum: Double, maxLum: Double): Triple<Int, Int, Int> {
        val lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
        val factor = when {
            lum <= 0.01 -> 1.0
            lum < minLum -> (minLum / lum).coerceAtMost(1.8)
            lum > maxLum -> maxLum / lum
            else -> 1.0
        }
        return Triple(
            (r * factor).toInt().coerceIn(0, 255),
            (g * factor).toInt().coerceIn(0, 255),
            (b * factor).toInt().coerceIn(0, 255)
        )
    }

    private fun toHex(r: Int, g: Int, b: Int): String =
        "#%02X%02X%02X".format(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
}
