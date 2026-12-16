package com.tfassbender.recipes.domain

import java.net.URLDecoder
import java.net.URLEncoder

/** The website's links to a recipe: `https://<host>/#/recipe/<encoded name>`. */
object RecipeLink {
    private const val PREFIX = "#/recipe/"

    fun create(siteUrl: String, name: String): String =
        siteUrl.trimEnd('/') + "/" + PREFIX + URLEncoder.encode(name, "UTF-8").replace("+", "%20")

    /** The recipe name of a link, or null if it doesn't lead to a recipe (e.g. the start page). */
    fun parse(url: String): String? {
        val start = url.indexOf(PREFIX).takeIf { it >= 0 } ?: return null
        return try {
            // "+" is a normal character here, only form data uses it for spaces
            URLDecoder.decode(url.substring(start + PREFIX.length).replace("+", "%2B"), "UTF-8").takeIf { it.isNotBlank() }
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
