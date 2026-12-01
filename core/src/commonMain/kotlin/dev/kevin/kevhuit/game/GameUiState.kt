package dev.kevin.kevhuit.game

import dev.kevin.kevhuit.domain.ai.Advice
import dev.kevin.kevhuit.domain.campaign.Lesson
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Refusal
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.domain.model.TableSetup
import dev.kevin.kevhuit.domain.model.TableState
import dev.kevin.kevhuit.domain.session.Tip
import dev.kevin.kevhuit.scene.CueKind

/** Ce qu'on joue : un défi de la campagne, le défi du jour, ou une partie libre (seul ou à deux). */
sealed interface GameMode {
    data class Challenge(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode

    data class Table(
        val setup: TableSetup,
        val seed: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus la table (la table ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    /** Un 8 vient d'être choisi : quelle couleur demander ? */
    data class ChooseSuit(
        val card: Card,
    ) : Overlay

    /** À deux sur le même écran : passer le téléphone sans montrer sa main. */
    data class Handover(
        /** Joueur humain (0 ou 1) qui doit prendre le téléphone. */
        val human: Int,
    ) : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Défis restants avant le prochain coffre (campagne seulement). */
        val toChest: Int,
        /** Étape dont le coffre vient de s'ouvrir (avec un nouveau dos de cartes), ou -1. */
        val chest: Int,
        /** Règle qui arrive au défi suivant. */
        val unlocks: Rule?,
        /** Série de jours après ce défi du jour, ou 0. */
        val streak: Int,
        /** À deux : le joueur humain (0 ou 1) qui gagne ; sinon 0. */
        val human: Int,
        val turns: Int,
        val hints: Int,
        val seed: Long,
        val fingerprint: String,
    ) : Overlay

    data class Lost(
        val winner: Opponent,
        /** La règle à retenir. */
        val tip: Tip,
        val seed: Long,
        val fingerprint: String,
    ) : Overlay
}

/** Ce que la main fantôme montre pendant un tutoriel. */
sealed interface Pointer {
    data class AtCard(
        val card: Card,
    ) : Pointer

    data object AtPile : Pointer

    data object AtAnnounce : Pointer

    data class AtSuit(
        val suit: Suit,
    ) : Pointer
}

/** Un coup refusé : l'écran dit pourquoi, la carte tremble. */
data class Refused(
    val reason: Refusal,
    val card: Card?,
    /** Change à chaque refus, pour rejouer l'effet. */
    val stamp: Int,
)

data class GameUiState(
    val mode: GameMode,
    val table: TableState,
    /** Place dont la main est montrée en bas (à deux, celle du joueur qui tient le téléphone). */
    val viewer: Int = 0,
    /** Cartes du joueur du bas qu'il peut poser maintenant. */
    val playable: Set<Card> = emptySet(),
    /** C'est au joueur du bas de jouer. */
    val myTurn: Boolean = false,
    /** Place de l'adversaire qui réfléchit, ou `null`. */
    val thinking: Int? = null,
    /** « Dernière ! » est armée pour la prochaine carte posée. */
    val announce: Boolean = false,
    /** Le bouton « Dernière ! » sert maintenant (règle active, deux cartes en main, à moi). */
    val canAnnounce: Boolean = false,
    val hint: Advice? = null,
    val refused: Refused? = null,
    val lesson: Lesson? = null,
    val pointer: Pointer? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine règle de la campagne, annoncée sous la table. */
    val upcoming: Rule? = null,
    val seed: Long = 0,
    val fingerprint: String = "",
)

sealed interface GameEvent {
    data class CardTapped(
        val card: Card,
    ) : GameEvent

    data class SuitChosen(
        val suit: Suit,
    ) : GameEvent

    data object SuitDismissed : GameEvent

    data object PileTapped : GameEvent

    data object PassClicked : GameEvent

    data object AnnounceClicked : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HandoverConfirmed : GameEvent

    /** Gérés par l'écran (navigation) : défi suivant ou nouvelle donne, et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations de la table (fournis par l'appli, muets en test). */
interface TableFeedback {
    fun cue(kind: CueKind)

    fun refused()

    fun hint()

    fun turn()

    fun win()

    fun lose()

    object Silent : TableFeedback {
        override fun cue(kind: CueKind) = Unit

        override fun refused() = Unit

        override fun hint() = Unit

        override fun turn() = Unit

        override fun win() = Unit

        override fun lose() = Unit
    }
}
