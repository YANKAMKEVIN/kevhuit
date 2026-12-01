package dev.kevin.kevhuit.scene

import dev.kevin.kevhuit.C
import dev.kevin.kevhuit.F
import dev.kevin.kevhuit.S
import dev.kevin.kevhuit.T
import dev.kevin.kevhuit.card
import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.done
import dev.kevin.kevhuit.rigged
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SceneTest {
    private val filler = listOf(card("3", T), card("5", F), card("R", S), card("D", T))

    @Test
    fun `les cartes de la main restent des cibles de 44 dp - sans deborder de l'ecran`() {
        for ((w, h) in listOf(360f to 608f, 412f to 700f, 320f to 500f)) {
            for (players in 2..4) {
                val g = TableGeometry(w, h, players, 0, 44f)
                for (count in 1..30) {
                    for (i in 0 until count) {
                        val target = g.handTarget(i, count)
                        assertTrue(target.w >= 44f && target.h >= 44f, "$w x $h, $count cartes : cible $i de $target")
                        val card = g.handCard(i, count)
                        assertTrue(card.x >= 0f && card.x + card.w <= w + 0.5f, "carte $i/$count hors écran : $card")
                        assertTrue(card.y >= g.pileBox.y + g.pileBox.h, "carte $i/$count sur la pioche : $card")
                    }
                }
                assertTrue(g.pileBox.w >= 44f && g.pileBox.h >= 44f)
                assertTrue(g.discardBox.x > g.pileBox.x)
            }
        }
    }

    @Test
    fun `chaque adversaire a sa place en haut - le joueur en bas`() {
        val g = TableGeometry(360f, 600f, 4, 0, 44f)
        val seats = (1..3).map { g.seat(it) }
        assertTrue(seats.zipWithNext().all { (a, b) -> a.x < b.x })
        assertTrue(seats.all { it.y < g.seatsBottom })
        assertTrue(g.seat(0).y > g.handTop)
        // À deux sur le même écran, la table tourne : le joueur qui tient le téléphone est en bas.
        val turned = TableGeometry(360f, 600f, 2, 1, 44f)
        assertEquals(0, turned.relative(1))
        assertTrue(turned.seat(0).y < turned.seatsBottom)
        assertEquals(g.pile, g.spot(Spot.Pile, 0))
        assertEquals(g.discard, g.spot(Spot.Discard, 0))
        assertEquals(g.seat(2), g.spot(Spot.Hand(2, 0), 5))
        assertEquals(g.handCard(1, 3).center, g.spot(Spot.Hand(0, 1), 3))
        assertEquals(g.handCard(0, 1).center, g.spot(Spot.Hand(0, 7), 1))
        assertEquals(Pt(5f, 10f), TableGeometry.lerp(Pt(0f, 0f), Pt(10f, 20f), 0.5f))
        assertEquals(1f, TableGeometry.easeOut(1f))
        assertEquals(Pt(5f, 5f), Box(0f, 0f, 10f, 10f).center)
    }

    @Test
    fun `un coup devient une chronologie - la carte vole - puis la pioche - avec ses sons`() {
        val scene = TableScene(Timing())
        val s = rigged(RuleSet.ALL, listOf(listOf(card("8", C), card("4", S), card("6", S)), filler), card("9", T), listOf(card("7", F)))
        val played = s.done(Action.Play(card("8", C), S))
        val cues = scene.apply(s, played.events, 1_000, viewer = 0)
        assertEquals(listOf(CueKind.PLAY, CueKind.SUIT), cues.map { it.kind })
        assertTrue(scene.animating(1_100))
        assertTrue(card("8", C) in scene.inFlight(1_100))
        val pose = scene.flying(1_150).single()
        assertEquals(Spot.Hand(0, 0), pose.flight.from)
        assertEquals(Spot.Discard, pose.flight.to)
        assertEquals(0.5f, pose.progress)
        assertEquals(
            BurstKind.SUIT,
            scene
                .bursts(1_400)
                .single()
                .burst.kind,
        )
        assertEquals(
            S,
            scene
                .bursts(1_400)
                .single()
                .burst.suit,
        )
        // L'adversaire pioche ensuite : sa carte part quand la précédente est arrivée, face cachée pour moi.
        val bot = played.state
        val drew = bot.done(Action.Draw)
        val more = scene.apply(bot, drew.events, 1_050, viewer = 0)
        assertEquals(CueKind.DRAW, more.first().kind)
        assertTrue(more.first().at >= 1_300)
        val flight = scene.flying(1_310).last().flight
        assertFalse(flight.faceUp)
        assertEquals(Spot.Hand(1, 4), flight.to)
        assertTrue(scene.busyUntil > 1_300)
        assertFalse(scene.animating(10_000))
        assertEquals(emptyList(), scene.flying(10_000))
        scene.reset()
        assertEquals(emptyList(), scene.bursts(1_400))
    }

    @Test
    fun `chaque evenement a son effet - penalite - passe - sens - annonce - melange - victoire`() {
        val scene = TableScene(Timing())
        val s =
            rigged(
                RuleSet.ALL,
                listOf(listOf(card("A", S), card("2", S), card("3", S)), filler, filler.map { it.copy(suit = C) }),
                card("7", S),
            )
        val reversed = s.done(play(card("A", S)))
        assertTrue(scene.apply(s, reversed.events, 0, 0).any { it.kind == CueKind.REVERSE })
        val duel = rigged(RuleSet.ALL, listOf(listOf(card("V", S), card("5", T), card("R", T)), filler), card("7", S))
        val skip = duel.done(play(card("V", S)))
        assertTrue(scene.apply(duel, skip.events, 0, 0).any { it.kind == CueKind.SKIP })
        val last = rigged(RuleSet.ALL, listOf(listOf(card("5", T), card("R", T)), filler), card("9", T), listOf(card("6", S), card("4", F)))
        assertTrue(
            scene.apply(last, last.done(Action.Play(card("5", T), announce = true)).events, 0, 0).any { it.kind == CueKind.ANNOUNCE },
        )
        val forgot = scene.apply(last, last.done(play(card("5", T))).events, 0, 0)
        assertTrue(forgot.any { it.kind == CueKind.PENALTY })
        val empty =
            last
                .copy(
                    pile = emptyList(),
                    discard = listOf(card("3", C), card("9", T)),
                    suit = T,
                    turn = 0,
                ).copy(hands = listOf(listOf(card("4", C)), filler))
        assertTrue(scene.apply(empty, empty.done(Action.Draw).events, 0, 0).any { it.kind == CueKind.SHUFFLE })
        val win = rigged(RuleSet.BASE, listOf(listOf(card("7", T)), filler), card("9", T))
        scene.apply(win, win.done(play(card("7", T))).events, 0, 0)
        assertTrue(BurstKind.WIN in scene.bursts(scene.busyUntil).map { it.burst.kind })
    }

    @Test
    fun `une carte refusee tremble un instant - et tout est instantane en mode rapide`() {
        val scene = TableScene(Timing())
        scene.shake(card("9", F), 100)
        assertTrue(scene.shaking(card("9", F), 200) in 0f..1f)
        assertEquals(-1f, scene.shaking(card("9", F), 1_000))
        assertEquals(-1f, scene.shaking(card("8", F), 200))
        val fast = TableScene(Timing.INSTANT)
        val s = rigged(RuleSet.BASE, listOf(listOf(card("7", T), card("2", F)), filler), card("9", T))
        fast.apply(s, s.done(play(card("7", T))).events, 50, 0)
        assertFalse(fast.animating(50))
        assertEquals(emptyList(), fast.flying(50))
    }

    private fun play(card: dev.kevin.kevhuit.domain.model.Card) = Action.Play(card)

    @Test
    fun `la main du joueur est montree triee - et la carte piochee y trouve sa place`() {
        assertEquals(listOf(card("2", C), card("9", C), card("4", S)), HandOrder.of(listOf(card("4", S), card("9", C), card("2", C))))
        val scene = TableScene(Timing())
        val s = rigged(RuleSet.BASE, listOf(listOf(card("4", S), card("9", T)), filler), card("2", F), listOf(card("3", C)))
        val drew = s.done(Action.Draw)
        scene.apply(s, drew.events, 0, viewer = 0)
        assertEquals(
            Spot.Hand(0, 0),
            scene
                .flying(0)
                .single()
                .flight.to,
        )
    }
}
