package dev.kevin.kevdomino.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevdomino.ui.components.Mascot
import dev.kevin.kevdomino.ui.components.Mood
import dev.kevin.kevdomino.ui.tiles.drawTile

/**
 * Pinta, posée sur la table du maquis entre deux tuiles qui traînent (un double-cinq et un six-deux) :
 * la mascotte reste, à l'échelle de la table. Décor muet pour les lecteurs d'écran.
 */
@Composable
fun PintaAtTable(modifier: Modifier = Modifier) {
    Box(modifier.aspectRatio(RATIO).clearAndSetSemantics {}, contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val unit = size.height * TILE
            val left = Offset(size.width * LEFT_X, size.height * TILES_Y)
            rotate(LEFT_TILT, left) { drawTile(left, horizontal = true, first = 5, second = 5, unit = unit) }
            val right = Offset(size.width * RIGHT_X, size.height * TILES_Y)
            rotate(RIGHT_TILT, right) { drawTile(right, horizontal = true, first = 6, second = 2, unit = unit) }
        }
        Mascot(Mood.HAPPY, Modifier.fillMaxHeight().aspectRatio(1f))
    }
}

private const val RATIO = 2.4f
private const val TILE = 0.2f
private const val TILES_Y = 0.86f
private const val LEFT_X = 0.17f
private const val RIGHT_X = 0.83f
private const val LEFT_TILT = -14f
private const val RIGHT_TILT = 9f
