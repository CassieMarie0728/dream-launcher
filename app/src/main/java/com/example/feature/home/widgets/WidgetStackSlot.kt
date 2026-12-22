package com.example.feature.home.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.widgets.WidgetStackHelper
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
fun WidgetStackSlot(
    itemId: String,
    primaryItemType: String,
    stackTypes: List<String>,
    stacksEnabled: Boolean,
    isRearrangeMode: Boolean,
    accentColor: Color? = null,
    modifier: Modifier = Modifier,
    renderCard: @Composable (cardType: String) -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val activeAccent = accentColor ?: blackoutStyle.accentColor
    val effectiveCards = remember(primaryItemType, stackTypes, stacksEnabled) {
        if (!stacksEnabled || stackTypes.size <= 1) listOf(primaryItemType) else stackTypes
    }

    if (effectiveCards.size <= 1) {
        Box(modifier = modifier.fillMaxSize()) {
            renderCard(effectiveCards.first())
        }
        return
    }

    val haptic = LocalHapticFeedback.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { effectiveCards.size })
    var lastHapticPage by remember(itemId, effectiveCards.size) { mutableIntStateOf(0) }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != lastHapticPage) {
            lastHapticPage = pagerState.currentPage
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("widget_stack_slot_$itemId")
    ) {
        VerticalPager(
            state = pagerState,
            userScrollEnabled = !isRearrangeMode,
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            Box(modifier = Modifier.fillMaxSize()) {
                renderCard(effectiveCards[pageIndex])
            }
        }

        // Compact active-card badge tucked in the top-end corner
        val currentType = effectiveCards.getOrElse(pagerState.currentPage) { primaryItemType }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 5.dp, end = 6.dp)
                .clip(CutCornerShape(4.dp))
                .background(blackoutStyle.bgColor.copy(alpha = 0.82f))
                .border(0.75.dp, activeAccent.copy(alpha = 0.65f), CutCornerShape(4.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(
                text = "${WidgetStackHelper.shortLabelFor(currentType)} ${pagerState.currentPage + 1}/${effectiveCards.size}",
                color = activeAccent,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.4.sp
            )
        }

        // Slim vertical tick rail on the right edge indicating stack depth & position
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            effectiveCards.indices.forEach { idx ->
                val isSelected = idx == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = if (isSelected) 12.dp else 5.dp)
                        .clip(CutCornerShape(1.5.dp))
                        .background(
                            if (isSelected) activeAccent
                            else GunmetalGray.copy(alpha = 0.6f)
                        )
                )
            }
        }
    }
}
