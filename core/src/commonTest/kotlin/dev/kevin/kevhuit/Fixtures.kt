package dev.kevin.kevhuit

import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Outcome
import dev.kevin.kevhuit.domain.model.Progress
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Rig
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.domain.model.TableConfig
import dev.kevin.kevhuit.domain.model.TableState
import dev.kevin.kevhuit.domain.repository.ProgressRepository
import dev.kevin.kevhuit.domain.rules.Deal
import dev.kevin.kevhuit.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

/** Raccourci : `card("7", Suit.CAURI)`. */
fun card(
    rank: String,
    suit: Suit,
): Card = Card(suit, Rank.entries.first { it.short == rank })

val C = Suit.CAURI
val T = Suit.TAMBOUR
val F = Suit.FEUILLE
val S = Suit.SOLEIL

/** Une donne arrangée : mains et carte visible imposées, pioche dans l'ordre donné. */
fun rigged(
    rules: RuleSet,
    hands: List<List<Card>>,
    top: Card,
    pile: List<Card> = emptyList(),
    seed: Long = 1,
    bots: List<Opponent> = List(hands.size - 1) { Opponent.AWA },
): TableState {
    val seats = listOf<Seat>(Seat.Human()) + bots.map { Seat.Bot(it) }
    return Deal.initial(TableConfig(seats, rules, 0, seed, Rig(hands, top, pile)))
}

fun TableState.done(action: Action): Outcome.Done = Rules.apply(this, action) as Outcome.Done

fun TableState.then(action: Action): TableState = done(action).state

fun play(card: Card) = Action.Play(card)
