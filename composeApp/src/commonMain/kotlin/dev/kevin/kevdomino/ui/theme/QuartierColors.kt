package dev.kevin.kevdomino.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palette du quartier : fond crème, encre brune, dominos en os ivoire posés sur une nappe de pagne.
 * Une seule couleur d'action, le bleu-vert des teintures du marché, que ni les équipes ni les nappes
 * n'utilisent. Les deux équipes (terre cuite et indigo) restent distinctes pour les trois daltonismes
 * (vérifié par les tests) et portent chacune leur symbole : le soleil pour nous, la lune pour eux.
 */
object QuartierColors {
    val Sand = Color(0xFFFAF0DC)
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
    val Scrim = Color(0xB82A1608)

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
