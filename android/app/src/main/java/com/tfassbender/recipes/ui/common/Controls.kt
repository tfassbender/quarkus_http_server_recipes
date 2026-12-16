package com.tfassbender.recipes.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.tfassbender.recipes.R
import com.tfassbender.recipes.data.remote.ApiError
import com.tfassbender.recipes.ui.theme.AppColors
import com.tfassbender.recipes.ui.theme.AppType

/** A decorative icon; buttons describe themselves. */
@Composable
fun AppIcon(@DrawableRes icon: Int, modifier: Modifier = Modifier, size: Dp = 24.dp, tint: Color = AppColors.text) =
    Icon(painterResource(icon), contentDescription = null, modifier = modifier.size(size), tint = tint)

@Composable
fun IconButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = AppColors.text, size: Dp = 48.dp, enabled: Boolean = true) {
    Box(
        modifier.size(size).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { AppIcon(icon, tint = if (enabled) tint else AppColors.checkbox) }
}

/** An icon button that stays highlighted while [checked]. */
@Composable
fun IconToggle(@DrawableRes icon: Int, label: String, checked: Boolean, onToggle: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(if (checked) AppColors.accent else Color.Transparent)
            .toggleable(checked, role = Role.Switch) { onToggle() }.semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { AppIcon(icon, tint = if (checked) AppColors.onAccent else AppColors.text) }
}

@Composable
fun FavoriteButton(favorite: Boolean, onToggle: () -> Unit, tintOff: Color = AppColors.textMuted) = IconButton(
    icon = if (favorite) R.drawable.ic_star_filled else R.drawable.ic_star,
    label = stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite),
    onClick = onToggle,
    tint = if (favorite) AppColors.accent else tintOff,
)

@Composable
fun PageHeader(title: String, subtitle: String, subtitleColor: Color = AppColors.textMuted, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppType.pageTitle, modifier = Modifier.semantics { heading() })
            Text(subtitle, style = AppType.small, color = subtitleColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        actions()
    }
}

/** The rounded search field; [trailing] is placed at its right end. */
@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, label: String, hint: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    val focus = LocalFocusManager.current
    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).background(AppColors.surfaceHigh).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(R.drawable.ic_search, size = 22.dp, tint = AppColors.textMuted)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp).semantics { contentDescription = label },
            textStyle = AppType.body,
            singleLine = true,
            cursorBrush = SolidColor(AppColors.accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(hint, style = AppType.body, color = AppColors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    field()
                }
            },
        )
        if (value.isNotEmpty()) IconButton(R.drawable.ic_x, stringResource(R.string.clear_input), { onValueChange("") }, tint = AppColors.textMuted, size = 44.dp)
        trailing()
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier.heightIn(min = 44.dp).clip(shape).background(if (selected) AppColors.accent else Color.Transparent)
            .border(1.dp, if (selected) AppColors.accent else AppColors.border, shape)
            .selectable(selected, role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = AppType.label, color = if (selected) AppColors.onAccent else AppColors.text, maxLines = 1) }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null, enabled: Boolean = true) {
    Row(
        modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(28.dp)).background(if (enabled) AppColors.accent else AppColors.surfaceHigh)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = if (enabled) AppColors.onAccent else AppColors.textMuted
        if (icon != null) AppIcon(icon, tint = color)
        Text(text, style = AppType.heading, color = color)
    }
}

/** A message in place of content, e.g. "nothing found" or an error with a retry button. */
@Composable
fun Message(text: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(text, style = AppType.body, color = AppColors.textMuted, textAlign = TextAlign.Center)
        if (onRetry != null) PrimaryButton(stringResource(R.string.retry), onRetry)
    }
}

@Composable
fun AppDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.widthIn(max = 480.dp).clip(RoundedCornerShape(24.dp)).background(AppColors.surface).border(1.dp, AppColors.border, RoundedCornerShape(24.dp)).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(title, style = AppType.sectionTitle, modifier = Modifier.semantics { heading() })
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
            PrimaryButton(stringResource(R.string.close), onDismiss, Modifier.align(Alignment.End))
        }
    }
}

@Composable
fun MessageDialog(title: String, text: String, onDismiss: () -> Unit) = AppDialog(title, onDismiss) { Text(text, style = AppType.body) }

@Composable
fun errorText(error: ApiError): String = when (error) {
    ApiError.Network -> stringResource(R.string.error_network)
    ApiError.NotFound -> stringResource(R.string.error_not_found)
    is ApiError.Server -> error.message ?: stringResource(R.string.error_server, error.status)
    is ApiError.Cooldown -> stringResource(R.string.error_server, 429)
    ApiError.Unexpected -> stringResource(R.string.error_unexpected)
}
