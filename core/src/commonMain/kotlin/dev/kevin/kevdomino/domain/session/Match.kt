package dev.kevin.kevdomino.domain.session

import dev.kevin.kevdomino.domain.ai.Brains
import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Outcome
import dev.kevin.kevdomino.domain.model.Refusal
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.Status
import dev.kevin.kevdomino.domain.rules.Deal
import dev.kevin.kevdomino.domain.rules.Rules

/** Partie en cours, telle qu'on la sauvegarde : les gestes des joueurs humains (encodés) et les indices. */
data class SavedRun(
    val actions: List<Int> = emptyList(),
    val hints: Int = 0,
)

/** Ce qui a coûté la partie au joueur : l'écran d'échec explique la règle à retenir. */
enum class Tip {
    /** Un double est resté en main : il se case mal, il faut le poser tôt. */
    DOUBLES,

    /** Il a boudé souvent : garder des numéros variés. */
    VARIETY,

    /** La partie s'est fermée : compter les dominos sortis avant de fermer. */
    COUNT,

    /** Trop de points en main à la fin : poser les gros d'abord. */
    HEAVY,
}

/**
 * Une partie : l'état, le journal des gestes humains (la partie se rejoue à l'identique à partir de la
 * graine et de ce journal) et le décompte utile aux étoiles et aux conseils.
 */
class Match(
    val config: MatchConfig,
    saved: SavedRun = SavedRun(),
) {
    private val log = ArrayList<Int>()

    var state: MatchState = Deal.initial(config)
        private set

    var hints: Int = saved.hints
        private set

    /** Dominos posés et bouderies des joueurs humains. */
    var humanMoves: Int = 0
        private set

    var humanPasses: Int = 0
        private set

    val fingerprint: String by lazy { Deal.fingerprint(config) }

    init {
        // Une sauvegarde abîmée s'arrête au premier geste impossible : la partie reste jouable.
        while (botStep() != null) Unit
        for (code in saved.actions) {
            val ok =
                if (code == ActionCodec.NEXT) {
                    nextRound() is Outcome.Done
                } else {
                    val action = ActionCodec.decode(code)
                    action != null && isHumanTurn && human(action) is Outcome.Done
                }
            if (!ok) break
            while (botStep() != null) Unit
        }
    }

    val isOver: Boolean get() = state.status == Status.OVER

    val betweenRounds: Boolean get() = state.betweenRounds

    val isHumanTurn: Boolean
        get() = state.status == Status.PLAYING && state.round.status == Status.PLAYING && config.seats[state.round.turn] is Seat.Human

    /** Manches gagnées par l'équipe adverse (celle de la place 1). */
    val roundsLost: Int get() = state.history.count { it.team == 1 }

    /** Un coup d'un joueur humain. */
    fun human(action: Action): Outcome {
        if (!isHumanTurn) return Outcome.Refused(if (isOver) Refusal.GAME_OVER else Refusal.NOT_YOUR_TURN)
        val outcome = Rules.apply(state, action)
        if (outcome is Outcome.Done) {
            log += ActionCodec.encode(action)
            humanMoves++
            if (action == Action.Pass) humanPasses++
            state = outcome.state
        }
        return outcome
    }

    /** Distribue la manche suivante (geste d'un joueur, gardé dans le journal). */
    fun nextRound(): Outcome {
        val outcome = Rules.nextRound(state)
        if (outcome is Outcome.Done) {
            log += ActionCodec.NEXT
            state = outcome.state
        }
        return outcome
    }

    /** Fait jouer l'adversaire dont c'est le tour ; `null` si c'est à un humain ou si la manche est finie. */
    fun botStep(): Outcome.Done? {
        if (state.status != Status.PLAYING || state.round.status != Status.PLAYING) return null
        val seat = config.seats[state.round.turn] as? Seat.Bot ?: return null
        val outcome = Rules.apply(state, Brains.decide(state, seat.opponent))
        // Les voisins ne proposent que des coups permis ; par sûreté, un refus devient le premier coup permis.
        val done = outcome as? Outcome.Done ?: Rules.apply(state, Rules.legal(state.round).first()) as Outcome.Done
        state = done.state
        return done
    }

    fun useHint() {
        hints++
    }

    fun snapshot(): SavedRun = SavedRun(log.toList(), hints)

    /** La règle à rappeler après une partie perdue, d'après la dernière manche du joueur du bas. */
    fun tip(): Tip {
        val last = state.history.lastOrNull()
        val hand = last?.hands?.getOrNull(0).orEmpty()
        return when {
            hand.any { it.isDouble } -> Tip.DOUBLES
            humanPasses >= VARIETY_PASSES -> Tip.VARIETY
            last?.blocked == true -> Tip.COUNT
            else -> Tip.HEAVY
        }
    }

    private companion object {
        const val VARIETY_PASSES = 3
    }
}
