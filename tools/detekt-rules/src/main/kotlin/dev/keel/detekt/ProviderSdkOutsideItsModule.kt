package dev.keel.detekt

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtImportDirective

/**
 * A provider's SDK (Firebase, payments, maps) is only touched in the module that wraps it: everything else talks to
 * Keel's interface, so changing providers means changing one module.
 *
 * `providers` are `package=paths` pairs: the package prefix and, comma-separated, the paths where it is fine.
 */
class ProviderSdkOutsideItsModule(config: Config) : Rule(
    config,
    "A provider's SDK is only imported in the module that wraps it.",
) {
    private val providers: List<String> by config(emptyList<String>())

    private val allowed by lazy { pairs(providers).mapValues { (_, paths) -> paths.split(',').map(String::trim).filter(String::isNotEmpty) } }

    override fun visitImportDirective(importDirective: KtImportDirective) {
        super.visitImportDirective(importDirective)
        val name = importDirective.importedFqName?.asString() ?: return
        val provider = providerOutOfPlace(name, importDirective.containingKtFile.virtualFilePath, allowed) ?: return
        report(
            Finding(
                Entity.from(importDirective),
                "`$provider` is imported outside its module (${allowed.getValue(provider).joinToString()}): use the Keel interface that wraps it.",
            ),
        )
    }
}

/**
 * The provider prefix [name] belongs to if the file [path] is not one of its places; otherwise, `null`. A place may
 * carry a star for any name inside one folder (`apps/<star>-android`: the Android entry point of every app).
 */
internal fun providerOutOfPlace(name: String, path: String, allowed: Map<String, List<String>>): String? {
    val provider = allowed.keys.filter { name == it || name.startsWith("$it.") }.maxByOrNull { it.length } ?: return null
    val normal = path.replace('\\', '/')
    return provider.takeIf { allowed.getValue(provider).none { place -> inPlace(normal, place) } }
}

private fun inPlace(path: String, place: String): Boolean =
    if ('*' !in place) {
        place in path
    } else {
        Regex(place.split('*').joinToString("[^/]*") { Regex.escape(it) }).containsMatchIn(path)
    }
