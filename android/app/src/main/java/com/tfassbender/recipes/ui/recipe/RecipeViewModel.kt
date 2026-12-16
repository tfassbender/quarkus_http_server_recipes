package com.tfassbender.recipes.ui.recipe

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tfassbender.recipes.AppContainer
import com.tfassbender.recipes.data.remote.ApiError
import com.tfassbender.recipes.data.remote.ApiResult
import com.tfassbender.recipes.domain.Recipe
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** [recipe] can be set together with [error]: a reload failed, the version loaded before is still shown. */
data class RecipeState(val name: String, val recipe: Recipe? = null, val error: ApiError? = null)

class RecipeViewModel(container: AppContainer) : ViewModel() {
    private val repository = container.repository
    private var job: Job? = null

    var state by mutableStateOf<RecipeState?>(null)
        private set

    /** Ticked ingredients per recipe; kept until the app is closed. */
    private val ticked = mutableStateMapOf<String, Set<Int>>()

    /** The chosen portions or factor per recipe and ingredient section; kept until the app is closed. */
    private val counts = mutableStateMapOf<Pair<String, Int>, Double>()

    /** Shows the recipe from memory at once (if it was open before) and loads the current version. */
    fun load(name: String) {
        if (state?.name != name || state?.recipe == null) state = RecipeState(name, repository.cachedRecipe(name))
        // cancels the previous request, so a slow answer never replaces a recipe opened later
        job?.cancel()
        job = viewModelScope.launch {
            state = when (val result = repository.loadRecipe(name)) {
                is ApiResult.Success -> RecipeState(name, result.value)
                is ApiResult.Failure -> RecipeState(name, repository.cachedRecipe(name), result.error)
            }
        }
    }

    fun isTicked(name: String, ingredient: Int): Boolean = ingredient in ticked[name].orEmpty()

    fun toggle(name: String, ingredient: Int) {
        val current = ticked[name].orEmpty()
        ticked[name] = if (ingredient in current) current - ingredient else current + ingredient
    }

    fun count(name: String, section: Int): Double? = counts[name to section]

    fun setCount(name: String, section: Int, count: Double?) {
        if (count == null) counts.remove(name to section) else counts[name to section] = count
    }
}
