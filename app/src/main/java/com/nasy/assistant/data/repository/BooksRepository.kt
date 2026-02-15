package com.nasy.assistant.data.repository

import com.nasy.assistant.data.remote.models.ApiClient
import com.nasy.assistant.data.remote.models.NasFile
import com.nasy.assistant.data.remote.models.bearerToken

class BooksRepository {
    suspend fun listBooks(path: String = "/", token: String): List<NasFile> =
        ApiClient.api.books(bearerToken(token), path).files

    suspend fun searchBooks(query: String, token: String): List<NasFile> =
        ApiClient.api.booksSearch(bearerToken(token), query).files

    fun downloadUrl(path: String, token: String): String =
        ApiClient.downloadUrl(path, token)
}
