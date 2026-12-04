package dev.kevin.kevdomino.ecrans

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevdomino.App
import dev.kevin.kevdomino.di.appModules
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.Progress
import dev.kevin.kevdomino.domain.repository.ProgressRepository
import dev.kevin.kevdomino.presentation.AppConfig
import dev.kevin.kevdomino.presentation.home.HomeUiState
import dev.kevin.kevdomino.ui.components.LocalAnimated
import dev.kevin.kevdomino.ui.home.HomeScreenContent
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Captures d'écran de l'appli entière (densité 2, comme un téléphone) : l'accueil dans plusieurs langues
 * et largeurs, un écran de partie, la table et les réglages. Les PNG vont dans `build/captures` pour qu'on
 * les regarde ; le test vérifie seulement qu'ils ne sont pas vides (une image d'une seule couleur trahit
 * un écran qui ne s'est pas dessiné).
 */
@OptIn(ExperimentalTestApi::class)
class CapturesTest {
    @AfterTest
    fun stop() = stopKoin()

    @Test
    fun `accueil - langues et largeurs`() {
        capture("accueil", progress = Progress(level = 3, stars = listOf(3, 2)))
        capture("accueil-debut")
        capture("accueil-320", width = NARROW, progress = Progress(level = 3, stars = listOf(3, 2)))
        capture("accueil-ar", language = AppLanguage.ARABIC, progress = Progress(level = 14, stars = List(13) { 2 }))
        capture("accueil-ru", language = AppLanguage.RUSSIAN, progress = Progress(level = 14, stars = List(13) { 2 }))
        capture("accueil-zh", language = AppLanguage.MANDARIN, progress = Progress(level = 14, stars = List(13) { 3 }))
        capture("accueil-hi", language = AppLanguage.HINDI, progress = Progress(level = 3, stars = listOf(3, 2)))
        capture("accueil-en", language = AppLanguage.ENGLISH, progress = Progress(level = 14, stars = List(13) { 3 }))
    }

    @Test
    fun `les tuiles du titre claquent sur la table puis l'accueil ne bouge plus`() =
        runDesktopComposeUiTest(WIDTH * SCALE, HEIGHT * SCALE) {
            mainClock.autoAdvance = false
            setContent {
                Phone(WIDTH) {
                    QuartierTheme {
                        CompositionLocalProvider(LocalAnimated provides true) {
                            HomeScreenContent(HomeUiState(level = 3, stars = 5, toChest = 8), {})
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(MID_SLAM_MS)
            save("accueil-claquement")
            mainClock.advanceTimeBy(SETTLE_MS)
            val settled = save("accueil-pose")
            // Au repos, plus rien ne bouge : pas d'animation sans fin une fois le titre posé.
            mainClock.advanceTimeBy(SETTLE_MS)
            val later = onRoot().captureToImage().toAwtImage()
            val same =
                (0 until settled.width step STRIDE).all { x ->
                    (0 until settled.height step STRIDE).all { y ->
                        settled.getRGB(x, y) ==
                            later.getRGB(x, y)
                    }
                }
            assertTrue(same, "l'accueil bouge encore au repos")
        }

    private fun ComposeUiTest.save(name: String): BufferedImage {
        val image = onRoot().captureToImage().toAwtImage()
        ImageIO.write(image, "png", File("build/captures/$name.png").apply { parentFile.mkdirs() })
        return image
    }

    @Test
    fun `partie - table - reglages`() {
        capture("partie", progress = Progress(level = PLAYED_LEVEL, stars = List(PLAYED_LEVEL - 1) { 2 })) {
            tap("jouer")
            waitTag("ecran-partie")
            repeat(MOVES) { playAnything() }
            waitUntil(timeoutMillis = TIMEOUT) { exists("victoire") || exists("echec") || enabled("indice") }
        }
        capture("table") {
            tap("libre")
            waitTag("ecran-table")
        }
        capture("table-deux") {
            tap("deux")
            waitTag("ecran-table")
            onNodeWithTag("distribuer").performScrollTo()
        }
        capture("reglages") {
            tap("reglages")
            waitTag("ecran-reglages")
        }
        capture("carnet", progress = Progress(level = 14, stars = List(13) { 2 })) {
            tap("carnet")
            waitTag("ecran-carnet")
        }
        capture("victoire") {
            tap("jouer")
            waitTag("ecran-partie")
            val first =
                Campaign
                    .challenge(1)
                    .tutorial
                    ?.script
                    ?.single() as Action.Play
            tap("domino-${first.tile.low}-${first.tile.high}")
            waitTag("victoire")
        }
        capture("pause", progress = Progress(level = PLAYED_LEVEL, stars = List(PLAYED_LEVEL - 1) { 2 })) {
            tap("jouer")
            waitTag("ecran-partie")
            tap("pause")
            waitTag("pause-fenetre")
        }
    }

    private fun capture(
        name: String,
        width: Int = WIDTH,
        language: AppLanguage = AppLanguage.FRENCH,
        progress: Progress? = null,
        steps: ComposeUiTest.() -> Unit = {},
    ) {
        stopKoin()
        val store = MemoryStore().also { LanguagePreference(it).select(language) }
        startKoin {
            modules(
                appModules(PlatformServices(store, NoHaptics, NoSounds, edgeSwipeBack = false), AppConfig(fast = true, version = "1.0")),
            )
        }
        if (progress != null) GlobalContext.get().get<ProgressRepository>().update { progress }
        runDesktopComposeUiTest(width * SCALE, HEIGHT * SCALE) {
            setContent { Phone(width) { App() } }
            waitTag("ecran-accueil")
            steps()
            waitForIdle()
            val image = onRoot().captureToImage().toAwtImage()
            val pixels =
                (0 until image.width step STRIDE).flatMap { x ->
                    (0 until image.height step STRIDE).map { y -> image.getRGB(x, y) }
                }
            assertTrue(pixels.toSet().size > MIN_COLORS, "$name : capture vide")
            val out = File("build/captures/$name.png").apply { parentFile.mkdirs() }
            ImageIO.write(image, "png", out)
        }
        stopKoin()
    }

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.enabled(tag: String) = onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    /** Joue un coup permis : le premier domino qui va, sinon bouder. */
    private fun ComposeUiTest.playAnything() {
        waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") || exists("victoire") || exists("echec") }
        if (!enabled("indice")) return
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

    private companion object {
        const val WIDTH = 360
        const val NARROW = 320
        const val HEIGHT = 800
        const val SCALE = 2
        const val TIMEOUT = 20_000L
        const val MOVES = 4
        const val PLAYED_LEVEL = 25
        const val STRIDE = 16
        const val MIN_COLORS = 8
        const val PLAYABLE = "va sur la chaîne"
        const val MID_SLAM_MS = 420L
        const val SETTLE_MS = 2_000L
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** Un téléphone en portrait de [width] x 800 dp, à la densité 2. */
@Composable
private fun Phone(
    width: Int,
    content: @Composable () -> Unit,
) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalDensity provides Density(2f)) {
        Box(Modifier.size(width.dp, 800.dp)) { content() }
    }
}
