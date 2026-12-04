package dev.kevin.kevdomino.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.min
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.bowlby_one
import dev.kevin.kevdomino.resources.gochi_hand
import dev.kevin.kevdomino.ui.components.LocalAnimated
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.tiles.drawPips
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.Font

/**
 * Le titre de l'accueil : le premier mot épelé en tuiles (lettre en haut, points en bas, chacune un peu
 * de biais), le reste du titre à la craie jaune, incliné, dessous. Si le mot ne s'épelle pas en tuiles
 * (écriture liée ou à signes combinants, voir [TitleSpelling]), tout le titre s'écrit à la craie.
 * À l'ouverture, les tuiles claquent sur la table l'une après l'autre ; sans animation, elles y sont déjà.
 */
@Composable
fun TileTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    val parts = remember(title) { TitleSpelling.split(title) }
    val spoken = remember(title) { title.replace('\n', ' ') }
    // Le titre garde ses polices quand il est en lettres latines, quelle que soit la langue de l'interface.
    val chalkHand = if (TitleSpelling.isLatin(parts.rest)) FontFamily(Font(Res.font.gochi_hand)) else null
    Column(
        modifier.clearAndSetSemantics {
            heading()
            contentDescription = spoken
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (TitleSpelling.canSpell(parts.word)) {
            TileWord(parts.word)
        } else {
            Text(
                parts.word,
                style = QuartierTheme.type.chalkTitle.copy(color = QuartierColors.Chalk, fontSize = QuartierTheme.type.display.fontSize),
                textAlign = TextAlign.Center,
            )
        }
        if (parts.rest.isNotEmpty()) {
            Text(
                parts.rest,
                style = QuartierTheme.type.chalkTitle.copy(fontSize = QuartierTheme.type.display.fontSize, fontFamily = chalkHand),
                textAlign = TextAlign.Center,
                modifier = Modifier.rotate(SUB_TILT),
            )
        }
    }
}

/** Le mot en tuiles, une par lettre, aussi grandes que la largeur le permet. */
@Composable
private fun TileWord(word: String) {
    val letters = remember(word) { TitleSpelling.letters(word) }
    val latin = remember(word) { TitleSpelling.isLatin(word) }
    val animated = LocalAnimated.current
    val drops = remember(word) { List(letters.size) { Animatable(if (animated) 0f else 1f) } }
    LaunchedEffect(word, animated) {
        if (!animated) return@LaunchedEffect
        drops.forEachIndexed { i, drop ->
            launch {
                delay(SLAM_START_MS + i * SLAM_STAGGER_MS)
                drop.animateTo(1f, spring(dampingRatio = SLAM_DAMPING, stiffness = SLAM_STIFFNESS))
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val gap = Dimens.titleTileGap
        val width = min(Dimens.titleTile, (maxWidth - gap * (letters.size - 1)) / letters.size)
        // Les écritures qui s'épellent en tuiles se lisent toutes de gauche à droite, même dans une interface en arabe.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                letters.forEachIndexed { i, letter ->
                    LetterTile(letter, i, width, latin) { drops[i].value }
                }
            }
        }
    }
}

/** Une tuile debout : la lettre en haut, le trait du milieu, des points en bas. [drop] va de 0 (en l'air) à 1 (posée). */
@Composable
private fun LetterTile(
    letter: Char,
    index: Int,
    width: Dp,
    latin: Boolean,
    drop: () -> Float,
) {
    val height = width * TILE_RATIO
    val fontSize = with(LocalDensity.current) { (width * LETTER_SHARE).toSp() }
    val base = QuartierTheme.type.tileLetter
    val style =
        if (latin) {
            base.copy(
                fontFamily = FontFamily(Font(Res.font.bowlby_one)),
                fontWeight = FontWeight.Normal,
                fontSize = fontSize,
                lineHeight = fontSize,
            )
        } else {
            base.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Black, fontSize = fontSize, lineHeight = fontSize)
        }
    Box(
        Modifier
            .size(width, height)
            .graphicsLayer {
                val p = drop()
                val fall = 1f - p
                rotationZ = TitleSpelling.tiltAt(index)
                translationY = TitleSpelling.liftAt(index) * size.height - fall * size.height * FALL_HEIGHT
                scaleX = 1f + fall * FALL_SCALE
                scaleY = 1f + fall * FALL_SCALE
                alpha = (p * FADE_IN).coerceIn(0f, 1f)
            }.drawBehind { drawLetterTile(TitleSpelling.pipsAt(index)) },
    ) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(HALF), contentAlignment = Alignment.Center) {
            Text(letter.toString(), style = style, textAlign = TextAlign.Center)
        }
    }
}

/** La tuile debout : ombre, tranche, face ivoire, trait du milieu, points de la moitié basse. */
private fun DrawScope.drawLetterTile(pips: Int) {
    val corner = CornerRadius(size.width * CORNER)
    val lip = size.width * LIP
    val face = Size(size.width, size.height - lip)
    drawRoundRect(SHADOW, Offset(0f, lip * 2), size, corner)
    drawRoundRect(QuartierColors.IvoryLip, Offset(0f, lip), face, corner)
    drawRoundRect(
        Brush.verticalGradient(listOf(QuartierColors.Ivory, QuartierColors.IvoryDeep), endY = face.height),
        Offset.Zero,
        face,
        corner,
    )
    val inset = size.width * DIVIDER_INSET
    val middle = face.height / 2
    drawLine(DIVIDER, Offset(inset, middle), Offset(size.width - inset, middle), size.width * DIVIDER_WIDTH)
    drawPips(pips, Offset(size.width / 2, middle + face.height / 4), size.width * PIP_UNIT, QuartierColors.TileInk)
}

private val SHADOW = Color(0x59000000)
private val DIVIDER = Color(0xFF2A2A2A)
private const val TILE_RATIO = 1.94f
private const val LETTER_SHARE = 0.62f
private const val HALF = 0.5f
private const val CORNER = 0.19f
private const val LIP = 0.08f
private const val DIVIDER_INSET = 0.13f
private const val DIVIDER_WIDTH = 0.06f
private const val PIP_UNIT = 0.92f
private const val SUB_TILT = -3f
private const val FALL_HEIGHT = 0.5f
private const val FALL_SCALE = 0.7f
private const val FADE_IN = 3f
private const val SLAM_START_MS = 150L
private const val SLAM_STAGGER_MS = 90L
private const val SLAM_DAMPING = 0.45f
private const val SLAM_STIFFNESS = 700f
