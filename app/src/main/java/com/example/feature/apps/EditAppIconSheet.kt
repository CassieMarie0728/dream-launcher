package com.example.feature.apps

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.core.icons.InstalledIconPack
import com.example.core.theme.IconShapeMask
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun EditAppIconSheet(
    app: AppEntry,
    installedIconPacks: List<InstalledIconPack>,
    onSave: (
        customLabel: String?,
        customIconUri: String?,
        customPackIconSpec: String?,
        customIconShape: String?
    ) -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenFullInspector: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val style = LocalBlackoutStyle.current
    val scope = rememberCoroutineScope()
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }

    var customLabel by remember(app.componentKey) { mutableStateOf(app.customLabel ?: "") }
    var customIconUri by remember(app.componentKey) { mutableStateOf(app.customIconUri) }
    var customPackIconSpec by remember(app.componentKey) { mutableStateOf(app.customPackIconSpec) }
    var customIconShape by remember(app.componentKey) { mutableStateOf(app.customIconShape) }

    var showOverflowMenu by remember { mutableStateOf(false) }
    var browsingPack by remember { mutableStateOf<InstalledIconPack?>(null) }
    var packSearchQuery by remember { mutableStateOf("") }
    var packDrawables by remember { mutableStateOf<List<String>>(emptyList()) }

    val previewApp = remember(app, customIconUri, customPackIconSpec) {
        app.copy(
            customIconUri = customIconUri,
            customPackIconSpec = customPackIconSpec,
            customIconShape = null
        )
    }

    var basePreviewBitmap by remember(previewApp.componentKey, customIconUri, customPackIconSpec) {
        mutableStateOf<Bitmap?>(null)
    }

    LaunchedEffect(previewApp.componentKey, customIconUri, customPackIconSpec) {
        basePreviewBitmap = iconCache?.loadUnmaskedBaseIcon(previewApp)
    }

    val shapePreviews = remember(basePreviewBitmap) {
        val base = basePreviewBitmap
        if (base == null || iconCache == null) {
            emptyMap()
        } else {
            IconShapeMask.suggestionOrder.associateWith { mask ->
                if (mask == IconShapeMask.DEFAULT) base else iconCache.applyShapeMask(base, mask)
            }
        }
    }

    val activeShapeEnum = remember(customIconShape) {
        customIconShape?.let { IconShapeMask.fromName(it) } ?: IconShapeMask.DEFAULT
    }

    val heroBitmap = shapePreviews[activeShapeEnum] ?: basePreviewBitmap

    LaunchedEffect(browsingPack, packSearchQuery) {
        val pack = browsingPack
        packDrawables = if (pack != null && iconCache != null) {
            iconCache.searchPackDrawables(pack.packageName, packSearchQuery, limit = 150)
        } else {
            emptyList()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = iconCache?.saveCustomIconFromUri(app.componentKey, uri)
                if (savedPath != null) {
                    customIconUri = savedPath
                    customPackIconSpec = null
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(style.bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("edit_app_icon_sheet")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("edit_icon_close_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = style.textPrimaryColor
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (app.webUrl == null) {
                        IconButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${app.packageName}"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.onFailure {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://play.google.com/store/apps/details?id=${app.packageName}")
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.testTag("edit_icon_store_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shop,
                                contentDescription = "View in Play Store",
                                tint = style.textMutedColor
                            )
                        }
                        IconButton(
                            onClick = onOpenAppInfo,
                            modifier = Modifier.testTag("edit_icon_info_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "App info",
                                tint = style.textMutedColor
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("edit_icon_overflow_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = style.textMutedColor
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            modifier = Modifier.background(style.surfaceColor)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Reset icon & label", color = style.textPrimaryColor) },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = style.accentColor)
                                },
                                onClick = {
                                    customLabel = ""
                                    customIconUri = null
                                    customPackIconSpec = null
                                    customIconShape = null
                                    showOverflowMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Open full App Inspector", color = style.textPrimaryColor) },
                                leadingIcon = {
                                    Icon(Icons.Default.Tune, contentDescription = null, tint = style.accentColor)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenFullInspector()
                                }
                            )
                        }
                    }
                }
            }

            // Scrollable Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Hero live preview icon
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CutCornerShape(14.dp))
                        .background(style.surfaceColor.copy(alpha = 0.55f))
                        .border(1.dp, GunmetalGray.copy(alpha = 0.45f), CutCornerShape(14.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (heroBitmap != null) {
                        Image(
                            bitmap = heroBitmap.asImageBitmap(),
                            contentDescription = customLabel.ifBlank { app.label },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Editable app label with underline
                Column(
                    modifier = Modifier.fillMaxWidth(0.72f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BasicTextField(
                        value = customLabel,
                        onValueChange = { customLabel = it },
                        singleLine = true,
                        cursorBrush = SolidColor(style.accentColor),
                        textStyle = TextStyle(
                            color = style.textPrimaryColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            fontFamily = style.labelFontFamily
                        ),
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (customLabel.isEmpty()) {
                                    Text(
                                        text = app.label,
                                        color = style.textMutedColor.copy(alpha = 0.85f),
                                        fontSize = 16.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_icon_label_input")
                    )
                    HorizontalDivider(color = style.accentColor.copy(alpha = 0.85f), thickness = 1.5.dp)
                }

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = GunmetalGray.copy(alpha = 0.45f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(16.dp))

                // Icon suggestions section (4-column shape grid)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Icon suggestions",
                        color = style.accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = style.titleFontFamily
                    )
                    Text(
                        text = if (customIconShape == null) "Global shape" else activeShapeEnum.label,
                        color = style.textMutedColor,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                val suggestionRows = remember { IconShapeMask.suggestionOrder.chunked(4) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    suggestionRows.forEach { rowShapes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowShapes.forEach { mask ->
                                val isSelected = if (mask == IconShapeMask.DEFAULT) {
                                    customIconShape == null || customIconShape == IconShapeMask.DEFAULT.name
                                } else {
                                    customIconShape == mask.name
                                }
                                val preview = shapePreviews[mask]
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CutCornerShape(10.dp))
                                        .background(
                                            if (isSelected) style.accentColor.copy(alpha = 0.16f)
                                            else Color.Transparent
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 0.dp,
                                            color = if (isSelected) style.accentColor else Color.Transparent,
                                            shape = CutCornerShape(10.dp)
                                        )
                                        .clickable {
                                            customIconShape = if (mask == IconShapeMask.DEFAULT) {
                                                IconShapeMask.DEFAULT.name
                                            } else {
                                                mask.name
                                            }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .testTag("shape_suggestion_${mask.name.lowercase()}"),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier.size(52.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (preview != null) {
                                            Image(
                                                bitmap = preview.asImageBitmap(),
                                                contentDescription = mask.label,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(style.surfaceColor)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = mask.label,
                                        color = if (isSelected) style.textPrimaryColor else style.textMutedColor,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 13.sp
                                    )
                                }
                            }
                            repeat(4 - rowShapes.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
                HorizontalDivider(color = GunmetalGray.copy(alpha = 0.45f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(16.dp))

                // Pick custom icon section (4-column source grid)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pick custom icon",
                        color = style.accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = style.titleFontFamily
                    )
                    if (!customIconUri.isNullOrBlank() || !customPackIconSpec.isNullOrBlank()) {
                        Text(
                            text = "Reset icon",
                            color = style.textMutedColor,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clickable {
                                    customIconUri = null
                                    customPackIconSpec = null
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                data class IconSourceTile(
                    val key: String,
                    val label: String,
                    val pack: InstalledIconPack? = null,
                    val kind: String // PHOTOS, PACK, INSPECTOR
                )

                val sources = remember(installedIconPacks) {
                    buildList {
                        installedIconPacks.forEach { pack ->
                            add(IconSourceTile(key = "pack_${pack.packageName}", label = pack.label, pack = pack, kind = "PACK"))
                        }
                        add(IconSourceTile(key = "photos", label = "My photos", kind = "PHOTOS"))
                        add(IconSourceTile(key = "inspector", label = "App Inspector", kind = "INSPECTOR"))
                    }
                }

                val sourceRows = remember(sources) { sources.chunked(4) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    sourceRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { source ->
                                var packIconBmp by remember(source.key) { mutableStateOf<Bitmap?>(null) }
                                if (source.pack != null) {
                                    LaunchedEffect(source.pack.packageName) {
                                        packIconBmp = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val drawable = context.packageManager.getApplicationIcon(source.pack.packageName)
                                                iconCache?.convertDrawableToBitmap(drawable)
                                            }.getOrNull()
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CutCornerShape(10.dp))
                                        .clickable {
                                            when (source.kind) {
                                                "PHOTOS" -> photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                                "PACK" -> {
                                                    packSearchQuery = ""
                                                    browsingPack = source.pack
                                                }
                                                "INSPECTOR" -> onOpenFullInspector()
                                            }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .testTag("custom_icon_source_${source.kind.lowercase()}"),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CutCornerShape(10.dp))
                                            .background(style.surfaceColor)
                                            .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            packIconBmp != null -> Image(
                                                bitmap = packIconBmp!!.asImageBitmap(),
                                                contentDescription = source.label,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(4.dp)
                                            )
                                            source.kind == "PHOTOS" -> Icon(
                                                imageVector = Icons.Default.PhotoLibrary,
                                                contentDescription = "My photos",
                                                tint = style.accentColor,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            source.kind == "PACK" -> Icon(
                                                imageVector = Icons.Default.Style,
                                                contentDescription = source.label,
                                                tint = style.accentColor,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            else -> Icon(
                                                imageVector = Icons.Default.Tune,
                                                contentDescription = "App Inspector",
                                                tint = style.textPrimaryColor,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = source.label,
                                        color = style.textPrimaryColor,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 13.sp
                                    )
                                }
                            }
                            repeat(4 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Sticky Bottom Save / Cancel Bar
            Surface(
                color = style.surfaceColor,
                border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CutCornerShape(8.dp),
                        border = BorderStroke(1.dp, GunmetalGray),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_icon_cancel_button")
                    ) {
                        Text("CANCEL", color = style.textMutedColor, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onSave(
                                customLabel.trim().takeIf { it.isNotEmpty() },
                                customIconUri,
                                customPackIconSpec,
                                customIconShape
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = style.accentColor),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_icon_save_button")
                    ) {
                        Text("SAVE", color = Color.White, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        // Modal Icon Pack Drawable Browser
        val activePack = browsingPack
        if (activePack != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .clickable { browsingPack = null },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    color = style.surfaceColor,
                    shape = CutCornerShape(topStart = 18.dp, topEnd = 18.dp),
                    border = BorderStroke(1.dp, style.accentColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activePack.label.uppercase(),
                                color = style.textPrimaryColor,
                                fontFamily = style.titleFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { browsingPack = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Close pack browser", tint = style.textMutedColor)
                            }
                        }

                        OutlinedTextField(
                            value = packSearchQuery,
                            onValueChange = { packSearchQuery = it },
                            placeholder = { Text("Filter icons...", color = style.textMutedColor.copy(alpha = 0.6f)) },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = style.accentColor)
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = style.textPrimaryColor,
                                unfocusedTextColor = style.textPrimaryColor,
                                focusedBorderColor = style.accentColor,
                                unfocusedBorderColor = GunmetalGray
                            ),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (packDrawables.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No matching icons found.", color = style.textMutedColor, fontSize = 12.sp)
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(5),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                                    .clip(CutCornerShape(10.dp))
                                    .background(style.bgColor)
                                    .padding(8.dp)
                            ) {
                                items(packDrawables) { drawableName ->
                                    val spec = "${activePack.packageName}::$drawableName"
                                    val isPicked = customPackIconSpec == spec
                                    var bmp by remember(spec) { mutableStateOf<Bitmap?>(null) }
                                    LaunchedEffect(spec) {
                                        bmp = iconCache?.loadPackIconBitmap(spec)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CutCornerShape(8.dp))
                                            .background(if (isPicked) style.accentColor.copy(alpha = 0.25f) else Color.Transparent)
                                            .border(
                                                1.dp,
                                                if (isPicked) style.accentColor else GunmetalGray.copy(alpha = 0.35f),
                                                CutCornerShape(8.dp)
                                            )
                                            .clickable {
                                                customPackIconSpec = spec
                                                customIconUri = null
                                                browsingPack = null
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp!!.asImageBitmap(),
                                                contentDescription = drawableName,
                                                modifier = Modifier.size(36.dp)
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
    }
}

@Composable
fun AppUsageQuickDialog(
    app: AppEntry,
    onOpenAppInfo: () -> Unit,
    onOpenEditIcon: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val style = LocalBlackoutStyle.current
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }
    var iconBmp by remember(app.componentKey, app.customIconUri, app.customPackIconSpec, app.customIconShape) {
        mutableStateOf(iconCache?.getFromMemory(app))
    }
    LaunchedEffect(app.componentKey, app.customIconUri, app.customPackIconSpec, app.customIconShape) {
        iconBmp = iconCache?.getOrLoadIcon(app)
    }

    val lastLaunchedLabel = remember(app.lastLaunchedAt) {
        if (app.lastLaunchedAt <= 0L) "Never launched yet"
        else DateUtils.getRelativeTimeSpanString(
            app.lastLaunchedAt,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }

    val installedLabel = remember(app.lastInstalledAt) {
        if (app.lastInstalledAt <= 0L) "Unknown"
        else DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(app.lastInstalledAt))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(onClick = onDismiss)
            .testTag("app_usage_dialog"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = style.surfaceColor,
            shape = CutCornerShape(16.dp),
            border = BorderStroke(1.dp, style.accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        if (iconBmp != null) {
                            Image(
                                bitmap = iconBmp!!.asImageBitmap(),
                                contentDescription = app.customLabel ?: app.label,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = (app.customLabel ?: app.label).uppercase(),
                            color = style.textPrimaryColor,
                            fontFamily = style.titleFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.webUrl ?: app.packageName,
                            color = style.textMutedColor,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = GunmetalGray.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.height(14.dp))

                UsageStatRow(label = "TOTAL LAUNCHES", value = "${app.usageCount}")
                UsageStatRow(label = "LAST LAUNCHED", value = lastLaunchedLabel)
                UsageStatRow(label = "INSTALLED", value = installedLabel)
                UsageStatRow(
                    label = "DRAWER STATUS",
                    value = if (app.isEvictedFromMainDrawer) "Sorted in folder" else "Unsorted inbox"
                )
                if (!app.customIconShape.isNullOrBlank()) {
                    UsageStatRow(
                        label = "ICON SHAPE",
                        value = IconShapeMask.fromName(app.customIconShape).label
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (app.webUrl == null) {
                        OutlinedButton(
                            onClick = onOpenAppInfo,
                            shape = CutCornerShape(8.dp),
                            border = BorderStroke(1.dp, GunmetalGray),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("APP INFO", color = style.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = onOpenEditIcon,
                        colors = ButtonDefaults.buttonColors(containerColor = style.accentColor),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("EDIT ICON", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageStatRow(label: String, value: String) {
    val style = LocalBlackoutStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = style.textMutedColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
        Text(
            text = value,
            color = style.textPrimaryColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
