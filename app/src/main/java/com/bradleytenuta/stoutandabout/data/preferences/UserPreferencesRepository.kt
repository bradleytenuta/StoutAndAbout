package com.bradleytenuta.stoutandabout.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bradleytenuta.stoutandabout.domain.PuckModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

data class UserPreferences(
    val selectedPuckModel: PuckModel = PuckModel.BEER_BOTTLE,
    val isWelcomeCompleted: Boolean = false,
    val backgroundNudgesEnabled: Boolean = false
)

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val modelName = prefs[KEY_SELECTED_PUCK_MODEL] ?: PuckModel.BEER_BOTTLE.name
            val resolvedModel = PuckModel.entries.firstOrNull { it.name == modelName }
                ?: PuckModel.BEER_BOTTLE
            UserPreferences(
                selectedPuckModel = resolvedModel,
                isWelcomeCompleted = prefs[KEY_IS_WELCOME_COMPLETED] ?: false,
                backgroundNudgesEnabled = prefs[KEY_BACKGROUND_NUDGES_ENABLED] ?: false
            )
        }

    suspend fun setSelectedPuckModel(model: PuckModel) {
        dataStore.edit { prefs ->
            prefs[KEY_SELECTED_PUCK_MODEL] = model.name
        }
    }

    suspend fun setWelcomeCompleted(completed: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_IS_WELCOME_COMPLETED] = completed
        }
    }

    suspend fun setBackgroundNudgesEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_BACKGROUND_NUDGES_ENABLED] = enabled
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    companion object {
        val KEY_SELECTED_PUCK_MODEL = stringPreferencesKey("selectedPuckModel")
        val KEY_IS_WELCOME_COMPLETED = booleanPreferencesKey("isWelcomeCompleted")
        val KEY_BACKGROUND_NUDGES_ENABLED = booleanPreferencesKey("backgroundNudgesEnabled")
    }
}
