package dev.keel.foundation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@Serializable private data object Home : NavKey

@Serializable private data object Profile : NavKey

@Serializable private data object Saved : NavKey

@Serializable private data class Content(val id: String) : NavKey

@Serializable private data object Forgotten : NavKey

class NavigatorTest {
    private val navigator = Navigator().apply { replaceAll(Home) }

    @AfterTest fun nothingIsOff() {
        SectionGate.routeAction = { null }
        SectionGate.intercept = { false }
    }

    @Test
    fun goOpensOnTopAndBackReturns() {
        assertTrue(navigator.go(Profile))
        assertEquals(listOf(Home, Profile), navigator.stack)

        assertTrue(navigator.back())
        assertEquals(Home, navigator.current)
    }

    @Test
    fun tappingTwiceDoesNotOpenTheSameScreenTwice() {
        navigator.go(Content("a"))
        assertFalse(navigator.go(Content("a")))
        assertEquals(listOf(Home, Content("a")), navigator.stack)

        // Another content screen is indeed another one.
        assertTrue(navigator.go(Content("b")))
    }

    @Test
    fun whileAScreenIsStillArrivingNothingMoves() {
        navigator.go(Profile)
        navigator.settled = false

        assertFalse(navigator.go(Saved))
        assertFalse(navigator.back())
        assertFalse(navigator.goOver(Home, Saved))
        assertEquals(listOf(Home, Profile), navigator.stack)

        // The system's back button and gesture do not wait: their animation has already run.
        assertTrue(navigator.pop())
        assertEquals(listOf<NavKey>(Home), navigator.stack)
    }

    @Test
    fun backNeverLeavesTheAppWithoutAScreen() {
        assertFalse(navigator.back())
        assertFalse(navigator.pop())
        assertEquals(listOf<NavKey>(Home), navigator.stack)
    }

    @Test
    fun aSectionTurnedOffDoesNotOpen() {
        SectionGate.routeAction = { route -> (route as? Content)?.let { "screen/${it.id}" } }
        SectionGate.intercept = { action -> action == "screen/apagada" }

        assertFalse(navigator.go(Content("apagada")))
        assertFalse(navigator.goOver(Home, Content("apagada")))
        assertTrue(navigator.go(Content("prendida")))
        assertEquals(listOf(Home, Content("prendida")), navigator.stack)
    }

    @Test
    fun backToReturnsToAScreenBelow() {
        navigator.go(Profile)
        navigator.go(Saved)
        navigator.go(Content("a"))

        assertTrue(navigator.backTo(Home))
        assertEquals(listOf<NavKey>(Home), navigator.stack)

        // It is already in view, or not in the stack: it does nothing.
        assertFalse(navigator.backTo(Home))
        assertFalse(navigator.backTo(Saved))
    }

    @Test
    fun goOverDoesNotPileDestinationsOfABar() {
        navigator.go(Profile)
        navigator.go(Content("a"))

        assertTrue(navigator.goOver(Home, Saved))
        assertEquals(listOf(Home, Saved), navigator.stack)

        // Without the base in the stack, it opens on top of whatever is there.
        val other = Navigator().apply { replaceAll(Profile) }
        assertTrue(other.goOver(Home, Saved))
        assertEquals(listOf(Profile, Saved), other.stack)
    }

    @Test
    fun replaceAllLeavesOnlyThatScreen() {
        navigator.go(Profile)
        navigator.go(Saved)

        navigator.replaceAll(Content("a"))

        assertEquals(listOf<NavKey>(Content("a")), navigator.stack)
    }

    @Test
    fun backToAMatchReturnsToTheLastOneThatFits() {
        navigator.go(Content("lesson"))
        navigator.go(Profile)
        navigator.go(Saved)

        assertTrue(navigator.backTo { it is Content })
        assertEquals(listOf(Home, Content("lesson")), navigator.stack)
        assertEquals(Home, navigator.previous)

        // None matches: it does not move.
        assertFalse(navigator.backTo { it == Forgotten })
    }

    @Test
    fun goInsteadReplacesTheFormWithWhatWasPublished() {
        navigator.go(Profile)
        navigator.go(Content("form"))

        assertTrue(navigator.goInstead(Saved) { it is Content })
        assertEquals(listOf(Home, Profile, Saved), navigator.stack)

        // Without saying which, it swaps the one on top.
        assertTrue(navigator.goInstead(Content("other")))
        assertEquals(listOf(Home, Profile, Content("other")), navigator.stack)

        // If none matches, it opens on top.
        assertTrue(navigator.goInstead(Saved) { it == Forgotten })
        assertEquals(listOf(Home, Profile, Content("other"), Saved), navigator.stack)

        // If the one below is already that one, it is not repeated.
        navigator.go(Content("x"))
        assertTrue(navigator.goInstead(Saved))
        assertEquals(listOf(Home, Profile, Content("other"), Saved), navigator.stack)
    }

    @Test
    fun attachedStackIsTheOneThatMoves() {
        val saved = mutableListOf<NavKey>(Home, Profile)
        navigator.attach(saved)

        navigator.go(Saved)

        assertEquals(listOf<NavKey>(Home, Profile, Saved), saved.toList())
    }
}

class NavScreensTest {
    private val screens = NavScreens().apply {
        screen<Home> { }
        screen<Content> { }
    }

    @Test
    fun aRegisteredScreenKnowsItsRoute() {
        assertEquals(Content("a"), screens.provider(Content("a")).route)
        assertEquals(Home, screens.provider(Home).route)
    }

    @Test
    fun aScreenKnowsTheNameItIsSavedWith() {
        assertTrue(screens.serialNameOf(Content("a")).orEmpty().endsWith("Content"))
        assertEquals(null, screens.serialNameOf(Forgotten))
    }

    @Test
    fun aDialogCarriesItsDataAndItsRoute() {
        val dialog = NavScreens().apply { screen<Home>(metadata = mapOf("sheet" to true)) { } }
        val entry = dialog.provider(Home)
        assertEquals(true, entry.metadata["sheet"])
        assertEquals(Home, entry.route)
    }

    @Test
    fun openingAScreenNobodyRegisteredSaysWhichOne() {
        val failure = assertFailsWith<IllegalStateException> { screens.provider(Forgotten) }
        assertTrue("Forgotten" in failure.message.orEmpty())
    }

    @Test
    fun registeringAScreenTwiceFails() {
        val twice = NavScreens().apply {
            screen<Home> { }
            screen<Home> { }
        }
        assertFailsWith<IllegalArgumentException> { twice.provider }
    }

    /** What lets the stack be restored on iOS and desktop, where there is no reflection: each registered route knows how to save itself. */
    @Test
    fun registeredRoutesCanBeSavedAndRestored() {
        val json = Json { serializersModule = screens.configuration.serializersModule }
        val route = PolymorphicSerializer(NavKey::class)

        val restored: NavKey = json.decodeFromString(route, json.encodeToString(route, Content("guia")))

        assertEquals(Content("guia"), restored)
        assertEquals(Home, json.decodeFromString(route, json.encodeToString(route, Home)))
        // The one nobody registered cannot be saved: that is why registering the screen is what annotates it.
        assertFailsWith<Exception> { json.encodeToString(route, Forgotten) }
    }
}
