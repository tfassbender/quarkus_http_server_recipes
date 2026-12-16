package com.tfassbender.recipes.ui.random

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tfassbender.recipes.AppContainer
import com.tfassbender.recipes.data.remote.ApiResult
import com.tfassbender.recipes.domain.RecipeFilter
import com.tfassbender.recipes.domain.RecipeSummary
import com.tfassbender.recipes.domain.pickRandom
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Suggests a random recipe having all tags and ingredients of the filter, which is remembered across app starts. */
class RandomViewModel(container: AppContainer) : ViewModel() {
    private val repository = container.repository
    private val settings = container.settings
    private var job: Job? = null

    /** Null until the remembered filter was read. */
    private var loadedFilter by mutableStateOf<String?>(null)
    val filter: String get() = loadedFilter.orEmpty()

    val recipes = repository.recipes

    /** The recipes matching the filter; null until the first answer. */
    var candidates by mutableStateOf<ApiResult<List<RecipeSummary>>?>(null)
        private set
    var suggestion by mutableStateOf<RecipeSummary?>(null)
        private set

    /** Also called when the page is opened again, since the recipes may have changed through a sync. */
    fun open() = update {
        if (loadedFilter == null) {
            val remembered = settings.randomFilter.first()
            if (loadedFilter == null) loadedFilter = remembered
        }
    }

    fun changeFilter(text: String) {
        loadedFilter = text
        update {
            delay(250)
            settings.setRandomFilter(text)
        }
    }

    fun toggleTag(tag: String) {
        val text = RecipeFilter.toggleTag(filter, tag)
        loadedFilter = text
        update { settings.setRandomFilter(text) }
    }

    fun next() {
        suggestion = pickRandom(matching(), suggestion?.name)
    }

    private fun matching() = (candidates as? ApiResult.Success)?.value.orEmpty()

    private fun update(prepare: suspend () -> Unit) {
        // cancels the previous request, so an outdated answer never replaces a newer one
        job?.cancel()
        job = viewModelScope.launch {
            prepare()
            candidates = repository.matchingRecipes(filter)
            // the current suggestion stays if it still fits
            suggestion = matching().find { it.name == suggestion?.name } ?: pickRandom(matching(), null)
        }
    }
}
