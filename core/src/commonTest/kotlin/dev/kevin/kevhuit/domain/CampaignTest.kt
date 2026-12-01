package dev.kevin.kevhuit.domain

import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.campaign.Daily
import dev.kevin.kevhuit.domain.campaign.Difficulty
import dev.kevin.kevhuit.domain.campaign.FreeTable
import dev.kevin.kevhuit.domain.campaign.Lesson
import dev.kevin.kevhuit.domain.campaign.Tutorials
import dev.kevin.kevhuit.domain.campaign.Verifier
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Outcome
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.model.TableSetup
import dev.kevin.kevhuit.domain.session.Match
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    @Test
    fun `chacun des 60 defis se gagne - avec la difficulte voulue`() {
        for (n in 1..Campaign.LEVELS) {
            val c = Campaign.challenge(n)
            assertEquals(n, c.number)
            assertTrue(Verifier.humanWins(c.config), "défi $n perdu par le conseiller")
            if (c.tutorial == null) assertTrue(Difficulty.fits(n, c.config.seed), "défi $n hors de sa courbe")
        }
    }

    @Test
    fun `la difficulte monte - plus d'adversaires - plus forts - plus de regles`() {
        val players = (1..Campaign.LEVELS).map { Campaign.challenge(it).config.players }
        assertEquals(2, players.first())
        assertEquals(4, players.last())
        assertTrue(players.zipWithNext().count { (a, b) -> b < a } <= Campaign.STAGES * 2)
        val strongest = (0 until Campaign.STAGES).map { st -> Campaign.opponents(st * Campaign.STAGE + 7).maxOf { it.ordinal } }
        assertEquals(strongest.sorted(), strongest)
        assertEquals(listOf(Opponent.AWA), Campaign.opponents(3))
        assertTrue(Opponent.KOFI in Campaign.opponents(60))
        assertTrue(Campaign.handSize(60) > Campaign.handSize(3))
    }

    @Test
    fun `les regles arrivent une a une - annoncees a l'avance`() {
        assertEquals(RuleSet.BASE, Campaign.rulesAt(10))
        assertEquals(RuleSet.of(Rule.HUIT), Campaign.rulesAt(11))
        assertEquals(RuleSet.ALL, Campaign.rulesAt(51))
        assertEquals(Rule.HUIT, Campaign.newRuleAt(11))
        assertNull(Campaign.newRuleAt(12))
        assertEquals(Rule.HUIT, Campaign.upcoming(1))
        assertEquals(Rule.ANNONCE, Campaign.upcoming(45))
        assertNull(Campaign.upcoming(51))
        Rule.entries.forEach { assertEquals(it, Campaign.newRuleAt(Campaign.introducedAt(it))) }
    }

    @Test
    fun `chaque tutoriel apprend sa regle et se gagne en suivant la main fantome`() {
        val lessons = Tutorials.BY_NUMBER.map { (n, t) -> n to t.lesson }.toMap()
        assertEquals(
            mapOf(
                1 to Lesson.PLAY,
                2 to Lesson.DRAW,
                11 to Lesson.EIGHT,
                21 to Lesson.TWO,
                31 to Lesson.JACK,
                41 to Lesson.ACE,
                51 to Lesson.ANNOUNCE,
            ),
            lessons,
        )
        for ((n, tutorial) in Tutorials.BY_NUMBER) {
            val rig = tutorial.rig
            val cards = rig.hands.flatten() + rig.top + rig.pile
            assertEquals(cards.size, cards.toSet().size, "défi $n : carte en double")
            val match = Match(Campaign.challenge(n).config)
            for (action in tutorial.script) {
                assertTrue(match.isHumanTurn, "défi $n : pas mon tour avant $action")
                assertTrue(match.human(action) is Outcome.Done, "défi $n : $action refusé")
                while (match.botStep() != null) Unit
            }
            assertTrue(match.isOver, "défi $n non fini")
            assertEquals(0, match.state.winner, "défi $n")
        }
        // Le premier défi se gagne en un geste.
        assertEquals(
            1,
            Tutorials.BY_NUMBER
                .getValue(1)
                .script.size,
        )
    }

    @Test
    fun `coffres et etapes`() {
        assertEquals(0, Campaign.stage(1))
        assertEquals(5, Campaign.stage(60))
        assertEquals(5, Campaign.stage(200))
        assertTrue(Campaign.isHard(15))
        assertTrue(Campaign.isHard(20))
        assertFalse(Campaign.isHard(5))
        assertFalse(Campaign.isHard(16))
        assertEquals(10, Campaign.toNextChest(0))
        assertEquals(3, Campaign.toNextChest(17))
        assertEquals(2, Campaign.chests(25))
        assertEquals(Campaign.STAGES, Campaign.chests(500))
        assertFailsWith<IllegalArgumentException> { Campaign.challenge(0) }
    }

    @Test
    fun `apres la campagne et chaque jour - une donne gagnable`() {
        val endless = Campaign.challenge(Campaign.LEVELS + 3)
        assertEquals(4, endless.config.players)
        assertTrue(Verifier.humanWins(endless.config))
        assertTrue(Verifier.humanWins(Daily.config(20_000)))
        assertEquals(Daily.config(20_000), Daily.config(20_000))
        assertEquals(RuleSet.ALL, Daily.config(20_001).rules)
    }

    @Test
    fun `la serie du jour avance - tient et retombe`() {
        assertEquals(4, Daily.nextStreak(11, 10, 3))
        assertEquals(3, Daily.nextStreak(10, 10, 3))
        assertEquals(1, Daily.nextStreak(15, 10, 3))
        assertEquals(3, Daily.liveStreak(11, 10, 3))
        assertEquals(0, Daily.liveStreak(12, 10, 3))
    }

    @Test
    fun `la partie libre reste dans les limites de la table`() {
        val solo = TableSetup()
        assertEquals(2, FreeTable.config(solo, 5).players)
        assertEquals(solo, FreeTable.toggle(solo, Opponent.AWA))
        val three = FreeTable.toggle(FreeTable.toggle(solo, Opponent.KOFI), Opponent.FANTA)
        assertEquals(listOf(Opponent.AWA, Opponent.FANTA, Opponent.KOFI), three.opponents)
        assertEquals(three, FreeTable.toggle(three, Opponent.MOUSSA))
        val duo = TableSetup.DUO
        val duoConfig = FreeTable.config(duo, 5)
        assertEquals(listOf<Seat>(Seat.Human(0), Seat.Human(1)), duoConfig.seats)
        val duoTwo = FreeTable.toggle(FreeTable.toggle(duo, Opponent.AWA), Opponent.KOFI)
        assertEquals(4, duoTwo.players)
        assertEquals(duoTwo, FreeTable.toggle(duoTwo, Opponent.MOUSSA))
        assertEquals(TableSetup.DUO, FreeTable.toggle(FreeTable.toggle(duo, Opponent.AWA), Opponent.AWA))
        assertEquals(TableSetup.MAX_HAND, FreeTable.normalize(solo.copy(handSize = 40)).handSize)
        assertEquals(listOf(Opponent.AWA), FreeTable.normalize(solo.copy(opponents = emptyList())).opponents)
        assertTrue(FreeTable.freshSeed(-123_456) >= 0)
        assertEquals(1, FreeTable.backsOpen(9))
        assertEquals(FreeTable.BACKS, FreeTable.backsOpen(60))
    }
}
