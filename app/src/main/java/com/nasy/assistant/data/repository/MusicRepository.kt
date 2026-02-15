package com.nasy.assistant.data.repository

import com.nasy.assistant.data.remote.models.*

class MusicRepository {
    suspend fun getSongs(offset: Int = 0, limit: Int = 100, token: String): List<MusicSong> =
        ApiClient.api.musicSongs(bearerToken(token), offset, limit).songs

    suspend fun getAlbums(offset: Int = 0, limit: Int = 100, token: String): List<MusicAlbum> =
        ApiClient.api.musicAlbums(bearerToken(token), offset, limit).albums

    suspend fun getArtists(offset: Int = 0, limit: Int = 100, token: String): List<MusicArtist> =
        ApiClient.api.musicArtists(bearerToken(token), offset, limit).artists

    suspend fun getAlbumSongs(name: String, token: String): List<MusicSong> =
        ApiClient.api.albumSongs(bearerToken(token), name).songs

    suspend fun getArtistSongs(name: String, token: String): List<MusicSong> =
        ApiClient.api.artistSongs(bearerToken(token), name).songs

    suspend fun searchSongs(query: String, token: String): List<MusicSong> =
        ApiClient.api.musicSearch(bearerToken(token), query).songs

    fun streamUrl(path: String, token: String): String =
        ApiClient.musicStreamUrl(path, token)
}
