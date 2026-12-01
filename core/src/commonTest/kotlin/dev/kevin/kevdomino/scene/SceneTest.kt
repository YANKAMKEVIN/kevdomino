package dev.kevin.kevdomino.scene

import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Outcome
import dev.kevin.kevdomino.domain.rules.Rules
import dev.kevin.kevdomino.done
import dev.kevin.kevdomino.play
import dev.kevin.kevdomino.rigged
import dev.kevin.kevdomino.t
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SceneTest {
    private val timing = Timing(playMs = 100, dealMs = 50, dealGapMs = 10, burstMs = 200, thinkMs = 0, shakeMs = 40)

    @Test
    fun unDominoPoseVoleDeLaMainALaChaine() {
        val start = rigged(listOf(listOf(t(1, 2), t(6, 6)), listOf(t(3, 4), t(5, 5))))
        val scene = TableScene(timing)
        val outcome = start.done(Action.Play(t(6, 6), End.RIGHT))
        val cues = scene.apply(start, outcome.state, outcome.events, 1000, 0)
        assertEquals(listOf(CueKind.DOUBLE), cues.map { it.kind })
        val flight = scene.flying(1050).single()
        assertEquals(Spot.Hand(0, 1), flight.flight.from)
        assertEquals(Spot.Board(t(6, 6).id), flight.flight.to)
        assertEquals(0.5f, flight.progress)
        assertTrue(t(6, 6) in scene.inFlight(1050))
        assertTrue(scene.animating(1050))
        assertFalse(scene.animating(1100))
        assertTrue(scene.flying(1100).isEmpty())
        assertEquals(1100, scene.busyUntil)
    }

    @Test
    fun lesCoupsSEnchainentSansSeChevaucher() {
        val start = rigged(listOf(listOf(t(1, 2), t(6, 6)), listOf(t(6, 4), t(5, 5))))
        val scene = TableScene(timing)
        val first = start.done(play(6, 6, End.RIGHT))
        scene.apply(start, first.state, first.events, 0, 0)
        val second = first.state.done(play(6, 4, End.RIGHT))
        val cues = scene.apply(first.state, second.state, second.events, 10, 0)
        assertEquals(100, cues.single().at)
        assertEquals(CueKind.PLAY, cues.single().kind)
    }

    @Test
    fun bouderFaitUneBulleEtFinirFaitUnEclat() {
        val start = rigged(listOf(listOf(t(6, 6)), listOf(t(0, 1), t(0, 2))), line = listOf(t(5, 6)))
        val scene = TableScene(timing)
        val won = start.done(play(6, 6, End.RIGHT))
        val cues = scene.apply(start, won.state, won.events, 0, 0)
        assertTrue(CueKind.DOMINO in cues.map { it.kind })
        val kinds = scene.bursts(150).map { it.burst.kind }
        assertTrue(BurstKind.DOMINO in kinds && BurstKind.POINTS in kinds)
        val points = scene.bursts(150).first { it.burst.kind == BurstKind.POINTS }
        assertEquals(3, points.burst.amount)

        val passing = rigged(listOf(listOf(t(0, 1)), listOf(t(6, 6), t(2, 2))), line = listOf(t(5, 6)))
        val passed = passing.done(Action.Pass)
        val scene2 = TableScene(timing)
        assertEquals(listOf(CueKind.PASS), scene2.apply(passing, passed.state, passed.events, 0, 0).map { it.kind })
        assertEquals(
            BurstKind.PASS,
            scene2
                .bursts(10)
                .single()
                .burst.kind,
        )
    }

    @Test
    fun uneNouvelleMancheSeDistribue() {
        val start = rigged(listOf(listOf(t(6, 6)), listOf(t(0, 1), t(0, 2))), line = listOf(t(5, 6)), target = 100)
        val won = start.done(play(6, 6, End.RIGHT))
        val next = Rules.nextRound(won.state)
        val outcome = next as Outcome.Done
        val scene = TableScene(timing)
        val cues = scene.apply(won.state, outcome.state, outcome.events, 0, 0)
        assertTrue(CueKind.DEAL in cues.map { it.kind })
        assertTrue(scene.flying(5).isNotEmpty())
        assertTrue(scene.flying(5).all { it.flight.from == Spot.Stock })
        scene.reset()
        assertTrue(scene.flying(5).isEmpty())
        assertFalse(scene.animating(5))
    }

    @Test
    fun unRefusFaitTremblerLeDomino() {
        val scene = TableScene(timing)
        scene.shake(t(1, 2), 100)
        assertTrue(scene.shaking(t(1, 2), 120) in 0f..1f)
        assertEquals(-1f, scene.shaking(t(1, 3), 120))
        assertEquals(-1f, scene.shaking(t(1, 2), 200))
        assertTrue(scene.animating(120))
    }

    @Test
    fun enModeRapideToutEstInstantane() {
        val start = rigged(listOf(listOf(t(1, 2), t(6, 6)), listOf(t(3, 4), t(5, 5))))
        val scene = TableScene(Timing.INSTANT)
        val outcome = start.done(play(6, 6, End.RIGHT))
        scene.apply(start, outcome.state, outcome.events, 0, 0)
        assertFalse(scene.animating(0))
        assertEquals(listOf(t(0, 6), t(1, 2), t(2, 3)), HandOrder.of(listOf(t(2, 3), t(0, 6), t(1, 2))))
    }
}
