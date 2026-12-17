package dev.keel.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

internal fun Project.configureKotlinMultiplatform() {
    extensions.configure<KotlinMultiplatformExtension> {
        if (Platforms.android(project)) {
            // Android target of the com.android.kotlin.multiplatform.library plugin (AGP 9).
            // Equivalent to `kotlin { android { ... } }` in a build.gradle.kts.
            targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
                namespace = keelNamespace
                compileSdk { version = release(libs.int("android-compileSdk")) { minorApiLevel = libs.int("android-compileSdkMinor") } }
                minSdk = libs.int("android-minSdk")
            }
        }
        if (Platforms.ios(project)) {
            // No iosX64 (simulator on Intel Macs): Compose Multiplatform 1.12 no longer publishes it.
            iosArm64()
            iosSimulatorArm64()
        }
        if (Platforms.desktop(project)) {
            jvm {
                compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
            }
        }
        if (Platforms.web(project)) {
            @OptIn(ExperimentalWasmDsl::class)
            wasmJs { browser() }
        }

        compilerOptions {
            freeCompilerArgs.add("-Xexpect-actual-classes")
        }

        sourceSets.getByName("commonMain").dependencies {
            implementation(libs.lib("kotlinx-coroutines-core"))
        }
        sourceSets.getByName("commonTest").dependencies {
            implementation(kotlin("test"))
            implementation(libs.lib("kotlinx-coroutines-test"))
            implementation(libs.lib("turbine"))
        }
    }

}
