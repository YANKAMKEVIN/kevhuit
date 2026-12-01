package dev.kevin.kevhuit.presentation.feedback

import dev.kevin.kevhuit.domain.model.GameSettings
import dev.kevin.kevhuit.game.TableFeedback
import dev.kevin.kevhuit.scene.CueKind
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (synthétisés par `outils/sons.py`). */
object Sounds {
    const val MUSIC = "musique"
    const val PLAY = "pose"
    const val DRAW = "pioche"
    const val SHUFFLE = "melange"
    const val SUIT = "couleur"
    const val SKIP = "saute"
    const val REVERSE = "inverse"
    const val ANNOUNCE = "annonce"
    const val PENALTY = "penalite"
    const val REFUSED = "refus"
    const val TURN = "tour"
    const val HINT = "indice"
    const val UI = "interface"
    const val VICTORY = "victoire"
    const val DEFEAT = "echec"
    const val CHEST = "coffre"

    fun star(i: Int) = "etoile_$i"

    /** Le son de chaque temps fort de la table. */
    fun of(kind: CueKind): String =
        when (kind) {
            CueKind.PLAY -> PLAY
            CueKind.DRAW -> DRAW
            CueKind.SHUFFLE -> SHUFFLE
            CueKind.SUIT -> SUIT
            CueKind.SKIP -> SKIP
            CueKind.REVERSE -> REVERSE
            CueKind.ANNOUNCE -> ANNOUNCE
            CueKind.PENALTY -> PENALTY
        }

    val ALL: List<String> =
        listOf(MUSIC, PLAY, DRAW, SHUFFLE, SUIT, SKIP, REVERSE, ANNOUNCE, PENALTY, REFUSED, TURN, HINT, UI, VICTORY, DEFEAT, CHEST) +
            (0..2).map(::star)
}

/** Sons et vibrations du jeu, selon les réglages du joueur. */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> GameSettings,
) : TableFeedback {
    private val sfx: Float get() = settings().sfx.toFloat()
    private val hapticsOn: Boolean get() = settings().haptics

    override fun cue(kind: CueKind) {
        sounds.play(Sounds.of(kind), sfx)
        if (!hapticsOn) return
        when (kind) {
            CueKind.PLAY, CueKind.DRAW -> haptics.tick()
            CueKind.PENALTY -> haptics.thud(PENALTY_THUD)
            CueKind.SHUFFLE -> Unit
            else -> haptics.click()
        }
    }

    override fun refused() {
        sounds.play(Sounds.REFUSED, sfx)
        if (hapticsOn) haptics.thud(REFUSED_THUD)
    }

    override fun hint() {
        sounds.play(Sounds.HINT, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun turn() {
        sounds.play(Sounds.TURN, sfx * TURN_VOLUME)
    }

    override fun win() {
        sounds.play(Sounds.VICTORY, sfx)
        if (hapticsOn) haptics.success()
    }

    override fun lose() {
        sounds.play(Sounds.DEFEAT, sfx)
        if (hapticsOn) haptics.failure()
    }

    fun ui() {
        sounds.play(Sounds.UI, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun star(i: Int) {
        sounds.play(Sounds.star(i.coerceIn(0, 2)), sfx)
        if (hapticsOn) haptics.click()
    }

    fun chest() {
        sounds.play(Sounds.CHEST, sfx)
        if (hapticsOn) haptics.success()
    }

    /** Musique d'ambiance (coupée si le volume est nul). */
    fun music() {
        val v = settings().music.toFloat()
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.MUSIC, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val PENALTY_THUD = 0.6f
        const val REFUSED_THUD = 0.8f
        const val TURN_VOLUME = 0.6f
    }
}
