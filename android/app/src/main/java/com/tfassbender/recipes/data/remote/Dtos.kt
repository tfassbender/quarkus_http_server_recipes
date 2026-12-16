package com.tfassbender.recipes.data.remote

import com.tfassbender.recipes.domain.RecipeImage
import com.tfassbender.recipes.domain.RecipeSummary
import kotlinx.serialization.Serializable

/* The server's JSON (net.tfassbender.service and .sync). Change them together. */

@Serializable
data class RecipeSummaryDto(
    val name: String,
    val title: String? = null,
    val tags: List<String> = emptyList(),
    val images: List<RecipeImageDto> = emptyList(),
) {
    fun toDomain() = RecipeSummary(name, title, tags, images.map { RecipeImage(it.path, it.caption) })
}

@Serializable
data class RecipeImageDto(val path: String, val caption: String? = null)

/** [lastSuccess] is an ISO timestamp; null if the server never synced. */
@Serializable
data class SyncStatus(val gitEnabled: Boolean, val lastSuccess: String? = null, val lastError: String? = null)

/** [results] have all searched tags, [resultsMissingTags] only match ingredients. Both are sorted by score. */
@Serializable
data class IngredientSearchResponse(
    val ingredientCount: Int,
    val tags: List<String> = emptyList(),
    val results: List<IngredientSearchResult> = emptyList(),
    val resultsMissingTags: List<IngredientSearchResult> = emptyList(),
)

@Serializable
data class IngredientSearchResult(val name: String, val title: String? = null, val score: Int, val matchedIngredients: List<String> = emptyList()) {
    val displayName: String get() = title?.takeIf { it.isNotEmpty() } ?: name
}

@Serializable
data class ErrorResponse(val message: String? = null, val retryAfterSeconds: Long? = null)
