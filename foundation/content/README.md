# Published content (`:foundation:content`)

The only path to read the files your project publishes on its Hosting: it stores them on the phone and only downloads
them again when the manifest says they changed. It doesn't know what is inside each file (screens, branch directory,
configuration): whoever asks for it interprets it. This is also where the "this version of the app no longer works"
rule lives (`config/app.json`).

## Code map

Package `dev.keel.foundation.content`, in `src/commonMain`.

| File | What is in it |
|---|---|
| `HostedContent.kt` | The `HostedContent` interface, its `ManifestHostedContent` implementation, `ContentLanguages` (where a file is in each language), the `Manifest` model (`internal`), `ContentInitializer` and `syncOnSignals` |
| `Granted.kt` | What the content gate hands to this account, as saved on the phone |
| `ClosedContent.kt` | `GatedSection`: a section that hides on its own when the gate does not hand its content to this person |
| `AppUpdates.kt` | `AppUpdates`, `AppUpdateState` and `HostedAppUpdates`: reads `config/app.json` and says whether this version must update now (`minSupported`), before a date (`upcoming`) or whether there is a new one (`latest`, `latestBy`). Also `contentPlatform` (`"android"`, `"ios"` or `"desktop"`) |
| `ContentFiles.kt` and `ContentFiles.<platform>.kt` | Where each file's text is stored: `FileContentFiles` (a folder per platform) or `SettingsContentFiles` as a fallback |

## How to use it

Inject `HostedContent` and ask for your path. There is no need to register it in the app:

```kotlin
class CatalogSource(private val content: HostedContent) {
    val catalog: Flow<String?> = content.observe("data/catalog.json")
}
```

- `observe(path)`: for what is shown while the app is open. It emits what is stored right away, then what is current,
  and again every time a deployment changes it.
- `get(path)`: what is current, once. `cached(path)`: what is stored, without network, to draw the first frame.
- `bytes(path)`: a file that isn't text (a PDF), downloaded on the spot and not stored.
- `source(path)`: the address of a file and the session it needs, for a player that downloads on its own.
- `pieces(folder, whole)` and `cachedPieces`: a list published in pieces, only the ones this person may see; with no pieces,
  the whole list.
- `granted`: the contents the gate hands to this person; null if there is no gate or it has not answered. `gated()`: all of
  them and their default, for the screen where whoever operates the app manages them.
- `sync(force = true)`: check the manifest now ("pull to refresh").
- `release`: the number of the release that the latest manifest carries.

## What the server must publish

- The base path comes from `AppConfig.layoutsBaseUrl` (`local.properties`). Each file is requested as `{base}/{path}`.
- `manifest.json` at the root, regenerated on every deployment:

  ```json
  { "schemaVersion": 1, "release": "2026.11.26.1",
    "files": { "screens/home.json": "<hash>", "data/catalog.json": "<hash>" },
    "minApp": { "screens/home.json": "1.1.0" } }
  ```

  `files` carries a hash per file (any text that changes when the file changes); `minApp`, the minimum app version
  that each file declaring it requires. Keel doesn't ship the tool that generates it: it is part of your project's
  backend.

- **Files that only some people get** don't go on Hosting. If the manifest carries `"gate": "https://…"`, what is not in
  `files` is asked to the [content gate](../../backend/cloudflare/README.md) with the session, under the same path: whoever
  asks doesn't notice. What a person stops getting (or their session, on signing out) takes its copy off the phone; if the
  gate doesn't answer, it stays.

- **A file in several languages** is published once per language, under its code: `en/screens/home.json` and
  `es/screens/home.json`. Whoever asks names it without the language (`get("screens/home.json")`) and gets the person's;
  if that one isn't published (or asks for a newer app), the fallback's (the first in `Texts.languages`); if it has no
  languages, the file at its own path. `language(path)` says which one it came in, so the screen can say it isn't
  translated yet. A file never mixes languages. When the person changes the language, `changes` announces those files.

## How it flows

- Each file's text is stored as a file (`ContentFiles`): on Android `files/content/`, on desktop `content/` inside the
  app's folder (`DesktopData.dirName`), on iOS `Caches/content/`; the `/` in the path becomes `_`. If the folder can't
  be used, it falls back to `Settings` (`content.body.<path>`).
- `Settings` holds the small stuff: `content.manifest`, its `ETag`, and per file `content.hash.<path>` (the hash it
  was downloaded with), `content.time.<path>` (when) and `content.build.<path>` (with which build).
- `sync(force)` requests `manifest.json` "only if it changed" (it sends the previous `ETag`; with a 304 nothing is
  downloaded), stores it and reports through `changes` which stored paths have another hash. Without `force`, it does
  nothing if it already checked less than `MANIFEST_TTL` (10 min) ago in this run.
- `get(path)` doesn't wait for the network for what it already has: if it's time to check the manifest and what is
  stored matches the latest one known, it returns it right away and checks in the background; what changed is
  announced in `changes` and the next `get` downloads it. If the path isn't in the manifest, it uses `UNLISTED_TTL`
  (30 min). If the network fails, it returns the last copy, even if it's old.
- **Minimum version:** if the manifest says a file requires a newer version (`minApp`), `get` doesn't download it nor
  does `sync` announce it. The stored copy stays only if this same build downloaded it; if it's from an earlier build,
  `get` returns `null` and whoever asked uses its bundled fallback. That way what is new doesn't reach someone who
  doesn't know how to show it.
- `ContentInitializer` checks the manifest at startup (`force = true`), when returning to the app (`AppVisibility`)
  and on each `ContentSignals.stale()` (at most once every 30 s, `syncOnSignals`). Then it records `content_release`
  in analytics and in the crash report, and refreshes `AppUpdates`.
- One `Mutex` per path prevents two downloads of the same file at once; another protects the manifest.

```mermaid
flowchart LR
    Init[ContentInitializer<br/>AppLaunch] -->|sync force| HC[ManifestHostedContent]
    Pull[Pull to refresh / Refresh on desktop] -->|sync force| HC
    Readers[Screen sources, directory, configuration…] -->|get / cached / observe| HC
    HC -->|manifest.json and files| Hosting[(Hosting)]
    HC <-->|hash, time, build| Settings[(Settings)]
    HC <-->|body| Files[(ContentFiles)]
    HC -->|changes| Dash[DashboardViewModel]
```

## Updating the app (`config/app.json`)

```json
{ "schemaVersion": 1, "minSupported": "1.0.0", "latest": "1.1.0", "latestBy": { "android": "1.2.0" },
  "upcoming": { "minSupported": "1.1.0", "from": "2026-12-15", "message": "Optional text" },
  "stores": { "android": "https://play.google.com/…", "ios": "https://apps.apple.com/…" } }
```

- Older than `minSupported`: `AppUpdateState.Required`, the app asks to update and doesn't let you continue.
- Older than `upcoming.minSupported`: `Upcoming` until the `from` date (it can be postponed, once a day) and `Required`
  from that day on, without publishing again. The date counts at midnight in the app's time zone (`AppTime`).
- Older than `latest` (or than its platform in `latestBy`): `Available`, a notice that is dismissed once per version.
- A badly written version doesn't count: it never blocks because of a typo.

## Who uses it

- `foundation/dashboard`: `HostedDashboardLayoutSource` (`screens/{id}.json`), `DashboardViewModel` (listens to `changes` and
  calls `sync(force = true)` on pull to refresh) and `SectionAvailabilityInitializer` (`config/sections.json`).
- `foundation/auth`: `AuthAppearanceRepository` (`config/auth.json`).
- `foundation/onboarding`: `HostedTips` (`config/whats-new.json` and `config/new-content.json`).
- `feature/profile/impl`: the profile's what's-new item and the release number.
- `apps/shell`: `ShellGraph.hostedContent`, which `refreshContent()` in `apps/app-shared` uses.

## To the graph

- `ManifestHostedContent` with `@ContributesBinding` as `HostedContent` (`@SingleIn(AppScope::class)`).
- `ContentInitializer` with `@ContributesIntoSet` as `Initializer`: phase `AppLaunch`, 3 seconds.
- `ContentFilesBindings` provides `ContentFiles` according to the platform.

## Extension points

- **Reading a new file:** inject `HostedContent` and ask for your path. It is enough for your deployment to put it in
  the manifest.
- **Making the screen update by itself after a deployment:** use `observe(path)`. If you keep an in-memory copy (a
  `@SingleIn` repository), it is mandatory: either `observe`, or listen to `changes` and ask for your path again. An
  in-memory copy that doesn't find out is the hardest mistake to see.
- **Something chosen by date:** listen to `AppDay.day` (`foundation:domain`), which fires at midnight and when returning to
  the app.
- **An urgent fix:** call `ContentSignals.stale()` (`foundation/notifications` does it when receiving a `type: content` data
  push) and phones check the manifest without waiting.
- **Changing the validity periods:** `MANIFEST_TTL` and `UNLISTED_TTL` in `ManifestHostedContent`'s `companion object`.

## Dependencies

- `:foundation:common` (`AppConfig`, `AppVersion`, `AppTime`), `:foundation:domain` (`ContentSignals`, `AppVisibility`, analytics
  and optional crash reporting) and `:foundation:startup` (`Initializer`).
- Ktor client core, kotlinx-serialization-json and multiplatform-settings.
- The `HttpClient` doesn't come from this module: the graph provides it (`foundation/network`) and it is requested as
  `Provider<HttpClient>`. That client has `expectSuccess = true`, so a 404 counts as an error and isn't stored.
- Depended on by: `foundation/auth`, `foundation/dashboard`, `foundation/onboarding`, `feature/profile/impl` and `apps/shell` (as
  `api`).

## Tests

`./gradlew :foundation:content:jvmTest`:

- `HostedContentTest` (fake server with Ktor `MockEngine` and `MapSettings`): an unchanged file isn't requested again;
  a new deployment downloads only what changed and announces it; offline, the last copy; on the next launch what is
  stored is delivered right away and the check runs in the background; an unchanged manifest isn't downloaded again;
  `observe`; the validity of what is outside the manifest; `minApp`; the copy from an earlier build; `bytes` and
  `release`; a file in several languages, its fallback, changing the language and a translation published later.
- `AppUpdatesTest`: required, available, up to date, per platform, deadline, "later" and badly written versions.
- `ContentSignalsTest`: a notice checks the manifest with force; two in a row, only once; after 30 s, another.

## Known gotchas

- **Without `layoutsBaseUrl`, `get` returns `null` even if there is a stored copy** (it exits before reading it).
  `cached` does return it. Without `local.properties` the app runs this way, with its bundled fallbacks.
- **If the manifest fails, it isn't marked as checked.** Offline, each `get` of something stored and up to date returns
  it right away and retries in the background (one check at a time); only what isn't stored or is already known to be
  old waits.
- **When the app opens, what is stored is delivered before knowing whether it changed.** If it changed, it arrives
  through `changes` (and `observe`) a few moments later; whoever only does `get` sees it on their next use.
- **`changes` only announces paths that were already stored** and doesn't repeat the last notice: whoever subscribes
  late doesn't see it.
- **The manifest's `schemaVersion` isn't checked.** Keys it doesn't know are ignored.
- **A file that isn't in the manifest** always uses the 30-minute validity.
- **The `ETag` is only sent if there is a stored manifest.**
