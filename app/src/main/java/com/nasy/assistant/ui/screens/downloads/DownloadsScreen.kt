package com.nasy.assistant.ui.screens.downloads

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nasy.assistant.data.remote.models.DownloadTask
import com.nasy.assistant.data.repository.DownloadsRepository
import kotlinx.coroutines.launch

@Composable
fun DownloadsScreen(token: String) {
    val repo = remember { DownloadsRepository() }
    var tasks by remember { mutableStateOf<List<DownloadTask>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showAddDialog by remember { mutableStateOf(false) }
    var newUrl by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun loadTasks() {
        scope.launch {
            isLoading = true
            try { tasks = repo.getTasks(token) } catch (_: Exception) { }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { loadTasks() }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, "Добавить загрузку")
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (tasks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Нет загрузок") }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(tasks, key = { it.id }) { task ->
                        DownloadTaskRow(task = task, onAction = { action ->
                            scope.launch {
                                try { repo.action(task.id, action, token) } catch (_: Exception) { }
                                loadTasks()
                            }
                        })
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Новая загрузка") },
            text = {
                OutlinedTextField(
                    value = newUrl,
                    onValueChange = { newUrl = it },
                    label = { Text("URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newUrl.isNotBlank()) {
                        scope.launch {
                            try { repo.create(newUrl, token = token) } catch (_: Exception) { }
                            newUrl = ""
                            showAddDialog = false
                            loadTasks()
                        }
                    }
                }) { Text("Добавить") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun DownloadTaskRow(task: DownloadTask, onAction: (String) -> Unit) {
    val progress = if (task.size != null && task.size > 0 && task.downloaded != null)
        task.downloaded.toFloat() / task.size else 0f
    val statusIcon = when (task.status) {
        "downloading" -> Icons.Default.Download
        "paused" -> Icons.Default.Pause
        "finished" -> Icons.Default.CheckCircle
        "error" -> Icons.Default.Error
        else -> Icons.Default.HourglassEmpty
    }

    ListItem(
        headlineContent = { Text(task.title, maxLines = 1) },
        supportingContent = {
            Column {
                Text(task.status)
                if (progress > 0) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    )
                }
            }
        },
        leadingContent = { Icon(statusIcon, null) },
        trailingContent = {
            Row {
                when (task.status) {
                    "downloading" -> IconButton(onClick = { onAction("pause") }) { Icon(Icons.Default.Pause, "Пауза") }
                    "paused" -> IconButton(onClick = { onAction("resume") }) { Icon(Icons.Default.PlayArrow, "Продолжить") }
                }
                IconButton(onClick = { onAction("delete") }) { Icon(Icons.Default.Delete, "Удалить") }
            }
        }
    )
}
