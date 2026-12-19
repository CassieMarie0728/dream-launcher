package com.example.feature.edge

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.ShelfItemEntity
import com.example.ui.FocusTimerState
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class EdgePanelState {
    NONE,
    LEFT_QUICKDRAWER,
    RIGHT_QUICKPAGE
}

fun orderedEdgeLetters(apps: List<AppEntry>): List<Char> {
    return apps
        .map { app ->
            val ch = (app.customLabel ?: app.label).trim().firstOrNull()?.uppercaseChar()
            if (ch != null && ch in 'A'..'Z') ch else '#'
        }
        .distinct()
        .sortedWith(compareBy { if (it == '#') 'Z' + 1 else it })
}

fun buildEdgeLetterIndexMap(apps: List<AppEntry>): Map<Char, Int> {
    val map = linkedMapOf<Char, Int>()
    apps.forEachIndexed { idx, app ->
        val ch = (app.customLabel ?: app.label).trim().firstOrNull()?.uppercaseChar()
        val key = if (ch != null && ch in 'A'..'Z') ch else '#'
        if (!map.containsKey(key)) map[key] = idx
    }
    return map
}

@Composable
fun EdgePanelsOverlay(
    enabled: Boolean,
    showHandles: Boolean,
    allApps: List<AppEntry>,
    unsortedCount: Int,
    shelfItems: List<ShelfItemEntity>,
    focusTimer: FocusTimerState,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBlitzSort: () -> Unit,
    onOpenShelf: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddQuickNote: (String) -> Unit,
    onSelectFocusDuration: (Int) -> Unit,
    onToggleFocusTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var openPanel by remember { mutableStateOf(EdgePanelState.NONE) }
    val blackoutStyle = LocalBlackoutStyle.current

    LaunchedEffect(enabled) {
        if (!enabled) openPanel = EdgePanelState.NONE
    }

    BackHandler(enabled = openPanel != EdgePanelState.NONE) {
        openPanel = EdgePanelState.NONE
    }

    if (!enabled) return

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle Left & Right Edge Handles when no modal is open
        if (showHandles && openPanel == EdgePanelState.NONE) {
            var leftDrag by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(24.dp)
                    .height(140.dp)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { leftDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                leftDrag += dragAmount
                                if (leftDrag > 32f) {
                                    openPanel = EdgePanelState.LEFT_QUICKDRAWER
                                }
                            }
                        )
                    }
                    .clickable { openPanel = EdgePanelState.LEFT_QUICKDRAWER }
                    .testTag("edge_left_handle"),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .width(4.dp)
                        .height(64.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(blackoutStyle.accentColor.copy(alpha = 0.65f))
                )
            }

            var rightDrag by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(24.dp)
                    .height(140.dp)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { rightDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                rightDrag += dragAmount
                                if (rightDrag < -32f) {
                                    openPanel = EdgePanelState.RIGHT_QUICKPAGE
                                }
                            }
                        )
                    }
                    .clickable { openPanel = EdgePanelState.RIGHT_QUICKPAGE }
                    .testTag("edge_right_handle"),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .width(4.dp)
                        .height(64.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(blackoutStyle.accentColor.copy(alpha = 0.65f))
                )
            }
        }

        // Scrim when a panel is open
        AnimatedVisibility(
            visible = openPanel != EdgePanelState.NONE,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.58f))
                    .clickable { openPanel = EdgePanelState.NONE }
            )
        }

        // Left Edge Quickdrawer (A–Z one-thumb rail)
        AnimatedVisibility(
            visible = openPanel == EdgePanelState.LEFT_QUICKDRAWER,
            enter = slideInHorizontally(initialOffsetX = { -it }),
            exit = slideOutHorizontally(targetOffsetX = { -it }),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            LeftQuickdrawerPanel(
                allApps = allApps,
                onLaunchApp = { app ->
                    openPanel = EdgePanelState.NONE
                    onLaunchApp(app)
                },
                onOpenSearch = {
                    openPanel = EdgePanelState.NONE
                    onOpenSearch()
                },
                onClose = { openPanel = EdgePanelState.NONE }
            )
        }

        // Right Edge Quickpage (Stash & Mini-Tools)
        AnimatedVisibility(
            visible = openPanel == EdgePanelState.RIGHT_QUICKPAGE,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            RightQuickpagePanel(
                allApps = allApps,
                unsortedCount = unsortedCount,
                shelfItems = shelfItems,
                focusTimer = focusTimer,
                onLaunchApp = { app ->
                    openPanel = EdgePanelState.NONE
                    onLaunchApp(app)
                },
                onOpenSearch = {
                    openPanel = EdgePanelState.NONE
                    onOpenSearch()
                },
                onOpenBlitzSort = {
                    openPanel = EdgePanelState.NONE
                    onOpenBlitzSort()
                },
                onOpenShelf = {
                    openPanel = EdgePanelState.NONE
                    onOpenShelf()
                },
                onOpenSettings = {
                    openPanel = EdgePanelState.NONE
                    onOpenSettings()
                },
                onAddQuickNote = onAddQuickNote,
                onSelectFocusDuration = onSelectFocusDuration,
                onToggleFocusTimer = onToggleFocusTimer,
                onResetFocusTimer = onResetFocusTimer,
                onClose = { openPanel = EdgePanelState.NONE }
            )
        }
    }
}

@Composable
private fun LeftQuickdrawerPanel(
    allApps: List<AppEntry>,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenSearch: () -> Unit,
    onClose: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val sortedApps = remember(allApps) {
        allApps.sortedBy { (it.customLabel ?: it.label).lowercase() }
    }
    val letterMap = remember(sortedApps) { buildEdgeLetterIndexMap(sortedApps) }
    val letters = remember(letterMap) {
        letterMap.keys.sortedWith(compareBy { if (it == '#') 'Z' + 1 else it })
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var railHeightPx by remember { mutableFloatStateOf(1f) }

    Surface(
        color = blackoutStyle.bgColor.copy(alpha = 0.96f),
        shape = CutCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
        border = BorderStroke(1.dp, blackoutStyle.accentColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.84f)
            .widthIn(max = 360.dp)
            .clickable(enabled = false) {}
            .testTag("left_quickdrawer_panel")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "QUICKDRAWER",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = blackoutStyle.titleFontFamily,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "${sortedApps.size} apps • slide rail to jump",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp
                        )
                    }
                    Row {
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.testTag("edge_quickdrawer_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Apps",
                                tint = blackoutStyle.accentColor
                            )
                        }
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Quickdrawer",
                                tint = blackoutStyle.textMutedColor
                            )
                        }
                    }
                }

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(start = 10.dp, end = 6.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(sortedApps, key = { it.componentKey }) { app ->
                            EdgeAppRow(app = app, onClick = { onLaunchApp(app) })
                        }
                    }

                    // One-thumb A-Z scrubber rail
                    if (letters.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(30.dp)
                                .padding(end = 4.dp, top = 4.dp, bottom = 10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(blackoutStyle.surfaceColor.copy(alpha = 0.8f))
                                .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                                .pointerInput(letters, letterMap) {
                                    detectVerticalDragGestures(
                                        onDragEnd = { activeLetter = null },
                                        onDragCancel = { activeLetter = null },
                                        onVerticalDrag = { change, _ ->
                                            val frac = (change.position.y / railHeightPx).coerceIn(0f, 0.999f)
                                            val idx = (frac * letters.size).toInt().coerceIn(0, letters.lastIndex)
                                            val ch = letters[idx]
                                            if (ch != activeLetter) {
                                                activeLetter = ch
                                                val target = letterMap[ch] ?: 0
                                                scope.launch { listState.scrollToItem(target) }
                                            }
                                        }
                                    )
                                },
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            letters.forEach { letter ->
                                val isCurrent = activeLetter == letter
                                Text(
                                    text = letter.toString(),
                                    color = if (isCurrent) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
                                    fontSize = 9.sp,
                                    fontWeight = if (isCurrent) FontWeight.Black else FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable {
                                            activeLetter = letter
                                            val target = letterMap[letter] ?: 0
                                            scope.launch { listState.scrollToItem(target) }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Floating active letter HUD
            if (activeLetter != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                        .clip(CutCornerShape(12.dp))
                        .background(blackoutStyle.accentColor.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeLetter.toString(),
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun RightQuickpagePanel(
    allApps: List<AppEntry>,
    unsortedCount: Int,
    shelfItems: List<ShelfItemEntity>,
    focusTimer: FocusTimerState,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBlitzSort: () -> Unit,
    onOpenShelf: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddQuickNote: (String) -> Unit,
    onSelectFocusDuration: (Int) -> Unit,
    onToggleFocusTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    onClose: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    var quickNote by remember { mutableStateOf("") }

    val spotlightApps = remember(allApps) {
        val favs = allApps.filter { it.isFavorite }
        val pool = if (favs.isNotEmpty()) favs else allApps.sortedByDescending { it.usageCount }
        pool.take(8)
    }
    val pinnedNotes = remember(shelfItems) {
        shelfItems.filter { it.isPinned }.take(4).ifEmpty { shelfItems.take(3) }
    }

    val mins = focusTimer.remainingSeconds / 60
    val secs = focusTimer.remainingSeconds % 60
    val timerLabel = String.format("%02d:%02d", mins, secs)

    Surface(
        color = blackoutStyle.bgColor.copy(alpha = 0.96f),
        shape = CutCornerShape(topStart = 16.dp, bottomStart = 16.dp),
        border = BorderStroke(1.dp, blackoutStyle.accentColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.86f)
            .widthIn(max = 360.dp)
            .clickable(enabled = false) {}
            .testTag("right_quickpage_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "QUICKPAGE STASH",
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "Hidden side panel for tools & rabbit holes",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 10.sp
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Quickpage",
                        tint = blackoutStyle.textMutedColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickpageActionChip("SEARCH", Icons.Default.Search, onOpenSearch, Modifier.weight(1f))
                QuickpageActionChip(
                    label = if (unsortedCount > 0) "BLITZ ($unsortedCount)" else "BLITZ",
                    icon = Icons.Default.Bolt,
                    onClick = onOpenBlitzSort,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickpageActionChip("SHELF", Icons.Default.Notes, onOpenShelf, Modifier.weight(1f))
                QuickpageActionChip("SETTINGS", Icons.Default.Settings, onOpenSettings, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Focus Timer mini-card
            Surface(
                color = blackoutStyle.surfaceColor,
                shape = CutCornerShape(12.dp),
                border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FOCUS TIMER",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(15, 25).forEach { m ->
                                val active = focusTimer.durationSeconds == m * 60
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CutCornerShape(4.dp))
                                        .background(if (active) blackoutStyle.accentColor.copy(alpha = 0.25f) else blackoutStyle.bgColor)
                                        .border(1.dp, if (active) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.5f), CutCornerShape(4.dp))
                                        .clickable { onSelectFocusDuration(m) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${m}m", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = timerLabel,
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = blackoutStyle.titleFontFamily
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = onToggleFocusTimer,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(blackoutStyle.accentColor)
                            ) {
                                Icon(
                                    imageVector = if (focusTimer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (focusTimer.isRunning) "Pause timer" else "Start timer",
                                    tint = Color.White
                                )
                            }
                            IconButton(onClick = onResetFocusTimer) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset timer",
                                    tint = blackoutStyle.textMutedColor
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { focusTimer.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = blackoutStyle.accentColor,
                        trackColor = blackoutStyle.bgColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Shelf Note Drop
            Surface(
                color = blackoutStyle.surfaceColor,
                shape = CutCornerShape(12.dp),
                border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "QUICK NOTE TO SHELF",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = quickNote,
                        onValueChange = { quickNote = it },
                        placeholder = { Text("Capture a thought before it escapes...", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = blackoutStyle.textPrimaryColor,
                            unfocusedTextColor = blackoutStyle.textPrimaryColor,
                            focusedBorderColor = blackoutStyle.accentColor,
                            unfocusedBorderColor = GunmetalGray.copy(alpha = 0.6f),
                            focusedContainerColor = blackoutStyle.bgColor,
                            unfocusedContainerColor = blackoutStyle.bgColor
                        ),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quickpage_note_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val text = quickNote.trim()
                            if (text.isNotEmpty()) {
                                onAddQuickNote(text)
                                quickNote = ""
                            }
                        },
                        enabled = quickNote.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quickpage_add_note_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("DROP TO SHELF", fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }

                    if (pinnedNotes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        pinnedNotes.forEach { note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(CutCornerShape(6.dp))
                                    .background(blackoutStyle.bgColor.copy(alpha = 0.7f))
                                    .clickable { onOpenShelf() }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (note.isPinned) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = null,
                                        tint = blackoutStyle.accentColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = note.title.ifBlank { note.content },
                                    color = blackoutStyle.textPrimaryColor,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (spotlightApps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "PINNED & FREQUENT",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                spotlightApps.chunked(4).forEach { rowApps ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowApps.forEach { app ->
                            EdgeMiniAppTile(
                                app = app,
                                onClick = { onLaunchApp(app) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(4 - rowApps.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickpageActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Surface(
        color = blackoutStyle.surfaceColor,
        shape = CutCornerShape(8.dp),
        border = BorderStroke(1.dp, blackoutStyle.accentColor.copy(alpha = 0.45f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = blackoutStyle.accentColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = blackoutStyle.textPrimaryColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EdgeAppRow(
    app: AppEntry,
    onClick: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val context = LocalContext.current
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }
    val styleSig = iconCache?.styleSignature?.collectAsState()?.value ?: 0
    var bmp by remember(app.componentKey, styleSig) {
        mutableStateOf<Bitmap?>(iconCache?.getFromMemory(app))
    }
    LaunchedEffect(app.componentKey, styleSig) {
        if (bmp == null && iconCache != null) {
            bmp = withContext(Dispatchers.IO) { iconCache.getOrLoadIcon(app) }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(8.dp))
            .background(blackoutStyle.surfaceColor.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(blackoutStyle.bgColor),
            contentAlignment = Alignment.Center
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp!!.asImageBitmap(),
                    contentDescription = app.customLabel ?: app.label,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
            } else {
                Text(
                    text = (app.customLabel ?: app.label).take(1).uppercase(),
                    color = blackoutStyle.accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = app.customLabel ?: app.label,
            color = blackoutStyle.textPrimaryColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = blackoutStyle.labelFontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (app.isFavorite) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "Favorite",
                tint = Color(0xFFFFC107),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun EdgeMiniAppTile(
    app: AppEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val context = LocalContext.current
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }
    val styleSig = iconCache?.styleSignature?.collectAsState()?.value ?: 0
    var bmp by remember(app.componentKey, styleSig) {
        mutableStateOf<Bitmap?>(iconCache?.getFromMemory(app))
    }
    LaunchedEffect(app.componentKey, styleSig) {
        if (bmp == null && iconCache != null) {
            bmp = withContext(Dispatchers.IO) { iconCache.getOrLoadIcon(app) }
        }
    }

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(blackoutStyle.surfaceColor),
            contentAlignment = Alignment.Center
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp!!.asImageBitmap(),
                    contentDescription = app.customLabel ?: app.label,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Text(
                    text = (app.customLabel ?: app.label).take(1).uppercase(),
                    color = blackoutStyle.accentColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = app.customLabel ?: app.label,
            color = blackoutStyle.textMutedColor,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
