import dev.keel.buildlogic.Platforms
import dev.keel.buildlogic.configureKotlinMultiplatform
import dev.keel.buildlogic.enforceModuleRules
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * A Kotlin Multiplatform module with no UI, with the targets defined in gradle.properties.
 * It applies Metro so that any module can contribute bindings to the graph (@ContributesTo, @ContributesBinding...).
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        if (Platforms.android(this)) pluginManager.apply("com.android.kotlin.multiplatform.library")
        pluginManager.apply("dev.zacsweers.metro")
        configureKotlinMultiplatform()
        enforceModuleRules()
    }
}
