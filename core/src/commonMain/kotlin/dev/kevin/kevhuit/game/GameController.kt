package dev.kevin.kevhuit.game

import dev.kevin.kevhuit.domain.ai.Advisor
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Outcome
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.model.TableState
import dev.kevin.kevhuit.domain.rules.Rules
import dev.kevin.kevhuit.domain.session.Match
import dev.kevin.kevhuit.domain.session.SavedRun
import dev.kevin.kevhuit.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevhuit.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevhuit.domain.usecase.RecordTableUseCase
import dev.kevin.kevhuit.domain.usecase.RecordWinUseCase
import dev.kevin.kevhuit.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevhuit.domain.usecase.SaveRunUseCase
import dev.kevin.kevhuit.domain.usecase.SaveTableUseCase
import dev.kevin.kevhuit.scene.Cue
import dev.kevin.kevhuit.scene.TableScene
import dev.kevin.kevhuit.scene.Timing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** La progression vue d'une partie : garder la donne en cours, enregistrer son issue. */
class GameStore(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val saveTable: SaveTableUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val recordTable: RecordTableUseCase,
)

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val store: GameStore,
    val feedback: TableFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
)

/**
 * Le déroulé d'une donne, en Kotlin pur : il applique les coups du joueur aux règles, fait jouer les
 * adversaires chacun à son tour (après un temps de réflexion visible), programme la scène animée et
 * les sons, sauvegarde à chaque coup, montre la main fantôme des tutoriels et présente l'issue une fois
 * les animations finies.
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    private val setup = ModeSetup.of(mode, deps.store.observeProgress().value)
    private var match = Match(setup.config, setup.saved ?: SavedRun())
    val scene = TableScene(deps.timing)
    private val conclusion = Conclusion(mode, setup, deps)
    private val mutable: MutableStateFlow<GameUiState>
    private var refusals = 0
    private var bots: Job? = null
    private var viewer = 0

    val state: StateFlow<GameUiState>

    init {
        viewer = humanSeat() ?: 0
        mutable = MutableStateFlow(snapshot(GameUiState(mode, match.state, seed = setup.config.seed, fingerprint = match.fingerprint)))
        state = mutable.asStateFlow()
        pump()
    }

    fun onEvent(event: GameEvent) {
        val overlay = state.value.overlay
        when (event) {
            is GameEvent.CardTapped -> if (overlay == Overlay.None) tapCard(event.card)
            is GameEvent.SuitChosen ->
                (overlay as? Overlay.ChooseSuit)?.let {
                    play(
                        Action.Play(it.card, event.suit, state.value.announce),
                    )
                }
            GameEvent.SuitDismissed -> if (overlay is Overlay.ChooseSuit) mutable.update { tutor(it.copy(overlay = Overlay.None)) }
            GameEvent.PileTapped -> if (overlay == Overlay.None) play(Action.Draw)
            GameEvent.PassClicked -> if (overlay == Overlay.None) play(Action.Pass)
            GameEvent.AnnounceClicked -> if (state.value.canAnnounce) mutable.update { tutor(it.copy(announce = !it.announce)) }
            else -> onMenuEvent(event, overlay)
        }
    }

    /** Outils et fenêtres : indice, pause, recommencer, passage du téléphone. */
    private fun onMenuEvent(
        event: GameEvent,
        overlay: Overlay,
    ) {
        when (event) {
            GameEvent.HintClicked -> hint()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (overlay == Overlay.None) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.HandoverConfirmed -> handover()
            else -> Unit
        }
    }

    private fun tapCard(card: Card) {
        val table = match.state
        if (!match.isHumanTurn || table.turn != viewer) return
        if (Rules.canPlay(table, card) && Rules.needsSuit(table, card)) {
            mutable.update { tutor(it.copy(overlay = Overlay.ChooseSuit(card), refused = null)) }
        } else {
            play(Action.Play(card, null, state.value.announce))
        }
    }

    private fun play(action: Action) {
        if (!match.isHumanTurn || match.state.turn != viewer) return
        val before = match.state
        when (val outcome = match.human(action)) {
            is Outcome.Refused -> {
                val card = (action as? Action.Play)?.card
                scene.shake(card, deps.clock())
                deps.feedback.refused()
                mutable.update { it.copy(refused = Refused(outcome.reason, card, ++refusals), overlay = Overlay.None) }
            }
            is Outcome.Done -> {
                cues(scene.apply(before, outcome.events, deps.clock(), viewer))
                save()
                mutable.update { tutor(snapshot(it).copy(overlay = Overlay.None, announce = false, hint = null, refused = null)) }
                pump()
            }
        }
    }

    /** Enchaîne : issue de la donne, coups des adversaires, ou passage du téléphone. */
    private fun pump() {
        if (match.isOver) {
            bots?.cancel()
            conclude()
            return
        }
        val seat = match.state.config.seats[match.state.turn]
        if (seat is Seat.Human) {
            if (match.state.turn != viewer) {
                mutable.update { snapshot(it).copy(overlay = Overlay.Handover(seat.index)) }
            } else {
                mutable.update { snapshot(it) }
                deps.feedback.turn()
            }
            return
        }
        bots?.cancel()
        mutable.update { snapshot(it).copy(thinking = match.state.turn) }
        bots =
            scope.launch {
                val wait = (scene.busyUntil - deps.clock()).coerceAtLeast(0) + deps.timing.thinkMs
                delay(wait.coerceAtMost(MAX_WAIT))
                val before = match.state
                val done = match.botStep() ?: return@launch
                cues(scene.apply(before, done.events, deps.clock(), viewer))
                mutable.update { snapshot(it).copy(thinking = null) }
                pump()
            }
    }

    private fun handover() {
        val overlay = state.value.overlay as? Overlay.Handover ?: return
        viewer =
            match.state.config.seats
                .indexOfFirst { it == Seat.Human(overlay.human) }
        scene.reset()
        mutable.update { tutor(snapshot(it).copy(overlay = Overlay.None)) }
        deps.feedback.turn()
    }

    private fun hint() {
        if (state.value.overlay != Overlay.None || !match.isHumanTurn || match.state.turn != viewer) return
        deps.feedback.hint()
        match.useHint()
        save()
        mutable.update { it.copy(hint = Advisor.advise(match.state), refused = null) }
    }

    private fun restart() {
        bots?.cancel()
        conclusion.cancel()
        match = Match(setup.config)
        scene.reset()
        viewer = humanSeat() ?: 0
        save()
        mutable.update { tutor(snapshot(it).copy(overlay = Overlay.None, hint = null, refused = null, announce = false)) }
        pump()
    }

    private fun conclude() {
        mutable.update { snapshot(it).copy(thinking = null) }
        conclusion.present(scope, match, scene.settleAt) { overlay -> mutable.update { it.copy(overlay = overlay) } }
    }

    private fun cues(list: List<Cue>) {
        if (list.isEmpty()) return
        scope.launch {
            for (cue in list) {
                delay((cue.at - deps.clock()).coerceIn(0, MAX_WAIT))
                deps.feedback.cue(cue.kind)
            }
        }
    }

    private fun save() = conclusion.save(match)

    /** La place humaine qui joue, ou la première. */
    private fun humanSeat(): Int? {
        val seats = match.state.config.seats
        return if (match.isHumanTurn) match.state.turn else seats.indexOfFirst { it is Seat.Human }.takeIf { it >= 0 }
    }

    /** Où la main fantôme du tutoriel montre, d'après l'état affiché. */
    private fun tutor(s: GameUiState): GameUiState =
        s.copy(pointer = if (s.myTurn) Tutor.pointer(setup.tutorial, match, s.announce, s.overlay) else null)

    private fun snapshot(previous: GameUiState): GameUiState {
        val table: TableState = match.state
        val mine = match.isHumanTurn && table.turn == viewer
        val next =
            previous.copy(
                table = table,
                viewer = viewer,
                myTurn = mine,
                playable = if (mine) Rules.playable(table).toSet() else emptySet(),
                canAnnounce = mine && Rules.mustAnnounce(table),
                lesson = setup.tutorial?.lesson,
                upcoming = (mode as? GameMode.Challenge)?.let { Campaign.upcoming(it.number) },
            )
        return tutor(next)
    }

    private companion object {
        const val MAX_WAIT = 5_000L
    }
}
