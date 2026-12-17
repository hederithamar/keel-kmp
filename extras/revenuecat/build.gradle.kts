import dev.keel.buildlogic.KeelEnvironment
import dev.keel.buildlogic.keelEnvironment
import dev.keel.buildlogic.rawProperty

plugins {
    alias(libs.plugins.keel.kmp.library)
}

/**
 * Optional (extras/README.md). Charging with RevenueCat (App Store and Google Play): connects its SDK to `extras/purchases`
 * and puts the app's purchases in the graph. How to configure it: this module's README.md.
 *
 * Its keys go in local.properties (they are the app's **public** ones, one per store; the secret one lives only on the
 * server):
 * ```
 * keel.revenuecat.androidKey=goog_...
 * keel.revenuecat.iosKey=appl_...
 * keel.functions.region=us-central1     # only if your functions are not in that region
 * ```
 * With a test environment, the same ones with `keel.dev.` (like the Firebase ones).
 */
abstract class GenerateRevenueCatConfig : DefaultTask() {
    @get:Input abstract val androidKey: Property<String>
    @get:Input abstract val iosKey: Property<String>
    @get:Input abstract val region: Property<String>
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        fun literal(value: String) = "\"" + value.trim().replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""
        val file = outputDir.get().file("dev/keel/extras/revenuecat/RevenueCatConfig.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |// Generated from local.properties (extras/revenuecat/build.gradle.kts): do not edit by hand.
            |package dev.keel.extras.revenuecat
            |
            |internal object RevenueCatConfig {
            |    const val ANDROID_KEY: String = ${literal(androidKey.get())}
            |    const val IOS_KEY: String = ${literal(iosKey.get())}
            |    const val FUNCTIONS_REGION: String = ${literal(region.get().ifBlank { "us-central1" })}
            |}
            |""".trimMargin(),
        )
    }
}

// Like the Firebase keys: in test they are read from `keel.dev.…`, without falling back to the production ones.
fun envProperty(key: String): String =
    rawProperty(if (keelEnvironment() == KeelEnvironment.DEV) "keel.dev." + key.removePrefix("keel.") else key)

val generateRevenueCatConfig = tasks.register<GenerateRevenueCatConfig>("generateRevenueCatConfig") {
    androidKey.set(envProperty("keel.revenuecat.androidKey"))
    iosKey.set(envProperty("keel.revenuecat.iosKey"))
    region.set(envProperty("keel.functions.region"))
    outputDir.set(layout.buildDirectory.dir("generated/revenueCatConfig/commonMain/kotlin"))
}

kotlin {
    sourceSets {
        commonMain {
            kotlin.srcDir(generateRevenueCatConfig.flatMap { it.outputDir })
            dependencies {
                api(projects.extras.purchases)
                implementation(projects.foundation.common)
                implementation(projects.foundation.domain)
                implementation(projects.foundation.data)
                implementation(libs.ktor.client.core)
            }
        }
        // The SDK only exists where there is a store (Android and iOS). `storeMain` is the same code for both; on
        // desktop it does not get in, and there purchases are only viewed (NoCheckout).
        matching { it.name == "androidMain" || it.name == "iosMain" }.configureEach {
            kotlin.srcDir("src/storeMain/kotlin")
            dependencies { implementation(libs.revenuecat.purchases.core) }
        }
    }
}
