package dev.keel.extras.revenuecat

import dev.keel.extras.purchases.Checkout

internal actual fun platformCheckout(): Checkout = RevenueCatCheckout(RevenueCatConfig.ANDROID_KEY)
