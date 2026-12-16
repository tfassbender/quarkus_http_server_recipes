package com.tfassbender.recipes.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tfassbender.recipes.R
import com.tfassbender.recipes.domain.TagFilter
import com.tfassbender.recipes.domain.TagOption
import com.tfassbender.recipes.ui.common.AppIcon
import com.tfassbender.recipes.ui.common.Chip
import com.tfassbender.recipes.ui.theme.AppColors
import com.tfassbender.recipes.ui.theme.AppType

@Composable
private fun TagFilter.label(): String = when (this) {
    TagFilter.All -> stringResource(R.string.filter_all)
    TagFilter.Favorites -> stringResource(R.string.filter_favorites)
    is TagFilter.Tag -> tag
    TagFilter.Untagged -> stringResource(R.string.filter_untagged)
}

/** The button at the end of the search field that opens the [TagPanel]. */
@Composable
internal fun TagPanelButton(open: Boolean, highlighted: Boolean, onClick: () -> Unit) {
    val label = stringResource(R.string.show_all_tags)
    val tint = if (highlighted) AppColors.accent else AppColors.textMuted
    Box(Modifier.size(1.dp, 40.dp).background(AppColors.border))
    Row(
        Modifier
            .size(58.dp, 48.dp)
            .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp))
            .clickable(role = Role.DropdownList, onClick = onClick)
            .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(R.drawable.ic_tag, size = 22.dp, tint = tint)
        AppIcon(R.drawable.ic_down, Modifier.rotate(if (open) 180f else 0f), size = 16.dp, tint = tint)
    }
}

/** Scrolls to the chosen tag, since it can be picked in the panel while it's out of sight here. */
@Composable
internal fun TagRow(options: List<TagOption>, selected: TagFilter, onSelect: (TagFilter) -> Unit) {
    val state = rememberLazyListState()
    val index = options.indexOfFirst { it.filter == selected }
    LaunchedEffect(index) {
        val layout = state.layoutInfo
        val visible = layout.visibleItemsInfo.any { it.index == index && it.offset >= 0 && it.offset + it.size <= layout.viewportEndOffset }
        if (index >= 0 && !visible) state.animateScrollToItem(index)
    }
    LazyRow(state = state, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { option -> Chip(option.filter.label(), option.filter == selected, { onSelect(option.filter) }) }
    }
}

/** All tags at once in two columns, with the number of recipes. */
@Composable
internal fun TagPanel(options: List<TagOption>, selected: TagFilter, onSelect: (TagFilter) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp)
            .fillMaxWidth()
            .shadow(16.dp, shape)
            .clip(shape)
            .background(AppColors.surfaceHigh)
            .border(1.dp, AppColors.border, shape)
            .verticalScroll(rememberScrollState())
            .padding(8.dp),
    ) {
        options.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { option -> TagPanelItem(option, option.filter == selected, Modifier.weight(1f)) { onSelect(option.filter) } }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TagPanelItem(option: TagOption, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) AppColors.accent else Color.Transparent)
            .selectable(selected, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            option.filter.label(),
            style = AppType.body,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) AppColors.onAccent else AppColors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text("${option.count}", style = AppType.small, color = if (selected) AppColors.onAccent else AppColors.textMuted)
    }
}
