package com.tfassbender.recipes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeParserTest {
    private val bolognese = """
        <!-- image: pasta/bolognese.jpg | Mit Parmesan | frisch -->
        <!--tags: #nudeln #soße kein-tag-->
        <!--image: topf.png-->
        # Bolognese

        ~4 Portionen

        ## Zutaten

        |  |  |
        |---|---|
        | 250g | Spaghetti |
        | 1 Dose (400g) | **Tomaten** |

        Pfeffer, Knoblauch

        ## Zubereitung

        Hackfleisch anbraten.
        Mit Brühe ablöschen.

        Ca 30 min kochen lassen.

        ## Variationen

        - Brokkoli
        - *Spinat*
    """.trimIndent()

    private fun Block.text() = when (this) {
        is Block.Paragraph -> lines.joinToString("/") { it.text }
        is Block.Step -> "$number:" + lines.joinToString("/") { it.text }
        is Block.Ingredient -> "$id|$amount|${text.text}"
        is Block.SubHeading -> "### ${text.text}"
        else -> toString()
    }

    @Test
    fun `reads metadata, title and sections`() {
        val recipe = RecipeParser.parse(bolognese)
        assertEquals("Bolognese", recipe.title)
        assertEquals(listOf("nudeln", "soße"), recipe.tags)
        assertEquals(listOf(RecipeImage("pasta/bolognese.jpg", "Mit Parmesan | frisch"), RecipeImage("topf.png", null)), recipe.images)
        assertEquals(listOf("~4 Portionen"), recipe.intro.map { it.text() })
        assertEquals(listOf(SectionKind.INGREDIENTS, SectionKind.PREPARATION, SectionKind.OTHER), recipe.sections.map { it.kind })
    }

    @Test
    fun `table rows become ingredients, paragraphs become steps with their line breaks`() {
        val (ingredients, preparation, other) = RecipeParser.parse(bolognese).sections
        assertEquals(listOf("0|250g|Spaghetti", "1|1 Dose (400g)|Tomaten", "Pfeffer, Knoblauch"), ingredients.blocks.map { it.text() })
        assertEquals(listOf(Span("Tomaten", bold = true)), (ingredients.blocks[1] as Block.Ingredient).text.spans)
        assertEquals(listOf("1:Hackfleisch anbraten./Mit Brühe ablöschen.", "2:Ca 30 min kochen lassen."), preparation.blocks.map { it.text() })
        val list = other.blocks.single() as Block.ItemList
        assertEquals(listOf("Brokkoli", "Spinat"), list.items.map { it.single().text() })
    }

    @Test
    fun `a single paragraph is split into one step per line`() {
        val recipe = RecipeParser.parse("# Chili\n\n## Zubereitung\n\nSpeck anbraten\nBohnen dazu\nKochen lassen\n")
        assertEquals(listOf("1:Speck anbraten", "2:Bohnen dazu", "3:Kochen lassen"), recipe.sections.single().blocks.map { it.text() })
    }

    @Test
    fun `sub headings stay in their section, ids and numbers continue`() {
        val recipe = RecipeParser.parse(
            "# Kuchen\n## Zutaten\n### Teig\n| | |\n|---|---|\n| 1 | Ei |\n### Füllung\n| | |\n|---|---|\n| 2 | Äpfel |\n" +
                "## Zubereitung\n### Teig\nKneten\n### Füllung\nSchneiden\n",
        )
        assertEquals(listOf("### Teig", "0|1|Ei", "### Füllung", "1|2|Äpfel"), recipe.sections[0].blocks.map { it.text() })
        assertEquals(listOf("### Teig", "1:Kneten", "### Füllung", "2:Schneiden"), recipe.sections[1].blocks.map { it.text() })
    }

    @Test
    fun `works without title, with Windows line endings and raw html`() {
        assertNull(RecipeParser.parse("Nur Text").title)
        val recipe = RecipeParser.parse("<!--tags: #a-->\r\n# Titel\r\n\r\nText <b>fett</b>\r\n\r\n<script>alert(1)</script>\r\n")
        assertEquals(listOf("a"), recipe.tags)
        assertEquals(listOf("Text <b>fett</b>", "<script>alert(1)</script>"), recipe.intro.map { it.text() })
    }

    @Test
    fun `metadata counts only at the top`() {
        val recipe = RecipeParser.parse("# Pizza\n<!-- image: pizza.png -->\n")
        assertTrue(recipe.images.isEmpty())
    }

    @Test
    fun `only web links are kept`() {
        val spans = (RecipeParser.parse("[a](https://example.com) [b](javascript:alert)").intro.single() as Block.Paragraph).lines.single().spans
        assertEquals(listOf("https://example.com", null), spans.map { it.link })
    }
}
