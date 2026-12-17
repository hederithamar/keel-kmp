# Local database (optional)

For storing on the phone what does not fit in preferences: server lists to view offline, drafts, history. It uses
[SQLDelight](https://sqldelight.github.io/sqldelight/): you write SQL in `.sq` files and the build generates typed
Kotlin, the same on Android, iOS, desktop and web.

The base **does not depend on this module**: the theme, the language and everything else the person chooses stay in `Settings`.

| Piece | What it is |
| --- | --- |
| `LocalDatabase` | The database, in the graph. It opens the first time someone asks for it and creates or migrates itself |
| `CachedItems` | The example: a saved server list, which the screen observes |
| `src/commonMain/sqldelight/**/*.sq` | The tables and their queries |
| `src/commonMain/sqldelight/**/N.sqm` | The migration from version N to N+1 |
| `src/commonMain/sqldelight/databases/N.db` | The saved schema of each version: with them the build verifies the migrations |

## Using it

`extras=database` in `project.properties` and `implementation(projects.extras.database)` in your module. Nothing else
needs configuring: on Android the module picks up the app context by itself at startup.

The pattern, with the example it ships:

```kotlin
class NewsRepository(private val saved: CachedItems, private val remote: NewsRemote) {
    // The screen draws this: it comes out instantly, with or without a connection.
    val news: Flow<List<CachedItem>> = saved.observe("news")

    // On open: only goes to the server if what is saved is more than 15 minutes old. Offline, what is saved stays.
    suspend fun open() = saved.refreshIfStale("news", 15.minutes) { remote.fetch() }

    // "Pull to refresh": always. The screen finds out by itself because it observes the table.
    suspend fun refresh() = remote.fetch()?.let { saved.replace("news", it) }
}
```

When signing out or deleting the account, call `saved.clear()`: what is saved belongs to the person who left.

## Adding a table

1. Create `MyTable.sq` next to `CachedItem.sq` with its `CREATE TABLE` and its named queries.
2. Write the migration that creates it for whoever already has the app (see below).
3. Use what is generated: `database.get().myTableQueries`. All queries are `suspend`.

## Changing the schema

Whoever already has the app installed has the previous version of the tables. Each change carries three things, in the same
commit:

1. The change in the `.sq` (this is what a fresh install gets).
2. A migration `N.sqm`, where N is today's version, with the SQL that takes N to N+1 (this is what whoever already had it gets).
3. The new schema saved:

   ```bash
   ./gradlew -Pkeel.extras=database :extras:database:generateCommonMainKeelDatabaseSchema
   ```

And check with:

```bash
./gradlew -Pkeel.extras=database -Pkeel.target.desktop=true :extras:database:verifySqlDelightMigration :extras:database:jvmTest
```

`verifySqlDelightMigration` opens each `N.db`, applies the migrations to it and fails if the result is not identical to a
fresh install. It already caught a case while writing this module: a column added with `ALTER TABLE` ends up at the
end, so in the `CREATE TABLE` it also goes at the end. `LocalDatabaseTest` also checks that what is saved
survives the migration and that each version has its file.

A published migration is not changed: you add another one.

## On each platform

| Platform | Where it lives |
| --- | --- |
| Android | The app's databases folder (`keel.db`) |
| iOS | The app's folder (`keel.db`) |
| Desktop | Next to everything else the app stores in the person's folder |
| Web | **In memory**: it is lost when the page is closed or reloaded. It lets the same code run on web, not store between visits |

## What is tested and what is not

Tested: creating, saving, replacing, observing, refreshing only what is old and migrating from version 1 with data (on the JVM, with real
SQLite), and that it compiles on all four platforms.

**Not tested**: opening it on a phone, in the simulator or in a browser (the base does not use it yet, so
no screen opens it). The first time you connect it to a screen, test it on Android and iOS.

## What it does not bring

File encryption, syncing of changes made offline (it only stores what the server sends) or
persistence on web.
