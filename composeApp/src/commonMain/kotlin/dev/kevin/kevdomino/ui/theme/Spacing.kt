package dev.kevin.kevdomino.ui.theme

import androidx.compose.ui.unit.dp

/** Espacements (jetons) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents. */
object Dimens {
    /** Bouton principal : au moins 240 x 52 dp, sous le pouce. */
    val buttonHeight = 60.dp
    val buttonHeightSmall = 48.dp
    val buttonMinWidth = 240.dp
    val buttonLip = 5.dp
    val iconButton = 48.dp
    val toolButton = 58.dp
    val icon = 24.dp
    val border = 2.dp
    val contentMaxWidth = 520.dp
    val menuMaxWidth = 320.dp
    val cardRadius = 12.dp
    val dialogRadius = 28.dp
    val topBar = 56.dp
    val toolBar = 80.dp
    val star = 22.dp
    val starBig = 54.dp
    val mascot = 150.dp
    val mascotBig = 190.dp
    val stamp = 64.dp
    val progressBar = 14.dp
    val hand = 54.dp
    val messageStrip = 56.dp
    val toolWidth = 76.dp
    val mascotSmall = 96.dp
    val titleOutline = 6.dp
    val logoOutline = 8.dp
    val chip = 36.dp

    /** Cible tactile minimale d'un domino de la main ou d'un bout de la chaîne (44 dp au moins). */
    val minTarget = 46.dp
    val portrait = 64.dp
    val portraitSmall = 52.dp
    val backSwatch = 54.dp
    val modeIcon = 60.dp

    /** Boutons-tuiles (dominos couchés) : le principal, les modes, leur relief et leur rivet. */
    val tileButton = 64.dp
    val tileButtonMode = 52.dp
    val tileCorner = 8.dp
    val tileLip = 4.dp
    val tileDrop = 8.dp
    val tileDivider = 2.dp
    val tileDividerInset = 6.dp
    val rivet = 12.dp
    val rivetSmall = 9.dp
    val highlight = 3.dp
    val stripe = 7.dp

    /** Bouton à icône : une petite tuile carrée. */
    val iconTileCorner = 10.dp

    /** Ardoise : épaisseur du cadre de bois, coin, ombre portée. */
    val slateFrame = 5.dp
    val slateCorner = 4.dp
    val slateDrop = 4.dp

    /** Titre en tuiles : largeur maximale d'une tuile, écart entre deux tuiles. */
    val titleTile = 46.dp
    val titleTileGap = 4.dp

    /** Bâtons de comptage à la craie : hauteur d'un bâton, épaisseur du trait. */
    val tally = 18.dp
    val tallyStroke = 2.dp

    /** Grain de la peinture de la table : pas de la grille et rayon d'un point. */
    val grain = 5.dp
    val grainDot = 0.6.dp
    val chalkIcon = 18.dp
    val mascotHome = 132.dp
}
