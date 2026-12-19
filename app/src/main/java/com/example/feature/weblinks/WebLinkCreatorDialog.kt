package com.example.feature.weblinks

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.FolderEntity
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
fun WebLinkCreatorDialog(
    folders: List<FolderEntity>,
    initialTitle: String = "",
    initialUrl: String = "",
    onCreateWebLink: (title: String, url: String, folderId: String?, pinToCurrentHome: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val blackoutStyle = LocalBlackoutStyle.current
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var pinToHome by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .testTag("web_link_creator_dialog"),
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
                Text(
                    text = "ADD WEBSITE SHORTCUT",
                    color = blackoutStyle.textPrimaryColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = blackoutStyle.titleFontFamily
                )
                Text(
                    text = "Create a named web link that lives cleanly on Home pages or inside folders.",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                )

                Text("DISPLAY TITLE", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("e.g., Obsidian Publish / Bandcamp", color = blackoutStyle.textMutedColor) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = blackoutStyle.textPrimaryColor,
                        unfocusedTextColor = blackoutStyle.textPrimaryColor,
                        focusedBorderColor = blackoutStyle.accentColor,
                        unfocusedBorderColor = GunmetalGray
                    ),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("URL", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    placeholder = { Text("https://...", color = blackoutStyle.textMutedColor) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = blackoutStyle.textPrimaryColor,
                        unfocusedTextColor = blackoutStyle.textPrimaryColor,
                        focusedBorderColor = blackoutStyle.accentColor,
                        unfocusedBorderColor = GunmetalGray
                    ),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text("DESTINATION FOLDER (OPTIONAL)", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        val isUnsorted = selectedFolderId == null
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(6.dp))
                                .background(if (isUnsorted) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.bgColor)
                                .border(1.dp, if (isUnsorted) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                                .clickable { selectedFolderId = null }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Unsorted", color = blackoutStyle.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    items(folders, key = { it.folderId }) { folder ->
                        val isSelected = selectedFolderId == folder.folderId
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(6.dp))
                                .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.bgColor)
                                .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                                .clickable { selectedFolderId = folder.folderId }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(folder.name, color = blackoutStyle.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ALSO PLACE ON CURRENT HOME PAGE", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = pinToHome,
                        onCheckedChange = { pinToHome = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = blackoutStyle.textPrimaryColor,
                            checkedTrackColor = blackoutStyle.accentColor,
                            uncheckedThumbColor = blackoutStyle.textMutedColor,
                            uncheckedTrackColor = GunmetalGray
                        )
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                    ) {
                        Text("Cancel", color = blackoutStyle.textMutedColor)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (url.isNotBlank()) {
                                onCreateWebLink(title, url, selectedFolderId, pinToHome)
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(8.dp)
                    ) {
                        Text("CREATE SHORTCUT", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
