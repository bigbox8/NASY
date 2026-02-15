package com.nasy.assistant.ui.screens.files

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nasy.assistant.data.remote.models.NasFile
import com.nasy.assistant.data.repository.FilesRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesScreen(token: String) {
    val repo = remember { FilesRepository() }
    var currentPath by remember { mutableStateOf("/") }
    var files by remember { mutableStateOf<List<NasFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun loadFiles(path: String) {
        scope.launch {
            isLoading = true
            try {
                files = repo.listFiles(path, token)
            } catch (_: Exception) { }
            isLoading = false
        }
    }

    fun search(query: String) {
        scope.launch {
            isLoading = true
            isSearching = true
            try {
                files = repo.searchFiles(query, currentPath, token)
            } catch (_: Exception) { }
            isLoading = false
        }
    }

    LaunchedEffect(currentPath) { loadFiles(currentPath) }

    Column(Modifier.fillMaxSize()) {
        // Breadcrumb
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentPath != "/") {
                IconButton(onClick = {
                    isSearching = false
                    searchQuery = ""
                    currentPath = currentPath.substringBeforeLast("/").ifEmpty { "/" }
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад")
                }
            }
            Text(
                currentPath,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Поиск файлов...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = {
                        searchQuery = ""
                        isSearching = false
                        loadFiles(currentPath)
                    }) { Icon(Icons.Default.Close, "Очистить") }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        LaunchedEffect(searchQuery) {
            if (searchQuery.length >= 2) search(searchQuery)
        }

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (files.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Нет файлов", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(files, key = { it.path }) { file ->
                    FileRow(file = file, token = token, repo = repo) {
                        if (file.isFolder) {
                            isSearching = false
                            searchQuery = ""
                            currentPath = file.path
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FileRow(file: NasFile, token: String, repo: FilesRepository, onClick: () -> Unit) {
    val icon = if (file.isFolder) Icons.Default.Folder else Icons.Default.InsertDriveFile
    val imageExts = setOf("jpg", "jpeg", "png", "gif", "bmp", "webp", "heic")
    val ext = file.name.substringAfterLast('.', "").lowercase()
    val isImage = !file.isFolder && ext in imageExts

    ListItem(
        headlineContent = {
            Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = if (!file.isFolder && file.size != null) {
            { Text(formatFileSize(file.size)) }
        } else null,
        leadingContent = {
            if (isImage) {
                AsyncImage(
                    model = repo.thumbUrl(file.path, "small", token),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp)
                )
            } else {
                Icon(icon, null, tint = if (file.isFolder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

private fun formatFileSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes Б"
    bytes < 1024 * 1024 -> "${bytes / 1024} КБ"
    bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} МБ"
    else -> "${"%.1f".format(bytes.toDouble() / (1024 * 1024 * 1024))} ГБ"
}
