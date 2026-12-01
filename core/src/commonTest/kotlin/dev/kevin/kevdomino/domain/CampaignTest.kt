package dev.kevin.kevdomino.domain

import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.campaign.Daily
import dev.kevin.kevdomino.domain.campaign.Difficulty
import dev.kevin.kevdomino.domain.campaign.Feature
import dev.kevin.kevdomino.domain.campaign.FreeTable
import dev.kevin.kevdomino.domain.campaign.Tutorials
import dev.kevin.kevdomino.domain.campaign.Verifier
import dev.kevin.kevdomino.domain.model.Format
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Outcome
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.TableSetup
import dev.kevin.kevdomino.domain.session.Match
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    @Test
    fun `chaque manche arrangee se gagne exactement avec les gestes que montre la main fantome`() {
        Tutorials.BY_NUMBER.forEach { (number, tutorial) ->
            val match = Match(Campaign.challenge(number).config)
            tutorial.script.forEach { action ->
                assertTrue(match.isHumanTurn, "défi $number : pas mon tour avant $action")
                assertIs<Outcome.Done>(match.human(action), "défi $number : $action refusé")
                while (match.botStep() != null) Unit
            }
            assertTrue(match.isOver, "défi $number : la partie n'est pas finie")
            assertEquals(0, match.state.winner, "défi $number")
        }
        assertEquals(
            1,
            Tutorials.BY_NUMBER
                .getValue(1)
                .script.size,
        )
    }

    @Test
    fun `les 60 defis se gagnent en jouant bien`() {
        for (number in 1..Campaign.LEVELS) {
            if (number in Tutorials.BY_NUMBER) continue
            assertTrue(Verifier.humanWins(Campaign.challenge(number).config), "défi $number")
        }
    }

    @Test
    fun `la courbe de difficulte est tenue`() {
        for (number in listOf(3, 15, 25, 40, 45, 60)) {
            assertTrue(Difficulty.fits(number, Campaign.challenge(number).config.seed), "défi $number")
        }
        assertTrue(Difficulty.winners(Campaign.challenge(4).config) >= Difficulty.winners(Campaign.challenge(60).config))
    }

    @Test
    fun `six etapes - chacune apporte une nouveaute annoncee a l'avance`() {
        assertEquals(6, Campaign.STAGES)
        assertEquals(0, Campaign.stage(1))
        assertEquals(5, Campaign.stage(200))
        assertEquals(Format.DUEL, Campaign.format(30))
        assertEquals(Format.TEAMS, Campaign.format(41))
        assertEquals(0, Campaign.target(5))
        assertEquals(100, Campaign.target(35))
        Feature.entries.forEach { assertEquals(it, Campaign.newFeatureAt(Campaign.introducedAt(it))) }
        assertEquals(Feature.BOUDE, Campaign.upcoming(1))
        assertEquals(Feature.TEAMS, Campaign.upcoming(31))
        assertNull(Campaign.upcoming(51))
        assertFalse(Campaign.isHard(5))
        assertTrue(Campaign.isHard(15))
        assertTrue(Campaign.isHard(10))
        assertFalse(Campaign.isHard(7))
        assertTrue(Campaign.isHard(61))
        assertEquals(10, Campaign.toNextChest(0))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(6, Campaign.chests(500))
        assertFailsWith<IllegalArgumentException> { Campaign.challenge(0) }
        assertEquals(4, Campaign.challenge(45).config.players)
        assertEquals(Seat.Human(), Campaign.challenge(45).config.seats[0])
    }

    @Test
    fun `apres le tournoi - des defis sans fin et gagnables`() {
        val challenge = Campaign.challenge(61)
        assertNull(challenge.tutorial)
        assertTrue(Verifier.humanWins(challenge.config))
        assertEquals(challenge, Campaign.challenge(61))
    }

    @Test
    fun `le defi du jour est le meme pour tous - et gagnable`() {
        assertEquals(Daily.config(20_000), Daily.config(20_000))
        assertTrue(Verifier.humanWins(Daily.config(20_000)))
        assertEquals(4, Daily.config(1).players)
        assertEquals(3, Daily.nextStreak(10, 9, 2))
        assertEquals(2, Daily.nextStreak(9, 9, 2))
        assertEquals(1, Daily.nextStreak(12, 9, 2))
        assertEquals(2, Daily.liveStreak(10, 9, 2))
        assertEquals(0, Daily.liveStreak(12, 9, 2))
    }

    @Test
    fun `la partie libre se regle et reste valide`() {
        val duel = FreeTable.normalize(TableSetup(opponents = emptyList()))
        assertEquals(listOf(Opponent.SEKOU), duel.opponents)
        assertEquals(listOf(Opponent.ADJOA), FreeTable.toggle(duel, Opponent.ADJOA).opponents)
        val four = FreeTable.format(TableSetup(), Format.TEAMS)
        assertEquals(2, four.opponents.size)
        assertFalse(four.partner in four.opponents)
        val swapped = FreeTable.toggle(four, four.partner)
        assertFalse(swapped.partner in swapped.opponents)
        assertEquals(2, swapped.opponents.size)
        val partner = FreeTable.partner(four, four.opponents.first())
        assertFalse(partner.partner in partner.opponents)
        assertEquals(four, FreeTable.toggle(four, four.opponents.first()))
        assertEquals(100, FreeTable.normalize(TableSetup(target = 37)).target)
        val seats = FreeTable.config(four, 3).seats
        assertEquals(Seat.Bot(four.partner), seats[2])
        val duo = FreeTable.config(TableSetup.DUO, 3).seats
        assertEquals(listOf(Seat.Human(0), Seat.Human(1)), duo)
        val duoFour = FreeTable.config(TableSetup.DUO.copy(format = Format.TEAMS), 3).seats
        assertEquals(Seat.Human(1), duoFour[2])
        assertEquals(TableSetup.DUO, FreeTable.toggle(TableSetup.DUO, Opponent.ADJOA))
        assertEquals(42L, FreeTable.freshSeed(-42))
        assertEquals(1, FreeTable.clothsOpen(0))
        assertEquals(FreeTable.CLOTHS, FreeTable.clothsOpen(1_000))
    }
}
