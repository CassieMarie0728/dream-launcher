package com.example.feature.folders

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.core.data.local.FolderEntity
import com.example.core.theme.getFolderShape
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.parseHexColor

@Composable
fun FolderInspectorSheet(
    folder: FolderEntity,
    onSave: (FolderEntity) -> Unit,
    onDelete: (FolderEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(folder.name) }
    var shapeStyle by remember { mutableStateOf(folder.shapeStyle) }
    var badgeStyle by remember { mutableStateOf(folder.badgeStyle) }
    var accentColorHex by remember { mutableStateOf(folder.accentColorHex) }
    var bgOpacity by remember { mutableFloatStateOf(folder.bgOpacity) }
    var innerColumns by remember { mutableIntStateOf(folder.innerColumns) }
    var showLabelsInside by remember { mutableStateOf(folder.showLabelsInside) }

    val presetColors = listOf(
        "#981518", // Blood Oath Red
        "#4E4B51", // Gunmetal
        "#E53935", // Crimson
        "#FB8C00", // Amber
        "#43A047", // Tactical Green
        "#1E88E5", // Deep Blue
        "#8E24AA", // Cyber Violet
        "#F5F5F5"  // Ghost Skin
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .testTag("folder_inspector_sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = DarkTitaniumSurface,
            shape = CutCornerShape(topStart = 20.dp, topEnd = 20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FOLDER STYLE INSPECTOR",
                        color = GhostSkinWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = AftermathAsh)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Live Preview Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(CutCornerShape(12.dp))
                        .background(Color(0xFF0F1113))
                        .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val previewShape = getFolderShape(shapeStyle, 16f)
                    val previewBg = parseHexColor(folder.backgroundColorHex, DarkTitaniumSurface).copy(alpha = bgOpacity)
                    val previewAccent = parseHexColor(accentColorHex, BloodOathRed)

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(previewShape)
                                .background(previewBg)
                                .border(1.5.dp, previewAccent, previewShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "4x",
                                color = previewAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = name.ifBlank { "Folder Name" },
                            color = GhostSkinWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Name field
                Text("FOLDER LABEL", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = GhostSkinWhite,
                        unfocusedTextColor = GhostSkinWhite,
                        focusedBorderColor = BloodOathRed,
                        unfocusedBorderColor = GunmetalGray
                    ),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Shape Selector
                Text("SHAPE STYLE", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("CUT_CORNER", "SQUIRCLE", "HEX", "CIRCLE").forEach { shape ->
                        val isSelected = shapeStyle.equals(shape, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CutCornerShape(6.dp))
                                .background(if (isSelected) BloodOathRed.copy(alpha = 0.3f) else Color(0xFF0F1113))
                                .border(1.dp, if (isSelected) BloodOathRed else GunmetalGray, CutCornerShape(6.dp))
                                .clickable { shapeStyle = shape }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = shape.replace("_", " "),
                                color = if (isSelected) GhostSkinWhite else AftermathAsh,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Badge Style
                Text("BADGE STYLE", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("NONE", "DOT", "COUNT").forEach { badge ->
                        val isSelected = badgeStyle.equals(badge, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CutCornerShape(6.dp))
                                .background(if (isSelected) BloodOathRed.copy(alpha = 0.3f) else Color(0xFF0F1113))
                                .border(1.dp, if (isSelected) BloodOathRed else GunmetalGray, CutCornerShape(6.dp))
                                .clickable { badgeStyle = badge }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = badge,
                                color = if (isSelected) GhostSkinWhite else AftermathAsh,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Accent Color
                Text("ACCENT COLOR", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    presetColors.forEach { colorHex ->
                        val c = parseHexColor(colorHex, BloodOathRed)
                        val isSelected = accentColorHex.equals(colorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) GhostSkinWhite else GunmetalGray,
                                    shape = CircleShape
                                )
                                .clickable { accentColorHex = colorHex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = GhostSkinWhite, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Opacity slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("BACKGROUND OPACITY", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("${(bgOpacity * 100).toInt()}%", color = GhostSkinWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = bgOpacity,
                    onValueChange = { bgOpacity = it },
                    valueRange = 0.3f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = BloodOathRed,
                        activeTrackColor = BloodOathRed,
                        inactiveTrackColor = GunmetalGray
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Inner columns
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("INNER COLUMNS", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("$innerColumns cols", color = GhostSkinWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = innerColumns.toFloat(),
                    onValueChange = { innerColumns = it.toInt() },
                    valueRange = 3f..5f,
                    steps = 1,
                    colors = SliderDefaults.colors(
                        thumbColor = BloodOathRed,
                        activeTrackColor = BloodOathRed,
                        inactiveTrackColor = GunmetalGray
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Labels toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SHOW LABELS INSIDE", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = showLabelsInside,
                        onCheckedChange = { showLabelsInside = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = GhostSkinWhite,
                            checkedTrackColor = BloodOathRed,
                            uncheckedThumbColor = AftermathAsh,
                            uncheckedTrackColor = GunmetalGray
                        )
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Action buttons: Save & Delete
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = {
                            onDelete(folder)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A1012)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed.copy(alpha = 0.5f)),
                        shape = CutCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = BloodOathRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("DELETE FOLDER", color = BloodOathRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val updated = folder.copy(
                                name = name.trim().ifBlank { folder.name },
                                shapeStyle = shapeStyle,
                                badgeStyle = badgeStyle,
                                accentColorHex = accentColorHex,
                                bgOpacity = bgOpacity,
                                innerColumns = innerColumns,
                                showLabelsInside = showLabelsInside
                            )
                            onSave(updated)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                        shape = CutCornerShape(8.dp)
                    ) {
                        Text("SAVE CHANGES", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
