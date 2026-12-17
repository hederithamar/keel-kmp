plugins {
    alias(libs.plugins.keel.kmp.library)
}

/**
 * Optional (extras/README.md). Payments and subscriptions in the app's own words, without any provider: the plans, the
 * statuses of a subscription, "does it have access?", a fake version to build and test the screens and real purchases
 * against the base's server ([StorePurchases]). The provider is connected by implementing [Checkout]:
 * extras/revenuecat brings the RevenueCat one.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.foundation.common)
            api(libs.kotlinx.coroutines.core)
            // The base's server: `purchases/{uid}` in Firestore and the function that brings it up to date.
            implementation(projects.foundation.data)
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(projects.foundation.testing)
            implementation(libs.ktor.client.mock)
        }
    }
}
