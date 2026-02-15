package com.nasy.assistant.data.local

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class BookBookmark(
    val position: Int,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)

class BookReaderPrefs(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("book_reader", Context.MODE_PRIVATE)
    private val gson = Gson()

    // Reading position
    fun savePosition(filePath: String, position: Int) {
        prefs.edit().putInt("pos:$filePath", position).apply()
    }

    fun getPosition(filePath: String): Int {
        return prefs.getInt("pos:$filePath", 0)
    }

    // TTS speed
    fun saveTtsSpeed(speed: Float) {
        prefs.edit().putFloat("tts_speed", speed).apply()
    }

    fun getTtsSpeed(): Float {
        return prefs.getFloat("tts_speed", 1.0f)
    }

    // Bookmarks
    fun getBookmarks(filePath: String): List<BookBookmark> {
        val json = prefs.getString("bm:$filePath", null) ?: return emptyList()
        val type = object : TypeToken<List<BookBookmark>>() {}.type
        return try { gson.fromJson(json, type) } catch (_: Exception) { emptyList() }
    }

    fun addBookmark(filePath: String, bookmark: BookBookmark) {
        val list = getBookmarks(filePath).toMutableList()
        list.add(bookmark)
        prefs.edit().putString("bm:$filePath", gson.toJson(list)).apply()
    }

    fun removeBookmark(filePath: String, index: Int) {
        val list = getBookmarks(filePath).toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            prefs.edit().putString("bm:$filePath", gson.toJson(list)).apply()
        }
    }
}
