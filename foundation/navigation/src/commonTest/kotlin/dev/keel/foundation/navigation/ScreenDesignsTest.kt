package dev.keel.foundation.navigation

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class ScreenDesignsTest {
    private class Cart : ScreenDesign { override val screen = Cart::class }
    private class Search : ScreenDesign { override val screen = Search::class }

    @Test
    fun withoutDesignsTheBaseDrawsEverything() = assertNull(ScreenDesigns()[Cart::class])

    @Test
    fun eachScreenFindsItsOwn() {
        val cart = Cart()
        val designs = ScreenDesigns(setOf(cart))
        assertSame(cart, designs[Cart::class])
        assertNull(designs[Search::class])
    }

    /** Which one won would depend on the order of the set: better to know when opening the app. */
    @Test
    fun twoForTheSameScreenAreAMistake() {
        assertFailsWith<IllegalStateException> { ScreenDesigns(setOf(Cart(), Cart())) }
    }
}
