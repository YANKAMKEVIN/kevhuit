package dev.kevin.kevhuit.domain

import dev.kevin.kevhuit.C
import dev.kevin.kevhuit.F
import dev.kevin.kevhuit.S
import dev.kevin.kevhuit.T
import dev.kevin.kevhuit.card
import dev.kevin.kevhuit.domain.ai.Advisor
import dev.kevin.kevhuit.domain.ai.Brains
import dev.kevin.kevhuit.domain.ai.Reason
import dev.kevin.kevhuit.domain.ai.SeatView
import dev.kevin.kevhuit.domain.ai.Strategist
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.campaign.Verifier
import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Outcome
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.model.Status
import dev.kevin.kevhuit.domain.model.TableConfig
import dev.kevin.kevhuit.domain.rules.Deal
import dev.kevin.kevhuit.domain.rules.Rules
import dev.kevin.kevhuit.rigged
import dev.kevin.kevhuit.then
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AiTest {
    private val filler = listOf(card("3", T), card("5", F), card("R", S), card("D", T))

    @Test
    fun `les quatre adversaires ne jouent que des coups permis et finissent leurs donnes`() {
        for (seed in 1L..60L) {
            val seats = Opponent.entries.map { Seat.Bot(it) }
            val rules = RuleSet.fromMask(seed.toInt() % 32)
            var s = Deal.initial(TableConfig(seats, rules, 7, seed))
            while (s.status == Status.PLAYING) {
                val action = Brains.decide(s, (seats[s.turn]).opponent)
                s = assertIs<Outcome.Done>(Rules.apply(s, action), "graine $seed : $action refusé").state
            }
            assertTrue(s.turns < Rules.MAX_TURNS || s.winner != null)
        }
    }

    @Test
    fun `une meme position donne toujours la meme decision`() {
        val s = Deal.initial(TableConfig(Campaign.seats(listOf(Opponent.AWA)), RuleSet.ALL, 7, 77)).let { it.copy(turn = 1) }
        Opponent.entries.forEach { assertEquals(Brains.decide(s, it), Brains.decide(s, it)) }
    }

    @Test
    fun `les adversaires sont de force croissante`() {
        val configs = (1L..120L).map { TableConfig(Campaign.seats(listOf(Opponent.FANTA)), RuleSet.ALL, 7, it) }
        val rates = listOf(Opponent.AWA, Opponent.MOUSSA, Opponent.KOFI).map { style -> configs.count { Verifier.humanWins(it, style) } }
        assertTrue(rates[0] < rates[1] && rates[1] <= rates[2], "victoires contre Fanta : $rates")
    }

    @Test
    fun `fanta et kofi gardent le 8 quand une autre carte passe`() {
        val s = rigged(RuleSet.ALL, listOf(listOf(card("8", C), card("4", T), card("9", S)), filler), card("6", T))
        for (counting in listOf(false, true)) {
            val action = assertIs<Action.Play>(Strategist.choose(SeatView(s), counting))
            assertEquals(card("4", T), action.card)
        }
    }

    @Test
    fun `fanta fait piocher qui va gagner`() {
        val s =
            rigged(
                RuleSet.ALL,
                listOf(listOf(card("2", T), card("9", T), card("R", C)), listOf(card("5", F), card("3", S))),
                card("6", T),
            )
        assertEquals(card("2", T), (Strategist.choose(SeatView(s), counting = false) as Action.Play).card)
        val advice = Advisor.advise(s)!!
        assertEquals(Reason.ATTACK, advice.reason)
        assertEquals(1, advice.target)
    }

    @Test
    fun `kofi demande la couleur qui manque a son voisin`() {
        val s =
            rigged(
                RuleSet.ALL,
                listOf(listOf(card("8", C), card("4", F), card("9", S)), filler + card("7", C)),
                card("6", T),
            ).let { it.copy(voids = listOf(0, 1 shl S.ordinal)) }
        val view = SeatView(s)
        assertTrue(view.isVoid(1, S))
        assertEquals(S, Strategist.suitFor(view, listOf(card("4", F), card("9", S)), counting = true))
    }

    @Test
    fun `le conseiller explique chaque situation`() {
        val nothing = rigged(RuleSet.BASE, listOf(listOf(card("9", S)), filler), card("6", F), listOf(card("10", T)))
        assertEquals(Reason.NOTHING_FITS, Advisor.advise(nothing)!!.reason)
        val drawn = rigged(RuleSet.BASE, listOf(listOf(card("9", S)), filler), card("6", F), listOf(card("9", F))).then(Action.Draw)
        assertEquals(Reason.PLAY_DRAWN, Advisor.advise(drawn)!!.reason)
        val two = RuleSet.of(Rule.DEUX)
        val hit = rigged(two, listOf(listOf(card("9", S)), listOf(card("2", F), card("4", C))), card("5", F)).copy(turn = 1)
        val penalty = hit.then(Action.Play(card("2", F)))
        assertEquals(Reason.TAKE_PENALTY, Advisor.advise(penalty)!!.reason)
        val stack = rigged(two, listOf(listOf(card("2", S), card("9", S)), filler), card("2", F)).copy(penalty = 2)
        assertEquals(Reason.STACK, Advisor.advise(stack)!!.reason)
        val eight = rigged(RuleSet.ALL, listOf(listOf(card("8", C), card("4", S), card("6", S)), filler), card("9", T))
        val advice = Advisor.advise(eight)!!
        assertEquals(Reason.EIGHT_ONLY, advice.reason)
        assertEquals(S, advice.suit)
        val follow = rigged(RuleSet.BASE, listOf(listOf(card("7", C), card("9", C)), filler), card("4", C))
        assertEquals(Reason.FOLLOW_SUIT, Advisor.advise(follow)!!.reason)
        val switch = rigged(RuleSet.BASE, listOf(listOf(card("4", S), card("9", S), card("R", S)), filler), card("4", C))
        assertEquals(Reason.SWITCH_SUIT, Advisor.advise(switch)!!.reason)
        val last = rigged(RuleSet.ALL, listOf(listOf(card("5", T), card("R", T)), filler), card("9", T))
        assertTrue(Advisor.advise(last)!!.announce)
        assertNull(Advisor.advise(last.copy(status = Status.OVER)))
    }

    @Test
    fun `l'as conseille d'inverser quand le suivant est pres de gagner`() {
        val s =
            rigged(
                RuleSet.of(Rule.AS),
                listOf(listOf(card("A", S), card("9", C)), listOf(card("5", F)), filler),
                card("7", S),
            )
        assertEquals(Reason.REVERSE, Advisor.advise(s)!!.reason)
    }
}
