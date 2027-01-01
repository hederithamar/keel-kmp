package dev.keel.extras.branches

import dev.keel.foundation.model.Branch
import dev.keel.foundation.model.Organization
import kotlinx.serialization.Serializable

/** What the directory holds: the active branches by name and the organizations that have any. */
@Serializable
internal data class Directory(
    val branches: List<Branch> = emptyList(),
    val organizations: List<Organization> = emptyList(),
) {
    /** An organization's name; its id if it is not known. */
    fun organizationName(id: String): String = organizations.firstOrNull { it.id == id }?.name ?: id

    /**
     * The branches of [organization] (null = all, also those without one) whose name, place or organization has every word
     * of [query], whatever its case or accents.
     */
    fun search(query: String, organization: String?): List<Branch> {
        val words = fold(query).split(' ').filter { it.isNotEmpty() }
        return branches.filter { b -> (organization == null || b.organization == organization) && words.all { it in b.search } }
    }

    companion object {
        /** The directory in the order it is shown, with the text it is searched by. */
        fun of(branches: List<Branch>, organizations: List<Organization>): Directory {
            val names = organizations.associate { it.id to it.name }
            val used = branches.mapNotNull { it.organization }.distinct()
            return Directory(
                branches = branches
                    .map { it.copy(search = fold(listOfNotNull(it.name, it.place, it.organization?.let(names::get)).joinToString(" "))) }
                    .sortedBy { fold(it.displayName) },
                // One that could not be read by name still filters, by its id.
                organizations = used.map { Organization(it, names[it] ?: it) }.sortedBy { fold(it.name) },
            )
        }
    }
}

private const val ACCENTED = "áàâäãåéèêëíìîïóòôöõúùûüñç" // fixed-text: letters to compare, nobody reads them
private const val PLAIN = "aaaaaaeeeeiiiiooooouuuunc"

/** [text] in lowercase and without accents: "Peñón" is found by typing "penon". */
internal fun fold(text: String): String = text.trim().lowercase().map { c ->
    val i = ACCENTED.indexOf(c)
    if (i < 0) c else PLAIN[i]
}.joinToString("")
