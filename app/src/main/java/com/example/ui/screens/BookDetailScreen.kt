package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Book
import com.example.data.local.Chapter
import com.example.ui.components.BookCoverImage
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.ElectricBlueAccent
import com.example.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onReadChapter: (Chapter) -> Unit,
    onNavigateToBook: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val book by viewModel.selectedBook.collectAsState()
    val chapters by viewModel.filteredAndSortedChapters.collectAsState()
    val chapterQuery by viewModel.chapterSearchQuery.collectAsState()
    val sortAscending by viewModel.chapterSortAscending.collectAsState()
    val booksList by viewModel.books.collectAsState()

    var isAddToCollOpen by remember { mutableStateOf(false) }

    if (book == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val currentBook = book!!

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("book_detail_column")
    ) {
        // 1. Hero Dynamic Cover Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            ) {
                // Return button as top overlays
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .padding(top = 16.dp, start = 16.dp)
                        .align(Alignment.TopStart)
                        .testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 70.dp, start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BookCoverImage(
                        coverKey = currentBook.coverUrl,
                        title = currentBook.title,
                        modifier = Modifier
                            .width(110.dp)
                            .height(165.dp)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentBook.title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (currentBook.alternativeTitles.isNotEmpty()) {
                            Text(
                                text = "Alt: ${currentBook.alternativeTitles}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Author: ${currentBook.author}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Text(
                            text = "Source: ${currentBook.sourceRepo}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = if (currentBook.status == "Completed") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = currentBook.status.uppercase(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = BrandSecondary, modifier = Modifier.size(13.dp))
                                Text(
                                    text = currentBook.rating.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Action buttons row: Read, Bookmark, Download, Add to Collection, Share
        item {
            Card(
                shape = RoundedCornerShape(0.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Start reading button
                    Button(
                        onClick = {
                            chapters.firstOrNull()?.let { onReadChapter(it) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(40.dp)
                            .testTag("detail_start_reading")
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("READ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Bookmark toggler
                    IconButton(
                        onClick = { viewModel.toggleBookmark(currentBook.id) },
                        modifier = Modifier.testTag("detail_bookmark_icon")
                    ) {
                        Icon(
                            imageVector = if (currentBook.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark title",
                            tint = if (currentBook.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Add to custom collection bookshelf
                    IconButton(onClick = { isAddToCollOpen = true }) {
                        Icon(
                            imageVector = Icons.Default.PlaylistAdd,
                            contentDescription = "Add category shelves",
                            tint = if (currentBook.collectionCategory.isNotEmpty()) ElectricBlueAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Share button
                    IconButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TITLE, currentBook.title)
                                putExtra(Intent.EXTRA_TEXT, "I am reading '${currentBook.title}' on E-LIB! Tagline: 'Every Story. One Library.'")
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Book Link"))
                        }
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share details")
                    }
                }
            }
        }

        // Synopsis Description Box
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Description",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = currentBook.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Genres flow row
                val scrollState = rememberScrollState()
                Row(
                    modifier = Modifier.horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    currentBook.genreListString.split(", ").forEach { tag ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = tag,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Chapters Count Header
        item {
            Divider(color = MaterialTheme.colorScheme.surfaceVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chapters Directory (${chapters.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Purge all downloads (Phase 9 Storage Manager)
                        IconButton(
                            onClick = { viewModel.purgeAllDownloadedChapters() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Purge offline downloads",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Download all chapters sequentially
                        IconButton(
                            onClick = {
                                chapters.forEach { ch ->
                                    if (!ch.isDownloaded) {
                                        viewModel.downloadChapter(ch.id)
                                    }
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = "Download all chapters offline",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Toggle chapter order ascending/descending
                        IconButton(
                            onClick = { viewModel.chapterSortAscending.value = !sortAscending },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (sortAscending) Icons.Default.SortByAlpha else Icons.Default.SwapVert,
                                contentDescription = "Toggle Sort Direction",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Modern elegant Search TextField inside the Chapters Directory (Phase 2)
                OutlinedTextField(
                    value = chapterQuery,
                    onValueChange = { viewModel.chapterSearchQuery.value = it },
                    placeholder = { Text("Search chapter title or number...", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (chapterQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.chapterSearchQuery.value = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search query",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    ),
                    singleLine = true
                )
            }
        }

        // Chapters items list
        if (chapters.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Fetching chapters online...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(chapters) { chapter ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onReadChapter(chapter) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("chapter_item_${chapter.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = chapter.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (chapter.readProgress > 0f) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = chapter.releaseDate,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                            if (chapter.readProgress > 0f) {
                                Text(
                                    text = "•  Progress: ${(chapter.readProgress * 100).toInt()}% read",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row {
                        IconButton(
                            onClick = {
                                if (chapter.isDownloaded) {
                                    viewModel.deleteDownloadedChapter(chapter.id)
                                } else {
                                    viewModel.downloadChapter(chapter.id)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (chapter.isDownloaded) Icons.Default.CloudQueue else Icons.Default.DownloadForOffline,
                                contentDescription = "Download offline link",
                                tint = if (chapter.isDownloaded) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            }
        }

        // 4. Recommendation similarities carousel
        item {
            Box(modifier = Modifier.padding(top = 16.dp)) {
                com.example.ui.screens.BookRowShelf(
                    title = "Similar Titles You Might Love",
                    books = booksList.filter { it.id != currentBook.id && (it.isManga == currentBook.isManga) },
                    onNavigateToBook = onNavigateToBook
                )
            }
        }

        // 5. Reader Reviews Block
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Reader Reviews & Whispers",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                listOf(
                    ReviewData("Karthik S.", "Simply the most gorgeous title I've encountered this season! Highly recommend the continuous paged mode.", 5.0),
                    ReviewData("Aisha M.", "The transition inside the custom reading screen is wonderfully clean. Zero battery drain.", 4.5)
                ).forEach { review ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(review.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = BrandSecondary, modifier = Modifier.size(11.dp))
                                    Text(review.stars.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(review.comment, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Add To Collection Shelf Selector Dialog
    if (isAddToCollOpen) {
        AlertDialog(
            onDismissRequest = { isAddToCollOpen = false },
            title = { Text("Organize Series Collection", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val collections = listOf("Reading", "Favorites", "Completed", "Planned", "Dropped")
                    collections.forEach { category ->
                        val isSel = currentBook.collectionCategory == category
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setCollectionCategory(currentBook.id, category)
                                    // Make sure it is bookmarked as well when categorizing
                                    if (!currentBook.isBookmarked) {
                                        viewModel.toggleBookmark(currentBook.id)
                                    }
                                    isAddToCollOpen = false
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSel,
                                onClick = {
                                    viewModel.setCollectionCategory(currentBook.id, category)
                                    if (!currentBook.isBookmarked) {
                                        viewModel.toggleBookmark(currentBook.id)
                                    }
                                    isAddToCollOpen = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(category, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { isAddToCollOpen = false }) {
                    Text("Close")
                }
            }
        )
    }
}

data class ReviewData(
    val name: String,
    val comment: String,
    val stars: Double
)
