package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class PreferenceManager(private val context: Context) {

    companion object {
        val KEY_THEME = stringPreferencesKey("theme_mode") // "light", "dark", "system"
        val KEY_PASSWORD_HASH = stringPreferencesKey("admin_password_hash")
        val KEY_FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        val KEY_LOCKOUT_TIMESTAMP = longPreferencesKey("lockout_timestamp")
        
        const val DEFAULT_PASSWORD = "7488232945"
    }

    // Theme Mode
    val themeModeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_THEME] ?: "system"
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_THEME] = mode
        }
    }

    // SHA-256 password hashing helper
    fun hashPassword(password: String): String {
        val bytes = password.toByteArray()
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.fold("") { str, it -> str + "%02x".format(it) }
    }

    // Get securely hashed password (defaults to SHA-256 hash of "7488232945")
    val adminPasswordHashFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_PASSWORD_HASH] ?: hashPassword(DEFAULT_PASSWORD)
    }

    suspend fun updateAdminPassword(newPassword: String) {
        val hashed = hashPassword(newPassword)
        context.dataStore.edit { preferences ->
            preferences[KEY_PASSWORD_HASH] = hashed
        }
    }

    // Security Cooldown (Failed attempts and lockout)
    val failedAttemptsFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[KEY_FAILED_ATTEMPTS] ?: 0
    }

    val lockoutTimestampFlow: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[KEY_LOCKOUT_TIMESTAMP] ?: 0L
    }

    suspend fun incrementFailedAttempts() {
        context.dataStore.edit { preferences ->
            val current = preferences[KEY_FAILED_ATTEMPTS] ?: 0
            val next = current + 1
            preferences[KEY_FAILED_ATTEMPTS] = next
            if (next >= 5) {
                // Lockout for 30 seconds
                preferences[KEY_LOCKOUT_TIMESTAMP] = System.currentTimeMillis() + 30000
            }
        }
    }

    suspend fun resetFailedAttempts() {
        context.dataStore.edit { preferences ->
            preferences[KEY_FAILED_ATTEMPTS] = 0
            preferences[KEY_LOCKOUT_TIMESTAMP] = 0L
        }
    }
}
