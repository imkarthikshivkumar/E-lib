package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.draw.scale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Book
import com.example.data.local.Chapter
import com.example.ui.theme.ReaderThemes
import com.example.ui.theme.ReaderThemeColors
import com.example.ui.theme.WarmOrangeAccent
import com.example.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovelReaderScreen(
    viewModel: MainViewModel,
    book: Book,
    chapter: Chapter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    // Core States from MainViewModel
    val fontSize by viewModel.readerFontSize.collectAsState()
    val fontFamilyName by viewModel.readerFontFamily.collectAsState()
    val themeName by viewModel.readerTheme.collectAsState()
    val lineSpacing by viewModel.readerLineSpacing.collectAsState()
    val margins by viewModel.readerMargins.collectAsState()
    val readerMaxWidth by viewModel.readerMaxWidth.collectAsState()

    // Highlights & Bookmarks streams
    val highlightsList by viewModel.selectedBookHighlights.collectAsState()
    val chaptersList by viewModel.filteredAndSortedChapters.collectAsState()

    // Custom Screen overlays / sheet states
    var isFloatingMenuOpen by remember { mutableStateOf(false) }
    var isThemesSettingsOpen by remember { mutableStateOf(false) }
    var isSearchWithinBookOpen by remember { mutableStateOf(false) }
    var isBookmarksOpen by remember { mutableStateOf(false) }
    var isChaptersOpen by remember { mutableStateOf(false) }

    // Search and Paged Layout settings
    var searchQuery by remember { mutableStateOf("") }
    var textAlignment by remember { mutableStateOf(TextAlign.Justify) }
    var isPageModeActive by remember { mutableStateOf(false) } // true: Swipe, false: Scroll

    // Expose dynamic toast
    var helperToastMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(helperToastMessage) {
        if (helperToastMessage != null) {
            kotlinx.coroutines.delay(2000)
            helperToastMessage = null
        }
    }

    // --- TEXT SELECTION & HIGHLIGHT STATE MACHINES ---
    var isSelectionOverlayOpen by remember { mutableStateOf(false) }
    var selectedParaText by remember { mutableStateOf("") }
    var selectedParaIndex by remember { mutableStateOf(-1) }
    var selectionRange by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var selectedText by remember { mutableStateOf("") }
    var highlightNote by remember { mutableStateOf("") }
    var selectedColorHex by remember { mutableStateOf("FFE082") }

    var isEditHighlightDialogOpen by remember { mutableStateOf(false) }
    var editingHighlightId by remember { mutableStateOf<String?>(null) }
    var editingHighlightText by remember { mutableStateOf("") }
    var editingHighlightNote by remember { mutableStateOf("") }
    var editingHighlightColor by remember { mutableStateOf("FFE082") }

    val textLayoutResults = remember { mutableStateMapOf<String, androidx.compose.ui.text.TextLayoutResult>() }
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    // Map family names to standard Compose FontFamilies and Weights
    val activeFontFamily = remember(fontFamilyName) {
        when (fontFamilyName) {
            "Bookerly", "Literata" -> FontFamily.Serif
            "System Mono" -> FontFamily.Monospace
            "Montserrat", "Poppins" -> FontFamily.SansSerif
            else -> FontFamily.Serif
        }
    }

    val activeFontWeight = remember(themeName) {
        if (themeName == "Bold") FontWeight.Bold else FontWeight.Normal
    }

    // Six Gorgeous Theme Colors
    val themeColors = remember(themeName) {
        when (themeName) {
            "Original" -> ReaderThemeColors(
                background = Color(0xFFF9F6F0),
                textColor = Color(0xFF2C2C2C),
                paperColor = Color(0xFFEFECE6),
                controlBg = Color(0xFFEBE8E0)
            )
            "Quiet" -> ReaderThemeColors(
                background = Color(0xFF19191D),
                textColor = Color(0xFFE2E2E2),
                paperColor = Color(0xFF232328),
                controlBg = Color(0xFF2D2D34)
            )
            "Paper" -> ReaderThemeColors(
                background = Color(0xFFFAF2E6),
                textColor = Color(0xFF4C3A27),
                paperColor = Color(0xFFF4ECD8),
                controlBg = Color(0xFFEADBCE)
            )
            "Bold" -> ReaderThemeColors(
                background = Color(0xFFFFFFFF),
                textColor = Color(0xFF000000),
                paperColor = Color(0xFFFAFAFA),
                controlBg = Color(0xFFECECEC)
            )
            "Calm" -> ReaderThemeColors(
                background = Color(0xFFFCDDCE),
                textColor = Color(0xFF5D4037),
                paperColor = Color(0xFFF7CEAF),
                controlBg = Color(0xFFF5C29C)
            )
            "Focus" -> ReaderThemeColors(
                background = Color(0xFFDCEDDE),
                textColor = Color(0xFF1A3821),
                paperColor = Color(0xFFCFE0D1),
                controlBg = Color(0xFFC1D4C3)
            )
            else -> ReaderThemes.Sepia
        }
    }

    // Split prose paragraphs
    val paragraphs = remember(chapter.content) {
        chapter.content.split("\n\n").filter { it.isNotBlank() }
    }

    // Dividers / Page splits for Paging (2 paragraphs per page)
    val pagesCount = remember(paragraphs) {
        ((paragraphs.size + 1) / 2).coerceAtLeast(1)
    }
    var currentPageIndex by remember { mutableStateOf(0) }
    // Ensure currentPageIndex remains safe
    LaunchedEffect(chapter.id) {
        currentPageIndex = 0
    }

    // Save reading progress dynamically
    LaunchedEffect(scrollState.value) {
        val maxScroll = scrollState.maxValue
        if (maxScroll > 0 && !isPageModeActive) {
            val progress = scrollState.value.toFloat() / maxScroll
            viewModel.saveChapterProgress(chapter.id, progress)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(themeColors.background)
            .testTag("novel_reader_root")
    ) {

        // --- CORE PROSE BODY CONTENT ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var dragAccumulator = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulator = 0f },
                        onDragEnd = {
                            if (dragAccumulator < -100f) {
                                // Swipe Left (Next)
                                if (isPageModeActive) {
                                    if (currentPageIndex < pagesCount - 1) {
                                        currentPageIndex++
                                    } else {
                                        viewModel.navigateToNextChapter()
                                        currentPageIndex = 0
                                    }
                                } else {
                                    viewModel.navigateToNextChapter()
                                }
                            } else if (dragAccumulator > 100f) {
                                // Swipe Right (Prev)
                                if (isPageModeActive) {
                                    if (currentPageIndex > 0) {
                                        currentPageIndex--
                                    } else {
                                        viewModel.navigateToPrevChapter()
                                        currentPageIndex = 0
                                    }
                                } else {
                                    viewModel.navigateToPrevChapter()
                                }
                            }
                        }
                    ) { _, dragAmount ->
                        dragAccumulator += dragAmount
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            // Tap center / screen to reveal floating menu overlay directly!
                            isFloatingMenuOpen = !isFloatingMenuOpen
                        }
                    )
                }
                .then(if (!isPageModeActive) Modifier.verticalScroll(scrollState) else Modifier)
                .padding(start = margins.dp, end = margins.dp, top = 92.dp, bottom = 104.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = readerMaxWidth.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Paragraph rendering based on paging or scrolling mode
                    val visibleParagraphs = if (isPageModeActive) {
                        val start = currentPageIndex * 2
                        val end = (start + 2).coerceAtMost(paragraphs.size)
                        if (paragraphs.isNotEmpty() && start < paragraphs.size) {
                            paragraphs.subList(start, end)
                        } else {
                            paragraphs
                        }
                    } else {
                        paragraphs
                    }

                    visibleParagraphs.forEach { para ->
                        val annotatedPara = remember(para, highlightsList) {
                            androidx.compose.ui.text.buildAnnotatedString {
                                append(para)
                                highlightsList.forEach { hl ->
                                    if (hl.chapterId == chapter.id) {
                                        var startIndex = para.indexOf(hl.text)
                                        while (startIndex != -1) {
                                            val endIndex = startIndex + hl.text.length
                                            addStyle(
                                                style = androidx.compose.ui.text.SpanStyle(
                                                    background = parseHexColor(hl.colorHex, 0.45f),
                                                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                                ),
                                                start = startIndex,
                                                end = endIndex
                                            )
                                            addStringAnnotation(
                                                tag = "HIGHLIGHT_ID",
                                                annotation = hl.id,
                                                start = startIndex,
                                                end = endIndex
                                            )
                                            startIndex = para.indexOf(hl.text, endIndex)
                                            if (hl.text.isEmpty()) break
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = annotatedPara,
                            fontFamily = activeFontFamily,
                            fontWeight = activeFontWeight,
                            fontSize = fontSize.sp,
                            color = themeColors.textColor,
                            lineHeight = (fontSize * lineSpacing).sp,
                            textAlign = textAlignment,
                            onTextLayout = { layoutResult ->
                                textLayoutResults[para] = layoutResult
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = (fontSize * 0.45f).dp)
                                .pointerInput(para) {
                                    detectTapGestures(
                                        onTap = {
                                            isFloatingMenuOpen = !isFloatingMenuOpen
                                        },
                                        onLongPress = { tapOffset ->
                                            val layoutResult = textLayoutResults[para]
                                            if (layoutResult != null) {
                                                val charOffset = layoutResult.getOffsetForPosition(tapOffset)
                                                if (charOffset >= 0 && charOffset < para.length) {
                                                    val annotations = annotatedPara.getStringAnnotations(
                                                        tag = "HIGHLIGHT_ID",
                                                        start = charOffset,
                                                        end = charOffset
                                                    )
                                                    val existingId = annotations.firstOrNull()?.item
                                                    if (existingId != null) {
                                                        val hl = highlightsList.find { it.id == existingId }
                                                        if (hl != null) {
                                                            editingHighlightId = hl.id
                                                            editingHighlightText = hl.text
                                                            editingHighlightNote = hl.note
                                                            editingHighlightColor = hl.colorHex
                                                            isEditHighlightDialogOpen = true
                                                            helperToastMessage = "Manage Saved Highlight"
                                                        }
                                                    } else {
                                                        selectedParaText = para
                                                        selectedParaIndex = paragraphs.indexOf(para)
                                                        val wordRange = findWordRange(para, charOffset)
                                                        selectionRange = wordRange
                                                        selectedText = para.substring(wordRange.first, wordRange.second)
                                                        
                                                        highlightNote = ""
                                                        selectedColorHex = "FFE082"
                                                        isSelectionOverlayOpen = true
                                                        helperToastMessage = "Text selection opened"
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                        )
                    }

                    Spacer(modifier = Modifier.height(30.dp))

                    Text(
                        text = "— End of Excerpt —\nTap anywhere or use the menu indicators directly.",
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        color = themeColors.textColor.copy(alpha = 0.45f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // --- FIXED TOP TITLE BAR (FAITHFUL TO SCREENSHOT 1) ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(themeColors.background)
                .statusBarsPadding()
                .padding(top = 10.dp, bottom = 6.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = themeColors.textColor.copy(alpha = 0.7f)
                    )
                }
                Text(
                    text = book.title,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = themeColors.textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    viewModel.toggleBookmark(book.id)
                    helperToastMessage = if (book.isBookmarked) "Removed Bookmark" else "Added Bookmark!"
                }) {
                    Icon(
                        imageVector = if (book.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (book.isBookmarked) WarmOrangeAccent else themeColors.textColor.copy(alpha = 0.7f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            // Minimal graphic ornamental line under fixed top title
            Text(
                text = "— ——— ❖ ——— —",
                fontSize = 13.sp,
                color = themeColors.textColor.copy(alpha = 0.4f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // --- FIXED BOTTOM NAVIGATION CONTROLS (FAITHFUL TO SCREENSHOT 1 & 2) ---
        Surface(
            color = themeColors.background,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Pages / Progress percentage indicator row
                val currentPercent = if (isPageModeActive) {
                    ((currentPageIndex.toFloat() / (pagesCount - 1).coerceAtLeast(1)) * 100).toInt()
                } else {
                    if (scrollState.maxValue > 0) {
                        ((scrollState.value.toFloat() / scrollState.maxValue) * 100).toInt()
                    } else 0
                }
                Text(
                    text = if (isPageModeActive) "Page ${currentPageIndex + 1} of $pagesCount ($currentPercent%)" else "Scroll Progress: $currentPercent%",
                    fontSize = 11.sp,
                    color = themeColors.textColor.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                // Navigation Bar pill shape row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(themeColors.paperColor, RoundedCornerShape(27.dp))
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Option: Bookmarks / Highlights instant quick trigger
                    IconButton(onClick = {
                        viewModel.addHighlight(
                            text = "Chapter Note Point: studying ${chapter.title}",
                            note = "Quick reader mark",
                            colorHex = "FFE082"
                        )
                        helperToastMessage = "Line Highlight saved!"
                    }) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Highlights",
                            tint = themeColors.textColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Middle Left Option: Search icon within current book
                    IconButton(onClick = { isSearchWithinBookOpen = true }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = themeColors.textColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Centered pill representing reading stats contents
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(themeColors.controlBg)
                            .clickable { isChaptersOpen = true }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "Chapters Contents",
                            tint = themeColors.textColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Contents • $currentPercent%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textColor
                        )
                    }

                    // Right Option: Floating menu launcher
                    IconButton(
                        onClick = { isFloatingMenuOpen = true },
                        modifier = Modifier.testTag("reader_menu_launcher")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Menu Setting Launcher",
                            tint = themeColors.textColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // --- FLOATING CONTEXTUAL MENU OVERLAY (FAITHFUL TO SCREENSHOT 2) ---
        if (isFloatingMenuOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable { isFloatingMenuOpen = false }
            )

            val progressPercent = if (isPageModeActive) {
                ((currentPageIndex.toFloat() / (pagesCount - 1).coerceAtLeast(1)) * 100).toInt()
            } else {
                if (scrollState.maxValue > 0) {
                    ((scrollState.value.toFloat() / scrollState.maxValue) * 100).toInt()
                } else 0
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 100.dp)
                    .width(270.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(themeColors.paperColor)
                    .border(1.dp, themeColors.textColor.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Table of Chapters Option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            isFloatingMenuOpen = false
                            isChaptersOpen = true
                        }
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = themeColors.textColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Contents • $progressPercent%", fontSize = 13.sp, color = themeColors.textColor, fontWeight = FontWeight.SemiBold)
                    }
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = themeColors.textColor.copy(alpha = 0.4f), modifier = Modifier.size(14.dp))
                }

                Divider(color = themeColors.textColor.copy(alpha = 0.08f))

                // Bookmarks & Highlights Option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            isFloatingMenuOpen = false
                            isBookmarksOpen = true
                        }
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = themeColors.textColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Bookmarks & Highlights", fontSize = 13.sp, color = themeColors.textColor, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .background(themeColors.controlBg, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("${highlightsList.size}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = themeColors.textColor)
                    }
                }

                Divider(color = themeColors.textColor.copy(alpha = 0.08f))

                // Search novel option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            isFloatingMenuOpen = false
                            isSearchWithinBookOpen = true
                        }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = themeColors.textColor, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Search Book", fontSize = 13.sp, color = themeColors.textColor, fontWeight = FontWeight.SemiBold)
                }

                Divider(color = themeColors.textColor.copy(alpha = 0.08f))

                // Themes & Settings option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            isFloatingMenuOpen = false
                            isThemesSettingsOpen = true
                        }
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = themeColors.textColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Themes & Settings", fontSize = 13.sp, color = themeColors.textColor, fontWeight = FontWeight.SemiBold)
                    }
                    Text("Aa", fontSize = 11.sp, color = themeColors.textColor.copy(alpha = 0.5f), fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Float elements mini-bar row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeColors.controlBg, RoundedCornerShape(10.dp))
                        .padding(vertical = 4.dp, horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        val shareIntent = android.content.Intent().apply {
                            action = android.content.Intent.ACTION_SEND
                            putExtra(android.content.Intent.EXTRA_TEXT, "Read webnovel progress:\n${book.title} - ${chapter.title}")
                            type = "text/plain"
                        }
                        context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Excerpt"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = themeColors.textColor, modifier = Modifier.size(16.dp))
                    }

                    IconButton(onClick = {
                        coroutineScope.launch {
                            scrollState.scrollTo(0)
                            currentPageIndex = 0
                        }
                        helperToastMessage = "Progress reset!"
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "RefreshProgress", tint = themeColors.textColor, modifier = Modifier.size(16.dp))
                    }

                    IconButton(onClick = {
                        viewModel.toggleBookmark(book.id)
                        helperToastMessage = if (book.isBookmarked) "Removed Bookmark" else "Added Bookmark!"
                    }) {
                        Icon(
                            imageVector = if (book.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save Book",
                            tint = if (book.isBookmarked) WarmOrangeAccent else themeColors.textColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // --- THEMES & SETTINGS SLIDE-UP BOTTOM SHEET (FAITHFUL TO SCREENSHOT 3) ---
        if (isThemesSettingsOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable { isThemesSettingsOpen = false }
            )

            Surface(
                color = themeColors.paperColor,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier
                    .fillModifier()
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .border(1.dp, themeColors.textColor.copy(alpha = 0.12f), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .testTag("themes_settings_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Closable Setting Title Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Themes & Settings",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = themeColors.textColor
                            )
                            Text(
                                text = "Original Options >",
                                fontSize = 11.sp,
                                color = themeColors.textColor.copy(alpha = 0.55f)
                            )
                        }

                        IconButton(onClick = { isThemesSettingsOpen = false }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close sheet",
                                tint = themeColors.textColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Buttons text size and Layout modes inside background panel card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(themeColors.controlBg, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Text Size controls: AA small and large
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text(
                                    text = "A",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = themeColors.textColor,
                                    modifier = Modifier
                                        .clickable {
                                            val newS = (fontSize - 1f).coerceAtLeast(12f)
                                            viewModel.readerFontSize.value = newS
                                        }
                                        .padding(6.dp)
                                )
                                Text(
                                    text = "${fontSize.toInt()}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = themeColors.textColor
                                )
                                Text(
                                    text = "A",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = themeColors.textColor,
                                    modifier = Modifier
                                        .clickable {
                                            val newS = (fontSize + 1f).coerceAtMost(32f)
                                            viewModel.readerFontSize.value = newS
                                        }
                                        .padding(6.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(20.dp)
                                    .background(themeColors.textColor.copy(alpha = 0.15f))
                            )

                            // Cycle Margins representation
                            IconButton(onClick = {
                                val nextM = when (margins) {
                                    8 -> 16
                                    16 -> 24
                                    24 -> 32
                                    else -> 8
                                }
                                viewModel.readerMargins.value = nextM
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = "Quick Margins Toggle",
                                    tint = themeColors.textColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(20.dp)
                                    .background(themeColors.textColor.copy(alpha = 0.15f))
                            )

                            // Quick Dark Mode toggling icon representation
                            IconButton(onClick = {
                                if (themeName == "Quiet" || themeName == "Dark") {
                                    viewModel.readerTheme.value = "Original"
                                    viewModel.readerFontFamily.value = "Bookerly"
                                } else {
                                    viewModel.readerTheme.value = "Quiet"
                                    viewModel.readerFontFamily.value = "System Mono"
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Contrast,
                                    contentDescription = "Dark mode switcher",
                                    tint = themeColors.textColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3x2 rectangular Grid cards representing Theme palettes
                    Text(
                        text = "Theme Palette Preset",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeColors.textColor.copy(alpha = 0.5f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    val themeMatrix = listOf(
                        Triple("Original", Color(0xFFF9F6F0), "Aa\nOriginal"),
                        Triple("Quiet", Color(0xFF19191D), "Aa\nQuiet"),
                        Triple("Paper", Color(0xFFF0E5CE), "Aa\nPaper"),
                        Triple("Bold", Color(0xFFFFFFFF), "Aa\nBold"),
                        Triple("Calm", Color(0xFFFCDDCE), "Aa\nCalm"),
                        Triple("Focus", Color(0xFFDCEDDE), "Aa\nFocus")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            themeMatrix.take(3).forEach { (tName, bgColor, label) ->
                                val active = themeName == tName
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bgColor)
                                        .border(
                                            width = if (active) 2.dp else 1.dp,
                                            color = if (active) WarmOrangeAccent else themeColors.textColor.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            viewModel.readerTheme.value = tName
                                            when (tName) {
                                                "Original" -> viewModel.readerFontFamily.value = "Bookerly"
                                                "Quiet" -> viewModel.readerFontFamily.value = "System Mono"
                                                "Paper" -> viewModel.readerFontFamily.value = "Literata"
                                                "Bold" -> viewModel.readerFontFamily.value = "Noto Serif"
                                                "Calm" -> viewModel.readerFontFamily.value = "Poppins"
                                                "Focus" -> viewModel.readerFontFamily.value = "Montserrat"
                                            }
                                        }
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        color = if (tName == "Quiet") Color.White else Color(0xFF2C2C2C)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            themeMatrix.drop(3).forEach { (tName, bgColor, label) ->
                                val active = themeName == tName
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bgColor)
                                        .border(
                                            width = if (active) 2.dp else 1.dp,
                                            color = if (active) WarmOrangeAccent else themeColors.textColor.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            viewModel.readerTheme.value = tName
                                            when (tName) {
                                                "Original" -> viewModel.readerFontFamily.value = "Bookerly"
                                                "Quiet" -> viewModel.readerFontFamily.value = "System Mono"
                                                "Paper" -> viewModel.readerFontFamily.value = "Literata"
                                                "Bold" -> viewModel.readerFontFamily.value = "Noto Serif"
                                                "Calm" -> viewModel.readerFontFamily.value = "Poppins"
                                                "Focus" -> viewModel.readerFontFamily.value = "Montserrat"
                                            }
                                        }
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        color = Color(0xFF2C2C2C)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Alignment selections and Page mode toggle
                    Card(
                        colors = CardDefaults.cardColors(containerColor = themeColors.controlBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Column representing Alignments
                            Column {
                                Text("Prose Alignment", fontSize = 10.sp, color = themeColors.textColor.copy(alpha = 0.6f))
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(TextAlign.Left, TextAlign.Center, TextAlign.Justify).forEach { align ->
                                        val isSel = textAlignment == align
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSel) themeColors.textColor else Color.Transparent)
                                                .clickable { textAlignment = align }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = when (align) {
                                                    TextAlign.Left -> "Left"
                                                    TextAlign.Center -> "Center"
                                                    else -> "Justify"
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) themeColors.background else themeColors.textColor
                                            )
                                        }
                                    }
                                }
                            }

                            // Swipe Animation vs standard Continuous scroll config
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Page Browsing Style", fontSize = 10.sp, color = themeColors.textColor.copy(alpha = 0.6f))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isPageModeActive) "Paged (Swipe)" else "Scroll Mode",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.textColor
                                    )
                                    Switch(
                                        checked = isPageModeActive,
                                        onCheckedChange = { isPageModeActive = it },
                                        modifier = Modifier.scale(0.85f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- SEARCH INSIDE NOVEL DRAWER ---
        if (isSearchWithinBookOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable { isSearchWithinBookOpen = false }
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = themeColors.paperColor),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Search Book Prose", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = themeColors.textColor)
                        IconButton(onClick = { isSearchWithinBookOpen = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close search", tint = themeColors.textColor)
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Look up words in text...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = themeColors.textColor) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = themeColors.textColor,
                            unfocusedTextColor = themeColors.textColor,
                            focusedBorderColor = WarmOrangeAccent,
                            unfocusedBorderColor = themeColors.textColor.copy(alpha = 0.2f)
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val searchMatches = remember(searchQuery, chapter.content) {
                        if (searchQuery.length < 2) emptyList<String>()
                        else {
                            chapter.content.split("\n\n")
                                .filter { it.contains(searchQuery, ignoreCase = true) }
                        }
                    }

                    if (searchQuery.length >= 2) {
                        Text(
                            text = "${searchMatches.size} results in text:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textColor.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.heightIn(max = 160.dp)
                        ) {
                            items(searchMatches) { occurrence ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = themeColors.controlBg),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            isSearchWithinBookOpen = false
                                            helperToastMessage = "Navigated to paragraph!"
                                        }
                                ) {
                                    Text(
                                        text = occurrence.trim().take(110) + "...",
                                        fontSize = 12.sp,
                                        color = themeColors.textColor,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text("Add at least 2 char query to inspect the chapters.", fontSize = 11.sp, color = themeColors.textColor.copy(alpha = 0.5f))
                    }
                }
            }
        }

        // --- BOOKMARKS & HIGHLIGHTS SCREEN DRAWER VIA VIEWMODEL ---
        if (isBookmarksOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable { isBookmarksOpen = false }
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = themeColors.paperColor),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Saved Highlights & Marks (${highlightsList.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = themeColors.textColor)
                        IconButton(onClick = { isBookmarksOpen = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = themeColors.textColor)
                        }
                    }

                    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsState()
                    val userEmail by viewModel.userEmail.collectAsState()
                    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsState()
                    
                    var tempEmailInput by remember { mutableStateOf("") }
                    var tempPasswordInput by remember { mutableStateOf("") }
                    var showAuthInputFields by remember { mutableStateOf(false) }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = themeColors.controlBg.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isUserLoggedIn) Icons.Default.CloudQueue else Icons.Default.CloudOff,
                                        contentDescription = "Cloud Status",
                                        tint = if (isUserLoggedIn) MaterialTheme.colorScheme.primary else themeColors.textColor.copy(alpha = 0.5f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Cloud Sync (Firebase/Supabase)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.textColor
                                    )
                                }
                                
                                Box(
                                    modifier = Modifier
                                        .background(
                                            color = if (isUserLoggedIn) MaterialTheme.colorScheme.primaryContainer else themeColors.controlBg,
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = cloudSyncStatus,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isUserLoggedIn) MaterialTheme.colorScheme.onPrimaryContainer else themeColors.textColor.copy(alpha = 0.6f)
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            if (isUserLoggedIn) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = "Active Account:", fontSize = 10.sp, color = themeColors.textColor.copy(alpha = 0.5f))
                                        Text(text = userEmail, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = themeColors.textColor)
                                    }
                                    
                                    TextButton(
                                        onClick = {
                                            viewModel.logoutSync()
                                            helperToastMessage = "Logged out from Cloud synchronization"
                                        },
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Disconnect", color = Color.Red, fontSize = 11.sp)
                                    }
                                }
                            } else {
                                if (!showAuthInputFields) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Highlights saved locally only. Link credentials to sync across devices.",
                                            fontSize = 10.sp,
                                            color = themeColors.textColor.copy(alpha = 0.6f),
                                            modifier = Modifier.weight(1f)
                                        )
                                        
                                        Button(
                                            onClick = { showAuthInputFields = true },
                                            modifier = Modifier.height(28.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("Connect Cloud", fontSize = 10.sp)
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = tempEmailInput,
                                            onValueChange = { tempEmailInput = it },
                                            placeholder = { Text("cloud-account@domain.com") },
                                            label = { Text("Firebase Sync Email", fontSize = 9.sp) },
                                            leadingIcon = { Icon(Icons.Default.Email, null, modifier = Modifier.size(12.dp)) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = themeColors.textColor,
                                                unfocusedTextColor = themeColors.textColor,
                                                focusedBorderColor = WarmOrangeAccent,
                                                unfocusedBorderColor = themeColors.textColor.copy(alpha = 0.2f)
                                            )
                                        )
                                        
                                        OutlinedTextField(
                                            value = tempPasswordInput,
                                            onValueChange = { tempPasswordInput = it },
                                            placeholder = { Text("••••••••") },
                                            label = { Text("Access Key", fontSize = 9.sp) },
                                            leadingIcon = { Icon(Icons.Default.Lock, null, modifier = Modifier.size(12.dp)) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = themeColors.textColor,
                                                unfocusedTextColor = themeColors.textColor,
                                                focusedBorderColor = WarmOrangeAccent,
                                                unfocusedBorderColor = themeColors.textColor.copy(alpha = 0.2f)
                                            )
                                        )
                                        
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(onClick = { showAuthInputFields = false }) {
                                                Text("Cancel", fontSize = 11.sp, color = themeColors.textColor.copy(alpha = 0.5f))
                                            }
                                            
                                            Spacer(modifier = Modifier.width(8.dp))
                                            
                                            Button(
                                                onClick = {
                                                    if (tempEmailInput.contains("@")) {
                                                        viewModel.loginAndSync(tempEmailInput)
                                                        showAuthInputFields = false
                                                        helperToastMessage = "Connecting with Firebase Server..."
                                                    } else {
                                                        helperToastMessage = "Please enter standard email."
                                                    }
                                                },
                                                modifier = Modifier.height(28.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text("Start Sync", fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    if (highlightsList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No saved highlight found.", fontSize = 12.sp, color = themeColors.textColor.copy(alpha = 0.5f))
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.heightIn(max = 220.dp)
                        ) {
                            items(highlightsList) { highlight ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = themeColors.controlBg),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            isBookmarksOpen = false
                                            val paraIdx = paragraphs.indexOfFirst { it.contains(highlight.text) }
                                            if (paraIdx != -1) {
                                                coroutineScope.launch {
                                                    val ratio = paraIdx.toFloat() / paragraphs.size
                                                    val destScroll = (scrollState.maxValue * ratio).toInt()
                                                    scrollState.animateScrollTo(destScroll)
                                                    helperToastMessage = "Scrolled to highlight!"
                                                }
                                            } else {
                                                helperToastMessage = "Highlight in other chapter section"
                                            }
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(parseHexColor(highlight.colorHex, 1f))
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = highlight.text,
                                                        fontSize = 12.sp,
                                                        fontStyle = FontStyle.Italic,
                                                        color = themeColors.textColor,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                
                                                Spacer(modifier = Modifier.height(2.dp))
                                                
                                                val descText = remember(highlight) {
                                                    val formattedDate = java.text.SimpleDateFormat("MMM dd, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(highlight.timestamp))
                                                    "${chapter.title} • $formattedDate"
                                                }
                                                Text(
                                                    text = descText,
                                                    fontSize = 9.sp,
                                                    color = themeColors.textColor.copy(alpha = 0.5f)
                                                )
                                            }
                                            
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        editingHighlightId = highlight.id
                                                        editingHighlightText = highlight.text
                                                        editingHighlightNote = highlight.note
                                                        editingHighlightColor = highlight.colorHex
                                                        isEditHighlightDialogOpen = true
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Highlight Note", tint = themeColors.textColor.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                                                }
                                                
                                                IconButton(
                                                    onClick = {
                                                        viewModel.deleteHighlight(highlight.id)
                                                        viewModel.forceTriggerCloudSync()
                                                        helperToastMessage = "Highlight deleted"
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete Highlight", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                        
                                        if (highlight.note.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = themeColors.paperColor.copy(alpha = 0.6f)),
                                                shape = RoundedCornerShape(4.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = highlight.note,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = WarmOrangeAccent,
                                                    modifier = Modifier.padding(6.dp)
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

        // --- TABLE OF CONTENTS CHAPTER LIST VIEW DRAWER ---
        if (isChaptersOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable { isChaptersOpen = false }
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = themeColors.paperColor),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("List of Chapters (Table of Contents)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = themeColors.textColor)
                        IconButton(onClick = { isChaptersOpen = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = themeColors.textColor)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.heightIn(max = 250.dp)
                    ) {
                        items(chaptersList) { chap ->
                            val currentActive = chap.id == chapter.id
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (currentActive) MaterialTheme.colorScheme.primaryContainer else themeColors.controlBg.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        isChaptersOpen = false
                                        viewModel.selectChapter(chap)
                                        currentPageIndex = 0
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = chap.title,
                                        fontWeight = if (currentActive) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = if (currentActive) MaterialTheme.colorScheme.onPrimaryContainer else themeColors.textColor
                                    )
                                    if (currentActive) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Active Chapter",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- FLOATING TEXT SELECTION OVERLAY (M3 CUSTOM FLOATING MENU) ---
        if (isSelectionOverlayOpen && selectedParaText.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.12f))
                    .clickable { isSelectionOverlayOpen = false } // Dismiss on outer click
            )
            
            Surface(
                color = themeColors.paperColor,
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 110.dp)
                    .border(1.dp, themeColors.textColor.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .clickable(enabled = false) {} // Prevent click-through
                    .testTag("selection_overlay_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.BorderColor,
                                contentDescription = null,
                                tint = WarmOrangeAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Reader Highlight Tool",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = themeColors.textColor
                            )
                        }
                        
                        IconButton(
                            onClick = { isSelectionOverlayOpen = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = themeColors.textColor.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Selected text block preview
                    Card(
                        colors = CardDefaults.cardColors(containerColor = themeColors.controlBg),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "\"$selectedText\"",
                                fontSize = 12.sp,
                                fontStyle = FontStyle.Italic,
                                color = themeColors.textColor,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            
                            Spacer(modifier = Modifier.height(4.dp))
                            
                            // Fine adjustment buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Adjust selection start & end:",
                                    fontSize = 10.sp,
                                    color = themeColors.textColor.copy(alpha = 0.5f)
                                )
                                
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    // Start index shift back
                                    IconButton(
                                        onClick = {
                                            val start = (selectionRange?.first ?: 0) - 1
                                            if (start >= 0) {
                                                val end = selectionRange?.second ?: selectedParaText.length
                                                selectionRange = Pair(start, end)
                                                selectedText = selectedParaText.substring(start, end)
                                            }
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowLeft, "Shift Start Back", tint = themeColors.textColor, modifier = Modifier.size(16.dp))
                                    }
                                    
                                    // Start index shift forward
                                    IconButton(
                                        onClick = {
                                            val start = (selectionRange?.first ?: 0) + 1
                                            val end = selectionRange?.second ?: selectedParaText.length
                                            if (start < end) {
                                                selectionRange = Pair(start, end)
                                                selectedText = selectedParaText.substring(start, end)
                                            }
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowRight, "Shift Start Forward", tint = themeColors.textColor, modifier = Modifier.size(16.dp))
                                    }
                                    
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(14.dp)
                                            .background(themeColors.textColor.copy(alpha = 0.2f))
                                            .align(Alignment.CenterVertically)
                                    )
                                    
                                    // End index shift back
                                    IconButton(
                                        onClick = {
                                            val start = selectionRange?.first ?: 0
                                            val end = (selectionRange?.second ?: selectedParaText.length) - 1
                                            if (end > start) {
                                                selectionRange = Pair(start, end)
                                                selectedText = selectedParaText.substring(start, end)
                                            }
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowLeft, "Shift End Back", tint = themeColors.textColor, modifier = Modifier.size(16.dp))
                                    }
                                    
                                    // End index shift forward
                                    IconButton(
                                        onClick = {
                                            val start = selectionRange?.first ?: 0
                                            val end = (selectionRange?.second ?: selectedParaText.length) + 1
                                            if (end <= selectedParaText.length) {
                                                selectionRange = Pair(start, end)
                                                selectedText = selectedParaText.substring(start, end)
                                            }
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowRight, "Shift End Forward", tint = themeColors.textColor, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Quick Selector Helper Options Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Select Word", "Select Sentence", "Select All").forEach { opt ->
                            val textValue = when (opt) {
                                "Select Word" -> "Word"
                                "Select Sentence" -> "Sentence"
                                else -> "All"
                            }
                            Button(
                                onClick = {
                                    val index = (selectionRange?.first ?: 0).coerceIn(0, selectedParaText.length - 1)
                                    when (opt) {
                                        "Select Word" -> {
                                            val range = findWordRange(selectedParaText, index)
                                            selectionRange = range
                                            selectedText = selectedParaText.substring(range.first, range.second)
                                        }
                                        "Select Sentence" -> {
                                            val range = findSentenceRange(selectedParaText, index)
                                            selectionRange = range
                                            selectedText = selectedParaText.substring(range.first, range.second)
                                        }
                                        "Select All" -> {
                                            selectionRange = Pair(0, selectedParaText.length)
                                            selectedText = selectedParaText
                                        }
                                    }
                                    helperToastMessage = "$opt Chosen"
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = themeColors.controlBg,
                                    contentColor = themeColors.textColor
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                            ) {
                                Text(textValue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Note & Custom Highlights color selectors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Markup Color Code:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = themeColors.textColor.copy(alpha = 0.6f))
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val colorTags = listOf(
                                "FFE082" to Color(0xFFFFE082), // Yellow
                                "FFCDD2" to Color(0xFFFFCDD2), // Coral Red
                                "B3E5FC" to Color(0xFFB3E5FC), // Blue
                                "C8E6C9" to Color(0xFFC8E6C9), // Mint Green
                                "FFE0B2" to Color(0xFFFFE0B2)  // Orange
                            )
                            colorTags.forEach { (hexStr, defColor) ->
                                val active = selectedColorHex == hexStr
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(defColor)
                                        .border(
                                            width = if (active) 2.dp else 1.dp,
                                            color = if (active) WarmOrangeAccent else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColorHex = hexStr }
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Note input
                    OutlinedTextField(
                        value = highlightNote,
                        onValueChange = { highlightNote = it },
                        placeholder = { Text("Write a quick reader note (Optional)...", fontSize = 11.sp, color = themeColors.textColor.copy(alpha = 0.4f)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = themeColors.textColor),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = themeColors.textColor,
                            unfocusedTextColor = themeColors.textColor,
                            focusedBorderColor = WarmOrangeAccent,
                            unfocusedBorderColor = themeColors.textColor.copy(alpha = 0.2f),
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Highlight prominent button & Copy button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(selectedText))
                                helperToastMessage = "Copied selected text!"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = themeColors.controlBg,
                                contentColor = themeColors.textColor
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        Button(
                            onClick = {
                                if (selectedText.isNotBlank()) {
                                    viewModel.addHighlight(
                                        text = selectedText,
                                        note = highlightNote,
                                        colorHex = selectedColorHex
                                    )
                                    isSelectionOverlayOpen = false
                                    helperToastMessage = "Saved highlight with visual markup!"
                                    viewModel.forceTriggerCloudSync()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.5f)
                                .height(40.dp)
                                .testTag("save_highlight_action_btn")
                        ) {
                            Icon(Icons.Default.BorderColor, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Highlight", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // --- EDIT HIGHLIGHT DIALOG MODAL ---
        if (isEditHighlightDialogOpen && editingHighlightId != null) {
            AlertDialog(
                onDismissRequest = { isEditHighlightDialogOpen = false },
                title = { Text("Manage Saved Highlight", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = themeColors.textColor) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "\"$editingHighlightText\"",
                            fontSize = 12.sp,
                            fontStyle = FontStyle.Italic,
                            color = themeColors.textColor.copy(alpha = 0.8f)
                        )
                        
                        OutlinedTextField(
                            value = editingHighlightNote,
                            onValueChange = { editingHighlightNote = it },
                            placeholder = { Text("Change notes...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = themeColors.textColor,
                                unfocusedTextColor = themeColors.textColor,
                                focusedBorderColor = WarmOrangeAccent,
                                unfocusedBorderColor = themeColors.textColor.copy(alpha = 0.2f)
                            )
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Markup Color:", fontSize = 11.sp, color = themeColors.textColor.copy(alpha = 0.6f))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val colorsM = listOf("FFE082", "FFCDD2", "B3E5FC", "C8E6C9", "FFE0B2")
                                colorsM.forEach { cx ->
                                    val act = editingHighlightColor == cx
                                    val col = when(cx) {
                                        "FFE082" -> Color(0xFFFFE082)
                                        "FFCDD2" -> Color(0xFFFFCDD2)
                                        "B3E5FC" -> Color(0xFFB3E5FC)
                                        "C8E6C9" -> Color(0xFFC8E6C9)
                                        else -> Color(0xFFFFE0B2)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(col)
                                            .border(
                                                width = if (act) 2.dp else 1.dp,
                                                color = if (act) WarmOrangeAccent else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .clickable { editingHighlightColor = cx }
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.addHighlight(
                                text = editingHighlightText,
                                note = editingHighlightNote,
                                colorHex = editingHighlightColor,
                                id = editingHighlightId
                            )
                            isEditHighlightDialogOpen = false
                            helperToastMessage = "Highlight note updated!"
                            viewModel.forceTriggerCloudSync()
                        }
                    ) {
                        Text("Save Changes", color = WarmOrangeAccent, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(
                            onClick = {
                                viewModel.deleteHighlight(editingHighlightId!!)
                                isEditHighlightDialogOpen = false
                                helperToastMessage = "Removed highlight markup!"
                                viewModel.forceTriggerCloudSync()
                            }
                        ) {
                            Text("Delete Highlight", color = Color.Red)
                        }
                        
                        TextButton(onClick = { isEditHighlightDialogOpen = false }) {
                            Text("Cancel", color = themeColors.textColor.copy(alpha = 0.6f))
                        }
                    }
                },
                containerColor = themeColors.paperColor,
                titleContentColor = themeColors.textColor,
                textContentColor = themeColors.textColor
            )
        }

        // --- DIRECT TOAST NOTIFICATIONS ACCENT ---
        helperToastMessage?.let { msg ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 120.dp)
            ) {
                Text(
                    text = msg,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

// Private mathematics helpers for word & sentence offset extraction
private fun parseHexColor(hex: String, alpha: Float = 0.45f): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        val longVal = cleaned.toLong(16)
        if (cleaned.length == 8) {
            Color(longVal)
        } else if (cleaned.length == 6) {
            val a = (alpha * 255).toInt()
            val r = ((longVal shr 16) and 0xFF).toInt()
            val g = ((longVal shr 8) and 0xFF).toInt()
            val b = (longVal and 0xFF).toInt()
            Color(red = r, green = g, blue = b, alpha = a)
        } else {
            Color(0x66FFE082)
        }
    } catch (e: Exception) {
        Color(0x66FFE082)
    }
}

private fun findWordRange(text: String, offset: Int): Pair<Int, Int> {
    if (text.isEmpty()) return 0 to 0
    val idx = offset.coerceIn(0, text.length - 1)
    var start = idx
    while (start > 0 && !text[start - 1].isWhitespace() && text[start - 1] != '—' && text[start - 1] != '"' && text[start - 1] != '\'' && text[start - 1] != ',') {
        start--
    }
    var end = idx
    while (end < text.length && !text[end].isWhitespace() && text[end] != '—' && text[end] != '.' && text[end] != '!' && text[end] != '?' && text[end] != '"' && text[end] != '\'' && text[end] != ',') {
        end++
    }
    return start to end
}

private fun findSentenceRange(text: String, offset: Int): Pair<Int, Int> {
    if (text.isEmpty()) return 0 to 0
    val idx = offset.coerceIn(0, text.length - 1)
    val delimiters = setOf('.', '!', '?', '\n')
    var start = idx
    while (start > 0 && !delimiters.contains(text[start - 1])) {
        start--
    }
    var end = idx
    while (end < text.length && !delimiters.contains(text[end])) {
        end++
    }
    if (end < text.length && delimiters.contains(text[end])) {
        end++
    }
    return start to end
}

// Inline modifier extensions compatibility helper
private fun Modifier.fillModifier(): Modifier = this.heightIn(max = 520.dp)
