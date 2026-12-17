package dev.keel.foundation.domain

/**
 * What was retired from the app from the review board (`retired/{kind~id}`): a news item or a content
 * screen someone removed, or whatever the project adds with its own type. Features that show published
 * content ask with [RetiredContent.key] before showing it. Different from [HiddenContent], which is what each
 * person hides for themselves.
 */
interface RetiredContent {
    /** The retired ones as `{kind}~{id}`; empty without network, without a session or without a server (then everything is shown). */
    suspend fun retired(): Set<String>

    /** Forgets what it had saved: the next question reads again (after retiring or restoring something). */
    fun forget() {}

    /** Was [kind]/[id] retired? */
    suspend fun isRetired(kind: String, id: String): Boolean = key(kind, id) in retired()

    companion object {
        /** The types the base names. A project also uses its own: the type is free text. */
        const val NEWS = "news"
        const val SCREEN = "screen"

        /** The document id: `{kind}~{id}` with `/` changed to `~`. */
        fun key(kind: String, id: String) = "$kind~${id.replace('/', '~')}"
    }
}

/** Nothing retired (tests, previews and apps without the board). */
object NothingRetired : RetiredContent {
    override suspend fun retired(): Set<String> = emptySet()
}
