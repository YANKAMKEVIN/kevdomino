package dev.kevin.kevdomino.game

import dev.kevin.kevdomino.domain.ai.Advisor
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Outcome
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.domain.rules.Rules
import dev.kevin.kevdomino.domain.session.Match
import dev.kevin.kevdomino.domain.session.SavedRun
import dev.kevin.kevdomino.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevdomino.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevdomino.domain.usecase.RecordTableUseCase
import dev.kevin.kevdomino.domain.usecase.RecordWinUseCase
import dev.kevin.kevdomino.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevdomino.domain.usecase.SaveRunUseCase
import dev.kevin.kevdomino.domain.usecase.SaveTableUseCase
import dev.kevin.kevdomino.scene.Cue
import dev.kevin.kevdomino.scene.TableScene
import dev.kevin.kevdomino.scene.Timing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** La progression vue d'une partie : garder la partie en cours, enregistrer son issue. */
class GameStore(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val saveTable: SaveTableUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val recordTable: RecordTableUseCase,
)

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val store: GameStore,
    val feedback: TableFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
)

/**
 * Le déroulé d'une partie, en Kotlin pur : il applique les gestes du joueur aux règles, fait jouer les
 * voisins chacun à son tour (après un temps de réflexion visible), programme la scène animée et les
 * sons, sauvegarde à chaque geste, ouvre le comptage de chaque manche, montre la main fantôme des
 * tutoriels et présente l'issue une fois les animations finies.
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    private val setup = ModeSetup.of(mode, deps.store.observeProgress().value)
    private var match = Match(setup.config, setup.saved ?: SavedRun())
    val scene = TableScene(deps.timing)
    private val conclusion = Conclusion(mode, deps)
    private val mutable: MutableStateFlow<GameUiState>
    private var refusals = 0
    private var bots: Job? = null
    private var viewer = 0

    val state: StateFlow<GameUiState>

    init {
        viewer = humanSeat()
        val first = GameUiState(mode, match.state, seed = setup.config.seed, fingerprint = match.fingerprint)
        mutable = MutableStateFlow(snapshot(first))
        state = mutable.asStateFlow()
        pump()
    }

    fun onEvent(event: GameEvent) {
        val free = state.value.overlay == Overlay.None
        when (event) {
            is GameEvent.TileTapped -> if (free) tapTile(event.tile)
            is GameEvent.EndTapped -> if (free) tapEnd(event.end)
            GameEvent.PassClicked -> if (free) play(Action.Pass, null)
            GameEvent.NextRoundClicked -> nextRound()
            GameEvent.HintClicked -> hint()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (free) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (state.value.overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.HandoverConfirmed -> handover()
            else -> Unit
        }
    }

    private val mine: Boolean get() = match.isHumanTurn && match.state.round.turn == viewer

    /** Un domino touché : posé tout de suite s'il n'a qu'une place, sinon choisi et les deux bouts s'allument. */
    private fun tapTile(tile: Tile) {
        if (!mine) return
        if (state.value.selected == tile) {
            mutable.update { tutor(it.copy(selected = null, choices = emptyList())) }
            return
        }
        val choices = Rules.choices(match.state.round, tile)
        when (choices.size) {
            0 -> play(Action.Play(tile, End.LEFT), tile)
            1 -> play(Action.Play(tile, choices.single()), tile)
            else -> mutable.update { tutor(it.copy(selected = tile, choices = choices, refused = null)) }
        }
    }

    private fun tapEnd(end: End) {
        val tile = state.value.selected ?: return
        if (end in state.value.choices) play(Action.Play(tile, end), tile)
    }

    private fun play(
        action: Action,
        tile: Tile?,
    ) {
        if (!mine) return
        val before = match.state
        when (val outcome = match.human(action)) {
            is Outcome.Refused -> {
                scene.shake(tile, deps.clock())
                deps.feedback.refused()
                mutable.update {
                    tutor(it.copy(refused = Refused(outcome.reason, tile, ++refusals), selected = null, choices = emptyList()))
                }
            }
            is Outcome.Done -> {
                cues(scene.apply(before, outcome.state, outcome.events, deps.clock(), viewer))
                save()
                mutable.update { snapshot(it).copy(hint = null, refused = null) }
                pump()
            }
        }
    }

    /** Enchaîne : issue de la partie, comptage de la manche, coups des voisins, ou passage du téléphone. */
    private fun pump() {
        if (match.isOver) {
            bots?.cancel()
            mutable.update { snapshot(it).copy(thinking = null) }
            conclusion.present(scope, match, scene.settleAt) { overlay -> mutable.update { it.copy(overlay = overlay) } }
            return
        }
        if (match.betweenRounds) {
            bots?.cancel()
            mutable.update { snapshot(it).copy(thinking = null) }
            conclusion.later(scope, scene.settleAt, { roundOver(match.state) }) { overlay -> mutable.update { it.copy(overlay = overlay) } }
            return
        }
        val seat = match.state.config.seats[match.state.round.turn]
        if (seat is Seat.Human) {
            if (match.state.round.turn != viewer) {
                mutable.update { snapshot(it).copy(overlay = Overlay.Handover(seat.index)) }
            } else {
                mutable.update { snapshot(it) }
                deps.feedback.turn()
            }
            return
        }
        bots?.cancel()
        mutable.update { snapshot(it).copy(thinking = match.state.round.turn) }
        bots =
            scope.launch {
                val wait = (scene.busyUntil - deps.clock()).coerceAtLeast(0) + deps.timing.thinkMs
                delay(wait.coerceAtMost(MAX_WAIT))
                val before = match.state
                val done = match.botStep() ?: return@launch
                cues(scene.apply(before, done.state, done.events, deps.clock(), viewer))
                mutable.update { snapshot(it).copy(thinking = null) }
                pump()
            }
    }

    /** La fenêtre de comptage de la manche qui vient de finir. */
    private fun roundOver(state: MatchState): Overlay.RoundOver {
        val result = requireNotNull(state.round.result)
        val before = state.scores.toMutableList()
        result.team?.let { before[it] -= result.points }
        return Overlay.RoundOver(result, before, state.scores, state.config.target, state.history.size)
    }

    private fun nextRound() {
        if (state.value.overlay !is Overlay.RoundOver || !match.betweenRounds) return
        val before = match.state
        val outcome = match.nextRound() as? Outcome.Done ?: return
        scene.reset()
        viewer = humanSeat()
        cues(scene.apply(before, outcome.state, outcome.events, deps.clock(), viewer))
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, refused = null) }
        pump()
    }

    private fun handover() {
        val overlay = state.value.overlay as? Overlay.Handover ?: return
        viewer =
            match.state.config.seats
                .indexOfFirst { it == Seat.Human(overlay.human) }
        scene.reset()
        mutable.update { snapshot(it).copy(overlay = Overlay.None) }
        deps.feedback.turn()
    }

    private fun hint() {
        if (state.value.overlay != Overlay.None || !mine) return
        deps.feedback.hint()
        match.useHint()
        save()
        mutable.update { it.copy(hint = Advisor.advise(match.state), refused = null, selected = null, choices = emptyList()) }
    }

    private fun restart() {
        bots?.cancel()
        conclusion.cancel()
        match = Match(setup.config)
        scene.reset()
        viewer = humanSeat()
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, refused = null) }
        pump()
    }

    private fun cues(list: List<Cue>) {
        if (list.isEmpty()) return
        scope.launch {
            for (cue in list) {
                delay((cue.at - deps.clock()).coerceIn(0, MAX_WAIT))
                deps.feedback.cue(cue.kind)
            }
        }
    }

    private fun save() = conclusion.save(match)

    /** La place humaine qui joue, ou la première. */
    private fun humanSeat(): Int {
        val seats = match.state.config.seats
        return if (match.isHumanTurn) match.state.round.turn else seats.indexOfFirst { it is Seat.Human }.coerceAtLeast(0)
    }

    /** Où la main fantôme du tutoriel montre, d'après l'état affiché. */
    private fun tutor(s: GameUiState): GameUiState =
        s.copy(pointer = if (s.myTurn && s.overlay == Overlay.None) Tutor.pointer(setup.tutorial, match, s.selected) else null)

    private fun snapshot(previous: GameUiState): GameUiState {
        val table = match.state
        val round = table.round
        val myTurn = mine
        val next =
            previous.copy(
                match = table,
                viewer = viewer,
                myTurn = myTurn,
                mustPass = myTurn && Rules.mustPass(round),
                playable = if (myTurn) Rules.playable(round).toSet() else emptySet(),
                selected = null,
                choices = emptyList(),
                lesson = setup.tutorial?.lesson,
                upcoming = (mode as? GameMode.Challenge)?.let { Campaign.upcoming(it.number) },
            )
        return tutor(next)
    }

    private companion object {
        const val MAX_WAIT = 5_000L
    }
}
