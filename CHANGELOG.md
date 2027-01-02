# What each version of the base brings

For whoever has a project born from Keel: what changes when you move to each version and what you have to do. What is
moved or renamed is also in [`config/migrations.toml`](config/migrations.toml), and `tools/update_base.sh` applies it
or tells you about it when you update. This file belongs to the base: your project keeps its own separately if it
needs one.

Each version says three things: **what's new**, **what changes in your project** (even if you do nothing) and **what
you have to do** (if anything). A version that asks for nothing says so.

## Unreleased

**What's new**

- New optional module, `extras/branches`: the person picks their branch in onboarding and changes it in Profile, from the
  branches in Firestore. It also implements `BranchDirectory` ([how to turn it on](extras/branches/README.md)).
- `tools/verify.sh` passes in a project again: it stopped at `tools/test_setup.py`, which tried to set up a project from
  yours. That test only runs in the base now.
- `AppLook`: a project contributes with `@Provides @IntoSet` how the whole app looks (colors by role, shapes, typefaces and
  the drawing behind sign-in), and the base's screens follow it too. Until now it meant editing `Typography.kt`,
  `KeelBackdrop` or `KeelApp.kt` ([how](docs/recipes.md#the-look-of-your-app)).
- `ScreenDesign`: a project draws the base's screens its own way, without editing the base: startup, sign-in, sign-up, onboarding and its
  steps, Profile and what hangs from it, notices, My roles and the branch step of `extras/branches`. Each design gets what there is to show and what the person can do;
  everything else stays in the base. The ones you don't bring stay the same
  ([how](docs/recipes.md#a-screen-of-your-own), [why](docs/decisions/014-screens-can-be-replaced.md)).
- My roles: a person requests a role in the branch they chose (the ones marked `requestable` in `config/roles.toml`), with a note, sees
  how it goes and can withdraw it; whoever can give it approves or rejects it right there. Approving grants the role and closes the
  request in one step. Without a branch, and with `extras/branches` on, it offers to choose one.
- My roles offers every branch of a large organization (up to 500 of each kind of place): it stopped at 50.
- "Retry" on the startup screen follows the app's theme: it always had the base's colors.
- A screen reader says what each search field is for: `KeelSearchField` had no name.
- The floating search bar's shadow is no longer cut into a rectangle, and the end of onboarding no longer sends people to a
  "Your experience" section that Profile does not have.
- Android: the clock and the battery no longer end up dark over the sign-in color in some cold starts. When the system's startup
  screen leaves, `MainActivity` gives the bars back the icons the first screen asked for (`Window.restoreBarIcons()`).
- iOS: with `tools/ios.sh run` a real account can be used on the simulator. The app was built without a signature, so the Keychain
  refused it: sign-in went through, but the session was not kept and the privacy notice said "Couldn't save".
- `tools/test_setup.py` no longer fails in the base on a Mac with a recent git, which tidied the test's repository in the background
  while it was being cloned.

**What you have to do**

- If your project has its own "branch" step or `BranchDirectory`, leave `extras/branches` off: it is off unless you name it.
- To review requests, publish the new index: `firebase deploy --only firestore`. Without it, whoever operates the app sees no
  requests (an owner does).
- The privacy notice now says what a role request shares, and with whom, so **everyone is asked to accept it again** (`VERSION` and
  `REQUIRED` in `PrivacyNotice.kt`). If your app has its own notice, or publishes it on its site, add the same there. If your
  catalog has no `requestable` role, you can leave yours as it was.
- If your `KeelApp.kt` is your own, pass `onChooseBranch` to `rolesScreen` as the base does; without it, My roles does not offer to
  choose a branch. After updating, run `python3 -I tools/roles.py`: the catalog now carries the waits.
- Nothing else: without an `AppLook` the app looks the same. If you edited those files, you can move it to yours.
- If you have another Android app (`tools/new_app.py`) or your own `MainActivity`: call `window.restoreBarIcons()` after the
  `edgeToEdge()` of the startup screen's listener (it asks for `implementation(projects.foundation.designsystem)` in that app's
  `build.gradle.kts`). `tools/architecture.py` says which file is missing it.
- If you were running `tools/verify.sh` with `KEEL_INSIDE_SETUP=1`, you no longer need it.

## 0.2.0 · December 25, 2026

**What's new**

- `Navigator`: `backTo { … }` goes back to the last screen that matches (the lesson, whichever course it belongs to),
  `goInstead(route) { … }` swaps a screen for another (after publishing, the form gives way to what was published and
  "back" no longer returns to it) and `previous` is the screen below the one in view.
- `NavScreens.sheet<Route> { KeelSheet(…) }` registers a screen that opens as a sheet, on top of the one that asked for it.
  `NavScreens.screen(metadata = …)` registers one that is not full screen (a dialog: `DialogSceneStrategy.dialog(...)`), and `serialNameOf(route)` gives the name a route is saved with.
- Analytics: a screen nobody named takes its name from the name its route is saved with, not from its class, so it
  keeps its name in a minified (R8) Android build. `routeName<T>()` gives that name without writing it by hand.
- The language step in Profile only appears when the app ships more than one language.
- `isDarkTheme()` is public, for a project's own pieces that draw differently in the dark.
- A project can add its own notice switches to `preferences.notices` (next to `general`, `branch` and `groups`)
  without touching the base's rules: it lists them in `projectNoticeKeys()`, in the new
  `backend/firebase/rules/91-project-notices.rules` (yours). Every switch must be a yes or no.
- Whoever operates the app can delete another person's account (`account.delete`): writing
  `accountDeletions/{uid}` (`uid`, `name`, `reason`, `note?`, `by`, `byName`, `state: pending`, `at`) makes the new
  `account_deletion_requested` function delete what the person would delete themselves and their sign-in account. Never
  one's own account nor another admin's. The base brings the rules and the function; the screen is the project's.
- `identity.properties › app.theme` (`system`, `light` or `dark`; optional, `system` if not said) is how the app looks
  until the person chooses in Profile › Appearance (`AppIdentity.THEME`, `ThemePreference.Default`). Nothing is saved
  on the phone while the person keeps that default. The appearance options carry stable ids for end-to-end tests
  (`apariencia.system`, `apariencia.light`, `apariencia.dark`, from the step's id).
- `stream_list` takes `layout: "carousel"`: the previous broadcasts as cards side by side (`KeelStreamCarousel`). An
  older app shows the list.
- `LiveCta` (the live card's button) and `LiveRed` are public, so a project's own live banner or screen matches the
  card.
- Payments: `PayResult.Pending` and the failure `PaymentPending`, for a purchase the store is still waiting for (a cash
  payment, a parent's permission); before it looked like a failed one. RevenueCat's Test Store key no
  longer closes a store build: purchases are unavailable there.
- Published content in several languages: `en/screens/home.json`, `es/screens/home.json`… are asked for without the
  language and come in the person's, or whole in the fallback's ([README](foundation/content/README.md)).
  `HostedContent.language(path)` says which one it came in. Files without a language stay as they are.
- A screen registered with `DialogSceneStrategy.dialog(...)` really opens as a dialog: the shell was not using that
  strategy and painted it full screen.
- Changing the language in Profile keeps the person on the screen they were on; before, the app started over from home.
- `DarkStatusBarIcons`, like `LightStatusBarIcons` for a light background behind the bar whatever the theme. The last
  screen to ask wins.
- `TextFieldType.Number` (numeric keyboard); with `DebugOverrides.emulator`, Cloud Functions also go to the local emulator
  (port 5001); and `FakeFirestore.beforeAnswer` holds an answer, to test what happens if something changes meanwhile.
- `tools/architecture.py`, in `tools/verify.sh`: the architecture rules detekt does not see (Firestore by hand, network in a
  feature, a ViewModel inside its screen, layers backwards, animations that ignore the person's level, a state with
  functions, optional modules in the base…). "Every finding becomes a rule" ([Testing](docs/testing.md)).

- Sections can also be turned off from Firestore (`sections/`), without publishing `config/sections.json`, and **only for
  some people**: with `openTo`, whoever is on one of those lists (`viewerLists/`, `viewers/{uid}`) sees it and everyone else
  sees it hidden or locked. The base brings the rules, the reading and the last state offline; the screen to manage it is the
  project's ([recipe](docs/recipes.md#only-for-some-people)).
- `SectionLocks.home`: an app that is all about one section keeps it in view with its lock if it is hidden, instead of
  leaving home blank.
- What is hidden (`"hidden": true`) is removed from the **complete** screen, piece by piece and by a single rule
  (`SectionReach.kt`, `ScreenReach.kt`): also from what the app fills in or features. A title only loses its link and a card keeps
  its other rows; a section goes away when nothing is left.
- The side bar and swiping between segments offer the same destinations as home, without the hidden ones; Saved and What's new
  leave them out too. With `whenHidden`, another destination takes the place of the hidden one, and `hintOpens` removes the search
  hint that suggests it. `SectionGate.hides` tells the app's own navigation.
- A destination with a lock shows it in the segments, in the one set apart and in the side bar. With the notices hidden there is no
  bell.
- The lock goes on the corner of its destination, so it no longer shortens the name, and it stays when the bar shrinks. Shortcut
  cards show it too, and on the tiles it is no longer cut off.
- `HubNavHeader`: home's bar on a screen the server does not build; and `KeelSearchScaffold(bar = …)`, the same bar on a search
  cover.
- `KeelSheet(eyebrow = …)`: a short line next to the "×" when the content has its own title.
- `CachedResources` makes a `CachedResource` without touching `Settings`; `inMemory` for what should not stay on the phone.
- `AppUnderTest` (`apps/app-desktop/src/test`): the whole app in a test with a fake Firestore, in seconds, to go through
  several features without a phone. It uses `TestEngine`, `FakeFirestore.answer` and `FakeFirestore.answerQueries()`.

- **Content that only some people get, decided by the server**: what is reserved for a list (`sections/`, `viewerLists`) can
  leave Hosting and be handed out by a gate that checks who asks ([`backend/cloudflare`](backend/cloudflare/README.md),
  optional). The app finds it in the Hosting manifest (`gate`) and removes from the phone what a person stops getting.
  `HostedContent` gains `granted`, `gated()`, `source()`, `pieces()`, `cachedPieces()` and `forget()`.
- `GatedSection` (with `@Provides @IntoSet`) hides a section on its own for whoever the gate gives nothing of it.
- `openTo: ["everyone"]` in `sections/` opens to all what the gate keeps closed by default.
- Audio with a session: `AudioTrack.session` and `AudioFiles.download(…, session, …)`; `AudioFiles.names()` lists what is saved.
- "What's new" can be published in pieces (`pieces/new-content/`), so nobody hears about what they may not see.

**What changes in your project**

- A button tapped quickly no longer stays a little shrunk.
- On iPhone, a download that the server rejects is no longer saved as if it were the audio.
- What stops being published in the Hosting manifest is removed from the phone.
- Hiding what a card opens no longer takes everything inside it: its other rows stay. And what your slots and featured items add is
  now hidden too, without doing anything in them.
- "All", "Saved" and "What's new" really close when they are turned off: before, they showed the lock and opened anyway.
- Everyone signed in reads `sections/` when opening the app and every 10 minutes: one Firestore read if there is nothing
  turned off, and one per section turned off. Deleting an account also deletes its `viewers/{uid}`.
- The theme curtain, the server flags and the stored-data migrations use `attempt` instead of `runCatching`: a
  cancelled screen no longer counts as a failure.
- `tools/update_base.sh` skips a generator the project removed along with its module (`tools/plans.py` without
  `extras/purchases`) and only stages the generated paths that exist; it also stages `project.toml`.
- `tools/migrations.py` records the commit a version tag points to (an annotated tag no longer records the tag
  object).

**What you have to do**

- `AudioFiles.download` takes the session before the progress: pass `null` if anyone can download the audio. If you wrote your own
  `AudioFiles`, add `names()`.
- A `KeelSheet` in a screen registered with `DialogSceneStrategy.dialog(...)`: change it to `NavScreens.sheet<Route>`. On iOS,
  closing it left the app without touch. `tools/architecture.py` finds them.
- Without a content gate, nothing else.
- If `tools/architecture.py` finds files of yours that break a rule, fix them or save them once as your debt:
  `python3 -I tools/architecture.py --start` (it writes `config/architecture-debt.json`, which only goes down).
- If you have section types of your own, add `without(section, hidden)` to each `SectionKind`: what is left of it without what
  opens something hidden ([recipe](docs/recipes.md)). It does not compile until you do.
- `ScreenLayoutParser.parse` no longer takes `hidden`: if you called it with it, filter afterwards.
- `fallbackScreen` takes the route's name (`routeName<T>()`) and not the route.
- If you have a `when` over `PayResult`, add `Pending`; over `TextFieldType`, `Number`.
- Publish the rules (`60-sections.rules`, `91-project-notices.rules`) and the functions (`account_deletion_requested`)
  again. If your project already had its own `sections`, `viewerLists` or `viewers` collections, keep a single `match` for
  each: with two, whichever allows more wins.
- In `sectionActionOf` (`KeelApp.kt`), check that each of your features' routes is there: without it, its shortcut shows the
  lock and opens anyway.

## 0.1.0 · December 17, 2026

The first version: what the base brings.

**The app** (Android, iOS and desktop)

- A shell with sign-in, sign-up, welcome, home, profile and **My roles**, already wired. Navigation is Navigation 3
  (`Navigator` and `NavScreens`); dependencies, Metro.
- **Roles from configuration** (`config/roles.toml`): permissions, codes to give a role, changing someone's role,
  handover roles (an organization is never left without an owner) and choosing which role you act in. Scopes go
  from the whole app (`scope = "app"`, like the starter **Moderator**) to an organization, a branch and a group. A
  project that speaks fewer languages writes its roles only in those (`languages.toml`).
- **Organizations and branches**: the person's main branch and the others they visit, with notices per branch.
- Texts in `config/texts` (English and Spanish); the person picks the language and the theme in Profile. A project
  that speaks fewer languages keeps only those with `config/texts/project/languages.toml` (`only = ["es"]`).
- Screens the server can arrange (`foundation:sdui` and `foundation:dashboard`), with **section types of your own**
  next to the base's (`SectionKind`, contributed with `@IntoSet`) and **your own way of drawing a base type**
  (`SectionStyle`); notices, moderation, analytics with
  no ids, crash reports (Crashlytics or your own `CrashReporter`), "Download my data" and account deletion.
- A design system with its catalog, previews and snapshot tests; the brand comes from `config/brand.toml`.
  **Color families of your own** (`ColorFamilies.install`): the base's pieces take a `ColorFamily`, and a project's
  family can draw its own tile and cover band. **Group badges** (`GroupBadges.install`, `TileModel.badge`) for the
  directory's circles and app tiles, and **your own share art** (`KeelShareCard(art = …)`). The logo can bring a
  **loading comet** (`[comet]` in `config/brand.toml`) instead of the light over its shapes.
- **Your own "to get started"** at the end of onboarding (`StartSuggestions` with `@IntoSet`): "All set" shows
  rows built from the screen variables, and a tapped row enters and opens its action; without one, "How it turned out".
- Test builds: a demo backend, a debug menu with feature flags, simulated offline and the component catalog.

**The server** (`backend/firebase`)

- Firestore rules in parts (the base's `00…50`, the project's `90-project.rules`) with their tests, Cloud Functions,
  and feature flags from the server (`config/flags`).

**Optional modules** (`extras/`, off by default)

- Drawing, a local database (SQLDelight, also on web) and payments (`purchases`, with RevenueCat as the provider;
  plans in `config/plans.toml` and the server confirms each purchase).

**Your project**

- `tools/new_project.py` creates one; `tools/update_base.sh <version>` brings in what's new, applying the migrations
  in `config/migrations.toml`. `project.toml` records which version it comes from.
- The base's modules live in `foundation/`; your shared modules go in `core/` and your features in `feature/`
  ([who owns each file](docs/ownership.md)). Your choices go in files the base doesn't touch (`project.properties`,
  `ProjectScreens.kt`, `gradle/project.versions.toml`).
- **Several apps from the same code**: `tools/new_app.py` makes another one (`apps/<app>-*`, an iOS target of the
  same Xcode project) with its own name, id, colors and modules in `apps/<app>-shared/app.properties`, the same
  accounts and server, and the same version ([decision 012](docs/decisions/012-several-apps-from-the-same-code.md)).
- `identity.properties` says who the app is; besides its site, it can say where the privacy policy lives in it
  (`app.privacyPath`) and the site the content comes from (`app.sourceSite`, `AppIdentity.SOURCE_SITE`).
- `tools/new_feature.py`, `tools/doctor.sh` and the full verification, `tools/verify.sh`.

**Quality**

- Kotlin 2.5, Compose Multiplatform 1.13, AGP 9.5, Gradle 9.9; Android compiles against 37.1.
- detekt with two Keel rules, allowed licenses (`config/licenses.toml`), tested combinations of optional modules.
- GitHub Actions on Linux only: the verification on every push (`merge-gate` is the check to require; without iOS,
  which needs a Mac), monthly Dependabot and vulnerability check, and a version chain (Actions › New version → the
  GitHub release with the test build). iOS, project creation and the end-to-end flows (`.maestro/`) only by hand
  from Actions: before pushing or tagging, `tools/verify.sh` runs on a Mac; for a version, also
  `test_setup.py --thorough` and `tools/e2e.sh`. Off a Mac, iOS targets are not declared.

**Documentation**: the README, recipes, testing, troubleshooting, one page per component, the decisions, `AGENTS.md`
and a guided walkthrough for a new project. License Apache-2.0.

**What changes in your project**

- Nothing: it's the first one.

**What you have to do**

- Nothing: it's the first one.
