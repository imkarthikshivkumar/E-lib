package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Book
import com.example.data.local.Chapter
import com.example.ui.components.BookCoverImage
import com.example.viewmodel.MainViewModel

@Composable
fun UpdatesScreen(
    viewModel: MainViewModel,
    onReadChapterFromUpdate: (Book, Chapter) -> Unit,
    modifier: Modifier = Modifier
) {
    val books by viewModel.books.collectAsState()
    
    // State controls
    var activeSubTab by remember { mutableStateOf("Updates") } // "Updates" vs "Downloads"
    var isAutoCleanupOn by remember { mutableStateOf(true) }
    var downloadScheduleOption by remember { mutableStateOf("Any Network") }

    // Aggregate updates
    val updateItems = remember(books) {
        books.flatMap { book ->
            // Simulating updates from "novel" & "manga" sources
            listOf(
                UpdateChapterItem(
                    book = book,
                    chapterTitle = "Chapter 3: The Golden Spiritual Conundrum",
                    timeAgo = "2 hours ago",
                    source = book.sourceRepo
                ),
                UpdateChapterItem(
                    book = book,
                    chapterTitle = "Chapter 2: Deciphering the Ancient Script",
                    timeAgo = "1 day ago",
                    source = book.sourceRepo
                )
            )
        }.shuffled(java.util.Random(4)).take(8)
    }

    // Filter downloaded content
    var downloadedChaptersCount by remember { mutableStateOf(3) } // Mock downloaded counts tracking

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("updates_screen_column")
    ) {
        // Dual Sub-tab header navigation (Mihon Style)
        TabRow(
            selectedTabIndex = if (activeSubTab == "Updates") 0 else 1,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = activeSubTab == "Updates",
                onClick = { activeSubTab = "Updates" }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Update, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Updates", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            Tab(
                selected = activeSubTab == "Downloads",
                onClick = { activeSubTab = "Downloads" }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.CloudQueue, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Downloads", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        if (activeSubTab == "Updates") {
            // UPDATES SECTION
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(vertical = 14.dp)) {
                        Text(
                            text = "Recently Released Chapters",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Stay in sync with active translations, scanlations, and repository feed additions.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(updateItems) { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickable {
                                // Simulate reading the chapter
                                val dummyChap = Chapter(
                                    id = "update-dummy-${item.book.id}",
                                    bookId = item.book.id,
                                    title = item.chapterTitle,
                                    number = 3.0,
                                    releaseDate = item.timeAgo,
                                    content = if (item.book.isManga) "https://picsum.photos/seed/a1/600/900|https://picsum.photos/seed/a2/600/900" else "This is simulated fresh content released ${item.timeAgo}."
                                )
                                onReadChapterFromUpdate(item.book, dummyChap)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BookCoverImage(
                                coverKey = item.book.coverUrl,
                                title = item.book.title,
                                modifier = Modifier
                                    .width(46.dp)
                                    .height(70.dp)
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.book.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )

                                Text(
                                    text = item.chapterTitle,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Feed: ${item.source}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                    Text(
                                        text = "•",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.addInvisibleWeight()
                                    )
                                    Text(
                                        text = item.timeAgo,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Read now",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // DOWNLOADS & SMART CACHING SECTION
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(vertical = 14.dp)) {
                        Text(
                            text = "Offline Flight-Mode Storage",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Keep your stories loaded for long flights or low-coverage commutes safely.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Storage stats visual cards
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("E-LIB Disc Allocation", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }

                                Text("45.6 MB inside Cache", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            LinearProgressIndicator(
                                progress = 0.15f,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "12 volumes loaded, 150 pages cached. Auto clean is saving 200 MB daily.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Auto Cleanup Toggles
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Smart Auto Clean", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("E-LIB purges reading caches automatically of chapters finished 3 days ago.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }

                                Switch(
                                    checked = isAutoCleanupOn,
                                    onCheckedChange = { isAutoCleanupOn = it }
                                )
                            }

                            Divider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 0.5.dp)

                            // Download Network Scheduling config
                            Column {
                                Text("Download Scheduler Network", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Only process chapters queue during specific criteria:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Any Network", "Only Wi-Fi").forEach { opt ->
                                        val isSel = downloadScheduleOption == opt
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { downloadScheduleOption = opt }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = opt,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Static list of downloaded books
                item {
                    Text("Ready Offline Series (${books.filter { it.isBookmarked }.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(books.filter { it.isBookmarked }) { book ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BookCoverImage(
                                coverKey = book.coverUrl,
                                title = book.title,
                                modifier = Modifier.width(36.dp).height(54.dp)
                            )
                            Column {
                                Text(book.title, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("${if (book.isManga) "3 pages" else "2 chapters"} downloaded", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        IconButton(
                            onClick = {
                                // Simulate clearing offline cache
                                downloadedChaptersCount = (downloadedChaptersCount - 1).coerceAtLeast(0)
                            }
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear cache", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }
}

// Extension helper function to bypass color blending issues safely
fun Color.addInvisibleWeight() = Color.Transparent

data class UpdateChapterItem(
    val book: Book,
    val chapterTitle: String,
    val timeAgo: String,
    val source: String
)
