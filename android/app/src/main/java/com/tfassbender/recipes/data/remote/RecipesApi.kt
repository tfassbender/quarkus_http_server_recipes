package com.tfassbender.recipes.data.remote

import com.tfassbender.recipes.domain.RecipeSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** The server's REST API (net.tfassbender.rest). */
class RecipesApi(baseUrl: String, private val client: OkHttpClient) {
    private val base = baseUrl.toHttpUrl()
    private val json = Json { ignoreUnknownKeys = true }

    /** A manual sync waits until the server has pulled from git. */
    private val syncClient = client.newBuilder().readTimeout(60, TimeUnit.SECONDS).build()

    suspend fun recipes(): ApiResult<List<RecipeSummary>> =
        get(url("recipes")) { body -> json.decodeFromString<List<RecipeSummaryDto>>(body).map { it.toDomain() } }

    /** The unchanged recipe file, parsed by `RecipeParser`. */
    suspend fun rawRecipe(name: String): ApiResult<String> = get(url("recipes", name, "raw")) { it }

    suspend fun searchIngredients(query: String): ApiResult<IngredientSearchResponse> =
        get(url("recipes", "search").newBuilder().addQueryParameter("q", query).build()) { json.decodeFromString(it) }

    suspend fun syncStatus(): ApiResult<SyncStatus> = get(url("sync")) { json.decodeFromString(it) }

    suspend fun sync(): ApiResult<SyncStatus> =
        execute(syncClient, Request.Builder().url(url("sync")).post(ByteArray(0).toRequestBody()).build()) { json.decodeFromString(it) }

    /** [path] can contain subdirectories, so its slashes stay. */
    fun imageUrl(path: String): String = base.newBuilder().addPathSegment("images")
        .apply { path.split('/').forEach { addPathSegment(it) } }.build().toString()

    private fun url(vararg segments: String): HttpUrl = base.newBuilder().apply { segments.forEach { addPathSegment(it) } }.build()

    private suspend fun <T> get(url: HttpUrl, parse: (String) -> T) = execute(client, Request.Builder().url(url).build(), parse)

    private suspend fun <T> execute(client: OkHttpClient, request: Request, parse: (String) -> T): ApiResult<T> = try {
        client.newCall(request).await().use { response ->
            withContext(Dispatchers.IO) {
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) ApiResult.Success(parse(body)) else ApiResult.Failure(error(response, body))
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: IOException) {
        ApiResult.Failure(ApiError.Network)
    } catch (_: IllegalArgumentException) { // also covers SerializationException
        ApiResult.Failure(ApiError.Unexpected)
    }

    private fun error(response: Response, body: String): ApiError {
        val details = try {
            json.decodeFromString<ErrorResponse>(body)
        } catch (_: IllegalArgumentException) { // e.g. the HTML error page of a proxy
            ErrorResponse()
        }
        return when (response.code) {
            404 -> ApiError.NotFound
            429 -> ApiError.Cooldown(details.retryAfterSeconds ?: response.header("Retry-After")?.toLongOrNull() ?: 60)
            else -> ApiError.Server(response.code, details.message)
        }
    }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onResponse(call: Call, response: Response) = continuation.resume(response) { _, value, _ -> value.close() }
            override fun onFailure(call: Call, e: IOException) {
                if (!continuation.isCancelled) continuation.resumeWithException(e)
            }
        })
    }
}
