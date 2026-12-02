package dev.kevin.kevhuit.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.game.GameUiState
import dev.kevin.kevhuit.resources.Res
import dev.kevin.kevhuit.resources.card_index_as
import dev.kevin.kevhuit.resources.card_index_dame
import dev.kevin.kevhuit.resources.card_index_roi
import dev.kevin.kevhuit.resources.card_index_valet
import dev.kevin.kevhuit.resources.card_label
import dev.kevin.kevhuit.resources.discard_asked
import dev.kevin.kevhuit.resources.discard_label
import dev.kevin.kevhuit.resources.opponent_awa
import dev.kevin.kevhuit.resources.opponent_awa_text
import dev.kevin.kevhuit.resources.opponent_fanta
import dev.kevin.kevhuit.resources.opponent_fanta_text
import dev.kevin.kevhuit.resources.opponent_kofi
import dev.kevin.kevhuit.resources.opponent_kofi_text
import dev.kevin.kevhuit.resources.opponent_moussa
import dev.kevin.kevhuit.resources.opponent_moussa_text
import dev.kevin.kevhuit.resources.pile_label
import dev.kevin.kevhuit.resources.player_name
import dev.kevin.kevhuit.resources.rank_as
import dev.kevin.kevhuit.resources.rank_dame
import dev.kevin.kevhuit.resources.rank_roi
import dev.kevin.kevhuit.resources.rank_valet
import dev.kevin.kevhuit.resources.rule_annonce
import dev.kevin.kevhuit.resources.rule_annonce_text
import dev.kevin.kevhuit.resources.rule_as
import dev.kevin.kevhuit.resources.rule_as_text
import dev.kevin.kevhuit.resources.rule_deux
import dev.kevin.kevhuit.resources.rule_deux_text
import dev.kevin.kevhuit.resources.rule_huit
import dev.kevin.kevhuit.resources.rule_huit_text
import dev.kevin.kevhuit.resources.rule_valet
import dev.kevin.kevhuit.resources.rule_valet_text
import dev.kevin.kevhuit.resources.stage_0
import dev.kevin.kevhuit.resources.stage_1
import dev.kevin.kevhuit.resources.stage_2
import dev.kevin.kevhuit.resources.stage_3
import dev.kevin.kevhuit.resources.stage_4
import dev.kevin.kevhuit.resources.stage_5
import dev.kevin.kevhuit.resources.state_playable
import dev.kevin.kevhuit.resources.state_waiting
import dev.kevin.kevhuit.resources.suit_cauri
import dev.kevin.kevhuit.resources.suit_feuille
import dev.kevin.kevhuit.resources.suit_soleil
import dev.kevin.kevhuit.resources.suit_tambour
import dev.kevin.kevhuit.resources.win_title_0
import dev.kevin.kevhuit.resources.win_title_1
import dev.kevin.kevhuit.resources.win_title_2
import dev.kevin.kevhuit.resources.win_title_3
import dev.kevin.kevhuit.resources.win_title_4
import dev.kevin.kevhuit.resources.win_title_5
import dev.kevin.kevhuit.resources.win_title_6
import dev.kevin.kevhuit.resources.win_title_7
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Nom d'une enseigne (la couleur n'est jamais seule : symbole à l'écran, nom à l'oral). */
val Suit.label: StringResource
    get() =
        when (this) {
            Suit.CAURI -> Res.string.suit_cauri
            Suit.TAMBOUR -> Res.string.suit_tambour
            Suit.FEUILLE -> Res.string.suit_feuille
            Suit.SOLEIL -> Res.string.suit_soleil
        }

/** Nom d'une valeur, tel qu'on le dit : « as », « 7 », « valet ». */
@Composable
fun rankName(rank: Rank): String =
    when (rank) {
        Rank.AS -> stringResource(Res.string.rank_as)
        Rank.VALET -> stringResource(Res.string.rank_valet)
        Rank.DAME -> stringResource(Res.string.rank_dame)
        Rank.ROI -> stringResource(Res.string.rank_roi)
        else -> rank.short
    }

/** Valeur écrite dans le coin d'une carte : « V », « D », « R » en français, « J », « Q », « K » ailleurs. */
@Composable
fun cardIndex(rank: Rank): String =
    when (rank) {
        Rank.AS -> stringResource(Res.string.card_index_as)
        Rank.VALET -> stringResource(Res.string.card_index_valet)
        Rank.DAME -> stringResource(Res.string.card_index_dame)
        Rank.ROI -> stringResource(Res.string.card_index_roi)
        else -> rank.short
    }

/** Les treize valeurs écrites dans la langue en cours, pour le dessin des cartes (hors composition). */
@Composable
fun cardIndices(): Map<Rank, String> = Rank.entries.associateWith { cardIndex(it) }

/** « 8 de cauri » pour les lecteurs d'écran et les conseils. */
@Composable
fun cardLabel(card: Card): String = stringResource(Res.string.card_label, rankName(card.rank), stringResource(card.suit.label))

val Opponent.label: StringResource
    get() =
        when (this) {
            Opponent.AWA -> Res.string.opponent_awa
            Opponent.MOUSSA -> Res.string.opponent_moussa
            Opponent.FANTA -> Res.string.opponent_fanta
            Opponent.KOFI -> Res.string.opponent_kofi
        }

/** Sa façon de jouer, en une phrase. */
val Opponent.blurb: StringResource
    get() =
        when (this) {
            Opponent.AWA -> Res.string.opponent_awa_text
            Opponent.MOUSSA -> Res.string.opponent_moussa_text
            Opponent.FANTA -> Res.string.opponent_fanta_text
            Opponent.KOFI -> Res.string.opponent_kofi_text
        }

/** Nom de la personne assise à une place : l'adversaire, ou « Joueur 1 / 2 » à deux. */
@Composable
fun seatName(seat: Seat): String =
    when (seat) {
        is Seat.Bot -> stringResource(seat.opponent.label)
        is Seat.Human -> stringResource(Res.string.player_name, seat.index + 1)
    }

val Rule.label: StringResource
    get() =
        when (this) {
            Rule.HUIT -> Res.string.rule_huit
            Rule.DEUX -> Res.string.rule_deux
            Rule.VALET -> Res.string.rule_valet
            Rule.AS -> Res.string.rule_as
            Rule.ANNONCE -> Res.string.rule_annonce
        }

/** La règle expliquée en une phrase. */
val Rule.text: StringResource
    get() =
        when (this) {
            Rule.HUIT -> Res.string.rule_huit_text
            Rule.DEUX -> Res.string.rule_deux_text
            Rule.VALET -> Res.string.rule_valet_text
            Rule.AS -> Res.string.rule_as_text
            Rule.ANNONCE -> Res.string.rule_annonce_text
        }

/** Nom d'une étape de la campagne. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Titres de victoire : ils tournent d'une donne à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }

/** État d'une carte de la main, dit au lecteur d'écran. */
enum class StateText { PLAYABLE, NOT_PLAYABLE }

@Composable
fun stateText(state: StateText): String =
    stringResource(if (state == StateText.PLAYABLE) Res.string.state_playable else Res.string.state_waiting)

@Composable
fun pileLabel(count: Int): String = pluralStringResource(Res.plurals.pile_label, count, count)

/** « Défausse : 7 de feuille », et la couleur demandée quand un 8 l'a changée. */
@Composable
fun discardLabel(state: GameUiState): String {
    val table = state.table
    val top = cardLabel(table.top)
    return if (table.suit != table.top.suit) {
        stringResource(Res.string.discard_asked, top, stringResource(table.suit.label))
    } else {
        stringResource(Res.string.discard_label, top)
    }
}
