package com.tfassbender.recipes.data

import com.tfassbender.recipes.data.remote.ApiError
import com.tfassbender.recipes.data.remote.ApiResult
import com.tfassbender.recipes.data.remote.RecipesApi
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class RecipeRepositoryTest {
    private val server = MockWebServer()
    private lateinit var api: RecipesApi
    private lateinit var repository: RecipeRepository

    @Before
    fun setUp() {
        server.start()
        api = RecipesApi(server.url("/").toString(), OkHttpClient())
        repository = RecipeRepository(api)
    }

    @After
    fun tearDown() = server.shutdown()

    private fun respond(body: String, status: Int = 200) =
        server.enqueue(MockResponse().setResponseCode(status).setHeader("Content-Type", "application/json").setBody(body))

    private val list = """[
        {"name":"a","title":"Apfelkuchen","tags":["backen"],"images":[{"path":"a b/ä.jpg","caption":null}],"new":1},
        {"name":"b","title":null,"tags":[],"images":[]}]"""

    @Test
    fun `loads the list and keeps it when a refresh fails`() = runBlocking {
        respond(list)
        repository.refreshList()
        assertEquals(listOf("Apfelkuchen", "b"), repository.recipes.value?.map { it.displayName })

        respond("<html>proxy</html>", 502)
        repository.refreshList()
        assertEquals(2, repository.recipes.value?.size)
        assertEquals(ApiError.Server(502, null), repository.listError.value)
    }

    @Test
    fun `encodes recipe names and image paths`() = runBlocking {
        respond("# Käse/Brot")
        assertEquals("Käse/Brot", (repository.loadRecipe("käse/brot 1") as ApiResult.Success).value.title)
        assertEquals("/recipes/k%C3%A4se%2Fbrot%201/raw", server.takeRequest().path)
        assertEquals(server.url("/").toString() + "images/a%20b/%C3%A4.jpg", repository.imageUrl("a b/ä.jpg"))
    }

    @Test
    fun `an unknown recipe is not found and leaves the cache`() = runBlocking {
        respond("# A")
        repository.loadRecipe("a")
        assertEquals("A", repository.cachedRecipe("a")?.title)
        respond("", 404)
        assertEquals(ApiResult.Failure(ApiError.NotFound), repository.loadRecipe("a"))
        assertNull(repository.cachedRecipe("a"))
    }

    @Test
    fun `a manual sync reloads the list, the cooldown is reported`() = runBlocking {
        respond("""{"gitEnabled":true,"lastSuccess":"2026-12-16T13:11:25.027398023Z","lastError":null}""")
        respond(list)
        repository.syncNow()
        assertEquals("POST", server.takeRequest().method)
        assertEquals(2, repository.recipes.value?.size)

        respond("""{"message":"Manual pull is on cooldown","retryAfterSeconds":42}""", 429)
        respond("""{"gitEnabled":true,"lastSuccess":"2026-12-16T13:11:25.027398023Z"}""")
        assertEquals(ApiResult.Failure(ApiError.Cooldown(42)), repository.syncNow())
    }

    @Test
    fun `a new server sync reloads the list`() = runBlocking {
        respond("""{"gitEnabled":true,"lastSuccess":"2026-12-16T13:00:00Z"}""")
        repository.refreshStatus()
        assertNull(repository.recipes.value)
        respond("""{"gitEnabled":true,"lastSuccess":"2026-12-16T13:05:00Z"}""")
        respond(list)
        repository.refreshStatus()
        assertEquals(2, repository.recipes.value?.size)
    }

    @Test
    fun `the random filter only keeps recipes with every ingredient`() = runBlocking {
        respond(list)
        assertEquals(2, (repository.matchingRecipes(" ") as ApiResult.Success).value.size)
        respond("""{"ingredientCount":2,"tags":[],"results":[{"name":"b","title":null,"score":2,"matchedIngredients":["x","y"]},{"name":"a","title":"A","score":1,"matchedIngredients":["x"]}],"resultsMissingTags":[]}""")
        assertEquals(listOf("b"), (repository.matchingRecipes("x y") as ApiResult.Success).value.map { it.name })
        server.takeRequest()
        assertEquals("/recipes/search?q=x%20y", server.takeRequest().path)
    }

    @Test
    fun `no connection is a network error`() = runBlocking {
        server.shutdown()
        assertEquals(ApiResult.Failure(ApiError.Network), repository.loadRecipe("a"))
    }
}
