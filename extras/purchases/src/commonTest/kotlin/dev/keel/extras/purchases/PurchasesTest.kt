package dev.keel.extras.purchases

import dev.keel.foundation.common.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class PurchasesTest {
    private val now = Instant.parse("2026-12-07T18:00:00Z")
    private val pro = Plan("pro", PlanEffect.Subscription)
    private val pack = Plan("credits-10", PlanEffect.Credits(10))

    private fun sub(status: SubscriptionStatus, endsInDays: Int? = 10) = Subscription("pro", status, endsInDays?.let { now + it.days })

    @Test
    fun onlyActiveAndTrialingGiveAccess() {
        val access = SubscriptionStatus.entries.associateWith { PurchaseState(listOf(sub(it))).hasAccess(now) }
        assertEquals(setOf(SubscriptionStatus.Active, SubscriptionStatus.Trialing), access.filterValues { it }.keys)
    }

    @Test
    fun accessEndsWithThePaidPeriodEvenIfTheStatusStillSaysActive() {
        assertFalse(PurchaseState(listOf(sub(SubscriptionStatus.Active, endsInDays = -1))).hasAccess(now))
        assertTrue(PurchaseState(listOf(sub(SubscriptionStatus.Active, endsInDays = null))).hasAccess(now))
    }

    @Test
    fun askingToCancelKeepsAccessUntilThePeriodEnds() {
        val state = PurchaseState(listOf(sub(SubscriptionStatus.Active).copy(cancelsAtPeriodEnd = true)))
        assertTrue(state.hasAccess(now))
        assertFalse(state.hasAccess(now + 11.days))
    }

    @Test
    fun accessIsPerPlanWhenYouAskForOne() {
        val state = PurchaseState(listOf(sub(SubscriptionStatus.Active)))
        assertTrue(state.hasAccess(now, "pro"))
        assertFalse(state.hasAccess(now, "team"))
    }

    @Test
    fun theSameNoticeTwiceDoesNotGiveCreditsTwice() {
        val ledger = PurchaseLedger()
        assertTrue(ledger.apply(ProviderEvent("e1", credits = 10), emptyList()))
        assertFalse(ledger.apply(ProviderEvent("e1", credits = 10), emptyList()))
        assertEquals(10, ledger.state.credits)
    }

    @Test
    fun noticesInAnyOrderAndRepeatedEndInTheSameState() {
        // What the provider says today: canceled. The "it was paid" and "it was canceled" notifications arrive in any order.
        val today = listOf(sub(SubscriptionStatus.Canceled))
        val paid = ProviderEvent("payment", credits = 5)
        val canceled = ProviderEvent("cancellation")
        val results = listOf(
            listOf(paid, canceled),
            listOf(canceled, paid),
            listOf(canceled, paid, paid, canceled, paid),
        ).map { order -> PurchaseLedger().also { ledger -> order.forEach { ledger.apply(it, today) } }.state }

        assertEquals(1, results.toSet().size)
        assertEquals(PurchaseState(today, credits = 5), results.first())
    }

    @Test
    fun creditsAreSpentOnlyIfThereAreEnough() {
        val ledger = PurchaseLedger(PurchaseState(credits = 3))
        assertFalse(ledger.spend(4))
        assertFalse(ledger.spend(0))
        assertTrue(ledger.spend(3))
        assertEquals(0, ledger.state.credits)
    }

    @Test
    fun theFakeOneLetsYouBuyFailAndMoveASubscriptionThroughItsStates() = runTest {
        val purchases = FakePurchases(listOf(pro, pack), now = { now })
        assertEquals(listOf(pro, pack), purchases.products().map { it.plan })
        assertFalse(purchases.state.value.hasAccess(now))

        purchases.failNext = true
        assertTrue(purchases.buy(Product(pro, "Pro", "$0")) is Outcome.Failure)
        assertFalse(purchases.state.value.hasAccess(now))

        assertTrue(purchases.buy(Product(pro, "Pro", "$0")) is Outcome.Success)
        purchases.buy(Product(pack, "Pack", "$0"))
        assertTrue(purchases.state.value.hasAccess(now, "pro"))
        assertEquals(10, purchases.state.value.credits)

        purchases.set("pro", SubscriptionStatus.PastDue)
        assertFalse(purchases.state.value.hasAccess(now))
        // Changing the status does not grant the credits again.
        assertEquals(10, purchases.state.value.credits)
        assertTrue(purchases.spend(4))
        assertEquals(6, purchases.state.value.credits)
    }
}
