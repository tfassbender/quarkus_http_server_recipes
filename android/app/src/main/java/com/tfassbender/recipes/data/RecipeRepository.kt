package com.tfassbender.recipes.data

import com.tfassbender.recipes.data.remote.ApiError
import com.tfassbender.recipes.data.remote.ApiResult
import com.tfassbender.recipes.data.remote.IngredientSearchResponse
import com.tfassbender.recipes.data.remote.RecipesApi
import com.tfassbender.recipes.data.remote.SyncStatus
import com.tfassbender.recipes.data.remote.map
import com.tfassbender.recipes.domain.Recipe
import com.tfassbender.recipes.domain.RecipeParser
import com.tfassbender.recipes.domain.RecipeSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** Everything from the server, kept in memory while the app runs. There is no offline storage. */
class RecipeRepository(private val api: RecipesApi) {
    private val _recipes = MutableStateFlow<List<RecipeSummary>?>(null)
    private val _syncStatus = MutableStateFlow<SyncStatus?>(null)
    private val _listError = MutableStateFlow<ApiError?>(null)
    private val parsed = ConcurrentHashMap<String, Recipe>()

    /** Null until they were loaded for the first time. */
    val recipes: StateFlow<List<RecipeSummary>?> = _recipes.asStateFlow()
    val syncStatus: StateFlow<SyncStatus?> = _syncStatus.asStateFlow()

    /** Why the last attempt to load the list failed; the previous list stays available. */
    val listError: StateFlow<ApiError?> = _listError.asStateFlow()

    suspend fun refreshList() {
        when (val result = api.recipes()) {
            is ApiResult.Success -> {
                _recipes.value = result.value
                _listError.value = null
            }
            is ApiResult.Failure -> _listError.value = result.error
        }
    }

    /** Also reloads the list if the server has synced since the last call, so new recipes appear on their own. */
    suspend fun refreshStatus() {
        val status = (api.syncStatus() as? ApiResult.Success)?.value ?: return
        val previous = _syncStatus.value
        _syncStatus.value = status
        if (previous != null && previous.lastSuccess != status.lastSuccess) refreshList()
    }

    suspend fun syncNow(): ApiResult<SyncStatus> {
        val result = api.sync()
        if (result is ApiResult.Success) {
            _syncStatus.value = result.value
            refreshList()
        } else {
            refreshStatus()
        }
        return result
    }

    fun cachedRecipe(name: String): Recipe? = parsed[name]

    suspend fun loadRecipe(name: String): ApiResult<Recipe> = api.rawRecipe(name)
        .map { text -> withContext(Dispatchers.Default) { RecipeParser.parse(text) } }
        .also { if (it is ApiResult.Success) parsed[name] = it.value else if (it == ApiResult.Failure(ApiError.NotFound)) parsed.remove(name) }

    suspend fun searchIngredients(query: String): ApiResult<IngredientSearchResponse> = api.searchIngredients(query)

    /**
     * The recipes having all tags and ingredients of the [filter]. Ingredients are matched by the server's ingredient
     * search; a result only counts if every ingredient was found.
     */
    suspend fun matchingRecipes(filter: String): ApiResult<List<RecipeSummary>> {
        if (_recipes.value == null) refreshList()
        val all = _recipes.value ?: return ApiResult.Failure(_listError.value ?: ApiError.Network)
        if (filter.isBlank()) return ApiResult.Success(all)
        return api.searchIngredients(filter).map { response ->
            val names = response.results.filter { it.score == response.ingredientCount }.map { it.name }.toSet()
            all.filter { it.name in names }
        }
    }

    fun imageUrl(path: String): String = api.imageUrl(path)
}
