package com.tfassbender.recipes.ui.ingredients

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tfassbender.recipes.R
import com.tfassbender.recipes.data.remote.ApiResult
import com.tfassbender.recipes.data.remote.IngredientSearchResponse
import com.tfassbender.recipes.data.remote.IngredientSearchResult
import com.tfassbender.recipes.ui.common.IconToggle
import com.tfassbender.recipes.ui.common.Message
import com.tfassbender.recipes.ui.common.PageHeader
import com.tfassbender.recipes.ui.common.SearchField
import com.tfassbender.recipes.ui.common.errorText
import com.tfassbender.recipes.ui.theme.AppColors
import com.tfassbender.recipes.ui.theme.AppType

/** More segments than this don't fit next to the name; then only the numbers are shown. */
private const val MAX_SCORE_SEGMENTS = 5

@Composable
fun IngredientsScreen(vm: IngredientsViewModel, selected: String?, onOpen: (String) -> Unit) {
    LaunchedEffect(Unit) { vm.open() }
    val showMatches by vm.showMatches.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        PageHeader(stringResource(R.string.ingredients_title), stringResource(R.string.ingredients_subtitle)) {
            IconToggle(R.drawable.ic_eye, stringResource(R.string.show_matches), showMatches, vm::toggleMatches)
        }
        SearchField(
            vm.query, vm::changeQuery, stringResource(R.string.ingredients_title), stringResource(R.string.ingredients_hint),
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        )
        when (val result = vm.result) {
            null -> if (vm.query.isBlank()) Message(stringResource(R.string.ingredients_empty))
            is ApiResult.Failure -> Message(errorText(result.error), onRetry = vm::open)
            is ApiResult.Success -> Results(result.value, showMatches, selected, onOpen)
        }
    }
}

@Composable
private fun Results(response: IngredientSearchResponse, showMatches: Boolean, selected: String?, onOpen: (String) -> Unit) {
    val tags = response.tags.joinToString(" ") { "#$it" }
    LazyColumn(contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 16.dp), modifier = Modifier.fillMaxSize()) {
        if (response.results.isEmpty()) {
            item { Message(if (response.resultsMissingTags.isEmpty()) stringResource(R.string.no_recipes_found) else stringResource(R.string.none_with_tags, tags)) }
        }
        items(response.results, key = { it.name }) {
            ResultRow(it, response.ingredientCount, dimmed = false, showMatches, it.name == selected) { onOpen(it.name) }
        }
        if (response.resultsMissingTags.isNotEmpty()) {
            item {
                Text(
                    stringResource(if (response.tags.size == 1) R.string.missing_tags else R.string.missing_some_tags, tags),
                    style = AppType.label,
                    color = AppColors.textMuted,
                    modifier = Modifier.padding(start = 12.dp, top = 24.dp, bottom = 4.dp),
                )
            }
            items(response.resultsMissingTags, key = { it.name }) {
                ResultRow(it, response.ingredientCount, dimmed = true, showMatches, it.name == selected) { onOpen(it.name) }
            }
        }
    }
}

/** Recipes without the searched tags are [dimmed]. */
@Composable
private fun ResultRow(result: IngredientSearchResult, ingredientCount: Int, dimmed: Boolean, showMatches: Boolean, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) AppColors.surfaceHigh else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                result.displayName,
                style = AppType.body,
                fontWeight = FontWeight.SemiBold,
                color = if (dimmed) AppColors.textMuted else AppColors.text,
                modifier = Modifier.weight(1f),
            )
            // with only tags searched there is no ingredient score to show
            if (ingredientCount > 0) {
                if (ingredientCount <= MAX_SCORE_SEGMENTS) ScoreBar(result.score, ingredientCount, dimmed)
                Text(stringResource(R.string.score, result.score, ingredientCount), style = AppType.small)
            }
        }
        if (showMatches && result.matchedIngredients.isNotEmpty()) {
            FlowRow(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                result.matchedIngredients.forEach { Match(it, selected) }
            }
        }
        HorizontalDivider(color = AppColors.surfaceHigh)
    }
}

@Composable
private fun Match(ingredient: String, selected: Boolean) = Text(
    ingredient,
    style = AppType.caption,
    color = AppColors.text,
    modifier = Modifier
        .clip(RoundedCornerShape(12.dp))
        .background(if (selected) AppColors.border else AppColors.surfaceHigh)
        .padding(horizontal = 10.dp, vertical = 3.dp),
)

@Composable
private fun ScoreBar(score: Int, total: Int, dimmed: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(total) { index ->
            val color = if (index >= score) AppColors.border else if (dimmed) AppColors.textMuted else AppColors.done
            Box(Modifier.size(16.dp, 6.dp).clip(RoundedCornerShape(3.dp)).background(color))
        }
    }
}
