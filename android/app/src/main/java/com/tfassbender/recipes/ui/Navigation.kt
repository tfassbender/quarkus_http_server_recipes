package com.tfassbender.recipes.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import com.tfassbender.recipes.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class Tab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    RECIPES(R.string.tab_recipes, R.drawable.ic_book),
    INGREDIENTS(R.string.tab_ingredients, R.drawable.ic_carrot),
    RANDOM(R.string.tab_random, R.drawable.ic_dice),
}

@Serializable
data class OpenImage(val path: String, val caption: String?)

/**
 * What is shown: a tab, above it an open recipe, above that a full-screen image. On wide screens the recipe is shown
 * next to the tab instead of covering it. "Back" closes them in reverse order and then returns to the recipe list.
 */
@Serializable
data class Place(val tab: Tab = Tab.RECIPES, val recipe: String? = null, val image: OpenImage? = null) {
    fun back(): Place? = when {
        image != null -> copy(image = null)
        recipe != null -> copy(recipe = null)
        tab != Tab.RECIPES -> Place()
        else -> null
    }
}

class Navigator(initial: Place = Place()) {
    var place by mutableStateOf(initial)
        private set

    val canGoBack: Boolean get() = place.back() != null

    fun back() {
        place.back()?.let { place = it }
    }

    /** With [keepRecipe] (wide screens) the recipe stays open next to the new tab. */
    fun openTab(tab: Tab, keepRecipe: Boolean) {
        place = Place(tab, place.recipe.takeIf { keepRecipe })
    }

    fun openRecipe(name: String) {
        place = place.copy(recipe = name, image = null)
    }

    /** A recipe opened from outside (a link): back leads to the recipe list. */
    fun openLink(name: String) {
        place = Place(recipe = name)
    }

    fun openImage(image: OpenImage) {
        place = place.copy(image = image)
    }

    fun closeRecipe() {
        place = place.copy(recipe = null, image = null)
    }

    companion object {
        val saver: Saver<Navigator, String> = Saver(save = { Json.encodeToString(it.place) }, restore = { Navigator(Json.decodeFromString(it)) })
    }
}
