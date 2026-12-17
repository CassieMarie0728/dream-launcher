package com.example.feature.home.widgets

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockWidgetSlot(
    style: String = "DIGITAL_TACTICAL",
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

    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val secFormat = SimpleDateFormat(":ss", Locale.getDefault())
    val dateFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())

    val timeString = timeFormat.format(currentTime)
    val secString = secFormat.format(currentTime)
    val dateString = dateFormat.format(currentTime).uppercase()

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
        when (style) {
            "TYPEWRITER" -> {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$timeString $secString",
                        color = clockPrimary,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = monoOrTitleFont,
                        letterSpacing = 2.sp
                    )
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

            "CYBER_NIXIE" -> {
                Row(
                    modifier = Modifier.padding(12.dp),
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
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = monoOrTitleFont
                        )
                    }
                    Text(
                        text = ":",
                        color = clockAccent,
                        fontSize = 30.sp,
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
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = monoOrTitleFont
                        )
                    }
                }
            }

            else -> {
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
                                text = "BLACKOUT // 24FE",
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
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            Text(
                                text = "HOLD TO RESIZE",
                                color = clockMuted.copy(alpha = 0.6f),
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
