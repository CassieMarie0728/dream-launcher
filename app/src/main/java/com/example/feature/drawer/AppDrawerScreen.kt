package com.example.feature.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.feature.home.components.AppIconItem
import com.example.feature.home.components.FolderIconItem
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.VoidBlack

enum class DrawerTab {
    UNSORTED,
    ALL,
    FOLDERS
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    unsortedApps: List<AppEntry>,
    allApps: List<AppEntry>,
    folders: List<FolderEntity>,
    folderAppsMap: Map<String, List<AppEntry>>,
    onAppClick: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
    onFolderLongClick: (FolderEntity) -> Unit,
    onMoveAppsToFolder: (keys: List<String>, folderId: String) -> Unit,
    onEvictAppsBackToUnsorted: (keys: List<String>) -> Unit,
    onCreateFolderAndMove: (keys: List<String>, folderName: String) -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(DrawerTab.UNSORTED) }
    var searchQuery by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val selectedKeys = remember { mutableStateListOf<String>() }
    var showFolderPickerDialog by remember { mutableStateOf(false) }

    // Intercept back button to close selection or drawer
    BackHandler {
        if (selectedKeys.isNotEmpty()) {
            selectedKeys.clear()
        } else if (searchQuery.isNotEmpty()) {
            searchQuery = ""
        } else {
            onCloseDrawer()
        }
    }

    val filteredApps by remember(activeTab, unsortedApps, allApps, searchQuery) {
        derivedStateOf {
            val source = if (activeTab == DrawerTab.UNSORTED) unsortedApps else allApps
            if (searchQuery.isBlank()) {
                source
            } else {
                val q = searchQuery.trim().lowercase()
                source.filter { it.labelLower.contains(q) || (it.customLabel?.lowercase()?.contains(q) == true) }
            }
        }
    }

    val filteredFolders by remember(folders, searchQuery) {
        derivedStateOf {
            if (searchQuery.isBlank()) {
                folders
            } else {
                val q = searchQuery.trim().lowercase()
                folders.filter { it.name.lowercase().contains(q) }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
            .statusBarsPadding()
            .testTag("app_drawer_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: Close / Search / Stats
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (selectedKeys.isNotEmpty()) selectedKeys.clear()
                        else onCloseDrawer()
                    },
                    modifier = Modifier.testTag("drawer_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = GhostSkinWhite
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search ${allApps.size} apps & PWAs...",
                            color = AftermathAsh.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = BloodOathRed
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = AftermathAsh
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = GhostSkinWhite,
                        unfocusedTextColor = GhostSkinWhite,
                        focusedBorderColor = BloodOathRed,
                        unfocusedBorderColor = GunmetalGray.copy(alpha = 0.6f),
                        focusedContainerColor = DarkTitaniumSurface,
                        unfocusedContainerColor = DarkTitaniumSurface.copy(alpha = 0.8f)
                    ),
                    shape = CutCornerShape(8.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("drawer_search_input")
                )
            }

            // Segmented Tab Selector with Live Eviction Count
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(CutCornerShape(8.dp))
                    .background(DarkTitaniumSurface)
                    .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(8.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DrawerTabButton(
                    title = "UNSORTED (${unsortedApps.size})",
                    isSelected = activeTab == DrawerTab.UNSORTED,
                    onClick = { activeTab = DrawerTab.UNSORTED },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(4.dp))

                DrawerTabButton(
                    title = "ALL (${allApps.size})",
                    isSelected = activeTab == DrawerTab.ALL,
                    onClick = { activeTab = DrawerTab.ALL },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(4.dp))

                DrawerTabButton(
                    title = "FOLDERS (${folders.size})",
                    isSelected = activeTab == DrawerTab.FOLDERS,
                    onClick = { activeTab = DrawerTab.FOLDERS },
                    modifier = Modifier.weight(1f)
                )
            }

            // Main Content Grid
            if (activeTab == DrawerTab.FOLDERS) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 90.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    items(
                        items = filteredFolders,
                        key = { it.folderId }
                    ) { folder ->
                        val appsInFolder = folderAppsMap[folder.folderId] ?: emptyList()
                        FolderIconItem(
                            folder = folder,
                            appsInside = appsInFolder,
                            iconSizeDp = 64f,
                            labelSizeSp = 12f,
                            showLabel = true,
                            onClick = { onFolderClick(folder) },
                            onLongClick = { onFolderLongClick(folder) }
                        )
                    }

                    // Create new folder card
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(94.dp)
                                .clip(CutCornerShape(12.dp))
                                .background(DarkTitaniumSurface.copy(alpha = 0.5f))
                                .border(1.dp, BloodOathRed.copy(alpha = 0.4f), CutCornerShape(12.dp))
                                .clickable {
                                    showFolderPickerDialog = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.CreateNewFolder,
                                    contentDescription = "New Folder",
                                    tint = BloodOathRed,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "+ NEW FOLDER",
                                    color = GhostSkinWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                // Apps Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 90.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    items(
                        items = filteredApps,
                        key = { it.componentKey },
                        contentType = { "app_icon" }
                    ) { app ->
                        val isSelected = selectedKeys.contains(app.componentKey)

                        Box(
                            modifier = Modifier
                                .height(88.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) BloodOathRed.copy(alpha = 0.25f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.dp,
                                    color = if (isSelected) BloodOathRed else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                        ) {
                            AppIconItem(
                                app = app,
                                iconSizeDp = 50f,
                                labelSizeSp = 11f,
                                showLabel = true,
                                onClick = {
                                    if (selectedKeys.isNotEmpty()) {
                                        if (isSelected) selectedKeys.remove(app.componentKey)
                                        else selectedKeys.add(app.componentKey)
                                    } else {
                                        onAppClick(app)
                                    }
                                },
                                onLongClick = {
                                    if (selectedKeys.isEmpty()) {
                                        selectedKeys.add(app.componentKey)
                                    } else {
                                        onAppLongClick(app)
                                    }
                                }
                            )

                            // Checkmark badge in multi-select mode
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(18.dp)
                                        .background(BloodOathRed, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = GhostSkinWhite,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bulk Selection Action Bar pinned to bottom
        AnimatedVisibility(
            visible = selectedKeys.isNotEmpty(),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = DarkTitaniumSurface,
                shape = CutCornerShape(topStart = 16.dp, topEnd = 16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${selectedKeys.size} APPS SELECTED",
                            color = GhostSkinWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                        Row {
                            Text(
                                text = "Select All",
                                color = AftermathAsh,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clickable {
                                        selectedKeys.clear()
                                        selectedKeys.addAll(filteredApps.map { it.componentKey })
                                    }
                                    .padding(end = 12.dp, top = 2.dp)
                            )
                            Text(
                                text = "Clear",
                                color = AftermathAsh,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clickable { selectedKeys.clear() }
                                    .padding(top = 2.dp)
                            )
                        }
                    }

                    Row {
                        Button(
                            onClick = { showFolderPickerDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier.testTag("bulk_move_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DriveFileMove,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("MOVE TO FOLDER", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Folder Picker Modal Dialog
        if (showFolderPickerDialog) {
            FolderPickerModal(
                folders = folders,
                targetKeys = selectedKeys.toList(),
                onSelectFolder = { folderId ->
                    onMoveAppsToFolder(selectedKeys.toList(), folderId)
                    selectedKeys.clear()
                    showFolderPickerDialog = false
                },
                onCreateNewFolder = { name ->
                    onCreateFolderAndMove(selectedKeys.toList(), name)
                    selectedKeys.clear()
                    showFolderPickerDialog = false
                },
                onDismiss = { showFolderPickerDialog = false }
            )
        }
    }
}

@Composable
private fun DrawerTabButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CutCornerShape(6.dp))
            .background(
                if (isSelected) BloodOathRed.copy(alpha = 0.25f)
                else Color.Transparent
            )
            .border(
                width = if (isSelected) 1.dp else 0.dp,
                color = if (isSelected) BloodOathRed else Color.Transparent,
                shape = CutCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) GhostSkinWhite else AftermathAsh,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FolderPickerModal(
    folders: List<FolderEntity>,
    targetKeys: List<String>,
    onSelectFolder: (folderId: String) -> Unit,
    onCreateNewFolder: (folderName: String) -> Unit,
    onDismiss: () -> Unit
) {
    var newFolderName by remember { mutableStateOf("") }
    var isCreatingNew by remember { mutableStateOf(folders.isEmpty()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = DarkTitaniumSurface,
            shape = CutCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clickable(enabled = false) {}
                .padding(2.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "MOVE ${targetKeys.size} APPS TO FOLDER",
                    color = GhostSkinWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Selected apps will be evicted from the Unsorted drawer view immediately.",
                    color = AftermathAsh,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                if (isCreatingNew) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        placeholder = { Text("Enter folder name...", color = AftermathAsh) },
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (folders.isNotEmpty()) {
                            Button(
                                onClick = { isCreatingNew = false },
                                colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                                shape = CutCornerShape(8.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Text("Back to Folders")
                            }
                        }

                        Button(
                            onClick = {
                                if (newFolderName.isNotBlank()) {
                                    onCreateNewFolder(newFolderName.trim())
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                            shape = CutCornerShape(8.dp)
                        ) {
                            Text("CREATE & MOVE")
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        folders.forEach { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(CutCornerShape(8.dp))
                                    .background(Color(0xFF0F1113))
                                    .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(8.dp))
                                    .clickable { onSelectFolder(folder.folderId) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = BloodOathRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = folder.name,
                                    color = GhostSkinWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { isCreatingNew = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                            shape = CutCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+ New Folder")
                        }

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            shape = CutCornerShape(8.dp)
                        ) {
                            Text("Cancel", color = AftermathAsh)
                        }
                    }
                }
            }
        }
    }
}
