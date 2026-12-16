package com.tfassbender.recipes.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import com.tfassbender.recipes.AppContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("no AppContainer provided") }

/** A ViewModel of the activity, built from the [AppContainer]. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (AppContainer) -> VM): VM {
    val container = LocalContainer.current
    return viewModel { create(container) }
}

/** Runs [refresh] when the app comes to the foreground and when the network comes back, [poll] every minute. */
@Composable
fun RefreshWhileVisible(refresh: suspend () -> Unit, poll: suspend () -> Unit = {}) {
    val currentRefresh by rememberUpdatedState(refresh)
    val currentPoll by rememberUpdatedState(poll)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val connectivity = LocalContainer.current.connectivity
    LaunchedEffect(lifecycle, connectivity) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch { currentRefresh() }
            launch { connectivity.onlineAgain.collect { currentRefresh() } }
            while (true) {
                delay(60_000)
                currentPoll()
            }
        }
    }
}

/** Keeps the screen on while the app is visible; needs no permission. */
@Composable
fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}
