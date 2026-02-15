package com.nasy.assistant.data.local

import android.content.Context
import android.content.SharedPreferences

class ServerPrefs(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("server", Context.MODE_PRIVATE)

    var serverHost: String
        get() = prefs.getString("host", "") ?: ""
        set(value) = prefs.edit().putString("host", value).apply()

    var serverPort: Int
        get() = prefs.getInt("port", 8800)
        set(value) = prefs.edit().putInt("port", value).apply()

    val isConfigured: Boolean
        get() = serverHost.isNotBlank()

    val baseUrl: String
        get() = "http://$serverHost:$serverPort/api/"

    companion object {
        @Volatile
        private var instance: ServerPrefs? = null

        fun getInstance(context: Context): ServerPrefs {
            return instance ?: synchronized(this) {
                instance ?: ServerPrefs(context.applicationContext).also { instance = it }
            }
        }
    }
}
