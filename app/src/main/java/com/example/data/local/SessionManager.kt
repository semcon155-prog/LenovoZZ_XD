package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "tagwat_session")

class SessionManager(private val context: Context) {
    private object Keys {
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val PERSISTENT_LOGIN = booleanPreferencesKey("persistent_login")
        val LAST_USERNAME = stringPreferencesKey("last_username")
    }

    val activeUserIdFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_USER_ID]
    }

    val persistentLoginFlow: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.PERSISTENT_LOGIN] ?: true
    }

    val lastUsernameFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.LAST_USERNAME]
    }

    suspend fun saveSession(userId: String, username: String, persistentLogin: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.PERSISTENT_LOGIN] = persistentLogin
            prefs[Keys.LAST_USERNAME] = username
            if (persistentLogin) {
                prefs[Keys.ACTIVE_USER_ID] = userId
            } else {
                prefs.remove(Keys.ACTIVE_USER_ID)
            }
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_USER_ID)
        }
    }

    suspend fun getRestorableUserId(): String? {
        val prefs = context.sessionDataStore.data.first()
        val persistent = prefs[Keys.PERSISTENT_LOGIN] ?: true
        return if (persistent) prefs[Keys.ACTIVE_USER_ID] else null
    }
}
