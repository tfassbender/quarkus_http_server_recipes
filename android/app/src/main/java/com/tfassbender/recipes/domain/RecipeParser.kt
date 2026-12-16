package com.tfassbender.recipes.domain

import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableBody
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.parser.Parser

/**
 * Parses a raw recipe file (`GET /recipes/{name}/raw`): metadata lines at the top, then markdown. The metadata and
 * heading rules mirror the server's `RecipeParser`; keep both in step.
 */
object RecipeParser {
    private val METADATA_LINE = Regex("^<!--\\s*(tags|image):\\s*(.*?)\\s*-->\\s*$")
    private val INGREDIENTS_TITLE = Regex("^Zutaten\\s*:?$", RegexOption.IGNORE_CASE)
    private val PREPARATION_TITLE = Regex("^Zubereitung\\s*:?$", RegexOption.IGNORE_CASE)

    private val markdown = Parser.builder().extensions(listOf(TablesExtension.create())).build()

    fun parse(content: String): Recipe {
        val lines = content.removePrefix("\uFEFF").lines()
        val metadata = lines.map { METADATA_LINE.matchEntire(it) }.takeWhile { it != null }.filterNotNull()
        val tags = metadata.filter { it.groupValues[1] == "tags" }.flatMap { parseTags(it.groupValues[2]) }
        val images = metadata.filter { it.groupValues[1] == "image" }.mapNotNull { parseImage(it.groupValues[2]) }
        return parseBody(lines.drop(metadata.size).joinToString("\n"), tags, images)
    }

    private fun parseTags(value: String) = value.split(Regex("\\s+")).filter { it.startsWith("#") && it.length > 1 }.map { it.substring(1) }

    private fun parseImage(value: String): RecipeImage? {
        val path = value.substringBefore('|').trim()
        val caption = value.substringAfter('|', "").trim()
        return if (path.isEmpty()) null else RecipeImage(path, caption.ifEmpty { null })
    }

    private fun parseBody(text: String, tags: List<String>, images: List<RecipeImage>): Recipe {
        var title: String? = null
        val intro = mutableListOf<Block>()
        val sections = mutableListOf<Pair<String, MutableList<Block>>>()
        for (node in markdown.parse(text).children()) {
            if (node is Heading && node.level == 1 && title == null) {
                title = inline(node).joinToString(" ") { it.text }
            } else if (node is Heading && node.level <= 2) {
                sections += inline(node).joinToString(" ") { it.text } to mutableListOf()
            } else {
                (sections.lastOrNull()?.second ?: intro) += blocks(node)
            }
        }
        var ingredientId = 0
        return Recipe(title, tags, images, intro, sections.map { (name, blocks) ->
            when {
                INGREDIENTS_TITLE.matches(name) -> Section(name, SectionKind.INGREDIENTS, blocks.flatMap { block ->
                    if (block is Block.Table) block.rows.map { toIngredient(ingredientId++, it) } else listOf(block)
                })
                PREPARATION_TITLE.matches(name) -> Section(name, SectionKind.PREPARATION, numberSteps(blocks))
                else -> Section(name, SectionKind.OTHER, blocks)
            }
        })
    }

    /** "| 250g | Mehl |": the first column is the amount, all others are the ingredient. */
    private fun toIngredient(id: Int, cells: List<Line>): Block.Ingredient {
        if (cells.size == 1) return Block.Ingredient(id, "", cells[0])
        val text = cells.drop(1).filter { it.spans.isNotEmpty() }
            .reduceOrNull { a, b -> Line(a.spans + Span(" ") + b.spans) } ?: Line("")
        return Block.Ingredient(id, cells[0].text, text)
    }

    /** Every paragraph is a step. If the whole preparation is a single paragraph, each of its lines is one instead. */
    private fun numberSteps(blocks: List<Block>): List<Block> {
        val single = blocks.filterIsInstance<Block.Paragraph>().singleOrNull()
        var number = 0
        return blocks.flatMap { block ->
            when {
                block !is Block.Paragraph -> listOf(block)
                block === single -> block.lines.map { Block.Step(++number, listOf(it)) }
                else -> listOf(Block.Step(++number, block.lines))
            }
        }
    }

    private fun blocks(node: Node): List<Block> = when (node) {
        is Paragraph -> listOf(Block.Paragraph(inline(node)))
        is Heading -> listOf(Block.SubHeading(Line(inline(node).flatMap { it.spans })))
        is BulletList, is OrderedList -> listOf(Block.ItemList(node is OrderedList, node.children().map { item -> item.children().flatMap(::blocks) }))
        // the header row is left out, as on the website (it is empty in most recipes)
        is TableBlock -> listOf(Block.Table(node.children().filterIsInstance<TableBody>().flatMap { it.children() }.filterIsInstance<TableRow>()
            .map { row -> row.children().map { cell -> Line(inline(cell).flatMap { it.spans }) } }))
        is FencedCodeBlock -> listOf(Block.Code(node.literal.trimEnd()))
        is IndentedCodeBlock -> listOf(Block.Code(node.literal.trimEnd()))
        // raw HTML is shown as text, as on the website
        is HtmlBlock -> listOf(Block.Paragraph(node.literal.lines().map(::Line)))
        is BlockQuote -> node.children().flatMap(::blocks)
        else -> emptyList()
    }

    private fun inline(parent: Node): List<Line> {
        val lines = mutableListOf(mutableListOf<Span>())
        fun visit(node: Node, style: Span) {
            when (node) {
                is Text -> lines.last() += style.copy(text = node.literal)
                is Code -> lines.last() += style.copy(text = node.literal, code = true)
                is HtmlInline -> lines.last() += style.copy(text = node.literal)
                is SoftLineBreak, is HardLineBreak -> lines += mutableListOf<Span>()
                is StrongEmphasis -> node.children().forEach { visit(it, style.copy(bold = true)) }
                is Emphasis -> node.children().forEach { visit(it, style.copy(italic = true)) }
                is Link -> node.children().forEach { visit(it, style.copy(link = node.destination.takeIf(::isWebLink))) }
                else -> node.children().forEach { visit(it, style) }
            }
        }
        parent.children().forEach { visit(it, Span("")) }
        return lines.map { Line(merge(it)) }
    }

    private fun isWebLink(url: String) = url.startsWith("https://") || url.startsWith("http://")

    /** Joins neighbouring spans with the same formatting (the markdown parser splits text at special characters). */
    private fun merge(spans: List<Span>): List<Span> = spans.fold(mutableListOf()) { result, span ->
        val last = result.lastOrNull()
        if (last != null && last.copy(text = "") == span.copy(text = "")) result[result.lastIndex] = last.copy(text = last.text + span.text)
        else result += span
        result
    }

    private fun Node.children(): List<Node> = generateSequence(firstChild) { it.next }.toList()
}
