package dev.keel.foundation.content

import kotlinx.serialization.Serializable

/** What [account] may download: `{ content slug: { path: hash } }`, as the gate last said. */
@Serializable
internal data class Granted(val account: String, val etag: String? = null, val content: Map<String, Map<String, String>> = emptyMap()) {
    /** Each path's content slug. */
    val slugs: Map<String, String> by lazy { content.flatMap { (slug, files) -> files.keys.map { it to slug } }.toMap() }

    /** Each path's hash, as in [Manifest.files]. */
    val files: Map<String, String> by lazy { content.values.fold(emptyMap()) { all, files -> all + files } }
}

/**
 * A content only the gate hands. [default]: who gets it when nobody chose in the app ([PUBLIC], anyone with an account; any
 * other, nobody); null = nobody has decided yet. [title]: its name, for one the app does not know.
 */
@Serializable
data class GatedContent(val default: String? = null, val title: String? = null) {
    companion object {
        const val PUBLIC = "public"
    }
}

/** The body of `/contents`. */
@Serializable
internal data class GateContents(val content: Map<String, GatedContent> = emptyMap())

/** The body of `/catalog`. */
@Serializable
internal data class GateCatalog(val content: Map<String, Map<String, String>> = emptyMap())
