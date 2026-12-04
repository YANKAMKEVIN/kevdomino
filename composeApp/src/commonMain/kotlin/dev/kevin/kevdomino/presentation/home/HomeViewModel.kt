package dev.kevin.kevdomino.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.campaign.Daily
import dev.kevin.kevdomino.domain.campaign.Feature
import dev.kevin.kevdomino.domain.model.Progress
import dev.kevin.kevdomino.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevdomino.domain.usecase.TodayUseCase
import dev.kevin.kevdomino.game.GameMode
import dev.kevin.kevdomino.presentation.AppConfig
import dev.kevin.kevdomino.presentation.navigation.AppNavigator
import dev.kevin.kevdomino.presentation.navigation.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private const val DAILY_FROM_START = Campaign.STAGE

data class HomeUiState(
    /** Prochain défi de la campagne. */
    val level: Int = 1,
    /** Étape (0..5) de ce défi. */
    val stage: Int = 0,
    /** Une partie est en cours sur ce défi. */
    val inProgress: Boolean = false,
    val stars: Int = 0,
    /** Défis restants avant le prochain coffre. */
    val toChest: Int = Campaign.STAGE,
    /** La prochaine nouveauté, annoncée à l'avance (le défi qui l'apporte se calcule). */
    val nextFeature: Feature? = Feature.BOUDE,
    /** Le défi du jour s'ouvre une fois la première étape gagnée. */
    val dailyOpen: Boolean = false,
    /** Défis à gagner encore avant que le défi du jour ne s'ouvre (0 quand il est ouvert). */
    val toDaily: Int = DAILY_FROM_START,
    val dailyDone: Boolean = false,
    val streak: Int = 0,
    val version: String = "",
)

sealed interface HomeEvent {
    data object PlayClicked : HomeEvent

    data object DailyClicked : HomeEvent

    data object FreeClicked : HomeEvent

    data object DuoClicked : HomeEvent

    data object AlbumClicked : HomeEvent

    data object SettingsClicked : HomeEvent
}

class HomeViewModel(
    observeProgress: ObserveProgressUseCase,
    private val today: TodayUseCase,
    private val navigator: AppNavigator,
    private val config: AppConfig,
) : ViewModel() {
    private val progress = observeProgress()

    val state: StateFlow<HomeUiState> =
        progress
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(progress.value))

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.PlayClicked -> navigator.open(Route.Game(GameMode.Challenge(progress.value.level)))
            HomeEvent.DailyClicked -> if (state.value.dailyOpen) navigator.open(Route.Game(GameMode.Daily(today())))
            HomeEvent.FreeClicked -> navigator.open(Route.Setup(duo = false))
            HomeEvent.DuoClicked -> navigator.open(Route.Setup(duo = true))
            HomeEvent.AlbumClicked -> navigator.open(Route.Album)
            HomeEvent.SettingsClicked -> navigator.open(Route.Settings)
        }
    }

    private fun toUiState(p: Progress): HomeUiState {
        val day = today()
        return HomeUiState(
            level = p.level,
            stage = Campaign.stage(p.level),
            inProgress = p.run != null,
            stars = p.totalStars,
            toChest = Campaign.toNextChest(p.won),
            nextFeature = Campaign.upcoming(p.level),
            dailyOpen = p.won >= DAILY_FROM,
            toDaily = (DAILY_FROM - p.won).coerceAtLeast(0),
            dailyDone = p.daily.lastWin == day,
            streak = Daily.liveStreak(day, p.daily.lastWin, p.daily.streak),
            version = config.version,
        )
    }

    companion object {
        /** Le défi du jour s'ouvre après ce nombre de défis gagnés (la première étape). */
        const val DAILY_FROM = Campaign.STAGE
    }
}
