package dev.keel.extras.purchases

/** A product as the store offers it today: its [id] there, and the name and price already in the person's currency. */
data class Offer(val id: String, val title: String, val price: String)

/** How a charge ended. [Pending]: the store is waiting for something else (a cash payment, a parent's permission). */
enum class PayResult { Paid, Pending, Cancelled, Failed }

/**
 * The store, and nothing more: the only thing a provider has to know how to do. Whoever connects a new one implements this;
 * the plans, the status and what grants access are already resolved by [StorePurchases] with the server.
 *
 * It does not decide what the person has: the server says that ([PurchaseServer]).
 */
interface Checkout {
    /** Can purchases be made here? False without a store (desktop) or without its keys. */
    val available: Boolean

    /**
     * Tells the store who the signed-in person is ([userId]) or that there is nobody anymore (null). It has to be the
     * same id the server uses: that is how purchases are found. False if it could not.
     */
    suspend fun identify(userId: String?): Boolean

    /** The products [ids] the store offers today. Those it does not know are left out. Empty if it could not be queried. */
    suspend fun offers(ids: List<String>): List<Offer>

    /** Charges for product [id] (one of [offers]); it ends when the person pays, cancels, fails or leaves it pending. */
    suspend fun pay(id: String): PayResult

    /** Links to the person again what they already bought with their store account (new phone). */
    suspend fun restore(): Boolean
}

/** Without a store: what the person already has is visible (the server says it), but nothing is bought here. */
object NoCheckout : Checkout {
    override val available: Boolean = false

    override suspend fun identify(userId: String?): Boolean = true

    override suspend fun offers(ids: List<String>): List<Offer> = emptyList()

    override suspend fun pay(id: String): PayResult = PayResult.Failed

    override suspend fun restore(): Boolean = true
}
