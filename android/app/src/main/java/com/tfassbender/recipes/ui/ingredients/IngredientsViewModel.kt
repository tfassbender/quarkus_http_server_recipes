package com.tfassbender.recipes.ui.ingredients

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tfassbender.recipes.AppContainer
import com.tfassbender.recipes.data.remote.ApiResult
import com.tfassbender.recipes.data.remote.IngredientSearchResponse
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Ranks recipes by the ingredients at hand (the server's search). The query is remembered across app starts. */
class IngredientsViewModel(container: AppContainer) : ViewModel() {
    private val repository = container.repository
    private val settings = container.settings
    private var job: Job? = null

    /** Null until the remembered query was read. */
    private var loadedQuery by mutableStateOf<String?>(null)
    val query: String get() = loadedQuery.orEmpty()

    /** Null while there is nothing to search for; the previous result stays visible during a new search. */
    var result by mutableStateOf<ApiResult<IngredientSearchResponse>?>(null)
        private set

    val showMatches = settings.showMatches.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** Also called when the page is opened again, since the recipes may have changed through a sync. */
    fun open() = search {
        if (loadedQuery == null) {
            val remembered = settings.ingredientQuery.first()
            if (loadedQuery == null) loadedQuery = remembered
        }
    }

    fun changeQuery(text: String) {
        loadedQuery = text
        if (text.isBlank()) result = null
        search {
            delay(250)
            settings.setIngredientQuery(text)
        }
    }

    fun toggleMatches() {
        viewModelScope.launch { settings.toggleShowMatches() }
    }

    private fun search(prepare: suspend () -> Unit) {
        // cancels the previous search, so an outdated answer never replaces a newer one
        job?.cancel()
        job = viewModelScope.launch {
            prepare()
            result = if (query.isBlank()) null else repository.searchIngredients(query)
        }
    }
}
