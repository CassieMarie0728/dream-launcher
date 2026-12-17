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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.HomePageEntity
import com.example.core.data.local.HomeItemEntity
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
    onDeletePage: (String) -> Unit,
    onDismiss: () -> Unit
) {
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
                // Header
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
                            text = "${pages.size} pages configured",
                            color = AftermathAsh,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = AftermathAsh)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Horizontal Page Thumbnails
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(pages) { page ->
                        val pageItems = items.filter { it.pageId == page.pageId }
                        val isCurrent = pages.indexOf(page) == currentPageIndex

                        Box(
                            modifier = Modifier
                                .width(130.dp)
                                .height(190.dp)
                                .clip(CutCornerShape(12.dp))
                                .background(Color(0xFF0F1113))
                                .border(
                                    width = if (isCurrent) 2.dp else 1.dp,
                                    color = if (isCurrent) BloodOathRed else GunmetalGray.copy(alpha = 0.6f),
                                    shape = CutCornerShape(12.dp)
                                )
                                .clickable {
                                    onSelectPage(pages.indexOf(page))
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
                                        text = "PAGE ${page.pageOrder + 1}",
                                        color = if (isCurrent) BloodOathRed else GhostSkinWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )

                                    if (page.pageOrder == 0) {
                                        Icon(
                                            imageVector = Icons.Default.Home,
                                            contentDescription = "Landing Page",
                                            tint = BloodOathRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // Mini wireframe preview inside page thumbnail
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(100.dp)
                                        .clip(CutCornerShape(6.dp))
                                        .background(Color(0xFF16181B))
                                        .border(1.dp, GunmetalGray.copy(alpha = 0.3f), CutCornerShape(6.dp))
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        if (page.pageOrder == 0) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(18.dp)
                                                    .clip(CutCornerShape(3.dp))
                                                    .background(BloodOathRed.copy(alpha = 0.3f))
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                        Text(
                                            text = "${pageItems.size} items",
                                            color = AftermathAsh,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                // Bottom Delete icon (if not the only page)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (pages.size > 1 && page.pageOrder != 0) {
                                        IconButton(
                                            onClick = { onDeletePage(page.pageId) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Page",
                                                tint = BloodOathRed.copy(alpha = 0.8f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Add Page Card
                    item {
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .height(190.dp)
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

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
