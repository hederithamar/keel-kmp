package dev.keel.extras.purchases

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Fake purchases, in memory: to build the screens and test without anyone's accounts. Buying a subscription leaves it
 * active for [PERIOD_DAYS] days; buying credits adds them. Nothing is charged and everything is lost when the app closes.
 *
 * [failNext] makes the next purchase fail (the person cancelled, the card did not go through), to test that screen.
 */
class FakePurchases(
    private val plans: List<Plan>,
    private val now: () -> Instant = { Clock.System.now() },
) : Purchases {
    private val ledger = PurchaseLedger()
    private var provider = listOf<Subscription>()
    private var events = 0
    private val _state = MutableStateFlow(ledger.state)
    override val state: StateFlow<PurchaseState> = _state.asStateFlow()

    var failNext: Boolean = false

    override suspend fun products(): List<Product> = plans.map { plan ->
        Product(plan, title = plan.id, price = if (plan.effect is PlanEffect.Subscription) "$0 / mes (demo)" else "$0 (demo)")
    }

    override suspend fun buy(product: Product): Outcome<PurchaseState> {
        val plan = product.plan
        if (failNext) {
            failNext = false
            return Outcome.Failure(AppError.Unknown(PurchaseCancelled()))
        }
        val credits = when (val effect = plan.effect) {
            is PlanEffect.Credits -> effect.amount
            PlanEffect.Subscription -> {
                provider = provider.filterNot { it.planId == plan.id } + Subscription(plan.id, SubscriptionStatus.Active, now() + PERIOD_DAYS.days)
                0
            }
        }
        ledger.apply(ProviderEvent("demo-${++events}", credits), provider)
        return publish()
    }

    override suspend fun refresh(): Outcome<PurchaseState> = publish()

    override suspend fun restore(): Outcome<PurchaseState> = publish()

    /** To test screens: sets the subscription to [planId] to [status] (payment overdue, paused, canceled…). */
    fun set(planId: String, status: SubscriptionStatus, cancelsAtPeriodEnd: Boolean = false) {
        provider = provider.map { if (it.planId == planId) it.copy(status = status, cancelsAtPeriodEnd = cancelsAtPeriodEnd) else it }
        ledger.apply(ProviderEvent("demo-${++events}"), provider)
        publish()
    }

    fun spend(amount: Int): Boolean = ledger.spend(amount).also { publish() }

    private fun publish(): Outcome<PurchaseState> {
        _state.value = ledger.state
        return Outcome.Success(ledger.state)
    }

    private companion object {
        const val PERIOD_DAYS = 30
    }
}
