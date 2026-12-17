package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Void Black / Blood Oath Palette
val VoidBlack = Color(0xFF0B0F0F)
val DarkTitaniumSurface = Color(0xFF1A1C1E)
val BloodOathRed = Color(0xFF981518)
val GhostSkinWhite = Color(0xFFF5F5F5)
val AftermathAsh = Color(0xFFA8A9AD)
val GunmetalGray = Color(0xFF4E4B51)
val DeepCharcoal = Color(0xFF121417)
val CrimsonHighlight = Color(0xFFB81B1F)

fun parseHexColor(hex: String, defaultColor: Color = VoidBlack): Color {
    return try {
        val clean = hex.removePrefix("#")
        val colorInt = if (clean.length == 6) {
            (0xFF000000 or clean.toLong(16)).toInt()
        } else if (clean.length == 8) {
            clean.toLong(16).toInt()
        } else {
            return defaultColor
        }
        Color(colorInt)
    } catch (_: Exception) {
        defaultColor
    }
}

fun normalizeHexColor(input: String?): String? {
    val clean = input?.trim()?.removePrefix("#") ?: return null
    if (clean.length != 6 && clean.length != 8) return null
    val isHex = clean.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
    if (!isHex) return null
    return "#${clean.uppercase()}"
}

