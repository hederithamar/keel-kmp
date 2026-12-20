# Keel: instructions for AI assistants

A multiplatform base (Kotlin Multiplatform + Compose Multiplatform: Android, iOS, desktop) that other projects start
from. Read the [README](README.md): it says what is there and what is missing.

## Language

- The project is written in English: code, comments, KDoc, documentation and commit messages. Talk with the person in
  the language they write in. The app's
  texts come from `config/texts`, in English and Spanish. Code names, commands and paths stay as they are.

## Build and test

- Gradle needs JDK 21.
- App graph (Metro validates the bindings at compile time): `./gradlew :apps:app-shared:compileKotlinJvm`.
- **Before every commit: `tools/verify.sh`** (roles and rules up to date, server tests, detekt, all tests and the three platforms).
- A new or changed component gets its sample in `KeelCatalog` (`foundation/designsystem/.../catalog`) and its snapshot:
  `KEEL_SNAPSHOTS_RECORD=1 ./gradlew :foundation:designsystem:jvmTest --tests "*CatalogSnapshotTest*"`; review the images
  before the commit. Whatever doesn't match ends up in `foundation/designsystem/build/snapshot-diffs/`.
- Something you want to be able to turn off is a `FeatureFlag` (`foundation/domain`) contributed with `@Provides @IntoSet`: it
  shows up on its own in Profile › Debug (test builds). It is read with `FeatureFlags.isOn(flag)`.
- Before solving something in a new way, look at [docs/recipes.md](docs/recipes.md) and the pattern table in
  [docs/testing.md](docs/testing.md); that is also where it says when something counts as done and what only a
  person can do.
- detekt ships Keel rules (`tools/detekt-rules`, configured in `config/detekt/detekt.yml` › `keel`): Material that the
  design system already wraps is used through its `Keel…` version, and a provider's SDK is only imported in its module.
  An exception carries `@Suppress` with its reason. After changing a rule, run `./gradlew --stop` before running
  detekt again.
- What detekt does not see (plumbing repeated by hand, layers backwards, a state with functions) is checked by
  `python3 -I tools/architecture.py`. A mistake found by reading becomes a rule or a test in the same commit that fixes it
  ([how](docs/testing.md#every-finding-becomes-a-rule)).
- Server ([backend/firebase](backend/firebase/README.md)): rules are written in `backend/firebase/rules/*.rules` and assembled with
  `python3 -I tools/rules.py` (don't edit `firestore.rules` by hand). Its tests: `backend/firebase/tests/run.sh`.
  A new rule comes with its test of what is allowed and what is forbidden.
- Tests: `./gradlew jvmTest`; for one module: `./gradlew :<module>:jvmTest`.
- Desktop: `./gradlew -Pkeel.target.desktop=true :apps:app-desktop:run`. Android:
  `./gradlew :apps:app-android:assembleDebug`. iOS: `tools/ios.sh run` (builds the Xcode project with XcodeGen, compiles and installs on the running simulator).

- A derived project is created with `python3 -I tools/new_project.py` and pulls in what's new with `tools/update_base.sh`.
  `python3 -I tools/test_setup.py` really tests both in temporary folders (`verify.sh` runs it): if you touch those
  tools or `tools/migrations.py`, add their check.
- A new feature is created with `python3 -I tools/new_feature.py <name> --title …` (not by hand): that way it is born
  with its route, its texts and its test. `tools/doctor.sh` says whether the environment is missing anything. The
  `.github/workflows/verify.yml` workflow runs `tools/verify.sh`: whatever gets added to the verification goes in that
  script, not in the workflow. What takes too long for every commit has its own workflow (`docs/testing.md`):
  end-to-end flows (`.maestro/`, `tools/e2e.sh`) and the weekly iOS tests. Third-party actions are pinned by commit.
  That is why the base carries nothing from a project and its tests don't depend on the app's name or id (use
  `AppIdentity`).

- What the app writes to Firestore is tested twice: its shape with `FakeFirestore` and, if the rules validate it,
  against the emulator (like `RoleGrantsEmulatorTest`, which runs `backend/firebase/tests/run.sh`).

## Three files that rule

- `identity.properties`: the app's name, id, version (`app.version`), brand colors, site, contact and time zone. In code,
  `AppIdentity`; no text carries the app's name written by hand.
- `config/brand.toml`: the logo. After editing it (or changing the colors), `python3 -I tools/brand.py`; don't edit
  `BrandMarkShapes.kt` or the icons in `apps/app-android/src/main/res` by hand. The base is neutral: don't put a
  project's design in it.
- `config/texts/*.toml`: the app's texts, in English (fallback) and Spanish. After editing them, `python3 -I tools/texts.py`
  (don't edit `Texts.kt` by hand). **No text for the user is written in code**: `Texts.Section.key`. Reuse
  `common.toml`; keys named for what they mean; one sentence with placeholders, never glued pieces; anything with a
  number uses `one`/`other`. The language must be read at the moment of use: no `const val` or top-level `val` holding a
  text. What is for whoever programs (errors, logs) stays as it is; if the search flags it, `// fixed-text: why`. In
  tests, compare against the key, not a literal. Server notices go in `config/texts/push.toml`
  (which produces `functions/texts.json`); a new language puts its name in `common.languageName`. KDoc and commits are in English.
- Navigation (Navigation 3): routes implement `NavKey`; screens are registered with `NavScreens.screen<Route>`
  (there is no other list of routes to maintain) and everything opens with `Navigator.go`, which respects turned-off
  sections and doesn't stack on a double tap. The `Navigator` lives in the app (`apps/*`): a feature only receives
  callbacks. Transitions between screens are decided in one place (`NavMotion`, in `AppShell.kt`).
- `config/roles.toml`: roles and permissions. After editing it, `python3 -I tools/roles.py` and `python3 -I tools/rules.py`
  (don't edit `Permissions.kt`, `RoleCatalog.kt`, `31-catalog.rules` or `catalog.json` by hand). Code asks about the
  permission (`roles.can(...)`) and so do the rules (`can('permission', place)`), never about the role.

## Rules

- `feature:*:impl` depends on `foundation:*` and on `api`, **never on another `impl`**.
- `config/plans.toml`: what the app sells. After editing it, `python3 -I tools/plans.py`. Payments: [extras/purchases](extras/purchases/README.md).
- `extras/` are optional modules ([extras/README.md](extras/README.md)): they don't enter the build unless named (`extras=` in `project.properties`; `-Pkeel.extras=` to try them). The sets that are tested: `config/combinations.toml`. `foundation/`,
  `apps/shell` and the base's features depend on none of them. Anything general that the shell doesn't need goes there, not in `foundation/`.
- The model is organization → branch → group. **Keel knows nothing about any line of business.** Nothing about a specific product goes into `foundation/`, `apps/shell` or the base's
  features. If something only serves one project, it lives in that project.
- **Public names are not renamed** (modules, packages, routes, extension points): projects that start from Keel pull
  its changes with a merge, and a rename breaks everything for them. If one has to change, it goes **in the same
  commit** with its migration in `config/migrations.toml` (only append to the end; a published one is not touched) and
  its line in `CHANGELOG.md`, which says what each version brings and what it asks of a project.
- **Nothing a project edits lives in a file the base also edits often.** Project code goes in files the base doesn't
  ship or doesn't touch again: `project.properties` (optional modules and the app's modules), `ProjectScreens.kt`
  (its screens), `gradle/project.versions.toml` (its libraries). The full table: [Who owns each file](docs/ownership.md).
  Before putting in a new value that the project will change, think about which file conflicts least.
- **An external provider goes into a single module**, behind its own interface and with a version that does nothing
  when its credential is missing ([decision 008](docs/decisions/008-one-module-per-provider.md)); it is noted in
  `ProviderSdkOutsideItsModule` (`config/detekt/detekt.yml`).
- **Every feature comes with one test per flow** ([Testing](docs/testing.md)); the shared doubles are in `foundation/testing`.
- If you change the shape of something stored on the phone, it comes with its `StoreMigration` (turns 1 to 999 for the base) and its
  test; a published one is not changed.
- What a project needs to change is opened up as an extension point (`@IntoSet`, an `AppShell` parameter, a
  `CompositionLocal`), not as an edit to the base.
- A `@Provides @IntoSet` that starts work when created carries `@SingleIn(AppScope::class)`.
- Never push or publish unless the user asks.
