package com.tfassbender.recipes.integration

import com.tfassbender.recipes.data.RecipeRepository
import com.tfassbender.recipes.data.remote.ApiResult
import com.tfassbender.recipes.data.remote.RecipesApi
import com.tfassbender.recipes.domain.Block
import com.tfassbender.recipes.domain.SectionKind
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

/**
 * The data layer and the parser against a running local server (`./gradlew quarkusDev` in the repo root) with any
 * recipes. Skipped when no server answers. Another server: -Drecipes.it.baseUrl=http://localhost:4711/
 */
class IntegrationTest {
    private val baseUrl = System.getProperty("recipes.it.baseUrl") ?: "http://localhost:4711/"
    private val api = RecipesApi(baseUrl, OkHttpClient.Builder().connectTimeout(1, TimeUnit.SECONDS).build())
    private val repository = RecipeRepository(api)

    @Before
    fun serverRunning() = runBlocking { assumeTrue("no server at $baseUrl", api.syncStatus() is ApiResult.Success) }

    @Test
    fun `the app parses every recipe like the server does`() = runBlocking {
        repository.refreshList()
        val recipes = checkNotNull(repository.recipes.value)
        assertTrue("the server has no recipes", recipes.isNotEmpty())
        recipes.forEach { summary ->
            val recipe = (repository.loadRecipe(summary.name) as ApiResult.Success).value
            assertEquals(summary.title, recipe.title)
            assertEquals(summary.tags, recipe.tags)
            assertEquals(summary.images, recipe.images)
            recipe.sections.filter { it.kind == SectionKind.PREPARATION }.forEach { section ->
                assertTrue("${summary.name} has no steps", section.blocks.any { it is Block.Step })
            }
        }
    }

    @Test
    fun `searches by tag`() = runBlocking {
        repository.refreshList()
        val tag = checkNotNull(repository.recipes.value).flatMap { it.tags }.first()
        val found = (repository.matchingRecipes("#$tag") as ApiResult.Success).value
        assertEquals(checkNotNull(repository.recipes.value).filter { tag in it.tags }, found)
    }
}
