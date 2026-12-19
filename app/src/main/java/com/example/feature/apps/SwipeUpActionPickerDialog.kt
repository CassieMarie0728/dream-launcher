package com.example.feature.apps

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.HomeItemEntity
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
fun SwipeUpActionPickerDialog(
    homeItem: HomeItemEntity,
    itemTitle: String,
    allApps: List<AppEntry>,
    onSelectTarget: (targetKey: String?) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val blackoutStyle = LocalBlackoutStyle.current
    var query by remember { mutableStateOf("") }

    val filteredApps = remember(allApps, query) {
        if (query.isBlank()) allApps
        else {
            val q = query.trim().lowercase()
            allApps.filter { app ->
                app.labelLower.contains(q) ||
                    (app.customLabel?.lowercase()?.contains(q) == true) ||
                    (app.searchAliases?.lowercase()?.contains(q) == true) ||
                    app.packageName.lowercase().contains(q)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .testTag("swipe_up_action_picker_dialog"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = blackoutStyle.surfaceColor,
            shape = CutCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SwipeUp,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "SWIPE-UP ACTION",
                        color = blackoutStyle.textPrimaryColor,
                        fontFamily = blackoutStyle.titleFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Text(
                    text = "Swipe up on \"$itemTitle\" on Home to launch:",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            "Search apps or web links...",
                            color = blackoutStyle.textMutedColor.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = blackoutStyle.textMutedColor
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = blackoutStyle.textPrimaryColor,
                        unfocusedTextColor = blackoutStyle.textPrimaryColor,
                        focusedBorderColor = blackoutStyle.accentColor,
                        unfocusedBorderColor = GunmetalGray
                    ),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Option to clear swipe-up action
                    item(key = "none_clear") {
                        val isSelected = homeItem.swipeUpTargetKey == null
                        SwipeTargetRow(
                            title = "None (Disable Swipe-Up)",
                            subtitle = "Standard tap and long-press only",
                            isSelected = isSelected,
                            onClick = {
                                onSelectTarget(null)
                                onDismiss()
                            }
                        )
                    }

                    // Special option for Folder Home items
                    if (homeItem.itemType == "FOLDER") {
                        item(key = "open_first_in_folder") {
                            val isSelected = homeItem.swipeUpTargetKey == "OPEN_FIRST_IN_FOLDER"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(8.dp))
                                    .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.25f) else blackoutStyle.bgColor)
                                    .border(
                                        1.dp,
                                        if (isSelected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.5f),
                                        CutCornerShape(8.dp)
                                    )
                                    .clickable {
                                        onSelectTarget("OPEN_FIRST_IN_FOLDER")
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Launch First App in Folder",
                                        color = blackoutStyle.textPrimaryColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Tap opens folder overlay; swipe up launches top app",
                                        color = blackoutStyle.textMutedColor,
                                        fontSize = 10.sp
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = blackoutStyle.accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    items(filteredApps, key = { it.componentKey }) { app ->
                        val isSelected = homeItem.swipeUpTargetKey == app.componentKey
                        val title = app.customLabel ?: app.label
                        SwipeTargetRow(
                            title = title,
                            subtitle = app.webUrl ?: app.packageName,
                            isSelected = isSelected,
                            onClick = {
                                onSelectTarget(app.componentKey)
                                onDismiss()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                        shape = CutCornerShape(8.dp)
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeTargetRow(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(8.dp))
            .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.25f) else blackoutStyle.bgColor)
            .border(
                1.dp,
                if (isSelected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.5f),
                CutCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = blackoutStyle.textPrimaryColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = blackoutStyle.textMutedColor,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSelected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = blackoutStyle.accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
