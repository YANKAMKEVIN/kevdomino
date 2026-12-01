package dev.kevin.kevdomino.game

import dev.kevin.kevdomino.domain.campaign.Tutorial
import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.domain.rules.Rules
import dev.kevin.kevdomino.domain.session.Match

/** La main fantôme des tutoriels : elle montre le prochain geste du script, s'il est encore possible. */
object Tutor {
    fun pointer(
        tutorial: Tutorial?,
        match: Match,
        selected: Tile?,
    ): Pointer? {
        val script = tutorial?.script ?: return null
        if (!match.isHumanTurn) return null
        val round = match.state.round
        return when (val action = script.getOrNull(match.snapshot().actions.size)) {
            null -> null
            Action.Pass -> if (Rules.mustPass(round)) Pointer.AtPass else null
            is Action.Play ->
                when {
                    !Rules.canPlay(round, action.tile) -> null
                    selected == action.tile -> Pointer.AtEnd(action.end)
                    else -> Pointer.AtTile(action.tile)
                }
        }
    }
}
