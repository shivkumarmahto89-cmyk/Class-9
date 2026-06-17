package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MainViewModel
import com.example.ui.ViewModelFactory
import com.example.ui.admin.AdminDashboardScreen
import com.example.ui.chapters.ChapterDetailScreen
import com.example.ui.chapters.ChaptersScreen
import com.example.ui.downloads.MyDownloadsScreen
import com.example.ui.home.HomeScreen
import com.example.ui.pdfviewer.PdfViewerScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.subjects.SubjectsScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Extract container dependencies
        val app = application as StudyHubApplication
        val container = app.container

        // Create ViewModels from factory
        val viewModelHelper: MainViewModel by viewModels {
            ViewModelFactory(container.repository, container.preferenceManager)
        }
        val adminViewModelHelper: com.example.ui.admin.AdminViewModel by viewModels {
            ViewModelFactory(container.repository, container.preferenceManager)
        }

        // Note: FLAG_SECURE blocks video capturing/rendering inside the cloud streaming emulator.
        // It has been disabled here to guarantee the Admin dashboard screen visually renders under the preview.

        setContent {
            // Read custom application theme preferences
            val themePreference by viewModelHelper.themeState.collectAsState()
            val useDarkTheme = when (themePreference) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }

            // Sync administrative logged-in states
            val isLoggedIn by viewModelHelper.adminLoggedIn.collectAsState()
            androidx.compose.runtime.LaunchedEffect(isLoggedIn) {
                adminViewModelHelper.setLoggedIn(isLoggedIn)
            }

            MyApplicationTheme(darkTheme = useDarkTheme) {
                MainAppHost(
                    viewModel = viewModelHelper,
                    adminViewModel = adminViewModelHelper
                )
            }
        }
    }
}

@Composable
fun MainAppHost(
    viewModel: MainViewModel,
    adminViewModel: com.example.ui.admin.AdminViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Verify if bottom bar should be drawn on the active view
    val bottomBarVisibleTabs = listOf("home", "subjects", "downloads", "settings")
    val showBottomBar = currentRoute in bottomBarVisibleTabs

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    modifier = Modifier.testTag("app_bottom_navigation")
                ) {
                    // 1. Home
                    NavigationBarItem(
                        selected = currentRoute == "home",
                        onClick = {
                            navController.navigate("home") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home Hub") },
                        label = { Text("Home") },
                        modifier = Modifier.testTag("nav_item_home")
                    )

                    // 2. Subjects
                    NavigationBarItem(
                        selected = currentRoute == "subjects",
                        onClick = {
                            navController.navigate("subjects") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Book, contentDescription = "Subjects list") },
                        label = { Text("Subjects") },
                        modifier = Modifier.testTag("nav_item_subjects")
                    )

                    // 3. Saved Downloads
                    NavigationBarItem(
                        selected = currentRoute == "downloads",
                        onClick = {
                            navController.navigate("downloads") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Download, contentDescription = "Saved offline resources") },
                        label = { Text("Downloads") },
                        modifier = Modifier.testTag("nav_item_downloads")
                    )

                    // 4. Settings (Quick setting dashboard, Admin mode trigger inside settings also)
                    NavigationBarItem(
                        selected = currentRoute == "settings",
                        onClick = {
                            navController.navigate("settings") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Syllabus Settings") },
                        label = { Text("Settings") },
                        modifier = Modifier.testTag("nav_item_settings")
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "splash",
            modifier = Modifier.padding(innerPadding)
        ) {
            // Launch Splash screen
            composable("splash") {
                SplashScreen(onNavigateHome = {
                    navController.navigate("home") {
                        popUpTo("splash") { inclusive = true }
                    }
                })
            }

            // Student Main Home Dashboard
            composable("home") {
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToSubjects = { navController.navigate("subjects") },
                    onNavigateToDownloads = { navController.navigate("downloads") },
                    onNavigateToSettings = { navController.navigate("settings") },
                    onNavigateToAdmin = { navController.navigate("admin") },
                    onOpenPdf = { contentId, displayTitle ->
                        navController.navigate("pdf_viewer/$contentId/$displayTitle")
                    }
                )
            }

            // Subject Cards selection
            composable("subjects") {
                SubjectsScreen(
                    viewModel = viewModel,
                    onNavigateToChapters = { subjectId, subjectName ->
                        navController.navigate("chapters/$subjectId/$subjectName")
                    }
                )
            }

            // Chapters List screen
            composable(
                route = "chapters/{subjectId}/{subjectName}",
                arguments = listOf(
                    navArgument("subjectId") { type = NavType.StringType },
                    navArgument("subjectName") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val sId = backStackEntry.arguments?.getString("subjectId") ?: ""
                val sName = backStackEntry.arguments?.getString("subjectName") ?: ""
                ChaptersScreen(
                    subjectId = sId,
                    subjectName = sName,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToChapterDetail = { chapterId, chapterName ->
                        navController.navigate("chapter_detail/$chapterId/$chapterName")
                    }
                )
            }

            // Chapter Resource detail tabs screen (5 Tabs)
            composable(
                route = "chapter_detail/{chapterId}/{chapterName}",
                arguments = listOf(
                    navArgument("chapterId") { type = NavType.StringType },
                    navArgument("chapterName") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val cId = backStackEntry.arguments?.getString("chapterId") ?: ""
                val cName = backStackEntry.arguments?.getString("chapterName") ?: ""
                ChapterDetailScreen(
                    chapterId = cId,
                    chapterName = cName,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenPdf = { contentId, displayTitle ->
                        navController.navigate("pdf_viewer/$contentId/$displayTitle")
                    }
                )
            }

            // Advanced PDF reader screen
            composable(
                route = "pdf_viewer/{contentId}/{title}",
                arguments = listOf(
                    navArgument("contentId") { type = NavType.StringType },
                    navArgument("title") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val cId = backStackEntry.arguments?.getString("contentId") ?: ""
                val pTitle = backStackEntry.arguments?.getString("title") ?: ""
                PdfViewerScreen(
                    contentId = cId,
                    title = pTitle,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            // Downloads Screen
            composable("downloads") {
                MyDownloadsScreen(
                    viewModel = viewModel,
                    onOpenPdf = { contentId, displayTitle ->
                        navController.navigate("pdf_viewer/$contentId/$displayTitle")
                    }
                )
            }

            // Settings tab and information
            composable("settings") {
                SettingsScreen(
                    viewModel = viewModel
                )
            }

            // Hidden Owner Admin Board Panel
            composable("admin") {
                AdminDashboardScreen(
                    viewModel = adminViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
