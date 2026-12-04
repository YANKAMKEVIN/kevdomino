package dev.kevin.kevdomino.ui.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Le titre en tuiles : quelles écritures s'épellent lettre par lettre, et comment le titre se coupe. */
class TitleSpellingTest {
    @Test
    fun `les ecritures a lettres isolees s'epellent en tuiles`() {
        listOf("Dominos", "Dominó", "Dominós", "Dominoes", "Dominó", "Домино", "Ντόμινο", "多米诺", "ドミノ", "도미노", "Đôminô")
            .forEach { assertTrue(TitleSpelling.canSpell(it), it) }
    }

    @Test
    fun `l'arabe - l'ourdou - le hindi et le bengali s'ecrivent a la craie`() {
        listOf("دومينو", "ڈومینو", "डोमिनो", "ডোমিনো").forEach { assertFalse(TitleSpelling.canSpell(it), it) }
    }

    @Test
    fun `un accent decompose - une ponctuation - un emoji ou un mot trop long ne vont pas sur les tuiles`() {
        listOf("", "École", "Do-mino", "Dom ino", "Domino!", "🀱", "Dominosdomino")
            .forEach { assertFalse(TitleSpelling.canSpell(it), "« $it »") }
        assertTrue(TitleSpelling.canSpell("A".repeat(TitleSpelling.MAX_TILES)))
        assertFalse(TitleSpelling.canSpell("A".repeat(TitleSpelling.MAX_TILES + 1)))
    }

    @Test
    fun `le titre se coupe au saut de ligne - sinon au premier espace`() {
        assertEquals(TitleSpelling.Parts("Dominos", "du quartier"), TitleSpelling.split("Dominos\ndu quartier"))
        assertEquals(TitleSpelling.Parts("Dominos", "du quartier"), TitleSpelling.split("Dominos du quartier"))
        assertEquals(TitleSpelling.Parts("Dominos", "du quartier"), TitleSpelling.split("  Dominos\ndu\nquartier "))
        assertEquals(TitleSpelling.Parts("Dominos", ""), TitleSpelling.split("Dominos"))
    }

    @Test
    fun `les tuiles portent une capitale chacune`() {
        assertEquals("DOMINOS".toList(), TitleSpelling.letters("Dominos"))
        assertEquals("ДОМИНО".toList(), TitleSpelling.letters("домино"))
        // ß se capitalise en deux lettres : une tuile reste une seule lettre.
        assertEquals(1, TitleSpelling.letters("ß").size)
    }

    @Test
    fun `seul le latin prend la police des tuiles`() {
        assertTrue(TitleSpelling.isLatin("Dominos du quartier"))
        assertTrue(TitleSpelling.isLatin("Đôminô 3"))
        assertFalse(TitleSpelling.isLatin("Домино"))
        assertFalse(TitleSpelling.isLatin("多米诺"))
    }

    @Test
    fun `les points et inclinaisons suivent la maquette et bouclent`() {
        assertEquals(listOf(6, 3, 5, 1, 4, 2, 6), (0 until 7).map(TitleSpelling::pipsAt))
        assertEquals(TitleSpelling.pipsAt(0), TitleSpelling.pipsAt(7))
        (0 until 20).forEach {
            assertTrue(TitleSpelling.pipsAt(it) in 0..6)
            assertTrue(kotlin.math.abs(TitleSpelling.tiltAt(it)) <= 5f)
            assertTrue(kotlin.math.abs(TitleSpelling.liftAt(it)) < 0.1f)
        }
    }
}
