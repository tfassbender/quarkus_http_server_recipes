package com.tfassbender.recipes.domain

/** An entry of the recipe list (`GET /recipes`). [name] is the file name without extension and identifies the recipe. */
data class RecipeSummary(
    val name: String,
    val title: String?,
    val tags: List<String> = emptyList(),
    val images: List<RecipeImage> = emptyList(),
) {
    val displayName: String get() = title?.takeIf { it.isNotEmpty() } ?: name
}

/** [path] is relative to the server's `/images/`. */
data class RecipeImage(val path: String, val caption: String?)

/** A parsed recipe file. [intro] is everything between the title and the first section, e.g. "2 Portionen". */
data class Recipe(
    val title: String?,
    val tags: List<String>,
    val images: List<RecipeImage>,
    val intro: List<Block>,
    val sections: List<Section>,
)

enum class SectionKind { INGREDIENTS, PREPARATION, OTHER }

data class Section(val title: String, val kind: SectionKind, val blocks: List<Block>)

sealed interface Block {
    /** The lines of a paragraph; single line breaks in the file are kept, as on the website. */
    data class Paragraph(val lines: List<Line>) : Block
    data class SubHeading(val text: Line) : Block
    data class Table(val rows: List<List<Line>>) : Block
    data class ItemList(val ordered: Boolean, val items: List<List<Block>>) : Block
    data class Code(val text: String) : Block

    /** A row of a table in an ingredient section. [id] is unique within the recipe. */
    data class Ingredient(val id: Int, val amount: String, val text: Line) : Block

    /** A step of the preparation, numbered throughout the section. */
    data class Step(val number: Int, val lines: List<Line>) : Block
}

/** A line of text with its formatting. */
data class Line(val spans: List<Span>) {
    constructor(text: String) : this(if (text.isEmpty()) emptyList() else listOf(Span(text)))

    val text: String get() = spans.joinToString("") { it.text }
}

data class Span(val text: String, val bold: Boolean = false, val italic: Boolean = false, val code: Boolean = false, val link: String? = null)
