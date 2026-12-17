package dev.keel.foundation.domain

import dev.keel.foundation.common.attempt

/**
 * A change in the shape of what is stored on the phone: a key that is renamed, a value whose format changes,
 * something old that no longer works. Whoever updates the app has the previous version's data stored; [run] leaves it as the
 * new one expects it.
 *
 * [version] is its place in the sequence: integers that only go up, one per migration, and a published one is never changed (some phones
 * have already run it). The base uses 1 to 999; a project, 1000 onward: that way a new version of the base
 * never takes a number the project already used. [run] must be able to run on a freshly installed phone, with nothing
 * stored, without failing or inventing data.
 *
 * It is contributed to the graph with `@Provides @IntoSet`; they run before anybody reads what is stored.
 */
class StoreMigration(val version: Int, val name: String, val run: (DeviceStore) -> Unit)

/**
 * Runs, in order, the [migrations] this phone does not have yet and records how far it got. If one fails, it
 * stays at the previous one and tries again at the next launch: none is skipped. Returns the ones it ran.
 */
class StoreMigrator(private val store: DeviceStore, migrations: Collection<StoreMigration>) {
    private val ordered = migrations.sortedBy { it.version }

    init {
        val repeated = ordered.groupBy { it.version }.filterValues { it.size > 1 }
        require(repeated.isEmpty()) {
            "Two stored-data migrations with the same version: " + repeated.values.joinToString { group -> group.joinToString(" and ") { "${it.name} (${it.version})" } } // fixed-text: for developers
        }
        require(ordered.all { it.version > 0 }) { "A stored-data migration's version is an integer greater than 0." }
    }

    fun migrate(): List<StoreMigration> {
        val done = mutableListOf<StoreMigration>()
        for (migration in ordered.filter { it.version > store.getInt(KEY, 0) }) {
            val ok = attempt { migration.run(store) }.isSuccess
            if (!ok) break
            store.putInt(KEY, migration.version)
            done += migration
        }
        return done
    }

    companion object {
        /** Where the version of the last migration that ran on this phone is recorded. */
        const val KEY = "store.schema"
    }
}
