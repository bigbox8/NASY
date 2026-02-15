package com.nasy.assistant.data.remote.models

import com.google.gson.annotations.SerializedName

// Auth
data class AuthRequest(val email: String, val password: String)
data class AuthResponse(
    val token: String,
    @SerializedName("user_id") val userId: Int? = null
)

// NAS Config
data class NasConfigRequest(
    val host: String,
    val port: Int,
    val username: String,
    val password: String,
    val https: Int = 0
)
data class NasConfigResponse(val status: String, val message: String? = null)

// NAS Status
data class NasStatusResponse(
    val status: String,
    @SerializedName("base_url") val baseUrl: String? = null,
    val detail: String? = null
)

// NAS Files
data class NasFile(
    val name: String,
    val path: String,
    @SerializedName("isDir") val isDir: Boolean = false,
    @SerializedName("is_dir") val isDirectory: Boolean = false,
    val size: Long? = null,
    val modified: Long? = null
) {
    val isFolder: Boolean get() = isDir || isDirectory
}
data class NasFilesResponse(val files: List<NasFile>)

// NAS Packages
data class NasPackage(val name: String, val version: String? = null, val running: Boolean? = null)
data class NasPackagesResponse(val packages: List<NasPackage>)

// Music
data class MusicSong(
    val title: String,
    val path: String,
    val artist: String? = null,
    val album: String? = null,
    val duration: Int? = null
)
data class MusicSongsResponse(val songs: List<MusicSong>)

data class MusicAlbum(
    val name: String,
    val artist: String? = null,
    val year: Int? = null,
    @SerializedName("album_art_url") val albumArtUrl: String? = null
)
data class MusicAlbumsResponse(val albums: List<MusicAlbum>)

data class MusicArtist(val name: String)
data class MusicArtistsResponse(val artists: List<MusicArtist>)

// Photos
data class PhotoAlbum(
    val id: Int,
    val name: String,
    @SerializedName("item_count") val itemCount: Int
)
data class PhotoAlbumsResponse(val albums: List<PhotoAlbum>)

data class PhotoItem(
    val id: Int,
    val filename: String,
    val filesize: Long? = null,
    val type: String? = null,
    val time: Long? = null,
    @SerializedName("cache_key") val cacheKey: String? = null,
    val path: String? = null
)
data class PhotoItemsResponse(val items: List<PhotoItem>)

// Downloads
data class DownloadTask(
    val id: String,
    val title: String,
    val status: String,
    val size: Long? = null,
    val downloaded: Long? = null,
    val speed: Long? = null
)
data class DownloadTasksResponse(val tasks: List<DownloadTask>)

data class DownloadCreateRequest(
    val urls: List<String>,
    val destination: String = ""
)
data class DownloadCreateResponse(val success: Boolean? = null)

data class DownloadActionRequest(
    @SerializedName("task_ids") val taskIds: List<String>,
    val action: String
)
data class DownloadActionResponse(val success: Boolean)

// Chat
data class ChatRequest(val message: String)
data class ChatResponse(val response: String)

// Helper
fun bearerToken(token: String) = "Bearer $token"
