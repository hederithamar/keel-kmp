package dev.keel.extras.purchases

import kotlin.time.Instant

/** What a plan gives: access while it is paid, or credits that are spent. */
sealed interface PlanEffect {
    data object Subscription : PlanEffect

    data class Credits(val amount: Int) : PlanEffect
}

/**
 * A plan of the app: its own [id] (the one the code uses: "pro", "credits-10") and what it gives. It is **not** the
 * provider's id: that one is translated in the [Purchases] implementation, so that changing provider or price does not touch
 * the rest of the app.
 */
data class Plan(val id: String, val effect: PlanEffect)

/**
 * A plan as it is offered today: with the name and price the provider says, already in the person's currency. [id] is
 * the product's in the store: a plan can be offered in several ways (monthly and annual) and the person picks one.
 */
data class Product(val plan: Plan, val title: String, val price: String, val id: String = plan.id)

/**
 * Where a subscription stands. Only [Active] and [Trialing] give access: with an overdue payment or paused the person is still
 * subscribed, but does not get in until it is resolved.
 */
enum class SubscriptionStatus(val grantsAccess: Boolean) {
    Active(true),
    Trialing(true),
    PastDue(false),
    Paused(false),
    Canceled(false),
}

/**
 * The person's subscription to [planId]. [cancelsAtPeriodEnd]: they already asked to cancel, but keep access until
 * [periodEnd] (what they already paid). [billingIssue]: the last charge failed and the store keeps trying; during its
 * grace period they keep access (it stays [SubscriptionStatus.Active]) and it is a good idea to tell them to check their payment.
 */
data class Subscription(
    val planId: String,
    val status: SubscriptionStatus,
    val periodEnd: Instant? = null,
    val cancelsAtPeriodEnd: Boolean = false,
    val billingIssue: Boolean = false,
) {
    /** Does it give access at [now]? The status allows it and the paid period has not ended. */
    fun grantsAccess(now: Instant): Boolean = status.grantsAccess && (periodEnd == null || now < periodEnd)
}

/** What the person has: their subscriptions and their credits. Without a session or without purchases, empty. */
data class PurchaseState(val subscriptions: List<Subscription> = emptyList(), val credits: Int = 0) {
    /** Does it have access through [planId] (or through any plan, if none is given) at [now]? */
    fun hasAccess(now: Instant, planId: String? = null): Boolean =
        subscriptions.any { (planId == null || it.planId == planId) && it.grantsAccess(now) }
}
