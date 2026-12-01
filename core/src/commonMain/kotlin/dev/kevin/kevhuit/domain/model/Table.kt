package dev.kevin.kevhuit.domain.model

/** Les quatre adversaires, du plus tendre au plus redoutable. */
enum class Opponent {
    /** Awa joue à l'instinct : un hasard pondéré, et elle oublie parfois d'annoncer. */
    AWA,

    /** Moussa est pressé : il pose sa plus grosse carte, 8 compris, dès qu'il peut. */
    MOUSSA,

    /** Tantie Fanta garde ses 8 pour la fin et fait piocher qui s'approche de la victoire. */
    FANTA,

    /** Le doyen Kofi compte les cartes : il sait quelles couleurs manquent à ses voisins. */
    KOFI,
}

/** Qui est assis à une place de la table. */
sealed interface Seat {
    /** Un joueur humain ; [index] le distingue à deux sur le même écran (0 ou 1). */
    data class Human(
        val index: Int = 0,
    ) : Seat

    data class Bot(
        val opponent: Opponent,
    ) : Seat
}

/**
 * Tout ce qui définit une donne : les places (la 0 est en bas de l'écran), les règles, la taille des
 * mains et la graine du mélange. Même configuration, mêmes coups : même partie, à la carte près.
 */
data class TableConfig(
    val seats: List<Seat>,
    val rules: RuleSet,
    val handSize: Int,
    val seed: Long,
    /** Donne arrangée (tutoriels) : mains imposées et premières cartes de la pioche. */
    val rig: Rig? = null,
) {
    val players: Int get() = seats.size
}

/** Donne arrangée : cartes imposées, le reste est mélangé avec la graine. */
data class Rig(
    /** Main imposée de chaque place (les places sans main imposée sont complétées). */
    val hands: List<List<Card>>,
    /** Carte retournée au départ. */
    val top: Card,
    /** Premières cartes de la pioche, dans l'ordre. */
    val pile: List<Card> = emptyList(),
)

enum class Status { PLAYING, OVER }

/**
 * État d'une donne. La pioche se lit par le début ([pile] premier = prochaine carte piochée),
 * la défausse par la fin ([discard] dernier = carte visible).
 */
data class TableState(
    val config: TableConfig,
    val hands: List<List<Card>>,
    val pile: List<Card>,
    val discard: List<Card>,
    /** Couleur demandée : celle de la carte visible, ou celle choisie avec un 8. */
    val suit: Suit,
    val turn: Int,
    /** Sens du jeu : +1 (sens des aiguilles d'une montre) ou -1. */
    val direction: Int = 1,
    /** Cartes à piocher accumulées par des 2. */
    val penalty: Int = 0,
    /** Carte que le joueur du tour vient de piocher et peut encore poser. */
    val drawn: Card? = null,
    /** Mélanges de la défausse déjà faits (chacun a sa propre graine, dérivée de la donne). */
    val reshuffles: Int = 0,
    /** Tours joués depuis la donne. */
    val turns: Int = 0,
    /** Couleurs que chaque place n'a pas pu fournir (un bit par enseigne) : ce que Kofi retient. */
    val voids: List<Int> = List(config.players) { 0 },
    val status: Status = Status.PLAYING,
    val winner: Int? = null,
) {
    val top: Card get() = discard.last()

    fun handOf(seat: Int): List<Card> = hands[seat]

    fun next(
        from: Int = turn,
        steps: Int = 1,
    ): Int = (from + direction * steps).mod(config.players)
}

/** Ce qu'un joueur peut faire à son tour. */
sealed interface Action {
    /** Poser [card] ; [suit] est la couleur demandée après un 8 ; [announce] dit « Dernière ! ». */
    data class Play(
        val card: Card,
        val suit: Suit? = null,
        val announce: Boolean = false,
    ) : Action

    /** Piocher (une carte, ou toute la pénalité accumulée par des 2). */
    data object Draw : Action

    /** Garder la carte qu'on vient de piocher et passer. */
    data object Pass : Action
}

/** Ce qui s'est passé pendant un coup, dans l'ordre : l'écran l'anime tel quel. */
sealed interface TableEvent {
    data class Played(
        val seat: Int,
        val card: Card,
        /** Couleur demandée après ce coup (changée par un 8). */
        val suit: Suit,
    ) : TableEvent

    data class Drew(
        val seat: Int,
        val cards: List<Card>,
        /** Pioche imposée (2 ou oubli d'annonce) plutôt que choisie. */
        val forced: Boolean,
    ) : TableEvent

    /** La défausse, sauf sa carte visible, redevient la pioche. */
    data class Reshuffled(
        val count: Int,
    ) : TableEvent

    data class Announced(
        val seat: Int,
    ) : TableEvent

    /** Avant-dernière carte posée sans annonce : deux cartes de pénalité suivent. */
    data class Forgot(
        val seat: Int,
    ) : TableEvent

    data class Skipped(
        val seat: Int,
    ) : TableEvent

    data class Reversed(
        val direction: Int,
    ) : TableEvent

    data class Passed(
        val seat: Int,
    ) : TableEvent

    data class Won(
        val seat: Int,
    ) : TableEvent
}

/** Pourquoi un coup est refusé : l'écran l'explique en une phrase. */
enum class Refusal {
    NOT_YOUR_TURN,

    /** Ni la couleur demandée, ni la valeur de la carte visible. */
    NO_MATCH,

    /** Des 2 ont été posés : il faut renvoyer avec un 2 ou piocher. */
    MUST_STACK,

    /** Après une pioche, seule la carte piochée peut être posée. */
    ONLY_DRAWN,

    /** Un 8 demande une couleur. */
    NEEDS_SUIT,

    /** Carte absente de la main. */
    NOT_IN_HAND,

    /** Passer n'a de sens qu'après avoir pioché. */
    CANNOT_PASS,

    GAME_OVER,
}

sealed interface Outcome {
    data class Done(
        val state: TableState,
        val events: List<TableEvent>,
    ) : Outcome

    data class Refused(
        val reason: Refusal,
    ) : Outcome
}
