package dev.keel.extras.purchases

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Real purchases, with any provider: the store charges ([checkout]) and the server says what the person has
 * ([server]). What the store answers to the app does **not** grant access: after paying, the server is asked
 * to confirm it with the provider, and only that reaches [state].
 *
 * It does not work on its own: each screen that shows purchases calls [refresh] on open (it brings what is stored) and the signed-in
 * person is checked on every call, so when switching accounts what belongs to the previous one is never seen.
 *
 * @param userId who holds the session now (null: nobody).
 */
class StorePurchases(
    private val catalog: PlanCatalog,
    private val checkout: Checkout,
    private val server: PurchaseServer,
    private val userId: () -> String?,
) : Purchases {
    private val _state = MutableStateFlow(PurchaseState())
    override val state: StateFlow<PurchaseState> = _state.asStateFlow()

    private val mutex = Mutex()
    private var identified: String? = null
    private var known = false

    override suspend fun products(): List<Product> = mutex.withLock {
        if (!checkout.available || session() == null) return emptyList()
        val offers = checkout.offers(catalog.entries.flatMap { it.products })
        // In catalog order, not the order the store answers in.
        catalog.entries.flatMap { entry ->
            entry.products.mapNotNull { id -> offers.firstOrNull { it.id.substringBefore(':') == id } }
                .map { Product(entry.plan, it.title, it.price, it.id) }
        }
    }

    override suspend fun buy(product: Product): Outcome<PurchaseState> = mutex.withLock {
        val user = session()
        if (user == null || !checkout.available || catalog.planOf(product.id)?.id != product.plan.id) return fail(StoreUnavailable())
        when (checkout.pay(product.id)) {
            PayResult.Cancelled -> fail(PurchaseCancelled())
            PayResult.Pending -> fail(PaymentPending())
            PayResult.Failed -> Outcome.Failure(AppError.Unknown())
            PayResult.Paid -> server.sync(user)?.let(::publish) ?: fail(PaidButUnconfirmed())
        }
    }

    override suspend fun refresh(): Outcome<PurchaseState> = mutex.withLock {
        val user = session() ?: return Outcome.Success(_state.value)
        server.state(user)?.let(::publish) ?: Outcome.Failure(AppError.Network)
    }

    override suspend fun restore(): Outcome<PurchaseState> = mutex.withLock {
        val user = session() ?: return Outcome.Success(_state.value)
        if (!checkout.available) return fail(StoreUnavailable())
        if (!checkout.restore()) return Outcome.Failure(AppError.Network)
        server.sync(user)?.let(::publish) ?: Outcome.Failure(AppError.Network)
    }

    /** The signed-in person, already introduced to the store. When switching accounts, what was shown is cleared. */
    private suspend fun session(): String? {
        val user = userId()
        if (known && user == identified) return user
        _state.value = PurchaseState()
        known = checkout.identify(user)
        identified = user
        return user.takeIf { known }
    }

    private fun publish(fresh: PurchaseState): Outcome<PurchaseState> {
        _state.value = fresh
        return Outcome.Success(fresh)
    }

    private fun fail(cause: Exception): Outcome<PurchaseState> = Outcome.Failure(AppError.Unknown(cause))
}
