package com.tfassbender.recipes.domain

import kotlinx.serialization.Serializable
import java.text.Collator
import java.util.Locale

/** The entry chosen in the tag row or the tag panel. */
@Serializable
sealed interface TagFilter {
    @Serializable data object All : TagFilter
    @Serializable data object Favorites : TagFilter
    @Serializable data class Tag(val tag: String) : TagFilter

    /** Recipes without any tag ("Andere"). */
    @Serializable data object Untagged : TagFilter
}

data class TagOption(val filter: TagFilter, val count: Int)

object RecipeFilter {
    /** German alphabetical order ("ä" next to "a"). A new collator per call, since they are not thread-safe. */
    private fun collator() = Collator.getInstance(Locale.GERMAN)

    fun sorted(recipes: List<RecipeSummary>): List<RecipeSummary> {
        val collator = collator()
        return recipes.sortedWith { a, b -> collator.compare(a.displayName, b.displayName) }
    }

    /** "Alle", "Favoriten", all tags in alphabetical order and, only if needed, the recipes without tags. */
    fun options(recipes: List<RecipeSummary>, favorites: Set<String>): List<TagOption> {
        val collator = collator()
        val tags = recipes.flatMap { it.tags.distinct() }.groupingBy { it }.eachCount()
        val untagged = recipes.count { it.tags.isEmpty() }
        return listOf(TagOption(TagFilter.All, recipes.size), TagOption(TagFilter.Favorites, recipes.count { it.name in favorites })) +
            tags.entries.sortedWith { a, b -> collator.compare(a.key, b.key) }.map { TagOption(TagFilter.Tag(it.key), it.value) } +
            if (untagged > 0) listOf(TagOption(TagFilter.Untagged, untagged)) else emptyList()
    }

    fun filter(recipes: List<RecipeSummary>, filter: TagFilter, query: String, favorites: Set<String>): List<RecipeSummary> =
        sorted(recipes.filter { matchesTag(it, filter, favorites) && matchesQuery(it, query) })

    private fun matchesTag(recipe: RecipeSummary, filter: TagFilter, favorites: Set<String>) = when (filter) {
        TagFilter.All -> true
        TagFilter.Favorites -> recipe.name in favorites
        is TagFilter.Tag -> filter.tag in recipe.tags
        TagFilter.Untagged -> recipe.tags.isEmpty()
    }

    /** The website's rules (`filterRecipes`): all terms must match; "#tag" matches a tag exactly, others any part. */
    fun matchesQuery(recipe: RecipeSummary, query: String): Boolean {
        val tags = recipe.tags.map { it.lowercase() }
        return terms(query).all { term ->
            if (term.startsWith("#")) term.substring(1) in tags
            else term in recipe.name.lowercase() || term in recipe.title.orEmpty().lowercase() || tags.any { term in it }
        }
    }

    fun terms(query: String): List<String> = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }

    /** Adds "#tag" to the filter text of the random recipe, or removes it if it's already there. */
    fun toggleTag(query: String, tag: String): String {
        val term = "#" + tag.lowercase()
        val terms = terms(query)
        return (if (term in terms) terms - term else terms + term).joinToString(" ")
    }
}

/** Picks a random recipe, but not the [previous] one again (that would look like the button did nothing). */
fun pickRandom(recipes: List<RecipeSummary>, previous: String?): RecipeSummary? =
    (recipes.filter { it.name != previous }.ifEmpty { recipes }).randomOrNull()
