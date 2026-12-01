package dev.kevin.kevhuit.presentation.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.campaign.FreeTable
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Progress
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.TableSetup
import dev.kevin.kevhuit.domain.usecase.NewSeedUseCase
import dev.kevin.kevhuit.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevhuit.domain.usecase.SaveSetupUseCase
import dev.kevin.kevhuit.game.GameMode
import dev.kevin.kevhuit.presentation.navigation.AppNavigator
import dev.kevin.kevhuit.presentation.navigation.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class SetupUiState(
    val setup: TableSetup,
    /** Une partie libre de ce genre (seul ou à deux) est en cours : on peut la reprendre. */
    val canResume: Boolean = false,
    /** On peut encore ajouter un adversaire. */
    val canAdd: Boolean = true,
    /** Parties libres gagnées et jouées contre les adversaires. */
    val wins: Int = 0,
    val played: Int = 0,
)

sealed interface SetupEvent {
    data class OpponentToggled(
        val opponent: Opponent,
    ) : SetupEvent

    data class RuleToggled(
        val rule: Rule,
    ) : SetupEvent

    data object HandMinus : SetupEvent

    data object HandPlus : SetupEvent

    data object PlayClicked : SetupEvent

    data object ResumeClicked : SetupEvent

    data object BackClicked : SetupEvent
}

/** La partie libre : choisir ses adversaires (ou jouer à deux), ses règles et la taille des mains. */
class SetupViewModel(
    private val duo: Boolean,
    observeProgress: ObserveProgressUseCase,
    private val saveSetup: SaveSetupUseCase,
    private val newSeed: NewSeedUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val progress = observeProgress()

    val state: StateFlow<SetupUiState> =
        progress
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(progress.value))

    fun onEvent(event: SetupEvent) {
        val setup = state.value.setup
        when (event) {
            is SetupEvent.OpponentToggled -> saveSetup(FreeTable.toggle(setup, event.opponent))
            is SetupEvent.RuleToggled -> saveSetup(setup.copy(rules = toggled(setup.rules, event.rule)))
            SetupEvent.HandMinus -> saveSetup(setup.copy(handSize = setup.handSize - 1))
            SetupEvent.HandPlus -> saveSetup(setup.copy(handSize = setup.handSize + 1))
            SetupEvent.PlayClicked -> navigator.replace(Route.Game(GameMode.Table(setup, newSeed())))
            SetupEvent.ResumeClicked ->
                progress.value.table?.takeIf { it.setup.duo == duo }?.let {
                    navigator.replace(Route.Game(GameMode.Table(it.setup, it.seed)))
                }
            SetupEvent.BackClicked -> navigator.back()
        }
    }

    private fun toggled(
        rules: RuleSet,
        rule: Rule,
    ): RuleSet = RuleSet(if (rule in rules) rules.active - rule else rules.active + rule)

    private fun toUiState(p: Progress): SetupUiState {
        val setup = if (duo) p.duo else p.solo
        val max = Campaign.MAX_OPPONENTS - if (duo) 1 else 0
        return SetupUiState(
            setup = setup,
            canResume = p.table?.setup?.duo == duo,
            canAdd = setup.opponents.size < max,
            wins = p.tableWins,
            played = p.tablePlayed,
        )
    }
}
