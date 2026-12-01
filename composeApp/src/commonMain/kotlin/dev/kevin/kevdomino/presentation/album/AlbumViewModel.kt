package dev.kevin.kevdomino.presentation.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.campaign.FreeTable
import dev.kevin.kevdomino.domain.model.Progress
import dev.kevin.kevdomino.domain.usecase.ChooseClothUseCase
import dev.kevin.kevdomino.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevdomino.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Une étape du carnet. */
data class StageCard(
    val index: Int,
    /** Défis gagnés dans cette étape (0..10). */
    val won: Int,
    val stars: Int,
    /** Tampon obtenu : les dix défis sont gagnés (et le coffre ouvert). */
    val stamped: Boolean,
    /** Étape en cours. */
    val current: Boolean,
)

data class AlbumUiState(
    val stages: List<StageCard> = emptyList(),
    val stars: Int = 0,
    val bestStreak: Int = 0,
    /** Défis gagnés au-delà de la campagne. */
    val beyond: Int = 0,
    /** Nappes ouvertes par les coffres, et celle choisie. */
    val clothsOpen: Int = 1,
    val cloth: Int = 0,
    val tableWins: Int = 0,
    val tablePlayed: Int = 0,
)

class AlbumViewModel(
    observeProgress: ObserveProgressUseCase,
    private val chooseCloth: ChooseClothUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val progress = observeProgress()

    val state: StateFlow<AlbumUiState> =
        progress
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(progress.value))

    fun onBack() = navigator.back()

    fun onClothChosen(index: Int) = chooseCloth(index)

    private fun toUiState(p: Progress): AlbumUiState {
        val stages =
            (0 until Campaign.STAGES).map { i ->
                val from = i * Campaign.STAGE
                val won = (p.won - from).coerceIn(0, Campaign.STAGE)
                StageCard(
                    index = i,
                    won = won,
                    stars =
                        p.stars
                            .drop(from)
                            .take(Campaign.STAGE)
                            .sum(),
                    stamped = won == Campaign.STAGE,
                    current = Campaign.stage(p.level) == i && p.level <= Campaign.LEVELS,
                )
            }
        return AlbumUiState(
            stages = stages,
            stars = p.totalStars,
            bestStreak = p.daily.bestStreak,
            beyond = (p.won - Campaign.LEVELS).coerceAtLeast(0),
            clothsOpen = FreeTable.clothsOpen(p.won),
            cloth = p.cloth,
            tableWins = p.tableWins,
            tablePlayed = p.tablePlayed,
        )
    }
}
