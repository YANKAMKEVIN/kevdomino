package dev.kevin.kevdomino.ui.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.kevin.kevdomino.ui.text.LineBreaks

/**
 * Taille de texte automatique qui ne coupe jamais un mot : de [max] à [min], la première taille où le
 * libellé tient sans déborder et où chaque retour à la ligne tombe entre deux mots (« Свободная / игра »,
 * pas « Свободн / ая игра »). Les libellés des tuiles restent ainsi lisibles dans les douze langues.
 */
data class WholeWordAutoSize(
    val min: TextUnit,
    val max: TextUnit,
) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(
        constraints: Constraints,
        text: AnnotatedString,
    ): TextUnit {
        var size = max.value
        while (size > min.value) {
            val layout = performLayout(constraints, text, size.sp)
            val clean = (0 until layout.lineCount - 1).all { LineBreaks.isClean(text.text, layout.getLineEnd(it)) }
            if (!layout.hasVisualOverflow && clean) return size.sp
            size -= STEP
        }
        return min
    }
}

private const val STEP = 0.5f
