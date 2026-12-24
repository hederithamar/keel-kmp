# SDUI (`:foundation:sdui`)

The sections the server sends: their typed schema, how they are read tolerantly and how they are drawn with the design
system's components. It knows nothing about screens, chrome, network or cache: that belongs to `:foundation:dashboard`.

## Code map

Base path: `src/commonMain/kotlin/dev/keel/foundation/sdui/`.

| File | What is in it |
|---|---|
| `home/Sections.kt` | `HomeSection`, `BaseSection` (the base's types, sealed) and a `data class` per type, with its `@SerialName`; `TabsSection` and `SectionTab` |
| `home/SectionKind.kt` | `SectionKind` (a section type of the project's own: how it is read and drawn) and `SectionKinds` (the ones installed; `foundation:dashboard` fills it when the app opens) |
| `home/SectionReach.kt` | `HomeSection.without(hidden)`: a section without what opens something hidden, piece by piece; null if nothing is left |
| `home/SduiParsing.kt` | The shared `Json`, `resolveVariables` (`{{key|text}}`) and `parseSections` (one section at a time) |
| `render/HomeSectionRenderer.kt` | `LazyListScope.homeSections` (each section is an item), `homeSectionsInColumns` (two columns on a wide screen), `HomeSectionView` (a single section) and the tab row |
| `render/SectionSkeletons.kt` | `LazyListScope.sectionSkeletons` and `SectionSkeleton`: each type's loading shape |

## Section types

The JSON's `type` is the class's `@SerialName`:

`chip_row`, `info_row`, `store_carousel`, `banner_carousel`, `campaign_banner`, `stream_list`, `live_card`,
`article_carousel`, `search_prompt`, `notice_strip`, `notice_list`, `slot`, `rich_text`, `topic_card`,
`numbered_list`, `accordion`, `chip_group`, `highlight`, `next_link`, `people_list`, `contact_card`, `resource_list`,
`tile_grid`, `shortcut_cards`, `option_group`, `card_list` and `tabs`.

Each carries an `id` that is unique on the screen and, as fields, the models of `:foundation:designsystem`. `slot` draws
nothing here: `:foundation:dashboard` replaces it with the sections a feature builds.

## How it flows

```mermaid
flowchart LR
  R[JSON text] --> V[SduiParsing.resolveVariables]
  V --> J[JsonElement per section]
  J --> P[SduiParsing.parseSections]
  P --> H[List of HomeSection]
  H --> L[homeSections in a LazyColumn]
  L --> D[the design system's Keel* components]
  D -- String action --> A[the caller's onAction]
```

- The caller (today only `ScreenLayoutParser` in `:foundation:dashboard`) resolves the variables over the raw text and
  passes the list of elements of `sections`.
- `parseSections` decodes each element separately. What fails (a broken section, an unknown type) is noted in
  `skipped` and omitted; the rest goes on. It carries a `seenIds` to skip repeated ids.
- `tabs` isn't decoded directly: it is read as `RawTabs` and each tab goes through `parseSections` again, with the same
  `seenIds`. Without tabs, the section is omitted.
- `homeSections` adds one item per section with key `sdui:{id}` and its `contentType`. `rich_text` adds one item per
  block (`sdui:{id}:{n}`). In `tabs` the chip row is one item and the active tab's sections are added as their own
  items (recursively).
- `sectionSkeletons` does the same with skeletons (key `skeleton:{id}`). Without sections, it draws a generic shape.
- Each tap's action comes out as an opaque `String` through `onAction`: this module doesn't interpret it.

## Extension points

- **A new base section type**, in this order: the model and the component in `:foundation:designsystem`; the class with
  `@SerialName` in `home/Sections.kt`; its branch in `HomeSectionView` and in `contentType`
  (`render/HomeSectionRenderer.kt`); what it opens in `withoutHidden` (`home/SectionReach.kt`); its branch in `SectionSkeleton` (`render/SectionSkeletons.kt`); and a case in
  `SectionsParsingTest`. The `when`s over `BaseSection` are exhaustive: without the branch it doesn't compile.
- **A section type of the project's own**: a class `: HomeSection` and its `SectionKind` in a project module,
  contributed with `@IntoSet` ([recipe](../../docs/recipes.md)). The base doesn't change.
- **Content the app builds** (each person's own): don't add a type; use `slot` and a `ScreenSlot` from
  `:foundation:dashboard`.
- An app that doesn't know a new type omits it and goes on: it can be published before everyone updates.

## Dependencies

- `:foundation:designsystem` (`api`): the sections expose design system models as fields, so whoever uses `:foundation:sdui` needs
  to see them.
- `:foundation:common` (`attempt`) and `kotlinx-serialization-json`.
- Depended on by: `:foundation:dashboard` (with `api`) and `feature/profile/impl` (builds sections in the app).

## Tests

`src/commonTest/.../SectionsParsingTest.kt` (`./gradlew :foundation:sdui:jvmTest`):

- A broken section, an unknown type and a repeated id are omitted and the rest goes on.
- Default values of the editorial sections, `live_card`, `stream_list`, `shortcut_cards` and `option_group`.
- Escaped variables (quotes), a default value with `|` and an empty variable.
- `card_list` with actions; tabs with the same tolerance and empty tabs.

`SectionReachTest.kt`: a title only loses its link, a card keeps its other rows and a section goes away only when nothing is left.

No test: the renderer and the skeletons, and most types one by one (the layout tests of `:foundation:dashboard` and of each
feature cover them).

## Known gotchas

- A new enum in a model needs a default value. The `Json` uses `coerceInputValues`, which only falls back to the
  default if one exists; without it, an unknown value breaks the whole section.
- `resolveVariables` escapes `"`, `\` and line breaks, but not `\r`, `\t` or other control characters. A profile value
  with one of them leaves the JSON invalid and the whole layout is lost. The default text (`|text`) isn't escaped and
  can't contain `}`.
- Variables are replaced throughout the text, in ids and actions too.
- Ids are the `LazyColumn`'s key and are shared between the top level and the tabs: an id repeated in another tab is
  omitted too.
- `homeSections` doesn't apply `itemModifier` to `rich_text` blocks. In the hub that modifier gives the opaque
  background and the side margin, so a `rich_text` there would be left without background or margin.
- Inside `homeSections`, the active tab is kept by the screen (`selectedTabs`); in `HomeSectionView`, by a local
  `rememberSaveable`. They are two different states.
