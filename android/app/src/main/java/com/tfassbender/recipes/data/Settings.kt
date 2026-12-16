package com.tfassbender.recipes.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Favorites and settings remembered on this device, like the website's localStorage keys. */
class Settings(private val dataStore: DataStore<Preferences>) {
    /** Names of the favorite recipes. */
    val favorites: Flow<Set<String>> = value { it[FAVORITES].orEmpty() }
    val keepScreenOn: Flow<Boolean> = value { it[KEEP_SCREEN_ON] ?: false }
    val ingredientQuery: Flow<String> = value { it[INGREDIENT_QUERY].orEmpty() }
    val showMatches: Flow<Boolean> = value { it[SHOW_MATCHES] ?: true }
    val randomFilter: Flow<String> = value { it[RANDOM_FILTER].orEmpty() }

    suspend fun toggleFavorite(name: String) {
        dataStore.edit {
            val favorites = it[FAVORITES].orEmpty()
            it[FAVORITES] = if (name in favorites) favorites - name else favorites + name
        }
    }

    suspend fun toggleKeepScreenOn() {
        dataStore.edit { it[KEEP_SCREEN_ON] = !(it[KEEP_SCREEN_ON] ?: false) }
    }

    suspend fun toggleShowMatches() {
        dataStore.edit { it[SHOW_MATCHES] = !(it[SHOW_MATCHES] ?: true) }
    }

    suspend fun setIngredientQuery(query: String) {
        dataStore.edit { it[INGREDIENT_QUERY] = query }
    }

    suspend fun setRandomFilter(filter: String) {
        dataStore.edit { it[RANDOM_FILTER] = filter }
    }

    private fun <T> value(read: (Preferences) -> T): Flow<T> = dataStore.data.map(read).distinctUntilChanged()

    private companion object {
        val FAVORITES = stringSetPreferencesKey("favorites")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val INGREDIENT_QUERY = stringPreferencesKey("ingredient_query")
        val SHOW_MATCHES = booleanPreferencesKey("show_matches")
        val RANDOM_FILTER = stringPreferencesKey("random_filter")
    }
}
