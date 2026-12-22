package com.example.feature.widgets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.HomeItemEntity
import com.example.core.theme.GridConfig
import com.example.core.widgets.GridCollisionHelper
import com.example.core.widgets.WidgetStackHelper
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
fun WidgetResizeDialog(
    widgetItem: HomeItemEntity,
    itemsOnPage: List<HomeItemEntity>,
    gridConfig: GridConfig,
    hasConfigureActivity: Boolean,
    pageStacksEnabled: Boolean = false,
    onSaveGeometry: (updated: HomeItemEntity) -> Unit,
    onReconfigureWidget: () -> Unit,
    onCycleClockStyle: () -> Unit,
    onRemoveWidget: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val blackoutStyle = LocalBlackoutStyle.current
    var row by remember(widgetItem.itemId) { mutableIntStateOf(widgetItem.gridRow) }
    var col by remember(widgetItem.itemId) { mutableIntStateOf(widgetItem.gridCol) }
    var rowSpan by remember(widgetItem.itemId) { mutableIntStateOf(widgetItem.rowSpan) }
    var colSpan by remember(widgetItem.itemId) { mutableIntStateOf(widgetItem.colSpan) }
    var collisionWarning by remember { mutableStateOf<String?>(null) }
    val isStackable = remember(widgetItem.itemType) { WidgetStackHelper.isStackableItemType(widgetItem.itemType) }
    var stackCards by remember(widgetItem.itemId, widgetItem.overrideBadgeStyle) {
        mutableStateOf(WidgetStackHelper.decodeStack(widgetItem.itemType, widgetItem.overrideBadgeStyle))
    }
    var showStackEditor by remember(widgetItem.itemId) { mutableStateOf(stackCards.size > 1) }

    fun tryUpdate(newRow: Int, newCol: Int, newRowSpan: Int, newColSpan: Int) {
        if (GridCollisionHelper.canPlaceOrResize(
                itemsOnPage = itemsOnPage,
                ignoreItemId = widgetItem.itemId,
                gridRows = gridConfig.rows,
                gridCols = gridConfig.columns,
                targetRow = newRow,
                targetCol = newCol,
                rowSpan = newRowSpan,
                colSpan = newColSpan
            )
        ) {
            row = newRow
            col = newCol
            rowSpan = newRowSpan
            colSpan = newColSpan
            collisionWarning = null
        } else {
            collisionWarning = "Blocked by grid edge or another item on this page"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(onClick = onDismiss)
            .testTag("widget_resize_dialog"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = blackoutStyle.surfaceColor,
            shape = CutCornerShape(topStart = 20.dp, topEnd = 20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = when {
                                widgetItem.itemType == "CLOCK" -> "CLOCK WIDGET CONTROLS"
                                widgetItem.itemType.startsWith("DASHBOARD_") -> "DASHBOARD CARD CONTROLS"
                                else -> "WIDGET SIZE & POSITION"
                            },
                            color = blackoutStyle.textPrimaryColor,
                            fontFamily = blackoutStyle.titleFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Grid ${gridConfig.columns}×${gridConfig.rows} • Collision-checked placement",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = blackoutStyle.textMutedColor)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StepperControl(
                        label = "WIDTH (COLS)",
                        value = colSpan,
                        onDecrement = { tryUpdate(row, col, rowSpan, (colSpan - 1).coerceAtLeast(1)) },
                        onIncrement = { tryUpdate(row, col, rowSpan, (colSpan + 1).coerceAtMost(gridConfig.columns)) },
                        modifier = Modifier.weight(1f)
                    )
                    StepperControl(
                        label = "HEIGHT (ROWS)",
                        value = rowSpan,
                        onDecrement = { tryUpdate(row, col, (rowSpan - 1).coerceAtLeast(1), colSpan) },
                        onIncrement = { tryUpdate(row, col, (rowSpan + 1).coerceAtMost(gridConfig.rows), colSpan) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StepperControl(
                        label = "COL INDEX",
                        value = col + 1,
                        onDecrement = { tryUpdate(row, (col - 1).coerceAtLeast(0), rowSpan, colSpan) },
                        onIncrement = { tryUpdate(row, (col + 1).coerceAtMost(gridConfig.columns - colSpan), rowSpan, colSpan) },
                        modifier = Modifier.weight(1f)
                    )
                    StepperControl(
                        label = "ROW INDEX",
                        value = row + 1,
                        onDecrement = { tryUpdate((row - 1).coerceAtLeast(0), col, rowSpan, colSpan) },
                        onIncrement = { tryUpdate((row + 1).coerceAtMost(gridConfig.rows - rowSpan), col, rowSpan, colSpan) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (collisionWarning != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = collisionWarning!!,
                        color = blackoutStyle.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (widgetItem.itemType == "CLOCK") {
                    Button(
                        onClick = {
                            onCycleClockStyle()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CYCLE CLOCK STYLE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else if (hasConfigureActivity) {
                    Button(
                        onClick = {
                            onReconfigureWidget()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("RECONFIGURE WIDGET", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (isStackable) {
                    if (pageStacksEnabled) {
                        Button(
                            onClick = { showStackEditor = !showStackEditor },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (showStackEditor) blackoutStyle.accentColor.copy(alpha = 0.2f) else blackoutStyle.bgColor
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (showStackEditor) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.6f)
                            ),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manage_widget_stack_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = null,
                                tint = blackoutStyle.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "MANAGE STACK (${stackCards.size}/${WidgetStackHelper.MAX_STACK_SIZE})",
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (showStackEditor) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(8.dp))
                                    .background(blackoutStyle.bgColor)
                                    .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.45f), CutCornerShape(8.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (stackCards.size <= 1) {
                                        "Add a second card below to swipe vertically through this slot."
                                    } else {
                                        "Swipe vertically on this card on Home to flip in order:"
                                    },
                                    color = blackoutStyle.textMutedColor,
                                    fontSize = 10.sp
                                )

                                stackCards.forEachIndexed { idx, cardType ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CutCornerShape(6.dp))
                                            .background(blackoutStyle.surfaceColor)
                                            .border(1.dp, GunmetalGray.copy(alpha = 0.45f), CutCornerShape(6.dp))
                                            .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${idx + 1}. ${WidgetStackHelper.labelFor(cardType)}",
                                            color = blackoutStyle.textPrimaryColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                enabled = idx > 0,
                                                onClick = {
                                                    val mutable = stackCards.toMutableList()
                                                    val item = mutable.removeAt(idx)
                                                    mutable.add(idx - 1, item)
                                                    stackCards = mutable
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ArrowUpward,
                                                    contentDescription = "Move Card Up",
                                                    tint = if (idx > 0) blackoutStyle.textPrimaryColor else GunmetalGray.copy(alpha = 0.4f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                enabled = idx < stackCards.lastIndex,
                                                onClick = {
                                                    val mutable = stackCards.toMutableList()
                                                    val item = mutable.removeAt(idx)
                                                    mutable.add(idx + 1, item)
                                                    stackCards = mutable
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ArrowDownward,
                                                    contentDescription = "Move Card Down",
                                                    tint = if (idx < stackCards.lastIndex) blackoutStyle.textPrimaryColor else GunmetalGray.copy(alpha = 0.4f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                enabled = stackCards.size > 1,
                                                onClick = {
                                                    stackCards = stackCards.filterIndexed { i, _ -> i != idx }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove Card From Stack",
                                                    tint = if (stackCards.size > 1) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.4f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                val availableToAdd = WidgetStackHelper.supportedOptions.filter { it.itemType !in stackCards }
                                if (stackCards.size < WidgetStackHelper.MAX_STACK_SIZE && availableToAdd.isNotEmpty()) {
                                    Text(
                                        text = "ADD CARD",
                                        color = blackoutStyle.accentColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        availableToAdd.forEach { option ->
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CutCornerShape(6.dp))
                                                    .background(blackoutStyle.surfaceColor)
                                                    .border(1.dp, GunmetalGray.copy(alpha = 0.6f), CutCornerShape(6.dp))
                                                    .clickable {
                                                        if (stackCards.size < WidgetStackHelper.MAX_STACK_SIZE) {
                                                            stackCards = stackCards + option.itemType
                                                        }
                                                    }
                                                    .testTag("add_stack_card_${option.itemType.lowercase()}")
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "+ ${option.label}",
                                                    color = blackoutStyle.textPrimaryColor,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    } else {
                        Text(
                            text = "Tip: Turn on Swipeable Widget Stacks in Page Manager for this page to stack up to 5 cards here.",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = {
                            onRemoveWidget()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor.copy(alpha = 0.16f)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor.copy(alpha = 0.6f)),
                        shape = CutCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = blackoutStyle.accentColor, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("REMOVE", color = blackoutStyle.accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val updatedBadgeMeta = if (isStackable) {
                                WidgetStackHelper.encodeStack(stackCards)
                            } else {
                                widgetItem.overrideBadgeStyle
                            }
                            onSaveGeometry(
                                widgetItem.copy(
                                    gridRow = row,
                                    gridCol = col,
                                    rowSpan = rowSpan,
                                    colSpan = colSpan,
                                    overrideBadgeStyle = updatedBadgeMeta
                                )
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier.testTag("widget_resize_apply_button")
                    ) {
                        Text(
                            text = if (isStackable && pageStacksEnabled && stackCards.size > 1) "APPLY & SAVE STACK" else "APPLY SIZE & POS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperControl(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Column(
        modifier = modifier
            .clip(CutCornerShape(8.dp))
            .background(blackoutStyle.bgColor)
            .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(8.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = blackoutStyle.textMutedColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onDecrement) {
                Icon(imageVector = Icons.Default.Remove, contentDescription = "Decrease $label", tint = blackoutStyle.textPrimaryColor, modifier = Modifier.size(18.dp))
            }
            Text(
                text = value.toString(),
                color = blackoutStyle.accentColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
            IconButton(onClick = onIncrement) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Increase $label", tint = blackoutStyle.textPrimaryColor, modifier = Modifier.size(18.dp))
            }
        }
    }
}
