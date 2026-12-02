package dev.kevin.kevdomino

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevdomino.di.appModules
import dev.kevin.kevdomino.domain.ai.SeatView
import dev.kevin.kevdomino.domain.ai.Strategist
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.campaign.Daily
import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Progress
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.domain.repository.ProgressRepository
import dev.kevin.kevdomino.domain.rules.Rules
import dev.kevin.kevdomino.domain.session.Match
import dev.kevin.kevdomino.domain.usecase.TodayUseCase
import dev.kevin.kevdomino.presentation.AppConfig
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau, écran de téléphone en portrait) : du premier lancement au
 * premier coffre, avec coup refusé, échec puis partie rejouée, pause, reprise, défi du jour, partie à
 * deux, carnet et réglages. Les coups sont ceux du conseiller, rejoués en miroir sur une partie en
 * Kotlin pur : la partie étant reproductible, le miroir et l'écran restent d'accord du début à la fin.
 * Puis les contrôles d'ergonomie de la grille QA : écrans avant de jouer, taille des cibles, place du
 * bouton principal, aucun toucher sans effet.
 */
@Suppress("TooManyFunctions")
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(frenchStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    /** Le parcours lit les textes français (état « va sur la chaîne ») : la langue est fixée, quelle que soit celle du poste. */
    private fun frenchStore() = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }

    private val progress: Progress
        get() =
            GlobalContext
                .get()
                .get<ProgressRepository>()
                .progress.value

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.enabled(tag: String) = onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.waitGone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { !exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    /** Le coup de Mami Adjoa, qui compte tout : celui qui gagne chaque défi de la campagne. */
    private val wise: (MatchState) -> Action = { Strategist.choose(SeatView(it), counting = true) }

    /** Un joueur distrait : il prend toujours le [k]-ième coup permis, à sa façon. */
    private fun careless(k: Int): (MatchState) -> Action = { s ->
        val legal = Rules.legal(s.round)
        legal[(s.round.moves * CARELESS_MIX + k) % legal.size]
    }

    /** Une façon de jouer qui perd la partie [config] (cherchée hors écran : la partie est reproductible). */
    private fun losing(config: MatchConfig): (MatchState) -> Action {
        val found =
            (0 until CARELESS_TRIES).firstOrNull { k ->
                val m = Match(config)
                while (!m.isOver) {
                    while (m.botStep() != null) Unit
                    if (m.isOver) break
                    if (m.betweenRounds) m.nextRound() else m.human(careless(k)(m.state))
                }
                m.state.winner != 0
            }
        return careless(assertNotNull(found, "aucune façon de perdre trouvée"))
    }

    /**
     * Joue la partie [config] à l'écran avec [policy], en la rejouant en miroir ; s'arrête à la victoire ou
     * à l'échec, ou après [limit] coups du joueur. Entre deux manches, « manche suivante ».
     */
    private fun ComposeUiTest.playDeal(
        config: MatchConfig,
        policy: (MatchState) -> Action,
        limit: Int = Int.MAX_VALUE,
    ): Match {
        val mirror = Match(config)
        var moves = 0
        while (!mirror.isOver && moves < limit) {
            while (mirror.botStep() != null) Unit
            if (mirror.isOver) break
            if (mirror.betweenRounds) {
                tap("manche-suivante")
                waitGone("comptage")
                mirror.nextRound()
                continue
            }
            waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
            val action = policy(mirror.state)
            perform(action)
            mirror.human(action)
            moves++
        }
        if (mirror.isOver) waitTag(if (mirror.state.winner == 0) "victoire" else "echec")
        return mirror
    }

    private fun ComposeUiTest.perform(action: Action) {
        when (action) {
            is Action.Play -> {
                tap(tileTag(action.tile))
                if (exists("bout-gauche")) tap(if (action.end == End.LEFT) "bout-gauche" else "bout-droit")
            }
            Action.Pass -> tap("bouder")
        }
    }

    private fun tileTag(tile: Tile) = "domino-${tile.low}-${tile.high}"

    /** Joue un coup permis sans rien savoir de la partie : le premier domino qui va, sinon bouder. */
    private fun ComposeUiTest.playAnything() {
        val playable =
            onAllNodes(hasStateDescription(PLAYABLE))
                .fetchSemanticsNodes()
                .mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }
                .firstOrNull { it.startsWith("domino-") }
        if (playable == null) {
            tap("bouder")
        } else {
            tap(playable)
            if (exists("bout-gauche")) tap("bout-gauche")
        }
    }

    private fun ComposeUiTest.win(config: MatchConfig) {
        val mirror = playDeal(config, wise)
        assertEquals(0, mirror.state.winner)
    }

    /** Un défi arrangé se joue avec les gestes que montre la main fantôme. */
    private fun ComposeUiTest.scripted(n: Int) {
        val challenge = Campaign.challenge(n)
        val script = assertNotNull(challenge.tutorial).script.iterator()
        val mirror = playDeal(challenge.config, { if (script.hasNext()) script.next() else wise(it) })
        assertEquals(0, mirror.state.winner)
    }

    @Test
    fun `du premier lancement au premier coffre - puis defi du jour - partie a deux - carnet et reglages`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            firstChallenges()
            loseThenReplay()
            pauseThenResume()
            reachFirstChest()
            dailyRun()
            duoTable()
            albumAndSettings()
        }

    /** Un écran, un bouton : le premier défi se gagne en un geste. Au deuxième, un coup refusé se dit. */
    private fun ComposeUiTest.firstChallenges() {
        waitTag("ecran-accueil")
        assertFalse(enabled("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        assertTrue(exists("conseil"))
        val first = Campaign.challenge(1)
        assertEquals(1, first.tutorial?.script?.size)
        tap(tileTag((first.tutorial?.script?.single() as Action.Play).tile))
        waitTag("victoire")
        assertEquals(2, progress.level)
        assertEquals(listOf(3), progress.stars)
        next()

        // Défi 2 : le double 6 ne va pas encore ; le toucher est refusé et le bandeau dit pourquoi.
        tap(tileTag(Tile.of(6, 6)))
        assertTrue(exists("conseil"))
        assertNull(progress.run)
        scripted(2)
        next()
    }

    /** Défi 3 : en jouant n'importe comment, on perd ; l'échec s'explique et la même partie se rejoue d'un toucher. */
    private fun ComposeUiTest.loseThenReplay() {
        val three = Campaign.challenge(3)
        val lost = playDeal(three.config, losing(three.config))
        assertTrue(lost.state.winner != 0)
        assertTrue(exists("graine"))
        tap("rejouer")
        waitGone("echec")
        assertNull(progress.run)
        win(three.config)
        next()
    }

    /** Défi 4 : un coup, pause, accueil ; la partie est gardée et reprend là où elle en était. */
    private fun ComposeUiTest.pauseThenResume() {
        val config = Campaign.challenge(4).config
        val mirror = playDeal(config, wise, limit = 1)
        tap("pause")
        waitTag("pause-fenetre")
        tap("reprendre")
        waitGone("pause-fenetre")
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
        assertEquals(mirror.snapshot().actions, progress.run?.actions)
        tap("jouer")
        waitTag("ecran-partie")
        while (mirror.botStep() != null) Unit
        waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
        tap("indice")
        waitUntil(timeoutMillis = TIMEOUT) { progress.run?.hints == 1 }
        // La partie reprend : le miroir continue de la même position.
        while (!mirror.isOver) {
            while (mirror.botStep() != null) Unit
            if (mirror.isOver) break
            if (mirror.betweenRounds) {
                tap("manche-suivante")
                mirror.nextRound()
                continue
            }
            waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
            val action = wise(mirror.state)
            perform(action)
            mirror.human(action)
        }
        waitTag("victoire")
        assertTrue(progress.stars.last() <= 2)
        next()
    }

    /** Jusqu'au défi 10 : le coffre de la première étape s'ouvre (et une nouvelle nappe). */
    private fun ComposeUiTest.reachFirstChest() {
        for (n in FIRST_FREE..Campaign.STAGE) {
            win(Campaign.challenge(n).config)
            if (n < Campaign.STAGE) next()
        }
        assertTrue(exists("coffre"))
        assertEquals(Campaign.STAGE + 1, progress.level)
        tap("victoire-accueil")
        waitTag("ecran-accueil")
    }

    /** Défi du jour : une victoire fait naître la série, puis il se ferme jusqu'à demain. */
    private fun ComposeUiTest.dailyRun() {
        val day = GlobalContext.get().get<TodayUseCase>()()
        assertTrue(enabled("jour"))
        tap("jour")
        waitTag("ecran-partie")
        win(Daily.config(day))
        assertEquals(1, progress.daily.streak)
        tap("suivant")
        waitTag("ecran-accueil")
        assertFalse(enabled("jour"))
    }

    /** À deux : on se passe le téléphone, la main de l'autre reste cachée tant qu'il ne l'a pas pris. */
    private fun ComposeUiTest.duoTable() {
        tap("deux")
        waitTag("ecran-table")
        tap("distribuer")
        waitTag("ecran-partie")
        // Le plus gros double ouvre : si c'est le joueur 2, le téléphone passe d'abord.
        waitUntil(timeoutMillis = TIMEOUT) { exists("passage") || enabled("indice") }
        if (exists("passage")) tap("je-joue")
        waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
        playAnything()
        waitTag("passage")
        tap("je-joue")
        waitGone("passage")
        waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
        assertNotNull(progress.table)
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.albumAndSettings() {
        tap("carnet")
        waitTag("ecran-carnet")
        assertTrue(exists("etape-0"))
        tap("nappe-1")
        assertEquals(1, progress.cloth)
        tap("retour")
        waitTag("ecran-accueil")
        tap("reglages")
        waitTag("ecran-reglages")
        tap("vibrations")
        assertFalse(progress.settings.haptics)
        tap("retour")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.next() {
        tap("suivant")
        waitGone("victoire")
    }

    @Test
    fun `ergonomie - un seul ecran avant de jouer - bouton principal sous le pouce - cibles d'au moins 44 dp`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")

            // Le bouton principal : au moins 240 x 52 dp, centré entre 70 et 80 % de la hauteur.
            val play = onNodeWithTag("jouer").fetchSemanticsNode()
            assertTrue(play.size.width >= MAIN_WIDTH && play.size.height >= MAIN_HEIGHT, "bouton principal : ${play.size}")
            val center = play.boundsInRoot.center.y / PHONE_HEIGHT
            assertTrue(center in MAIN_FROM..MAIN_TO, "bouton principal à ${center * PERCENT} % de la hauteur")
            assertTargets("accueil")

            // Un toucher, et on joue : la table est le deuxième écran, et un domino suffit à gagner.
            tap("jouer")
            waitTag("ecran-partie")
            assertTargets("défi 1")
            tap("pause")
            waitTag("pause-fenetre")
            assertTargets("pause")
            tap("reprendre")
            val tile =
                (
                    Campaign
                        .challenge(1)
                        .tutorial
                        ?.script
                        ?.single() as Action.Play
                ).tile
            tap(tileTag(tile))
            waitTag("victoire")
            assertTargets("victoire")
        }

    @Test
    fun `ergonomie - les cibles restent assez grandes a quatre - avec une longue chaine et au choix du bout`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            for (level in listOf(Campaign.STAGE * 2 + 5, Campaign.STAGE * 4 + 5, Campaign.LEVELS)) {
                GlobalContext.get().get<ProgressRepository>().update { Progress(level = level, stars = List(level - 1) { 1 }) }
                waitForIdle()
                tap("jouer")
                waitTag("ecran-partie")
                assertTargets("défi $level")
                // La chaîne s'allonge et se resserre : les dominos et les bouts restent touchables.
                playDeal(Campaign.challenge(level).config, wise, limit = GROW_MOVES)
                assertTargets("défi $level, chaîne longue")
                if (exists("echec")) {
                    tap("echec-accueil")
                } else if (exists("victoire")) {
                    tap("victoire-accueil")
                } else if (exists("comptage")) {
                    tap("manche-suivante")
                    tap("pause")
                    tap("accueil")
                } else {
                    tap("pause")
                    tap("accueil")
                }
                waitTag("ecran-accueil")
            }
        }

    @Test
    fun `aucun toucher sans effet a l'accueil - chaque bouton mene quelque part`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = 12, stars = List(11) { 2 }) }
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            val clickable = onAllNodes(hasClickAction()).fetchSemanticsNodes().size
            val destinations =
                listOf(
                    "jouer" to "ecran-partie",
                    "jour" to "ecran-partie",
                    "libre" to "ecran-table",
                    "deux" to "ecran-table",
                    "carnet" to "ecran-carnet",
                    "reglages" to "ecran-reglages",
                )
            assertEquals(destinations.size, clickable)
            destinations.forEach { (button, screen) ->
                tap(button)
                waitTag(screen)
                if (screen == "ecran-partie") {
                    tap("pause")
                    tap("accueil")
                } else {
                    tap("retour")
                }
                waitTag("ecran-accueil")
            }
        }

    /** Toute cible tactile à l'écran mesure au moins 44 dp dans ses deux dimensions. */
    private fun ComposeUiTest.assertTargets(where: String) {
        waitForIdle()
        val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty(), "$where : aucune cible")
        nodes.forEach { node ->
            val size = node.size
            assertTrue(size.width >= MIN_TARGET && size.height >= MIN_TARGET, "$where : cible de ${size.width} x ${size.height} dp")
        }
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val FIRST_FREE = 5
        const val GROW_MOVES = 5
        const val CARELESS_MIX = 7
        const val CARELESS_TRIES = 60
        const val PLAYABLE = "va sur la chaîne"
        const val MIN_TARGET = 44
        const val MAIN_WIDTH = 240
        const val MAIN_HEIGHT = 52
        const val MAIN_FROM = 0.72f
        const val MAIN_TO = 0.79f
        const val PERCENT = 100
        val TEST_TIMEOUT = 10.minutes
    }
}

private const val PHONE_WIDTH = 360
private const val PHONE_HEIGHT = 800

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un petit écran de téléphone en portrait, 360 x 800 dp (densité 1 : un pixel vaut un dp). */
@Composable
private fun Phone(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(PHONE_WIDTH.dp, PHONE_HEIGHT.dp)) { content() }
    }
}
