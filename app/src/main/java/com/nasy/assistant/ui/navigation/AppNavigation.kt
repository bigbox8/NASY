package com.nasy.assistant.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.nasy.assistant.NASyApp
import com.nasy.assistant.data.local.ServerPrefs
import com.nasy.assistant.data.repository.AuthRepository
import com.nasy.assistant.ui.screens.auth.LoginScreen
import com.nasy.assistant.ui.screens.auth.ServerSetupScreen
import com.nasy.assistant.ui.screens.books.BooksScreen
import com.nasy.assistant.ui.screens.chat.ChatScreen
import com.nasy.assistant.ui.screens.downloads.DownloadsScreen
import com.nasy.assistant.ui.screens.files.FilesScreen
import com.nasy.assistant.ui.screens.music.MusicScreen
import com.nasy.assistant.ui.screens.photos.PhotosScreen
import com.nasy.assistant.ui.screens.settings.SettingsScreen

enum class Tab(val label: String, val icon: ImageVector) {
    FILES("Файлы", Icons.Default.Folder),
    MUSIC("Музыка", Icons.Default.MusicNote),
    PHOTOS("Фото", Icons.Default.Photo),
    DOWNLOADS("Загрузки", Icons.Default.Download),
    BOOKS("Книги", Icons.Default.Book),
    CHAT("Ассистент", Icons.Default.Chat),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation() {
    val context = NASyApp.instance
    val serverPrefs = remember { ServerPrefs.getInstance(context) }
    val authRepo = remember { AuthRepository(context) }
    val token by authRepo.token.collectAsStateWithLifecycle(initialValue = null)
    var showSettings by remember { mutableStateOf(false) }
    var serverConfigured by remember { mutableStateOf(serverPrefs.isConfigured) }

    // Step 1: Server setup (first launch)
    if (!serverConfigured) {
        ServerSetupScreen(onConfigured = { serverConfigured = true })
        return
    }

    // Step 2: Login
    if (token == null) {
        LoginScreen(authRepo = authRepo)
        return
    }

    // Step 3: Main app
    val navController = rememberNavController()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    if (showSettings) {
        SettingsScreen(token = token!!, onBack = { showSettings = false }, onLogout = {
            showSettings = false
        }, authRepo = authRepo)
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("NASy") },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Настройки")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.name,
                        onClick = {
                            navController.navigate(tab.name) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.FILES.name,
            modifier = Modifier.padding(padding)
        ) {
            composable(Tab.FILES.name) { FilesScreen(token = token!!) }
            composable(Tab.MUSIC.name) { MusicScreen(token = token!!) }
            composable(Tab.PHOTOS.name) { PhotosScreen(token = token!!) }
            composable(Tab.DOWNLOADS.name) { DownloadsScreen(token = token!!) }
            composable(Tab.BOOKS.name) { BooksScreen(token = token!!) }
            composable(Tab.CHAT.name) { ChatScreen(token = token!!) }
        }
    }
}
