package com.example.feature.pages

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.core.data.local.HomeItemEntity
import com.example.core.data.local.HomePageEntity
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray

@Composable
fun PageManagerSheet(
    pages: List<HomePageEntity>,
    items: List<HomeItemEntity>,
    currentPageIndex: Int,
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onMovePage: (pageId: String, delta: Int) -> Unit,
    onSetDefaultLanding: (pageId: String) -> Unit,
    onDeletePage: (pageId: String, migrateItemsToPage0: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var pendingDeletePage by remember { mutableStateOf<HomePageEntity?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .testTag("page_manager_sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = DarkTitaniumSurface,
            shape = CutCornerShape(topStart = 20.dp, topEnd = 20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
            modifier = Modifier
                .fillMaxWidth()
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
                    Column {
                        Text(
                            text = "HOME PAGE MANAGER",
                            color = GhostSkinWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "${pages.size} pages • Reorder, set default landing, or delete",
                            color = AftermathAsh,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = AftermathAsh)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(pages, key = { _, p -> p.pageId }) { index, page ->
                        val pageItems = items.filter { it.pageId == page.pageId }
                        val isCurrent = index == currentPageIndex

                        Box(
                            modifier = Modifier
                                .width(148.dp)
                                .height(210.dp)
                                .clip(CutCornerShape(12.dp))
                                .background(Color(0xFF0F1113))
                                .border(
                                    width = if (isCurrent) 2.dp else 1.dp,
                                    color = if (isCurrent) BloodOathRed else GunmetalGray.copy(alpha = 0.6f),
                                    shape = CutCornerShape(12.dp)
                                )
                                .clickable {
                                    onSelectPage(index)
                                    onDismiss()
                                }
                                .padding(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "PAGE ${index + 1}",
                                        color = if (isCurrent) BloodOathRed else GhostSkinWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )

                                    IconButton(
                                        onClick = { onSetDefaultLanding(page.pageId) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (page.isDefaultLanding) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "Set Default Landing",
                                            tint = if (page.isDefaultLanding) BloodOathRed else AftermathAsh,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(94.dp)
                                        .clip(CutCornerShape(6.dp))
                                        .background(Color(0xFF16181B))
                                        .border(1.dp, GunmetalGray.copy(alpha = 0.3f), CutCornerShape(6.dp))
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        if (page.isDefaultLanding) {
                                            Icon(
                                                imageVector = Icons.Default.Home,
                                                contentDescription = null,
                                                tint = BloodOathRed,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                        }
                                        Text(
                                            text = "${pageItems.size} placed",
                                            color = AftermathAsh,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                // Reorder & Delete controls
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row {
                                        if (index > 0) {
                                            IconButton(
                                                onClick = { onMovePage(page.pageId, -1) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = "Move Left",
                                                    tint = GhostSkinWhite,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                        if (index < pages.size - 1) {
                                            IconButton(
                                                onClick = { onMovePage(page.pageId, 1) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = "Move Right",
                                                    tint = GhostSkinWhite,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (pages.size > 1) {
                                        IconButton(
                                            onClick = { pendingDeletePage = page },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Page",
                                                tint = BloodOathRed.copy(alpha = 0.85f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .height(210.dp)
                                .clip(CutCornerShape(12.dp))
                                .background(DarkTitaniumSurface.copy(alpha = 0.6f))
                                .border(1.dp, BloodOathRed.copy(alpha = 0.5f), CutCornerShape(12.dp))
                                .clickable(onClick = onAddPage),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Page",
                                    tint = BloodOathRed,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "+ ADD PAGE",
                                    color = GhostSkinWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Delete explanation & content handling dialog
        if (pendingDeletePage != null) {
            val target = pendingDeletePage!!
            val count = items.count { it.pageId == target.pageId }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .clickable { pendingDeletePage = null },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = DarkTitaniumSurface,
                    shape = CutCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "DELETE PAGE?",
                            color = GhostSkinWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "This page has $count placed item(s). Apps and folders are never uninstalled or deleted from your library when removing a page.",
                            color = AftermathAsh,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        if (count > 0) {
                            Button(
                                onClick = {
                                    onDeletePage(target.pageId, true)
                                    pendingDeletePage = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                                shape = CutCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("MOVE ITEMS TO PAGE 1 & DELETE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Button(
                            onClick = {
                                onDeletePage(target.pageId, false)
                                pendingDeletePage = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("CLEAR PLACEMENTS & DELETE PAGE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { pendingDeletePage = null },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancel", color = AftermathAsh)
                        }
                    }
                }
            }
        }
    }
}
