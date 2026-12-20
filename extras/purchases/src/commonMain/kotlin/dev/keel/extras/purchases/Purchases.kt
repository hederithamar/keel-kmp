package dev.keel.extras.purchases

import dev.keel.foundation.common.Outcome
import kotlinx.coroutines.flow.StateFlow

/**
 * Buying and knowing what the person has. The screens observe [state] and ask [PurchaseState.hasAccess]; they never
 * talk to the provider.
 *
 * Whoever implements it with a real provider: what grants access is decided by **the server**, not the app (a modified
 * app can say it paid). The app only shows what the server confirms; see "Before charging for real" in the
 * module README.
 */
interface Purchases {
    val state: StateFlow<PurchaseState>

    /** What can be bought today, with its price. Empty if it could not be queried. */
    suspend fun products(): List<Product>

    /**
     * Starts the purchase of [product] (one of [products]); it ends when the provider answers. Cancelling halfway is
     * a harmless failure ([PurchaseCancelled]). If it was paid but the server could not confirm it, it fails with
     * [PaidButUnconfirmed]: it is not charged again; [refresh] brings it as soon as there is a connection. If the store
     * is waiting for something else, it fails with [PaymentPending]: [refresh] brings it once the payment goes through.
     */
    suspend fun buy(product: Product): Outcome<PurchaseState>

    /** Brings what the server has stored, without touching the store. Each purchases screen calls it on open. */
    suspend fun refresh(): Outcome<PurchaseState>

    /**
     * "Restore purchases": links to this account again what was bought with the store account (new phone). It goes
     * in a button the person taps, not on open: the store may ask them to sign in.
     */
    suspend fun restore(): Outcome<PurchaseState>
}

/** The person closed the purchase without paying. It is not an error that needs to be shown. */
class PurchaseCancelled : Exception("The purchase was canceled.")

/** The store charged, but the server has not confirmed it yet (offline, or it took long). It is not charged again. */
class PaidButUnconfirmed : Exception("The payment went through; confirmation is pending.")

/** The store has the order but not the money yet (a cash payment, a parent's permission). Nothing is granted until it is paid. */
class PaymentPending : Exception("The store is waiting for the payment.")

/** Purchases cannot be made here: there is no store (desktop), its keys are missing or there is no session. */
class StoreUnavailable : Exception("Purchases cannot be made here.")
