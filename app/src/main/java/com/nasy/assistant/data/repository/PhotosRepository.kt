package com.nasy.assistant.data.repository

import com.nasy.assistant.data.remote.models.*

class PhotosRepository {
    suspend fun getItems(offset: Int = 0, limit: Int = 100, albumId: Int? = null, token: String): List<PhotoItem> =
        ApiClient.api.photoItems(bearerToken(token), offset, limit, albumId).items

    suspend fun getAlbums(offset: Int = 0, limit: Int = 100, token: String): List<PhotoAlbum> =
        ApiClient.api.photoAlbums(bearerToken(token), offset, limit).albums

    suspend fun search(query: String, token: String): List<PhotoItem> =
        ApiClient.api.photoSearch(bearerToken(token), query).items

    fun thumbUrl(itemId: Int, size: String = "sm", cacheKey: String = "", token: String): String =
        ApiClient.photoThumbUrl(itemId, size, cacheKey, token)
}
