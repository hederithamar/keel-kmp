# Testing: what exists, how to run it and when something is done

A single command runs everything the base requires before a commit: `tools/verify.sh` (JDK 21, `ANDROID_HOME` and,
for the rules, the Firebase CLI). CI (`.github/workflows/verify.yml`) runs that same command on Linux on every push
and every PR (it skips it when only documentation changed); there it skips iOS and does not compare the catalog
snapshots (they are recorded on a Mac), and says so. **Before pushing or tagging, run it on a Mac.** If this table and
the script disagree, the script wins.

## Matrix

| What it tests | Where it is | How to run it alone | Where it runs | In `verify.sh` |
| --- | --- | --- | --- | --- |
| Role catalog, rules, brand, texts and migrations up to date | `tools/*.py --check` | `python3 -I tools/texts.py --check` (same for the others) | The computer | Step 1 |
| Setup and update of a project born from the base (and that it keeps neither the base's id nor its name) | `tools/test_setup.py` | `python3 -I tools/test_setup.py` | The computer (temporary folders) | Step 1 |
| A freshly created project, with optional modules and a feature wired in, passes its own verification | `tools/test_setup.py` | `python3 -I tools/test_setup.py --thorough` | The computer (temporary folders) | No: it's slow. Before tagging a version of the base |
| Every feature has its tests, one per flow | `tools/flows.py` | `python3 -I tools/flows.py --check` | The computer | Step 1 |
| The component documentation is up to date with the code | `tools/components.py` | `python3 -I tools/components.py --check` | The computer | Step 1 |
| The sets of optional modules that are used together | `config/combinations.toml` | `python3 -I tools/combinations.py --test` | JVM | Step 5 |
| Dependency licenses, against the allowed list | `config/licenses.toml` | `python3 -I tools/licenses.py --check` | The computer | Step 5 |
| Server functions | `backend/firebase/functions/test_role_notices.py` | `python3 -I backend/firebase/functions/test_role_notices.py` | The computer | Step 2 |
| Firestore rules | `backend/firebase/tests/*_test.py` | `backend/firebase/tests/run.sh roles` | Firebase emulator | Step 2 (if the CLI is there) |
| The app against the real rules | `foundation/data/src/jvmTest/.../RoleGrantsEmulatorTest.kt` | `backend/firebase/tests/run.sh` (no names) | Firebase emulator | Step 2 |
| Architecture and design limits | `config/detekt/`, `tools/detekt-rules/` | `./gradlew -Pkeel.extras=all detekt` | The computer | Step 3 |
| Repeated plumbing: what detekt does not see | `tools/architecture.py` | `python3 -I tools/architecture.py` (its tests: `tools/test_architecture.py`) | The computer | Step 1 |
| Logic (ViewModels, repositories, domain) | `src/commonTest` of each module | `./gradlew :feature:roles:impl:jvmTest` | JVM | Step 4 |
| Components and screens in Compose | `src/jvmTest` (`runComposeUiTest`) | `./gradlew :foundation:designsystem:jvmTest` | JVM, windowless | Step 4 |
| Catalog snapshots, light and dark | `foundation/designsystem/src/jvmTest/snapshots` | `./gradlew :foundation:designsystem:jvmTest --tests "*CatalogSnapshotTest*"` | JVM (Skia) | Step 4 |
| A walkthrough across features: the whole app with a fake Firestore (`AppUnderTest`) | `apps/app-desktop/src/test` | `./gradlew :apps:app-desktop:test` | JVM | Step 4 |
| Smoke: the whole app with the fake backend | `apps/app-desktop/src/test` | `./gradlew :apps:app-desktop:test` | JVM | Step 4 |
| That everything compiles | — | `./gradlew compileAndroidMain compileKotlinIosSimulatorArm64` | Android, iOS, desktop | Step 5 |
| End to end: the real app, tapped like a person would | `.maestro/` | `tools/e2e.sh` | Android phone or emulator, in English | No (see below) |
| The shared tests, on iOS | `src/commonTest` of each module | `./gradlew iosSimulatorArm64Test` | iOS simulator | No (see below) |

## What runs outside `verify.sh`

Three things take too long to run before every commit. They are run on the Mac before tagging a version; GitHub
only runs them by hand from Actions (a macOS machine is expensive and an emulator there is fragile):

| What | On the Mac | Workflow, by hand |
| --- | --- | --- |
| End-to-end flows on an Android emulator | `tools/e2e.sh` | `e2e.yml` |
| Shared tests on iOS and the app built by Xcode without signing | `./gradlew iosSimulatorArm64Test` and `tools/ios.sh build` | `weekly.yml` |
| Creating a project from the base and updating it | `python3 -I tools/test_setup.py --thorough` | `weekly.yml` (only in the base) |

**End-to-end flows.** Each file in `.maestro/` is a flow: what a person does from start to finish. It starts with a
header that says which flow it is and what it intends (`# Flow: …`, `# Intent: …`); `tools/flows.py --check` fails
without it. A flow enters with `runFlow: shared/enter.yaml`, which signs in with the demo account through the
`keel.debug.*` launch arguments, and finds things by their stable id (`testTag`) or by the app's English text. They
need [Maestro](https://maestro.mobile.dev) and one device in English; with several connected, choose it with
`ANDROID_SERIAL`.

What there is **not**, so nobody takes it for granted:

- End-to-end tests on iOS: the flows in `.maestro/` are only run on Android.
- Tests on real devices in the cloud.
- Snapshots on Android or iOS: the catalog's come from the desktop engine. They detect a change of shape, color or
  size, not a difference that only exists on a phone.
- The backend against a real Firebase project (emulator only).

## When something is done

1. `tools/verify.sh` ends with "All passed.".
2. Whatever shows on screen **was seen working** on a phone or simulator, not just in a test. If that wasn't possible
   (no phone, the keyboard didn't show up), say so in `docs/improvements.md` or in the commit: "not seen on a device".
3. It comes with its test: new logic, a test in `commonTest`; a new component, its sample in `KeelCatalog` and its
   snapshot.
4. The new texts are in `config/texts/` in English and Spanish.
5. If it changes something a project that is already installed has (a stored key, a route, a file that moves), it
   comes with its migration (`config/migrations.toml`) or says why it isn't needed.
6. The document that describes it (README, `CLAUDE.md`, the module's) changed in the same commit, and `CHANGELOG.md`
   has its line if a derived project will notice it.

### Patterns: one way to do each thing

Before solving something in a new way, see whether it already has a pattern. Doing it another way requires changing
this table (and saying why) in the same commit.

| To… | Do it with… |
| --- | --- |
| Navigate | `NavKey` routes in the feature's `api`; exits through callbacks ([recipes](recipes.md)) |
| Put a text on screen | `config/texts/*.toml` → `Texts` |
| Store something on the device | `Settings` behind an interface in `foundation/domain` (like `ThemeSettings`) |
| Talk to the server | A repository in `foundation/data` behind an interface in `foundation/domain`, with its fake version |
| Draw a base screen your own way | Its `…Design`, contributed as a `ScreenDesign` ([recipe](recipes.md#a-screen-of-your-own)); a new base screen with something to draw comes with its own ([decision 014](decisions/014-screens-can-be-replaced.md)) |
| A visual component | `Keel*` from `foundation/designsystem`; Material directly only where detekt allows it |
| Turn a part on or off | A `FeatureFlag` contributed to the graph |
| Show that something is loading | `KeelSpinner` with `rememberSpinner(loading)` (completes its turn when it finishes); in a button, `ButtonModel(loading = …)` |
| An external provider (payments, maps, errors) | Its module, its interface and its version that does nothing ([decision 008](decisions/008-one-module-per-provider.md)) |
| What a project adds | Its files: `project.properties`, `ProjectScreens.kt` ([who owns each file](ownership.md)) |
| A profile option | An `OnboardingStep` with `profileShortcut()` |
| A list that must scroll up when the status bar is tapped | `ScrollToTopEffect(listState)` |
| Test a walkthrough that crosses features | `AppUnderTest.launch { … }` in `apps/app-desktop/src/test`: seconds, no phone. `.maestro/` only for what needs one (permissions, notifications, the system) |
| A role or permission | `config/roles.toml` (never an `if` on a role's name) |

### One test per flow

Every feature comes with its tests, **one per flow**: what the person does from start to finish ("signs in with their
email", "redeems a code", "with no session, startup sends them to sign-in"). The test's name says the flow, not the
function it calls. A project born from the base inherits them and keeps running them: if changing a feature breaks
one, something someone already uses broke.

```bash
python3 -I tools/flows.py
```

lists each feature's tested flows; with `--check` (which `tools/verify.sh` runs) it fails if a feature has none. The
feature that `tools/new_feature.py` creates is already born with its own.

### Every finding becomes a rule

A review that only fixes what it found finds the same thing again next time. In the same commit that fixes it:

1. **It can be seen in the text** (an import, a call, a name): a rule in `tools/architecture.py` with its case in
   `tools/test_architecture.py`, or in detekt if it needs the syntax tree. Existing files that break it are fixed or
   stay in its debt, which only goes down.
2. **It is behavior** (an old read erases a new change, a network failure shown as "all up to date"): a test that fails
   without the fix. `FakeFirestore.beforeAnswer` holds an answer halfway.
3. **It can only be seen by reading** (the same piece copied in two features, a screen that decides): one line in the
   guide where whoever writes that code will look. And a large change is read twice, the second time by someone who did
   not write it.

### Shared doubles

Before writing an `object : SomethingRepository` inside a test, see whether it is already in `foundation/testing`. Every
`feature/*/impl` has it in its tests without declaring it; a module under `foundation/` or `extras/` adds it to its
`commonTest` (`implementation(projects.foundation.testing)`).

| Double | Instead of | Useful for |
| --- | --- | --- |
| `FakeSession` | `SessionRepository`, `AccessTokenProvider` | A person with a session (or none: `FakeSession(user = null)`) |
| `FakeAuth` | `AuthRepository` | Signing in and signing up; `failWith` forces an error; `calls` says what was requested |
| `FakeProfiles` | `UserProfileRepository` | A profile in memory |
| `FakeRoles` | `RolesRepository` | The person's roles, set by hand; counts each `refresh` |
| `FakeMyBranch` | `MyBranchRepository` | The branch the person chose and the others they visit; `fails` keeps it from being saved |
| `FakeFeatureFlags` | `FeatureFlags` | Turning flags on and off |
| `FakeFirestore` | The server | An in-memory Firestore that understands reads, writes and queries; `answerQueries()` answers queries from what is stored; `beforeAnswer` holds an answer halfway |
| `MemoryDeviceStore` | `DeviceStore` | What is stored on the device |
| `TestClock` | `Clock` | The time: it only advances with `clock.advance(2.hours)` |

Whatever depends on the time receives it as `now: () -> Instant` (by default `Clock.System::now`) and the test passes
`clock::now`. Example: `LocalDatabaseTest` in `extras/database`.

The doubles also have their own tests (`FakesTest`, `FakeFirestoreTest`): if they lie, what is tested with them is
worthless.

## Before you start: what only a person can do

Check it before planning, not halfway through. A coding assistant can't (or shouldn't) do any of this:

- Create the Firebase project, download `google-services.json` and `GoogleService-Info.plist`, and fill in
  `local.properties`.
- Register the first administrator (`admins/{uid}`, by hand in the console).
- Apple and Google developer accounts, certificates, signing keys and uploading to the stores.
- Set up Google and Apple sign-in in their consoles.
- Accept the permission and install prompts on the phone, and anything that asks for a password.
- Test with the on-screen keyboard, real push notices and purchases: they need a phone in hand.
- Decide scope: which roles exist, who grants which, the license, what gets published and when.
