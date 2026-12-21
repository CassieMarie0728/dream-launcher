package com.example.feature.shelf

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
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
import com.example.core.ai.AiShelfDigest
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiShelfDigestCard(
    itemCount: Int,
    isLoading: Boolean,
    digest: AiShelfDigest?,
    errorMessage: String?,
    onGenerateDigest: () -> Unit,
    onDismissDigest: () -> Unit,
    onPromoteUrlToLink: (title: String, url: String) -> Unit,
    onSaveDigestAsNote: (title: String, content: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blackoutStyle = LocalBlackoutStyle.current

    Surface(
        color = blackoutStyle.surfaceColor,
        shape = CutCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (digest != null || isLoading) blackoutStyle.accentColor else blackoutStyle.accentColor.copy(alpha = 0.6f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("ai_shelf_digest_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (digest == null && !isLoading && errorMessage == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onGenerateDigest)
                        .testTag("shelf_explain_ai_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "EXPLAIN MY SHELF",
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = "Turn $itemCount messy note(s) & links into action bullets & promotions",
                                color = blackoutStyle.textMutedColor,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CutCornerShape(6.dp))
                            .background(blackoutStyle.accentColor)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "DIGEST",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                return@Column
            }

            if (isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = blackoutStyle.accentColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "DISTILLING RABBIT HOLES...",
                            color = blackoutStyle.accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Summarizing via Gemini Free Tier & OpenRouter fallback",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 9.5.sp
                        )
                    }
                }
                return@Column
            }

            if (errorMessage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DIGEST FAILED",
                            color = Color(0xFFEF5350),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = errorMessage,
                            color = blackoutStyle.textMutedColor,
                            fontSize = 9.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onGenerateDigest) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Retry digest",
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                return@Column
            }

            if (digest != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = digest.headline,
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = blackoutStyle.titleFontFamily
                            )
                            Text(
                                text = "Rabbit-Hole Digest • via ${digest.providerUsed}",
                                color = blackoutStyle.accentColor,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onGenerateDigest) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh digest",
                                tint = blackoutStyle.textMutedColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismissDigest,
                            modifier = Modifier.testTag("shelf_digest_dismiss_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss digest",
                                tint = blackoutStyle.textMutedColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (digest.themes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        digest.themes.forEach { theme ->
                            Box(
                                modifier = Modifier
                                    .clip(CutCornerShape(4.dp))
                                    .background(blackoutStyle.accentColor.copy(alpha = 0.2f))
                                    .border(0.75.dp, blackoutStyle.accentColor.copy(alpha = 0.5f), CutCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "#$theme",
                                    color = blackoutStyle.textPrimaryColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (digest.actionBullets.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        digest.actionBullets.forEach { bullet ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = "▸ ",
                                    color = blackoutStyle.accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = bullet,
                                    color = blackoutStyle.textPrimaryColor,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }

                if (digest.linkPromotions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "PROMOTE TO WEB LINKS",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        digest.linkPromotions.forEach { promo ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(6.dp))
                                    .background(blackoutStyle.bgColor)
                                    .border(0.75.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = promo.title,
                                        color = blackoutStyle.textPrimaryColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${promo.suggestedFolder} • ${promo.reason}",
                                        color = blackoutStyle.textMutedColor,
                                        fontSize = 8.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CutCornerShape(4.dp))
                                        .background(blackoutStyle.accentColor.copy(alpha = 0.25f))
                                        .border(1.dp, blackoutStyle.accentColor, CutCornerShape(4.dp))
                                        .clickable { onPromoteUrlToLink(promo.title, promo.url) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Language,
                                            contentDescription = null,
                                            tint = blackoutStyle.accentColor,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "LINK",
                                            color = blackoutStyle.textPrimaryColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (digest.folderIdeas.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        digest.folderIdeas.forEach { folderName ->
                            Row(
                                modifier = Modifier
                                    .clip(CutCornerShape(4.dp))
                                    .background(blackoutStyle.bgColor)
                                    .border(0.75.dp, GunmetalGray.copy(alpha = 0.55f), CutCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = folderName,
                                    color = blackoutStyle.textMutedColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val markdownSummary = buildString {
                    append(digest.headline).append("\n")
                    if (digest.actionBullets.isNotEmpty()) {
                        digest.actionBullets.forEach { append("• ").append(it).append("\n") }
                    }
                    if (digest.folderIdeas.isNotEmpty()) {
                        append("Folder ideas: ").append(digest.folderIdeas.joinToString(", "))
                    }
                }.trim()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("Shelf Digest", markdownSummary))
                            Toast.makeText(context, "Copied digest bullets", Toast.LENGTH_SHORT).show()
                        },
                        border = BorderStroke(1.dp, GunmetalGray),
                        shape = CutCornerShape(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = blackoutStyle.textPrimaryColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("COPY", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            onSaveDigestAsNote("AI Digest: ${digest.headline}", markdownSummary)
                            Toast.makeText(context, "Saved digest to Shelf", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shelf_digest_save_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SAVE NOTE", fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
