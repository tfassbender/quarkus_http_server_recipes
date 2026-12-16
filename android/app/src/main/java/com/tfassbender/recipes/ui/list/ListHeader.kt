package com.tfassbender.recipes.ui.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tfassbender.recipes.R
import com.tfassbender.recipes.data.remote.SyncStatus
import com.tfassbender.recipes.ui.MainViewModel
import com.tfassbender.recipes.ui.common.AppDialog
import com.tfassbender.recipes.ui.common.AppIcon
import com.tfassbender.recipes.ui.common.IconButton
import com.tfassbender.recipes.ui.common.PageHeader
import com.tfassbender.recipes.ui.common.errorText
import com.tfassbender.recipes.ui.theme.AppColors
import com.tfassbender.recipes.ui.theme.AppType
import kotlinx.coroutines.delay
import java.time.DateTimeException
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Title, sync status and the menu. */
@Composable
internal fun ListHeader(main: MainViewModel) {
    val status by main.syncStatus.collectAsStateWithLifecycle()
    val recipes by main.recipes.collectAsStateWithLifecycle()
    val error by main.listError.collectAsStateWithLifecycle()
    val keepScreenOn by main.keepScreenOn.collectAsStateWithLifecycle()
    var menuOpen by remember { mutableStateOf(false) }
    var helpOpen by rememberSaveable { mutableStateOf(false) }

    val listError = error
    val failed = listError != null || status?.lastError != null
    val subtitle = when {
        main.syncing -> stringResource(R.string.syncing)
        // without a list the full message is shown in its place
        listError != null && recipes != null -> errorText(listError)
        else -> syncText(status)
    }
    PageHeader(stringResource(R.string.app_name), subtitle, if (failed && !main.syncing) AppColors.error else AppColors.textMuted) {
        Box {
            IconButton(R.drawable.ic_more, stringResource(R.string.menu), { menuOpen = true })
            DropdownMenu(menuOpen, { menuOpen = false }, shape = RoundedCornerShape(16.dp), containerColor = AppColors.surfaceHigh) {
                if (status?.gitEnabled == true) {
                    MenuItem(R.drawable.ic_sync, stringResource(R.string.sync_now), enabled = !main.syncing) {
                        menuOpen = false
                        main.syncNow()
                    }
                }
                MenuItem(R.drawable.ic_sun, stringResource(R.string.keep_screen_on), state = keepScreenOn) { main.toggleKeepScreenOn() }
                MenuItem(R.drawable.ic_help, stringResource(R.string.search_help)) {
                    menuOpen = false
                    helpOpen = true
                }
            }
        }
    }
    if (helpOpen) HelpDialog { helpOpen = false }
}

/** [state] is shown as "An"/"Aus" at the end. */
@Composable
private fun MenuItem(icon: Int, text: String, state: Boolean? = null, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, style = AppType.body, color = if (enabled) AppColors.text else AppColors.textMuted) },
        leadingIcon = { AppIcon(icon, size = 22.dp) },
        trailingIcon = state?.let { on ->
            { Text(stringResource(if (on) R.string.on else R.string.off), style = AppType.label, color = if (on) AppColors.accent else AppColors.textMuted) }
        },
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
private fun HelpDialog(onDismiss: () -> Unit) {
    AppDialog(stringResource(R.string.search_help), onDismiss) {
        listOf(
            R.string.help_list_title to R.string.help_list,
            R.string.help_ingredients_title to R.string.help_ingredients,
            R.string.help_random_title to R.string.help_random,
        ).forEach { (title, text) ->
            Text(stringResource(title), style = AppType.heading, modifier = Modifier.padding(top = 8.dp))
            Text(stringResource(text), style = AppType.body)
        }
    }
}

/** "Aktualisiert vor 3 Min."; the relative time stays current while it is visible. */
@Composable
private fun syncText(status: SyncStatus?): String {
    if (status == null) return ""
    val now by produceState(Instant.now(), status) {
        while (true) {
            value = Instant.now()
            delay(15_000)
        }
    }
    val last = status.lastSuccess?.let(::parseInstant) ?: return stringResource(R.string.never_updated)
    val minutes = Duration.between(last, now).toMinutes().toInt()
    val time = when {
        minutes < 1 -> stringResource(R.string.just_now)
        minutes < 60 -> stringResource(R.string.minutes_ago, minutes)
        minutes < 24 * 60 -> stringResource(R.string.hours_ago, minutes / 60)
        else -> stringResource(R.string.on_date, dateFormat.withZone(ZoneId.systemDefault()).format(last))
    }
    return stringResource(if (status.lastError == null) R.string.updated else R.string.updated_with_error, time)
}

private val dateFormat = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(Locale.GERMANY)

private fun parseInstant(text: String): Instant? = try {
    Instant.parse(text)
} catch (_: DateTimeException) {
    null
}
