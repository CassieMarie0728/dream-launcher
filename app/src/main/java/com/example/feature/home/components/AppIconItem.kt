package com.example.feature.home.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.core.theme.BadgePlacement
import com.example.core.theme.NotificationBadgeMode
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconItem(
    app: AppEntry,
    iconSizeDp: Float = 52f,
    labelSizeSp: Float = 11f,
    showLabel: Boolean = true,
    badgeText: String? = null,
    alertCount: Int = 0,
    badgeMode: NotificationBadgeMode = NotificationBadgeMode.COUNT,
    badgePlacement: BadgePlacement = BadgePlacement.TOP_END,
    globalBadgeColorHex: String = "#981518",
    showProfileBadge: Boolean = true,
    labelVibe: String = "DEFAULT",
    iconVibe: String = "DEFAULT",
    pageAccentColor: Color? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blackoutStyle = LocalBlackoutStyle.current
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }
    val styleSig = if (iconCache != null) {
        iconCache.styleSignature.collectAsState().value
    } else ""

    var bitmap by remember(app.componentKey, app.customIconUri, app.customPackIconSpec, app.customIconShape, styleSig) {
        mutableStateOf(iconCache?.getFromMemory(app))
    }

    LaunchedEffect(app.componentKey, app.customIconUri, app.customPackIconSpec, app.customIconShape, styleSig) {
        val loaded = iconCache?.getOrLoadIcon(app)
        if (loaded != null) {
            bitmap = loaded
        }
    }

    val displayLabel = app.customLabel ?: app.label
    val showDotBadge = alertCount > 0 && badgeMode == NotificationBadgeMode.DOT
    val effectiveBadge = when {
        badgeText != null -> badgeText
        alertCount > 0 && badgeMode == NotificationBadgeMode.COUNT -> if (alertCount > 99) "99+" else alertCount.toString()
        !app.webUrl.isNullOrBlank() -> "WEB"
        else -> null
    }

    val badgeAlignment = remember(badgePlacement) {
        when (badgePlacement) {
            BadgePlacement.TOP_END -> Alignment.TopEnd
            BadgePlacement.TOP_START -> Alignment.TopStart
            BadgePlacement.BOTTOM_END -> Alignment.BottomEnd
            BadgePlacement.BOTTOM_START -> Alignment.BottomStart
        }
    }
    val starAlignment = remember(badgePlacement) {
        if (badgePlacement == BadgePlacement.TOP_START) Alignment.TopEnd else Alignment.TopStart
    }
    val profileAlignment = remember(badgePlacement) {
        if (badgePlacement == BadgePlacement.BOTTOM_END) Alignment.BottomStart else Alignment.BottomEnd
    }
    val badgeColor = remember(app.customBadgeColorHex, globalBadgeColorHex, blackoutStyle.accentColor) {
        parseHexColor(app.customBadgeColorHex ?: globalBadgeColorHex, blackoutStyle.accentColor)
    }
    val badgeTextColor = remember(badgeColor) {
        val luminance = (0.299f * badgeColor.red + 0.587f * badgeColor.green + 0.114f * badgeColor.blue)
        if (luminance > 0.72f) Color.Black else GhostSkinWhite
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("app_item_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val iconFrameMod = when (iconVibe) {
            "TACTICAL_FRAME" -> Modifier
                .size(iconSizeDp.dp)
                .border(1.dp, (pageAccentColor ?: blackoutStyle.accentColor).copy(alpha = 0.65f), CutCornerShape(8.dp))
                .background((pageAccentColor ?: blackoutStyle.accentColor).copy(alpha = 0.08f), CutCornerShape(8.dp))
                .padding(3.dp)
            "ACCENT_GLOW" -> Modifier
                .size(iconSizeDp.dp)
                .border(1.25.dp, (pageAccentColor ?: blackoutStyle.accentColor).copy(alpha = 0.8f), CircleShape)
                .background((pageAccentColor ?: blackoutStyle.accentColor).copy(alpha = 0.14f), CircleShape)
                .padding(3.dp)
            "MUTED" -> Modifier.size(iconSizeDp.dp).alpha(0.76f)
            else -> Modifier.size(iconSizeDp.dp)
        }
        Box(
            modifier = iconFrameMod,
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = displayLabel,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(GhostSkinWhite.copy(alpha = 0.08f))
                )
            }

            if (app.isFavorite) {
                Box(
                    modifier = Modifier
                        .align(starAlignment)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(blackoutStyle.surfaceColor.copy(alpha = 0.9f))
                        .border(0.75.dp, Color(0xFFFFC107).copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Favorite",
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(9.dp)
                    )
                }
            }

            if (app.isLocked) {
                val lockAlignment = if (badgePlacement == BadgePlacement.BOTTOM_START) Alignment.BottomEnd else Alignment.BottomStart
                Box(
                    modifier = Modifier
                        .align(lockAlignment)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(blackoutStyle.surfaceColor.copy(alpha = 0.94f))
                        .border(0.75.dp, blackoutStyle.accentColor.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "PIN Locked",
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }

            if (showProfileBadge && app.userSerial != 0L) {
                Box(
                    modifier = Modifier
                        .align(profileAlignment)
                        .background(Color(0xFF0F172A), CutCornerShape(4.dp))
                        .border(0.75.dp, Color(0xFF38BDF8), CutCornerShape(4.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "WORK",
                        color = Color(0xFF38BDF8),
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            if (showDotBadge) {
                Box(
                    modifier = Modifier
                        .align(badgeAlignment)
                        .size(10.dp)
                        .background(badgeColor, CircleShape)
                        .border(1.dp, GhostSkinWhite, CircleShape)
                )
            } else if (effectiveBadge != null) {
                Box(
                    modifier = Modifier
                        .align(badgeAlignment)
                        .background(badgeColor, CutCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = effectiveBadge,
                        color = badgeTextColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        if (showLabel && labelVibe != "HIDDEN") {
            Spacer(modifier = Modifier.height(4.dp))
            val resolvedLabel = if (labelVibe == "CAPS") displayLabel.uppercase() else displayLabel
            val resolvedFont = if (labelVibe == "MONO") FontFamily.Monospace else blackoutStyle.labelFontFamily
            val resolvedColor = when (labelVibe) {
                "SUBTLE" -> blackoutStyle.labelColor.copy(alpha = 0.62f)
                "CAPS" -> (pageAccentColor ?: blackoutStyle.labelColor)
                else -> blackoutStyle.labelColor
            }
            Text(
                text = resolvedLabel,
                style = TextStyle(
                    color = resolvedColor,
                    fontSize = if (labelVibe == "CAPS") (labelSizeSp - 0.8f).coerceAtLeast(8f).sp else labelSizeSp.sp,
                    fontWeight = if (labelVibe == "CAPS") FontWeight.Black else FontWeight.Normal,
                    letterSpacing = if (labelVibe == "CAPS" || labelVibe == "MONO") 0.6.sp else 0.sp,
                    fontFamily = resolvedFont,
                    shadow = blackoutStyle.labelShadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            )
        }
    }
}
