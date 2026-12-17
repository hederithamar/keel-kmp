package dev.keel.extras.revenuecat

import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.domain.SessionRepository
import dev.keel.extras.purchases.Checkout
import dev.keel.extras.purchases.FakePurchases
import dev.keel.extras.purchases.FirestorePurchaseServer
import dev.keel.extras.purchases.KeelPlans
import dev.keel.extras.purchases.Purchases
import dev.keel.extras.purchases.StorePurchases
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provider
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient

/** This platform's store: RevenueCat on Android and iOS; on desktop, none. */
internal expect fun platformCheckout(): Checkout

/**
 * The app's purchases, in the graph: just by depending on this module, any screen can ask for [Purchases].
 *
 * - Without a server (demo mode): fake purchases with the plans from `config/plans.toml`.
 * - With a server: RevenueCat charges and the server confirms. Without this platform's store key (or on
 *   desktop) nothing can be bought, but what the person already has is visible.
 */
@ContributesTo(AppScope::class)
interface RevenueCatBindings {
    companion object {
        @Provides
        @SingleIn(AppScope::class)
        fun providePurchases(
            config: AppConfig,
            session: SessionRepository,
            rest: Provider<FirestoreRest>,
            client: Provider<HttpClient>,
        ): Purchases {
            val project = config.firebaseProjectId
            if (config.useFakeBackend || project == null) return FakePurchases(KeelPlans.plans)
            val server = FirestorePurchaseServer(rest(), client(), FirestorePurchaseServer.functionsUrl(project, RevenueCatConfig.FUNCTIONS_REGION))
            return StorePurchases(KeelPlans, platformCheckout(), server) { session.currentUser.value?.id }
        }
    }
}
