package dev.kevin.kevdomino.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.game.GameEvent
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.game.Overlay
import dev.kevin.kevdomino.game.Pointer
import dev.kevin.kevdomino.scene.HandOrder
import dev.kevin.kevdomino.scene.LineDrawing
import dev.kevin.kevdomino.scene.TableGeometry
import dev.kevin.kevdomino.scene.TableScene
import dev.kevin.kevdomino.ui.components.GhostHand
import dev.kevin.kevdomino.ui.components.LocalAnimated
import dev.kevin.kevdomino.ui.text.StateText
import dev.kevin.kevdomino.ui.text.endLabel
import dev.kevin.kevdomino.ui.text.lineLabel
import dev.kevin.kevdomino.ui.text.stateText
import dev.kevin.kevdomino.ui.text.tileLabel
import dev.kevin.kevdomino.ui.theme.Dimens
import kotlin.math.roundToInt
import dev.kevin.kevdomino.scene.Box as Area

/**
 * La table : dessinée d'après la scène à l'instant présent, elle ne redessine en continu que pendant
 * qu'une animation court (ou qu'un domino conseillé brille) ; au repos, elle ne coûte rien. Chaque
 * domino de la main, la chaîne et ses deux bouts sont aussi des cibles lisibles par un lecteur d'écran.
 */
@Composable
fun TableView(
    state: GameUiState,
    scene: TableScene,
    now: () -> Long,
    cloth: Int,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animated = LocalAnimated.current
    var frame by remember { mutableLongStateOf(now()) }
    val glowing = animated && state.glowing()
    LaunchedEffect(state.match, state.refused?.stamp, state.viewer, state.overlay, glowing) {
        do {
            withFrameNanos { }
            frame = now()
        } while (scene.animating(frame) || glowing)
    }
    val measurer = rememberTextMeasurer(cacheSize = TEXT_CACHE)
    val labels = tableLabels(state)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val minTarget = with(density) { Dimens.minTarget.toPx() }
        val g =
            remember(constraints.maxWidth, constraints.maxHeight, state.match.config.players, state.viewer) {
                TableGeometry(
                    constraints.maxWidth.toFloat(),
                    constraints.maxHeight.toFloat(),
                    state.match.config.players,
                    state.viewer,
                    minTarget,
                )
            }
        val line = state.match.round.line
        val drawing = remember(g, line) { g.drawing(line) }
        val paint = TablePaint(measurer, labels, cloth, animated)
        Canvas(Modifier.fillMaxSize().testTag("table")) { drawTable(g, state, scene, frame, paint, drawing) }
        Targets(g, drawing, state, onEvent)
        val pointed = pointerArea(g, drawing, state)
        if (pointed != null) {
            val hand = with(density) { Dimens.hand.toPx() }
            GhostHand(
                Modifier.offset {
                    IntOffset(
                        (pointed.center.x - hand * HAND_TIP_X).roundToInt(),
                        (pointed.center.y - hand * HAND_TIP_Y).roundToInt(),
                    )
                },
            )
        }
    }
}

/** Où la main fantôme du tutoriel pointe sur la table (un domino ou un bout), s'il y a lieu. */
private fun pointerArea(
    g: TableGeometry,
    drawing: LineDrawing,
    state: GameUiState,
): Area? {
    if (state.overlay != Overlay.None) return null
    return when (val p = state.pointer) {
        is Pointer.AtTile -> {
            val hand = HandOrder.of(state.match.round.handOf(state.viewer))
            val i = hand.indexOf(p.tile)
            if (i < 0) null else g.handTile(i, hand.size)
        }
        is Pointer.AtEnd -> drawing.next(p.end).box
        else -> null
    }
}

/**
 * Les cibles tactiles : chaque domino de la main (44 dp au moins), la chaîne (lue au lecteur d'écran) et,
 * quand le domino choisi va aux deux bouts, chacun des deux bouts.
 */
@Composable
private fun Targets(
    g: TableGeometry,
    drawing: LineDrawing,
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    if (state.overlay is Overlay.Handover) return
    val round = state.match.round
    val hand = HandOrder.of(round.handOf(state.viewer))
    val playable = stateText(StateText.PLAYABLE)
    val waiting = stateText(StateText.NOT_PLAYABLE)
    val line = round.line
    Target(g.board, "chaine", lineLabel(line.end(End.LEFT), line.end(End.RIGHT), line.size), null, onClick = null)
    hand.forEachIndexed { i, tile ->
        val area = g.handTarget(i, hand.size)
        val lift = liftOf(state, tile, g)
        Target(
            Area(area.x, area.y - lift, area.w, area.h),
            "domino-${tile.low}-${tile.high}",
            tileLabel(tile),
            if (tile in state.playable) playable else waiting,
        ) { onEvent(GameEvent.TileTapped(tile)) }
    }
    state.choices.forEach { end ->
        Target(
            g.endTarget(drawing.next(end)),
            if (end == End.LEFT) "bout-gauche" else "bout-droit",
            endLabel(end, line.end(end)),
            null,
        ) { onEvent(GameEvent.EndTapped(end)) }
    }
}

@Composable
private fun Target(
    area: Area,
    tag: String,
    label: String,
    status: String?,
    onClick: (() -> Unit)?,
) {
    val density = LocalDensity.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .offset { IntOffset(area.x.roundToInt(), area.y.roundToInt()) }
            .size(with(density) { area.w.toDp() }, with(density) { area.h.toDp() })
            .testTag(tag)
            .semantics {
                contentDescription = label
                if (status != null) stateDescription = status
            }.then(
                if (onClick == null) {
                    Modifier
                } else {
                    Modifier.clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                        onClick()
                    }
                },
            ),
    )
}

/** Quelque chose brille ou bouge en continu : un conseil, une sélection, la main fantôme, un voisin qui réfléchit. */
private fun GameUiState.glowing(): Boolean = hint?.tile != null || selected != null || pointer != null || thinking != null

private const val TEXT_CACHE = 64
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
