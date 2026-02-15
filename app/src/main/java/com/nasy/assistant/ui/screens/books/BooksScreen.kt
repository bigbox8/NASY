package com.nasy.assistant.ui.screens.books

import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nasy.assistant.data.remote.models.NasFile
import com.nasy.assistant.data.repository.BooksRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

@Composable
fun BooksScreen(token: String) {
    val repo = remember { BooksRepository() }
    val context = LocalContext.current
    var currentPath by remember { mutableStateOf("/") }
    var files by remember { mutableStateOf<List<NasFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isDownloading by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var viewingBookFile by remember { mutableStateOf<File?>(null) }
    val scope = rememberCoroutineScope()

    fun load(path: String) {
        scope.launch {
            isLoading = true
            try { files = repo.listBooks(path, token) } catch (_: Exception) { }
            isLoading = false
        }
    }

    fun openBook(file: NasFile) {
        scope.launch {
            isDownloading = true
            try {
                val url = repo.downloadUrl(file.path, token)
                val localFile = withContext(Dispatchers.IO) {
                    val cacheDir = File(context.cacheDir, "books")
                    cacheDir.mkdirs()
                    val dest = File(cacheDir, file.name)
                    if (!dest.exists() || dest.length() == 0L) {
                        URL(url).openStream().use { input ->
                            dest.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                    dest
                }
                viewingBookFile = localFile
            } catch (e: Exception) {
                Toast.makeText(context, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            }
            isDownloading = false
        }
    }

    // Show book viewer if a file is selected
    if (viewingBookFile != null) {
        BookViewerScreen(
            file = viewingBookFile!!,
            onBack = { viewingBookFile = null }
        )
        return
    }

    LaunchedEffect(currentPath) { load(currentPath) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentPath != "/") {
                IconButton(onClick = {
                    currentPath = currentPath.substringBeforeLast("/").ifEmpty { "/" }
                }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
            }
            Text(currentPath, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Поиск книг...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        LaunchedEffect(searchQuery) {
            if (searchQuery.length >= 2) {
                isLoading = true
                try { files = repo.searchBooks(searchQuery, token) } catch (_: Exception) { }
                isLoading = false
            } else if (searchQuery.isEmpty()) load(currentPath)
        }

        if (isDownloading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (files.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Нет книг") }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(files, key = { it.path }) { file ->
                    val icon = when {
                        file.isFolder -> Icons.Default.Folder
                        file.name.endsWith(".pdf", true) -> Icons.Default.PictureAsPdf
                        file.name.endsWith(".epub", true) -> Icons.Default.Book
                        file.name.endsWith(".fb2", true) -> Icons.Default.MenuBook
                        else -> Icons.Default.Description
                    }
                    ListItem(
                        headlineContent = { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = if (!file.isFolder && file.size != null) {
                            { Text(formatSize(file.size)) }
                        } else null,
                        leadingContent = {
                            Icon(icon, null, tint = if (file.isFolder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        },
                        modifier = Modifier.clickable {
                            if (file.isFolder) currentPath = file.path
                            else openBook(file)
                        }
                    )
                }
            }
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes Б"
    bytes < 1024 * 1024 -> "${bytes / 1024} КБ"
    else -> "${"%.1f".format(bytes.toDouble() / (1024 * 1024))} МБ"
}
