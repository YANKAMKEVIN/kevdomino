package dev.kevin.kevdomino.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.Spacing
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Vrai sous une carte d'ivoire : ce qui s'y écrit prend l'encre brune ; ailleurs (table, ardoise, voile),
 * la craie. Les composants qui vivent des deux côtés (bâtons de comptage, bouton discret) le lisent.
 */
val LocalOnIvory = staticCompositionLocalOf { false }

/** Fond de tous les écrans : la table peinte du maquis, contenu dans la zone sûre. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        TableTop(Modifier.matchParentSize())
        Box(Modifier.fillMaxSize().safeDrawingPadding(), content = content)
    }
}

/**
 * La table peinte vert bouteille : plus claire sous la lampe (au tiers haut), un grain de points clairs,
 * les coins dans l'ombre. Dessinée une fois sur son propre calque : elle ne se redessine pas quand
 * l'écran s'anime par-dessus.
 */
@Composable
fun TableTop(modifier: Modifier = Modifier) {
    Spacer(
        modifier
            .graphicsLayer()
            .drawWithCache {
                val lamp = Offset(size.width / 2, size.height * LAMP_AT)
                val reach = hypot(max(lamp.x, size.width - lamp.x), max(lamp.y, size.height - lamp.y))
                val paint =
                    Brush.radialGradient(
                        0f to QuartierColors.TableLight,
                        PAINT_MID to QuartierColors.Table,
                        1f to QuartierColors.TableDeep,
                        center = lamp,
                        radius = reach,
                    )
                val grain = grainBrush(this)
                val vignette =
                    Brush.radialGradient(
                        0f to Color.Transparent,
                        VIGNETTE_FROM to Color.Transparent,
                        1f to QuartierColors.TableVignette,
                        center = Offset(size.width / 2, size.height / 2),
                        radius = hypot(size.width, size.height) / 2,
                    )
                onDrawBehind {
                    drawRect(paint)
                    drawRect(grain)
                    drawRect(vignette)
                }
            },
    )
}

/** Le grain de la peinture : un point clair répété sur une grille fine (une seule petite image, en motif). */
private fun grainBrush(density: Density): Brush {
    val step = with(density) { Dimens.grain.toPx() }.roundToInt().coerceAtLeast(2)
    val dot = with(density) { Dimens.grainDot.toPx() }.coerceAtLeast(1f)
    val image = ImageBitmap(step, step)
    Canvas(image).drawCircle(Offset(step / 2f, step / 2f), dot, Paint().apply { color = QuartierColors.TableGrain })
    return ShaderBrush(ImageShader(image, TileMode.Repeated, TileMode.Repeated))
}

/**
 * L'ardoise du maquis : fond d'ardoise sombre à traces de craie effacée, cadre de bois ([frame] : un
 * cadre peint en jaune ou en rouge dit un conseil ou une alerte), ombre portée. Ce qui s'y écrit est à la
 * craie (`QuartierTheme.type.chalk`). [compact] serre les marges (barres de la partie).
 */
@Composable
fun Slate(
    modifier: Modifier = Modifier,
    frame: Color = QuartierColors.SlateFrame,
    compact: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.slateCorner)
    Column(
        modifier
            .drawBehind {
                val drop = Dimens.slateDrop.toPx()
                val corner = CornerRadius(Dimens.slateCorner.toPx())
                drawRoundRect(SLATE_SHADOW, Offset(0f, drop), size, corner)
            }.clip(shape)
            .background(Brush.verticalGradient(listOf(frame, frame.darker())))
            .padding(Dimens.slateFrame)
            .border(Dimens.border / 2, QuartierColors.SlateFrameDeep, RoundedCornerShape(Dimens.slateCorner / 2))
            .background(QuartierColors.Slate)
            .drawBehind { drawChalkDust() }
            .padding(horizontal = if (compact) Spacing.s else Spacing.m, vertical = if (compact) Spacing.xxs else Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        content = content,
    )
}

/** Le bas du cadre, dans l'ombre. */
private fun Color.darker(): Color = copy(red = red * FRAME_SHADE, green = green * FRAME_SHADE, blue = blue * FRAME_SHADE)

/** Quelques traînées de craie mal effacée : l'ardoise a servi. */
private fun DrawScope.drawChalkDust() {
    DUST.forEach { (x, y, w) ->
        drawOval(
            QuartierColors.ChalkDust,
            Offset(size.width * x, size.height * y),
            Size(size.width * w, size.height * DUST_HEIGHT),
        )
    }
}

private val SLATE_SHADOW = Color(0x4D000000)
private const val LAMP_AT = 0.38f
private const val PAINT_MID = 0.7f
private const val VIGNETTE_FROM = 0.55f
private const val DUST_HEIGHT = 0.35f
private const val FRAME_SHADE = 0.68f

/** Traînées de craie : position (x, y) et largeur, en part de l'ardoise. */
private val DUST = listOf(Triple(0.05f, 0.1f, 0.4f), Triple(0.5f, 0.45f, 0.45f), Triple(0.25f, 0.6f, 0.3f))
