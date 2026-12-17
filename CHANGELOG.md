# What each version of the base brings

For whoever has a project born from Keel: what changes when you move to each version and what you have to do. What is
moved or renamed is also in [`config/migrations.toml`](config/migrations.toml), and `tools/update_base.sh` applies it
or tells you about it when you update. This file belongs to the base: your project keeps its own separately if it
needs one.

Each version says three things: **what's new**, **what changes in your project** (even if you do nothing) and **what
you have to do** (if anything). A version that asks for nothing says so.

## Unreleased

No version has been tagged yet: this is what the first one will bring.

**What's new**

- **More in GitHub Actions**: a change that only touches documentation skips the heavy job, and `merge-gate` is the
  one check to mark as required; the shared tests on iOS and the app built by Xcode, weekly or with the `ios` label
  (`weekly.yml`); end-to-end flows on an emulator with the `e2e` label (`e2e.yml`); weekly dependency updates and a
  vulnerability check (`dependabot.yml`, `audit.yml`); and a version chain: Actions › New version writes the
  version, tags and makes the GitHub release with the test build attached (`new-version.yml`, `release.yml`).
- **End-to-end flows**: `.maestro/` with `tools/e2e.sh`, on Android.
- **Changing someone's role**, without revoking and granting again: in "My roles", whoever can grant the new one and
  revoke the old one changes it right there (with the starter catalog, the owner makes a customer an owner). The
  rules in `30-roles.rules` change: they have to be published.
- **Feature flags from the server**: the `config/flags` Firestore document turns a part of the app on or off for
  everyone without releasing a version (`RemoteFlags`, new rules in `50-settings.rules`).
- **Another destination for errors**: a `CrashReporter` contributed with `@IntoSet` receives the same thing as
  Crashlytics. The base ships no other provider.
- **Demo backend in test builds**: Profile › Debug turns it on even if the build ships with keys.
- The base's license (Apache-2.0) stays in `LICENSE-BASE` when a project is created, with its `NOTICE`; the project
  sets its own.
- **Project code, in its own files**: `project.properties` (its optional modules and the modules that go into the
  app), `ProjectScreens.kt` (its screens) and `gradle/project.versions.toml` (its libraries). The base doesn't touch
  them: updating doesn't conflict there. The full table is in `docs/ownership.md`.
- Project setup accepts `--extras` and what it does is in `config/setup.toml`, not hard-coded in the script.
- `config/combinations.toml`: what each optional module needs and which sets are tested together
  (`tools/combinations.py`).
- `config/licenses.toml`: the licenses a dependency may carry; `tools/licenses.py --check` fails if another one comes
  in.
- The loading indicator (`KeelSpinner`) completes its turn when it finishes instead of being cut off.
- Images with a dark version follow the theme chosen in the app.
- More doubles in `core/testing` (`FakeAuth`, `FakeRoles`, `FakeFeatureFlags`), at hand in each feature's tests.
- Home and startup now have their tests; `tools/flows.py --check` fails if a feature has none.
- Documentation: one page per component (`docs/components/`, generated from the code), the decisions
  (`docs/decisions/`), how to debug Kotlin on iOS with breakpoints, `AGENTS.md` and the guided walkthrough for a
  newly created project (`.agents/skills/walkthrough`).

- A new project is born with its own `README.md`; the base's stays as `BASE.md` and is brought up to date on
  update, without conflicting with the project's.
- Deleting the account deletes what the person had bought. Only the record of which purchases already granted
  credits is kept, so that coming back with the same account doesn't give them again.
- "Download my data" includes what the person bought.
- The saved list of the database optional module only goes to the server if what is saved is already old
  (`refreshIfStale`).
- `tools/brand.py` warns when a project still has the factory logo or colors.
- `TestClock` in `core/testing`: a clock that advances when the test says so.
- Local database as an optional module (`extras/database`, with SQLDelight): the same on Android, iOS, desktop and
  web, with migrations the build verifies and an example of a server list saved for viewing offline.
- Full payments as optional modules (`extras/purchases` and `extras/revenuecat`): plans are described in
  `config/plans.toml`, RevenueCat charges on the App Store and Google Play, and the server confirms each purchase
  before granting access or credits. Another provider is plugged in by implementing `Checkout`. Without plans, the
  base charges nothing.
- The base: a shell with sign-in, sign-up, welcome, home, profile and "My roles", on Android, iOS and desktop.
- Project setup with `tools/new_project.py` and updating with `tools/update_base.sh <version>`.
- `project.toml` records which version of the base your project comes from and which migrations it already has.
- A role can require a **handover** (`handover = true` in `config/roles.toml`): it can't be left while you are the
  only person who has it in that place. "Owner" comes this way, so an organization is never left without an owner,
  and an owner can make another person an owner.
- The theme change falls like a curtain (unless the person asked for less motion). Tapping the section you are
  already in again scrolls to the top of the screen (tapping the iPhone status bar also asks for it, but it still
  needs confirming on a phone): a new screen with a list adds it with `ScrollToTopEffect(listState)`.
- **Debug menu** (Profile › Debug, test builds only): feature flags (`FeatureFlag`, contributed with
  `@Provides @IntoSet`), simulate offline and the component catalog.
- **My roles**: someone with several chooses which one they are acting in (`ActiveRole`, remembered by the device),
  and whoever grants roles sees their unredeemed codes and can cancel them (`RoleGrants.pending` and `cancel`).
- **Download my data** (Profile): a file with everything the app stores about the person. If your project stores
  anything else about them, add it to `exportData()` and `deleteAccount()`.
- New optional module: `extras/purchases` (payments and subscriptions without a provider; it doesn't charge, it
  ships the interface, the states and a fake version).
- New documents: `docs/recipes.md`, `docs/testing.md` and `docs/troubleshooting.md`.
- **Component catalog** (`core/designsystem/.../catalog`): a list of samples that produces the previews
  (`KeelPreview`), the light and dark snapshot tests and a screen to browse it. If you change the theme or a base
  component, the snapshots will fail: re-record them with `KEEL_SNAPSHOTS_RECORD=1` and review them.
- `./gradlew detekt` ships two Keel rules (`config/detekt/detekt.yml` › `keel`): a Material component that the design
  system already wraps is used through its Keel version, and a provider's SDK is only imported in its module. If your
  project already used Material directly on a screen, detekt will flag it: change it or add `@Suppress` with its
  reason.
- Loads don't flicker: loading blocks only show if the response is slow, and dragging a filtered list hides the
  keyboard (`Modifier.hideKeyboardOnDrag`).
- The person chooses whether the app is light, dark or follows their phone in **Profile › Appearance**; the system
  bars follow it.
- The person chooses the app's language in **Profile › Language**, and server notices reach each phone in its
  language (`config/texts/push.toml`; the phone stores `language` next to its token).
- Navigation is Navigation 3: `Navigator` and `NavScreens` (`core:navigation`); routes implement `NavKey`.
- Apache-2.0 license (`LICENSE`).
- Repository guides: `CONTRIBUTING.md`, `SECURITY.md`, PR and issue templates, and `.tool-versions`.
- The app's texts come from `config/texts` (English and Spanish) and are used as `Texts.Section.key`; your
  project's go in `config/texts/project`. The app follows the phone's language.
- `tools/new_feature.py` creates a feature ready to compile; `tools/doctor.sh` checks the environment; and
  `.github/workflows/verify.yml` runs the full verification on every PR.

**What you have to do**

- Nothing: it's the first one.
