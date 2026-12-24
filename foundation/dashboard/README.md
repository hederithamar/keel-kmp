# Dashboards (`:foundation:dashboard`)

Draws any screen the server builds from a `screenId`: home (the hub), each vertical's home and content screens. This
is where the screen schema (`chrome` + `sections`), loading with a fallback and cache, the ViewModel and action
resolution live. The sections themselves belong to `:foundation:sdui`.

## Code map

Base path: `src/commonMain/kotlin/dev/keel/foundation/dashboard/`.

| File | What is in it |
|---|---|
| `ScreenLayout.kt` | `ScreenLayout` and the frames: the sealed `ScreenChrome`, `SimpleChrome`, `HubChrome`, `HubBottomBar`; `layoutFeatured` |
| `ScreenLayoutParser.kt` | Reads a screen's JSON (`schemaVersion`, `chrome`, `sections`) and returns `ScreenLayoutResult`. First it removes (`prune`) what asks for something the person doesn't have (`"requires": "branch"`) |
| `ScreenReach.kt` | What is hidden (or this app does not open) is removed from the complete screen: frame and sections, piece by piece (`SectionReach.kt` in `:foundation:sdui`); and the destination that takes the place of a hidden one (`whenHidden`) |
| `LayoutVariables.kt` | What a layout can say about the person (`{{user.…}}`) and what they have (`"requires"`), for the screens and the navigation |
| `SectionAvailability.kt` | `SectionAvailabilityInitializer`: reads `config/sections.json` (sections turned off or hidden from the server) and passes it to `SectionLocks` |
| `DashboardDefinition.kt` | What a feature contributes: `DashboardDefinition`, `ScreenVariables`, `ScreenSlot`, `ScreenFeatured`, `Inbox`, `ProfileBadge`; and `DashboardBindings` (`@Multibinds`) |
| `AppActions.kt` | `AppActions`: which actions the running app knows how to open; what it doesn't open isn't drawn |
| `DashboardLayoutSource.kt` | `HostedDashboardLayoutSource` (through `HostedContent`), `MockDashboardLayoutSource` and which one is used |
| `DashboardLayoutCache.kt` | The last good layout per screen, in `Settings` (`dashboard.layout.{id}`), only if this build stored it |
| `DashboardViewModel.kt` | State, loading, variables, slots, installed verticals, featured items, saved items and analytics |
| `DashboardScreen.kt` | `DashboardScreen` (resolves actions), `DashboardContent`, the `simple` frame, the filter, the source note and the error |
| `HubScaffold.kt` | The frame all hubs share: the glass, swiping between segments, the blur below and what floats at the bottom (notice, "Back to top" and the search bar), with `HubBottomSpace` at the end of the list. Used by `HubDashboard` and can be used by a native cover |
| `HubDashboard.kt` | The hub the server builds, inside `HubScaffold`: fixed hero, sheet and, depending on the layout, the row of verticals or (with `nav`) the segments |
| `HeroCarousel.kt`, `HeroCover.kt`, `HubBarMorph.kt` | The hub's cover carousel and how much the sheet covers it (`rememberHeroCover`, `hubBarMorph`) |
| `AppNav.kt`, `HubNavHeader.kt`, `AppSideNav.kt`, `HubSwipe.kt` | `AppNavViewModel`: the app's destinations outside the hub, the same ones home shows; they come from the `nav` of the home layout. `HubNavHeader` is home's bar on a screen of your own; `AppSideNav`, the sidebar; `rememberHubSwipe`, swiping between segments |
| `UsageCounter.kt` | How many times you open each action (on the phone only) and `withUsage`, which fills the `tile_grid`s with `usage` ("What you use most") |
| `VerticalScreen.kt` | `ScreenHost` and `dashboardScreen<T>(screenId, host)` to register a vertical's home |
| `ContentRoute.kt` | `ContentRoute(screenId)` and `contentScreen(...)`: content screens, which can be saved |

## How to use it

A feature that wants its home as a dashboard contributes its id and its bundled layout (the offline fallback), and
registers the route:

```kotlin
@Provides @IntoSet
fun provideOrdersDashboard(): DashboardDefinition =
    DashboardDefinition(screenId = "orders", fallback = OrdersDashboard.LAYOUT)

// In the app's navigation:
dashboardScreen<OrdersRoute>(screenId = "orders", host = screenHost)
```

The server publishes `screens/orders.json` with the same schema:

```json
{ "schemaVersion": 1,
  "chrome": { "type": "simple", "title": "Orders" },
  "sections": [ { "type": "slot", "id": "my-orders", "slot": "orders.mine" } ] }
```

A content screen needs nothing in the app: it is opened from any dashboard with the `screen/{id}` action and
`contentScreen(...)` registers it.

## How it flows

```mermaid
flowchart TD
  S["DashboardScreen(screenId)"] --> L["viewModel.load(screenId)"]
  L --> O["frame and skeletons: cache or bundled"]
  L --> R[refresh]
  R --> F["DashboardLayoutSource.fetch"]
  F --> P["ScreenLayoutParser.parse + variables"]
  P -- good --> C[DashboardLayoutCache.write]
  P -- bad or offline --> B["cache, then DashboardDefinition.fallback"]
  P --> X["AppActions, installed verticals, slots, featured"]
  B --> X
  X --> V["without what is hidden (ScreenReach)"]
  V --> Y["usage, today's featured"]
  Y --> U[DashboardUiState]
  U --> K{chrome}
  K -- simple --> SD[SimpleDashboard]
  K -- hub --> HD[HubDashboard]
```

- `load` is idempotent and is called during composition, so the first frame already has a title and hero.
- The raw text is stored (with its `{{variables}}`), not the resolved one. `shownRaw` allows resolving it again when
  the profile, the branch you are viewing, the turned-off sections, a `ScreenVariables`, a `ScreenSlot` or a
  `ScreenFeatured` change.
- What is hidden is removed last, with the screen complete: what a slot fills in or the app features is filtered too, and what is
  next to it stays. What is chosen (the most used, the three featured) is chosen among what is left.
- Variables this module sets: `user.name`, `user.firstName`, `user.initial`, `user.email`, and with a branch
  `user.branch.name` and `user.branch.organization`. The rest are contributed by the features.
- When `HostedContent.changes` carries `screens/{id}.json`, the screen is requested again. "Pull to refresh" forces
  `content.sync(force = true)` first.
- Sections are drawn with `homeSections` (or `homeSectionsInColumns` in the wide hub) and the skeletons with
  `sectionSkeletons`, from `:foundation:sdui`.
- Every tap goes through `DashboardScreen` in this order: save, a slot's `onAction`, the `onAction` of whoever hosts
  the screen, profile, external link, `screen/{id}`, `vertical/{id}`; what nobody opens says "not in the app yet".
  Each action is recorded with `trackAction` (without the person's ids).

## Extension points

Everything is contributed with `@Provides @IntoSet` from your feature, without touching this module:

- **`DashboardDefinition`**: a screen and its bundled layout.
- **`ScreenVariables`**: texts for the layouts (`{{orders.pending|No orders}}`); they are resolved again when
  `changes` emits.
- **`ScreenSlot`**: fills a place in the layout (`{"type": "slot", "slot": "orders.mine"}`) with sections built in the
  app, and can handle its own actions (`onAction`).
- **`ScreenFeatured`**: covers for a hub's carousel, after those from `chrome.featured`; at most 3 at a time, without
  repeating what opens the same thing.
- **`Inbox`**: an inbox (e.g. notices); the hub shows a bell with a dot while there are unread items.
- **`ProfileBadge`**: a dot on your avatar while there is something new.
- **`HubNavHeader`**: home's bar (title, segments, bell and avatar) on a screen the server does not build, when it is one of the
  navigation's destinations (`rememberHubDestination(action)` says which, or null). On a search cover, `KeelSearchScaffold(bar = …)`.
- **`AppActions`** (`@Provides`, one per app): which actions this app opens. Without it, it opens everything.
- **`ScreenHost`**: each app builds one (where "back", profile or another screen leads) and passes it to its
  verticals.
- **A new chrome**: a class with `@SerialName` in `ScreenLayout.kt`, a branch in `DashboardChrome`
  (`DashboardScreen.kt`) and in `withInstalledVerticals` (`DashboardViewModel.kt`), and a case in
  `ScreenLayoutParserTest`.

From the server, without releasing a version:

- **Turning a section off or hiding it:** `config/sections.json`, with the action as the key. Without `hidden` it
  shows with a lock and its message; with `"hidden": true` everything that opens it disappears.
  In `nav`, `"whenHidden": { … }` on a destination says which other one takes its place, and `hintOpens` in the search what each
  hint suggests, so a hint about something hidden is not shown.

  ```json
  { "schemaVersion": 1, "sections": {
    "screen/catalog": { "title": "The catalog", "message": "We'll be back on Monday with what's new." } } }
  ```

- **The same, without publishing a file, and who it is for:** a document in Firestore, `sections/{key with ~}` (`key`, `title`,
  `message`, `hidden`; `until` to end on its own). With `openTo`, the people on those lists do see it and everyone else
  sees it as `hidden` says ([Only for some people](../../docs/recipes.md#only-for-some-people)). The file and Firestore are
  merged: if either hides it, it is hidden.
- **An app that is all about one section** says so at startup (`graph.sectionLocks.home = "shop"`): hidden, it stays in view
  with its lock instead of leaving home blank.
- **Showing something only to whoever has a branch:** `"requires": "branch"` on any section, tile or row.

## Dependencies

- `:foundation:sdui` (`api`): `ScreenLayout` and `ScreenSlot` expose `HomeSection`; it brings `:foundation:designsystem` with it.
- `:foundation:content` (`HostedContent`), `:foundation:common` (`AppConfig.layoutsBaseUrl` decides server or mock),
  `:foundation:startup` (`Initializer`), `:foundation:navigation` (`FeatureEntry`) and `:foundation:domain` (session, profile,
  `MyBranchRepository`, `SectionLocks`, saved items and analytics).
- `:foundation:model` is only declared in tests; in `main` it arrives through `:foundation:domain`.
- Depended on by: `apps/app-shared` and the `impl`s of `home`, `profile` and `access`.

## Tests

`./gradlew :foundation:dashboard:jvmTest`

- `DashboardViewModelTest`: server wins, bundled frame before the response, fallback, error and retry, idempotent
  `load`, crossed verticals, skeletons, cache only of good layouts and profile variables.
- `ScreenLayoutParserTest`: `simple`, no chrome, unknown chrome, new schema, invalid JSON and `hub`.
- `ScreenReachTest`: what is hidden, on home and in the navigation outside it; `HubNavHeaderUiTest`: where each tap of the bar leads.
- `ScreenSlotsTest`, `AppActionsTest`, `HeroCarouselTest`, `HeroCoverTest`, `HubSwipeTest`, `SectionsConfigTest`,
  `UsageTest`, `DashboardLayoutCacheTest` and `HostedDashboardLayoutSourceTest` (the `screens/{id}.json` path).

No test: the UI (`HubDashboard`, `SimpleDashboard`), the order of actions, saved items and "pull to refresh".

## Known gotchas

- A server layout that is read but omits sections does get cached (it's only discarded if `layout` is null).
- `"requires"` is resolved when reading the layout: an app version that doesn't know the field ignores it and shows
  the item.
- The cache from an earlier build doesn't count: the new build's bundled one is more recent.
- The section with id `fuente` (an `info_row`; the id is a literal in `DashboardScreen.kt`) isn't drawn in place:
  `SimpleDashboard` removes it from the list and its action becomes the note at the end. Without it there is no note.
- A server vertical that the app doesn't have comes out disabled, unless its action is `screen/…`.
- `toggleSaved` does nothing if the chrome isn't `simple` or its title is empty.
- Without `layoutsBaseUrl`, `MockDashboardLayoutSource` is used: it returns the bundled one after 700 ms so the
  skeletons can be seen.
- In the hub, the position of the verticals row is read from the list on every frame (`RowGeometry`); keeping that
  value in a derived state left it frozen when returning to the hub.
- "Back to top" appears with `!canScrollForward`, not with "the space below is visible": in a tall window that space is
  visible from the start.
- `DashboardViewModel` has non-nullable dependencies with a default value on purpose: a `Type?` would be another key
  for Metro and would always stay at its default.
- Only the first contributed `Inbox` and `ProfileBadge` is taken: one inbox and one dot per app.
