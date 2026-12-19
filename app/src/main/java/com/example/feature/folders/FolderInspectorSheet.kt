package com.example.feature.folders

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.icons.InstalledIconPack
import com.example.feature.home.components.FolderIconItem
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderInspectorSheet(
    folder: FolderEntity,
    allFolders: List<FolderEntity>,
    appsInside: List<AppEntry>,
    installedIconPacks: List<InstalledIconPack>,
    onSave: (FolderEntity) -> Unit,
    onCreateIndependentCopy: (FolderEntity) -> Unit,
    onDelete: (FolderEntity) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val blackoutStyle = LocalBlackoutStyle.current
    val scope = rememberCoroutineScope()
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }

    var name by remember(folder.folderId) { mutableStateOf(folder.name) }
    var shapeStyle by remember(folder.folderId) { mutableStateOf(folder.shapeStyle) }
    var badgeStyle by remember(folder.folderId) { mutableStateOf(folder.badgeStyle) }
    var accentColorHex by remember(folder.folderId) { mutableStateOf(folder.accentColorHex) }
    var backgroundColorHex by remember(folder.folderId) { mutableStateOf(folder.backgroundColorHex) }
    var bgOpacity by remember(folder.folderId) { mutableFloatStateOf(folder.bgOpacity) }
    var blurEnabled by remember(folder.folderId) { mutableStateOf(folder.blurEnabled) }
    var innerColumns by remember(folder.folderId) { mutableIntStateOf(folder.innerColumns) }
    var showLabelsInside by remember(folder.folderId) { mutableStateOf(folder.showLabelsInside) }
    var coverMode by remember(folder.folderId) { mutableStateOf(folder.coverMode) }
    var coverSymbol by remember(folder.folderId) { mutableStateOf(folder.coverSymbol ?: "FOLDER") }
    var coverIconUri by remember(folder.folderId) { mutableStateOf(folder.coverIconUri) }
    var coverPackIconName by remember(folder.folderId) { mutableStateOf(folder.coverPackIconName) }
    var cornerRadiusDp by remember(folder.folderId) { mutableFloatStateOf(folder.cornerRadiusDp) }
    var openingStyle by remember(folder.folderId) { mutableStateOf(folder.openingStyle) }
    var sortMode by remember(folder.folderId) { mutableStateOf(folder.sortMode) }
    var parentFolderId by remember(folder.folderId) { mutableStateOf(folder.parentFolderId) }
    var isLocked by remember(folder.folderId) { mutableStateOf(folder.isLocked) }

    var selectedPackPkg by remember(folder.folderId) {
        mutableStateOf(
            folder.coverPackIconName?.substringBefore("::")?.takeIf { it.isNotBlank() }
                ?: installedIconPacks.firstOrNull()?.packageName
        )
    }
    var packDrawables by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(coverMode, selectedPackPkg) {
        if (coverMode == FolderCoverMode.ICON_PACK.id && !selectedPackPkg.isNullOrBlank()) {
            packDrawables = iconCache?.listPackDrawables(selectedPackPkg!!, limit = 120).orEmpty()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = iconCache?.saveFolderCoverFromUri(folder.folderId, uri)
                if (savedPath != null) {
                    coverIconUri = savedPath
                    coverMode = FolderCoverMode.CUSTOM_IMAGE.id
                }
            }
        }
    }

    val draftFolder = folder.copy(
        name = name.trim().ifBlank { folder.name },
        shapeStyle = shapeStyle,
        badgeStyle = badgeStyle,
        accentColorHex = accentColorHex,
        backgroundColorHex = backgroundColorHex,
        bgOpacity = bgOpacity,
        blurEnabled = blurEnabled,
        innerColumns = innerColumns,
        showLabelsInside = showLabelsInside,
        coverMode = coverMode,
        coverSymbol = coverSymbol,
        coverIconUri = coverIconUri,
        coverPackIconName = coverPackIconName,
        cornerRadiusDp = cornerRadiusDp,
        openingStyle = openingStyle,
        sortMode = sortMode,
        parentFolderId = parentFolderId,
        isLocked = isLocked
    )

    val validParents = remember(allFolders, folder.folderId) {
        allFolders.filter { candidate ->
            !FolderCoverCatalog.wouldCreateCycle(folder.folderId, candidate.folderId, allFolders)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .testTag("folder_inspector_sheet"),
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
                        color = blackoutStyle.textPrimaryColor,
                        fontFamily = blackoutStyle.titleFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = blackoutStyle.textMutedColor)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Live Interactive Preview Tile
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp)
                        .clip(CutCornerShape(12.dp))
                        .background(blackoutStyle.bgColor)
                        .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.size(width = 96.dp, height = 96.dp)) {
                        FolderIconItem(
                            folder = draftFolder,
                            appsInside = appsInside,
                            iconSizeDp = 58f,
                            labelSizeSp = 11f,
                            showLabel = true,
                            onClick = {},
                            onLongClick = {}
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Name field
                InspectorLabel("FOLDER LABEL")
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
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

                Spacer(modifier = Modifier.height(16.dp))

                // Cover Mode
                InspectorLabel("COVER ARTWORK MODE")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FolderCoverMode.entries.forEach { mode ->
                        val isSelected = coverMode.equals(mode.id, ignoreCase = true)
                        InspectorChip(
                            label = mode.label,
                            isSelected = isSelected,
                            onClick = { coverMode = mode.id }
                        )
                    }
                }

                // Cover Mode Extra Controls
                when (FolderCoverMode.fromId(coverMode)) {
                    FolderCoverMode.SYMBOL -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        InspectorLabel("CHOOSE TACTICAL SYMBOL")
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FolderCoverCatalog.symbols.forEach { sym ->
                                val selected = coverSymbol.equals(sym.id, ignoreCase = true)
                                val accent = parseHexColor(accentColorHex, blackoutStyle.accentColor)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(44.dp)
                                        .clip(CutCornerShape(6.dp))
                                        .background(if (selected) accent.copy(alpha = 0.28f) else blackoutStyle.bgColor)
                                        .border(1.dp, if (selected) accent else GunmetalGray.copy(alpha = 0.5f), CutCornerShape(6.dp))
                                        .clickable { coverSymbol = sym.id },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = sym.icon,
                                        contentDescription = sym.label,
                                        tint = if (selected) accent else blackoutStyle.textPrimaryColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    FolderCoverMode.CUSTOM_IMAGE -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                                shape = CutCornerShape(8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PICK COVER IMAGE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            if (!coverIconUri.isNullOrBlank()) {
                                Button(
                                    onClick = {
                                        coverIconUri = null
                                        coverMode = FolderCoverMode.GRID_2X2.id
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                                    shape = CutCornerShape(8.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("RESET", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    FolderCoverMode.ICON_PACK -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        if (installedIconPacks.isEmpty()) {
                            Text(
                                text = "No third-party icon packs detected on device.",
                                color = blackoutStyle.textMutedColor,
                                fontSize = 11.sp
                            )
                        } else {
                            InspectorLabel("SELECT ICON PACK")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                installedIconPacks.forEach { pack ->
                                    InspectorChip(
                                        label = pack.label,
                                        isSelected = selectedPackPkg == pack.packageName,
                                        onClick = { selectedPackPkg = pack.packageName }
                                    )
                                }
                            }
                            if (packDrawables.isNotEmpty() && selectedPackPkg != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(5),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(CutCornerShape(8.dp))
                                        .background(blackoutStyle.bgColor)
                                        .padding(8.dp)
                                ) {
                                    items(packDrawables) { drawableName ->
                                        val spec = "${selectedPackPkg!!}::$drawableName"
                                        val isPicked = coverPackIconName == spec
                                        var bmp by remember(spec) { mutableStateOf<Bitmap?>(null) }
                                        LaunchedEffect(spec) {
                                            bmp = iconCache?.loadPackIconBitmap(spec)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(44.dp)
                                                .clip(CutCornerShape(6.dp))
                                                .background(if (isPicked) blackoutStyle.accentColor.copy(alpha = 0.25f) else Color.Transparent)
                                                .border(1.dp, if (isPicked) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.3f), CutCornerShape(6.dp))
                                                .clickable { coverPackIconName = spec },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp!!.asImageBitmap(),
                                                    contentDescription = drawableName,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> Unit
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Shape Selector
                InspectorLabel("SHAPE STYLE")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("CUT_CORNER", "SQUIRCLE", "HEX", "CIRCLE").forEach { shape ->
                        val isSelected = shapeStyle.equals(shape, ignoreCase = true)
                        InspectorChip(
                            label = shape.replace("_", " "),
                            isSelected = isSelected,
                            onClick = { shapeStyle = shape },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Corner radius slider (meaningful for CUT_CORNER & SQUIRCLE)
                if (shapeStyle == "CUT_CORNER" || shapeStyle == "SQUIRCLE") {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("CORNER RADIUS", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("${cornerRadiusDp.toInt()} dp", color = blackoutStyle.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = cornerRadiusDp,
                        onValueChange = { cornerRadiusDp = it },
                        valueRange = 4f..28f,
                        colors = SliderDefaults.colors(
                            thumbColor = blackoutStyle.accentColor,
                            activeTrackColor = blackoutStyle.accentColor,
                            inactiveTrackColor = GunmetalGray
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Opening Style
                InspectorLabel("OPENING PRESENTATION")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FolderOpeningStyle.entries.forEach { style ->
                        InspectorChip(
                            label = style.label,
                            isSelected = openingStyle.equals(style.id, ignoreCase = true),
                            onClick = { openingStyle = style.id },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Sort Mode inside Folder
                InspectorLabel("DEFAULT APP ORDER")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FolderSortMode.entries.forEach { mode ->
                        InspectorChip(
                            label = if (mode == FolderSortMode.ALPHABETICAL) "Alphabetical (A–Z)" else "Manual Custom Order",
                            isSelected = sortMode.equals(mode.id, ignoreCase = true),
                            onClick = { sortMode = mode.id },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Background Surface Color Picker + Hex Field
                InspectorLabel("SURFACE BACKGROUND COLOR")
                ColorSwatchRow(
                    swatches = FolderCoverCatalog.backgroundSwatches,
                    selectedHex = backgroundColorHex,
                    onSelectHex = { backgroundColorHex = it }
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = backgroundColorHex,
                    onValueChange = { if (it.length <= 9) backgroundColorHex = it },
                    label = { Text("Custom BG Hex (#RRGGBB)", fontSize = 10.sp) },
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

                // Accent Color Picker + Hex Field
                InspectorLabel("ACCENT / BORDER COLOR")
                ColorSwatchRow(
                    swatches = FolderCoverCatalog.accentSwatches,
                    selectedHex = accentColorHex,
                    onSelectHex = { accentColorHex = it }
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = accentColorHex,
                    onValueChange = { if (it.length <= 9) accentColorHex = it },
                    label = { Text("Custom Accent Hex (#RRGGBB)", fontSize = 10.sp) },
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

                // Opacity slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("BACKGROUND OPACITY", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("${(bgOpacity * 100).toInt()}%", color = blackoutStyle.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = bgOpacity,
                    onValueChange = { bgOpacity = it },
                    valueRange = 0.25f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = blackoutStyle.accentColor,
                        activeTrackColor = blackoutStyle.accentColor,
                        inactiveTrackColor = GunmetalGray
                    )
                )

                // Glass / Acrylic Blur Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("GLASS / ACRYLIC BACKDROP", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Frosted edge sheen & blurred ambient glow", color = blackoutStyle.textMutedColor.copy(alpha = 0.65f), fontSize = 10.sp)
                    }
                    Switch(
                        checked = blurEnabled,
                        onCheckedChange = { blurEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = blackoutStyle.textPrimaryColor,
                            checkedTrackColor = blackoutStyle.accentColor,
                            uncheckedThumbColor = blackoutStyle.textMutedColor,
                            uncheckedTrackColor = GunmetalGray
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Badge Style
                InspectorLabel("BADGE STYLE")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("NONE", "DOT", "COUNT").forEach { badge ->
                        InspectorChip(
                            label = badge,
                            isSelected = badgeStyle.equals(badge, ignoreCase = true),
                            onClick = { badgeStyle = badge },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Inner columns
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("INNER COLUMNS", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("$innerColumns cols", color = blackoutStyle.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = innerColumns.toFloat(),
                    onValueChange = { innerColumns = it.toInt() },
                    valueRange = 3f..6f,
                    steps = 2,
                    colors = SliderDefaults.colors(
                        thumbColor = blackoutStyle.accentColor,
                        activeTrackColor = blackoutStyle.accentColor,
                        inactiveTrackColor = GunmetalGray
                    )
                )

                // Labels toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SHOW LABELS INSIDE", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = showLabelsInside,
                        onCheckedChange = { showLabelsInside = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = blackoutStyle.textPrimaryColor,
                            checkedTrackColor = blackoutStyle.accentColor,
                            uncheckedThumbColor = blackoutStyle.textMutedColor,
                            uncheckedTrackColor = GunmetalGray
                        )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("REQUIRE PIN TO OPEN FOLDER", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Locks opening this folder behind your Vault PIN", color = blackoutStyle.textMutedColor.copy(alpha = 0.65f), fontSize = 10.sp)
                    }
                    Switch(
                        checked = isLocked,
                        onCheckedChange = { isLocked = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = blackoutStyle.textPrimaryColor,
                            checkedTrackColor = blackoutStyle.accentColor,
                            uncheckedThumbColor = blackoutStyle.textMutedColor,
                            uncheckedTrackColor = GunmetalGray
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Parent Folder Nesting
                InspectorLabel("NESTED INSIDE PARENT FOLDER")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InspectorChip(
                        label = "Top-Level (None)",
                        isSelected = parentFolderId == null,
                        onClick = { parentFolderId = null }
                    )
                    validParents.forEach { candidate ->
                        InspectorChip(
                            label = candidate.name,
                            isSelected = parentFolderId == candidate.folderId,
                            onClick = { parentFolderId = candidate.folderId }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Make Independent Copy button
                Button(
                    onClick = {
                        onCreateIndependentCopy(draftFolder)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.bgColor),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GunmetalGray),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = blackoutStyle.textPrimaryColor, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("MAKE INDEPENDENT COPY (DIVERGE APPS)", color = blackoutStyle.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))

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
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor.copy(alpha = 0.16f)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor.copy(alpha = 0.55f)),
                        shape = CutCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = blackoutStyle.accentColor, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("DELETE FOLDER", color = blackoutStyle.accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            onSave(draftFolder)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(8.dp)
                    ) {
                        Text("SAVE CHANGES", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorLabel(text: String) {
    val blackoutStyle = LocalBlackoutStyle.current
    Text(
        text = text,
        color = blackoutStyle.textMutedColor,
        fontFamily = blackoutStyle.labelFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun InspectorChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(6.dp))
            .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.bgColor)
            .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ColorSwatchRow(
    swatches: List<String>,
    selectedHex: String,
    onSelectHex: (String) -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        swatches.forEach { colorHex ->
            val c = parseHexColor(colorHex, blackoutStyle.accentColor)
            val isSelected = selectedHex.equals(colorHex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) blackoutStyle.textPrimaryColor else GunmetalGray,
                        shape = CircleShape
                    )
                    .clickable { onSelectHex(colorHex) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = if (colorHex.equals("#F5F5F5", true)) Color.Black else blackoutStyle.textPrimaryColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
