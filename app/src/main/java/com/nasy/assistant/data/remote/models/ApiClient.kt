package com.nasy.assistant.data.remote.models

import com.nasy.assistant.NASyApp
import com.nasy.assistant.data.local.ServerPrefs
import com.nasy.assistant.data.remote.ApiService
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    private var currentBaseUrl: String = ""
    private var _api: ApiService? = null

    val api: ApiService
        get() {
            val url = baseUrl
            if (_api == null || currentBaseUrl != url) {
                currentBaseUrl = url
                _api = Retrofit.Builder()
                    .baseUrl(url)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(ApiService::class.java)
            }
            return _api!!
        }

    fun resetApi() {
        _api = null
        currentBaseUrl = ""
    }

    private val baseUrl: String
        get() = ServerPrefs.getInstance(NASyApp.instance).baseUrl

    fun thumbUrl(path: String, size: String = "small", token: String): String =
        "${baseUrl}nas/thumb?path=${java.net.URLEncoder.encode(path, "UTF-8")}&size=$size&token=$token"

    fun downloadUrl(path: String, token: String): String =
        "${baseUrl}nas/download?path=${java.net.URLEncoder.encode(path, "UTF-8")}&token=$token"

    fun photoThumbUrl(itemId: Int, size: String = "sm", cacheKey: String = "", token: String): String =
        "${baseUrl}photos/thumb/$itemId?size=$size&cache_key=$cacheKey&token=$token"

    fun musicStreamUrl(path: String, token: String): String =
        "${baseUrl}nas/download?path=${java.net.URLEncoder.encode(path, "UTF-8")}&token=$token"
}
