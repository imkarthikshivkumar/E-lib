package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.Book
import com.example.data.local.Chapter
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MangaReaderScreen(
    viewModel: MainViewModel,
    book: Book,
    chapter: Chapter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()

    // Preferences and HUD status
    val isHudVisible by viewModel.isReaderHudVisible.collectAsState()
    val readingMode by viewModel.mangaReadingMode.collectAsState() // "Vertical" or "Horizontal"
    val isLtrDirection by viewModel.mangaDirectionLeftToRight.collectAsState()

    // Chapters and content slices
    val imageSlices = remember(chapter.content) {
        chapter.content.split("|")
    }

    // Pinch-to-zoom status
    var scale by remember { mutableStateOf(1f) }
    val state = rememberTransformableState { zoomChange, _, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 3f)
    }

    // Infinite list scroll state (Webtoon)
    val webtoonListState = rememberLazyListState()
    
    // Traditional slider state (Manga Horizontal)
    val pagerState = rememberPagerState(pageCount = { imageSlices.size })

    // Track read progress and send to database
    LaunchedEffect(webtoonListState.firstVisibleItemIndex, pagerState.currentPage) {
        val current = if (readingMode == "Vertical") {
            if (imageSlices.isNotEmpty()) webtoonListState.firstVisibleItemIndex.toFloat() / imageSlices.size else 0f
        } else {
            if (imageSlices.isNotEmpty()) pagerState.currentPage.toFloat() / imageSlices.size else 0f
        }
        viewModel.saveChapterProgress(chapter.id, current)
    }

    // Restore read progress at initial view
    LaunchedEffect(chapter.id) {
        if (chapter.readProgress > 0f) {
            val idx = (chapter.readProgress * imageSlices.size).toInt().coerceIn(0, imageSlices.size - 1)
            if (readingMode == "Vertical") {
                webtoonListState.scrollToItem(idx)
            } else {
                pagerState.scrollToPage(idx)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("manga_reader_root")
    ) {
        // --- CORE MANGA PANEL DRAW CANVAS ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .transformable(state)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale
                )
                .clickable { viewModel.isReaderHudVisible.value = !isHudVisible }
        ) {
            if (readingMode == "Vertical") {
                // WEBTOON STYLE: Long vertical image strip flow
                LazyColumn(
                    state = webtoonListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 56.dp, bottom = 80.dp)
                ) {
                    itemsIndexed(imageSlices) { index, sliceUrl ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(520.dp)
                                .background(Color(0xFF07070A))
                        ) {
                            AsyncImage(
                                model = sliceUrl,
                                contentDescription = "Panel slice ${index + 1}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Panel page tag index helper overlay
                            Surface(
                                color = Color.Black.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .padding(8.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Text(
                                    text = "PANEL ${index + 1} / ${imageSlices.size}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // TRADITIONAL SLIDING STYLE: Horizontal Pager swiping left/right
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val actualSliceKey = if (isLtrDirection) page else (imageSlices.size - 1 - page)
                    val sliceUrl = imageSlices[actualSliceKey]

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = sliceUrl,
                            contentDescription = "Traditional Page ${actualSliceKey + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Smart Crop indicator helper
                        Surface(
                            color = Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .padding(16.dp)
                                .align(Alignment.BottomCenter)
                        ) {
                            Text(
                                    text = "PAGE ${actualSliceKey + 1} / ${imageSlices.size} • Slide to flip",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // --- TOP OVERLAY CONTROLS (HUD) ---
        AnimatedVisibility(
            visible = isHudVisible,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("manga_back_button")) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = book.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Mihon Engine • Cache status: Synced (100% OK)",
                                fontSize = 10.sp,
                                color = Color.Green,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row {
                        // Switch reading directions LTR vs RTL
                        IconButton(
                            onClick = { viewModel.mangaDirectionLeftToRight.value = !isLtrDirection }
                        ) {
                            Icon(
                                imageVector = if (isLtrDirection) Icons.Default.SwapHoriz else Icons.Default.SwapCalls,
                                contentDescription = "Switch direction",
                                tint = Color.White
                            )
                        }

                        // Switch vertical/horizontal reading mode
                        IconButton(
                            onClick = {
                                val currentMode = readingMode
                                viewModel.mangaReadingMode.value = if (currentMode == "Vertical") "Horizontal" else "Vertical"
                            },
                            modifier = Modifier.testTag("manga_mode_toggle")
                        ) {
                            Icon(
                                imageVector = if (readingMode == "Vertical") Icons.Default.AspectRatio else Icons.Default.CropPortrait,
                                contentDescription = "Change format mode",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        // --- BOTTOM PROGRESS CAROUSEL (HUD) ---
        AnimatedVisibility(
            visible = isHudVisible,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val activePage = if (readingMode == "Vertical") webtoonListState.firstVisibleItemIndex else pagerState.currentPage
                    val percentage = if (imageSlices.isNotEmpty()) (activePage.toFloat() / imageSlices.size * 100).toInt() else 0

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MODE: ${readingMode.uppercase()} FLOW (${if(isLtrDirection) "LTR" else "RTL"})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Text(
                            text = "COMPLETED: $percentage%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Slider(
                        value = activePage.toFloat(),
                        onValueChange = {
                            coroutineScope.launch {
                                if (readingMode == "Vertical") {
                                    webtoonListState.scrollToItem(it.toInt())
                                } else {
                                    pagerState.scrollToPage(it.toInt())
                                }
                            }
                        },
                        valueRange = 0f..imageSlices.size.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
