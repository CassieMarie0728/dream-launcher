package com.example.feature.home.components

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.theme.BadgePlacement
import com.example.core.theme.NotificationBadgeMode
import com.example.core.theme.getFolderShape
import com.example.feature.folders.FolderCoverCatalog
import com.example.feature.folders.FolderCoverMode
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderIconItem(
    folder: FolderEntity,
    appsInside: List<AppEntry>,
    subFoldersCount: Int = 0,
    iconSizeDp: Float = 52f,
    labelSizeSp: Float = 11f,
    showLabel: Boolean = true,
    alertCount: Int = 0,
    badgeMode: NotificationBadgeMode = NotificationBadgeMode.COUNT,
    badgePlacement: BadgePlacement = BadgePlacement.TOP_END,
    globalBadgeColorHex: String = "#981518",
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blackoutStyle = LocalBlackoutStyle.current
    val shape = remember(folder.shapeStyle, folder.cornerRadiusDp) {
        getFolderShape(folder.shapeStyle, folder.cornerRadiusDp)
    }
    val bgColor = remember(folder.backgroundColorHex, folder.bgOpacity, blackoutStyle.surfaceColor) {
        parseHexColor(folder.backgroundColorHex, blackoutStyle.surfaceColor).copy(alpha = folder.bgOpacity)
    }
    val accentColor = remember(folder.accentColorHex, blackoutStyle.accentColor) {
        parseHexColor(folder.accentColorHex, blackoutStyle.accentColor)
    }
    val coverMode = remember(folder.coverMode) { FolderCoverMode.fromId(folder.coverMode) }

    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }

    var customCoverBitmap by remember(folder.coverIconUri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(folder.coverIconUri, coverMode) {
        customCoverBitmap = if (coverMode == FolderCoverMode.CUSTOM_IMAGE && !folder.coverIconUri.isNullOrBlank()) {
            iconCache?.loadFolderCoverBitmap(folder.coverIconUri)
        } else {
            null
        }
    }

    var packCoverBitmap by remember(folder.coverPackIconName) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(folder.coverPackIconName, coverMode) {
        packCoverBitmap = if (coverMode == FolderCoverMode.ICON_PACK && !folder.coverPackIconName.isNullOrBlank()) {
            iconCache?.loadPackIconBitmap(folder.coverPackIconName)
        } else {
            null
        }
    }

    val surfaceModifier = if (folder.blurEnabled) {
        Modifier
            .fillMaxSize()
            .clip(shape)
            .background(bgColor)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.22f)
                    )
                )
            )
            .border(1.5.dp, accentColor.copy(alpha = 0.85f), shape)
    } else {
        Modifier
            .fillMaxSize()
            .clip(shape)
            .background(bgColor)
            .border(1.5.dp, accentColor.copy(alpha = 0.8f), shape)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("folder_item_${folder.folderId}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(iconSizeDp.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = surfaceModifier,
                contentAlignment = Alignment.Center
            ) {
                when (coverMode) {
                    FolderCoverMode.CUSTOM_IMAGE -> {
                        if (customCoverBitmap != null) {
                            Image(
                                bitmap = customCoverBitmap!!.asImageBitmap(),
                                contentDescription = folder.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            FallbackSymbolCover(folder.coverSymbol, accentColor, iconSizeDp)
                        }
                    }

                    FolderCoverMode.ICON_PACK -> {
                        if (packCoverBitmap != null) {
                            Image(
                                bitmap = packCoverBitmap!!.asImageBitmap(),
                                contentDescription = folder.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding((iconSizeDp * 0.16f).dp)
                            )
                        } else {
                            FallbackSymbolCover(folder.coverSymbol, accentColor, iconSizeDp)
                        }
                    }

                    FolderCoverMode.SYMBOL -> {
                        FallbackSymbolCover(folder.coverSymbol, accentColor, iconSizeDp)
                    }

                    FolderCoverMode.SINGLE_APP -> {
                        val firstApp = appsInside.firstOrNull()
                        if (firstApp != null) {
                            AppPreviewBitmap(
                                app = firstApp,
                                size = (iconSizeDp * 0.72f).dp,
                                clipCircle = false
                            )
                        } else {
                            FallbackSymbolCover(folder.coverSymbol, accentColor, iconSizeDp)
                        }
                        // Tiny corner folder pip so it reads clearly as a folder
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(bgColor.copy(alpha = 0.95f))
                                .border(1.dp, accentColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(8.dp)
                            )
                        }
                    }

                    FolderCoverMode.STACKED -> {
                        val stacked = appsInside.take(3)
                        if (stacked.isEmpty()) {
                            FallbackSymbolCover(folder.coverSymbol, accentColor, iconSizeDp)
                        } else {
                            val cardSize = (iconSizeDp * 0.56f).dp
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (stacked.size >= 3) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = (-6).dp, y = 2.dp)
                                            .rotate(-10f)
                                            .size(cardSize)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.45f))
                                            .border(0.75.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AppPreviewBitmap(stacked[2], size = cardSize - 4.dp, clipCircle = false)
                                    }
                                }
                                if (stacked.size >= 2) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 6.dp, y = 1.dp)
                                            .rotate(10f)
                                            .size(cardSize)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.55f))
                                            .border(0.75.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AppPreviewBitmap(stacked[1], size = cardSize - 4.dp, clipCircle = false)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(cardSize)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bgColor.copy(alpha = 0.9f))
                                        .border(1.dp, accentColor, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AppPreviewBitmap(stacked[0], size = cardSize - 4.dp, clipCircle = false)
                                }
                            }
                        }
                    }

                    FolderCoverMode.GRID_2X2 -> {
                        val miniSize = (iconSizeDp * 0.27f).coerceAtLeast(11f).dp
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val previewApps = appsInside.take(4)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                MiniAppPreview(previewApps.getOrNull(0), miniSize)
                                MiniAppPreview(previewApps.getOrNull(1), miniSize)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                MiniAppPreview(previewApps.getOrNull(2), miniSize)
                                MiniAppPreview(previewApps.getOrNull(3), miniSize)
                            }
                        }
                    }
                }
            }

            // Sub-folder pip at BottomStart if nested sub-folders live inside
            if (subFoldersCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(blackoutStyle.surfaceColor.copy(alpha = 0.92f), RoundedCornerShape(4.dp))
                        .border(0.75.dp, accentColor.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "+$subFoldersCount",
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            if (folder.isLocked) {
                val lockAlign = if (badgePlacement == BadgePlacement.TOP_START) Alignment.TopEnd else Alignment.TopStart
                Box(
                    modifier = Modifier
                        .align(lockAlign)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(blackoutStyle.surfaceColor.copy(alpha = 0.95f))
                        .border(0.75.dp, blackoutStyle.accentColor.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "PIN Locked Folder",
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }

            // Badge
            if (badgeMode != NotificationBadgeMode.OFF && !folder.badgeStyle.equals("NONE", ignoreCase = true)) {
                val badgeAlign = when (badgePlacement) {
                    BadgePlacement.TOP_END -> Alignment.TopEnd
                    BadgePlacement.TOP_START -> Alignment.TopStart
                    BadgePlacement.BOTTOM_END -> Alignment.BottomEnd
                    BadgePlacement.BOTTOM_START -> Alignment.BottomStart
                }
                val alertBadgeColor = parseHexColor(globalBadgeColorHex, blackoutStyle.accentColor)
                val showAlertDot = alertCount > 0 &&
                    (badgeMode == NotificationBadgeMode.DOT || folder.badgeStyle.equals("DOT", ignoreCase = true))
                val showAlertCount = alertCount > 0 &&
                    badgeMode == NotificationBadgeMode.COUNT &&
                    folder.badgeStyle.equals("COUNT", ignoreCase = true)

                when {
                    showAlertDot -> {
                        Box(
                            modifier = Modifier
                                .align(badgeAlign)
                                .size(11.dp)
                                .background(alertBadgeColor, CircleShape)
                                .border(1.dp, GhostSkinWhite, CircleShape)
                        )
                    }
                    showAlertCount -> {
                        Box(
                            modifier = Modifier
                                .align(badgeAlign)
                                .background(alertBadgeColor, CircleShape)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (alertCount > 99) "99+" else alertCount.toString(),
                                color = GhostSkinWhite,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                    folder.badgeStyle.equals("DOT", ignoreCase = true) -> {
                        Box(
                            modifier = Modifier
                                .align(badgeAlign)
                                .size(9.dp)
                                .background(accentColor, CircleShape)
                                .border(1.dp, GhostSkinWhite.copy(alpha = 0.7f), CircleShape)
                        )
                    }
                    folder.badgeStyle.equals("COUNT", ignoreCase = true) && appsInside.isNotEmpty() -> {
                        Box(
                            modifier = Modifier
                                .align(badgeAlign)
                                .background(accentColor, CircleShape)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = appsInside.size.toString(),
                                color = GhostSkinWhite,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = folder.name,
                style = TextStyle(
                    color = blackoutStyle.labelColor,
                    fontSize = labelSizeSp.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = blackoutStyle.labelFontFamily,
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

@Composable
private fun FallbackSymbolCover(
    symbolId: String?,
    accentColor: Color,
    iconSizeDp: Float
) {
    val option = remember(symbolId) { FolderCoverCatalog.symbolFor(symbolId) }
    Icon(
        imageVector = option.icon,
        contentDescription = option.label,
        tint = accentColor,
        modifier = Modifier.size((iconSizeDp * 0.52f).dp)
    )
}

@Composable
private fun MiniAppPreview(app: AppEntry?, size: Dp) {
    if (app == null) {
        Box(
            modifier = Modifier
                .size(size - 2.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
    } else {
        AppPreviewBitmap(app = app, size = size, clipCircle = true)
    }
}

@Composable
private fun AppPreviewBitmap(
    app: AppEntry,
    size: Dp,
    clipCircle: Boolean
) {
    val context = LocalContext.current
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
        if (loaded != null) bitmap = loaded
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .then(if (clipCircle) Modifier.clip(CircleShape) else Modifier.clip(RoundedCornerShape(6.dp)))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.15f))
        )
    }
}
