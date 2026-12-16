package com.tfassbender.recipes.ui.theme

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tfassbender.recipes.R

/** The colors of the mockups (doc/mockups). The app is dark only. */
object AppColors {
    val bg = Color(0xFF15181B)
    val surface = Color(0xFF1E2327)
    val surfaceHigh = Color(0xFF283036)
    val border = Color(0xFF39434C)
    val checkbox = Color(0xFF7D8993)
    val text = Color(0xFFEEF1F3)
    val textMuted = Color(0xFFA9B4BD)
    val accent = Color(0xFFF5B942)
    val onAccent = Color(0xFF1B1500)
    val done = Color(0xFF8FD0A0)
    val error = Color(0xFFFF8A80)
}

@OptIn(ExperimentalTextApi::class)
private fun variableFont(resource: Int, vararg weights: FontWeight) = FontFamily(
    weights.map { Font(resource, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight))) },
)

private val Figtree = variableFont(R.font.figtree, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
private val Bricolage = variableFont(R.font.bricolage_grotesque, FontWeight.Bold)

object AppType {
    private val base = TextStyle(fontFamily = Figtree, color = AppColors.text)
    val pageTitle = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 35.sp, color = AppColors.text)
    val sectionTitle = pageTitle.copy(fontSize = 22.sp, lineHeight = 27.sp)
    val heading = base.copy(fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold)
    /** Ingredients and steps: a little larger, they are read from a distance while cooking. */
    val recipe = base.copy(fontSize = 17.sp, lineHeight = 25.sp)
    val body = base.copy(fontSize = 16.sp, lineHeight = 23.sp)
    val label = base.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val small = base.copy(fontSize = 14.sp, lineHeight = 19.sp, color = AppColors.textMuted)
    val caption = base.copy(fontSize = 13.sp, lineHeight = 17.sp, color = AppColors.textMuted)
}

@Composable
fun RecipesTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = AppColors.accent, onPrimary = AppColors.onAccent,
        background = AppColors.bg, onBackground = AppColors.text,
        surface = AppColors.bg, onSurface = AppColors.text,
        surfaceVariant = AppColors.surfaceHigh, onSurfaceVariant = AppColors.textMuted,
        surfaceContainer = AppColors.surfaceHigh, surfaceContainerHigh = AppColors.surfaceHigh,
        outline = AppColors.border, outlineVariant = AppColors.border, error = AppColors.error,
    )
    val typography = Typography(bodyLarge = AppType.body, bodyMedium = AppType.body, bodySmall = AppType.small, labelLarge = AppType.label)
    MaterialTheme(colorScheme = scheme, typography = typography) {
        CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(AppColors.accent, AppColors.accent.copy(alpha = 0.35f)), content = content)
    }
}
