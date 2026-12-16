package com.tfassbender.recipes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeFilterTest {
    private val recipes = listOf(
        RecipeSummary("zwiebelkuchen", "Zwiebelkuchen", listOf("auflauf", "backen")),
        RecipeSummary("huehner", "Ähnlich wie Huhn", listOf("suppe")),
        RecipeSummary("nudel_kaese", "Nudelauflauf - Käse", listOf("nudeln", "auflauf")),
        RecipeSummary("bolognese", "Bolognese", listOf("nudeln", "Soße")),
        RecipeSummary("ohne_titel", null),
    )

    private fun names(filter: TagFilter = TagFilter.All, query: String = "") =
        RecipeFilter.filter(recipes, filter, query, setOf("bolognese")).map { it.name }

    @Test
    fun `sorts in German order by the shown name`() =
        assertEquals(listOf("huehner", "bolognese", "nudel_kaese", "ohne_titel", "zwiebelkuchen"), names())

    @Test
    fun `combines tag and search`() {
        assertEquals(listOf("nudel_kaese", "zwiebelkuchen"), names(TagFilter.Tag("auflauf")))
        assertEquals(listOf("nudel_kaese"), names(TagFilter.Tag("auflauf"), "NUDEL"))
        assertEquals(listOf("bolognese"), names(TagFilter.Favorites))
        assertEquals(listOf("ohne_titel"), names(TagFilter.Untagged))
    }

    @Test
    fun `all terms must match, hash tags exactly`() {
        assertEquals(listOf("nudel_kaese"), names(query = "  käse #nudeln "))
        assertEquals(emptyList<String>(), names(query = "#nudel"))
        assertEquals(listOf("bolognese"), names(query = "#soße"))
        assertEquals(listOf("bolognese", "nudel_kaese"), names(query = "nudeln"))
    }

    @Test
    fun `lists the tags with counts`() {
        val options = RecipeFilter.options(recipes, setOf("bolognese", "deleted"))
        assertEquals(
            listOf(
                TagOption(TagFilter.All, 5), TagOption(TagFilter.Favorites, 1), TagOption(TagFilter.Tag("auflauf"), 2),
                TagOption(TagFilter.Tag("backen"), 1), TagOption(TagFilter.Tag("nudeln"), 2), TagOption(TagFilter.Tag("Soße"), 1),
                TagOption(TagFilter.Tag("suppe"), 1), TagOption(TagFilter.Untagged, 1),
            ),
            options,
        )
        assertFalse(RecipeFilter.options(recipes.take(1), emptySet()).any { it.filter == TagFilter.Untagged })
    }

    @Test
    fun `toggles tags in the random filter`() {
        assertEquals("kartoffel #suppe", RecipeFilter.toggleTag("Kartoffel", "suppe"))
        assertEquals("kartoffel", RecipeFilter.toggleTag("#Suppe kartoffel", "suppe"))
    }

    @Test
    fun `random never repeats unless there is only one`() {
        repeat(50) { assertEquals("bolognese", pickRandom(listOf(recipes[2], recipes[3]), "nudel_kaese")?.name) }
        assertEquals("bolognese", pickRandom(listOf(recipes[3]), "bolognese")?.name)
        assertNull(pickRandom(emptyList(), null))
    }

    @Test
    fun `links survive a round trip`() {
        listOf("bolognese", "käsespätzle mit + & 100% #1", "a/b").forEach {
            assertEquals(it, RecipeLink.parse(RecipeLink.create("https://example.com/", it)))
        }
        assertEquals("https://example.com/#/recipe/k%C3%A4se%20x", RecipeLink.create("https://example.com/", "käse x"))
        assertEquals("a+b", RecipeLink.parse("https://example.com/#/recipe/a+b"))
        assertNull(RecipeLink.parse("https://example.com/"))
        assertNull(RecipeLink.parse("https://example.com/#/recipe/"))
        assertNull(RecipeLink.parse("https://example.com/#/recipe/%zz"))
    }
}
