package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Match edge-to-edge requirements with Android system bars transparency
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                val coroutineScope = rememberCoroutineScope()

                // Hide bottom navigation bar when inside the Novel/Manga readers for pure immersive Kindle-level focus
                val activeRoute = currentDestination?.route ?: ""
                val showNavigationBar = remember(activeRoute) {
                    !activeRoute.contains("reader/")
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        AnimatedVisibility(
                            visible = showNavigationBar,
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                        ) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp,
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .testTag("app_bottom_bar")
                            ) {
                                val navItems = listOf(
                                    BottomNavItem("Home", "home", Icons.Default.Home),
                                    BottomNavItem("Library", "library", Icons.Default.LocalLibrary),
                                    BottomNavItem("Search", "search", Icons.Default.Search),
                                    BottomNavItem("Updates", "updates", Icons.Default.Update),
                                    BottomNavItem("Repo", "repository", Icons.Default.Extension),
                                    BottomNavItem("Stats", "stats", Icons.Default.Whatshot)
                                )

                                navItems.forEach { item ->
                                    val isSelected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                                    NavigationBarItem(
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label, style = MaterialTheme.typography.labelMedium) },
                                        selected = isSelected,
                                        onClick = {
                                            navController.navigate(item.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("bottom_nav_item_${item.route}")
                                    )
                                }
                            }
                        }
                    },
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier
                            .padding(
                                bottom = if (showNavigationBar) innerPadding.calculateBottomPadding() else 0.dp,
                                top = innerPadding.calculateTopPadding()
                            )
                            .fillMaxSize()
                    ) {
                        composable("home") {
                            HomeScreen(
                                viewModel = viewModel,
                                onNavigateToBook = { bookId ->
                                    viewModel.selectBook(bookId)
                                    navController.navigate("detail/$bookId")
                                },
                                onContinueReading = { book ->
                                    viewModel.selectBook(book.id)
                                    // Fetch first chapter details to launch reader directly
                                    coroutineScope.launch {
                                        val firstChap = viewModel.selectedBookChapters.value.firstOrNull() ?: return@launch
                                        viewModel.selectChapter(firstChap)
                                        navController.navigate("reader/${book.id}/${firstChap.id}")
                                    }
                                }
                            )
                        }

                        composable("library") {
                            LibraryScreen(
                                viewModel = viewModel,
                                onNavigateToBook = { bookId ->
                                    viewModel.selectBook(bookId)
                                    navController.navigate("detail/$bookId")
                                }
                            )
                        }

                        composable("search") {
                            SearchScreen(
                                viewModel = viewModel,
                                onNavigateToBook = { bookId ->
                                    viewModel.selectBook(bookId)
                                    navController.navigate("detail/$bookId")
                                }
                            )
                        }

                        composable("updates") {
                            UpdatesScreen(
                                viewModel = viewModel,
                                onReadChapterFromUpdate = { book, chapter ->
                                    viewModel.selectBook(book.id)
                                    viewModel.selectChapter(chapter)
                                    navController.navigate("reader/${book.id}/${chapter.id}")
                                }
                            )
                        }

                        composable("repository") {
                            RepositoryScreen(viewModel = viewModel)
                        }

                        composable("stats") {
                            StatsScreen(viewModel = viewModel)
                        }

                        composable(
                            route = "detail/{bookId}",
                            arguments = listOf(navArgument("bookId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val bookId = backStackEntry.arguments?.getString("bookId") ?: ""
                            BookDetailScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onReadChapter = { chapter ->
                                    viewModel.selectChapter(chapter)
                                    navController.navigate("reader/$bookId/${chapter.id}")
                                },
                                onNavigateToBook = { otherBookId ->
                                    viewModel.selectBook(otherBookId)
                                    navController.navigate("detail/$otherBookId") {
                                        popUpTo("home")
                                    }
                                }
                            )
                        }

                        composable(
                            route = "reader/{bookId}/{chapterId}",
                            arguments = listOf(
                                navArgument("bookId") { type = NavType.StringType },
                                navArgument("chapterId") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val bId = backStackEntry.arguments?.getString("bookId") ?: ""
                            val bookState = viewModel.selectedBook.collectAsState().value
                            val chapterState = viewModel.currentChapter.collectAsState().value

                            if (bookState != null && chapterState != null) {
                                if (bookState.isManga) {
                                    MangaReaderScreen(
                                        viewModel = viewModel,
                                        book = bookState,
                                        chapter = chapterState,
                                        onBack = { navController.popBackStack() }
                                    )
                                } else {
                                    NovelReaderScreen(
                                        viewModel = viewModel,
                                        book = bookState,
                                        chapter = chapterState,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize().background(Color.Black),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class BottomNavItem(
    val label: String,
    val route: String,
    val icon: ImageVector
)
