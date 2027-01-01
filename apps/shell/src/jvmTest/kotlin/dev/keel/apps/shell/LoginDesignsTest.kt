package dev.keel.apps.shell

import dev.keel.feature.login.api.LoginDesign
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class LoginDesignsTest {
    private val own = LoginDesign { _, _ -> }

    @Test
    fun withoutADesignSignInIsTheBases() = assertNull(onlyLoginDesign(emptySet()))

    @Test
    fun theOneContributedIsUsed() = assertSame(own, onlyLoginDesign(setOf(own)))

    /** Which one won would depend on the order of the set: better to know when opening the app. */
    @Test
    fun twoDesignsAreAMistake() {
        val other = LoginDesign { state, _ -> check(state.email.isEmpty()) }
        assertFailsWith<IllegalStateException> { onlyLoginDesign(setOf(own, other)) }
    }
}
