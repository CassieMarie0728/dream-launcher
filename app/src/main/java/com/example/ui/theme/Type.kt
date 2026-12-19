package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.theme.FontPreset

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal)
)

val OswaldFontFamily = FontFamily(
    Font(R.font.oswald, FontWeight.Normal)
)

val RajdhaniFontFamily = FontFamily(
    Font(R.font.rajdhani, FontWeight.Normal)
)

fun fontFamilyForPreset(preset: FontPreset): FontFamily {
    return when (preset) {
        FontPreset.SYSTEM -> FontFamily.Default
        FontPreset.SPACE_GROTESK -> SpaceGroteskFontFamily
        FontPreset.JETBRAINS_MONO -> JetBrainsMonoFontFamily
        FontPreset.OSWALD -> OswaldFontFamily
        FontPreset.RAJDHANI -> RajdhaniFontFamily
    }
}

fun buildBlackoutTypography(
    titlePreset: FontPreset,
    labelPreset: FontPreset = titlePreset,
    customTitleFamily: FontFamily? = null,
    customLabelFamily: FontFamily? = null
): Typography {
    val titleFamily = customTitleFamily ?: fontFamilyForPreset(titlePreset)
    val labelFamily = customLabelFamily ?: fontFamilyForPreset(labelPreset)
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = titleFamily),
        displayMedium = base.displayMedium.copy(fontFamily = titleFamily),
        displaySmall = base.displaySmall.copy(fontFamily = titleFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = titleFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = titleFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = titleFamily),
        titleLarge = base.titleLarge.copy(fontFamily = titleFamily),
        titleMedium = base.titleMedium.copy(fontFamily = titleFamily),
        titleSmall = base.titleSmall.copy(fontFamily = titleFamily),
        bodyLarge = TextStyle(
            fontFamily = labelFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.5.sp
        ),
        bodyMedium = base.bodyMedium.copy(fontFamily = labelFamily),
        bodySmall = base.bodySmall.copy(fontFamily = labelFamily),
        labelLarge = base.labelLarge.copy(fontFamily = labelFamily),
        labelMedium = base.labelMedium.copy(fontFamily = labelFamily),
        labelSmall = base.labelSmall.copy(fontFamily = labelFamily)
    )
}

val Typography = buildBlackoutTypography(FontPreset.SYSTEM)
