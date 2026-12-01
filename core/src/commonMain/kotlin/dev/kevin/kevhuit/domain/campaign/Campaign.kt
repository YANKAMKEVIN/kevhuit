package dev.kevin.kevhuit.domain.campaign

import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.model.TableConfig

/** Un défi de la campagne : sa donne, sa leçon éventuelle et le nombre de tours pour la troisième étoile. */
data class Challenge(
    val number: Int,
    val config: TableConfig,
    val tutorial: Tutorial?,
    val par: Int,
)

/**
 * La campagne : 60 défis en 6 étapes de 10. Chaque étape ajoute une règle de quartier (le 8, le 2, le
 * valet, l'as, l'annonce), apprise par une donne arrangée, puis des adversaires plus forts et plus
 * nombreux. Les graines sont choisies par `outils/ChoisirGraines` et vérifiées par les tests : chaque
 * défi se gagne. Après le défi 60, la campagne continue sans fin.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    /** Au plus trois adversaires : quatre joueurs autour de la table. */
    const val MAX_OPPONENTS = 3

    fun challenge(number: Int): Challenge {
        require(number >= 1) { "Les défis commencent à 1" }
        val tutorial = Tutorials.BY_NUMBER[number]
        val rules = rulesAt(number)
        if (tutorial != null) {
            val config = TableConfig(seats(tutorial.opponents), rules, handSize = 0, seed = number.toLong(), rig = tutorial.rig)
            return Challenge(number, config, tutorial, tutorial.rig.hands[0].size + PAR_MARGIN)
        }
        val build = { seed: Long -> configFor(number, seed) }
        val seed = if (number <= LEVELS) SEEDS[number - 1] else Verifier.firstWinnable(ENDLESS_SEED + number * SEED_STRIDE, build = build)
        return Challenge(number, build(seed), null, handSize(number) + PAR_MARGIN)
    }

    /** La donne du défi [number] avec la graine [seed]. */
    fun configFor(
        number: Int,
        seed: Long,
    ): TableConfig = TableConfig(seats(opponents(number)), rulesAt(number), handSize(number), seed)

    fun seats(opponents: List<Opponent>): List<Seat> = listOf(Seat.Human()) + opponents.map { Seat.Bot(it) }

    /** Étape (0..5) du défi ; au-delà de la campagne, la dernière. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    fun step(number: Int): Int = if (number > LEVELS) STAGE - 1 else (number - 1) % STAGE

    /** Défis corsés : le 5e et le 10e de chaque étape (et tous ceux d'après la campagne). */
    fun isHard(number: Int): Boolean = number > LEVELS || (number > STAGE / 2 && number % (STAGE / 2) == 0)

    /** Défi où la règle [rule] apparaît. */
    fun introducedAt(rule: Rule): Int = STAGE * (rule.ordinal + 1) + 1

    /** Règles actives au défi [number] : une de plus à chaque étape. */
    fun rulesAt(number: Int): RuleSet = RuleSet(Rule.entries.filter { introducedAt(it) <= number }.toSet())

    /** Règle qui apparaît exactement à ce défi. */
    fun newRuleAt(number: Int): Rule? = Rule.entries.firstOrNull { introducedAt(it) == number }

    /** Prochaine règle à venir après le défi [number], annoncée à l'avance. */
    fun upcoming(number: Int): Rule? = Rule.entries.firstOrNull { introducedAt(it) > number }

    /** Défis qu'il reste à gagner avant le prochain coffre, une fois [won] défis gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres ouverts après [won] défis gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    /** Adversaires : seuls d'abord, puis à deux et à trois ; les plus forts arrivent avec les étapes. */
    fun opponents(number: Int): List<Opponent> {
        val table = LINEUPS[stage(number)]
        return when (val s = step(number)) {
            in 0..3 -> table[0]
            4 -> table[1]
            9 -> table[3]
            else -> if (s in 5..8) table[2] else table[0]
        }
    }

    /** Taille des mains : elle grandit avec les étapes, et d'une carte sur les défis corsés. */
    fun handSize(number: Int): Int =
        BASE_HAND + (stage(number) + 1) / 2 + (if (isHard(number)) 1 else 0) + (if (step(number) >= 5) 1 else 0)

    private const val PAR_MARGIN = 2
    private const val BASE_HAND = 4
    private const val ENDLESS_SEED = 7_000_000L
    private const val SEED_STRIDE = 64L

    private val A = Opponent.AWA
    private val M = Opponent.MOUSSA
    private val F = Opponent.FANTA
    private val K = Opponent.KOFI

    /** Par étape : début, 5e défi (corsé), suite, 10e défi (corsé). */
    private val LINEUPS: List<List<List<Opponent>>> =
        listOf(
            listOf(listOf(A), listOf(A), listOf(A), listOf(M)),
            listOf(listOf(A), listOf(M), listOf(M), listOf(A, M)),
            listOf(listOf(M), listOf(A, M), listOf(A, M), listOf(M, F)),
            listOf(listOf(A, M), listOf(M, F), listOf(M, F), listOf(A, M, F)),
            listOf(listOf(M, F), listOf(F, K), listOf(F, K), listOf(M, F, K)),
            listOf(listOf(F, K), listOf(M, F, K), listOf(A, F, K), listOf(M, F, K)),
        )

    /** Graines retenues par `outils/ChoisirGraines` (une par défi ; celles des donnes arrangées ne servent pas). */
    private val SEEDS: LongArray =
        longArrayOf(
            0,
            0,
            3000,
            4000,
            5000,
            6004,
            7003,
            8001,
            9000,
            10009,
            0,
            12001,
            13003,
            14002,
            15009,
            16001,
            17000,
            18003,
            19003,
            20002,
            0,
            22002,
            23000,
            24000,
            25000,
            26000,
            27000,
            28000,
            29001,
            30003,
            0,
            32002,
            33005,
            34010,
            35005,
            36001,
            37005,
            38001,
            39002,
            40012,
            0,
            42000,
            43002,
            44000,
            45012,
            46000,
            47005,
            48005,
            49001,
            50000,
            0,
            52000,
            53000,
            54018,
            55003,
            56008,
            57001,
            58001,
            59002,
            60008,
        )
}
