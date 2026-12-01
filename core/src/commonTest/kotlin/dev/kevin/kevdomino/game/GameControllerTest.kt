package dev.kevin.kevdomino.game

import dev.kevin.kevdomino.FakeProgressRepository
import dev.kevin.kevdomino.domain.ai.Brains
import dev.kevin.kevdomino.domain.ai.SeatView
import dev.kevin.kevdomino.domain.ai.Strategist
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.campaign.FreeTable
import dev.kevin.kevdomino.domain.campaign.Lesson
import dev.kevin.kevdomino.domain.campaign.Verifier
import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Format
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Progress
import dev.kevin.kevdomino.domain.model.Refusal
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.TableSetup
import dev.kevin.kevdomino.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevdomino.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevdomino.domain.usecase.RecordTableUseCase
import dev.kevin.kevdomino.domain.usecase.RecordWinUseCase
import dev.kevin.kevdomino.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevdomino.domain.usecase.SaveRunUseCase
import dev.kevin.kevdomino.domain.usecase.SaveTableUseCase
import dev.kevin.kevdomino.scene.CueKind
import dev.kevin.kevdomino.scene.Timing
import dev.kevin.kevdomino.t
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : TableFeedback {
    val log = ArrayList<String>()

    override fun cue(kind: CueKind) {
        log += kind.name.lowercase()
    }

    override fun refused() {
        log += "refused"
    }

    override fun hint() {
        log += "hint"
    }

    override fun turn() {
        log += "turn"
    }

    override fun win() {
        log += "win"
    }

    override fun lose() {
        log += "lose"
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val deps =
            GameDeps(
                GameStore(
                    ObserveProgressUseCase(repo),
                    SaveRunUseCase(repo),
                    SaveDailyRunUseCase(repo),
                    SaveTableUseCase(repo),
                    RecordWinUseCase(repo),
                    RecordDailyWinUseCase(repo),
                    RecordTableUseCase(repo),
                ),
                feedback,
                timing,
                clock = { currentTime },
            )
        return GameController(mode, deps, backgroundScope).also { settle() }
    }

    /** Laisse passer assez de temps pour toutes les animations et tous les coups des voisins. */
    private fun TestScope.settle() {
        advanceTimeBy(120_000)
        runCurrent()
    }

    private fun TestScope.send(
        c: GameController,
        vararg events: GameEvent,
    ) {
        events.forEach {
            c.onEvent(it)
            settle()
        }
    }

    /** Fait le geste [action] à l'écran : toucher le domino, puis le bout s'il faut choisir. */
    private fun TestScope.perform(
        c: GameController,
        action: Action,
    ) {
        when (action) {
            Action.Pass -> send(c, GameEvent.PassClicked)
            is Action.Play -> {
                send(c, GameEvent.TileTapped(action.tile))
                if (c.state.value.selected == action.tile) send(c, GameEvent.EndTapped(action.end))
            }
        }
    }

    /** Joue la partie jusqu'au bout avec [policy], en passant les manches et le téléphone. */
    private fun TestScope.playOut(
        c: GameController,
        policy: (SeatView) -> Action = { Strategist.choose(it, counting = true) },
    ) {
        var guard = 0
        while (c.state.value.overlay !is Overlay.Won && c.state.value.overlay !is Overlay.Lost && guard++ < 2_000) {
            val s = c.state.value
            when (s.overlay) {
                is Overlay.Handover -> send(c, GameEvent.HandoverConfirmed)
                is Overlay.RoundOver -> send(c, GameEvent.NextRoundClicked)
                else -> perform(c, policy(SeatView(s.match)))
            }
        }
    }

    @Test
    fun `le premier defi montre le domino a poser et se gagne en un geste`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Challenge(1), repo)
            val s = c.state.value
            assertEquals(Lesson.PLAY, s.lesson)
            assertTrue(s.myTurn)
            assertEquals(Pointer.AtTile(t(3, 5)), s.pointer)
            assertEquals(setOf(t(3, 5)), s.playable)
            send(c, GameEvent.TileTapped(t(3, 5)))
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(1, won.rounds)
            assertEquals(2, repo.progress.value.level)
            assertEquals(listOf(3), repo.progress.value.stars)
            assertNull(repo.progress.value.run)
            assertTrue("domino" in feedback.log && "win" in feedback.log)
        }

    @Test
    fun `un domino qui ne va pas est refuse et le bandeau dit pourquoi`() =
        runTest {
            val c = controller(GameMode.Challenge(2))
            send(c, GameEvent.TileTapped(t(6, 6)))
            val refused = assertNotNull(c.state.value.refused)
            assertEquals(Refusal.NO_MATCH, refused.reason)
            assertEquals(t(6, 6), refused.tile)
            assertTrue("refused" in feedback.log)
            send(c, GameEvent.PassClicked)
            assertEquals(
                Refusal.MUST_PLAY,
                c.state.value.refused
                    ?.reason,
            )
            send(c, GameEvent.TileTapped(t(1, 6)))
            assertNull(c.state.value.refused)
            assertEquals(Pointer.AtTile(t(6, 6)), c.state.value.pointer)
        }

    @Test
    fun `quand rien ne va - la main fantome montre le bouton bouder`() =
        runTest {
            val c = controller(GameMode.Challenge(11))
            assertTrue(c.state.value.mustPass)
            assertEquals(Pointer.AtPass, c.state.value.pointer)
            playOut(c)
            assertIs<Overlay.Won>(c.state.value.overlay)
        }

    @Test
    fun `un domino qui va aux deux bouts attend qu'on choisisse le bout`() =
        runTest {
            val c = controller(GameMode.Challenge(31))
            send(c, GameEvent.TileTapped(t(5, 6)))
            val s = c.state.value
            assertEquals(t(5, 6), s.selected)
            assertEquals(listOf(End.LEFT, End.RIGHT), s.choices)
            assertEquals(Pointer.AtEnd(End.RIGHT), s.pointer)
            // Toucher de nouveau le domino le repose dans la main.
            send(c, GameEvent.TileTapped(t(5, 6)))
            assertNull(c.state.value.selected)
            send(c, GameEvent.TileTapped(t(5, 6)), GameEvent.EndTapped(End.RIGHT))
            assertEquals(listOf(6, 6), c.state.value.match.round.line.ends)
            assertEquals(Pointer.AtPass, c.state.value.pointer)
            send(c, GameEvent.PassClicked)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(26, won.scores[0])
        }

    @Test
    fun `une partie en plusieurs manches ouvre le comptage puis distribue la suivante`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 22, stars = List(21) { 1 }))
            val c = controller(GameMode.Challenge(22), repo, Timing())
            var rounds = 0
            var guard = 0
            while (c.state.value.overlay !is Overlay.Won && c.state.value.overlay !is Overlay.Lost && guard++ < 2_000) {
                val s = c.state.value
                if (s.overlay is Overlay.RoundOver) {
                    val over = s.overlay as Overlay.RoundOver
                    assertEquals(++rounds, over.round)
                    assertTrue(over.after.sum() >= over.before.sum())
                    assertNotNull(repo.progress.value.run)
                    send(c, GameEvent.NextRoundClicked)
                    assertEquals(Overlay.None, c.state.value.overlay)
                    continue
                }
                perform(c, Strategist.choose(SeatView(s.match), counting = true))
            }
            assertIs<Overlay.Won>(c.state.value.overlay)
            assertTrue(rounds >= 1)
            assertTrue("deal" in feedback.log)
        }

    @Test
    fun `pause - indice - reprise apres fermeture et recommencer`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 3, stars = listOf(3, 3)))
            val c = controller(GameMode.Challenge(3), repo)
            send(c, GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            send(c, GameEvent.TileTapped(t(0, 0)), GameEvent.ResumeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            send(c, GameEvent.HintClicked)
            val hint = assertNotNull(c.state.value.hint)
            assertEquals(
                1,
                repo.progress.value.run
                    ?.hints,
            )
            perform(c, hint.action)
            val saved = assertNotNull(repo.progress.value.run)
            assertEquals(1, saved.actions.size)
            val again = controller(GameMode.Challenge(3), repo)
            assertEquals(c.state.value.match, again.state.value.match)
            send(again, GameEvent.RestartClicked)
            assertEquals(Campaign.challenge(3).config, again.state.value.match.config)
            assertNull(repo.progress.value.run)
            playOut(again)
            assertIs<Overlay.Won>(again.state.value.overlay)
        }

    @Test
    fun `une defaite explique la regle et la meme partie se rejoue`() =
        runTest {
            val setup = TableSetup(opponents = listOf(Opponent.ADJOA), target = 0)
            val seed = (1L..200L).first { Verifier.winner(FreeTable.config(setup, it), Opponent.SEKOU) == 1 }
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Table(setup, seed), repo)
            playOut(c) { Brains.decide(it.match, Opponent.SEKOU) }
            val lost = assertIs<Overlay.Lost>(c.state.value.overlay)
            assertEquals(Seat.Bot(Opponent.ADJOA), lost.winner)
            assertEquals(seed, lost.seed)
            assertEquals(1, repo.progress.value.tablePlayed)
            assertEquals(0, repo.progress.value.tableWins)
            assertTrue("lose" in feedback.log)
            send(c, GameEvent.RestartClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
        }

    @Test
    fun `a deux sur le meme ecran - on se passe le telephone`() =
        runTest {
            val repo = FakeProgressRepository()
            val mode = GameMode.Table(TableSetup.DUO.copy(target = 0), 17)
            val c = controller(mode, repo)
            var handovers = 0
            var guard = 0
            while (c.state.value.overlay !is Overlay.Won && guard++ < 500) {
                val s = c.state.value
                when (s.overlay) {
                    is Overlay.Handover -> {
                        handovers++
                        send(c, GameEvent.HandoverConfirmed)
                        assertEquals(c.state.value.viewer, c.state.value.match.round.turn)
                    }
                    is Overlay.RoundOver -> send(c, GameEvent.NextRoundClicked)
                    else -> perform(c, Strategist.choose(SeatView(s.match), counting = true))
                }
            }
            assertTrue(handovers > 0)
            assertIs<Overlay.Won>(c.state.value.overlay)
            assertNull(repo.progress.value.table)
            assertEquals(0, repo.progress.value.tablePlayed)
        }

    @Test
    fun `a quatre par equipes - la partie libre se gagne et se compte`() =
        runTest {
            val setup = FreeTable.format(TableSetup(target = 0), Format.TEAMS)
            val seed = (1L..200L).first { Verifier.humanWins(FreeTable.config(setup, it)) }
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Table(setup, seed), repo)
            assertEquals(4, c.state.value.match.config.players)
            playOut(c)
            assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(1, repo.progress.value.tableWins)
        }

    @Test
    fun `le defi du jour gagne fait naitre la serie`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Daily(20_000), repo)
            playOut(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(1, won.streak)
            assertEquals(20_000, repo.progress.value.daily.lastWin)
        }
}
