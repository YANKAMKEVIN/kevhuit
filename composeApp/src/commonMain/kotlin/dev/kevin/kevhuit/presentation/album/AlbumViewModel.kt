package dev.kevin.kevhuit.presentation.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.campaign.FreeTable
import dev.kevin.kevhuit.domain.model.Progress
import dev.kevin.kevhuit.domain.usecase.ChooseBackUseCase
import dev.kevin.kevhuit.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevhuit.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Une étape du carnet. */
data class StageCard(
    val index: Int,
    /** Défis gagnés dans cette étape (0..10). */
    val won: Int,
    val stars: Int,
    /** Tampon obtenu : les dix défis sont gagnés (et le coffre ouvert). */
    val stamped: Boolean,
    /** Étape en cours. */
    val current: Boolean,
)

data class AlbumUiState(
    val stages: List<StageCard> = emptyList(),
    val stars: Int = 0,
    val bestStreak: Int = 0,
    /** Défis gagnés au-delà de la campagne. */
    val beyond: Int = 0,
    /** Dos de cartes ouverts par les coffres, et celui choisi. */
    val backsOpen: Int = 1,
    val back: Int = 0,
    val tableWins: Int = 0,
    val tablePlayed: Int = 0,
)

class AlbumViewModel(
    observeProgress: ObserveProgressUseCase,
    private val chooseBack: ChooseBackUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val progress = observeProgress()

    val state: StateFlow<AlbumUiState> =
        progress
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(progress.value))

    fun onBack() = navigator.back()

    fun onBackChosen(index: Int) = chooseBack(index)

    private fun toUiState(p: Progress): AlbumUiState {
        val stages =
            (0 until Campaign.STAGES).map { i ->
                val from = i * Campaign.STAGE
                val won = (p.won - from).coerceIn(0, Campaign.STAGE)
                StageCard(
                    index = i,
                    won = won,
                    stars =
                        p.stars
                            .drop(from)
                            .take(Campaign.STAGE)
                            .sum(),
                    stamped = won == Campaign.STAGE,
                    current = Campaign.stage(p.level) == i && p.level <= Campaign.LEVELS,
                )
            }
        return AlbumUiState(
            stages = stages,
            stars = p.totalStars,
            bestStreak = p.daily.bestStreak,
            beyond = (p.won - Campaign.LEVELS).coerceAtLeast(0),
            backsOpen = FreeTable.backsOpen(p.won),
            back = p.back,
            tableWins = p.tableWins,
            tablePlayed = p.tablePlayed,
        )
    }
}
