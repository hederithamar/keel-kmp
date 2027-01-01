# Optional modules

Ready-made, tested pieces that not every app needs. They live in the repo so that whoever wants them can turn them on
with one line, but they **do not enter the build** (or the app) if nobody asks for them.

| Module | What it brings |
| --- | --- |
| [`branches`](branches/README.md) | The person picks their branch: the directory read from Firestore, the onboarding step and its row in Profile |
| [`database`](database/README.md) | Local database (SQLDelight) on Android, iOS, desktop and web, with migrations the build verifies and a saved-list example |
| [`drawing`](drawing/README.md) | The drawing engine: canvas with zoom, tools, colors, paint bucket and the drawing saved as strokes |
| [`purchases`](purchases/README.md) | Payments and subscriptions: plans (`config/plans.toml`), statuses, "does it have access?", real purchases against the server and a fake version. The provider plugs in |
| [`revenuecat`](revenuecat/README.md) | The payment provider for the App Store and Google Play (RevenueCat). Needs `purchases` |

## Using one

1. In `project.properties` (your project's file; the base does not ship it), name it. Several are separated by commas:

   ```properties
   extras=drawing
   ```

   Project setup does this for you: `tools/new_project.py … --extras drawing`.

2. In the feature that uses it:

   ```kotlin
   implementation(projects.extras.drawing)
   ```

   If it contributes something to the app graph (like `branches` or `revenuecat`), it also goes in `app.modules` of the same file:
   `app.modules=:extras:purchases, :extras:revenuecat`.

3. Check that your set works together: `python3 -I tools/combinations.py --check`.

With that it enters your app and your tests. If you name one that does not exist, the build says so when configuring. To
try one without touching files: `./gradlew -Pkeel.extras=drawing :extras:drawing:jvmTest`.

## Which ones go together

[`config/combinations.toml`](../config/combinations.toml) says what each optional module needs (`revenuecat` needs
`purchases`), which ones cannot be in the same project and **which sets are tested**. `tools/verify.sh` configures
each set and, for those marked `thorough`, connects them to the app, compiles the graph and runs their tests. A set that
is not there is not tested together: if your project uses another, add it.

## Rules

- `foundation/`, `apps/shell` and the base's features **do not depend on an optional module**: the base compiles with none (the
  build rejects `:foundation:* → :extras:*`).
- An optional module depends only on `foundation/` and other optional modules, never on a feature or an app.
- Each one brings its own `README.md` and tests. The base's verification (`tools/verify.sh`) compiles and tests
  all of them (`-Pkeel.extras=all`), used or not, so they do not fall behind when `foundation/` changes.

## Adding one

A folder `extras/<name>/` with its `build.gradle.kts` (plugin `keel.kmp.library` or `keel.kmp.compose`), package
`dev.keel.extras.<name>`, nothing specific to a particular line of business, a row in the table above and its `[optional.<name>]` in
`config/combinations.toml` (with at least one set that tests it). It goes here, and not in `foundation/`,
if it is general but the shell does not need it (login, profile, home, roles).
