package dev.kevin.kevdomino.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.bowlby_one
import dev.kevin.kevdomino.resources.gochi_hand
import dev.kevin.kevdomino.resources.nunito_bold
import dev.kevin.kevdomino.resources.nunito_extrabold
import dev.kevin.kevdomino.resources.nunito_regular
import dev.kevin.kit.ui.i18n.scriptAware
import org.jetbrains.compose.resources.Font

/**
 * Typographie de la table du maquis :
 *  - Bowlby One, grasse et ramassée comme une lettre gravée sur une tuile : le titre en tuiles, les
 *    libellés des boutons-tuiles, les titres et les chiffres ;
 *  - Gochi Hand, une écriture à la craie : l'ardoise, les sous-titres, les mentions sur la table ;
 *  - Nunito pour le texte courant des cartes d'ivoire (lisible en petit).
 * Hors écriture latine, la police du système prend le relais (scriptAware). Échelle courte.
 */
@Immutable
data class QuartierTypography(
    /** Titres d'émotion (victoire, échec) : dessinés avec contour et relief. */
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val button: TextStyle,
    val number: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    /** La lettre d'une tuile du titre (sa taille suit celle de la tuile). */
    val tileLetter: TextStyle,
    /** Craie sur la table ou l'ardoise : grand titre, texte, petite mention. */
    val chalkTitle: TextStyle,
    val chalk: TextStyle,
    val chalkSmall: TextStyle,
    /** Mention manuscrite au crayon sur l'ivoire (sous le libellé d'un bouton-tuile). */
    val pencil: TextStyle,
    /**
     * Texte net, couleur craie, sur la table ou l'ardoise : là où il faut lire des chiffres sans hésiter
     * (score, bouts de la chaîne, consignes), la craie manuscrite confondrait le 5 et le S.
     */
    val onTable: TextStyle,
)

@Suppress("LongMethod")
@Composable
fun quartierTypography(): QuartierTypography {
    val tile = scriptAware(FontFamily(Font(Res.font.bowlby_one, FontWeight.Normal)))
    val chalkHand = scriptAware(FontFamily(Font(Res.font.gochi_hand, FontWeight.Normal)))
    val sans =
        scriptAware(
            FontFamily(
                Font(Res.font.nunito_regular, FontWeight.Normal),
                Font(Res.font.nunito_bold, FontWeight.Bold),
                Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
            ),
        )
    // La police du système n'a pas de graisse propre : on la demande grasse là où Bowlby l'est d'office.
    val tileWeight = if (tile == FontFamily.Default) FontWeight.Bold else FontWeight.Normal
    val chalkWeight = if (chalkHand == FontFamily.Default) FontWeight.Medium else FontWeight.Normal
    return QuartierTypography(
        display = TextStyle(fontFamily = tile, fontWeight = tileWeight, fontSize = 38.sp, lineHeight = 44.sp, color = QuartierColors.Sun),
        title = TextStyle(fontFamily = tile, fontWeight = tileWeight, fontSize = 24.sp, lineHeight = 30.sp, color = QuartierColors.Ink),
        heading = TextStyle(fontFamily = tile, fontWeight = tileWeight, fontSize = 17.sp, lineHeight = 22.sp, color = QuartierColors.Ink),
        button =
            TextStyle(
                fontFamily = tile,
                fontWeight = tileWeight,
                fontSize = 19.sp,
                lineHeight = 22.sp,
                color = QuartierColors.TileInk,
            ),
        number =
            TextStyle(
                fontFamily = tile,
                fontWeight = tileWeight,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                color = QuartierColors.Ink,
            ),
        body =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = QuartierColors.Ink,
            ),
        bodyStrong =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = QuartierColors.Ink,
            ),
        label =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = QuartierColors.InkSoft,
            ),
        caption =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = QuartierColors.InkSoft,
            ),
        tileLetter =
            TextStyle(
                fontFamily = tile,
                fontWeight = tileWeight,
                fontSize = 22.sp,
                lineHeight = 24.sp,
                color = QuartierColors.TileInk,
            ),
        chalkTitle =
            TextStyle(
                fontFamily = chalkHand,
                fontWeight = chalkWeight,
                fontSize = 34.sp,
                lineHeight = 38.sp,
                color = QuartierColors.ChalkYellow,
            ),
        chalk =
            TextStyle(
                fontFamily = chalkHand,
                fontWeight = chalkWeight,
                fontSize = 19.sp,
                lineHeight = 22.sp,
                color = QuartierColors.Chalk,
            ),
        chalkSmall =
            TextStyle(fontFamily = chalkHand, fontWeight = chalkWeight, fontSize = 16.sp, lineHeight = 18.sp, color = QuartierColors.Chalk),
        pencil =
            TextStyle(
                fontFamily = chalkHand,
                fontWeight = chalkWeight,
                fontSize = 15.sp,
                lineHeight = 17.sp,
                color = QuartierColors.Pencil,
            ),
        onTable =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                color = QuartierColors.Chalk,
            ),
    )
}

val LocalQuartierTypography = staticCompositionLocalOf<QuartierTypography> { error("QuartierTheme absent") }
