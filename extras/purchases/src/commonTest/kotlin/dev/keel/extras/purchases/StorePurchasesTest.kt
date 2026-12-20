package dev.keel.extras.purchases

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class StorePurchasesTest {
    private val pro = Plan("pro", PlanEffect.Subscription)
    private val pack = Plan("credits-10", PlanEffect.Credits(10))
    private val catalog = PlanCatalog(listOf(CatalogPlan(pro, listOf("pro_monthly", "pro_annual")), CatalogPlan(pack, listOf("credits_10"))))
    private val active = PurchaseState(listOf(Subscription("pro", SubscriptionStatus.Active)))

    private class Store : Checkout {
        override var available = true
        val identified = mutableListOf<String?>()
        var offered = listOf<Offer>()
        var result = PayResult.Paid
        val paid = mutableListOf<String>()
        var restored = 0

        override suspend fun identify(userId: String?): Boolean = identified.add(userId)

        override suspend fun offers(ids: List<String>): List<Offer> = offered.filter { it.id.substringBefore(':') in ids }

        override suspend fun pay(id: String): PayResult = result.also { if (it == PayResult.Paid) paid += id }

        override suspend fun restore(): Boolean = true.also { restored++ }
    }

    private class Server : PurchaseServer {
        val saved = mutableMapOf<String, PurchaseState>()
        var afterSync: PurchaseState? = null
        var offline = false
        var syncs = 0

        override suspend fun state(userId: String): PurchaseState? = if (offline) null else saved[userId] ?: PurchaseState()

        override suspend fun sync(userId: String): PurchaseState? {
            if (offline) return null
            syncs++
            afterSync?.let { saved[userId] = it }
            return state(userId)
        }
    }

    private val store = Store()
    private val server = Server()
    private var user: String? = "ana"
    private val purchases = StorePurchases(catalog, store, server) { user }

    @Test
    fun productsComeInCatalogOrderWithTheStorePriceAndOnlyTheOnesTheStoreHas() = runTest {
        // The store answers in another order, with a product that is not in the catalog and without the annual one.
        store.offered = listOf(Offer("credits_10", "10 credits", "$29"), Offer("other", "Other", "$1"), Offer("pro_monthly:base", "Pro", "$99"))
        assertEquals(
            listOf(Product(pro, "Pro", "$99", "pro_monthly:base"), Product(pack, "10 credits", "$29", "credits_10")),
            purchases.products(),
        )
        assertEquals(listOf<String?>("ana"), store.identified)
    }

    @Test
    fun payingGivesNothingUntilTheServerConfirmsIt() = runTest {
        server.afterSync = active
        val outcome = purchases.buy(Product(pro, "Pro", "$99", "pro_monthly"))
        assertEquals(Outcome.Success(active), outcome)
        assertEquals(active, purchases.state.value)
        assertEquals(listOf("pro_monthly"), store.paid)
        assertEquals(1, server.syncs)
    }

    @Test
    fun paidButTheServerCouldNotConfirmSaysSoAndGivesNoAccess() = runTest {
        server.offline = true
        val outcome = purchases.buy(Product(pro, "Pro", "$99", "pro_monthly"))
        assertIs<PaidButUnconfirmed>(((outcome as Outcome.Failure).error as AppError.Unknown).cause)
        assertEquals(PurchaseState(), purchases.state.value)
    }

    @Test
    fun cancellingIsItsOwnFailureAndNothingIsAskedOfTheServer() = runTest {
        store.result = PayResult.Cancelled
        val outcome = purchases.buy(Product(pro, "Pro", "$99", "pro_monthly"))
        assertIs<PurchaseCancelled>(((outcome as Outcome.Failure).error as AppError.Unknown).cause)
        assertEquals(0, server.syncs)
    }

    @Test
    fun aPaymentTheStoreIsWaitingForIsItsOwnFailureAndGivesNoAccess() = runTest {
        store.result = PayResult.Pending
        val outcome = purchases.buy(Product(pro, "Pro", "$99", "pro_monthly"))
        assertIs<PaymentPending>(((outcome as Outcome.Failure).error as AppError.Unknown).cause)
        assertEquals(PurchaseState(), purchases.state.value)
        assertEquals(0, server.syncs)

        // The payment went through later: the provider told the server and opening the screen brings it.
        server.saved["ana"] = active
        assertEquals(Outcome.Success(active), purchases.refresh())
    }

    @Test
    fun aProductThatIsNotOfThatPlanIsNotCharged() = runTest {
        val outcome = purchases.buy(Product(pro, "Pro", "$99", "credits_10"))
        assertIs<StoreUnavailable>(((outcome as Outcome.Failure).error as AppError.Unknown).cause)
        assertTrue(store.paid.isEmpty())
    }

    @Test
    fun refreshReadsWhatTheServerHasWithoutTouchingTheStore() = runTest {
        store.available = false
        server.saved["ana"] = active
        assertEquals(Outcome.Success(active), purchases.refresh())
        assertEquals(0, store.restored)
        assertEquals(0, server.syncs)
        assertTrue(purchases.products().isEmpty())
        assertIs<Outcome.Failure>(purchases.restore())
    }

    @Test
    fun restoreRelinksInTheStoreAndAsksTheServerAgain() = runTest {
        server.afterSync = active
        assertEquals(Outcome.Success(active), purchases.restore())
        assertEquals(1, store.restored)
        assertEquals(1, server.syncs)
    }

    @Test
    fun changingAccountNeverShowsWhatThePreviousOneHad() = runTest {
        server.saved["ana"] = active
        purchases.refresh()
        assertEquals(active, purchases.state.value)

        user = "luis"
        assertTrue(purchases.products().isEmpty())
        assertEquals(PurchaseState(), purchases.state.value)
        assertEquals(listOf<String?>("ana", "luis"), store.identified)

        user = null
        assertEquals(Outcome.Success(PurchaseState()), purchases.refresh())
        assertIs<Outcome.Failure>(purchases.buy(Product(pro, "Pro", "$99", "pro_monthly")))
        assertTrue(store.paid.isEmpty())
    }

    @Test
    fun refreshWithoutConnectionFailsAndKeepsWhatWasShown() = runTest {
        server.saved["ana"] = active
        purchases.refresh()
        server.offline = true
        assertEquals(Outcome.Failure(AppError.Network), purchases.refresh())
        assertEquals(active, purchases.state.value)
    }
}
