package com.nasy.assistant.data.local

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class FavoriteSong(
    val path: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val duration: Int? = null,
    val addedAt: Long = System.currentTimeMillis()
)

class FavoritesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val _favorites = MutableStateFlow(loadAll())

    val favorites: StateFlow<List<FavoriteSong>> = _favorites

    private fun loadAll(): List<FavoriteSong> {
        val json = prefs.getString("list", null) ?: return emptyList()
        val type = object : TypeToken<List<FavoriteSong>>() {}.type
        return try { gson.fromJson(json, type) } catch (_: Exception) { emptyList() }
    }

    private fun save(list: List<FavoriteSong>) {
        prefs.edit().putString("list", gson.toJson(list)).apply()
        _favorites.value = list
    }

    fun isFavorite(path: String): Boolean = _favorites.value.any { it.path == path }

    fun add(song: FavoriteSong) {
        if (!isFavorite(song.path)) {
            save(_favorites.value + song)
        }
    }

    fun remove(path: String) {
        save(_favorites.value.filter { it.path != path })
    }

    fun toggle(path: String, title: String, artist: String?, album: String?, duration: Int?) {
        if (isFavorite(path)) remove(path)
        else add(FavoriteSong(path, title, artist, album, duration))
    }
}
