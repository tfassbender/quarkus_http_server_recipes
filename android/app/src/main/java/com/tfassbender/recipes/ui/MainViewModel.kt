package com.tfassbender.recipes.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tfassbender.recipes.AppContainer
import com.tfassbender.recipes.data.remote.ApiError
import com.tfassbender.recipes.data.remote.ApiResult
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What all pages share: the recipe list, the sync, favorites and the keep-screen-on switch. */
class MainViewModel(container: AppContainer) : ViewModel() {
    private val repository = container.repository
    private val settings = container.settings

    val recipes = repository.recipes
    val listError = repository.listError
    val syncStatus = repository.syncStatus
    val favorites: StateFlow<Set<String>> = settings.favorites.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val keepScreenOn: StateFlow<Boolean> = settings.keepScreenOn.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    var syncing by mutableStateOf(false)
        private set

    /** Shown in a dialog until it is dismissed. */
    var syncError by mutableStateOf<ApiError?>(null)

    /** Counts the manual syncs, after which changed images must not come from the cache. */
    var syncCount by mutableIntStateOf(0)
        private set

    suspend fun refresh() {
        repository.refreshList()
        repository.refreshStatus()
    }

    suspend fun poll() = repository.refreshStatus()

    fun retry() {
        viewModelScope.launch { refresh() }
    }

    fun syncNow() {
        if (syncing) return
        syncing = true
        viewModelScope.launch {
            try {
                when (val result = repository.syncNow()) {
                    is ApiResult.Success -> syncCount++
                    is ApiResult.Failure -> syncError = result.error
                }
            } finally {
                syncing = false
            }
        }
    }

    fun toggleFavorite(name: String) {
        viewModelScope.launch { settings.toggleFavorite(name) }
    }

    fun toggleKeepScreenOn() {
        viewModelScope.launch { settings.toggleKeepScreenOn() }
    }
}
