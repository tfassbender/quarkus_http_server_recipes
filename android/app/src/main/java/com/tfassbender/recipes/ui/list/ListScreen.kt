package com.tfassbender.recipes.ui.list

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.tfassbender.recipes.R
import com.tfassbender.recipes.domain.RecipeFilter
import com.tfassbender.recipes.domain.RecipeSummary
import com.tfassbender.recipes.domain.TagFilter
import com.tfassbender.recipes.ui.MainViewModel
import com.tfassbender.recipes.ui.common.AppIcon
import com.tfassbender.recipes.ui.common.FavoriteButton
import com.tfassbender.recipes.ui.common.LocalContainer
import com.tfassbender.recipes.ui.common.Message
import com.tfassbender.recipes.ui.common.SearchField
import com.tfassbender.recipes.ui.common.errorText
import com.tfassbender.recipes.ui.theme.AppColors
import com.tfassbender.recipes.ui.theme.AppType
import kotlinx.serialization.json.Json

private val filterSaver = Saver<TagFilter, String>(
    save = { Json.encodeToString(TagFilter.serializer(), it) },
    restore = { Json.decodeFromString(TagFilter.serializer(), it) },
)

/** The recipe list with the tag row, the tag panel and the search. [selected] is the recipe open next to it. */
@Composable
fun ListScreen(main: MainViewModel, selected: String?, onOpen: (String) -> Unit) {
    val recipes by main.recipes.collectAsStateWithLifecycle()
    val error by main.listError.collectAsStateWithLifecycle()
    val favorites by main.favorites.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var chosen by rememberSaveable(stateSaver = filterSaver) { mutableStateOf<TagFilter>(TagFilter.All) }
    var panelOpen by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    val options = remember(recipes, favorites) { RecipeFilter.options(recipes.orEmpty(), favorites) }
    // a tag can disappear with a sync
    val filter = if (recipes == null || options.any { it.filter == chosen }) chosen else TagFilter.All
    val shown = remember(recipes, filter, query, favorites) { RecipeFilter.filter(recipes.orEmpty(), filter, query, favorites) }

    Column(Modifier.fillMaxSize()) {
        ListHeader(main)
        SearchField(query, { query = it }, stringResource(R.string.search_recipes), stringResource(R.string.search_recipes_hint), Modifier.padding(horizontal = 16.dp)) {
            TagPanelButton(panelOpen, highlighted = panelOpen || filter != TagFilter.All) {
                focus.clearFocus()
                panelOpen = !panelOpen
            }
        }
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                TagRow(options, filter) { chosen = it }
                val loadError = error
                when {
                    recipes != null -> RecipeList(shown, filter, query, favorites, selected, main::toggleFavorite, onOpen)
                    loadError != null -> Message(errorText(loadError), onRetry = main::retry)
                    else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
            }
            if (panelOpen) {
                BackHandler { panelOpen = false }
                // a tap outside closes the panel
                Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { panelOpen = false } })
                TagPanel(options, filter) {
                    chosen = it
                    panelOpen = false
                }
            }
        }
    }
}

@Composable
private fun RecipeList(
    recipes: List<RecipeSummary>,
    filter: TagFilter,
    query: String,
    favorites: Set<String>,
    selected: String?,
    onToggleFavorite: (String) -> Unit,
    onOpen: (String) -> Unit,
) {
    val state = rememberLazyListState()
    // a new result starts at the top, but returning from a recipe keeps the position
    val current = "$filter|$query"
    var shownFor by rememberSaveable { mutableStateOf(current) }
    LaunchedEffect(current) {
        if (shownFor != current) {
            shownFor = current
            state.scrollToItem(0)
        }
    }
    LazyColumn(state = state, contentPadding = PaddingValues(start = 8.dp, end = 4.dp, bottom = 16.dp), modifier = Modifier.fillMaxSize()) {
        item {
            if (recipes.isEmpty()) {
                Message(stringResource(if (filter == TagFilter.Favorites && query.isBlank()) R.string.no_favorites else R.string.no_recipes_found))
            } else {
                Text(
                    pluralStringResource(R.plurals.recipe_count, recipes.size, recipes.size),
                    style = AppType.small,
                    modifier = Modifier.padding(start = 8.dp, top = 2.dp, bottom = 6.dp),
                )
            }
        }
        items(recipes, key = { it.name }) { recipe ->
            RecipeRow(recipe, recipe.name in favorites, recipe.name == selected, { onToggleFavorite(recipe.name) }, { onOpen(recipe.name) })
        }
    }
}

@Composable
private fun RecipeRow(recipe: RecipeSummary, favorite: Boolean, selected: Boolean, onToggleFavorite: () -> Unit, onOpen: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) AppColors.surfaceHigh else Color.Transparent)
            .clickable(onClick = onOpen)
            .heightIn(min = 76.dp)
            .padding(start = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumbnail(recipe, placeholder = if (selected) AppColors.border else AppColors.surfaceHigh)
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(recipe.displayName, style = AppType.body, fontWeight = FontWeight.SemiBold)
            if (recipe.tags.isNotEmpty()) Text(recipe.tags.joinToString("  ") { "#$it" }, style = AppType.caption, modifier = Modifier.padding(top = 2.dp))
        }
        FavoriteButton(favorite, onToggleFavorite)
    }
}

/** The first image of the recipe, or a cooking pot. */
@Composable
private fun Thumbnail(recipe: RecipeSummary, placeholder: Color) {
    Box(Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)).background(placeholder), contentAlignment = Alignment.Center) {
        AppIcon(R.drawable.ic_pot, size = 26.dp, tint = AppColors.textMuted)
        recipe.images.firstOrNull()?.let { image ->
            AsyncImage(LocalContainer.current.repository.imageUrl(image.path), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}
