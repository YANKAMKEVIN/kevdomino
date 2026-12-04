package dev.kevin.kevdomino.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palette de « la table du maquis » : une table peinte vert bouteille (plus claire sous la lampe, au
 * centre), des tuiles en os ivoire à rivet de laiton, une ardoise à cadre de bois où l'on écrit à la
 * craie (blanche pour dire, jaune pour souligner), et le dos rayé rouge d'une tuile retournée.
 * Sur l'ivoire, l'encre brune des textes ; sur la table et l'ardoise, la craie. Les cartes de texte
 * (réglages, carnet, fenêtres) sont de l'ivoire, comme les tuiles. La nappe de pagne reste celle du plateau.
 * Une seule couleur d'action pour les commandes système (curseurs, interrupteurs, coches), le bleu-vert
 * des teintures du marché, que ni les équipes ni les nappes n'utilisent. Les deux équipes (terre cuite
 * et indigo) restent distinctes pour les trois daltonismes et de la table verte (vérifié par les tests)
 * et portent chacune leur symbole : le soleil pour nous, la lune pour eux.
 */
object QuartierColors {
    /** La table peinte : son vert bouteille, plus clair au centre, plus sombre dans les coins. */
    val Table = Color(0xFF0B4E3D)
    val TableLight = Color(0xFF147A5F)
    val TableDeep = Color(0xFF073528)

    /** Le grain de la peinture (points clairs) et la vignette des coins. */
    val TableGrain = Color(0x12FFFFFF)
    val TableVignette = Color(0x66021A13)

    /** L'ardoise, son cadre de bois, la craie blanche et la craie jaune. */
    val Slate = Color(0xFF1E2623)
    val SlateFrame = Color(0xFF8A5A2B)
    val SlateFrameDeep = Color(0xFF5E3B19)
    val Chalk = Color(0xFFF3F1E4)
    val ChalkYellow = Color(0xFFF9D65C)
    val ChalkFaint = Color(0x59F3F1E4)
    val ChalkDust = Color(0x0FF3F1E4)

    /** Alerte écrite à la craie rouge sur l'ardoise (cadre du bandeau quand un coup est refusé). */
    val ChalkRed = Color(0xFFF07A62)

    /** L'os ivoire des boutons-tuiles, sa tranche (la lèvre du relief) et l'encre noire des lettres. */
    val Ivory = Color(0xFFFBF6E6)
    val IvoryDeep = Color(0xFFEBE3CB)
    val IvoryLip = Color(0xFFB9AE8E)
    val TileInk = Color(0xFF141414)

    /** Le crayon brun des petites mentions sur l'ivoire (« défi 3 » sous « Poser »). */
    val Pencil = Color(0xFF7A4E22)

    /** Le rivet de laiton du milieu des tuiles. */
    val Brass = Color(0xFFF7DE8C)
    val BrassDeep = Color(0xFFA9801F)

    /** Le dos d'une tuile retournée : rayures rouges, sa tranche, et l'écriture crème dessus. */
    val BackRed = Color(0xFFC2362B)
    val BackRedDeep = Color(0xFFA8281F)
    val BackRedLip = Color(0xFF6E160F)
    val BackText = Color(0xFFFBE9B0)

    val SandDeep = Color(0xFFF1E0C0)
    val SandLine = Color(0xFFDCC498)
    val Paper = Color(0xFFFFFBF2)
    val Ink = Color(0xFF3B2414)
    val InkSoft = Color(0xFF654834)
    val InkFaint = Color(0x66654834)
    val Action = Color(0xFF0F7173)
    val ActionLight = Color(0xFF3A9A9C)
    val ActionDeep = Color(0xFF0A5254)
    val Sun = Color(0xFFFFC53D)
    val SunDeep = Color(0xFFD98A0B)
    val Danger = Color(0xFFA8281C)
    val White = Color(0xFFFFFFFF)
    val Shadow = Color(0x33301808)

    /** Le voile des fenêtres : la table dans la pénombre. */
    val Scrim = Color(0xC8031510)

    /** Le bois du bord de la table. */
    val Wood = Color(0xFF8C5A32)

    /** L'os ivoire des dominos, sa tranche, ses points et le dos en ébène. */
    val TileFace = Color(0xFFFFFAEC)
    val TileEdge = Color(0xFFD5C39E)
    val Pip = Color(0xFF26170C)
    val TileBack = Color(0xFF4A2E1B)
    val TileBackLine = Color(0xFF7A5232)

    /** Les deux équipes (à deux : moi et le voisin d'en face). */
    val Us = Color(0xFFB8461B)
    val Them = Color(0xFF3D4FA8)
}

/** Une nappe de pagne : son fond, et la couleur de son motif. */
data class Cloth(
    val base: Color,
    val motif: Color,
)

/**
 * Les sept nappes : la première est offerte, les autres sortent des coffres de la campagne. Toutes
 * claires, pour que l'encre des noms et des points reste lisible dessus (vérifié par les tests).
 */
val CLOTHS: List<Cloth> =
    listOf(
        Cloth(Color(0xFFE9D3A8), Color(0xFFD7B97F)),
        Cloth(Color(0xFFD9E4C8), Color(0xFFB9CCA0)),
        Cloth(Color(0xFFF0CDB4), Color(0xFFE0AB88)),
        Cloth(Color(0xFFCFE0E2), Color(0xFFA9C7CB)),
        Cloth(Color(0xFFE8D0E0), Color(0xFFD3AEC6)),
        Cloth(Color(0xFFF2DFA0), Color(0xFFE2C46A)),
        Cloth(Color(0xFFDCD3C2), Color(0xFFBFB29A)),
    )

/** Couleur d'une équipe (jamais seule : le symbole soleil ou lune la double). */
fun teamColor(team: Int): Color = if (team == 0) QuartierColors.Us else QuartierColors.Them
