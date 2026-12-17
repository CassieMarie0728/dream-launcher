package com.example.feature.home.widgets

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.ClockStyle
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockWidgetSlot(
    style: String = ClockStyle.DIGITAL_TACTICAL.id,
    use12Hour: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val clockSurface = blackoutStyle.surfaceColor
    val clockAccent = blackoutStyle.accentColor
    val clockPrimary = blackoutStyle.textPrimaryColor
    val clockMuted = blackoutStyle.textMutedColor
    val clockTitleFont = blackoutStyle.titleFontFamily
    val monoOrTitleFont = if (clockTitleFont == FontFamily.Default) FontFamily.Monospace else clockTitleFont

    var currentTime by remember { mutableStateOf(Date()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Date()
            delay(1000L)
        }
    }

    val timePattern = if (use12Hour) "hh:mm" else "HH:mm"
    val timeFormat = remember(timePattern) { SimpleDateFormat(timePattern, Locale.getDefault()) }
    val secFormat = remember { SimpleDateFormat(":ss", Locale.getDefault()) }
    val amPmFormat = remember { SimpleDateFormat("a", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }

    val timeString = timeFormat.format(currentTime)
    val secString = secFormat.format(currentTime)
    val amPmString = if (use12Hour) amPmFormat.format(currentTime).uppercase() else ""
    val dateString = dateFormat.format(currentTime).uppercase()
    val resolvedStyle = remember(style) { ClockStyle.fromId(style) }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val colonAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "colon"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(CutCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        clockSurface.copy(alpha = 0.92f),
                        blackoutStyle.bgColor.copy(alpha = 0.95f)
                    )
                )
            )
            .border(1.dp, GunmetalGray.copy(alpha = 0.6f), CutCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("clock_widget_slot"),
        contentAlignment = Alignment.Center
    ) {
        when (resolvedStyle) {
            ClockStyle.TYPEWRITER -> {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$timeString $secString",
                            color = clockPrimary,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = monoOrTitleFont,
                            letterSpacing = 2.sp
                        )
                        if (use12Hour) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = amPmString,
                                color = clockAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = monoOrTitleFont,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "• $dateString •",
                        color = clockAccent,
                        fontSize = 11.sp,
                        fontFamily = blackoutStyle.labelFontFamily,
                        letterSpacing = 1.sp
                    )
                }
            }

            ClockStyle.CYBER_NIXIE -> {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val parts = timeString.split(":")
                        Box(
                            modifier = Modifier
                                .background(blackoutStyle.bgColor, RoundedCornerShape(4.dp))
                                .border(1.dp, clockAccent.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = parts.getOrNull(0) ?: "00",
                                color = clockPrimary,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = monoOrTitleFont
                            )
                        }
                        Text(
                            text = ":",
                            color = clockAccent,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .alpha(colonAlpha)
                        )
                        Box(
                            modifier = Modifier
                                .background(blackoutStyle.bgColor, RoundedCornerShape(4.dp))
                                .border(1.dp, clockAccent.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = parts.getOrNull(1) ?: "00",
                                color = clockPrimary,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = monoOrTitleFont
                            )
                        }
                        if (use12Hour) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = amPmString,
                                color = clockAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = monoOrTitleFont
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = dateString,
                        color = clockMuted,
                        fontSize = 9.sp,
                        fontFamily = blackoutStyle.labelFontFamily,
                        letterSpacing = 1.sp
                    )
                }
            }

            ClockStyle.MINIMAL_ZEN -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeString,
                            color = clockPrimary,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Light,
                            fontFamily = clockTitleFont,
                            letterSpacing = 2.sp
                        )
                        if (use12Hour) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = amPmString,
                                color = clockAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 7.dp)
                            )
                        }
                    }
                    Text(
                        text = dateString,
                        color = clockMuted.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontFamily = blackoutStyle.labelFontFamily,
                        letterSpacing = 1.6.sp
                    )
                }
            }

            ClockStyle.ANALOG_RADAR -> {
                val cal = remember(currentTime) {
                    Calendar.getInstance().apply { time = currentTime }
                }
                val sec = cal.get(Calendar.SECOND)
                val min = cal.get(Calendar.MINUTE)
                val hr = cal.get(Calendar.HOUR)

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                            .aspectRatio(1f)
                    ) {
                        val radius = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        drawCircle(
                            color = blackoutStyle.bgColor,
                            radius = radius,
                            center = center
                        )
                        drawCircle(
                            color = clockAccent.copy(alpha = 0.35f),
                            radius = radius * 0.65f,
                            center = center,
                            style = Stroke(width = 1.5f)
                        )
                        drawCircle(
                            color = GunmetalGray.copy(alpha = 0.7f),
                            radius = radius - 2f,
                            center = center,
                            style = Stroke(width = 2.5f)
                        )

                        for (tick in 0 until 12) {
                            val angleRad = (tick * 30.0 - 90.0) * PI / 180.0
                            val inner = if (tick % 3 == 0) radius * 0.76f else radius * 0.86f
                            val outer = radius * 0.94f
                            drawLine(
                                color = if (tick % 3 == 0) clockAccent else clockMuted.copy(alpha = 0.7f),
                                start = Offset(
                                    center.x + (cos(angleRad) * inner).toFloat(),
                                    center.y + (sin(angleRad) * inner).toFloat()
                                ),
                                end = Offset(
                                    center.x + (cos(angleRad) * outer).toFloat(),
                                    center.y + (sin(angleRad) * outer).toFloat()
                                ),
                                strokeWidth = if (tick % 3 == 0) 3f else 1.5f,
                                cap = StrokeCap.Round
                            )
                        }

                        val hourAngle = ((hr + min / 60.0) * 30.0 - 90.0) * PI / 180.0
                        val minAngle = ((min + sec / 60.0) * 6.0 - 90.0) * PI / 180.0
                        val secAngle = (sec * 6.0 - 90.0) * PI / 180.0

                        drawLine(
                            color = clockPrimary,
                            start = center,
                            end = Offset(
                                center.x + (cos(hourAngle) * radius * 0.48f).toFloat(),
                                center.y + (sin(hourAngle) * radius * 0.48f).toFloat()
                            ),
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = clockPrimary.copy(alpha = 0.9f),
                            start = center,
                            end = Offset(
                                center.x + (cos(minAngle) * radius * 0.72f).toFloat(),
                                center.y + (sin(minAngle) * radius * 0.72f).toFloat()
                            ),
                            strokeWidth = 3.2f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = clockAccent,
                            start = center,
                            end = Offset(
                                center.x + (cos(secAngle) * radius * 0.82f).toFloat(),
                                center.y + (sin(secAngle) * radius * 0.82f).toFloat()
                            ),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = clockAccent, radius = 4f, center = center)
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "RADAR // CHRONO",
                            color = clockAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = monoOrTitleFont,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (use12Hour) "$timeString $amPmString" else timeString,
                            color = clockPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = clockTitleFont
                        )
                        Text(
                            text = dateString,
                            color = clockMuted,
                            fontSize = 10.sp,
                            fontFamily = blackoutStyle.labelFontFamily
                        )
                    }
                }
            }

            ClockStyle.BINARY_MATRIX -> {
                val cal = remember(currentTime) {
                    Calendar.getInstance().apply { time = currentTime }
                }
                val h = if (use12Hour) {
                    val raw = cal.get(Calendar.HOUR)
                    if (raw == 0) 12 else raw
                } else {
                    cal.get(Calendar.HOUR_OF_DAY)
                }
                val m = cal.get(Calendar.MINUTE)
                val s = cal.get(Calendar.SECOND)
                val digits = listOf(h / 10, h % 10, m / 10, m % 10, s / 10, s % 10)

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        digits.forEachIndexed { colIdx, digit ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(end = if (colIdx == 1 || colIdx == 3) 4.dp else 0.dp)
                            ) {
                                for (bit in 3 downTo 0) {
                                    val lit = ((digit shr bit) and 1) == 1
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (lit) clockAccent else clockMuted.copy(alpha = 0.16f)
                                            )
                                            .border(
                                                0.75.dp,
                                                if (lit) clockPrimary.copy(alpha = 0.7f) else GunmetalGray.copy(alpha = 0.35f),
                                                CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "BCD MATRIX",
                            color = clockAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (use12Hour) "$timeString$secString $amPmString" else "$timeString$secString",
                            color = clockPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = monoOrTitleFont
                        )
                        Text(
                            text = dateString,
                            color = clockMuted,
                            fontSize = 9.sp,
                            fontFamily = blackoutStyle.labelFontFamily
                        )
                    }
                }
            }

            ClockStyle.DIGITAL_TACTICAL -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.Center) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = timeString,
                                color = clockPrimary,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = clockTitleFont,
                                letterSpacing = (-1).sp
                            )
                            Text(
                                text = secString,
                                color = clockAccent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = clockTitleFont,
                                modifier = Modifier
                                    .padding(bottom = 4.dp, start = 2.dp)
                                    .alpha(colonAlpha)
                            )
                            if (use12Hour) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = amPmString,
                                    color = clockMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }
                        Text(
                            text = dateString,
                            color = clockMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = blackoutStyle.labelFontFamily,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .background(clockAccent.copy(alpha = 0.2f), CutCornerShape(4.dp))
                                .border(1.dp, clockAccent.copy(alpha = 0.8f), CutCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "BLACKOUT // HUD",
                                color = clockAccent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = clockTitleFont,
                                letterSpacing = 1.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Configure Widget",
                                tint = clockMuted,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(12.dp)
                            )
                            Text(
                                text = "TAP STYLE • HOLD RESIZE",
                                color = clockMuted.copy(alpha = 0.65f),
                                fontSize = 9.sp,
                                fontFamily = blackoutStyle.labelFontFamily
                            )
                        }
                    }
                }
            }
        }
    }
}
