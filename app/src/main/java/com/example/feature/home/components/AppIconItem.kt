package com.example.feature.home.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.GhostSkinWhite

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconItem(
    app: AppEntry,
    iconSizeDp: Float = 52f,
    labelSizeSp: Float = 11f,
    showLabel: Boolean = true,
    badgeText: String? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(app.componentKey, app.customIconUri) {
        val appInstance = context.applicationContext as? LauncherApp
        mutableStateOf(appInstance?.container?.iconCache?.getFromMemory(app))
    }

    LaunchedEffect(app.componentKey, app.customIconUri) {
        val appInstance = context.applicationContext as? LauncherApp
        val loaded = appInstance?.container?.iconCache?.getOrLoadIcon(app)
        if (loaded != null) {
            bitmap = loaded
        }
    }

    val displayLabel = app.customLabel ?: app.label
    val effectiveBadge = badgeText ?: if (!app.webUrl.isNullOrBlank()) "WEB" else null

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
        Box(
            modifier = Modifier.size(iconSizeDp.dp),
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

            if (effectiveBadge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(BloodOathRed, CutCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = effectiveBadge,
                        color = GhostSkinWhite,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = displayLabel,
                color = GhostSkinWhite,
                fontSize = labelSizeSp.sp,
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
