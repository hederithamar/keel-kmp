# Design system (`:foundation:designsystem`)

Tokens, theme and Compose components used by every screen, native or server-built. It doesn't know how to read screen
JSON or decide what an action does: that belongs to `:foundation:sdui` and `:foundation:dashboard`.

## Code map

Base path: `src/commonMain/kotlin/dev/keel/foundation/designsystem/`.

| Package or file | What is in it |
|---|---|
| `token/KeelPalette.kt`, `KeelColors.kt`, `ComponentTokens.kt` | Primitives, roles and per-component colors. Pure Kotlin |
| `token/ColorValue.kt` | Color as data (ARGB) and its `"#RRGGBB"` / `"#AARRGGBB"` serializer |
| `token/GlassTokens.kt` | `GlassStyle` per surface, light and dark |
| `token/KeelThemeSpec.kt` | The whole theme as data (`KeelThemeSpec`, with `ShapeTokens`) and `KeelThemeSpecParser` (tolerant remote theme) |
| `theme/Theme.kt` | `KeelTheme(spec, darkTheme, motion)`, the `KeelTheme.colors` / `typography` / `text` / `motion` accessors, `KeelDarkTheme` and the `ColorValue.color` bridge |
| `theme/Typography.kt`, `Spacing.kt` | Material's scale with Literata and Inter (`KeelType`, `keelType`), `KeelTextStyles` and `Spacing` |
| `theme/AppLook.kt` | `AppLook`: the look a project gives the whole app; `AppBackdrop`, its drawing for sign-in |
| `model/` | The components' models, serializable and without logic: `ComponentModels.kt` (button, bar, chip, hero…), `FeedModels.kt` (home, banners, covers), `CardModels.kt` and `CardArtModel.kt` (cards and their art), `TopicModels.kt` (long reading, accordions, tiles) |
| `component/Keel*.kt` | The components, by family: `KeelFeed`, `KeelEditorial`, `KeelNotices`, `KeelTopics`, `KeelDirectory`, `KeelSheet`, `KeelDialog`, `KeelTextField`, `KeelSkeleton`… |
| `component/Glass.kt` | The only file that imports Haze: `GlassState`, `glassSource`, `KeelGlassSurface`, `progressiveBlur`, `KeelBottomBlur` |
| `component/ColorFamily.kt` | `ColorFamily` and `ColorFamilies`: the tone a section is told apart by (its little cover, its ink, its button), and its art (`KeelFamilyArt`) |
| `component/QuoteArt.kt`, `QuoteDesigns.kt`, `QuoteMotifs.kt` | A phrase as an image to share: the canvas (`QuoteArt`), its designs (`Designs`) and its motifs |
| `component/KeelUnavailable.kt` | The "Unavailable" state: `LocalSectionLocks`, `rememberSectionLock`, `Modifier.lockedBy`, the note and the sheet |
| `component/KeelBrandSheet.kt` | `KeelBrandSheet` and `KeelBackdrop`: the brand frame for sign-in and onboarding |
| `component/KeelMark.kt` | The logo (`KeelMark`, `KeelMarkIcon`; its shapes, generated, in `BrandMarkShapes.kt`), the brand splash (`KeelBrandSplash`) and the `expect` for `LightStatusBarIcons` |
| `component/Icons.kt`, `KeelIcons.kt` | `IconToken` → vector; own line icons by name (`KeelIcons.named`) |
| `component/ErrorMessages.kt` | `AppError.defaultMessage()`: shared error texts |
| `component/TestTags.kt` | `Modifier.testTagsAsIds()`: on Android, `testTag`s are visible as ids in sheets and dialogs |
| `motion/KeelMotion.kt` | How much the app moves: `MotionLevel`, `resolveMotionLevel`, `KeelMotion`, `MotionDurations`, `MotionEasing` |
| `motion/MotionEffects.kt`, `MotionNodes.kt` | The pieces: `appearIn`, `popIn`, `rememberEntrance`, `rememberCountUp`, `rememberFill`, `rememberGlide`, `rememberReveal`, `pressScale`, `bounceOn`, `shakeOn`, `coinFlip`, `shineOnce`, `KeelStepTransition`, `rememberKeelHaptics` |
| `motion/KeelArrival.kt` | A section's staggered arrival (`rememberArrival`, `arrive`) |
| `motion/KeelSharedBounds.kt`, `KeelNavTransitions.kt`, `KeelSheetRise.kt` | What a card opens grows out of it (`KeelSharedTransitions`, `keelSharedBounds`, `KeelSharedDestination`), the navigation transitions and a sheet's rise |
| `layout/KeelAdaptive.kt` | Window width: `ProvideWindowWidth`, `windowSize()` (`KeelWindowSize`, with `twoPane` and `wide`), `contentInset`, `Modifier.contentWidth`, `KeelContentWidth`, `LocalSideNav` |
| `layout/KeelListDetail.kt`, `KeelListSelection.kt`, `BottomSpace.kt` | List and detail side by side on a wide screen, and the space that the floating bars at the bottom need |
| `src/{android,ios,jvm,wasmJs}Main/` | Per platform: what the system says about motion (`rememberSystemMotion`), the status bar icons, the "back" icon and the test ids |
| `src/commonMain/composeResources/font/` | Literata and Inter trimmed to Latin; OFL licenses in `licenses/` |

## How it flows

```mermaid
flowchart LR
  P[KeelPalette] --> C[KeelColors light/dark]
  C --> S[KeelThemeSpec]
  G[GlassTokens] --> S
  S --> T["KeelTheme(spec)"]
  T --> L[CompositionLocals + MaterialTheme]
  L --> K[component/Keel*]
  M[model/*] --> K
```

- `KeelTheme` picks `spec.light` or `spec.dark` according to `darkTheme` (by default, the system's). It publishes
  roles, shapes, glass and text styles with `CompositionLocal`, and builds a Material `ColorScheme` so that `Scaffold`
  or `Snackbar` follow the palette.
- `KeelTheme` receives the animation preference (`motion`) and publishes `KeelTheme.motion` already resolved with what
  the system asks for (animations off, reduce motion, battery saver). The pieces in `motion/` respect it on their own.
- Each component receives a model (data) or parameters, reads `KeelTheme.*` and returns taps through a callback. The
  ones the server draws return the action as an opaque `String`; the design system doesn't interpret it.
- Glass: the screen creates a `GlassState`, marks the background with `Modifier.glassSource` and passes it to the
  component.

## How a project adapts it

- **Brand colors:** `brand.color` and `brand.accent` in `identity.properties`. Startup, sign-in, primary buttons, the
  logo and the icons come from there. `KeelPalette` also ships neutral grays and the state colors; change them there if
  you want others.
- **Logo:** it is drawn in `config/brand.toml` and `python3 -I tools/brand.py` distributes it to the app
  (`BrandMarkShapes`), the Android icons and the desktop one. `KeelMark` isn't touched.
- **Colors by role, shapes, typefaces and sign-in art:** contribute an `AppLook` (`theme/AppLook.kt`,
  [how](../../docs/recipes.md#the-look-of-your-app)). Without one: the brand palette, Inter (Literata only for reading and
  quotes) and a neutral dot grid (`KeelBackdrop`).
- **A theme from the server:** `AppShell` receives `themeSpec: KeelThemeSpec`, which wins over the `AppLook`'s.
- **Color families:** `ColorFamilies` ships some examples (`Slate`, `Teal`, `Amber`, `Green`, `Violet`, `Plum`); define
  yours with the same `ColorFamily` type.
- **Turned-off sections:** the app's frame sets `LocalSectionLocks` (`AppShell` does it with `SectionLocks` from
  `foundation:domain`); a component with `Modifier.lockedBy(action)` is drawn with a lock.
- **Window width:** `AppShell` wraps everything in `ProvideWindowWidth`; your screen asks `windowSize().twoPane` or
  uses `Modifier.contentWidth()`.

## Extension points

- **A new component:** its model in `model/` (if the server draws it), `component/Keel<Name>.kt`,
  `token/ComponentTokens.kt` if it has colored parts and its loading shape in `component/KeelSkeleton.kt`.
- **A new color role:** a field in `KeelColors` with its value in `Light` and in `Dark`, and a case in
  `ThemeTokensTest`.
- **An icon by name:** a `val` in `KeelIcons` and its branch in `KeelIcons.named`.
- **A server section:** also, its class in `foundation:sdui` (see its README).
- Features never use `KeelPalette` or Haze directly: colors by role (`KeelTheme.colors`) and glass through the
  components.

## Dependencies

- `:foundation:common`: `AppError` and `MotionPreference`.
- `:foundation:model`: `ActionUri` (the grammar of actions) and `SectionLock` (which section an action opens).
- `kotlinx-serialization-json` (`api`): the models and tokens are `@Serializable`.
- Haze and Coil 3 (`implementation`): glass and remote images (`AsyncImage`).
- Compose resources: the fonts, in the `dev.keel.foundation.designsystem.resources` package.
- Depended on by: `foundation:sdui` (with `api`, so `foundation:dashboard` receives it), `foundation:auth`, `foundation:onboarding`,
  `foundation:notifications`, `foundation:share`, `foundation:moderation`, `apps/shell` (with `api`), `apps/app-desktop` (the window
  icon) and every `feature/*/impl` (`FeatureImplConventionPlugin` adds it).

## Tests

`./gradlew :foundation:designsystem:jvmTest`

- `src/commonTest`: `ThemeTokensTest` (palette → roles, dark theme, 4.5:1 contrast, `ColorValue.parse`, partial,
  invalid or newer remote theme, `ComponentTokens` and glass), `InitialsTest`, `ReferencesTest`, `CitedTextTest` and
  `MotionLevelTest`.
- `src/jvmTest`: component UI tests (`CardsUiTest`, `UnavailableUiTest`, `SkeletonUiTest`, `KeelTopBarUiTest`…)
  and motion tests (`MotionNodesUiTest`, `SheetsAndBackTest`, `SharedAndArrivalTest`…).

## Known gotchas

- **Partial remote theme in dark:** `KeelColors`' default values are the light ones. A `{"dark": {...}}` that doesn't
  send every role fills in what is missing with light colors. Today no app calls `KeelThemeSpecParser`.
- An invalid color in the remote theme discards the **whole** theme (back to the default), not just that field.
- `imageUrl` in the models of `FeedModels.kt` is reserved: their components don't draw it yet. `KeelMedia` doesn't load
  `media.url` either (it draws the color and the art).
- The splash shares the loading light's position between its two appearances with a global state
  (`sharedLoadingPhase` in `KeelMark.kt`).
- Fonts are bundled inside the module on Android thanks to `androidResources.enable = true` in `build.gradle.kts`;
  without it, Android is left without Literata or Inter.
- For whatever opens another window (sheets, dialogs) `Modifier.testTagsAsIds()` is needed so Android's automated
  tests see the `testTag`s: the app root's doesn't reach there.
