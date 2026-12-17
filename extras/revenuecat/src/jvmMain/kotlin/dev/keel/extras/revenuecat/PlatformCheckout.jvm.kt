package dev.keel.extras.revenuecat

import dev.keel.extras.purchases.Checkout
import dev.keel.extras.purchases.NoCheckout

internal actual fun platformCheckout(): Checkout = NoCheckout
