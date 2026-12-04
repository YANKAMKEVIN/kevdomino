package dev.kevin.kevdomino.ui.home

/**
 * Le titre de l'accueil s'écrit avec des tuiles : une lettre par domino. Ce n'est possible que pour une
 * écriture faite de lettres isolées (latin, grec, cyrillique, idéogrammes et syllabaires CJK). Les écritures
 * à lettres liées (arabe, ourdou) ou à signes combinants (devanagari, bengali, accents décomposés) se
 * briseraient en tuiles : le titre s'écrit alors à la craie. Fonctions pures, testées.
 */
object TitleSpelling {
    /** Au-delà, les tuiles deviendraient trop petites sur un écran de 320 dp. */
    const val MAX_TILES = 9

    /** Le mot qui va sur les tuiles et le reste du titre (écrit à la craie dessous). */
    data class Parts(
        val word: String,
        val rest: String,
    )

    /** Coupe le titre au premier saut de ligne, sinon au premier espace. */
    fun split(title: String): Parts {
        val clean = title.trim()
        val cut = clean.indexOf('\n').takeIf { it >= 0 } ?: clean.indexOf(' ')
        if (cut < 0) return Parts(clean, "")
        return Parts(clean.substring(0, cut).trim(), clean.substring(cut + 1).replace('\n', ' ').trim())
    }

    /** Vrai si [word] peut s'écrire avec une tuile par lettre. */
    fun canSpell(word: String): Boolean = word.length in 1..MAX_TILES && word.all { it.isTileLetter() }

    /** Les lettres des tuiles, en capitales (une par tuile, même quand la capitale s'écrirait en deux lettres). */
    fun letters(word: String): List<Char> = word.map { it.uppercaseChar() }

    /** Vrai si [text] n'a que des lettres latines (la police des tuiles ne couvre qu'elles). */
    fun isLatin(text: String): Boolean = text.all { !it.isLetter() || LATIN.any { r -> it.code in r } }

    /** Les points de la moitié basse de la tuile n° [index], comme sur la maquette : 6, 3, 5, 1, 4, 2… */
    fun pipsAt(index: Int): Int = PIPS[index % PIPS.size]

    /** L'inclinaison (en degrés) et le décalage vertical (en part de la hauteur) de la tuile n° [index]. */
    fun tiltAt(index: Int): Float = TILTS[index % TILTS.size]

    fun liftAt(index: Int): Float = LIFTS[index % LIFTS.size]

    private fun Char.isTileLetter(): Boolean =
        !isSurrogate() &&
            category !in COMBINING &&
            isLetterOrDigit() &&
            (LATIN.any { code in it } || code in GREEK || code in CYRILLIC || CJK.any { code in it } || isDigit())

    private val COMBINING = setOf(CharCategory.NON_SPACING_MARK, CharCategory.COMBINING_SPACING_MARK, CharCategory.ENCLOSING_MARK)

    /** Latin de base, Latin-1, Latin étendu A et B, Latin étendu additionnel (vietnamien). */
    private val LATIN = listOf(0x0041..0x007A, 0x00C0..0x024F, 0x1E00..0x1EFF)
    private val GREEK = 0x0370..0x03FF
    private val CYRILLIC = 0x0400..0x04FF

    /** Hiragana et katakana, idéogrammes (et leur extension A), syllabes hangul. */
    private val CJK = listOf(0x3040..0x30FF, 0x3400..0x4DBF, 0x4E00..0x9FFF, 0xAC00..0xD7AF)

    private val PIPS = intArrayOf(6, 3, 5, 1, 4, 2, 6)
    private val TILTS = floatArrayOf(-4f, 2f, -1f, 3f, -2f, 4f, -3f)
    private val LIFTS = floatArrayOf(0.03f, -0.05f, 0.02f, -0.03f, 0.05f, -0.02f, 0.03f)
}
