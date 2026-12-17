import dev.keel.buildlogic.lib
import dev.keel.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A feature's `api` module: the public contract (typed routes, models
 * the feature exposes). It is light and has no UI, so other features
 * can depend on it without dragging in the implementation.
 */
class FeatureApiConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("keel.kmp.library")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.getByName("commonMain").dependencies {
                implementation(libs.lib("kotlinx-serialization-core"))
                // A route is a Navigation 3 `NavKey`: whoever depends on the `api` sees it as such.
                api(libs.lib("androidx-navigation3-runtime"))
            }
        }
    }
}
