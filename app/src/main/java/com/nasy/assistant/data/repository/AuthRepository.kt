package com.nasy.assistant.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nasy.assistant.data.remote.models.ApiClient
import com.nasy.assistant.data.remote.models.AuthRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("auth")

class AuthRepository(private val context: Context) {
    private val tokenKey = stringPreferencesKey("jwt_token")

    val token: Flow<String?> = context.dataStore.data.map { it[tokenKey] }

    suspend fun getToken(): String? {
        var result: String? = null
        context.dataStore.data.collect { result = it[tokenKey]; return@collect }
        return result
    }

    suspend fun login(email: String, password: String): String {
        val response = ApiClient.api.login(AuthRequest(email, password))
        saveToken(response.token)
        return response.token
    }

    suspend fun register(email: String, password: String): String {
        val response = ApiClient.api.register(AuthRequest(email, password))
        saveToken(response.token)
        return response.token
    }

    private suspend fun saveToken(token: String) {
        context.dataStore.edit { it[tokenKey] = token }
    }

    suspend fun logout() {
        context.dataStore.edit { it.remove(tokenKey) }
    }
}
