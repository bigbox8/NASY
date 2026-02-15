package com.nasy.assistant.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nasy.assistant.data.local.ServerPrefs
import com.nasy.assistant.data.remote.models.ApiClient
import com.nasy.assistant.data.remote.models.NasConfigRequest
import com.nasy.assistant.data.remote.models.bearerToken
import com.nasy.assistant.data.repository.AuthRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(token: String, onBack: () -> Unit, onLogout: () -> Unit, authRepo: AuthRepository) {
    val context = LocalContext.current
    val serverPrefs = remember { ServerPrefs.getInstance(context) }

    var serverHost by remember { mutableStateOf(serverPrefs.serverHost) }
    var serverPort by remember { mutableStateOf(serverPrefs.serverPort.toString()) }

    var nasHost by remember { mutableStateOf("") }
    var nasPort by remember { mutableStateOf("5000") }
    var nasUser by remember { mutableStateOf("") }
    var nasPass by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("") }
    var serverStatusText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            val status = ApiClient.api.nasStatus(bearerToken(token))
            statusText = if (status.status == "connected") "Подключено: ${status.baseUrl ?: ""}"
            else "Не подключено: ${status.detail ?: ""}"
        } catch (e: Exception) { statusText = "Ошибка: ${e.message}" }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Server NASy section
            Text("Сервер NASy", style = MaterialTheme.typography.titleMedium)
            Text(
                "Текущий: ${serverPrefs.serverHost}:${serverPrefs.serverPort}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = serverHost, onValueChange = { serverHost = it.trim() },
                label = { Text("IP-адрес сервера NASy") },
                placeholder = { Text("192.168.1.100") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = serverPort, onValueChange = { serverPort = it.filter { c -> c.isDigit() } },
                label = { Text("Порт NASy") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )

            if (serverStatusText.isNotEmpty()) {
                Text(serverStatusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            Button(
                onClick = {
                    serverPrefs.serverHost = serverHost
                    serverPrefs.serverPort = serverPort.toIntOrNull() ?: 8800
                    ApiClient.resetApi()
                    serverStatusText = "Сервер обновлён: $serverHost:$serverPort"
                },
                enabled = serverHost.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Сохранить адрес сервера") }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            // NAS connection section
            Text("Подключение к Synology NAS", style = MaterialTheme.typography.titleMedium)
            Text(statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            OutlinedTextField(
                value = nasHost, onValueChange = { nasHost = it },
                label = { Text("Хост NAS") }, placeholder = { Text("192.168.1.42") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nasPort, onValueChange = { nasPort = it },
                label = { Text("Порт NAS") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nasUser, onValueChange = { nasUser = it },
                label = { Text("Логин NAS") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nasPass, onValueChange = { nasPass = it },
                label = { Text("Пароль NAS") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    isLoading = true
                    scope.launch {
                        try {
                            ApiClient.api.configureNas(
                                bearerToken(token),
                                NasConfigRequest(nasHost, nasPort.toIntOrNull() ?: 5000, nasUser, nasPass)
                            )
                            statusText = "Настройки NAS сохранены"
                        } catch (e: Exception) { statusText = "Ошибка: ${e.message}" }
                        isLoading = false
                    }
                },
                enabled = nasHost.isNotBlank() && nasUser.isNotBlank() && !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) CircularProgressIndicator(Modifier.size(20.dp))
                else Text("Сохранить настройки NAS")
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            Text("Аккаунт", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(
                onClick = {
                    scope.launch {
                        authRepo.logout()
                        onLogout()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Выйти") }

            Spacer(Modifier.height(16.dp))
            Text(
                "NASy v1.0.0",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
