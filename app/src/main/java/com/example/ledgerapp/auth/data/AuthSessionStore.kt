package com.example.ledgerapp.auth.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ledgerapp.auth.model.AuthSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_session")

@Singleton
class AuthSessionStore @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private object Keys {
        val accessToken = stringPreferencesKey("access_token")
        val refreshToken = stringPreferencesKey("refresh_token")
        val userId = stringPreferencesKey("user_id")
        val email = stringPreferencesKey("email")
        val displayName = stringPreferencesKey("display_name")
        val expiresAt = longPreferencesKey("expires_at")
        val selectedShopId = stringPreferencesKey("selected_shop_id")
    }

    val sessionFlow: Flow<AuthSession?> = context.authDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val accessToken = prefs[Keys.accessToken] ?: return@map null
            val refreshToken = prefs[Keys.refreshToken] ?: return@map null
            val userId = prefs[Keys.userId] ?: return@map null
            val expiresAt = prefs[Keys.expiresAt] ?: return@map null
            AuthSession(
                accessToken = accessToken,
                refreshToken = refreshToken,
                userId = userId,
                email = prefs[Keys.email],
                displayName = prefs[Keys.displayName],
                expiresAtEpochSeconds = expiresAt
            )
        }

    val selectedShopIdFlow: Flow<String?> = context.authDataStore.data
        .map { it[Keys.selectedShopId] }

    suspend fun saveSelectedShopId(shopId: String?) {
        context.authDataStore.edit { prefs ->
            if (shopId != null) {
                prefs[Keys.selectedShopId] = shopId
            } else {
                prefs.remove(Keys.selectedShopId)
            }
        }
    }

    suspend fun save(session: AuthSession) {
        context.authDataStore.edit { prefs ->
            prefs[Keys.accessToken] = session.accessToken
            prefs[Keys.refreshToken] = session.refreshToken
            prefs[Keys.userId] = session.userId
            session.email?.let { prefs[Keys.email] = it } ?: prefs.remove(Keys.email)
            session.displayName?.let { prefs[Keys.displayName] = it } ?: prefs.remove(Keys.displayName)
            prefs[Keys.expiresAt] = session.expiresAtEpochSeconds
        }
    }

    suspend fun clear() {
        context.authDataStore.edit { it.clear() }
    }
}


