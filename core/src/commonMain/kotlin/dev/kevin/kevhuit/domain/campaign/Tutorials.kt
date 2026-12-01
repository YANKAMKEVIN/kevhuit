package dev.kevin.kevhuit.domain.campaign

import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Rig
import dev.kevin.kevhuit.domain.model.Suit

/** Ce que le premier passage d'un défi apprend au joueur : une règle à la fois, en jouant. */
enum class Lesson {
    /** Poser une carte de la même couleur. */
    PLAY,

    /** Rien ne va : piocher, puis poser la carte piochée. */
    DRAW,

    /** Le 8 se pose sur tout et change la couleur. */
    EIGHT,

    /** Le 2 fait piocher le suivant. */
    TWO,

    /** Le valet saute le suivant. */
    JACK,

    /** L'as inverse le sens. */
    ACE,

    /** Annoncer « Dernière ! » en posant l'avant-dernière carte. */
    ANNOUNCE,
}

/** Une donne arrangée qui apprend une règle : les cartes, et la suite de coups que la main fantôme montre. */
data class Tutorial(
    val lesson: Lesson,
    val opponents: List<Opponent>,
    val rig: Rig,
    val script: List<Action>,
)

/** Les sept donnes arrangées de la campagne (défis 1, 2, 11, 21, 31, 41 et 51). */
object Tutorials {
    private fun c(
        rank: Rank,
        suit: Suit,
    ) = Card(suit, rank)

    private val awaHand =
        listOf(c(Rank.TROIS, Suit.TAMBOUR), c(Rank.CINQ, Suit.CAURI), c(Rank.ROI, Suit.SOLEIL), c(Rank.DAME, Suit.TAMBOUR))

    val BY_NUMBER: Map<Int, Tutorial> =
        mapOf(
            // Un geste : le 7 de cauri va sur le 4 de cauri, et la main est vide.
            1 to
                Tutorial(
                    Lesson.PLAY,
                    listOf(Opponent.AWA),
                    Rig(listOf(listOf(c(Rank.SEPT, Suit.CAURI)), awaHand), c(Rank.QUATRE, Suit.CAURI)),
                    listOf(Action.Play(c(Rank.SEPT, Suit.CAURI))),
                ),
            // Rien ne va : on pioche un 9 de feuille, on le pose ; puis le 9 de soleil passe sur le 9.
            2 to
                Tutorial(
                    Lesson.DRAW,
                    listOf(Opponent.AWA),
                    Rig(
                        listOf(listOf(c(Rank.NEUF, Suit.SOLEIL)), awaHand),
                        c(Rank.SIX, Suit.FEUILLE),
                        listOf(c(Rank.NEUF, Suit.FEUILLE), c(Rank.DIX, Suit.TAMBOUR)),
                    ),
                    listOf(Action.Draw, Action.Play(c(Rank.NEUF, Suit.FEUILLE)), Action.Play(c(Rank.NEUF, Suit.SOLEIL))),
                ),
            // Seul le 8 passe : il demande le soleil, Awa n'en a pas, le 4 de soleil termine.
            11 to
                Tutorial(
                    Lesson.EIGHT,
                    listOf(Opponent.AWA),
                    Rig(
                        listOf(
                            listOf(c(Rank.HUIT, Suit.CAURI), c(Rank.QUATRE, Suit.SOLEIL)),
                            listOf(
                                c(Rank.TROIS, Suit.TAMBOUR),
                                c(Rank.CINQ, Suit.CAURI),
                                c(Rank.DAME, Suit.TAMBOUR),
                                c(Rank.DIX, Suit.FEUILLE),
                            ),
                        ),
                        c(Rank.SIX, Suit.TAMBOUR),
                        listOf(c(Rank.SEPT, Suit.CAURI)),
                    ),
                    listOf(Action.Play(c(Rank.HUIT, Suit.CAURI), Suit.SOLEIL), Action.Play(c(Rank.QUATRE, Suit.SOLEIL))),
                ),
            // Le 2 fait piocher Awa ; le 9 de feuille termine.
            21 to
                Tutorial(
                    Lesson.TWO,
                    listOf(Opponent.AWA),
                    Rig(
                        listOf(listOf(c(Rank.DEUX, Suit.FEUILLE), c(Rank.NEUF, Suit.FEUILLE)), awaHand),
                        c(Rank.CINQ, Suit.FEUILLE),
                        listOf(c(Rank.DIX, Suit.TAMBOUR), c(Rank.QUATRE, Suit.CAURI)),
                    ),
                    listOf(Action.Play(c(Rank.DEUX, Suit.FEUILLE)), Action.Play(c(Rank.NEUF, Suit.FEUILLE))),
                ),
            // Le valet saute Awa : on rejoue tout de suite.
            31 to
                Tutorial(
                    Lesson.JACK,
                    listOf(Opponent.AWA),
                    Rig(listOf(listOf(c(Rank.VALET, Suit.SOLEIL), c(Rank.TROIS, Suit.SOLEIL)), awaHand), c(Rank.SEPT, Suit.SOLEIL)),
                    listOf(Action.Play(c(Rank.VALET, Suit.SOLEIL)), Action.Play(c(Rank.TROIS, Suit.SOLEIL))),
                ),
            // L'as inverse le sens : Moussa joue avant Awa.
            41 to
                Tutorial(
                    Lesson.ACE,
                    listOf(Opponent.AWA, Opponent.MOUSSA),
                    Rig(
                        listOf(
                            listOf(c(Rank.AS, Suit.CAURI), c(Rank.SIX, Suit.CAURI)),
                            listOf(
                                c(Rank.QUATRE, Suit.FEUILLE),
                                c(Rank.SEPT, Suit.SOLEIL),
                                c(Rank.DIX, Suit.TAMBOUR),
                                c(Rank.CINQ, Suit.SOLEIL),
                            ),
                            listOf(
                                c(Rank.TROIS, Suit.TAMBOUR),
                                c(Rank.CINQ, Suit.FEUILLE),
                                c(Rank.ROI, Suit.SOLEIL),
                                c(Rank.NEUF, Suit.SOLEIL),
                            ),
                        ),
                        c(Rank.DIX, Suit.CAURI),
                        listOf(c(Rank.QUATRE, Suit.TAMBOUR), c(Rank.NEUF, Suit.FEUILLE)),
                    ),
                    listOf(Action.Play(c(Rank.AS, Suit.CAURI)), Action.Play(c(Rank.SIX, Suit.CAURI))),
                ),
            // Deux cartes en main : on annonce « Dernière ! » en posant la première.
            51 to
                Tutorial(
                    Lesson.ANNOUNCE,
                    listOf(Opponent.AWA, Opponent.MOUSSA, Opponent.FANTA),
                    Rig(
                        listOf(
                            listOf(c(Rank.CINQ, Suit.TAMBOUR), c(Rank.ROI, Suit.TAMBOUR)),
                            listOf(
                                c(Rank.TROIS, Suit.CAURI),
                                c(Rank.SIX, Suit.FEUILLE),
                                c(Rank.DAME, Suit.SOLEIL),
                                c(Rank.QUATRE, Suit.CAURI),
                            ),
                            listOf(
                                c(Rank.DIX, Suit.SOLEIL),
                                c(Rank.TROIS, Suit.FEUILLE),
                                c(Rank.SIX, Suit.CAURI),
                                c(Rank.DAME, Suit.CAURI),
                            ),
                            listOf(
                                c(Rank.QUATRE, Suit.SOLEIL),
                                c(Rank.SEPT, Suit.CAURI),
                                c(Rank.DIX, Suit.FEUILLE),
                                c(Rank.NEUF, Suit.CAURI),
                            ),
                        ),
                        c(Rank.NEUF, Suit.TAMBOUR),
                        listOf(c(Rank.SIX, Suit.SOLEIL), c(Rank.QUATRE, Suit.FEUILLE), c(Rank.TROIS, Suit.SOLEIL)),
                    ),
                    listOf(Action.Play(c(Rank.CINQ, Suit.TAMBOUR), announce = true), Action.Play(c(Rank.ROI, Suit.TAMBOUR))),
                ),
        )
}
