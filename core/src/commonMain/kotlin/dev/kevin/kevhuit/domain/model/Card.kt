package dev.kevin.kevhuit.domain.model

/**
 * Les quatre enseignes du jeu. Chacune a sa couleur ET son symbole dessiné (jamais la couleur seule) :
 * le cauri (coquillage), le tambour, la feuille et le soleil.
 */
enum class Suit { CAURI, TAMBOUR, FEUILLE, SOLEIL }

/** Les treize valeurs, de l'as au roi. [points] sert au décompte d'une main restante. */
enum class Rank(
    val short: String,
    val points: Int,
) {
    AS("A", 1),
    DEUX("2", 2),
    TROIS("3", 3),
    QUATRE("4", 4),
    CINQ("5", 5),
    SIX("6", 6),
    SEPT("7", 7),
    HUIT("8", 50),
    NEUF("9", 9),
    DIX("10", 10),
    VALET("V", 10),
    DAME("D", 10),
    ROI("R", 10),
}

/** Une carte du jeu de 52. Son [id] (0..51) sert à la sauvegarde et à l'empreinte de la donne. */
data class Card(
    val suit: Suit,
    val rank: Rank,
) {
    val id: Int get() = suit.ordinal * RANKS + rank.ordinal

    override fun toString(): String = "${rank.short}-${suit.name.lowercase()}"

    companion object {
        const val RANKS = 13
        const val DECK = 52

        fun of(id: Int): Card = Card(Suit.entries[id / RANKS], Rank.entries[id % RANKS])

        /** Le jeu complet, dans l'ordre (enseigne par enseigne, de l'as au roi). */
        val ALL: List<Card> = List(DECK) { of(it) }
    }
}

/** Règles de quartier, activables une à une (la campagne les introduit dans cet ordre). */
enum class Rule {
    /** Le 8 se pose sur tout et change la couleur demandée. */
    HUIT,

    /** Le 2 fait piocher deux cartes au suivant (qui peut renvoyer avec un autre 2 : ça s'additionne). */
    DEUX,

    /** Le valet fait sauter le tour du suivant. */
    VALET,

    /** L'as inverse le sens du jeu (à deux, il fait rejouer). */
    AS,

    /** Qui pose son avant-dernière carte doit annoncer « Dernière ! », sinon il pioche deux cartes. */
    ANNONCE,
}

/** Un ensemble de règles actives. */
data class RuleSet(
    val active: Set<Rule> = emptySet(),
) {
    operator fun contains(rule: Rule): Boolean = rule in active

    /** Encodage compact (un bit par règle) pour la sauvegarde. */
    val mask: Int get() = active.fold(0) { m, r -> m or (1 shl r.ordinal) }

    companion object {
        val BASE = RuleSet()
        val ALL = RuleSet(Rule.entries.toSet())

        fun of(vararg rules: Rule) = RuleSet(rules.toSet())

        fun fromMask(mask: Int) = RuleSet(Rule.entries.filter { mask and (1 shl it.ordinal) != 0 }.toSet())
    }
}
