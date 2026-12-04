package dev.kevin.kevdomino.ui

import androidx.compose.ui.graphics.Color
import dev.kevin.kevdomino.ui.theme.CLOTHS
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.teamColor
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * La palette est vérifiée, pas supposée : contraste des textes (WCAG) sur l'ivoire, l'ardoise, la table
 * peinte et le dos rouge des tuiles, points lisibles sur l'ivoire, nappes assez claires pour l'encre, et
 * équipes qui restent distinctes entre elles, de la couleur d'action et de la table verte pour les trois
 * daltonismes (simulation de Machado, 2009).
 */
class PaletteTest {
    private fun linear(c: Float): Double = if (c <= 0.04045f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun rgb(c: Color) = doubleArrayOf(linear(c.red), linear(c.green), linear(c.blue))

    private fun luminance(c: Color): Double = rgb(c).let { 0.2126 * it[0] + 0.7152 * it[1] + 0.0722 * it[2] }

    private fun contrast(
        a: Color,
        b: Color,
    ): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun simulate(
        c: Color,
        m: Array<DoubleArray>,
    ): DoubleArray {
        val v = rgb(c)
        return DoubleArray(3) { r -> (m[r][0] * v[0] + m[r][1] * v[1] + m[r][2] * v[2]).coerceIn(0.0, 1.0) }
    }

    private fun lab(v: DoubleArray): DoubleArray {
        fun f(t: Double) = if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116
        val fx = f((0.4124 * v[0] + 0.3576 * v[1] + 0.1805 * v[2]) / 0.95047)
        val fy = f(0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2])
        val fz = f((0.0193 * v[0] + 0.1192 * v[1] + 0.9505 * v[2]) / 1.08883)
        return doubleArrayOf(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    private fun distance(
        a: DoubleArray,
        b: DoubleArray,
    ): Double = sqrt((0..2).sumOf { (a[it] - b[it]).pow(2) })

    @Test
    fun `les textes ont un contraste suffisant sur leurs fonds`() {
        val pairs =
            listOf(
                "encre sur papier" to (QuartierColors.Ink to QuartierColors.Paper),
                "encre sur sable fonce" to (QuartierColors.Ink to QuartierColors.SandDeep),
                "encre sur jaune" to (QuartierColors.Ink to QuartierColors.Sun),
                "encre douce sur papier" to (QuartierColors.InkSoft to QuartierColors.Paper),
                "encre douce sur sable fonce" to (QuartierColors.InkSoft to QuartierColors.SandDeep),
                "blanc sur le bouton d'action" to (QuartierColors.White to QuartierColors.Action),
                "blanc sur son contour de bouton" to (QuartierColors.White to QuartierColors.ActionDeep),
                "blanc sur le voile" to (QuartierColors.White to QuartierColors.Scrim.copy(alpha = 1f)),
                "craie sur le voile" to (QuartierColors.Chalk to QuartierColors.Scrim.copy(alpha = 1f)),
                "blanc sur la pastille d'alerte" to (QuartierColors.White to QuartierColors.Danger),
                "blanc sur la bulle de bouderie" to (QuartierColors.White to QuartierColors.InkSoft),
                "blanc sur le score de notre equipe" to (QuartierColors.White to QuartierColors.Us),
                "blanc sur le score de l'autre equipe" to (QuartierColors.White to QuartierColors.Them),
                "points sur l'ivoire" to (QuartierColors.Pip to QuartierColors.TileFace),
                // La table du maquis.
                "craie sur l'ardoise" to (QuartierColors.Chalk to QuartierColors.Slate),
                "craie jaune sur l'ardoise" to (QuartierColors.ChalkYellow to QuartierColors.Slate),
                "craie sur la table" to (QuartierColors.Chalk to QuartierColors.Table),
                "craie sur la table sous la lampe" to (QuartierColors.Chalk to QuartierColors.TableLight),
                "craie sur la table dans les coins" to (QuartierColors.Chalk to QuartierColors.TableDeep),
                "craie jaune sur la table" to (QuartierColors.ChalkYellow to QuartierColors.Table),
                "encre des tuiles sur l'ivoire" to (QuartierColors.TileInk to QuartierColors.Ivory),
                "encre des tuiles sur l'ivoire ombre" to (QuartierColors.TileInk to QuartierColors.IvoryDeep),
                "encre sur l'ivoire" to (QuartierColors.Ink to QuartierColors.Ivory),
                "encre sur l'ivoire ombre" to (QuartierColors.Ink to QuartierColors.IvoryDeep),
                "encre douce sur l'ivoire" to (QuartierColors.InkSoft to QuartierColors.Ivory),
                "encre douce sur l'ivoire ombre" to (QuartierColors.InkSoft to QuartierColors.IvoryDeep),
                "crayon sur l'ivoire" to (QuartierColors.Pencil to QuartierColors.Ivory),
                "crayon sur l'ivoire ombre" to (QuartierColors.Pencil to QuartierColors.IvoryDeep),
                "ivoire sur le dos rouge" to (QuartierColors.Ivory to QuartierColors.BackRed),
                "ivoire sur la rayure sombre du dos" to (QuartierColors.Ivory to QuartierColors.BackRedDeep),
                "creme sur le dos rouge" to (QuartierColors.BackText to QuartierColors.BackRed),
                "creme sur la rayure sombre du dos" to (QuartierColors.BackText to QuartierColors.BackRedDeep),
                "encre des tuiles sur l'outil jaune" to (QuartierColors.TileInk to QuartierColors.ChalkYellow),
            ) + CLOTHS.mapIndexed { i, cloth -> "encre sur la nappe $i" to (QuartierColors.Ink to cloth.base) } +
                CLOTHS.mapIndexed { i, cloth -> "encre sur le motif de la nappe $i" to (QuartierColors.Ink to cloth.motif) }
        pairs.forEach { (name, colors) ->
            val ratio = contrast(colors.first, colors.second)
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `les grands titres a la craie jaune se lisent jusque sous la lampe`() {
        // « du quartier » et les titres des écrans : grand texte (WCAG : 3 pour 1 au moins).
        val ratio = contrast(QuartierColors.ChalkYellow, QuartierColors.TableLight)
        assertTrue(ratio >= LARGE_TEXT_CONTRAST, "craie jaune sous la lampe : $ratio")
    }

    @Test
    fun `les signes sur l'ardoise et la table se voient`() {
        val symbols =
            listOf(
                "cadre jaune d'un conseil sur la table" to (QuartierColors.ChalkYellow to QuartierColors.Table),
                "icone d'alerte sur l'ardoise" to (QuartierColors.ChalkRed to QuartierColors.Slate),
                "icone de conseil sur l'ardoise" to (QuartierColors.ChalkYellow to QuartierColors.Slate),
                "tuile ivoire sur la table" to (QuartierColors.Ivory to QuartierColors.Table),
            )
        symbols.forEach { (name, colors) ->
            val ratio = contrast(colors.first, colors.second)
            assertTrue(ratio >= SYMBOL_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `un domino se detache de chaque nappe`() {
        CLOTHS.forEachIndexed { i, cloth ->
            val edge = contrast(QuartierColors.TileBack, cloth.base)
            assertTrue(edge >= SYMBOL_CONTRAST, "dos sur la nappe $i : $edge")
        }
        assertEquals(7, CLOTHS.size)
    }

    @Test
    fun `les equipes restent distinctes pour les trois daltonismes`() {
        val views = mapOf("vision courante" to NORMAL, "protanopie" to PROTAN, "deuteranopie" to DEUTAN, "tritanopie" to TRITAN)
        views.forEach { (view, matrix) ->
            val us = lab(simulate(teamColor(0), matrix))
            val them = lab(simulate(teamColor(1), matrix))
            val action = lab(simulate(QuartierColors.Action, matrix))
            val table = lab(simulate(QuartierColors.Table, matrix))
            assertTrue(distance(us, table) >= MIN_DISTANCE, "$view : notre equipe se fond dans la table")
            assertTrue(distance(them, table) >= MIN_DISTANCE, "$view : l'autre equipe se fond dans la table")
            assertTrue(distance(us, them) >= MIN_DISTANCE, "$view : les deux equipes se confondent")
            assertTrue(distance(us, action) >= MIN_DISTANCE, "$view : notre equipe trop proche de l'action")
            assertTrue(distance(them, action) >= MIN_DISTANCE, "$view : l'autre equipe trop proche de l'action")
        }
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5
        const val SYMBOL_CONTRAST = 3.0
        const val LARGE_TEXT_CONTRAST = 3.0

        /** Écart de couleur (ΔE 1976) en dessous duquel deux teintes se confondent d'un coup d'œil. */
        const val MIN_DISTANCE = 12.0
        val NORMAL = arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))
        val PROTAN =
            arrayOf(
                doubleArrayOf(0.152286, 1.052583, -0.204868),
                doubleArrayOf(0.114503, 0.786281, 0.099216),
                doubleArrayOf(-0.003882, -0.048116, 1.051998),
            )
        val DEUTAN =
            arrayOf(
                doubleArrayOf(0.367322, 0.860646, -0.227968),
                doubleArrayOf(0.280085, 0.672501, 0.047413),
                doubleArrayOf(-0.011820, 0.042940, 0.968881),
            )
        val TRITAN =
            arrayOf(
                doubleArrayOf(1.255528, -0.076749, -0.178779),
                doubleArrayOf(-0.078411, 0.930809, 0.147602),
                doubleArrayOf(0.004733, 0.691367, 0.303900),
            )
    }
}
