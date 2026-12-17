import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget

plugins {
    alias(libs.plugins.keel.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Design system in layers:
 * - token/: primitives (palette), semantic (roles) and component tokens. Pure, serializable Kotlin.
 * - model/: component data models, with no logic. Ready for a future foundation:sdui.
 * - theme/ and component/: the Compose layer that draws all of the above. The glass effect (Haze)
 *   is encapsulated in component/Glass.kt.
 * - composeResources/font: Literata (reading) and Inter (interface), static instances trimmed to
 *   Latin. OFL license in licenses/.
 */
kotlin {
    // Fonts are packaged as Android resources in this module.
    targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
        androidResources.enable = true
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.common)
            implementation(projects.foundation.model)
            // Each screen's lifecycle (LocalLifecycleOwner): a content entry knows whether its screen has already shown
            // its skeleton (motion/SkeletonShown.kt).
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.compose.components.resources)
            // Remote article images (AsyncImage).
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            api(libs.kotlinx.serialization.json)
            // implementation (not api): features never see Haze, only the DS components.
            implementation(libs.haze)
            implementation(libs.haze.blur)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        // Component UI tests on the JVM (runComposeUiTest), with this computer's graphics engine.
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(compose.desktop.currentOs)
        }
    }
}

compose.resources {
    packageOfResClass = "dev.keel.foundation.designsystem.resources"
}

// KEEL_SNAPSHOTS_RECORD=1 records the catalog snapshots (CatalogSnapshotTest): the tests write files that are not
// their outputs. Without saying so, Gradle took a recording run for one it already had and restored it from the build
// cache without running it, and the snapshots stayed as they were.
tasks.withType<Test>().configureEach {
    val recording = providers.environmentVariable("KEEL_SNAPSHOTS_RECORD").orElse("")
    inputs.property("snapshotsRecord", recording)
    outputs.cacheIf { recording.get() != "1" }
    outputs.upToDateWhen { recording.get() != "1" }
}
