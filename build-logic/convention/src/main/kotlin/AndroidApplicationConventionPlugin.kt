import com.android.build.api.dsl.ApplicationExtension
import dev.keel.buildlogic.appVersion
import dev.keel.buildlogic.buildNumber
import dev.keel.buildlogic.int
import dev.keel.buildlogic.libs
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Android application module (native entry point).
 * AGP 9 has Kotlin built in, so org.jetbrains.kotlin.android is no longer applied.
 */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

        extensions.configure<ApplicationExtension> {
            compileSdk { version = release(libs.int("android-compileSdk")) { minorApiLevel = libs.int("android-compileSdkMinor") } }
            defaultConfig {
                minSdk = libs.int("android-minSdk")
                targetSdk = libs.int("android-targetSdk")
                // The version of every app: identity.properties (app.version) and the commits as the build number.
                versionName = appVersion()
                versionCode = buildNumber()
            }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
            buildFeatures { compose = true }
        }
    }
}
