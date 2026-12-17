package dev.keel.foundation.moderation

import dev.keel.foundation.common.Texts
import dev.keel.foundation.model.ContentKind
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Why something is reported (the ids are the ones in the rules). */
enum class ReportReason(val id: String) {
    Offensive("offensive"),
    False("false"),
    Spam("spam"),
    Other("other");

    /** How it is presented to the person, in the current language. */
    val label: String
        get() = when (this) {
            Offensive -> Texts.Moderation.Reasons.offensive
            False -> Texts.Moderation.Reasons.misleading
            Spam -> Texts.Moderation.Reasons.spam
            Other -> Texts.Moderation.Reasons.other
        }

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id } ?: Other
    }
}

/**
 * Something a person published that can be reported. [kind]: what it is ([ContentKind.NOTICE] or the type the project
 * defines); [path]: where it is in Firestore; [author]: how it is signed; [authorUid]: who published it (empty if
 * unknown: it can be reported, but there is no one to hide).
 */
data class ReportTarget(val kind: String, val path: String, val title: String, val author: String, val authorUid: String) {
    companion object {
        fun notice(id: String, title: String, author: String, authorUid: String) = ReportTarget(ContentKind.NOTICE, noticePath(id), title, author, authorUid)

        fun noticePath(id: String) = "notices/$id"
    }
}

/** A report as an admin reads it. */
data class ContentReport(
    val id: String,
    val kind: String,
    val path: String,
    val title: String,
    val author: String,
    val authorUid: String,
    val reason: ReportReason,
    val note: String?,
    val createdAt: Instant,
)

/** What was reported, with all its reports: they are handled together. */
data class ReportedItem(val path: String, val reports: List<ContentReport>) {
    val first: ContentReport get() = reports.first()
    val kind: String get() = first.kind

    /** Who published it (the first report that knows). */
    val authorUid: String get() = reports.firstOrNull { it.authorUid.isNotEmpty() }?.authorUid.orEmpty()

    fun late(now: Instant = Clock.System.now()): Boolean = now - first.createdAt > ANSWER_WITHIN

    companion object {
        /** What is promised to whoever reports. */
        val ANSWER_WITHIN = 24.hours
    }
}

/** The pending reports per content; whatever has waited longest comes first. */
fun groupReports(reports: List<ContentReport>): List<ReportedItem> =
    reports.groupBy { it.path }.map { (path, list) -> ReportedItem(path, list.sortedBy { it.createdAt }) }.sortedBy { it.first.createdAt }

/** The content as it is now: its title, who signs it and what it says, line by line. */
data class ReportedContent(val title: String, val author: String, val lines: List<String>, val links: List<String> = emptyList())

class ReportException(message: String) : Exception(message)
