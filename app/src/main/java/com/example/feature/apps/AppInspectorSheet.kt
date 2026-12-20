package com.example.feature.apps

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import com.example.core.ai.AiAppExplanation
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.core.icons.InstalledIconPack
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.launch

private val BadgeColorSwatches = listOf(
    "#981518",
    "#D32F2F",
    "#FF9800",
    "#FFC107",
    "#4CAF50",
    "#00BCD4",
    "#7C4DFF",
    "#F5F5F5"
)

@Composable
fun AppInspectorSheet(
    app: AppEntry,
    installedIconPacks: List<InstalledIconPack> = emptyList(),
    onSave: (
        customLabel: String?,
        notes: String?,
        aliases: String?,
        customIconUri: String?,
        customPackIconSpec: String?,
        isFavorite: Boolean,
        customTags: String?,
        customBadgeColorHex: String?,
        isLocked: Boolean,
        preferFreeform: Boolean
    ) -> Unit,
    enableAiFeatures: Boolean = true,
    onExplainAppWithAi: ((AppEntry, (Result<AiAppExplanation>) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val blackoutStyle = LocalBlackoutStyle.current
    val scope = rememberCoroutineScope()
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }

    var customLabel by remember(app.componentKey) { mutableStateOf(app.customLabel ?: "") }
    var notes by remember(app.componentKey) { mutableStateOf(app.notes ?: "") }
    var aliases by remember(app.componentKey) { mutableStateOf(app.searchAliases ?: "") }
    var customTags by remember(app.componentKey) { mutableStateOf(app.customTags ?: "") }
    var customIconUri by remember(app.componentKey) { mutableStateOf(app.customIconUri) }
    var customPackIconSpec by remember(app.componentKey) { mutableStateOf(app.customPackIconSpec) }
    var isFavorite by remember(app.componentKey) { mutableStateOf(app.isFavorite) }
    var customBadgeColorHex by remember(app.componentKey) { mutableStateOf(app.customBadgeColorHex) }
    var isLocked by remember(app.componentKey) { mutableStateOf(app.isLocked) }
    var preferFreeform by remember(app.componentKey) { mutableStateOf(app.preferFreeform) }

    var isExplainingApp by remember(app.componentKey) { mutableStateOf(false) }
    var aiExplanationResult by remember(app.componentKey) { mutableStateOf<AiAppExplanation?>(null) }
    var aiExplanationError by remember(app.componentKey) { mutableStateOf<String?>(null) }

    var showPackBrowser by remember(app.componentKey) {
        mutableStateOf(!app.customPackIconSpec.isNullOrBlank())
    }
    var selectedPackPkg by remember(app.componentKey, installedIconPacks) {
        mutableStateOf(
            app.customPackIconSpec?.substringBefore("::")?.takeIf { it.isNotBlank() }
                ?: installedIconPacks.firstOrNull()?.packageName
        )
    }
    var packSearchQuery by remember(app.componentKey) { mutableStateOf("") }
    var packDrawables by remember(app.componentKey) { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(showPackBrowser, selectedPackPkg, packSearchQuery) {
        val pkg = selectedPackPkg
        packDrawables = if (showPackBrowser && !pkg.isNullOrBlank() && iconCache != null) {
            iconCache.searchPackDrawables(pkg, packSearchQuery, limit = 120)
        } else {
            emptyList()
        }
    }

    val previewApp = remember(app, customIconUri, customPackIconSpec) {
        app.copy(
            customIconUri = customIconUri,
            customPackIconSpec = customPackIconSpec
        )
    }

    var previewBitmap by remember(previewApp.componentKey, customIconUri, customPackIconSpec) {
        mutableStateOf(iconCache?.getFromMemory(previewApp))
    }

    LaunchedEffect(previewApp.componentKey, customIconUri, customPackIconSpec) {
        val bmp = iconCache?.getOrLoadIcon(previewApp)
        if (bmp != null) previewBitmap = bmp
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
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .testTag("app_inspector_sheet"),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "APP & MYSTERY INSPECTOR",
                            color = blackoutStyle.textPrimaryColor,
                            fontFamily = blackoutStyle.titleFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Original: ${app.label} (${app.packageName})",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp
                        )
                        if (app.userSerial != 0L) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CutCornerShape(4.dp))
                                    .background(Color(0xFF1E293B))
                                    .border(1.dp, Color(0xFF38BDF8), CutCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "WORK / DUAL PROFILE (USER #${app.userSerial})",
                                    color = Color(0xFF38BDF8),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { isFavorite = !isFavorite },
                            modifier = Modifier.testTag("inspector_favorite_toggle")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = if (isFavorite) "Remove from Favorites" else "Mark as Favorite",
                                tint = if (isFavorite) Color(0xFFFFC107) else AftermathAsh
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = blackoutStyle.textMutedColor)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Icon Preview + Image Picker + Icon Pack Browser Trigger
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(10.dp))
                        .background(blackoutStyle.bgColor)
                        .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap!!.asImageBitmap(),
                                    contentDescription = app.label,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("CUSTOM ICON OVERRIDE", color = blackoutStyle.textPrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            val activeIconDesc = when {
                                !customIconUri.isNullOrBlank() -> "Custom gallery image active"
                                !customPackIconSpec.isNullOrBlank() -> "Pack icon: ${customPackIconSpec!!.substringAfter("::")}"
                                else -> "Using global pack or system icon"
                            }
                            Text(activeIconDesc, color = blackoutStyle.textMutedColor, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                                    shape = CutCornerShape(6.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Image, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("IMAGE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { showPackBrowser = !showPackBrowser },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (showPackBrowser) Color(0xFF282C33) else GunmetalGray
                                    ),
                                    shape = CutCornerShape(6.dp),
                                    modifier = Modifier.testTag("inspector_browse_pack_button")
                                ) {
                                    Text(if (showPackBrowser) "HIDE PACK" else "PACK ICON", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                if (!customIconUri.isNullOrBlank() || !customPackIconSpec.isNullOrBlank()) {
                                    Button(
                                        onClick = {
                                            customIconUri = null
                                            customPackIconSpec = null
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                                        shape = CutCornerShape(6.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("RESET", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }

                    if (showPackBrowser) {
                        Spacer(modifier = Modifier.height(10.dp))
                        if (installedIconPacks.isEmpty()) {
                            Text(
                                text = "No third-party icon packs detected on device.",
                                color = AftermathAsh,
                                fontSize = 11.sp
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                installedIconPacks.forEach { pack ->
                                    val selected = selectedPackPkg == pack.packageName
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CutCornerShape(6.dp))
                                            .background(if (selected) blackoutStyle.accentColor.copy(alpha = 0.28f) else blackoutStyle.surfaceColor)
                                            .border(1.dp, if (selected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                                            .clickable { selectedPackPkg = pack.packageName }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = pack.label,
                                            color = if (selected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = packSearchQuery,
                                onValueChange = { packSearchQuery = it },
                                placeholder = { Text("Filter icons in pack...", color = blackoutStyle.textMutedColor.copy(alpha = 0.6f), fontSize = 11.sp) },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = blackoutStyle.accentColor, modifier = Modifier.size(16.dp))
                                },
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

                            Spacer(modifier = Modifier.height(8.dp))
                            if (packDrawables.isEmpty()) {
                                Text(
                                    text = "No matching icons in pack.",
                                    color = AftermathAsh,
                                    fontSize = 11.sp
                                )
                            } else if (selectedPackPkg != null) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(5),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(CutCornerShape(8.dp))
                                        .background(Color(0xFF090A0C))
                                        .padding(8.dp)
                                ) {
                                    items(packDrawables) { drawableName ->
                                        val spec = "${selectedPackPkg!!}::$drawableName"
                                        val isPicked = customPackIconSpec == spec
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
                                                .border(1.dp, if (isPicked) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.35f), CutCornerShape(6.dp))
                                                .clickable {
                                                    customPackIconSpec = spec
                                                    customIconUri = null
                                                },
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
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("CUSTOM BADGE COLOR OVERRIDE", color = AftermathAsh, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(if (customBadgeColorHex == null) blackoutStyle.accentColor.copy(alpha = 0.25f) else blackoutStyle.bgColor)
                            .border(1.dp, if (customBadgeColorHex == null) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                            .clickable { customBadgeColorHex = null }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Global",
                            color = if (customBadgeColorHex == null) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    BadgeColorSwatches.forEach { hex ->
                        val isSelected = customBadgeColorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex, blackoutStyle.accentColor))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) blackoutStyle.textPrimaryColor else GunmetalGray,
                                    shape = CircleShape
                                )
                                .clickable { customBadgeColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected badge color",
                                    tint = if (hex.equals("#F5F5F5", true)) Color.Black else GhostSkinWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("CUSTOM DISPLAY NAME (LEAVE BLANK FOR DEFAULT)", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    placeholder = { Text(app.label, color = blackoutStyle.textMutedColor.copy(alpha = 0.6f)) },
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

                Text("FILTER TAGS (COMMA SEPARATED)", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = customTags,
                    onValueChange = { customTags = it },
                    placeholder = { Text("e.g., daily, dev, work, travel...", color = blackoutStyle.textMutedColor.copy(alpha = 0.6f)) },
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
                        .testTag("inspector_custom_tags_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("SEARCH ALIASES", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = aliases,
                    onValueChange = { aliases = it },
                    placeholder = { Text("e.g., ssh, shell, banking...", color = blackoutStyle.textMutedColor.copy(alpha = 0.6f)) },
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MYSTERY APP NOTE (WHAT DOES IT DO?)", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    if (enableAiFeatures && onExplainAppWithAi != null) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(6.dp))
                                .background(blackoutStyle.accentColor.copy(alpha = if (isExplainingApp) 0.15f else 0.25f))
                                .border(1.dp, blackoutStyle.accentColor, CutCornerShape(6.dp))
                                .clickable(enabled = !isExplainingApp) {
                                    isExplainingApp = true
                                    aiExplanationError = null
                                    onExplainAppWithAi(app) { result ->
                                        isExplainingApp = false
                                        result.onSuccess { expl ->
                                            aiExplanationResult = expl
                                            notes = expl.explanation
                                            if (expl.suggestedTags.isNotEmpty()) {
                                                val currentList = customTags.split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }
                                                val combined = (currentList + expl.suggestedTags).distinct().joinToString(", ")
                                                customTags = combined
                                            }
                                        }.onFailure { err ->
                                            aiExplanationError = err.localizedMessage ?: "AI explanation failed"
                                        }
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("inspector_ai_explain_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isExplainingApp) {
                                CircularProgressIndicator(
                                    color = blackoutStyle.accentColor,
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "EXPLAINING...",
                                    color = blackoutStyle.accentColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Explain",
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (notes.isBlank()) "AI EXPLAIN" else "AI RE-EXPLAIN",
                                    color = blackoutStyle.textPrimaryColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = { Text("Personal reminder for why you kept this app or AI explanation...", color = blackoutStyle.textMutedColor.copy(alpha = 0.6f)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = blackoutStyle.textPrimaryColor,
                        unfocusedTextColor = blackoutStyle.textPrimaryColor,
                        focusedBorderColor = blackoutStyle.accentColor,
                        unfocusedBorderColor = GunmetalGray
                    ),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (aiExplanationResult != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Explained ${aiExplanationResult!!.providerUsed}",
                        color = blackoutStyle.accentColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (aiExplanationError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = aiExplanationError!!,
                        color = Color(0xFFD32F2F),
                        fontSize = 9.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("REQUIRE VAULT PIN TO LAUNCH", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Prompts your Vault PIN before opening this app", color = blackoutStyle.textMutedColor.copy(alpha = 0.65f), fontSize = 10.sp)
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

                if (app.webUrl == null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("OPEN IN FLOATING WINDOW BY DEFAULT", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Requests Android/One UI freeform pop-up window bounds", color = blackoutStyle.textMutedColor.copy(alpha = 0.65f), fontSize = 10.sp)
                        }
                        Switch(
                            checked = preferFreeform,
                            onCheckedChange = { preferFreeform = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = blackoutStyle.textPrimaryColor,
                                checkedTrackColor = blackoutStyle.accentColor,
                                uncheckedThumbColor = blackoutStyle.textMutedColor,
                                uncheckedTrackColor = GunmetalGray
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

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
                            onSave(
                                customLabel,
                                notes,
                                aliases,
                                customIconUri,
                                customPackIconSpec,
                                isFavorite,
                                customTags,
                                customBadgeColorHex,
                                isLocked,
                                preferFreeform
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier.testTag("inspector_save_button")
                    ) {
                        Text("SAVE METADATA", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
