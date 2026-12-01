package dev.kevin.kevhuit.domain

import dev.kevin.kevhuit.C
import dev.kevin.kevhuit.F
import dev.kevin.kevhuit.S
import dev.kevin.kevhuit.T
import dev.kevin.kevhuit.card
import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Outcome
import dev.kevin.kevhuit.domain.model.Refusal
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.Status
import dev.kevin.kevhuit.domain.model.TableEvent
import dev.kevin.kevhuit.domain.rules.Rules
import dev.kevin.kevhuit.done
import dev.kevin.kevhuit.play
import dev.kevin.kevhuit.rigged
import dev.kevin.kevhuit.then
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    private val filler = listOf(card("3", T), card("5", F), card("R", S), card("D", T))

    private fun refusal(
        s: dev.kevin.kevhuit.domain.model.TableState,
        action: Action,
    ) = assertIs<Outcome.Refused>(Rules.apply(s, action)).reason

    @Test
    fun `on pose la meme couleur ou la meme valeur - rien d'autre`() {
        val s = rigged(RuleSet.BASE, listOf(listOf(card("7", C), card("4", S), card("9", F)), filler), card("4", C))
        assertEquals(setOf(card("7", C), card("4", S)), Rules.playable(s).toSet())
        assertEquals(Refusal.NO_MATCH, refusal(s, play(card("9", F))))
        assertEquals(Refusal.NOT_IN_HAND, refusal(s, play(card("R", C))))
        val after = s.done(play(card("4", S)))
        assertEquals(listOf(TableEvent.Played(0, card("4", S), S)), after.events)
        assertEquals(S, after.state.suit)
        assertEquals(1, after.state.turn)
        assertEquals(1, after.state.turns)
    }

    @Test
    fun `vider sa main gagne la donne et plus rien ne se joue`() {
        val s = rigged(RuleSet.BASE, listOf(listOf(card("7", C)), filler), card("4", C))
        val won = s.done(play(card("7", C)))
        assertEquals(Status.OVER, won.state.status)
        assertEquals(0, won.state.winner)
        assertTrue(TableEvent.Won(0) in won.events)
        assertEquals(Refusal.GAME_OVER, refusal(won.state, Action.Draw))
        assertEquals(emptyList(), Rules.legal(won.state))
    }

    @Test
    fun `piocher une carte qui va permet de la poser ou de passer`() {
        val s = rigged(RuleSet.BASE, listOf(listOf(card("9", S), card("R", T)), filler), card("6", F), listOf(card("9", F), card("10", T)))
        assertEquals(listOf<Action>(Action.Draw), Rules.legal(s))
        assertEquals(Refusal.CANNOT_PASS, refusal(s, Action.Pass))
        val drawn = s.then(Action.Draw)
        assertEquals(card("9", F), drawn.drawn)
        assertEquals(0, drawn.turn)
        assertEquals(1 shl F.ordinal, drawn.voids[0])
        assertEquals(Refusal.ONLY_DRAWN, refusal(drawn, play(card("R", T))))
        assertEquals(Refusal.ONLY_DRAWN, refusal(drawn, Action.Draw))
        assertTrue(Action.Pass in Rules.legal(drawn))
        val passed = drawn.done(Action.Pass)
        assertEquals(listOf(TableEvent.Passed(0)), passed.events)
        assertEquals(1, passed.state.turn)
        assertNull(passed.state.drawn)
        val played = drawn.then(play(card("9", F)))
        assertEquals(1, played.turn)
        assertEquals(0, played.voids[0] and (1 shl F.ordinal))
    }

    @Test
    fun `une carte piochee qui ne va pas fait passer le tour`() {
        val s = rigged(RuleSet.BASE, listOf(listOf(card("9", S)), filler), card("6", F), listOf(card("10", T)))
        val r = s.done(Action.Draw)
        assertEquals(listOf(TableEvent.Drew(0, listOf(card("10", T)), false), TableEvent.Passed(0)), r.events)
        assertEquals(1, r.state.turn)
        assertNull(r.state.drawn)
    }

    @Test
    fun `le 8 va sur tout et demande une couleur - sauf en derniere carte`() {
        val rules = RuleSet.of(Rule.HUIT)
        val s = rigged(rules, listOf(listOf(card("8", C), card("4", S)), filler), card("6", T))
        assertEquals(listOf(card("8", C)), Rules.playable(s))
        assertEquals(4 + 1, Rules.legal(s).size)
        assertEquals(Refusal.NEEDS_SUIT, refusal(s, play(card("8", C))))
        val asked = s.then(Action.Play(card("8", C), S))
        assertEquals(S, asked.suit)
        // Le 8 ne prouve rien sur la couleur de celui qui le pose.
        assertEquals(0, asked.voids[0])
        val last = rigged(rules, listOf(listOf(card("8", C)), filler), card("6", T))
        assertFalse(Rules.needsSuit(last, card("8", C)))
        assertEquals(Status.OVER, last.then(play(card("8", C))).status)
        // Sans la règle, le 8 suit la couleur comme les autres.
        val plain = rigged(RuleSet.BASE, listOf(listOf(card("8", C), card("4", S)), filler), card("6", T))
        assertEquals(emptyList(), Rules.playable(plain))
    }

    @Test
    fun `le 2 fait piocher le suivant - qui peut renvoyer avec un 2`() {
        val rules = RuleSet.of(Rule.DEUX)
        val s =
            rigged(
                rules,
                listOf(listOf(card("2", F), card("9", F)), listOf(card("2", T), card("5", F), card("R", S))),
                card("5", F),
                listOf(card("10", T), card("4", C), card("3", S), card("6", S)),
            )
        val hit = s.then(play(card("2", F)))
        assertEquals(2, hit.penalty)
        assertEquals(1, hit.turn)
        assertEquals(listOf(card("2", T)), Rules.playable(hit))
        assertEquals(Refusal.MUST_STACK, refusal(hit, play(card("5", F))))
        val back = hit.then(play(card("2", T)))
        assertEquals(4, back.penalty)
        assertEquals(listOf<Action>(Action.Draw), Rules.legal(back))
        val took = back.done(Action.Draw)
        assertEquals(TableEvent.Drew(0, listOf(card("10", T), card("4", C), card("3", S), card("6", S)), true), took.events.first())
        assertEquals(0, took.state.penalty)
        assertEquals(1, took.state.turn)
        assertEquals(5, took.state.handOf(0).size)
    }

    @Test
    fun `le valet saute le suivant et l'as inverse le sens`() {
        val rules = RuleSet.of(Rule.VALET, Rule.AS)
        val three = listOf(listOf(card("V", S), card("A", S), card("3", S)), filler, filler.map { it.copy(suit = C) })
        val s = rigged(rules, three, card("7", S))
        val skipped = s.done(play(card("V", S)))
        assertTrue(TableEvent.Skipped(1) in skipped.events)
        assertEquals(2, skipped.state.turn)
        val reversed = s.done(play(card("A", S)))
        assertTrue(TableEvent.Reversed(-1) in reversed.events)
        assertEquals(2, reversed.state.turn)
        assertEquals(-1, reversed.state.direction)
        // À deux, l'as fait rejouer.
        val duel = rigged(rules, listOf(listOf(card("A", S), card("3", S)), filler), card("7", S))
        val again = duel.done(play(card("A", S)))
        assertEquals(0, again.state.turn)
        assertTrue(TableEvent.Skipped(1) in again.events)
    }

    @Test
    fun `oublier d'annoncer sa derniere carte coute deux cartes`() {
        val rules = RuleSet.of(Rule.ANNONCE)
        val s = rigged(rules, listOf(listOf(card("5", T), card("R", T)), filler), card("9", T), listOf(card("6", S), card("4", F)))
        assertTrue(Rules.mustAnnounce(s))
        val said = s.done(Action.Play(card("5", T), announce = true))
        assertTrue(TableEvent.Announced(0) in said.events)
        assertEquals(1, said.state.handOf(0).size)
        val forgot = s.done(play(card("5", T)))
        assertEquals(TableEvent.Forgot(0), forgot.events[1])
        assertEquals(TableEvent.Drew(0, listOf(card("6", S), card("4", F)), true), forgot.events[2])
        assertEquals(3, forgot.state.handOf(0).size)
        // Sans la règle, pas d'annonce.
        assertFalse(Rules.mustAnnounce(rigged(RuleSet.BASE, listOf(listOf(card("5", T), card("R", T)), filler), card("9", T))))
    }

    @Test
    fun `une pioche vide se refait avec la defausse - melangee avec sa propre graine`() {
        val s = rigged(RuleSet.BASE, listOf(listOf(card("9", S)), filler), card("6", F))
        val empty = s.copy(pile = emptyList(), discard = listOf(card("3", C), card("4", C), card("6", F)))
        val r = empty.done(Action.Draw)
        assertEquals(TableEvent.Reshuffled(2), r.events.first())
        assertEquals(1, r.state.reshuffles)
        assertEquals(listOf(card("6", F)), r.state.discard)
        assertEquals(2, r.state.handOf(0).size)
        // Plus rien à piocher : on passe.
        val dry = empty.copy(discard = listOf(card("6", F)))
        assertEquals(listOf(TableEvent.Passed(0)), dry.done(Action.Draw).events)
    }

    @Test
    fun `une donne qui s'eternise s'arrete sur la plus petite main`() {
        val s = rigged(RuleSet.BASE, listOf(listOf(card("9", S), card("R", T)), filler), card("6", F))
        val long = s.copy(turns = Rules.MAX_TURNS - 1, pile = emptyList(), discard = listOf(card("6", F)))
        val r = long.done(Action.Draw)
        assertEquals(Status.OVER, r.state.status)
        assertEquals(0, r.state.winner)
    }
}
