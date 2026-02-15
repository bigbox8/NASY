package com.nasy.assistant.data.repository

import com.nasy.assistant.data.remote.models.*

class DownloadsRepository {
    suspend fun getTasks(token: String): List<DownloadTask> =
        ApiClient.api.downloadTasks(bearerToken(token)).tasks

    suspend fun create(uri: String, destination: String? = null, token: String): Boolean =
        ApiClient.api.downloadCreate(bearerToken(token), DownloadCreateRequest(listOf(uri), destination ?: "")).success ?: false

    suspend fun action(id: String, action: String, token: String): Boolean =
        ApiClient.api.downloadAction(bearerToken(token), DownloadActionRequest(listOf(id), action)).success
}
