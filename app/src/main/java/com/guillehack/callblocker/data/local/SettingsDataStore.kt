package com.guillehack.callblocker.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.guillehack.callblocker.util.AppDisguise
import com.guillehack.callblocker.util.AppLockCrypto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class AppLockConfig(
    val isLockEnabled: Boolean = false,
    val isBiometricEnabled: Boolean = false
)

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "call_blocker_settings"
)

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val APP_DISGUISE_ID = stringPreferencesKey("app_disguise_id")
        val APP_LOCK_PASSWORD_HASH = stringPreferencesKey("app_lock_password_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    }

    val isMasterEnabled: Flow<Boolean> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[Keys.MASTER_ENABLED] ?: true
        }

    val appDisguise: Flow<AppDisguise> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            AppDisguise.fromId(preferences[Keys.APP_DISGUISE_ID] ?: AppDisguise.DEFAULT.id)
        }

    val appLockConfig: Flow<AppLockConfig> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val hash = preferences[Keys.APP_LOCK_PASSWORD_HASH].orEmpty()
            AppLockConfig(
                isLockEnabled = hash.isNotBlank(),
                isBiometricEnabled = hash.isNotBlank() && (preferences[Keys.BIOMETRIC_ENABLED] ?: false)
            )
        }

    suspend fun getMasterEnabled(): Boolean = isMasterEnabled.first()

    suspend fun setMasterEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.MASTER_ENABLED] = enabled
        }
    }

    suspend fun getAppDisguise(): AppDisguise = appDisguise.first()

    suspend fun setAppDisguise(disguise: AppDisguise) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.APP_DISGUISE_ID] = disguise.id
        }
    }

    suspend fun getAppLockConfig(): AppLockConfig = appLockConfig.first()

    suspend fun setAppLockPassword(password: String) {
        val hash = AppLockCrypto.hashPassword(password)
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.APP_LOCK_PASSWORD_HASH] = hash
        }
    }

    suspend fun clearAppLock() {
        context.settingsDataStore.edit { preferences ->
            preferences.remove(Keys.APP_LOCK_PASSWORD_HASH)
            preferences[Keys.BIOMETRIC_ENABLED] = false
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun verifyAppLockPassword(input: String): Boolean {
        val prefs = context.settingsDataStore.data.first()
        val storedHash = prefs[Keys.APP_LOCK_PASSWORD_HASH].orEmpty()
        return AppLockCrypto.verifyPassword(input, storedHash)
    }
}
