package dev.kevin.kevdomino.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevdomino.domain.ai.SeatView
import dev.kevin.kevdomino.domain.ai.Strategist
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.domain.rules.Rules
import dev.kevin.kevdomino.domain.session.Match
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.AndroidStore
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android : accueil, premier défi gagné en un geste, défis suivants joués
 * comme le conseiller (rejoués en miroir : la partie est reproductible), coup refusé, échec puis partie
 * rejouée, retour système (pause), reprise après fermeture, carnet et réglages. Mesure le temps jusqu'au
 * premier geste et prend une capture à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var launchedAt = 0L

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevdomino", 0)
            .edit()
            .clear()
            .commit()
        // Le parcours ne dépend pas de la langue (repères de test), mais les captures restent en français.
        LanguagePreference(AndroidStore(context, "kevdomino")).select(AppLanguage.FRENCH)
        launchedAt = SystemClock.elapsedRealtime()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.enabled(tag: String) = onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun ComposeTestRule.waitGone(tag: String) = waitUntil(TIMEOUT) { !exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    private val wise: (MatchState) -> Action = { Strategist.choose(SeatView(it), counting = true) }

    /** Un joueur distrait : il prend toujours le [k]-ième coup permis. */
    private fun careless(k: Int): (MatchState) -> Action = { s ->
        val legal = Rules.legal(s.round)
        legal[(s.round.moves * CARELESS_MIX + k) % legal.size]
    }

    /** Une façon de jouer qui perd la partie [config], cherchée hors écran (la partie est reproductible). */
    private fun losing(config: MatchConfig): (MatchState) -> Action {
        val k =
            (0 until CARELESS_TRIES).first { k ->
                val m = Match(config)
                while (!m.isOver) {
                    while (m.botStep() != null) Unit
                    if (m.isOver) break
                    if (m.betweenRounds) m.nextRound() else m.human(careless(k)(m.state))
                }
                m.state.winner != 0
            }
        return careless(k)
    }

    private fun tileTag(tile: Tile) = "domino-${tile.low}-${tile.high}"

    /** Joue à l'écran les coups de [policy] en les rejouant sur [mirror], jusqu'à la fin ou [limit] coups. */
    private fun play(
        mirror: Match,
        policy: (MatchState) -> Action,
        limit: Int = Int.MAX_VALUE,
    ) {
        var moves = 0
        while (!mirror.isOver && moves < limit) {
            while (mirror.botStep() != null) Unit
            if (mirror.isOver) break
            if (mirror.betweenRounds) {
                rule.tap("manche-suivante")
                rule.waitGone("comptage")
                mirror.nextRound()
                continue
            }
            rule.waitUntil(TIMEOUT) { rule.enabled("indice") }
            when (val action = policy(mirror.state)) {
                is Action.Play -> {
                    rule.tap(tileTag(action.tile))
                    if (rule.exists("bout-gauche")) rule.tap(if (action.end == End.LEFT) "bout-gauche" else "bout-droit")
                    mirror.human(action)
                }
                Action.Pass -> {
                    rule.tap("bouder")
                    mirror.human(action)
                }
            }
            moves++
        }
        if (mirror.isOver) rule.waitTag(if (mirror.state.winner == 0) "victoire" else "echec")
    }

    /** Un défi : arrangé, avec les gestes de la main fantôme ; sinon comme Mami Adjoa. */
    private fun policyFor(number: Int): (MatchState) -> Action {
        val script =
            Campaign
                .challenge(number)
                .tutorial
                ?.script
                ?.iterator() ?: return wise
        return { if (script.hasNext()) script.next() else wise(it) }
    }

    private fun win(number: Int) {
        play(Match(Campaign.challenge(number).config), policyFor(number))
        rule.tap("suivant")
        rule.waitGone("victoire")
    }

    @Test
    fun deLAccueilAuSixiemeDefi() {
        // Premier geste : accueil, un bouton, la table. Moins de dix secondes, deux écrans.
        rule.waitTag("ecran-accueil")
        capture("01-accueil")
        rule.tap("jouer")
        val first =
            (
                Campaign
                    .challenge(1)
                    .tutorial
                    ?.script
                    ?.single() as Action.Play
            ).tile
        rule.waitTag(tileTag(first))
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-defi-1")
        rule.tap(tileTag(first))
        rule.waitTag("victoire")
        capture("03-victoire")
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Défi 2 : le double 6 ne va pas encore ; le toucher est refusé, et le bandeau dit pourquoi.
        rule.tap(tileTag(Tile.of(6, 6)))
        capture("04-refus")
        win(2)

        // Défi 3 : en jouant n'importe comment, on perd ; l'échec s'explique et la partie se rejoue.
        val three = Campaign.challenge(3).config
        play(Match(three), losing(three))
        rule.waitTag("echec")
        capture("05-echec")
        rule.tap("rejouer")
        rule.waitGone("echec")
        win(3)
        capture("06-defi-4")
        win(4)
        win(5)

        // Défi 6 : un coup, retour système (pause), puis l'appli se ferme et reprend la partie.
        val six = Match(Campaign.challenge(6).config)
        play(six, wise, limit = 1)
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("07-pause")
        rule.tap("accueil")
        rule.waitTag("ecran-accueil")
        capture("08-accueil-en-cours")
        scenario.recreate()
        rule.waitTag("ecran-accueil")
        rule.tap("jouer")
        rule.waitTag("ecran-partie")
        capture("09-reprise")
        play(six, wise)
        rule.tap("victoire-accueil")
        rule.waitTag("ecran-accueil")

        // Partie libre, carnet et réglages.
        rule.tap("libre")
        rule.waitTag("ecran-table")
        capture("10-partie-libre")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("carnet")
        rule.waitTag("ecran-carnet")
        capture("11-carnet")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("12-reglages")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PNG_QUALITY = 100
        const val FIRST_GESTURE_MS = 10_000L
        const val CARELESS_MIX = 7
        const val CARELESS_TRIES = 60
    }
}
