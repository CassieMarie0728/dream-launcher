package com.example.feature.home.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.HomePageEntity
import com.example.core.theme.PageIndicatorStyle
import com.example.core.theme.PageMood
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.parseHexColor

@Composable
fun PageIndicatorScrubBar(
    pages: List<HomePageEntity>,
    currentPageIndex: Int,
    pageMoods: Map<String, PageMood>,
    activeStyle: PageIndicatorStyle,
    activeAccent: Color,
    surfaceColor: Color,
    textPrimaryColor: Color,
    textMutedColor: Color,
    isLayoutLocked: Boolean,
    reducedMotion: Boolean,
    onJumpToPage: (Int) -> Unit,
    onScrubPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var showJumpStrip by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPreviewIndex by remember(currentPageIndex) { mutableIntStateOf(currentPageIndex) }

    val safeIndex = currentPageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    val activePage = pages.getOrNull(safeIndex)
    val activeLabel = activePage?.let { displayLabelForPage(it, safeIndex) }.orEmpty()

    if (pages.size <= 1 && !isLayoutLocked) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            pages.size <= 1 -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Layout Locked",
                        tint = activeAccent.copy(alpha = 0.78f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            activeStyle == PageIndicatorStyle.NAMED_PILL -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(10.dp))
                            .background(surfaceColor.copy(alpha = 0.72f))
                            .border(
                                width = 1.dp,
                                color = activeAccent.copy(alpha = if (showJumpStrip) 0.9f else 0.45f),
                                shape = CutCornerShape(10.dp)
                            )
                            .clickable {
                                showJumpStrip = !showJumpStrip
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            .testTag("page_indicator_named_pill")
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(activeAccent)
                        )
                        Text(
                            text = activeLabel.uppercase(),
                            color = textPrimaryColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${safeIndex + 1}/${pages.size}",
                            color = activeAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = if (showJumpStrip) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (showJumpStrip) "Collapse page jump bar" else "Expand page jump bar",
                            tint = textMutedColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (isLayoutLocked) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Layout Locked",
                            tint = activeAccent.copy(alpha = 0.78f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            activeStyle == PageIndicatorStyle.SCRUB_BAR -> {
                val previewPage = pages.getOrNull(scrubPreviewIndex.coerceIn(0, pages.lastIndex))
                val previewMoodAccent = previewPage
                    ?.let { pageMoods[it.pageId]?.accentHex }
                    ?.let { parseHexColor(it, activeAccent) }
                    ?: activeAccent

                AnimatedVisibility(
                    visible = isScrubbing,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .clip(CutCornerShape(6.dp))
                            .background(surfaceColor.copy(alpha = 0.94f))
                            .border(1.dp, previewMoodAccent, CutCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(previewMoodAccent)
                        )
                        Text(
                            text = previewPage?.let { displayLabelForPage(it, scrubPreviewIndex) }?.uppercase().orEmpty(),
                            color = textPrimaryColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "${scrubPreviewIndex + 1}/${pages.size}",
                            color = previewMoodAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("page_indicator_scrub_bar")
                            .pointerInput(pages.size) {
                                fun indexFromX(x: Float): Int {
                                    if (size.width <= 0) return 0
                                    val ratio = (x / size.width.toFloat()).coerceIn(0f, 0.9999f)
                                    return (ratio * pages.size).toInt().coerceIn(0, pages.lastIndex)
                                }
                                detectTapGestures { offset ->
                                    val target = indexFromX(offset.x)
                                    if (target != safeIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onJumpToPage(target)
                                }
                            }
                            .pointerInput(pages.size) {
                                fun indexFromX(x: Float): Int {
                                    if (size.width <= 0) return 0
                                    val ratio = (x / size.width.toFloat()).coerceIn(0f, 0.9999f)
                                    return (ratio * pages.size).toInt().coerceIn(0, pages.lastIndex)
                                }
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        isScrubbing = true
                                        val idx = indexFromX(offset.x)
                                        scrubPreviewIndex = idx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onScrubPage(idx)
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        val idx = indexFromX(change.position.x)
                                        if (idx != scrubPreviewIndex) {
                                            scrubPreviewIndex = idx
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onScrubPage(idx)
                                        }
                                    },
                                    onDragEnd = { isScrubbing = false },
                                    onDragCancel = { isScrubbing = false }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val gapPx = with(density) { 4.dp.toPx() }
                        val barHeight by animateDpAsState(
                            targetValue = if (isScrubbing) 8.dp else 5.dp,
                            animationSpec = spring(stiffness = 600f),
                            label = "scrubBarHeight"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(with(density) { gapPx.toDp() }),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            pages.forEachIndexed { idx, page ->
                                val moodAccent = pageMoods[page.pageId]?.accentHex
                                    ?.let { parseHexColor(it, activeAccent) }
                                val isActive = idx == (if (isScrubbing) scrubPreviewIndex else safeIndex)
                                val segmentColor = when {
                                    isActive -> moodAccent ?: activeAccent
                                    moodAccent != null -> moodAccent.copy(alpha = 0.36f)
                                    else -> GunmetalGray.copy(alpha = 0.52f)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(barHeight)
                                        .clip(CutCornerShape(2.dp))
                                        .background(segmentColor)
                                )
                            }
                        }
                    }

                    Text(
                        text = activeLabel.uppercase(),
                        color = activeAccent.copy(alpha = 0.92f),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { showJumpStrip = !showJumpStrip }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    if (isLayoutLocked) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Layout Locked",
                            tint = activeAccent.copy(alpha = 0.78f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            else -> {
                // DOTS mode (still interactive — tap dots to jump or tap row to toggle jump strip)
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            showJumpStrip = !showJumpStrip
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .testTag("page_indicator_dots")
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeLabel.isNotBlank()) {
                        Text(
                            text = activeLabel.uppercase(),
                            color = if (activePage?.let { pageMoods[it.pageId]?.accentHex } != null) activeAccent
                            else textMutedColor.copy(alpha = 0.85f),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                    pages.forEachIndexed { index, page ->
                        val isSelected = safeIndex == index
                        val dotMoodAccent = pageMoods[page.pageId]?.accentHex
                            ?.let { parseHexColor(it, activeAccent) }
                        val targetWidth = if (isSelected) 16.dp else 6.dp
                        val widthDp = if (reducedMotion) targetWidth else animateDpAsState(
                            targetValue = targetWidth,
                            animationSpec = spring(stiffness = 500f),
                            label = "dotWidth"
                        ).value
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = widthDp, height = 4.dp)
                                .clip(CutCornerShape(2.dp))
                                .background(
                                    if (isSelected) activeAccent
                                    else dotMoodAccent?.copy(alpha = 0.55f) ?: GunmetalGray.copy(alpha = 0.6f)
                                )
                        )
                    }
                    if (isLayoutLocked) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Layout Locked",
                            tint = activeAccent.copy(alpha = 0.78f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        // Expandable quick-jump strip available from any indicator mode
        AnimatedVisibility(
            visible = showJumpStrip && pages.size > 1,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pages.forEachIndexed { index, page ->
                    val isSelected = index == safeIndex
                    val chipMood = pageMoods[page.pageId]
                    val chipAccent = chipMood?.accentHex?.let { parseHexColor(it, activeAccent) } ?: activeAccent
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(8.dp))
                            .background(
                                if (isSelected) chipAccent.copy(alpha = 0.25f)
                                else surfaceColor.copy(alpha = 0.85f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) chipAccent else GunmetalGray.copy(alpha = 0.45f),
                                shape = CutCornerShape(8.dp)
                            )
                            .clickable {
                                showJumpStrip = false
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onJumpToPage(index)
                            }
                            .testTag("page_jump_chip_$index")
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(chipAccent.copy(alpha = if (isSelected) 1f else 0.55f))
                        )
                        Text(
                            text = displayLabelForPage(page, index).uppercase(),
                            color = if (isSelected) textPrimaryColor else textMutedColor,
                            fontSize = 9.5.sp,
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                            maxLines = 1
                        )
                        if (chipMood?.enableWidgetStacks == true) {
                            Text(
                                text = "STK",
                                color = chipAccent,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun displayLabelForPage(page: HomePageEntity, index: Int): String =
    page.label?.takeIf { it.isNotBlank() } ?: "Page ${index + 1}"
