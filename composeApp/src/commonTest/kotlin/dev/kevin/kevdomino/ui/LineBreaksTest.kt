package dev.kevin.kevdomino.ui

import dev.kevin.kevdomino.ui.text.LineBreaks
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Les libellés des tuiles passent à la ligne entre deux mots, jamais au milieu d'un mot. */
class LineBreaksTest {
    @Test
    fun `une coupure entre deux mots est propre`() {
        val text = "Свободная игра"
        assertTrue(LineBreaks.isClean(text, text.indexOf(' ')))
        assertTrue(LineBreaks.isClean(text, text.indexOf(' ') + 1))
        assertTrue(LineBreaks.isClean("Partie libre", 7))
        assertTrue(LineBreaks.isClean("demi-tour", 5))
    }

    @Test
    fun `une coupure au milieu d'un mot ne l'est pas`() {
        assertFalse(LineBreaks.isClean("Свободная игра", 7))
        assertFalse(LineBreaks.isClean("Recommencer", 4))
        assertFalse(LineBreaks.isClean("لعبة حرة", 2))
    }

    @Test
    fun `les ideogrammes se coupent entre deux signes - les bords sont toujours propres`() {
        assertTrue(LineBreaks.isClean("自由对局", 2))
        assertTrue(LineBreaks.isClean("도미노 게임", 1))
        assertTrue(LineBreaks.isClean("Poser", 0))
        assertTrue(LineBreaks.isClean("Poser", 5))
    }
}
