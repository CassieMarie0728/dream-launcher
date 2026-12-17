package com.example.feature.home.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.theme.NotificationBadgeMode
import com.example.core.theme.getFolderShape
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderIconItem(
    folder: FolderEntity,
    appsInside: List<AppEntry>,
    iconSizeDp: Float = 52f,
    labelSizeSp: Float = 11f,
    showLabel: Boolean = true,
    alertCount: Int = 0,
    badgeMode: NotificationBadgeMode = NotificationBadgeMode.COUNT,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = remember(folder.shapeStyle) { getFolderShape(folder.shapeStyle) }
    val bgColor = remember(folder.backgroundColorHex, folder.bgOpacity) {
        parseHexColor(folder.backgroundColorHex, DarkTitaniumSurface).copy(alpha = folder.bgOpacity)
    }
    val accentColor = remember(folder.accentColorHex) {
        parseHexColor(folder.accentColorHex, BloodOathRed)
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
            // Folder icon container
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(bgColor)
                    .border(1.5.dp, accentColor.copy(alpha = 0.8f), shape)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                // Mini 2x2 grid of preview apps
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val previewApps = appsInside.take(4)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MiniAppPreview(previewApps.getOrNull(0))
                        MiniAppPreview(previewApps.getOrNull(1))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MiniAppPreview(previewApps.getOrNull(2))
                        MiniAppPreview(previewApps.getOrNull(3))
                    }
                }
            }

            // Badge
            if (badgeMode != NotificationBadgeMode.OFF && !folder.badgeStyle.equals("NONE", ignoreCase = true)) {
                val showAlertDot = alertCount > 0 &&
                    (badgeMode == NotificationBadgeMode.DOT || folder.badgeStyle.equals("DOT", ignoreCase = true))
                val showAlertCount = alertCount > 0 &&
                    badgeMode == NotificationBadgeMode.COUNT &&
                    folder.badgeStyle.equals("COUNT", ignoreCase = true)

                when {
                    showAlertDot -> {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(11.dp)
                                .background(BloodOathRed, CircleShape)
                                .border(1.dp, GhostSkinWhite, CircleShape)
                        )
                    }
                    showAlertCount -> {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .background(BloodOathRed, CircleShape)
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
                                .align(Alignment.TopEnd)
                                .size(9.dp)
                                .background(accentColor, CircleShape)
                                .border(1.dp, GhostSkinWhite.copy(alpha = 0.7f), CircleShape)
                        )
                    }
                    folder.badgeStyle.equals("COUNT", ignoreCase = true) && appsInside.isNotEmpty() -> {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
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
                color = GhostSkinWhite,
                fontSize = labelSizeSp.sp,
                fontWeight = FontWeight.SemiBold,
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
private fun MiniAppPreview(app: AppEntry?) {
    val context = LocalContext.current
    if (app == null) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
    } else {
        val iconCache = remember(context) {
            (context.applicationContext as? LauncherApp)?.container?.iconCache
        }
        val styleSig = if (iconCache != null) {
            iconCache.styleSignature.collectAsState().value
        } else ""

        var bitmap by remember(app.componentKey, app.customIconUri, styleSig) {
            mutableStateOf(iconCache?.getFromMemory(app))
        }

        LaunchedEffect(app.componentKey, app.customIconUri, styleSig) {
            if (bitmap == null) {
                val loaded = iconCache?.getOrLoadIcon(app)
                if (loaded != null) bitmap = loaded
            }
        }

        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f))
            )
        }
    }
}
