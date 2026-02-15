package com.nasy.assistant.data.remote

import com.nasy.assistant.data.remote.models.*
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    // Auth (no auth header needed)
    @POST("auth/register")
    suspend fun register(@Body body: AuthRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body body: AuthRequest): AuthResponse

    // NAS
    @POST("nas/configure")
    suspend fun configureNas(
        @Header("Authorization") auth: String,
        @Body body: NasConfigRequest
    ): NasConfigResponse

    @GET("nas/status")
    suspend fun nasStatus(@Header("Authorization") auth: String): NasStatusResponse

    @GET("nas/files")
    suspend fun nasFiles(
        @Header("Authorization") auth: String,
        @Query("path") path: String
    ): NasFilesResponse

    @GET("nas/search")
    suspend fun nasSearch(
        @Header("Authorization") auth: String,
        @Query("query") query: String,
        @Query("path") path: String = "/"
    ): NasFilesResponse

    @GET("nas/packages")
    suspend fun nasPackages(@Header("Authorization") auth: String): NasPackagesResponse

    // Music
    @GET("music/songs")
    suspend fun musicSongs(
        @Header("Authorization") auth: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 100
    ): MusicSongsResponse

    @GET("music/albums")
    suspend fun musicAlbums(
        @Header("Authorization") auth: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 100
    ): MusicAlbumsResponse

    @GET("music/artists")
    suspend fun musicArtists(
        @Header("Authorization") auth: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 100
    ): MusicArtistsResponse

    @GET("music/albums/{name}/songs")
    suspend fun albumSongs(
        @Header("Authorization") auth: String,
        @Path("name") name: String
    ): MusicSongsResponse

    @GET("music/artists/{name}/songs")
    suspend fun artistSongs(
        @Header("Authorization") auth: String,
        @Path("name") name: String
    ): MusicSongsResponse

    @GET("music/search")
    suspend fun musicSearch(
        @Header("Authorization") auth: String,
        @Query("query") query: String
    ): MusicSongsResponse

    // Photos
    @GET("photos/albums")
    suspend fun photoAlbums(
        @Header("Authorization") auth: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 100
    ): PhotoAlbumsResponse

    @GET("photos/items")
    suspend fun photoItems(
        @Header("Authorization") auth: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 100,
        @Query("album_id") albumId: Int? = null
    ): PhotoItemsResponse

    @GET("photos/search")
    suspend fun photoSearch(
        @Header("Authorization") auth: String,
        @Query("query") query: String
    ): PhotoItemsResponse

    // Downloads
    @GET("downloads/tasks")
    suspend fun downloadTasks(@Header("Authorization") auth: String): DownloadTasksResponse

    @POST("downloads/create")
    suspend fun downloadCreate(
        @Header("Authorization") auth: String,
        @Body body: DownloadCreateRequest
    ): DownloadCreateResponse

    @POST("downloads/action")
    suspend fun downloadAction(
        @Header("Authorization") auth: String,
        @Body body: DownloadActionRequest
    ): DownloadActionResponse

    // Books
    @GET("books")
    suspend fun books(
        @Header("Authorization") auth: String,
        @Query("path") path: String = "/"
    ): NasFilesResponse

    @GET("books/search")
    suspend fun booksSearch(
        @Header("Authorization") auth: String,
        @Query("query") query: String
    ): NasFilesResponse

    // Chat
    @POST("chat")
    suspend fun chat(
        @Header("Authorization") auth: String,
        @Body body: ChatRequest
    ): ChatResponse
}
