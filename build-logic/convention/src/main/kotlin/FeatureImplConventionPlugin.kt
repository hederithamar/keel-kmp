import dev.keel.buildlogic.lib
import dev.keel.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A feature's `impl` module: UI, ViewModel and use cases. Its ViewModels are
 * contributed to the Metro graph with @ContributesIntoMap(AppScope::class).
 *
 * Dependency rule: an `impl` depends on `foundation:*` and on the `api` modules it
 * needs, never on another `impl`. Only the apps (the apps folder) know the `impl` modules.
 */
class FeatureImplConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("keel.kmp.compose")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.getByName("commonMain").dependencies {
                implementation(project(":foundation:common"))
                implementation(project(":foundation:model"))
                implementation(project(":foundation:domain"))
                implementation(project(":foundation:designsystem"))
                implementation(project(":foundation:navigation"))

                implementation(libs.lib("androidx-lifecycle-viewmodel-compose"))
                implementation(libs.lib("androidx-navigation3-ui"))
                implementation(libs.lib("kotlinx-serialization-core"))
                implementation(libs.lib("metrox-viewmodel-compose"))
            }
            // The shared test doubles (session, sign-in, roles, clock): every feature has them at hand in its tests.
            sourceSets.getByName("commonTest").dependencies {
                implementation(project(":foundation:testing"))
            }
        }
    }
}
