package com.example.feature.folders

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.window.DialogProperties
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pure filter helper enforcing the blueprint's organizing rule:
 * folder pickers default to Unsorted apps and only include already-filed apps when opted in.
 */
fun filterAddAppsCandidates(
    allApps: List<AppEntry>,
    existingMemberKeys: Set<String>,
    includeAlreadyFiled: Boolean,
    query: String
): List<AppEntry> {
    val trimmed = query.trim().lowercase()
    return allApps
        .asSequence()
        .filter { !it.isHidden }
        .filter { it.componentKey !in existingMemberKeys }
        .filter { app ->
            if (includeAlreadyFiled) {
                true
            } else {
                app.folderId == null && !app.isEvictedFromMainDrawer
            }
        }
        .filter { app ->
            if (trimmed.isEmpty()) {
                true
            } else {
                (app.customLabel ?: app.label).lowercase().contains(trimmed) ||
                    app.labelLower.contains(trimmed) ||
                    app.packageName.lowercase().contains(trimmed) ||
                    (app.searchAliases?.lowercase()?.contains(trimmed) == true) ||
                    (app.notes?.lowercase()?.contains(trimmed) == true)
            }
        }
        .sortedWith(
            compareBy<AppEntry> { if (it.folderId == null && !it.isEvictedFromMainDrawer) 0 else 1 }
                .thenBy { (it.customLabel ?: it.label).lowercase() }
        )
        .toList()
}

@Composable
fun FolderAddAppsDialog(
    targetFolder: FolderEntity,
    allApps: List<AppEntry>,
    allFolders: List<FolderEntity>,
    existingMemberKeys: Set<String>,
    onConfirmAdd: (selectedKeys: List<String>, linkInsteadOfMove: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val blackoutStyle = LocalBlackoutStyle.current
    val foldersById = remember(allFolders) { allFolders.associateBy { it.folderId } }

    var includeAlreadyFiled by remember { mutableStateOf(false) }
    var linkInsteadOfMove by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedKeys by remember { mutableStateOf(setOf<String>()) }

    val unsortedEligibleCount = remember(allApps, existingMemberKeys) {
        allApps.count { !it.isHidden && it.componentKey !in existingMemberKeys && it.folderId == null && !it.isEvictedFromMainDrawer }
    }
    val filedEligibleCount = remember(allApps, existingMemberKeys) {
        allApps.count { !it.isHidden && it.componentKey !in existingMemberKeys && (it.folderId != null || it.isEvictedFromMainDrawer) }
    }

    val candidates = remember(allApps, existingMemberKeys, includeAlreadyFiled, searchQuery) {
        filterAddAppsCandidates(
            allApps = allApps,
            existingMemberKeys = existingMemberKeys,
            includeAlreadyFiled = includeAlreadyFiled,
            query = searchQuery
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.8f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = blackoutStyle.surfaceColor,
                shape = CutCornerShape(16.dp),
                border = BorderStroke(1.dp, blackoutStyle.accentColor.copy(alpha = 0.8f)),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .heightIn(max = 680.dp)
                    .clickable(enabled = false) {}
                    .testTag("folder_add_apps_dialog")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ADD APPS TO ${targetFolder.name.uppercase()}",
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = blackoutStyle.titleFontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (includeAlreadyFiled) {
                                    "Showing $unsortedEligibleCount unsorted + $filedEligibleCount already-filed"
                                } else {
                                    "Showing $unsortedEligibleCount unsorted apps needing a home"
                                },
                                color = blackoutStyle.textMutedColor,
                                fontSize = 10.sp
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = blackoutStyle.textMutedColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Search Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CutCornerShape(8.dp))
                            .background(blackoutStyle.bgColor)
                            .border(1.dp, blackoutStyle.textMutedColor.copy(alpha = 0.35f), CutCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search apps, notes, or aliases...",
                                    color = blackoutStyle.textMutedColor.copy(alpha = 0.65f),
                                    fontSize = 12.sp
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = blackoutStyle.textPrimaryColor, fontSize = 12.sp),
                                cursorBrush = SolidColor(blackoutStyle.accentColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("folder_add_apps_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = blackoutStyle.textMutedColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Scope & Action Mode Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Unsorted-only vs Include already-filed toggle
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(6.dp))
                                .background(
                                    if (includeAlreadyFiled) blackoutStyle.accentColor.copy(alpha = 0.2f)
                                    else blackoutStyle.bgColor
                                )
                                .border(
                                    1.dp,
                                    if (includeAlreadyFiled) blackoutStyle.accentColor
                                    else blackoutStyle.textMutedColor.copy(alpha = 0.35f),
                                    CutCornerShape(6.dp)
                                )
                                .clickable { includeAlreadyFiled = !includeAlreadyFiled }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("folder_add_apps_include_filed_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (includeAlreadyFiled) "FILED INCLUDED ($filedEligibleCount)" else "UNSORTED ONLY ($unsortedEligibleCount)",
                                color = if (includeAlreadyFiled) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Move vs Link toggle
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(6.dp))
                                .background(
                                    if (linkInsteadOfMove) blackoutStyle.accentColor.copy(alpha = 0.2f)
                                    else blackoutStyle.bgColor
                                )
                                .border(
                                    1.dp,
                                    if (linkInsteadOfMove) blackoutStyle.accentColor
                                    else blackoutStyle.textMutedColor.copy(alpha = 0.35f),
                                    CutCornerShape(6.dp)
                                )
                                .clickable { linkInsteadOfMove = !linkInsteadOfMove }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("folder_add_apps_mode_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (linkInsteadOfMove) Icons.Default.Link else Icons.Default.DriveFileMove,
                                    contentDescription = null,
                                    tint = if (linkInsteadOfMove) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (linkInsteadOfMove) "LINK" else "MOVE",
                                    color = blackoutStyle.textPrimaryColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Helper text + Select Visible / Clear row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (linkInsteadOfMove) {
                                "Link keeps each app's existing folder."
                            } else {
                                "Move files selected apps here & shrinks Unsorted."
                            },
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (candidates.isNotEmpty()) {
                            val allVisibleSelected = candidates.all { it.componentKey in selectedKeys }
                            Text(
                                text = if (allVisibleSelected) "CLEAR" else "SELECT ALL",
                                color = blackoutStyle.accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        selectedKeys = if (allVisibleSelected) {
                                            selectedKeys - candidates.map { it.componentKey }.toSet()
                                        } else {
                                            selectedKeys + candidates.map { it.componentKey }
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("folder_add_apps_select_all")
                            )
                        }
                    }

                    // Candidate List
                    if (candidates.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (!includeAlreadyFiled && filedEligibleCount > 0) {
                                        "No unsorted apps match."
                                    } else {
                                        "No apps available to add."
                                    },
                                    color = blackoutStyle.textMutedColor,
                                    fontSize = 12.sp
                                )
                                if (!includeAlreadyFiled && filedEligibleCount > 0) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Tap UNSORTED ONLY above to include $filedEligibleCount already-filed apps.",
                                        color = blackoutStyle.accentColor,
                                        fontSize = 10.sp,
                                        modifier = Modifier.clickable { includeAlreadyFiled = true }
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(max = 360.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(candidates, key = { it.componentKey }) { app ->
                                val isChecked = app.componentKey in selectedKeys
                                val locationLabel = when {
                                    app.folderId == null && !app.isEvictedFromMainDrawer -> "Unsorted"
                                    else -> "In: ${foldersById[app.folderId]?.name ?: "Filed"}"
                                }
                                AddAppPickerRow(
                                    app = app,
                                    locationLabel = locationLabel,
                                    isUnsorted = app.folderId == null && !app.isEvictedFromMainDrawer,
                                    isChecked = isChecked,
                                    onToggle = {
                                        selectedKeys = if (isChecked) {
                                            selectedKeys - app.componentKey
                                        } else {
                                            selectedKeys + app.componentKey
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Footer Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Cancel", color = blackoutStyle.textMutedColor, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onConfirmAdd(selectedKeys.toList(), linkInsteadOfMove)
                                onDismiss()
                            },
                            enabled = selectedKeys.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = blackoutStyle.accentColor,
                                disabledContainerColor = blackoutStyle.textMutedColor.copy(alpha = 0.25f)
                            ),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("folder_add_apps_confirm_button")
                        ) {
                            val verb = if (linkInsteadOfMove) "LINK" else "ADD"
                            Text(
                                text = if (selectedKeys.isEmpty()) "$verb APPS" else "$verb ${selectedKeys.size} APPS",
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddAppPickerRow(
    app: AppEntry,
    locationLabel: String,
    isUnsorted: Boolean,
    isChecked: Boolean,
    onToggle: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val context = LocalContext.current
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }
    val styleSig = if (iconCache != null) {
        iconCache.styleSignature.collectAsState().value
    } else {
        ""
    }
    var iconBitmap by remember(app.componentKey, app.customIconUri, app.customPackIconSpec, app.customIconShape, styleSig) {
        mutableStateOf(iconCache?.getFromMemory(app))
    }

    LaunchedEffect(app.componentKey, app.customIconUri, app.customPackIconSpec, app.customIconShape, styleSig) {
        val loaded = withContext(Dispatchers.IO) { iconCache?.getOrLoadIcon(app) }
        iconBitmap = loaded
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(8.dp))
            .background(
                if (isChecked) blackoutStyle.accentColor.copy(alpha = 0.16f)
                else blackoutStyle.bgColor.copy(alpha = 0.7f)
            )
            .border(
                1.dp,
                if (isChecked) blackoutStyle.accentColor.copy(alpha = 0.8f)
                else blackoutStyle.textMutedColor.copy(alpha = 0.2f),
                CutCornerShape(8.dp)
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap!!.asImageBitmap(),
                contentDescription = app.customLabel ?: app.label,
                modifier = Modifier.size(34.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CutCornerShape(6.dp))
                    .background(blackoutStyle.surfaceColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (app.customLabel ?: app.label).take(1).uppercase(),
                    color = blackoutStyle.accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.customLabel ?: app.label,
                color = blackoutStyle.textPrimaryColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = locationLabel,
                color = if (isUnsorted) blackoutStyle.accentColor.copy(alpha = 0.9f) else blackoutStyle.textMutedColor,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = if (isChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
            contentDescription = if (isChecked) "Selected" else "Not selected",
            tint = if (isChecked) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
            modifier = Modifier.size(20.dp)
        )
    }
}
