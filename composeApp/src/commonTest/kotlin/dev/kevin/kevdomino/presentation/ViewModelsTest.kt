package dev.kevin.kevdomino.presentation

import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.campaign.Feature
import dev.kevin.kevdomino.domain.model.DailyProgress
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Format
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Progress
import dev.kevin.kevdomino.domain.model.SavedTable
import dev.kevin.kevdomino.domain.model.TableSetup
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.domain.repository.Calendar
import dev.kevin.kevdomino.domain.session.SavedRun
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
import dev.kevin.kevdomino.game.GameEvent
import dev.kevin.kevdomino.game.GameMode
import dev.kevin.kevdomino.game.GameStore
import dev.kevin.kevdomino.game.Overlay
import dev.kevin.kevdomino.presentation.album.AlbumViewModel
import dev.kevin.kevdomino.presentation.feedback.Sounds
import dev.kevin.kevdomino.presentation.game.GameViewModel
import dev.kevin.kevdomino.presentation.home.HomeEvent
import dev.kevin.kevdomino.presentation.home.HomeViewModel
import dev.kevin.kevdomino.presentation.navigation.AppNavigator
import dev.kevin.kevdomino.presentation.navigation.Route
import dev.kevin.kevdomino.presentation.settings.SettingsEvent
import dev.kevin.kevdomino.presentation.settings.SettingsViewModel
import dev.kevin.kevdomino.presentation.setup.SetupEvent
import dev.kevin.kevdomino.presentation.setup.SetupViewModel
import dev.kevin.kevdomino.scene.Timing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ViewModelsTest {
    private val day = 20_000L
    private val calendar = Calendar { day }
    private val navigator = AppNavigator()
    private val config = AppConfig(fast = true, version = "1.2.3")
    private val seeds = NewSeedUseCase { 4_242L }

    private fun home(repo: FakeProgressRepository) = HomeViewModel(ObserveProgressUseCase(repo), TodayUseCase(calendar), navigator, config)

    private fun game(
        repo: FakeProgressRepository,
        mode: GameMode,
        sounds: RecordingSounds = RecordingSounds(),
    ): GameViewModel {
        val feedback = feedbackFor(repo, sounds)
        val clock = GameClock()
        val store =
            GameStore(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                SaveTableUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                RecordTableUseCase(repo),
            )
        return GameViewModel(mode, GameDeps(store, feedback, Timing.INSTANT, clock::now), navigator, feedback, clock, seeds)
    }

    private fun setup(
        repo: FakeProgressRepository,
        duo: Boolean,
    ) = SetupViewModel(duo, ObserveProgressUseCase(repo), SaveSetupUseCase(repo), seeds, navigator)

    @Test
    fun `l'accueil d'un nouveau joueur propose le defi 1 - annonce la bouderie et ferme le defi du jour`() =
        withMain {
            val vm = home(FakeProgressRepository())
            val s = vm.state.value
            assertEquals(1, s.level)
            assertEquals(0, s.stage)
            assertFalse(s.inProgress)
            assertFalse(s.dailyOpen)
            assertEquals(Campaign.STAGE, s.toDaily)
            assertEquals(Feature.BOUDE, s.nextFeature)
            assertEquals(Campaign.STAGE, s.toChest)
            assertEquals("1.2.3", s.version)
            vm.onEvent(HomeEvent.DailyClicked)
            assertEquals(Route.Home, navigator.current)
            vm.onEvent(HomeEvent.PlayClicked)
            assertEquals(Route.Game(GameMode.Challenge(1)), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.FreeClicked)
            assertEquals(Route.Setup(duo = false), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.DuoClicked)
            assertEquals(Route.Setup(duo = true), navigator.current)
        }

    @Test
    fun `l'accueil suit la progression - partie en cours - etoiles - coffre - nouveaute qui vient et serie`() =
        withMain {
            val repo =
                FakeProgressRepository(
                    Progress(
                        level = 14,
                        stars = List(13) { 2 },
                        run = SavedRun(listOf(1)),
                        daily = DailyProgress(lastWin = day - 1, streak = 4, bestStreak = 6),
                    ),
                )
            val vm = home(repo)
            val s = vm.state.value
            assertEquals(14, s.level)
            assertEquals(1, s.stage)
            assertTrue(s.inProgress)
            assertEquals(26, s.stars)
            assertEquals(7, s.toChest)
            assertEquals(Feature.POINTS, s.nextFeature)
            assertTrue(s.dailyOpen)
            assertEquals(0, s.toDaily)
            assertFalse(s.dailyDone)
            assertEquals(4, s.streak)
            vm.onEvent(HomeEvent.DailyClicked)
            assertEquals(Route.Game(GameMode.Daily(day)), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.AlbumClicked)
            assertEquals(Route.Album, navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.SettingsClicked)
            assertEquals(Route.Settings, navigator.current)
        }

    @Test
    fun `une serie interrompue retombe a zero et le defi du jour gagne se ferme`() =
        withMain {
            val broken = home(FakeProgressRepository(Progress(level = 12, daily = DailyProgress(lastWin = day - 3, streak = 5))))
            assertEquals(0, broken.state.value.streak)
            val done = home(FakeProgressRepository(Progress(level = 12, daily = DailyProgress(lastWin = day, streak = 5))))
            assertTrue(done.state.value.dailyDone)
            assertEquals(5, done.state.value.streak)
        }

    @Test
    fun `les reglages s'ecrivent tout de suite et l'effacement demande deux touchers`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 8, stars = List(7) { 3 }))
            navigator.open(Route.Settings)
            val vm =
                SettingsViewModel(ObserveProgressUseCase(repo), UpdateSettingsUseCase(repo), ResetProgressUseCase(repo), navigator, config)
            vm.onEvent(SettingsEvent.MusicChanged(0.2f))
            vm.onEvent(SettingsEvent.SfxChanged(7f))
            vm.onEvent(SettingsEvent.HapticsToggled)
            assertEquals(0.2f, vm.state.value.music)
            assertEquals(1f, vm.state.value.sfx)
            assertFalse(vm.state.value.haptics)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertTrue(vm.state.value.isResetArmed)
            assertEquals(8, repo.progress.value.level)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertFalse(vm.state.value.isResetArmed)
            assertEquals(1, repo.progress.value.level)
            assertFalse(repo.progress.value.settings.haptics)
            vm.onEvent(SettingsEvent.BackClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `le carnet tamponne les etapes finies - ouvre les nappes gagnees et compte les parties libres`() =
        withMain {
            val repo =
                FakeProgressRepository(
                    Progress(level = 14, stars = List(13) { 3 }, daily = DailyProgress(bestStreak = 6), tableWins = 2, tablePlayed = 5),
                )
            navigator.open(Route.Album)
            val vm = AlbumViewModel(ObserveProgressUseCase(repo), ChooseClothUseCase(repo), navigator)
            val s = vm.state.value
            assertEquals(Campaign.STAGES, s.stages.size)
            assertTrue(s.stages[0].stamped)
            assertEquals(30, s.stages[0].stars)
            assertEquals(3, s.stages[1].won)
            assertTrue(s.stages[1].current)
            assertFalse(s.stages[1].stamped)
            assertEquals(0, s.stages[2].won)
            assertEquals(39, s.stars)
            assertEquals(6, s.bestStreak)
            assertEquals(0, s.beyond)
            assertEquals(2, s.clothsOpen)
            assertEquals(2 to 5, s.tableWins to s.tablePlayed)
            assertTrue(vm.onClothChosen(1))
            assertEquals(1, vm.state.value.cloth)
            vm.onClothChosen(5)
            assertEquals(1, vm.state.value.cloth)
            vm.onBack()
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `apres la campagne le carnet compte les defis en plus`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 64, stars = List(63) { 1 }))
            val s = AlbumViewModel(ObserveProgressUseCase(repo), ChooseClothUseCase(repo), navigator).state.value
            assertTrue(s.stages.all { it.stamped && !it.current })
            assertEquals(3, s.beyond)
            assertEquals(Campaign.STAGES + 1, s.clothsOpen)
        }

    @Test
    fun `gagner le defi 1 en posant le 3-5 - puis suivant ouvre le defi 2 a la place`() =
        withMain {
            val repo = FakeProgressRepository()
            val sounds = RecordingSounds()
            navigator.open(Route.Game(GameMode.Challenge(1)))
            val vm = game(repo, GameMode.Challenge(1), sounds)
            assertTrue(vm.now() >= 0)
            assertEquals(0, vm.cloth)
            vm.onEvent(GameEvent.TileTapped(Tile.of(3, 5)))
            val won = assertIs<Overlay.Won>(vm.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(2, repo.progress.value.level)
            vm.starShown(0)
            vm.chestShown()
            assertEquals(listOf(Sounds.star(0), Sounds.CHEST), sounds.played.takeLast(2))
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(listOf(Route.Home, Route.Game(GameMode.Challenge(2))), navigator.entries.value.map { it.route })
        }

    @Test
    fun `le retour systeme ouvre la pause puis la referme et quitte une partie finie`() =
        withMain {
            val repo = FakeProgressRepository()
            navigator.open(Route.Game(GameMode.Challenge(1)))
            val vm = game(repo, GameMode.Challenge(1))
            vm.onBack()
            assertEquals(Overlay.Pause, vm.state.value.overlay)
            vm.onBack()
            assertEquals(Overlay.None, vm.state.value.overlay)
            vm.onEvent(GameEvent.TileTapped(Tile.of(3, 5)))
            vm.onBack()
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `un domino qui va des deux cotes attend son bout - puis se pose`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 31))
            val vm = game(repo, GameMode.Challenge(31))
            vm.onEvent(GameEvent.TileTapped(Tile.of(5, 6)))
            assertEquals(Tile.of(5, 6), vm.state.value.selected)
            assertEquals(2, vm.state.value.choices.size)
            vm.onEvent(GameEvent.EndTapped(End.RIGHT))
            assertEquals(null, vm.state.value.selected)
            assertFalse(Tile.of(5, 6) in vm.state.value.match.round.hands[0])
        }

    @Test
    fun `accueil depuis la pause et suite du defi du jour ramenent a l'accueil`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 12))
            navigator.open(Route.Game(GameMode.Daily(day)))
            val vm = game(repo, GameMode.Daily(day))
            vm.onEvent(GameEvent.PauseClicked)
            vm.onEvent(GameEvent.HomeClicked)
            assertEquals(Route.Home, navigator.current)
            navigator.open(Route.Game(GameMode.Daily(day)))
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `la partie libre se regle - se distribue et se reprend`() =
        withMain {
            val repo = FakeProgressRepository()
            navigator.open(Route.Setup(duo = false))
            val vm = setup(repo, duo = false)
            assertEquals(listOf(Opponent.SEKOU), vm.state.value.setup.opponents)
            vm.onEvent(SetupEvent.OpponentToggled(Opponent.BINTOU))
            assertEquals(listOf(Opponent.BINTOU), vm.state.value.setup.opponents)
            vm.onEvent(SetupEvent.FormatChosen(Format.TEAMS))
            vm.onEvent(SetupEvent.PartnerChosen(Opponent.ADJOA))
            vm.onEvent(SetupEvent.TargetChosen(50))
            val s = vm.state.value.setup
            assertEquals(Format.TEAMS, s.format)
            assertEquals(2, s.opponents.size)
            assertEquals(Opponent.ADJOA, s.partner)
            assertFalse(Opponent.ADJOA in s.opponents)
            assertEquals(50, s.target)
            assertEquals(s, repo.progress.value.solo)
            assertFalse(vm.state.value.canResume)
            vm.onEvent(SetupEvent.ResumeClicked)
            assertEquals(Route.Setup(duo = false), navigator.current)
            vm.onEvent(SetupEvent.PlayClicked)
            assertEquals(Route.Game(GameMode.Table(s, 4_242L)), navigator.current)
            repo.update { it.copy(table = SavedTable(s, 77L, SavedRun(listOf(3)))) }
            navigator.home()
            navigator.open(Route.Setup(duo = false))
            assertTrue(vm.state.value.canResume)
            vm.onEvent(SetupEvent.ResumeClicked)
            assertEquals(Route.Game(GameMode.Table(s, 77L)), navigator.current)
            vm.onEvent(SetupEvent.BackClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `a deux - la table n'a pas besoin d'adversaire et la partie libre finie ramene a l'accueil`() =
        withMain {
            val repo = FakeProgressRepository()
            val vm = setup(repo, duo = true)
            assertTrue(vm.state.value.setup.duo)
            assertEquals(emptyList<Opponent>(), vm.state.value.setup.opponents)
            vm.onEvent(SetupEvent.OpponentToggled(Opponent.BINTOU))
            assertEquals(emptyList<Opponent>(), repo.progress.value.duo.opponents)
            vm.onEvent(SetupEvent.FormatChosen(Format.TEAMS))
            assertEquals(2, repo.progress.value.duo.opponents.size)
            val table = game(repo, GameMode.Table(TableSetup.DUO, 9L))
            assertEquals(2, table.state.value.match.config.players)
            navigator.open(Route.Game(GameMode.Table(TableSetup.DUO, 9L)))
            table.onEvent(GameEvent.NextClicked)
            assertEquals(Route.Home, navigator.current)
        }
}
