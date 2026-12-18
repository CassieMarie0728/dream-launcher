package com.example.feature.quickmenu

import android.widget.Toast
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.repository.WorkspaceProfileMeta
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WorkspaceProfilesSheet(
    profiles: List<WorkspaceProfileMeta>,
    onSaveProfile: (String) -> Unit,
    onApplyProfile: (WorkspaceProfileMeta) -> Unit,
    onDeleteProfile: (WorkspaceProfileMeta) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val blackoutStyle = LocalBlackoutStyle.current
    var draftName by remember { mutableStateOf("") }
    val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.84f))
            .clickable(onClick = onDismiss)
            .testTag("workspace_profiles_sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = DarkTitaniumSurface,
            shape = CutCornerShape(topStart = 20.dp, topEnd = 20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Style,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "WORKSPACE PROFILES",
                                color = GhostSkinWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "Save & 1-tap switch complete Home, Theme & Folder setups",
                                color = AftermathAsh,
                                fontSize = 10.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = AftermathAsh)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Save Current Setup Input Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        placeholder = {
                            Text("e.g., Deep Work, Night Ops...", color = AftermathAsh.copy(alpha = 0.65f), fontSize = 12.sp)
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = GhostSkinWhite,
                            unfocusedTextColor = GhostSkinWhite,
                            focusedBorderColor = blackoutStyle.accentColor,
                            unfocusedBorderColor = GunmetalGray,
                            focusedContainerColor = Color(0xFF0F1113),
                            unfocusedContainerColor = Color(0xFF0F1113)
                        ),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_name_input")
                    )
                    Button(
                        onClick = {
                            val nameToSave = draftName.trim().ifBlank { "Setup ${profiles.size + 1}" }
                            onSaveProfile(nameToSave)
                            draftName = ""
                            Toast.makeText(context, "Saved profile \"$nameToSave\"", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_profile_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SAVE", fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (profiles.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CutCornerShape(10.dp))
                            .background(Color(0xFF0F1113))
                            .border(1.dp, GunmetalGray.copy(alpha = 0.4f), CutCornerShape(10.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No saved workspace profiles yet. Name your current layout above and tap SAVE to snapshot it.",
                            color = AftermathAsh,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 360.dp)
                    ) {
                        items(profiles, key = { it.id }) { profile ->
                            val dateStr = if (profile.createdAt > 0L) {
                                dateFormatter.format(Date(profile.createdAt))
                            } else "Saved"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(10.dp))
                                    .background(Color(0xFF0F1113))
                                    .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("profile_row_${profile.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile.name,
                                        color = GhostSkinWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$dateStr • ${profile.folderCount} folders • ${profile.pageCount} pages",
                                        color = AftermathAsh,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = { onApplyProfile(profile) },
                                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                                    shape = CutCornerShape(6.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Apply ${profile.name}",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("LOAD", fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                                IconButton(onClick = { onDeleteProfile(profile) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete ${profile.name}",
                                        tint = AftermathAsh
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
