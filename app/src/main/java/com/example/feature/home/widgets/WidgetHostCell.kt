package com.example.feature.home.widgets

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.LauncherApp
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WidgetHostCell(
    appWidgetId: Int,
    widthDp: Dp,
    heightDp: Dp,
    onLongClick: () -> Unit,
    onRebindClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val widgetManager = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.widgetHostManager
    }

    val providerInfo = remember(appWidgetId, widgetManager) {
        if (appWidgetId > 0) widgetManager?.getAppWidgetInfo(appWidgetId) else null
    }

    DisposableEffect(appWidgetId, widgetManager) {
        if (appWidgetId > 0) {
            widgetManager?.registerLongPressCallback(appWidgetId, onLongClick)
        }
        onDispose {
            if (appWidgetId > 0) {
                widgetManager?.unregisterLongPressCallback(appWidgetId)
            }
        }
    }

    LaunchedEffect(appWidgetId, widthDp, heightDp) {
        if (appWidgetId > 0 && providerInfo != null) {
            widgetManager?.updateWidgetSize(
                appWidgetId = appWidgetId,
                widthDp = widthDp.value.toInt().coerceAtLeast(48),
                heightDp = heightDp.value.toInt().coerceAtLeast(48)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(2.dp)
            .clip(CutCornerShape(10.dp))
            .testTag("widget_host_cell_$appWidgetId"),
        contentAlignment = Alignment.Center
    ) {
        if (widgetManager != null && providerInfo != null && appWidgetId > 0) {
            val hostView = remember(appWidgetId, providerInfo) {
                widgetManager.createHostView(appWidgetId, providerInfo)
            }

            if (hostView != null) {
                AndroidView(
                    factory = {
                        hostView.setAppWidget(appWidgetId, providerInfo)
                        hostView
                    },
                    update = { view ->
                        view.setPadding(0, 0, 0, 0)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                UnavailableWidgetFallback(
                    message = "Unable to inflate widget",
                    onClick = onRebindClick,
                    onLongClick = onLongClick
                )
            }
        } else {
            UnavailableWidgetFallback(
                message = "Widget needs binding (tap to pick or hold to resize/remove)",
                onClick = onRebindClick,
                onLongClick = onLongClick
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UnavailableWidgetFallback(
    message: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(CutCornerShape(10.dp))
            .background(blackoutStyle.surfaceColor.copy(alpha = 0.85f))
            .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.6f), CutCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Widgets,
            contentDescription = "Widget Placeholder",
            tint = blackoutStyle.accentColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            color = blackoutStyle.textMutedColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}
