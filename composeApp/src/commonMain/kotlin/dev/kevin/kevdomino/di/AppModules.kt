package dev.kevin.kevdomino.di

import dev.kevin.kevdomino.data.repository.ProgressRepositoryImpl
import dev.kevin.kevdomino.data.time.SystemCalendar
import dev.kevin.kevdomino.data.time.SystemWallClock
import dev.kevin.kevdomino.domain.repository.Calendar
import dev.kevin.kevdomino.domain.repository.ProgressRepository
import dev.kevin.kevdomino.domain.repository.WallClock
import dev.kevin.kevdomino.domain.usecase.ChooseClothUseCase
import dev.kevin.kevdomino.domain.usecase.NewSeedUseCase
import dev.kevin.kevdomino.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevdomino.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevdomino.domain.usecase.RecordTableUseCase
import dev.kevin.kevdomino.domain.usecase.RecordWinUseCase
import dev.kevin.kevdomino.domain.usecase.ResetProgressUseCase
import dev.kevin.kevdomino.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevdomino.domain.usecase.SaveRunUseCase
import dev.kevin.kevdomino.domain.usecase.SaveSetupUseCase
import dev.kevin.kevdomino.domain.usecase.SaveTableUseCase
import dev.kevin.kevdomino.domain.usecase.TodayUseCase
import dev.kevin.kevdomino.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevdomino.game.GameDeps
import dev.kevin.kevdomino.game.GameMode
import dev.kevin.kevdomino.game.GameStore
import dev.kevin.kevdomino.presentation.AppConfig
import dev.kevin.kevdomino.presentation.AppController
import dev.kevin.kevdomino.presentation.GameClock
import dev.kevin.kevdomino.presentation.album.AlbumViewModel
import dev.kevin.kevdomino.presentation.feedback.GameFeedback
import dev.kevin.kevdomino.presentation.game.GameViewModel
import dev.kevin.kevdomino.presentation.home.HomeViewModel
import dev.kevin.kevdomino.presentation.navigation.AppNavigator
import dev.kevin.kevdomino.presentation.settings.SettingsViewModel
import dev.kevin.kevdomino.presentation.setup.SetupViewModel
import dev.kevin.kevdomino.scene.Timing
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Services du système fournis par la plateforme (stockage, vibrations, sons) et réglages de lancement. */
fun platformModule(
    services: PlatformServices,
    config: AppConfig,
): Module =
    module {
        single { services }
        single { services.store }
        single { LanguagePreference(services.store) }
        single { services.haptics }
        single { services.sounds }
        single { config }
    }

val dataModule: Module =
    module {
        single<ProgressRepository> { ProgressRepositoryImpl(get()) }
        single<Calendar> { SystemCalendar() }
        single<WallClock> { SystemWallClock() }
    }

val domainModule: Module =
    module {
        factory { ObserveProgressUseCase(get()) }
        factory { SaveRunUseCase(get()) }
        factory { SaveDailyRunUseCase(get()) }
        factory { SaveTableUseCase(get()) }
        factory { RecordWinUseCase(get()) }
        factory { RecordDailyWinUseCase(get()) }
        factory { RecordTableUseCase(get()) }
        factory { SaveSetupUseCase(get()) }
        factory { ChooseClothUseCase(get()) }
        factory { NewSeedUseCase(get()) }
        factory { UpdateSettingsUseCase(get()) }
        factory { ResetProgressUseCase(get()) }
        factory { TodayUseCase(get()) }
    }

val presentationModule: Module =
    module {
        single { AppNavigator() }
        single { GameClock() }
        single {
            val progress = get<ObserveProgressUseCase>()
            GameFeedback(get(), get()) { progress().value.settings }
        }
        single { AppController(get(), get(), get()) }
        factory {
            val clock = get<GameClock>()
            GameDeps(
                store =
                    GameStore(
                        observeProgress = get(),
                        saveRun = get(),
                        saveDailyRun = get(),
                        saveTable = get(),
                        recordWin = get(),
                        recordDailyWin = get(),
                        recordTable = get(),
                    ),
                feedback = get<GameFeedback>(),
                timing = if (get<AppConfig>().fast) Timing.INSTANT else Timing(),
                clock = clock::now,
            )
        }
        viewModel { HomeViewModel(get(), get(), get(), get()) }
        viewModel { SettingsViewModel(get(), get(), get(), get(), get()) }
        viewModel { AlbumViewModel(get(), get(), get()) }
        viewModel { (duo: Boolean) -> SetupViewModel(duo, get(), get(), get(), get()) }
        viewModel { (mode: GameMode) -> GameViewModel(mode, get(), get(), get(), get(), get()) }
    }

/** Tous les modules de l'appli. */
fun appModules(
    services: PlatformServices,
    config: AppConfig,
): List<Module> = listOf(platformModule(services, config), dataModule, domainModule, presentationModule)
