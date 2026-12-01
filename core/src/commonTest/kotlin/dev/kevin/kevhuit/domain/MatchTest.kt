package dev.kevin.kevhuit.domain

import dev.kevin.kevhuit.C
import dev.kevin.kevhuit.S
import dev.kevin.kevhuit.T
import dev.kevin.kevhuit.card
import dev.kevin.kevhuit.domain.ai.SeatView
import dev.kevin.kevhuit.domain.ai.Strategist
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.campaign.FreeTable
import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Outcome
import dev.kevin.kevhuit.domain.model.Refusal
import dev.kevin.kevhuit.domain.model.Rig
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.domain.model.TableConfig
import dev.kevin.kevhuit.domain.model.TableSetup
import dev.kevin.kevhuit.domain.session.ActionCodec
import dev.kevin.kevhuit.domain.session.Match
import dev.kevin.kevhuit.domain.session.SavedRun
import dev.kevin.kevhuit.domain.session.Tip
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatchTest {
    @Test
    fun `chaque coup s'encode en un entier et se relit`() {
        val actions =
            Card.ALL.flatMap { c ->
                listOf(Action.Play(c), Action.Play(c, announce = true)) + Suit.entries.map { Action.Play(c, it, true) }
            } +
                Action.Draw + Action.Pass
        actions.forEach { assertEquals(it, ActionCodec.decode(ActionCodec.encode(it))) }
        assertNull(ActionCodec.decode(-1))
        assertNull(ActionCodec.decode(999))
    }

    /** Joue une donne jusqu'au bout comme le conseiller ; renvoie le match. */
    private fun playOut(match: Match): Match {
        while (!match.isOver) {
            if (match.isHumanTurn) match.human(Strategist.choose(SeatView(match.state), counting = true))
            match.botStep()
        }
        return match
    }

    @Test
    fun `une partie reprise a partir de sa sauvegarde est identique - a la carte pres`() {
        val config = Campaign.challenge(57).config
        val live = Match(config)
        repeat(6) {
            if (live.isHumanTurn) live.human(Strategist.choose(SeatView(live.state), counting = true))
            while (live.botStep() != null) Unit
        }
        live.useHint()
        val saved = live.snapshot()
        assertEquals(1, saved.hints)
        val again = Match(config, saved)
        assertEquals(live.state, again.state)
        assertEquals(live.humanTurns, again.humanTurns)
        assertEquals(live.fingerprint, again.fingerprint)
    }

    @Test
    fun `une sauvegarde abimee s'arrete au premier coup impossible`() {
        val config = Campaign.challenge(3).config
        val m = Match(config, SavedRun(listOf(ActionCodec.PASS, 0, 1), hints = 2))
        assertEquals(0, m.snapshot().actions.size)
        assertEquals(2, m.hints)
        assertTrue(m.isHumanTurn)
        val bad = Match(config, SavedRun(listOf(9_999)))
        assertEquals(Match(config).state, bad.state)
    }

    @Test
    fun `hors de son tour on ne joue pas - et les adversaires jouent seuls`() {
        val m = Match(FreeTable.config(TableSetup(), 11))
        m.human(Action.Draw)
        if (!m.isHumanTurn && !m.isOver) {
            assertEquals(Refusal.NOT_YOUR_TURN, assertIs<Outcome.Refused>(m.human(Action.Draw)).reason)
            assertTrue(m.botStep() != null)
        }
        playOut(m)
        assertTrue(m.isOver)
        assertNull(m.botStep())
    }

    @Test
    fun `le conseil d'echec nomme la regle en cause`() {
        val rules = RuleSet.of(Rule.ANNONCE)
        val rig = Rig(listOf(listOf(card("5", T), card("R", T)), listOf(card("3", C))), card("9", T))
        val forgot = Match(TableConfig(Campaign.seats(listOf(Opponent.AWA)), rules, 0, 1, rig))
        forgot.human(Action.Play(card("5", T)))
        assertEquals(1, forgot.forgot)
        assertEquals(Tip.ANNOUNCE, forgot.tip())
        assertEquals(Tip.FOLLOW, Match(Campaign.challenge(3).config).tip())
        assertEquals(Tip.EIGHT, Match(Campaign.challenge(13).config).tip())
        assertFalse(Match(Campaign.challenge(22).config).penalties > 0)
        val hit =
            Match(
                TableConfig(
                    Campaign.seats(listOf(Opponent.MOUSSA)),
                    RuleSet.of(Rule.DEUX),
                    0,
                    1,
                    Rig(
                        listOf(listOf(card("9", S)), listOf(card("2", T), card("4", C), card("6", C))),
                        card("5", T),
                        listOf(card("10", C)),
                    ),
                ),
            )
        hit.human(Action.Draw)
        while (hit.botStep() != null) Unit
        assertEquals(2, hit.state.penalty)
        hit.human(Action.Draw)
        assertEquals(1, hit.penalties)
        assertEquals(Tip.STACK, hit.tip())
    }
}
