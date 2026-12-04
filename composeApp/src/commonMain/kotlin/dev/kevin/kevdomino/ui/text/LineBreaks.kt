package dev.kevin.kevdomino.ui.text

/** Où un libellé peut passer à la ligne sans couper un mot. Fonction pure, testée. */
object LineBreaks {
    /**
     * Vrai si couper [text] juste avant l'indice [end] tombe entre deux mots : un blanc ou un trait d'union
     * de part ou d'autre, ou une écriture sans espaces entre les mots (idéogrammes, kana, hangul), où toute
     * coupure entre deux signes est permise.
     */
    fun isClean(
        text: String,
        end: Int,
    ): Boolean {
        if (end <= 0 || end >= text.length) return true
        val before = text[end - 1]
        val after = text[end]
        return before.isWhitespace() || after.isWhitespace() || before == '-' || before.isCjk() || after.isCjk()
    }

    private fun Char.isCjk(): Boolean = code in CJK_FROM..CJK_TO || code in HANGUL

    private const val CJK_FROM = 0x2E80
    private const val CJK_TO = 0x9FFF
    private val HANGUL = 0xAC00..0xD7AF
}
