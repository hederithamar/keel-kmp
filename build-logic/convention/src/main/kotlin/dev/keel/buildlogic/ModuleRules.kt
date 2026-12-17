package dev.keel.buildlogic

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.kotlin.dsl.withType

/**
 * Module rules, checked when the build is configured (see the README's module rules):
 * - `:feature:x:impl` does not depend on any other `:feature:*:impl`.
 * - `:feature:x:api` does not depend on any `:feature:*:impl`.
 * - `:core:*` does not depend on `:feature:*` or on `:apps:*`.
 * - `:core:*` does not depend on `:extras:*` (they are optional: the base has to compile without them).
 * - `:extras:*` does not depend on `:feature:*` or on `:apps:*`: only on `:core:*` and on other extras.
 * Only the apps (the apps folder) know the `impl` modules.
 *
 * If a rule is broken, the build fails in the configuration phase with the module and the dependency.
 */
internal fun Project.enforceModuleRules() {
    val self = path
    configurations.configureEach {
        val configuration = name
        dependencies.withType<ProjectDependency>().configureEach {
            val target = path
            ruleViolation(self, target)?.let { rule ->
                throw GradleException(
                    "Forbidden dependency in $self ($configuration): $target.\n$rule",
                )
            }
        }
    }
}

private val featureImpl = Regex("^:feature:[^:]+:impl$")
private val featureApi = Regex("^:feature:[^:]+:api$")

/** Returns the rule that `from -> to` breaks, or null if the dependency is allowed. */
internal fun ruleViolation(from: String, to: String): String? = when {
    from == to -> null
    from.matches(featureImpl) && to.matches(featureImpl) ->
        "An impl does not depend on another impl: use its api module and let the app connect the navigation."
    from.matches(featureApi) && to.matches(featureImpl) ->
        "An api does not depend on any impl: the api is the feature's light contract."
    from.startsWith(":core:") && (to.startsWith(":feature:") || to.startsWith(":apps:")) ->
        "core does not depend on features or on apps: move the shared contract to core."
    from.startsWith(":core:") && to.startsWith(":extras:") ->
        "core does not depend on an optional module: the base has to compile without extras."
    from.startsWith(":extras:") && (to.startsWith(":feature:") || to.startsWith(":apps:")) ->
        "An optional module does not depend on features or on apps: only on core and on other extras."
    else -> null
}
