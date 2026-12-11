package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AuthSession
import kotlinx.coroutines.flow.first

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "chorale_session")

class SessionStore(private val context: Context) {
    private val keyAccessToken = stringPreferencesKey("access_token")
    private val keyRefreshToken = stringPreferencesKey("refresh_token")
    private val keyUserId = stringPreferencesKey("user_id")
    private val keyEmail = stringPreferencesKey("email")

    suspend fun loadSession(): AuthSession? {
        val prefs = context.dataStore.data.first()
        val token = prefs[keyAccessToken].orEmpty()
        val email = prefs[keyEmail].orEmpty()
        if (token.isBlank() || email.isBlank()) return null
        return AuthSession(
            accessToken = token,
            refreshToken = prefs[keyRefreshToken].orEmpty(),
            userId = prefs[keyUserId].orEmpty(),
            email = email
        )
    }

    suspend fun saveSession(session: AuthSession) {
        context.dataStore.edit { prefs ->
            prefs[keyAccessToken] = session.accessToken
            prefs[keyRefreshToken] = session.refreshToken
            prefs[keyUserId] = session.userId
            prefs[keyEmail] = session.email
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { it.clear() }
    }
}
