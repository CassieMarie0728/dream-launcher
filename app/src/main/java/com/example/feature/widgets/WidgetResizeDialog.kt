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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
                            onSaveGeometry(
                                widgetItem.copy(
                                    gridRow = row,
                                    gridCol = col,
                                    rowSpan = rowSpan,
                                    colSpan = colSpan
                                )
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(8.dp)
                    ) {
                        Text("APPLY SIZE & POS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
