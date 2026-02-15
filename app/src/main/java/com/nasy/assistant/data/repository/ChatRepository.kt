package com.nasy.assistant.data.repository

import com.nasy.assistant.data.remote.models.ApiClient
import com.nasy.assistant.data.remote.models.ChatRequest
import com.nasy.assistant.data.remote.models.bearerToken

class ChatRepository {
    suspend fun sendMessage(message: String, token: String): String =
        ApiClient.api.chat(bearerToken(token), ChatRequest(message)).response
}
