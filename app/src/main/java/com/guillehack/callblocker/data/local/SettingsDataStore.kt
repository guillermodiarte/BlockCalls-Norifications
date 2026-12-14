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
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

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

    suspend fun getMasterEnabled(): Boolean = isMasterEnabled.first()

    suspend fun setMasterEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.MASTER_ENABLED] = enabled
        }
    }

    suspend fun setAppDisguise(disguise: AppDisguise) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.APP_DISGUISE_ID] = disguise.id
        }
    }
}
