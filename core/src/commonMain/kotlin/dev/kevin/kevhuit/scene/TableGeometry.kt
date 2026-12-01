package dev.kevin.kevhuit.scene

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

data class Pt(
    val x: Float,
    val y: Float,
)

/** Rectangle à l'écran : coin haut-gauche et taille. */
data class Box(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
) {
    val center: Pt get() = Pt(x + w / 2, y + h / 2)
}

/** Un endroit de la table où une carte peut se trouver. */
sealed interface Spot {
    /** Dans la main de [seat], à la position [index]. */
    data class Hand(
        val seat: Int,
        val index: Int,
    ) : Spot

    data object Pile : Spot

    data object Discard : Spot
}

/**
 * Géométrie de la table pour une surface de [width] x [height] pixels, toujours au même endroit :
 * les adversaires en rang en haut (dans l'ordre du jeu, de gauche à droite), la pioche et la défausse
 * au milieu, la main du joueur [viewer] en bas, en éventail sur une ou plusieurs rangées.
 * [minTarget] est la plus petite cible tactile admise (44 dp en pixels) : les cartes ne se chevauchent
 * jamais au point de passer en dessous.
 */
class TableGeometry(
    val width: Float,
    val height: Float,
    val players: Int,
    val viewer: Int,
    private val minTarget: Float,
) {
    private val margin = width * MARGIN

    /** Taille d'une carte de la main et de la table. */
    val cardW: Float = max(min(width * CARD_SHARE, height * CARD_HEIGHT_SHARE), minTarget * 1.2f)
    val cardH: Float = cardW * RATIO

    /** Bande des adversaires. */
    val seatsBottom: Float = height * SEATS_SHARE

    /** Diamètre d'un portrait d'adversaire. */
    val avatar: Float = min(seatsBottom * AVATAR_SHARE, width / (players.coerceAtLeast(2) * AVATAR_ROOM))

    val center: Pt = Pt(width / 2, seatsBottom + (height * HAND_TOP_SHARE - seatsBottom) / 2)
    val pile: Pt = Pt(center.x - cardW * PILE_GAP, center.y)
    val discard: Pt = Pt(center.x + cardW * PILE_GAP, center.y)

    /** Haut de la zone de la main. */
    val handTop: Float = height * HAND_TOP_SHARE

    private val handWidth = width - 2 * margin
    private val rowStep = max(cardH * ROW_SHARE, minTarget)

    /** Rang (0 = moi, puis dans le sens du jeu) d'une place vue depuis [viewer]. */
    fun relative(seat: Int): Int = (seat - viewer).mod(players)

    /** Centre du portrait de l'adversaire assis à [seat]. */
    fun seat(seat: Int): Pt {
        val rel = relative(seat)
        if (rel == 0) return Pt(width / 2, height - cardH / 2)
        val count = players - 1
        val slot = width / count
        return Pt(slot * (rel - 1) + slot / 2, seatsBottom * SEAT_Y)
    }

    /** Cartes par rangée pour une main de [count] cartes. */
    fun perRow(count: Int): Int {
        val fit = floor((handWidth - cardW) / minTarget).toInt() + 1
        return min(count.coerceAtLeast(1), fit.coerceAtLeast(1))
    }

    fun rows(count: Int): Int = (count + perRow(count) - 1) / perRow(count)

    /** Écart horizontal entre deux cartes voisines d'une rangée de [inRow] cartes. */
    private fun step(inRow: Int): Float = if (inRow <= 1) 0f else min((handWidth - cardW) / (inRow - 1), max(cardW * SPREAD, minTarget))

    private fun rowSize(
        row: Int,
        count: Int,
    ): Int = min(perRow(count), count - row * perRow(count))

    /** Haut de la première rangée : la main reste posée au bas de l'écran. */
    private fun firstRowTop(count: Int): Float {
        val rows = rows(count)
        val bottom = height - margin * BOTTOM_PAD
        // Une très longue main monte au-dessus de sa zone, jamais sur la pioche.
        return max(center.y + cardH / 2 + margin, bottom - cardH - (rows - 1) * rowStep)
    }

    /** Emplacement de la carte [index] d'une main de [count] cartes. */
    fun handCard(
        index: Int,
        count: Int,
    ): Box {
        val per = perRow(count)
        val row = index / per
        val col = index % per
        val inRow = rowSize(row, count)
        val s = step(inRow)
        val left = (width - (cardW + s * (inRow - 1))) / 2
        return Box(left + col * s, firstRowTop(count) + row * rowStep, cardW, cardH)
    }

    /** Partie visible (et touchable) de la carte [index] : les voisines la recouvrent en partie. */
    fun handTarget(
        index: Int,
        count: Int,
    ): Box {
        val card = handCard(index, count)
        val per = perRow(count)
        val row = index / per
        val inRow = rowSize(row, count)
        val lastInRow = index % per == inRow - 1
        val lastRow = row == rows(count) - 1
        val w = if (lastInRow) card.w else step(inRow)
        val h = if (lastRow) card.h else rowStep
        return Box(card.x, card.y, w, h)
    }

    /** Centre d'un endroit de la table ; [count] est la taille de la main concernée. */
    fun spot(
        spot: Spot,
        count: Int,
    ): Pt =
        when (spot) {
            Spot.Pile -> pile
            Spot.Discard -> discard
            is Spot.Hand ->
                if (relative(spot.seat) ==
                    0
                ) {
                    handCard(spot.index.coerceIn(0, max(0, count - 1)), count).center
                } else {
                    seat(spot.seat)
                }
        }

    /** Boîte de la pioche (cible tactile). */
    val pileBox: Box get() = Box(pile.x - cardW / 2, pile.y - cardH / 2, cardW, cardH)

    val discardBox: Box get() = Box(discard.x - cardW / 2, discard.y - cardH / 2, cardW, cardH)

    companion object {
        /** Hauteur sur largeur d'une carte. */
        const val RATIO = 1.45f
        private const val MARGIN = 0.035f
        private const val CARD_SHARE = 0.2f
        private const val CARD_HEIGHT_SHARE = 0.105f
        private const val SEATS_SHARE = 0.22f
        private const val AVATAR_SHARE = 0.52f
        private const val AVATAR_ROOM = 1.9f
        private const val SEAT_Y = 0.4f
        private const val HAND_TOP_SHARE = 0.6f
        private const val PILE_GAP = 0.75f
        private const val ROW_SHARE = 0.55f
        private const val SPREAD = 0.78f
        private const val BOTTOM_PAD = 0.6f

        fun lerp(
            a: Pt,
            b: Pt,
            t: Float,
        ): Pt = Pt(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

        fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)
    }
}
