package dev.keel.foundation.model

import kotlinx.serialization.Serializable

/**
 * What kind of content people with a role publish (the `kind` of a report). The base only names
 * notices; each project adds its own (it is free text: "post", "event"…).
 */
object ContentKind {
    const val NOTICE = "notice"
}

/**
 * Someone whose content the person no longer wants to see. [label]: how they signed what was hidden (the only thing shown);
 * [from]: the title of it, to recognize it in Profile › Hidden content.
 */
@Serializable
data class HiddenAuthor(val uid: String, val label: String, val from: String = "")

/** Something the person reported: it is hidden only from them. [path]: where it lives in Firestore (`notices/{id}`). */
@Serializable
data class HiddenItem(val path: String, val kind: String, val title: String)

/** What the person hid. */
@Serializable
data class Hidden(val authors: List<HiddenAuthor> = emptyList(), val items: List<HiddenItem> = emptyList()) {
    val isEmpty: Boolean get() = authors.isEmpty() && items.isEmpty()

    /** Whether what is at [path], published by [authorUid] (empty: unknown), is hidden from them. */
    fun hides(path: String, authorUid: String?): Boolean =
        items.any { it.path == path } || (!authorUid.isNullOrEmpty() && authors.any { it.uid == authorUid })
}
