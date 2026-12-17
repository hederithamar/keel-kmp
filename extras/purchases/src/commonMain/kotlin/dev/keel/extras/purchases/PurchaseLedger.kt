package dev.keel.extras.purchases

/**
 * A provider notification ("it was paid", "it was canceled"): its unique [id] and, if it gives credits, how many. It does not carry the
 * subscription status on purpose: see [PurchaseLedger].
 */
data class ProviderEvent(val id: String, val credits: Int = 0)

/**
 * How provider notifications are applied without mistakes. It is the rule the project's server must follow;
 * here it is without a provider so it can be tested and so the fake version behaves like a real one.
 *
 * Notifications arrive **repeated and out of order**, so:
 * - The subscription status is **not taken from the notification**: on each notification the provider is asked again
 *   ([fresh]) and it is overwritten. An old notification arriving late cannot send anyone back to an earlier status.
 * - What is granted **only once** (credits) is recorded by the notification id: the same notification twice does not grant double.
 */
class PurchaseLedger(initial: PurchaseState = PurchaseState()) {
    var state: PurchaseState = initial
        private set
    private val processed = mutableSetOf<String>()

    /** Applies [event] with what the provider says **now** ([fresh]). Returns false if that notification had already been applied. */
    fun apply(event: ProviderEvent, fresh: List<Subscription>): Boolean {
        val first = processed.add(event.id)
        state = state.copy(subscriptions = fresh, credits = state.credits + if (first) event.credits else 0)
        return first
    }

    /** Spends [amount] credits; false (and nothing changes) if there are not enough. */
    fun spend(amount: Int): Boolean {
        if (amount <= 0 || amount > state.credits) return false
        state = state.copy(credits = state.credits - amount)
        return true
    }
}
