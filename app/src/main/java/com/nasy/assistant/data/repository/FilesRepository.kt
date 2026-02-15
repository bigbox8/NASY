package com.nasy.assistant.data.repository

import com.nasy.assistant.data.remote.models.ApiClient
import com.nasy.assistant.data.remote.models.NasFile
import com.nasy.assistant.data.remote.models.bearerToken

class FilesRepository {
    suspend fun listFiles(path: String, token: String): List<NasFile> =
        ApiClient.api.nasFiles(bearerToken(token), path).files

    suspend fun searchFiles(query: String, path: String = "/", token: String): List<NasFile> =
        ApiClient.api.nasSearch(bearerToken(token), query, path).files

    fun downloadUrl(path: String, token: String): String =
        ApiClient.downloadUrl(path, token)

    fun thumbUrl(path: String, size: String = "small", token: String): String =
        ApiClient.thumbUrl(path, size, token)
}
