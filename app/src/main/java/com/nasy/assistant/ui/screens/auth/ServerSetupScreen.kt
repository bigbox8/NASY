package com.nasy.assistant.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nasy.assistant.data.local.ServerPrefs
import com.nasy.assistant.data.remote.models.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun ServerSetupScreen(onConfigured: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { ServerPrefs.getInstance(context) }
    var host by remember { mutableStateOf(prefs.serverHost) }
    var port by remember { mutableStateOf(if (prefs.serverPort != 0) prefs.serverPort.toString() else "8800") }
    var isChecking by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("NASy", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text("Настройка сервера", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Укажите IP-адрес и порт сервера NASy, развёрнутого на вашем Synology NAS",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = host,
            onValueChange = { host = it.trim() },
            label = { Text("IP-адрес сервера") },
            placeholder = { Text("192.168.1.100") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = port,
            onValueChange = { port = it.filter { c -> c.isDigit() } },
            label = { Text("Порт") },
            placeholder = { Text("8800") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))

        if (statusText.isNotEmpty()) {
            Text(
                statusText,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
        }

        Button(
            onClick = {
                isChecking = true
                statusText = "Проверка подключения..."
                isError = false
                scope.launch {
                    val portInt = port.toIntOrNull() ?: 8800
                    val testUrl = "http://$host:$portInt/api/auth/login"
                    val reachable = withContext(Dispatchers.IO) {
                        try {
                            val conn = URL(testUrl).openConnection() as HttpURLConnection
                            conn.connectTimeout = 5000
                            conn.readTimeout = 5000
                            conn.requestMethod = "POST"
                            conn.connect()
                            // Any response (even 4xx) means server is reachable
                            conn.responseCode > 0
                        } catch (_: Exception) {
                            false
                        }
                    }
                    if (reachable) {
                        prefs.serverHost = host
                        prefs.serverPort = portInt
                        ApiClient.resetApi()
                        statusText = ""
                        onConfigured()
                    } else {
                        statusText = "Не удалось подключиться к $host:$portInt. Проверьте адрес и убедитесь, что сервер NASy запущен."
                        isError = true
                    }
                    isChecking = false
                }
            },
            enabled = host.isNotBlank() && !isChecking,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isChecking) CircularProgressIndicator(modifier = Modifier.size(20.dp))
            else Text("Подключиться")
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Сервер NASy должен быть установлен на вашем Synology NAS.\nПодробнее: github.com/topsha/nasy",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
