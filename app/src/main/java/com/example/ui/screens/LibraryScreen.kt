package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Book
import com.example.ui.components.BookCoverImage
import com.example.ui.components.BookListItem
import com.example.viewmodel.MainViewModel

@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    onNavigateToBook: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val savedBooks by viewModel.bookmarkedBooks.collectAsState()
    
    // UI selectors
    var isGridView by remember { mutableStateOf(true) }
    var selectedCategoryTab by remember { mutableStateOf("All") }
    var selectedShelfFilter by remember { mutableStateOf("All") }
    var isAddShelfDialogOp by remember { mutableStateOf(false) }
    var newShelfName by remember { mutableStateOf("") }
    
    // User created custom shelves
    val userShelves = remember { mutableStateListOf("Fantasy", "Romance", "Action", "Re-read") }

    val filteredBooks = remember(savedBooks, selectedCategoryTab, selectedShelfFilter) {
        savedBooks.filter { book ->
            val matchesCategory = selectedCategoryTab == "All" || book.collectionCategory.equals(selectedCategoryTab, ignoreCase = true)
            val matchesShelf = selectedShelfFilter == "All" || book.customShelvesString.contains(selectedShelfFilter, ignoreCase = true)
            matchesCategory && matchesShelf
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "My Digital Sanctuary",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${filteredBooks.size} titles reading offline",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { isGridView = !isGridView }) {
                    Icon(
                        imageVector = if (isGridView) Icons.Default.ViewList else Icons.Default.GridView,
                        contentDescription = "Toggle view",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(onClick = { isAddShelfDialogOp = true }) {
                    Icon(
                        imageVector = Icons.Default.CreateNewFolder,
                        contentDescription = "New shelf",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Collection Categories Row (Reading, Completed, Planned, Dropped, Favorites)
        ScrollableTabRow(
            selectedTabIndex = remember(selectedCategoryTab) {
                when (selectedCategoryTab) {
                    "All" -> 0
                    "Reading" -> 1
                    "Favorites" -> 2
                    "Completed" -> 3
                    "Planned" -> 4
                    else -> 0
                }
            },
            edgePadding = 16.dp,
            containerColor = Color.Transparent,
            divider = {}
        ) {
            val tabs = listOf("All", "Reading", "Favorites", "Completed", "Planned")
            tabs.forEach { tab ->
                Tab(
                    selected = selectedCategoryTab == tab,
                    onClick = { 
                        selectedCategoryTab = tab
                        selectedShelfFilter = "All" // Clear shelf filter when clicking top tab
                    },
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = tab,
                        fontSize = 14.sp,
                        fontWeight = if (selectedCategoryTab == tab) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedCategoryTab == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Divider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 1.dp)

        // Custom bookshelves row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FolderOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
            
            Text(
                text = "Shelves:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )

            val shelfOptions = remember(userShelves) { listOf("All") + userShelves }
            Box(modifier = Modifier.weight(1f)) {
                com.example.ui.screens.ShelfChipsGrid(
                    options = shelfOptions,
                    selectedOption = selectedShelfFilter,
                    onOptionSelected = { selectedShelfFilter = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Empty State Handler
        if (filteredBooks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(80.dp).padding(8.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.LocalLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Your library shelf is quiet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Install source extensions inside the repository tab, or mark books as bookmarks to save them here for seamless offline reading.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                }
            }
        } else {
            // Animated list or grid load
            if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .testTag("library_grid"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filteredBooks, key = { it.id }) { book ->
                        LibraryGridCard(book = book, onClick = { onNavigateToBook(book.id) })
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                        .testTag("library_list"),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredBooks, key = { it.id }) { book ->
                        BookListItem(book = book, onClick = { onNavigateToBook(book.id) })
                    }
                }
            }
        }
    }

    // New Shelf Dialog Builder
    if (isAddShelfDialogOp) {
        AlertDialog(
            onDismissRequest = { isAddShelfDialogOp = false },
            title = { Text("Create New Shelf", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newShelfName,
                    onValueChange = { newShelfName = it },
                    label = { Text("Shelf Title e.g. Re-read") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newShelfName.isNotBlank() && !userShelves.contains(newShelfName)) {
                            userShelves.add(newShelfName.trim())
                            selectedShelfFilter = newShelfName.trim()
                        }
                        newShelfName = ""
                        isAddShelfDialogOp = false
                    }
                ) {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { isAddShelfDialogOp = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ShelfChipsGrid(
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = Modifier
            .horizontalScroll(scrollState)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selectedOption
            Surface(
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .clickable { onOptionSelected(option) }
                    .height(28.dp)
            ) {
                Text(
                    text = option,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun LibraryGridCard(
    book: Book,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(100.dp)
            .clickable { onClick() }
            .testTag("library_grid_item_${book.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BookCoverImage(
            coverKey = book.coverUrl,
            title = book.title,
            modifier = Modifier
                .width(100.dp)
                .height(150.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = book.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = book.author,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
