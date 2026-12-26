package dev.keel.foundation.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * The server that hands a content file only to who may see it (`backend/cloudflare`): Hosting cannot tell who is
 * asking. Its address comes in the Hosting manifest (`gate`), so it can move without a new version of the app.
 * Only `HostedContent` (foundation:content) talks to it: whoever needs a file keeps asking there.
 */
interface ContentGate {
    /** The account with a session right now; null without one. */
    val account: String?

    /** [account], every time it changes. */
    val accounts: Flow<String?>

    /** What this person may download, unless it is still [etag]. */
    suspend fun catalog(gate: String, etag: String?): GateReply

    /** The file at [path] of the content [slug]. */
    suspend fun file(gate: String, slug: String, path: String): GateReply

    /** The session a player shows the gate to download on its own ("Bearer …" without the word); null without one. */
    suspend fun session(): String? = null

    /** Everything the gate hands and who gets it by default; [GateReply.Denied] to anyone who does not administer. */
    suspend fun contents(gate: String): GateReply = GateReply.Unavailable
}

sealed interface GateReply {
    class Delivered(val body: ByteArray, val etag: String?) : GateReply

    data object Unchanged : GateReply

    /** The server checked, and this person may not have it (or it is gone): the saved copy goes too. */
    data object Denied : GateReply

    /** Nobody could check (no network, an expired session, a server error): what is saved stays. */
    data object Unavailable : GateReply
}

/** An app with no gate: everything comes from Hosting. */
object NoContentGate : ContentGate {
    override val account: String? = null
    override val accounts: Flow<String?> = flowOf(null)
    override suspend fun catalog(gate: String, etag: String?): GateReply = GateReply.Unavailable
    override suspend fun file(gate: String, slug: String, path: String): GateReply = GateReply.Unavailable
}
