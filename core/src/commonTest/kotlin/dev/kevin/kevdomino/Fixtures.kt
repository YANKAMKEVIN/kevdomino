package dev.kevin.kevdomino

import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Outcome
import dev.kevin.kevdomino.domain.model.Progress
import dev.kevin.kevdomino.domain.model.Rig
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.domain.repository.ProgressRepository
import dev.kevin.kevdomino.domain.rules.Deal
import dev.kevin.kevdomino.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

/** Raccourci : `t(3, 5)`. */
fun t(
    a: Int,
    b: Int,
): Tile = Tile.of(a, b)

/** Une première manche arrangée : mains et chaîne imposées. */
fun rigged(
    hands: List<List<Tile>>,
    line: List<Tile> = emptyList(),
    target: Int = 0,
    starter: Int = 0,
    seed: Long = 1,
    bots: List<Opponent> = List(hands.size - 1) { Opponent.SEKOU },
): MatchState {
    val seats = listOf<Seat>(Seat.Human()) + bots.map { Seat.Bot(it) }
    return Deal.initial(MatchConfig(seats, target, seed, Rig(hands, line, starter)))
}

fun duel(
    seed: Long,
    target: Int = 100,
    bot: Opponent = Opponent.SEKOU,
) = MatchConfig(listOf(Seat.Human(), Seat.Bot(bot)), target, seed)

fun MatchState.done(action: Action): Outcome.Done = Rules.apply(this, action) as Outcome.Done

fun MatchState.then(action: Action): MatchState = done(action).state

fun play(
    a: Int,
    b: Int,
    end: End = End.LEFT,
) = Action.Play(t(a, b), end)
