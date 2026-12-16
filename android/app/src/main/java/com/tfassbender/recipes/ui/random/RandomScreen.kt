package com.tfassbender.recipes.ui.random

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.tfassbender.recipes.R
import com.tfassbender.recipes.data.remote.ApiResult
import com.tfassbender.recipes.domain.RecipeFilter
import com.tfassbender.recipes.domain.RecipeSummary
import com.tfassbender.recipes.domain.TagFilter
import com.tfassbender.recipes.ui.common.AppIcon
import com.tfassbender.recipes.ui.common.Chip
import com.tfassbender.recipes.ui.common.LocalContainer
import com.tfassbender.recipes.ui.common.Message
import com.tfassbender.recipes.ui.common.PageHeader
import com.tfassbender.recipes.ui.common.PrimaryButton
import com.tfassbender.recipes.ui.common.SearchField
import com.tfassbender.recipes.ui.common.errorText
import com.tfassbender.recipes.ui.theme.AppColors
import com.tfassbender.recipes.ui.theme.AppType

@Composable
fun RandomScreen(vm: RandomViewModel, onOpen: (String) -> Unit) {
    LaunchedEffect(Unit) { vm.open() }
    Column(Modifier.fillMaxSize()) {
        PageHeader(stringResource(R.string.random_title), stringResource(R.string.random_subtitle))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp)) {
                val candidates = vm.candidates
                val suggestion = vm.suggestion
                when {
                    candidates is ApiResult.Failure -> Message(errorText(candidates.error), onRetry = vm::open)
                    suggestion != null -> SuggestionCard(suggestion) { onOpen(suggestion.name) }
                    candidates != null -> Message(stringResource(R.string.no_recipes_found))
                    else -> Spacer(Modifier.height(276.dp)) // about the size of the card, so nothing jumps
                }
                PrimaryButton(stringResource(R.string.random_next), vm::next, Modifier.fillMaxWidth().padding(top = 16.dp), R.drawable.ic_dice, enabled = suggestion != null)
                Filter(vm, (candidates as? ApiResult.Success)?.value?.size)
            }
        }
    }
}

/** The text is the only state: the tag chips add or remove "#tag" in it. */
@Composable
private fun Filter(vm: RandomViewModel, count: Int?) {
    val recipes by vm.recipes.collectAsStateWithLifecycle()
    val tags = remember(recipes) { RecipeFilter.options(recipes.orEmpty(), emptySet()).mapNotNull { (it.filter as? TagFilter.Tag)?.tag } }
    val terms = RecipeFilter.terms(vm.filter)
    Row(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.random_filter), style = AppType.heading, modifier = Modifier.weight(1f))
        if (count != null) Text(pluralStringResource(R.plurals.matching_count, count, count), style = AppType.small)
    }
    SearchField(vm.filter, vm::changeFilter, stringResource(R.string.random_filter), stringResource(R.string.random_filter_hint))
    FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tags.forEach { tag -> Chip("#$tag", "#${tag.lowercase()}" in terms, { vm.toggleTag(tag) }) }
    }
}

@Composable
private fun SuggestionCard(recipe: RecipeSummary, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(AppColors.surface).border(1.dp, AppColors.border, shape).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(190.dp).background(AppColors.surfaceHigh), contentAlignment = Alignment.Center) {
            AppIcon(R.drawable.ic_pot, size = 72.dp, tint = AppColors.textMuted)
            recipe.images.firstOrNull()?.let {
                AsyncImage(LocalContainer.current.repository.imageUrl(it.path), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        Column(Modifier.heightIn(min = 84.dp).padding(horizontal = 20.dp, vertical = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
            Text(recipe.displayName, style = AppType.sectionTitle)
            if (recipe.tags.isNotEmpty()) Text(recipe.tags.joinToString("  ") { "#$it" }, style = AppType.small, modifier = Modifier.padding(top = 6.dp))
        }
    }
}
