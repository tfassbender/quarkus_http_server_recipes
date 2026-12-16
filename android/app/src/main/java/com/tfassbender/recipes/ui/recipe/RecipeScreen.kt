package com.tfassbender.recipes.ui.recipe

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.tfassbender.recipes.BuildConfig
import com.tfassbender.recipes.R
import com.tfassbender.recipes.data.remote.ApiError
import com.tfassbender.recipes.domain.Amounts
import com.tfassbender.recipes.domain.Block
import com.tfassbender.recipes.domain.Line
import com.tfassbender.recipes.domain.Recipe
import com.tfassbender.recipes.domain.RecipeImage
import com.tfassbender.recipes.domain.RecipeLink
import com.tfassbender.recipes.domain.SectionKind
import com.tfassbender.recipes.domain.ServingUnit
import com.tfassbender.recipes.domain.Servings
import com.tfassbender.recipes.domain.ServingsParser
import com.tfassbender.recipes.ui.MainViewModel
import com.tfassbender.recipes.ui.OpenImage
import com.tfassbender.recipes.ui.common.AppIcon
import com.tfassbender.recipes.ui.common.FavoriteButton
import com.tfassbender.recipes.ui.common.IconButton
import com.tfassbender.recipes.ui.common.IconToggle
import com.tfassbender.recipes.ui.common.LocalContainer
import com.tfassbender.recipes.ui.common.Message
import com.tfassbender.recipes.ui.common.errorText
import com.tfassbender.recipes.ui.theme.AppColors
import com.tfassbender.recipes.ui.theme.AppType
import kotlin.math.abs

/** One scrolling page with ingredients and preparation; it scrolls behind the system's navigation bar. [onBack] is null next to the list on wide screens. */
@Composable
fun RecipeScreen(name: String, main: MainViewModel, vm: RecipeViewModel, favorite: Boolean, keepScreenOn: Boolean, onBack: (() -> Unit)?, onOpenImage: (OpenImage) -> Unit) {
    val state = vm.state?.takeIf { it.name == name }
    val recipe = state?.recipe
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (onBack != null) IconButton(R.drawable.ic_back, stringResource(R.string.back), onBack)
            Spacer(Modifier.weight(1f))
            IconToggle(R.drawable.ic_sun, stringResource(R.string.keep_screen_on), keepScreenOn, main::toggleKeepScreenOn)
            FavoriteButton(favorite, { main.toggleFavorite(name) }, tintOff = AppColors.text)
            ShareButton(name, recipe?.title ?: name)
        }
        when {
            recipe != null -> RecipeContent(name, recipe, vm, onOpenImage)
            state?.error == ApiError.NotFound -> Unit // a dialog explains it and closes the page
            state?.error != null -> Message(errorText(state.error), onRetry = { vm.load(name) })
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
    }
}

@Composable
private fun ShareButton(name: String, title: String) {
    val context = LocalContext.current
    IconButton(R.drawable.ic_share, stringResource(R.string.share_link), {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, title)
            .putExtra(Intent.EXTRA_TEXT, RecipeLink.create(BuildConfig.SITE_URL, name))
        context.startActivity(Intent.createChooser(send, null))
    })
}

@Composable
private fun RecipeContent(name: String, recipe: Recipe, vm: RecipeViewModel, onOpenImage: (OpenImage) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 640.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp)) {
                // a single image fits next to the title on wide screens
                if (wide && recipe.images.size == 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Title(name, recipe) }
                        RecipeImages(recipe.images, Modifier.width(300.dp), onOpenImage)
                    }
                } else {
                    Title(name, recipe)
                    if (recipe.images.isNotEmpty()) RecipeImages(recipe.images, Modifier.padding(top = 16.dp), onOpenImage)
                }
                recipe.sections.forEachIndexed { index, section ->
                    Spacer(Modifier.height(28.dp))
                    if (section.kind == SectionKind.INGREDIENTS) {
                        Ingredients(name, recipe, index, vm)
                    } else {
                        SectionTitle(section.title)
                        Spacer(Modifier.height(12.dp))
                        Blocks(section.blocks)
                    }
                }
            }
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
        }
    }
}

@Composable
private fun Title(name: String, recipe: Recipe) {
    Text(recipe.title ?: name, style = AppType.pageTitle, modifier = Modifier.semantics { heading() })
    if (recipe.intro.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Blocks(recipe.intro)
    }
    if (recipe.tags.isNotEmpty()) Text(recipe.tags.joinToString("  ") { "#$it" }, style = AppType.small, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) = Text(text, style = AppType.sectionTitle, modifier = modifier.semantics { heading() })

/** One image fills the width, several are in a row that scrolls sideways. Images that can't be loaded are left out. */
@Composable
private fun RecipeImages(images: List<RecipeImage>, modifier: Modifier, onOpen: (OpenImage) -> Unit) {
    val repository = LocalContainer.current.repository
    val broken = remember(images) { mutableStateOf(emptySet<String>()) }
    val visible = images.filter { it.path !in broken.value }
    val single = visible.size == 1
    Row(if (single) modifier else modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        visible.forEach { image ->
            Column(if (single) Modifier.fillMaxWidth() else Modifier.width(220.dp)) {
                AsyncImage(
                    model = repository.imageUrl(image.path),
                    contentDescription = image.caption ?: stringResource(R.string.open_image),
                    contentScale = ContentScale.Crop,
                    onError = { broken.value += image.path },
                    modifier = Modifier.fillMaxWidth().height(if (single) 200.dp else 150.dp).clip(RoundedCornerShape(16.dp)).background(AppColors.surface)
                        .clickable(onClickLabel = stringResource(R.string.open_image)) { onOpen(OpenImage(image.path, image.caption)) },
                )
                if (image.caption != null) Text(image.caption, style = AppType.caption, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------- ingredients

@Composable
private fun Ingredients(name: String, recipe: Recipe, index: Int, vm: RecipeViewModel) {
    val section = recipe.sections[index]
    val servings = remember(recipe, index) { ServingsParser.forSection(recipe, index) }
    val base = servings?.base?.toDouble() ?: 1.0
    val count = vm.count(name, index) ?: base
    val factor = count / base
    val scalable = remember(section) { section.blocks.any { it is Block.Ingredient && Amounts.isScalable(it.amount) } }

    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionTitle(section.title, Modifier.weight(1f))
        if (scalable) AmountStepper(servings, count) { vm.setCount(name, index, it.takeIf { new -> abs(new - base) > 1e-9 }) }
    }
    if (abs(factor - 1) > 1e-9) {
        Column(Modifier.padding(top = 8.dp)) {
            Text(stringResource(R.string.scaled_note), style = AppType.small)
            Text(
                stringResource(R.string.reset), style = AppType.label, color = AppColors.accent,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { vm.setCount(name, index, null) }.padding(vertical = 12.dp),
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    section.blocks.forEach { block ->
        if (block is Block.Ingredient) {
            IngredientRow(block, factor, vm.isTicked(name, block.id)) { vm.toggle(name, block.id) }
        } else {
            Box(Modifier.padding(top = 14.dp, bottom = 4.dp)) { BlockView(block) }
        }
    }
}

/** Portions in whole steps, or the factor in halves if the recipe doesn't name a number of portions. */
@Composable
private fun AmountStepper(servings: Servings?, count: Double, onChange: (Double) -> Unit) {
    val step = if (servings == null) 0.5 else 1.0
    val label = when (servings?.unit) {
        ServingUnit.PORTIONS -> pluralStringResource(R.plurals.portions, count.toInt(), count.toInt())
        ServingUnit.PERSONS -> pluralStringResource(R.plurals.persons, count.toInt(), count.toInt())
        ServingUnit.PIECES -> stringResource(R.string.pieces, count.toInt())
        null -> stringResource(R.string.factor, Amounts.formatFactor(count))
    }
    Row(Modifier.clip(CircleShape).background(AppColors.surfaceHigh), verticalAlignment = Alignment.CenterVertically) {
        IconButton(R.drawable.ic_minus, stringResource(R.string.less), { onChange(count - step) }, enabled = count - step >= step)
        Text(label, style = AppType.label, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 92.dp).semantics { liveRegion = LiveRegionMode.Polite })
        IconButton(R.drawable.ic_plus, stringResource(R.string.more), { onChange(count + step) }, enabled = count + step <= 500)
    }
}

@Composable
private fun IngredientRow(ingredient: Block.Ingredient, factor: Double, ticked: Boolean, onToggle: () -> Unit) {
    Column(Modifier.toggleable(ticked, role = Role.Checkbox) { onToggle() }) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(ticked)
            val color = if (ticked) AppColors.textMuted else AppColors.text
            Text(Amounts.scale(ingredient.amount, factor), style = AppType.recipe, fontWeight = FontWeight.Bold, color = if (ticked) AppColors.textMuted else AppColors.accent, modifier = Modifier.width(92.dp))
            Text(ingredient.text.styled(), style = AppType.recipe, color = color, textDecoration = if (ticked) TextDecoration.LineThrough else null, modifier = Modifier.weight(1f))
        }
        HorizontalDivider(color = AppColors.surfaceHigh)
    }
}

@Composable
private fun Checkbox(checked: Boolean) {
    val fill by animateColorAsState(if (checked) AppColors.done else Color.Transparent, label = "checkbox")
    val shape = RoundedCornerShape(7.dp)
    Box(Modifier.size(22.dp).clip(shape).background(fill).border(2.dp, if (checked) AppColors.done else AppColors.checkbox, shape), contentAlignment = Alignment.Center) {
        if (checked) AppIcon(R.drawable.ic_check, size = 16.dp, tint = AppColors.bg)
    }
}

// ---------------------------------------------------------------------------------------------- text blocks

@Composable
private fun Blocks(blocks: List<Block>) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { blocks.forEach { BlockView(it) } }
}

@Composable
private fun BlockView(block: Block) {
    when (block) {
        is Block.Paragraph -> Lines(block.lines)
        is Block.SubHeading -> Text(block.text.styled(), style = AppType.heading, modifier = Modifier.semantics { heading() })
        is Block.Step -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(AppColors.surfaceHigh), contentAlignment = Alignment.Center) {
                Text("${block.number}", style = AppType.label, color = AppColors.accent)
            }
            Box(Modifier.weight(1f).padding(top = 2.dp)) { Lines(block.lines) }
        }
        is Block.ItemList -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            block.items.forEachIndexed { index, item ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (block.ordered) "${index + 1}." else "•", style = AppType.recipe, color = AppColors.textMuted)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) { item.forEach { BlockView(it) } }
                }
            }
        }
        is Block.Table -> Column {
            block.rows.forEach { row ->
                Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { Text(it.styled(), style = AppType.recipe, modifier = Modifier.weight(1f)) }
                }
                HorizontalDivider(color = AppColors.surfaceHigh)
            }
        }
        is Block.Code -> Text(
            block.text, style = AppType.body, fontFamily = FontFamily.Monospace,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(AppColors.surface).horizontalScroll(rememberScrollState()).padding(12.dp),
        )
        is Block.Ingredient -> Unit // only in ingredient sections, drawn by Ingredients()
    }
}

@Composable
private fun Lines(lines: List<Line>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { lines.forEach { Text(it.styled(), style = AppType.recipe) } }
}

private fun Line.styled(): AnnotatedString = buildAnnotatedString {
    spans.forEach { span ->
        val style = SpanStyle(
            fontWeight = if (span.bold) FontWeight.Bold else null,
            fontStyle = if (span.italic) FontStyle.Italic else null,
            fontFamily = if (span.code) FontFamily.Monospace else null,
        )
        val link = span.link
        if (link == null) withStyle(style) { append(span.text) }
        else withLink(LinkAnnotation.Url(link, TextLinkStyles(style.copy(color = AppColors.accent, textDecoration = TextDecoration.Underline)))) { append(span.text) }
    }
}
