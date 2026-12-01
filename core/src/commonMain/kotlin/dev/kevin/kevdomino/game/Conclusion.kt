package dev.kevin.kevdomino.game

import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.session.Match
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Sauvegarde et issue d'une partie : la partie en cours est gardée geste par geste selon le mode ; à
 * la fin, le résultat est enregistré tout de suite (rien ne se perd si l'appli se ferme), puis la
 * fenêtre de victoire ou d'échec s'ouvre quand le dernier domino est posé.
 */
internal class Conclusion(
    private val mode: GameMode,
    private val deps: GameDeps,
) {
    private var job: Job? = null
    private var recorded: Match? = null

    fun cancel() {
        job?.cancel()
    }

    fun save(match: Match) {
        val run = match.snapshot().takeIf { !match.isOver }
        when (mode) {
            is GameMode.Challenge -> deps.store.saveRun(run)
            is GameMode.Daily -> deps.store.saveDailyRun(mode.day, run)
            is GameMode.Table -> deps.store.saveTable(ModeSetup.table(mode, run))
        }
    }

    /** Ouvre [overlay] quand les animations sont finies (à [settleAt]). */
    fun later(
        scope: CoroutineScope,
        settleAt: Long,
        overlay: () -> Overlay,
        show: (Overlay) -> Unit,
    ) {
        job?.cancel()
        job =
            scope.launch {
                delay((settleAt - deps.clock()).coerceIn(0, MAX_WAIT))
                show(overlay())
            }
    }

    fun present(
        scope: CoroutineScope,
        match: Match,
        settleAt: Long,
        show: (Overlay) -> Unit,
    ) {
        val overlay = outcome(match)
        later(scope, settleAt, {
            if (overlay is Overlay.Won) deps.feedback.win() else deps.feedback.lose()
            overlay
        }, show)
    }

    /** Enregistre le résultat (une seule fois par partie) et prépare la fenêtre qui l'annonce. */
    private fun outcome(match: Match): Overlay {
        val first = recorded !== match
        recorded = match
        val state = match.state
        val config = match.config
        val team = state.winner ?: 0
        val seed = config.seed
        // L'équipe gagnante est représentée par la première place humaine qui en fait partie.
        val winnerSeat = config.seats.indices.firstOrNull { config.team(it) == team && config.seats[it] is Seat.Human }
        if (winnerSeat == null) {
            if (first) lost()
            return Overlay.Lost(config.seats[1], match.tip(), state.scores, seed, match.fingerprint)
        }
        val human = (config.seats[winnerSeat] as Seat.Human).index
        val stars = 1 + (if (match.hints == 0) 1 else 0) + (if (match.roundsLost == 0) 1 else 0)
        val base =
            Overlay.Won(
                stars,
                0,
                0,
                -1,
                null,
                0,
                human,
                state.history.size,
                match.roundsLost,
                state.scores,
                match.hints,
                seed,
                match.fingerprint,
            )
        return when (mode) {
            is GameMode.Challenge -> challengeWon(mode.number, stars, first, base)
            is GameMode.Daily -> {
                if (first) deps.store.recordDailyWin(mode.day)
                base.copy(
                    title = ((mode.day % VICTORY_TITLES).toInt() + stars) % VICTORY_TITLES,
                    streak =
                        deps.store
                            .observeProgress()
                            .value.daily.streak,
                )
            }
            is GameMode.Table -> {
                if (first && !mode.setup.duo) deps.store.recordTable(true)
                if (first && mode.setup.duo) deps.store.saveTable(null)
                base.copy(title = (seed % VICTORY_TITLES).toInt())
            }
        }
    }

    /** Défi gagné : titre, coffre à venir et nouveauté qu'ouvre le défi suivant. */
    private fun challengeWon(
        n: Int,
        stars: Int,
        first: Boolean,
        base: Overlay.Won,
    ): Overlay.Won {
        if (first) deps.store.recordWin(n, stars)
        val onRoute = n <= Campaign.LEVELS
        return base.copy(
            title = (n * TITLE_STEP + stars) % VICTORY_TITLES,
            toChest = if (onRoute) Campaign.toNextChest(n) % Campaign.STAGE else 0,
            chest = if (onRoute && n % Campaign.STAGE == 0) n / Campaign.STAGE - 1 else -1,
            unlocks = Campaign.newFeatureAt(n + 1),
        )
    }

    private fun lost() {
        when (mode) {
            is GameMode.Challenge -> deps.store.saveRun(null)
            is GameMode.Daily -> deps.store.saveDailyRun(mode.day, null)
            is GameMode.Table -> if (mode.setup.duo) deps.store.saveTable(null) else deps.store.recordTable(false)
        }
    }

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = 8
        private const val TITLE_STEP = 3
        private const val MAX_WAIT = 10_000L
    }
}
