package dev.kevin.kevdomino.presentation.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevdomino.domain.campaign.FreeTable
import dev.kevin.kevdomino.domain.model.Format
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Progress
import dev.kevin.kevdomino.domain.model.TableSetup
import dev.kevin.kevdomino.domain.usecase.NewSeedUseCase
import dev.kevin.kevdomino.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevdomino.domain.usecase.SaveSetupUseCase
import dev.kevin.kevdomino.game.GameMode
import dev.kevin.kevdomino.presentation.navigation.AppNavigator
import dev.kevin.kevdomino.presentation.navigation.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class SetupUiState(
    val setup: TableSetup,
    /** Une partie libre de ce genre (seul ou à deux) est en cours : on peut la reprendre. */
    val canResume: Boolean = false,
    /** Parties libres gagnées et jouées contre les adversaires. */
    val wins: Int = 0,
    val played: Int = 0,
)

sealed interface SetupEvent {
    data class OpponentToggled(
        val opponent: Opponent,
    ) : SetupEvent

    data class PartnerChosen(
        val opponent: Opponent,
    ) : SetupEvent

    data class FormatChosen(
        val format: Format,
    ) : SetupEvent

    data class TargetChosen(
        val target: Int,
    ) : SetupEvent

    data object PlayClicked : SetupEvent

    data object ResumeClicked : SetupEvent

    data object BackClicked : SetupEvent
}

/** La partie libre : duel ou table à quatre, les voisins (et le partenaire), le score visé. */
class SetupViewModel(
    private val duo: Boolean,
    observeProgress: ObserveProgressUseCase,
    private val saveSetup: SaveSetupUseCase,
    private val newSeed: NewSeedUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val progress = observeProgress()

    val state: StateFlow<SetupUiState> =
        progress
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(progress.value))

    fun onEvent(event: SetupEvent) {
        val setup = state.value.setup
        when (event) {
            is SetupEvent.OpponentToggled -> saveSetup(FreeTable.toggle(setup, event.opponent))
            is SetupEvent.PartnerChosen -> saveSetup(FreeTable.partner(setup, event.opponent))
            is SetupEvent.FormatChosen -> saveSetup(FreeTable.format(setup, event.format))
            is SetupEvent.TargetChosen -> saveSetup(FreeTable.normalize(setup.copy(target = event.target)))
            SetupEvent.PlayClicked -> navigator.replace(Route.Game(GameMode.Table(setup, newSeed())))
            SetupEvent.ResumeClicked ->
                progress.value.table?.takeIf { it.setup.duo == duo }?.let {
                    navigator.replace(Route.Game(GameMode.Table(it.setup, it.seed)))
                }
            SetupEvent.BackClicked -> navigator.back()
        }
    }

    private fun toUiState(p: Progress): SetupUiState {
        val setup = FreeTable.normalize(if (duo) p.duo else p.solo)
        return SetupUiState(
            setup = setup,
            canResume = p.table?.setup?.duo == duo,
            wins = p.tableWins,
            played = p.tablePlayed,
        )
    }
}
