package com.example.feature.drawer

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.ai.AiDustRadarReport
import com.example.core.ai.AiDustVerdict
import com.example.core.data.local.AppEntry
import com.example.core.icons.IconCache
import com.example.core.search.DustyAppItem
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DustCollectorRadarScreen(
    dustyApps: List<DustyAppItem>,
    daysThreshold: Int,
    enableAiFeatures: Boolean,
    aiVerdictsEnabled: Boolean,
    onKeepApp: (AppEntry) -> Unit,
    onArchiveApps: (List<String>) -> Unit,
    onVaultApp: (AppEntry) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onAnalyzeWithAi: (List<DustyAppItem>, (Result<AiDustRadarReport>) -> Unit) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val blackoutStyle = LocalBlackoutStyle.current
    val context = LocalContext.current
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }
    val styleSig = iconCache?.styleSignature?.collectAsState()?.value ?: ""

    var isAnalyzing by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var providerUsed by remember { mutableStateOf<String?>(null) }
    var verdictsMap by remember { mutableStateOf<Map<String, AiDustVerdict>>(emptyMap()) }

    val safeArchiveKeys = remember(dustyApps, verdictsMap) {
        val visibleKeys = dustyApps.map { it.app.componentKey }.toSet()
        verdictsMap.values
            .filter { it.verdict == "ARCHIVE" && it.componentKey in visibleKeys }
            .map { it.componentKey }
    }

    val runAiScan: () -> Unit = {
        if (!isAnalyzing && dustyApps.isNotEmpty()) {
            isAnalyzing = true
            aiError = null
            onAnalyzeWithAi(dustyApps) { result ->
                isAnalyzing = false
                result.onSuccess { report ->
                    verdictsMap = report.verdicts.associateBy { it.componentKey }
                    providerUsed = report.providerUsed
                }.onFailure { err ->
                    aiError = err.message ?: "Could not fetch AI verdicts"
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(blackoutStyle.bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("dust_radar_close_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Close Dust Collector Radar",
                    tint = blackoutStyle.textPrimaryColor
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DUST COLLECTOR RADAR",
                    color = blackoutStyle.textPrimaryColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = blackoutStyle.titleFontFamily,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${dustyApps.size} unused app${if (dustyApps.size == 1) "" else "s"} • ${daysThreshold}d+ since install",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.Radar,
                contentDescription = null,
                tint = blackoutStyle.accentColor,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(22.dp)
            )
        }

        // Optional On-Tap AI Bar
        if (enableAiFeatures && aiVerdictsEnabled && dustyApps.isNotEmpty()) {
            Surface(
                color = blackoutStyle.surfaceColor,
                shape = CutCornerShape(10.dp),
                border = BorderStroke(1.dp, blackoutStyle.accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = runAiScan,
                            enabled = !isAnalyzing,
                            shape = CutCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = blackoutStyle.accentColor,
                                contentColor = blackoutStyle.textPrimaryColor
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dust_radar_ai_button")
                        ) {
                            if (isAnalyzing) {
                                CircularProgressIndicator(
                                    color = blackoutStyle.textPrimaryColor,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("SCANNING...", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (verdictsMap.isEmpty()) "AI VERDICTS" else "RE-SCAN AI",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        if (safeArchiveKeys.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onArchiveApps(safeArchiveKeys) },
                                shape = CutCornerShape(6.dp),
                                border = BorderStroke(1.dp, blackoutStyle.accentColor),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dust_radar_apply_archives_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Archive,
                                    contentDescription = null,
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "APPLY SAFE ARCHIVES (${safeArchiveKeys.size})",
                                    color = blackoutStyle.textPrimaryColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    when {
                        aiError != null -> Text(
                            text = "AI scan failed: $aiError",
                            color = Color(0xFFFF8A80),
                            fontSize = 11.sp
                        )
                        providerUsed != null -> Text(
                            text = "Triage verdicts ready (top 15) • via $providerUsed",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 11.sp
                        )
                        else -> Text(
                            text = "On-demand only. Suggests Keep, Archive, or Vault for up to 15 dusty apps.",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (dustyApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "ZERO DUSTY APPS",
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your chaos is well-maintained. Lower the age threshold in Chaos Labs if you want a stricter scan.",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onClose,
                        shape = CutCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = blackoutStyle.accentColor,
                            contentColor = blackoutStyle.textPrimaryColor
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dust_radar_done_button")
                    ) {
                        Text("DONE", fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = dustyApps,
                    key = { it.app.componentKey }
                ) { item ->
                    DustyAppCard(
                        item = item,
                        verdict = verdictsMap[item.app.componentKey],
                        iconCache = iconCache,
                        styleSig = styleSig,
                        onLaunch = { onLaunchApp(item.app) },
                        onKeep = { onKeepApp(item.app) },
                        onArchive = { onArchiveApps(listOf(item.app.componentKey)) },
                        onVault = { onVaultApp(item.app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DustyAppCard(
    item: DustyAppItem,
    verdict: AiDustVerdict?,
    iconCache: IconCache?,
    styleSig: String,
    onLaunch: () -> Unit,
    onKeep: () -> Unit,
    onArchive: () -> Unit,
    onVault: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val app = item.app
    var iconBitmap by remember(app.componentKey, styleSig) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(app.componentKey, styleSig) {
        if (iconCache != null) {
            iconBitmap = withContext(Dispatchers.IO) { iconCache.getOrLoadIcon(app) }
        }
    }

    val verdictColor = when (verdict?.verdict) {
        "KEEP" -> Color(0xFF4CAF50)
        "VAULT" -> Color(0xFFE57373)
        "ARCHIVE" -> Color(0xFFFFB74D)
        else -> blackoutStyle.accentColor
    }

    Surface(
        color = blackoutStyle.surfaceColor,
        shape = CutCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (verdict != null) verdictColor.copy(alpha = 0.5f) else GunmetalGray.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dust_radar_item_${app.packageName}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onLaunch),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(blackoutStyle.bgColor)
                        .border(1.dp, GunmetalGray.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap!!.asImageBitmap(),
                            contentDescription = "Launch ${app.customLabel ?: app.label}",
                            modifier = Modifier.size(36.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Launch ${app.customLabel ?: app.label}",
                            tint = blackoutStyle.textMutedColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.customLabel ?: app.label,
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        color = blackoutStyle.textMutedColor,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CutCornerShape(4.dp))
                        .background(blackoutStyle.bgColor)
                        .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.4f), CutCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = item.ageLabel,
                        color = blackoutStyle.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (verdict != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(verdictColor.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = verdict.verdict,
                        color = verdictColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = verdict.reason,
                        color = blackoutStyle.textPrimaryColor.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DustActionChip(
                    label = "KEEP",
                    icon = Icons.Default.Check,
                    tint = Color(0xFF66BB6A),
                    onClick = onKeep,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dust_keep_${app.packageName}")
                )
                DustActionChip(
                    label = "ARCHIVE",
                    icon = Icons.Default.Archive,
                    tint = Color(0xFFFFB74D),
                    onClick = onArchive,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dust_archive_${app.packageName}")
                )
                DustActionChip(
                    label = "VAULT",
                    icon = Icons.Default.VisibilityOff,
                    tint = Color(0xFFE57373),
                    onClick = onVault,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dust_vault_${app.packageName}")
                )
            }
        }
    }
}

@Composable
private fun DustActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(CutCornerShape(6.dp))
            .background(blackoutStyle.bgColor)
            .border(1.dp, tint.copy(alpha = 0.55f), CutCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = blackoutStyle.textPrimaryColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}
