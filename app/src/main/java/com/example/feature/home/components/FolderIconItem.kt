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
            when (folder.badgeStyle.uppercase()) {
                "DOT" -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(10.dp)
                            .background(accentColor, CircleShape)
                            .border(1.dp, GhostSkinWhite, CircleShape)
                    )
                }
                "COUNT" -> {
                    if (appsInside.isNotEmpty()) {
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
        var bitmap by remember(app.componentKey) {
            val appInstance = context.applicationContext as? LauncherApp
            mutableStateOf(appInstance?.container?.iconCache?.getFromMemory(app.componentKey))
        }

        LaunchedEffect(app.componentKey) {
            if (bitmap == null) {
                val appInstance = context.applicationContext as? LauncherApp
                val loaded = appInstance?.container?.iconCache?.getOrLoadIcon(app)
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
