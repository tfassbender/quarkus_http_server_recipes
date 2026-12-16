package com.tfassbender.recipes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.imageLoader
import com.tfassbender.recipes.AppContainer
import com.tfassbender.recipes.R
import com.tfassbender.recipes.data.remote.ApiError
import com.tfassbender.recipes.ui.common.AppIcon
import com.tfassbender.recipes.ui.common.KeepScreenOn
import com.tfassbender.recipes.ui.common.LocalContainer
import com.tfassbender.recipes.ui.common.Message
import com.tfassbender.recipes.ui.common.MessageDialog
import com.tfassbender.recipes.ui.common.RefreshWhileVisible
import com.tfassbender.recipes.ui.common.appViewModel
import com.tfassbender.recipes.ui.common.errorText
import com.tfassbender.recipes.ui.ingredients.IngredientsScreen
import com.tfassbender.recipes.ui.ingredients.IngredientsViewModel
import com.tfassbender.recipes.ui.list.ListScreen
import com.tfassbender.recipes.ui.random.RandomScreen
import com.tfassbender.recipes.ui.random.RandomViewModel
import com.tfassbender.recipes.ui.recipe.ImageViewer
import com.tfassbender.recipes.ui.recipe.RecipeScreen
import com.tfassbender.recipes.ui.recipe.RecipeViewModel
import com.tfassbender.recipes.ui.theme.AppColors
import com.tfassbender.recipes.ui.theme.AppType
import com.tfassbender.recipes.ui.theme.RecipesTheme

/** [link] is the recipe of a tapped link; [onLinkOpened] is called once it was handled. */
@Composable
fun AppRoot(container: AppContainer, link: String?, onLinkOpened: () -> Unit) {
    CompositionLocalProvider(LocalContainer provides container) {
        RecipesTheme {
            val navigator = rememberSaveable(saver = Navigator.saver) { Navigator() }
            val main = appViewModel { MainViewModel(it) }
            val recipeVm = appViewModel { RecipeViewModel(it) }
            val keepScreenOn by main.keepScreenOn.collectAsStateWithLifecycle()

            LaunchedEffect(link) {
                if (link != null) {
                    navigator.openLink(link)
                    onLinkOpened()
                }
            }
            RefreshWhileVisible(
                refresh = {
                    navigator.place.recipe?.let(recipeVm::load)
                    main.refresh()
                },
                poll = main::poll,
            )
            KeepScreenOn(keepScreenOn)
            ClearImagesAfterSync(main.syncCount)
            BackHandler(enabled = navigator.canGoBack) { navigator.back() }

            BoxWithConstraints(Modifier.fillMaxSize().background(AppColors.bg)) {
                // phones in landscape are wide, but too low for two columns
                val low = maxHeight < 480.dp
                Pages(navigator, main, recipeVm, wide = maxWidth >= 840.dp && !low, sideNavigation = low && maxWidth > maxHeight)
                navigator.place.image?.let { ImageViewer(it, navigator::back) }
            }
            SyncErrorDialog(main)
        }
    }
}

/**
 * Phones show one page at a time; on [wide] screens the recipe is next to the tab. With [sideNavigation] (phones in
 * landscape) the tabs are at the side, since a bottom bar would leave little room for the list.
 */
@Composable
private fun Pages(navigator: Navigator, main: MainViewModel, recipeVm: RecipeViewModel, wide: Boolean, sideNavigation: Boolean) {
    val ingredientsVm = appViewModel { IngredientsViewModel(it) }
    val randomVm = appViewModel { RandomViewModel(it) }
    val states = rememberSaveableStateHolder()
    val place = navigator.place
    val favorites by main.favorites.collectAsStateWithLifecycle()
    val keepScreenOn by main.keepScreenOn.collectAsStateWithLifecycle()

    if (place.recipe != null) {
        LaunchedEffect(place.recipe, main.syncCount) { recipeVm.load(place.recipe) }
        // an unknown recipe (an old link, or deleted meanwhile) closes with a message instead of an empty page
        val state = recipeVm.state
        if (state?.name == place.recipe && state.error == ApiError.NotFound) {
            MessageDialog(stringResource(R.string.recipe_not_found_title), stringResource(R.string.error_not_found), navigator::closeRecipe)
        }
    }

    val tabPage = @Composable {
        states.SaveableStateProvider(place.tab.name) {
            when (place.tab) {
                Tab.RECIPES -> ListScreen(main, place.recipe, navigator::openRecipe)
                Tab.INGREDIENTS -> IngredientsScreen(ingredientsVm, place.recipe, navigator::openRecipe)
                Tab.RANDOM -> RandomScreen(randomVm, navigator::openRecipe)
            }
        }
    }
    val recipePage = @Composable { name: String ->
        states.SaveableStateProvider("recipe:$name") {
            RecipeScreen(name, main, recipeVm, name in favorites, keepScreenOn, onBack = if (wide) null else navigator::back, onOpenImage = navigator::openImage)
        }
    }

    val insets = WindowInsets.safeDrawing
    if (wide) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(place.tab, Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))) { navigator.openTab(it, keepRecipe = true) }
            VerticalDivider(color = AppColors.border)
            Box(Modifier.width(380.dp).windowInsetsPadding(insets.only(WindowInsetsSides.Vertical))) { tabPage() }
            VerticalDivider(color = AppColors.border)
            Box(Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.End)), contentAlignment = Alignment.Center) {
                if (place.recipe != null) recipePage(place.recipe) else Message(stringResource(R.string.choose_recipe))
            }
        }
    } else if (place.recipe != null) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) { recipePage(place.recipe) }
    } else if (sideNavigation) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(place.tab, Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Start))) { navigator.openTab(it, keepRecipe = false) }
            VerticalDivider(color = AppColors.border)
            Box(Modifier.weight(1f).windowInsetsPadding(insets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))) { tabPage() }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) { tabPage() }
            BottomNavigation(place.tab) { navigator.openTab(it, keepRecipe = false) }
        }
    }
}

/** Hidden while typing, so the results stay visible above the keyboard. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BottomNavigation(current: Tab, onSelect: (Tab) -> Unit) {
    if (WindowInsets.isImeVisible) {
        Spacer(Modifier.imePadding())
        return
    }
    Column(Modifier.background(AppColors.surface).windowInsetsPadding(WindowInsets.navigationBars)) {
        HorizontalDivider(color = AppColors.border)
        Row(Modifier.fillMaxWidth().height(72.dp)) {
            Tab.entries.forEach { TabItem(it, it == current, Modifier.weight(1f).fillMaxHeight()) { onSelect(it) } }
        }
    }
}

@Composable
private fun NavigationRail(current: Tab, modifier: Modifier, onSelect: (Tab) -> Unit) {
    Column(Modifier.fillMaxHeight().background(AppColors.surface).then(modifier).width(92.dp).padding(top = 12.dp)) {
        Tab.entries.forEach { TabItem(it, it == current, Modifier.fillMaxWidth().height(76.dp)) { onSelect(it) } }
    }
}

@Composable
private fun TabItem(tab: Tab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.selectable(selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.clip(RoundedCornerShape(16.dp)).background(if (selected) AppColors.accent else Color.Transparent).padding(horizontal = 20.dp, vertical = 4.dp)) {
            AppIcon(tab.icon, tint = if (selected) AppColors.onAccent else AppColors.textMuted)
        }
        Text(stringResource(tab.label), style = AppType.caption, fontWeight = FontWeight.SemiBold, color = if (selected) AppColors.text else AppColors.textMuted)
    }
}

@Composable
private fun SyncErrorDialog(main: MainViewModel) {
    val error = main.syncError ?: return
    val dismiss = { main.syncError = null }
    if (error is ApiError.Cooldown) {
        val seconds = error.retryAfterSeconds.toInt()
        MessageDialog(stringResource(R.string.sync_cooldown_title), pluralStringResource(R.plurals.sync_cooldown, seconds, seconds), dismiss)
    } else {
        MessageDialog(stringResource(R.string.sync_failed_title), errorText(error), dismiss)
    }
}

/** An image can be replaced under the same name, so a manual sync also reloads the images. */
@Composable
private fun ClearImagesAfterSync(syncCount: Int) {
    val loader = LocalContext.current.imageLoader
    LaunchedEffect(syncCount) {
        if (syncCount > 0) {
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        }
    }
}
