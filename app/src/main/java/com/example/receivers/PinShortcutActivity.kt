package com.example.receivers

import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.data.local.HomeItemEntity
import com.example.core.data.local.HomePageEntity
import com.example.core.theme.FontPreset
import com.example.core.theme.GridConfig
import com.example.core.theme.VoidBlackPreset
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BlackoutHomeTheme
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class PinShortcutActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            finish()
            return
        }

        val launcherApps = getSystemService(LauncherApps::class.java)
        val pinItemRequest = launcherApps?.getPinItemRequest(intent)

        if (pinItemRequest == null || !pinItemRequest.isValid) {
            finish()
            return
        }

        val shortcutInfo = pinItemRequest.shortcutInfo
        if (shortcutInfo == null) {
            finish()
            return
        }

        val app = application as? LauncherApp
        if (app == null) {
            finish()
            return
        }

        val origLabel = shortcutInfo.shortLabel?.toString()
            ?: shortcutInfo.longLabel?.toString()
            ?: "Web Shortcut"
        val pkg = shortcutInfo.`package`
        val shortcutId = shortcutInfo.id
        val userManager = getSystemService(UserManager::class.java)
        val userSerial = userManager?.getSerialNumberForUser(shortcutInfo.userHandle ?: Process.myUserHandle()) ?: 0L

        val previewBitmap: Bitmap? = try {
            val drawable = launcherApps.getShortcutIconDrawable(shortcutInfo, resources.displayMetrics.densityDpi)
            drawable?.let { app.container.iconCache.convertDrawableToBitmap(it) }
        } catch (_: Exception) {
            null
        }

        setContent {
            var themePreset by remember { mutableStateOf(VoidBlackPreset) }
            var gridConfig by remember { mutableStateOf(GridConfig()) }
            var pages by remember { mutableStateOf<List<HomePageEntity>>(emptyList()) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                themePreset = app.container.settingsDataStore.themePresetFlow.first()
                gridConfig = app.container.settingsDataStore.gridConfigFlow.first()
                pages = app.container.database.homeDao().observeAllPages().first().sortedBy { it.pageOrder }
            }

            BlackoutHomeTheme(
                preset = themePreset,
                titleFontPreset = FontPreset.fromName(gridConfig.titleFontPreset),
                fontPreset = FontPreset.fromName(gridConfig.fontPreset),
                labelColorHex = gridConfig.labelColorHex,
                labelShadowEnabled = gridConfig.labelShadowEnabled
            ) {
                PinShortcutDialogContent(
                    initialLabel = origLabel,
                    packageName = pkg,
                    isWorkProfile = userSerial != 0L,
                    previewBitmap = previewBitmap,
                    pages = pages,
                    onCancel = { finish() },
                    onConfirm = { editedLabel, target, chosenPageId ->
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                val db = app.container.database
                                val key = ShortcutPinHelper.componentKeyFor(pkg, shortcutId, userSerial)
                                val savedIconUri = if (previewBitmap != null) {
                                    app.container.iconCache.saveCustomIconBitmap(key, previewBitmap)
                                } else null

                                val currentDockSize = if (target == ShortcutPinTarget.DOCK) {
                                    db.appDao().observeDockApps().first().size
                                } else -1

                                val entry = ShortcutPinHelper.buildPinnedShortcutEntry(
                                    packageName = pkg,
                                    shortcutId = shortcutId,
                                    originalLabel = origLabel,
                                    customLabel = editedLabel,
                                    userSerial = userSerial,
                                    customIconUri = savedIconUri,
                                    pinToDock = target == ShortcutPinTarget.DOCK,
                                    dockOrder = currentDockSize
                                )
                                db.appDao().upsert(entry)

                                if (target == ShortcutPinTarget.HOME_GRID) {
                                    val allItems = db.homeDao().observeAllHomeItems().first()
                                    val placement = ShortcutPinHelper.findPlacementForPinnedShortcut(
                                        componentKey = key,
                                        preferredPageId = chosenPageId,
                                        pages = pages,
                                        allItems = allItems,
                                        gridConfig = gridConfig
                                    )
                                    if (placement != null) {
                                        db.homeDao().upsertItem(placement)
                                    } else {
                                        val newPageId = app.container.appsSyncRepository.addPage()
                                        db.homeDao().upsertItem(
                                            HomeItemEntity(
                                                itemId = UUID.randomUUID().toString(),
                                                pageId = newPageId,
                                                itemType = "SHORTCUT",
                                                refId = key,
                                                gridRow = 0,
                                                gridCol = 0
                                            )
                                        )
                                    }
                                }
                            }

                            pinItemRequest.accept()
                            val finalLabel = editedLabel.trim().ifBlank { origLabel }
                            Toast.makeText(this@PinShortcutActivity, "Pinned: $finalLabel", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun PinShortcutDialogContent(
    initialLabel: String,
    packageName: String,
    isWorkProfile: Boolean,
    previewBitmap: Bitmap?,
    pages: List<HomePageEntity>,
    onCancel: () -> Unit,
    onConfirm: (label: String, target: ShortcutPinTarget, chosenPageId: String?) -> Unit
) {
    var labelInput by remember(initialLabel) { mutableStateOf(initialLabel) }
    var selectedTarget by remember { mutableStateOf(ShortcutPinTarget.HOME_GRID) }
    val defaultPageId = remember(pages) {
        pages.find { it.isDefaultLanding }?.pageId ?: pages.firstOrNull()?.pageId
    }
    var selectedPageId by remember(defaultPageId) { mutableStateOf(defaultPageId) }
    var isSaving by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onCancel),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = DarkTitaniumSurface,
            shape = CutCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.9f)
                .clickable(enabled = false) {}
                .testTag("pin_shortcut_dialog")
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CutCornerShape(10.dp))
                            .background(Color(0xFF0E1012))
                            .border(1.dp, GunmetalGray.copy(alpha = 0.7f), CutCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = initialLabel,
                                modifier = Modifier.size(40.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AddLink,
                                contentDescription = "Shortcut",
                                tint = BloodOathRed,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PIN SHORTCUT TO CHAOS COMMAND",
                            color = GhostSkinWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = if (isWorkProfile) "$packageName • Work Profile" else packageName,
                            color = AftermathAsh,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    label = { Text("Shortcut Label", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = GhostSkinWhite,
                        unfocusedTextColor = GhostSkinWhite,
                        focusedBorderColor = BloodOathRed,
                        unfocusedBorderColor = GunmetalGray,
                        focusedLabelColor = AftermathAsh,
                        unfocusedLabelColor = AftermathAsh
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("TARGET DESTINATION", color = AftermathAsh, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShortcutPinTarget.entries.forEach { target ->
                        val isSelected = selectedTarget == target
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(6.dp))
                                .background(if (isSelected) BloodOathRed.copy(alpha = 0.28f) else Color(0xFF0F1113))
                                .border(1.dp, if (isSelected) BloodOathRed else GunmetalGray, CutCornerShape(6.dp))
                                .clickable { selectedTarget = target }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = target.label,
                                color = if (isSelected) GhostSkinWhite else AftermathAsh,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (selectedTarget == ShortcutPinTarget.HOME_GRID && pages.size > 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("HOME PAGE", color = AftermathAsh, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pages.forEach { page ->
                            val isSelected = selectedPageId == page.pageId
                            val pageName = page.label?.takeIf { it.isNotBlank() } ?: "Page ${page.pageOrder + 1}"
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(6.dp))
                                    .background(if (isSelected) BloodOathRed.copy(alpha = 0.25f) else Color(0xFF0F1113))
                                    .border(1.dp, if (isSelected) BloodOathRed else GunmetalGray.copy(alpha = 0.6f), CutCornerShape(6.dp))
                                    .clickable { selectedPageId = page.pageId }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pageName,
                                    color = if (isSelected) GhostSkinWhite else AftermathAsh,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onCancel,
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                    ) {
                        Text("Cancel", color = AftermathAsh)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (!isSaving) {
                                isSaving = true
                                onConfirm(labelInput, selectedTarget, selectedPageId)
                            }
                        },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                        shape = CutCornerShape(8.dp)
                    ) {
                        Text("PIN SHORTCUT", fontWeight = FontWeight.Bold, color = GhostSkinWhite)
                    }
                }
            }
        }
    }
}
