package com.tfassbender.recipes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The amounts are written like this in the real recipes. */
class AmountsTest {
    private fun check(factor: Double, vararg cases: Pair<String, String>) =
        cases.forEach { (amount, expected) -> assertEquals("$amount × $factor", expected, Amounts.scale(amount, factor)) }

    @Test
    fun `doubles`() = check(
        2.0, "250g" to "500g", "500 g" to "1000 g", "1" to "2", "1/2" to "1", "1/4TL" to "½TL", "3/4 TL" to "1½ TL", "1 1/2" to "3",
        "1-2" to "2-4", "2-3" to "4-6", "1,7-2 L" to "3,4-4 L", "1.5L" to "3L", "ca 750g" to "ca 1500g", "1 Dose (400g)" to "2 Dose (400g)",
        "1 Dose (ca 150-200g)" to "2 Dose (ca 150-200g)", "1 (125g)" to "2 (125g)", "1/2 Glas" to "1 Glas", "1P" to "2P", "½ TL" to "1 TL",
        "1½" to "3", "1.000 g" to "2000 g", "-" to "-", "" to "", "etwas" to "etwas", "1/4 Teelöffel" to "½ Teelöffel",
    )

    @Test
    fun `halves and other factors`() {
        check(0.5, "250g" to "125g", "125g" to "63g", "1" to "½", "3" to "1½", "1/2 TL" to "¼ TL", "1g" to "0,5g", "15ml" to "7,5ml", "1/4 TL" to "0,13 TL")
        check(1.5, "1" to "1½", "125ml" to "188ml", "1 TL" to "1½ TL", "1-2" to "1½-3")
        check(4.0 / 3, "1" to "1⅓", "2" to "2⅔", "3" to "4")
    }

    @Test
    fun `factor 1 keeps the original text`() = check(1.0, "1/2TL" to "1/2TL", "1.5L" to "1.5L")

    @Test
    fun `knows what can be scaled`() {
        assertTrue(Amounts.isScalable("ca 50g"))
        assertFalse(Amounts.isScalable("-"))
        assertFalse(Amounts.isScalable(""))
        assertEquals("1½×", Amounts.formatFactor(1.5))
    }

    @Test
    fun `finds the servings`() {
        fun portions(n: Int) = Servings(n, ServingUnit.PORTIONS)
        mapOf(
            "~4 Portionen" to portions(4), "2 (kleine) Portionen" to portions(2), "für eine Portion" to portions(1),
            "für ca. 4 Personen" to Servings(4, ServingUnit.PERSONS), "Ca 20 Stück" to Servings(20, ServingUnit.PIECES),
            "3 Portionen (ca 495 kcal pro Portion)" to portions(3), "5 Stück (ca 500g)" to Servings(5, ServingUnit.PIECES),
            "für eine 22cm Form (ca 2 Portionen)" to portions(2), "1 Portion (passt in eine Airfryer-Schublade)" to portions(1),
        ).forEach { (text, expected) -> assertEquals(text, expected, ServingsParser.parse(text)) }
        listOf("2-3 Portionen (ca 500 kcal pro Portion)", "2 - 3 Portionen", "ca 30cm lang", "für eine 30 cm Pizza", "für ca 4 kleine Pfannekuchen")
            .forEach { assertNull(it, ServingsParser.parse(it)) }
    }

    @Test
    fun `an alternative recipe has its own servings`() {
        val recipe = RecipeParser.parse("# K\n2 Portionen\n## Zutaten\na\n## Zubereitung\nb\n## Alternatives Rezept\nfür eine 15 cm Form\n## Zutaten\nc\n")
        assertEquals(2, ServingsParser.forSection(recipe, 0)?.base)
        assertNull(ServingsParser.forSection(recipe, 3))
    }
}
