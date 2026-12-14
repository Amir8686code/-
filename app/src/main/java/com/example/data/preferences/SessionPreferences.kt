package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hamyarDataStore by preferencesDataStore(name = "hamyar_prefs")

data class SessionState(
    val userId: Long? = null,
    val bearerToken: String? = null,
    val largeTextMode: Boolean = false,
    val serverHttpsUrl: String = ""
)

class SessionPreferences(private val context: Context) {
    private val keyUserId = longPreferencesKey("session_user_id")
    private val keyBearerToken = stringPreferencesKey("session_bearer_token")
    private val keyLargeText = booleanPreferencesKey("elder_large_text_mode")
    private val keyServerUrl = stringPreferencesKey("host_https_api_url")

    val sessionFlow: Flow<SessionState> = context.hamyarDataStore.data.map { prefs ->
        SessionState(
            userId = prefs[keyUserId],
            bearerToken = prefs[keyBearerToken],
            largeTextMode = prefs[keyLargeText] ?: false,
            serverHttpsUrl = prefs[keyServerUrl] ?: ""
        )
    }

    suspend fun setLoggedInUser(userId: Long, bearerToken: String? = null) {
        context.hamyarDataStore.edit { prefs ->
            prefs[keyUserId] = userId
            if (!bearerToken.isNullOrBlank()) {
                prefs[keyBearerToken] = bearerToken
            } else {
                prefs.remove(keyBearerToken)
            }
        }
    }

    suspend fun clearSession() {
        context.hamyarDataStore.edit { prefs ->
            prefs.remove(keyUserId)
            prefs.remove(keyBearerToken)
        }
    }

    suspend fun setLargeTextMode(enabled: Boolean) {
        context.hamyarDataStore.edit { prefs ->
            prefs[keyLargeText] = enabled
        }
    }

    suspend fun setServerHttpsUrl(url: String) {
        context.hamyarDataStore.edit { prefs ->
            prefs[keyServerUrl] = url.trim().trimEnd('/')
        }
    }
}
