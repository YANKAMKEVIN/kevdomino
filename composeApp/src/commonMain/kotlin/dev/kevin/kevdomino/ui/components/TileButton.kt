package dev.kevin.kevdomino.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import dev.kevin.kevdomino.ui.tiles.drawPips

/**
 * Le bouton du jeu : un domino couché en os ivoire. Moitié de tête (à gauche, à droite en arabe) : des
 * points ; le trait du milieu et son rivet de laiton ; l'autre moitié : le libellé en lettres de tuile, et
 * dessous une petite mention au crayon ([note]). [highlighted] : le geste à faire, cerclé de craie jaune
 * et posé de biais. Il s'enfonce sous le doigt, joue le son d'interface et un effleurement.
 */
@Composable
fun DominoButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pips: Int = 1,
    note: String? = null,
    height: Dp = Dimens.tileButton,
    highlighted: Boolean = false,
    enabled: Boolean = true,
    labelStyle: TextStyle = QuartierTheme.type.button,
    labelLines: Int = 1,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    TilePress(onClick, enabled, modifier.tilt(if (highlighted) HIGHLIGHT_TILT else 0f)) { pressed ->
        Row(
            Modifier
                .drawBehind {
                    if (highlighted) drawHighlight()
                    drawDominoFace(pips, rtl, pressed)
                }.defaultMinSize(minHeight = height)
                .padding(start = height, end = Spacing.s, bottom = Dimens.tileLip),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TileLabel(
                label,
                note,
                labelStyle,
                QuartierTheme.type.pencil,
                Alignment.Start,
                Modifier.weight(1f, fill = false).padding(start = Spacing.m),
                labelLines,
            )
        }
    }
}

/**
 * Une tuile retournée : le dos rayé rouge, sans points ni rivet. Elle dit ce qu'elle cache ([label]) et
 * quand elle se retournera ([note]). Sert au défi du jour encore fermé, ou déjà joué aujourd'hui.
 */
@Composable
fun TileBackButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
    height: Dp = Dimens.tileButtonMode,
    enabled: Boolean = true,
) {
    TilePress(onClick, enabled, modifier.tilt(BACK_TILT), dimWhenDisabled = false) { pressed ->
        Row(
            Modifier
                .drawBehind { drawTileBackFace(pressed) }
                .defaultMinSize(minHeight = height)
                .padding(horizontal = Spacing.m)
                .padding(bottom = Dimens.tileLip),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            TileLabel(
                label,
                note,
                QuartierTheme.type.button.copy(color = QuartierColors.Ivory, fontSize = BACK_LABEL),
                QuartierTheme.type.pencil.copy(color = QuartierColors.BackText),
                Alignment.CenterHorizontally,
                Modifier.weight(1f, fill = false),
            )
        }
    }
}

/** L'enfoncement commun des tuiles : échelle, son, effleurement ; une tuile inactive pâlit (sauf un dos). */
@Composable
private fun TilePress(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
    dimWhenDisabled: Boolean = true,
    content: @Composable (pressed: Boolean) -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f)
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.alpha(if (enabled || !dimWhenDisabled) 1f else DISABLED_ALPHA)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                feedback()
                onClick()
            },
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true,
    ) { content(pressed) }
}

/**
 * Pose la tuile de biais au dessin seulement : sa place dans la mise en page, ses limites pour les
 * lecteurs d'écran et le doigt restent droites, et un bouton pleine largeur ne déborde pas de l'écran.
 */
private fun Modifier.tilt(degrees: Float): Modifier =
    if (degrees == 0f) {
        this
    } else {
        drawWithContent { rotate(degrees) { this@drawWithContent.drawContent() } }
    }

/** Libellé (lettres de tuile, réduit si la langue l'allonge) et mention au crayon dessous. */
@Composable
private fun TileLabel(
    label: String,
    note: String?,
    style: TextStyle,
    noteStyle: TextStyle,
    align: Alignment.Horizontal,
    modifier: Modifier = Modifier,
    labelLines: Int = 1,
) {
    val textAlign = if (align == Alignment.CenterHorizontally) TextAlign.Center else TextAlign.Start
    Column(modifier, horizontalAlignment = align) {
        BasicText(
            label,
            style = style.copy(textAlign = textAlign),
            maxLines = labelLines,
            overflow = TextOverflow.Clip,
            autoSize = WholeWordAutoSize(MIN_LABEL, style.fontSize),
        )
        if (note != null) {
            BasicText(note, style = noteStyle.copy(textAlign = textAlign), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Le domino couché : ombre, tranche, face ivoire, trait du milieu, rivet, points de la moitié de tête. */
fun DrawScope.drawDominoFace(
    pips: Int,
    rtl: Boolean,
    pressed: Boolean = false,
) {
    val corner = CornerRadius(Dimens.tileCorner.toPx())
    val lip = Dimens.tileLip.toPx()
    val face = Size(size.width, size.height - lip)
    val sink = if (pressed) lip / 2 else 0f
    drawRoundRect(TILE_SHADOW, Offset(0f, Dimens.tileDrop.toPx() / 2), Size(size.width, size.height), corner)
    drawRoundRect(QuartierColors.IvoryLip, Offset(0f, lip), face, corner)
    drawRoundRect(
        Brush.verticalGradient(listOf(QuartierColors.Ivory, QuartierColors.IvoryDeep), startY = sink, endY = face.height + sink),
        Offset(0f, sink),
        face,
        corner,
    )
    val half = size.height
    val divider = if (rtl) size.width - half else half
    val inset = Dimens.tileDividerInset.toPx()
    drawLine(DIVIDER, Offset(divider, sink + inset), Offset(divider, sink + face.height - inset), Dimens.tileDivider.toPx())
    val rivet = (if (size.height < Dimens.tileButton.toPx() * SMALL_RIVET_BELOW) Dimens.rivetSmall else Dimens.rivet).toPx() / 2
    val middle = Offset(divider, sink + face.height / 2)
    drawCircle(Brush.radialGradient(listOf(QuartierColors.Brass, QuartierColors.BrassDeep), middle, rivet * 1.4f), rivet, middle)
    val pipsCenter = Offset(if (rtl) size.width - half / 2 else half / 2, sink + face.height / 2)
    drawPips(pips, pipsCenter, face.height * PIP_UNIT, QuartierColors.TileInk)
}

/** Le dos rayé rouge d'une tuile retournée. */
private fun DrawScope.drawTileBackFace(pressed: Boolean) {
    val corner = CornerRadius(Dimens.tileCorner.toPx())
    val lip = Dimens.tileLip.toPx()
    val face = Size(size.width, size.height - lip)
    val sink = if (pressed) lip / 2 else 0f
    val stripe = Dimens.stripe.toPx()
    drawRoundRect(TILE_SHADOW, Offset(0f, Dimens.tileDrop.toPx() / 2), Size(size.width, size.height), corner)
    drawRoundRect(QuartierColors.BackRedLip, Offset(0f, lip), face, corner)
    drawRoundRect(
        Brush.linearGradient(
            0f to QuartierColors.BackRed,
            HALF to QuartierColors.BackRed,
            HALF to QuartierColors.BackRedDeep,
            1f to QuartierColors.BackRedDeep,
            start = Offset.Zero,
            end = Offset(stripe * 2 * STRIPE_SLANT, stripe * 2 * STRIPE_SLANT),
            tileMode = TileMode.Repeated,
        ),
        Offset(0f, sink),
        face,
        corner,
    )
}

/** Le cercle de craie jaune autour du geste à faire. */
private fun DrawScope.drawHighlight() {
    val out = Dimens.highlight.toPx() * 2
    val width = Dimens.highlight.toPx()
    drawRoundRect(
        QuartierColors.ChalkYellow,
        Offset(-out, -out),
        Size(size.width + 2 * out, size.height + 2 * out - Dimens.tileLip.toPx() / 2),
        CornerRadius(Dimens.tileCorner.toPx() + out),
        style = Stroke(width),
    )
}

private val TILE_SHADOW = Color(0x47000000)
private val DIVIDER = Color(0xFF2A2A2A)
private const val PRESSED_SCALE = 0.96f
private const val DISABLED_ALPHA = 0.5f
private const val HIGHLIGHT_TILT = -1.5f
private const val BACK_TILT = 1f
private const val PIP_UNIT = 0.9f
private const val SMALL_RIVET_BELOW = 0.9f
private const val HALF = 0.5f

/** 1/√2 : la rayure est à 45 degrés et sa largeur se mesure en travers. */
private const val STRIPE_SLANT = 0.7071f
private val MIN_LABEL = 11.sp
private val BACK_LABEL = 16.sp
