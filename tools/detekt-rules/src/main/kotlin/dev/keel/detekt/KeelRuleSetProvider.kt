package dev.keel.detekt

import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider

/** The rules that guard what Keel promises: they are configured in `config/detekt/detekt.yml`, under `keel`. */
class KeelRuleSetProvider : RuleSetProvider {
    override val ruleSetId = RuleSetId("keel")

    override fun instance() = RuleSet(ruleSetId, listOf(::MaterialOutsideDesignSystem, ::ProviderSdkOutsideItsModule))
}
