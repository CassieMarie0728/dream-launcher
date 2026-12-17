package com.example.core.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

class HexagonShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path().apply {
            val w = size.width
            val h = size.height
            moveTo(w * 0.5f, 0f)
            lineTo(w, h * 0.25f)
            lineTo(w, h * 0.75f)
            lineTo(w * 0.5f, h)
            lineTo(0f, h * 0.75f)
            lineTo(0f, h * 0.25f)
            close()
        }
        return Outline.Generic(path)
    }
}

fun getFolderShape(style: String, cornerRadiusDp: Float = 14f): Shape {
    return when (style.uppercase()) {
        "CUT_CORNER" -> CutCornerShape(cornerRadiusDp.dp)
        "SQUIRCLE" -> RoundedCornerShape(cornerRadiusDp.dp)
        "HEX" -> HexagonShape()
        "CIRCLE" -> CircleShape
        else -> CutCornerShape(cornerRadiusDp.dp)
    }
}
