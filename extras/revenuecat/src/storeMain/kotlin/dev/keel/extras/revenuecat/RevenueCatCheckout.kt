package dev.keel.extras.revenuecat

import com.revenuecat.purchases.kmp.Purchases
import com.revenuecat.purchases.kmp.configure
import com.revenuecat.purchases.kmp.models.PurchasesErrorCode
import com.revenuecat.purchases.kmp.models.StoreProduct
import dev.keel.extras.purchases.Checkout
import dev.keel.extras.purchases.Offer
import dev.keel.extras.purchases.PayResult
import dev.keel.foundation.common.DebugOverrides
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * The store with RevenueCat. It only charges and introduces the person: what its SDK says the person has
 * (`CustomerInfo`) is **not used**; the server confirms that with the secret key.
 *
 * The SDK is never configured without a person: this way no purchase ends up in an anonymous account that would later have to be moved to the
 * real one. The id it receives is the session's, the same one the server stores `purchases/{uid}` under.
 */
internal class RevenueCatCheckout(private val apiKey: String) : Checkout {
    // The SDK closes the app on purpose if a store build carries the Test Store key: there, it is as if there were no key.
    override val available: Boolean get() = apiKey.isNotBlank() && (DebugOverrides.enabled || !apiKey.startsWith(TEST_KEY))

    // What the store last offered: charging needs its product, not just its id.
    private var offered = mapOf<String, StoreProduct>()

    override suspend fun identify(userId: String?): Boolean {
        if (!available) return false
        if (!Purchases.isConfigured) {
            if (userId != null) Purchases.configure(apiKey) { appUserId = userId }
            return true
        }
        val purchases = Purchases.sharedInstance
        return when {
            userId == null && purchases.isAnonymous -> true
            userId == null -> suspendCoroutine { c -> purchases.logOut(onError = { c.resume(false) }, onSuccess = { c.resume(true) }) }
            purchases.appUserID == userId -> true
            else -> suspendCoroutine { c -> purchases.logIn(userId, onError = { c.resume(false) }, onSuccess = { _, _ -> c.resume(true) }) }
        }
    }

    override suspend fun offers(ids: List<String>): List<Offer> {
        if (!Purchases.isConfigured || ids.isEmpty()) return emptyList()
        val products = suspendCoroutine<List<StoreProduct>> { c ->
            Purchases.sharedInstance.getProducts(ids, onError = { c.resume(emptyList()) }, onSuccess = { c.resume(it) })
        }
        offered = products.associateBy { it.id }
        return products.map { Offer(it.id, it.title, it.price.formatted) }
    }

    override suspend fun pay(id: String): PayResult {
        if (!Purchases.isConfigured) return PayResult.Failed
        val product = offered[id] ?: offers(listOf(id.substringBefore(':'))).let { offered[id] } ?: return PayResult.Failed
        return suspendCoroutine { c ->
            Purchases.sharedInstance.purchase(
                storeProduct = product,
                onError = { error, cancelled ->
                    c.resume(
                        when {
                            cancelled -> PayResult.Cancelled
                            error.code == PurchasesErrorCode.PaymentPendingError -> PayResult.Pending
                            else -> PayResult.Failed
                        },
                    )
                },
                onSuccess = { _, _ -> c.resume(PayResult.Paid) },
            )
        }
    }

    override suspend fun restore(): Boolean {
        if (!Purchases.isConfigured) return false
        return suspendCoroutine { c -> Purchases.sharedInstance.restorePurchases(onError = { c.resume(false) }, onSuccess = { c.resume(true) }) }
    }

    private companion object {
        const val TEST_KEY = "test_"
    }
}
