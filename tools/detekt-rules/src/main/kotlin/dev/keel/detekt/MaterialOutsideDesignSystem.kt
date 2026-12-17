package dev.keel.detekt

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression

/**
 * A screen does not directly use a Material component that the design system already wraps (a button, a card, a
 * dialog): it uses Keel's, which is the one that follows the project's brand. Inside the design system it is fine.
 *
 * `components` are `Material=Keel` pairs; `allowedPaths`, path fragments where the rule does not apply.
 */
class MaterialOutsideDesignSystem(config: Config) : Rule(
    config,
    "A Material component that the design system already wraps is used through its Keel version.",
) {
    private val components: List<String> by config(DefaultComponents)
    private val allowedPaths: List<String> by config(listOf("/foundation/designsystem/"))

    private val replacements by lazy { pairs(components) }

    /** Covers the `import` (its name is a dotted expression) and the fully written form: `androidx.compose.material3.Button(…)`. */
    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        if (expression.receiverExpression.text in MaterialPackages) {
            val name = expression.selectorExpression?.text.orEmpty().substringBefore('(').substringBefore('<').trim()
            check("${expression.receiverExpression.text}.$name", expression.containingKtFile.virtualFilePath, expression)
        }
    }

    private fun check(name: String, path: String, element: org.jetbrains.kotlin.psi.KtElement) {
        val use = materialReplacement(name, path, replacements, allowedPaths) ?: return
        report(Finding(Entity.from(element), "Material's `${name.substringAfterLast('.')}` is used directly: use `$use` from the design system."))
    }

    companion object {
        val DefaultComponents = listOf(
            "Button=KeelButton", "OutlinedButton=KeelButton", "FilledTonalButton=KeelButton", "ElevatedButton=KeelButton",
            "TextField=KeelTextField", "OutlinedTextField=KeelTextField",
            "Card=KeelCard", "ElevatedCard=KeelCard", "OutlinedCard=KeelCard",
            "AlertDialog=KeelDialog", "ModalBottomSheet=KeelSheet",
            "TopAppBar=KeelTopBar", "CenterAlignedTopAppBar=KeelTopBar",
            "HorizontalDivider=KeelDivider", "AssistChip=KeelChip", "FilterChip=KeelChip",
        )
    }
}

internal val MaterialPackages = setOf("androidx.compose.material3", "androidx.compose.material")

/** `"A=B"` → `A` to `B`. A badly written pair is ignored. */
internal fun pairs(entries: List<String>): Map<String, String> =
    entries.mapNotNull { entry -> entry.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0].trim() to it[1].trim() } }.toMap()

/**
 * If [name] (the full name of what is imported or used) is a Material component with a Keel version and the
 * file [path] is not in an allowed place, the Keel component that goes in its place; otherwise, `null`.
 */
internal fun materialReplacement(name: String, path: String, replacements: Map<String, String>, allowedPaths: List<String>): String? {
    val owner = name.substringBeforeLast('.', "")
    if (owner !in MaterialPackages) return null
    if (allowedPaths.any { it in path.replace('\\', '/') }) return null
    return replacements[name.substringAfterLast('.')]
}
