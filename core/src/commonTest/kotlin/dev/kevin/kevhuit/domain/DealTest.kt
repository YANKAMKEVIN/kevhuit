package dev.kevin.kevhuit.domain

import dev.kevin.kevhuit.C
import dev.kevin.kevhuit.F
import dev.kevin.kevhuit.S
import dev.kevin.kevhuit.T
import dev.kevin.kevhuit.card
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.model.TableConfig
import dev.kevin.kevhuit.domain.rules.Deal
import dev.kevin.kevhuit.rigged
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DealTest {
    private fun config(
        seed: Long,
        rules: RuleSet = RuleSet.ALL,
        players: Int = 4,
    ) = TableConfig(Campaign.seats(Campaign.opponents(55).take(players - 1)), rules, 7, seed)

    @Test
    fun `le jeu compte 52 cartes distinctes et chaque identifiant se relit`() {
        assertEquals(52, Card.ALL.toSet().size)
        Card.ALL.forEach { assertEquals(it, Card.of(it.id)) }
        assertEquals("V-tambour", Card(T, Rank.VALET).toString())
        assertEquals(50, Rank.HUIT.points)
    }

    @Test
    fun `les regles s'encodent sur un octet et se relisent`() {
        for (mask in 0..31) assertEquals(mask, RuleSet.fromMask(mask).mask)
        assertEquals(31, RuleSet.ALL.mask)
        assertTrue(Rule.HUIT in RuleSet.of(Rule.HUIT))
        assertFalse(Rule.AS in RuleSet.BASE)
    }

    @Test
    fun `meme graine meme donne - autre graine autre donne`() {
        assertEquals(Deal.deck(config(42)), Deal.deck(config(42)))
        assertNotEquals(Deal.deck(config(42)), Deal.deck(config(43)))
        assertEquals(Deal.fingerprint(config(42)), Deal.fingerprint(config(42)))
        assertNotEquals(Deal.fingerprint(config(42)), Deal.fingerprint(config(43)))
        assertEquals(8, Deal.fingerprint(config(42)).length)
        assertEquals(Card.ALL.toSet(), Deal.deck(config(7)).toSet())
    }

    @Test
    fun `la distribution donne a chacun sa main et garde toutes les cartes`() {
        val s = Deal.initial(config(9))
        assertEquals(List(4) { 7 }, s.hands.map { it.size })
        assertEquals(52, (s.hands.flatten() + s.pile + s.discard).toSet().size)
        assertEquals(s.top.suit, s.suit)
        assertEquals(0, s.turn)
        assertEquals(1, s.direction)
        assertEquals(1, s.next())
        assertEquals(3, s.copy(direction = -1).next())
    }

    @Test
    fun `une carte speciale n'ouvre jamais la donne quand sa regle est active`() {
        for (seed in 1L..300L) {
            val s = Deal.initial(config(seed))
            assertFalse(Deal.isSpecial(s.top, RuleSet.ALL), "graine $seed : ${s.top}")
        }
        // Sans règle, un 8 est une carte comme une autre.
        assertFalse(Deal.isSpecial(card("8", C), RuleSet.BASE))
        assertTrue(Deal.isSpecial(card("2", C), RuleSet.of(Rule.DEUX)))
    }

    @Test
    fun `une donne arrangee pose les cartes imposees et melange le reste`() {
        val s = rigged(RuleSet.BASE, listOf(listOf(card("7", C)), emptyList()), card("4", C), listOf(card("9", F), card("R", S)))
        assertEquals(listOf(card("7", C)), s.handOf(0))
        assertEquals(0, s.handOf(1).size)
        assertEquals(listOf(card("9", F), card("R", S)), s.pile.take(2))
        assertEquals(card("4", C), s.top)
        assertEquals(52, (s.hands.flatten() + s.pile + s.discard).toSet().size)
    }

    @Test
    fun `une table a moins de deux joueurs est refusee`() {
        assertFailsWith<IllegalArgumentException> { Deal.initial(TableConfig(listOf(Seat.Human()), RuleSet.BASE, 5, 1)) }
    }

    @Test
    fun `chaque melange de la defausse a sa graine`() {
        assertNotEquals(Deal.reshuffleSeed(5, 1), Deal.reshuffleSeed(5, 2))
        assertNotEquals(Deal.reshuffleSeed(5, 1), Deal.reshuffleSeed(6, 1))
    }
}
