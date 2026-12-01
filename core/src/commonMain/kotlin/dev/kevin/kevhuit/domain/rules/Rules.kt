package dev.kevin.kevhuit.domain.rules

import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Outcome
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Refusal
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.Status
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.domain.model.TableEvent
import dev.kevin.kevhuit.domain.model.TableState

/**
 * Les règles du Huit, en Kotlin pur et sans état : on pose une carte de la couleur demandée ou de la
 * même valeur que la carte visible ; sinon on pioche, et la carte piochée peut être posée tout de suite.
 * Les règles de quartier (8, 2, valet, as, annonce) ne jouent que si elles sont actives.
 */
object Rules {
    /** Au-delà, la donne s'arrête : la plus petite main gagne (n'arrive pas en jeu normal). */
    const val MAX_TURNS = 600

    /** Cartes de pénalité pour un 2, ou pour un oubli d'annonce. */
    const val PENALTY = 2

    /** Le 8 est-il un joker avec ces règles ? */
    fun isWild(
        state: TableState,
        card: Card,
    ): Boolean = card.rank == Rank.HUIT && Rule.HUIT in state.config.rules

    /** La carte va-t-elle sur la défausse, pour le joueur du tour ? */
    fun canPlay(
        state: TableState,
        card: Card,
    ): Boolean = refusal(state, card) == null

    /** Pourquoi [card] ne peut pas être posée par le joueur du tour (`null` si elle le peut). */
    fun refusal(
        state: TableState,
        card: Card,
    ): Refusal? =
        when {
            state.status == Status.OVER -> Refusal.GAME_OVER
            card !in state.handOf(state.turn) -> Refusal.NOT_IN_HAND
            state.penalty > 0 -> if (card.rank == Rank.DEUX) null else Refusal.MUST_STACK
            state.drawn != null && card != state.drawn -> Refusal.ONLY_DRAWN
            isWild(state, card) || card.suit == state.suit || card.rank == state.top.rank -> null
            else -> Refusal.NO_MATCH
        }

    /** Faut-il choisir une couleur en posant [card] ? (Un 8 qui n'est pas la dernière carte.) */
    fun needsSuit(
        state: TableState,
        card: Card,
    ): Boolean = isWild(state, card) && state.handOf(state.turn).size > 1

    /** Faut-il annoncer « Dernière ! » en posant une carte maintenant ? */
    fun mustAnnounce(state: TableState): Boolean = Rule.ANNONCE in state.config.rules && state.handOf(state.turn).size == 2

    /** Les cartes jouables du joueur du tour. */
    fun playable(state: TableState): List<Card> = state.handOf(state.turn).filter { canPlay(state, it) }

    /** Les coups possibles (sans l'annonce, que chaque joueur décide). */
    fun legal(state: TableState): List<Action> {
        if (state.status == Status.OVER) return emptyList()
        val plays =
            playable(state).flatMap { card ->
                if (needsSuit(state, card)) Suit.entries.map { Action.Play(card, it) } else listOf(Action.Play(card))
            }
        return plays + if (state.drawn != null) Action.Pass else Action.Draw
    }

    fun apply(
        state: TableState,
        action: Action,
    ): Outcome {
        if (state.status == Status.OVER) return Outcome.Refused(Refusal.GAME_OVER)
        return when (action) {
            is Action.Play -> play(state, action)
            Action.Draw -> draw(state)
            Action.Pass ->
                if (state.drawn == null) {
                    Outcome.Refused(Refusal.CANNOT_PASS)
                } else {
                    val events = mutableListOf<TableEvent>(TableEvent.Passed(state.turn))
                    Outcome.Done(finish(state.copy(drawn = null), state.next(), events), events)
                }
        }
    }

    private fun play(
        state: TableState,
        action: Action.Play,
    ): Outcome {
        val card = action.card
        refusal(state, card)?.let { return Outcome.Refused(it) }
        if (needsSuit(state, card) && action.suit == null) return Outcome.Refused(Refusal.NEEDS_SUIT)
        val seat = state.turn
        val rules = state.config.rules
        val announceNeeded = mustAnnounce(state)
        val hand = state.handOf(seat) - card
        val suit = if (isWild(state, card)) action.suit ?: card.suit else card.suit
        val voids = if (isWild(state, card)) state.voids else state.voids.withBit(seat, card.suit, false)
        var s =
            state.copy(
                hands = state.hands.replace(seat, hand),
                discard = state.discard + card,
                suit = suit,
                drawn = null,
                voids = voids,
            )
        val events = mutableListOf<TableEvent>(TableEvent.Played(seat, card, suit))
        if (hand.isEmpty()) {
            events += TableEvent.Won(seat)
            return Outcome.Done(s.copy(status = Status.OVER, winner = seat, turns = s.turns + 1), events)
        }
        if (announceNeeded) {
            if (action.announce) {
                events += TableEvent.Announced(seat)
            } else {
                events += TableEvent.Forgot(seat)
                s = take(s, seat, PENALTY, forced = true, events)
            }
        }
        var steps = 1
        when {
            card.rank == Rank.DEUX && Rule.DEUX in rules -> s = s.copy(penalty = s.penalty + PENALTY)
            card.rank == Rank.VALET && Rule.VALET in rules -> {
                events += TableEvent.Skipped(s.next(seat))
                steps = 2
            }
            card.rank == Rank.AS && Rule.AS in rules ->
                if (s.config.players == 2) {
                    events += TableEvent.Skipped(s.next(seat))
                    steps = 2
                } else {
                    s = s.copy(direction = -s.direction)
                    events += TableEvent.Reversed(s.direction)
                }
        }
        return Outcome.Done(finish(s, s.next(seat, steps), events), events)
    }

    private fun draw(state: TableState): Outcome {
        if (state.drawn != null) return Outcome.Refused(Refusal.ONLY_DRAWN)
        val seat = state.turn
        val events = mutableListOf<TableEvent>()
        if (state.penalty > 0) {
            val s = take(state.copy(penalty = 0), seat, state.penalty, forced = true, events)
            return Outcome.Done(finish(s, s.next(seat), events), events)
        }
        val before = state.handOf(seat).size
        var s = take(state.copy(voids = state.voids.withBit(seat, state.suit, true)), seat, 1, forced = false, events)
        val got = s.handOf(seat).drop(before).firstOrNull()
        if (got != null) {
            s = s.copy(drawn = got)
            if (canPlay(s, got)) return Outcome.Done(s, events)
            s = s.copy(drawn = null)
        }
        events += TableEvent.Passed(seat)
        return Outcome.Done(finish(s, s.next(seat), events), events)
    }

    /** [seat] prend [count] cartes ; la défausse est remélangée si la pioche s'épuise. */
    private fun take(
        state: TableState,
        seat: Int,
        count: Int,
        forced: Boolean,
        events: MutableList<TableEvent>,
    ): TableState {
        var s = state
        val got = ArrayList<Card>()
        repeat(count) {
            if (s.pile.isEmpty() && s.discard.size > 1) {
                val round = s.reshuffles + 1
                val back = Deal.shuffled(s.discard.dropLast(1), Deal.reshuffleSeed(s.config.seed, round))
                if (got.isNotEmpty()) events += TableEvent.Drew(seat, got.toList(), forced)
                got.clear()
                events += TableEvent.Reshuffled(back.size)
                s = s.copy(pile = back, discard = listOf(s.top), reshuffles = round)
            }
            val card = s.pile.firstOrNull() ?: return@repeat
            got += card
            s = s.copy(pile = s.pile.drop(1), hands = s.hands.replace(seat, s.handOf(seat) + card))
        }
        if (got.isNotEmpty()) events += TableEvent.Drew(seat, got, forced)
        return s
    }

    /** Fin de coup : tour suivant, ou arrêt de la donne si elle s'éternise. */
    private fun finish(
        state: TableState,
        nextTurn: Int,
        events: MutableList<TableEvent>,
    ): TableState {
        val s = state.copy(turn = nextTurn, turns = state.turns + 1)
        if (s.turns < MAX_TURNS) return s
        val winner = s.hands.indices.minWith(compareBy({ s.handOf(it).size }, { s.handOf(it).sumOf { c -> c.rank.points } }))
        events += TableEvent.Won(winner)
        return s.copy(status = Status.OVER, winner = winner)
    }

    private fun <T> List<T>.replace(
        index: Int,
        value: T,
    ): List<T> = toMutableList().also { it[index] = value }

    private fun List<Int>.withBit(
        seat: Int,
        suit: Suit,
        on: Boolean,
    ): List<Int> {
        val bit = 1 shl suit.ordinal
        return replace(seat, if (on) this[seat] or bit else this[seat] and bit.inv())
    }
}
