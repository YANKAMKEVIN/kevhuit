package dev.kevin.kevhuit.scene

import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.domain.model.TableEvent
import dev.kevin.kevhuit.domain.model.TableState

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val playMs: Long = 300,
    val drawMs: Long = 260,
    val drawGapMs: Long = 110,
    val burstMs: Long = 900,
    val shuffleMs: Long = 450,
    /** Temps de réflexion affiché d'un adversaire avant son coup. */
    val thinkMs: Long = 650,
    val shakeMs: Long = 320,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0, 0, 0)
    }
}

/** Une carte en vol d'un endroit à un autre. */
data class Flight(
    val card: Card,
    val from: Spot,
    val to: Spot,
    val start: Long,
    val duration: Long,
    /** Face visible pour celui qui tient le téléphone. */
    val faceUp: Boolean,
)

/** Où en est une carte en vol à un instant donné. */
data class FlightPose(
    val flight: Flight,
    val progress: Float,
)

/** Petits effets de table : bulle au-dessus d'une place, ou éclat au milieu. */
enum class BurstKind { SUIT, SKIP, REVERSE, ANNOUNCE, FORGOT, PENALTY, SHUFFLE, PASS, WIN }

data class Burst(
    val kind: BurstKind,
    /** Place concernée (-1 : le milieu de la table). */
    val seat: Int,
    val start: Long,
    val duration: Long,
    val suit: Suit? = null,
    val amount: Int = 0,
)

data class BurstPose(
    val burst: Burst,
    val progress: Float,
)

enum class CueKind { PLAY, DRAW, SHUFFLE, SUIT, SKIP, REVERSE, ANNOUNCE, PENALTY }

/** Un son à jouer à l'instant [at]. */
data class Cue(
    val at: Long,
    val kind: CueKind,
)

/**
 * La scène animée de la table, en Kotlin pur : elle transforme les événements des règles en une
 * chronologie (cartes qui volent de la main à la défausse, de la pioche aux mains, bulles « Passe ! »,
 * « Dernière ! », éclat de couleur d'un 8) que l'écran lit à chaque image. Les coups s'enchaînent sans
 * se chevaucher : chacun commence quand le précédent a fini.
 */
class TableScene(
    private val timing: Timing = Timing(),
) {
    private val flights = ArrayList<Flight>()
    private val bursts = ArrayList<Burst>()
    private var cursor = PAST
    private var shakeAt = PAST
    private var shakeCard: Card? = null

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Oublie les animations (reprise, nouvelle donne). */
    fun reset() {
        flights.clear()
        bursts.clear()
        cursor = PAST
        settleAt = PAST
        shakeCard = null
    }

    /**
     * Programme les animations d'un coup joué à partir de l'état [before], à l'instant [now] ; le
     * joueur [viewer] voit ses propres cartes piochées face visible. Renvoie les sons, dans l'ordre.
     */
    fun apply(
        before: TableState,
        events: List<TableEvent>,
        now: Long,
        viewer: Int,
    ): List<Cue> {
        prune(now)
        val hands = before.hands.map { it.toMutableList() }
        var t = maxOf(now, cursor)
        val cues = ArrayList<Cue>()
        for (event in events) {
            when (event) {
                is TableEvent.Played -> {
                    val hand = hands[event.seat]
                    val index = slot(hand, event.card, event.seat == viewer)
                    hand.remove(event.card)
                    flights += Flight(event.card, Spot.Hand(event.seat, index), Spot.Discard, t, timing.playMs, faceUp = true)
                    cues += Cue(t, CueKind.PLAY)
                    t += timing.playMs
                    if (event.card.rank == Rank.HUIT && event.suit != event.card.suit) {
                        bursts += Burst(BurstKind.SUIT, -1, t, timing.burstMs, suit = event.suit)
                        cues += Cue(t, CueKind.SUIT)
                    }
                }
                is TableEvent.Drew -> {
                    if (event.forced) {
                        bursts += Burst(BurstKind.PENALTY, event.seat, t, timing.burstMs, amount = event.cards.size)
                        cues += Cue(t, CueKind.PENALTY)
                    }
                    val hand = hands[event.seat]
                    event.cards.forEachIndexed { i, card ->
                        val at = t + i * timing.drawGapMs
                        val mine = event.seat == viewer
                        hand += card
                        flights += Flight(card, Spot.Pile, Spot.Hand(event.seat, slot(hand, card, mine)), at, timing.drawMs, mine)
                        cues += Cue(at, CueKind.DRAW)
                    }
                    t += (event.cards.size - 1).coerceAtLeast(0) * timing.drawGapMs + timing.drawMs
                }
                is TableEvent.Reshuffled -> {
                    bursts += Burst(BurstKind.SHUFFLE, -1, t, timing.shuffleMs, amount = event.count)
                    cues += Cue(t, CueKind.SHUFFLE)
                    t += timing.shuffleMs
                }
                is TableEvent.Announced -> {
                    bursts += Burst(BurstKind.ANNOUNCE, event.seat, t, timing.burstMs)
                    cues += Cue(t, CueKind.ANNOUNCE)
                }
                is TableEvent.Forgot -> bursts += Burst(BurstKind.FORGOT, event.seat, t, timing.burstMs)
                is TableEvent.Skipped -> {
                    bursts += Burst(BurstKind.SKIP, event.seat, t, timing.burstMs)
                    cues += Cue(t, CueKind.SKIP)
                }
                is TableEvent.Reversed -> {
                    bursts += Burst(BurstKind.REVERSE, -1, t, timing.burstMs, amount = event.direction)
                    cues += Cue(t, CueKind.REVERSE)
                }
                is TableEvent.Passed -> bursts += Burst(BurstKind.PASS, event.seat, t, timing.burstMs)
                is TableEvent.Won -> bursts += Burst(BurstKind.WIN, event.seat, t, timing.burstMs)
            }
        }
        cursor = t
        settle(t)
        bursts.forEach { settle(it.start + it.duration) }
        return cues
    }

    /** Rang d'une carte dans la main telle qu'elle est montrée (triée pour le joueur du bas). */
    private fun slot(
        hand: List<Card>,
        card: Card,
        sorted: Boolean,
    ): Int = (if (sorted) HandOrder.of(hand) else hand).indexOf(card).coerceAtLeast(0)

    /** La carte [card] refusée tremble à l'instant [now]. */
    fun shake(
        card: Card?,
        now: Long,
    ) {
        shakeCard = card
        shakeAt = now
        settle(now + timing.shakeMs)
    }

    /** Tremblement de [card] (0..1, ou -1 s'il ne tremble pas). */
    fun shaking(
        card: Card,
        now: Long,
    ): Float = if (card == shakeCard && now < shakeAt + timing.shakeMs) ratio(now, shakeAt, timing.shakeMs) else -1f

    private fun settle(at: Long) {
        if (at > settleAt) settleAt = at
    }

    /** Oublie ce qui est fini depuis longtemps (la liste reste courte pendant toute la donne). */
    private fun prune(now: Long) {
        flights.removeAll { it.start + it.duration < now }
        bursts.removeAll { it.start + it.duration < now }
    }

    fun animating(now: Long): Boolean = now < settleAt

    /** Instant où le dernier coup programmé aura fini de s'animer. */
    val busyUntil: Long get() = cursor

    /** Cartes en route (y compris celles qui attendent leur départ, posées à leur point de départ). */
    fun flying(now: Long): List<FlightPose> =
        flights.filter { now < it.start + it.duration }.map { FlightPose(it, ratio(now, it.start, it.duration)) }

    /** Cartes pas encore arrivées : on ne les dessine pas à leur destination. */
    fun inFlight(now: Long): Set<Card> = flights.filter { now < it.start + it.duration }.mapTo(HashSet()) { it.card }

    fun bursts(now: Long): List<BurstPose> =
        bursts.filter { now >= it.start && now < it.start + it.duration }.map { BurstPose(it, ratio(now, it.start, it.duration)) }

    private fun ratio(
        now: Long,
        start: Long,
        duration: Long,
    ): Float = if (duration <= 0) 1f else ((now - start).toFloat() / duration).coerceIn(0f, 1f)

    private companion object {
        const val PAST = Long.MIN_VALUE / 4
    }
}

/** Ordre d'affichage de la main du joueur : par enseigne, puis de l'as au roi. */
object HandOrder {
    fun of(hand: List<Card>): List<Card> = hand.sortedWith(compareBy({ it.suit.ordinal }, { it.rank.ordinal }))
}
