# Improvements: what other templates do and what helps Keel

A living document. It gathers what was found by reading other projects (templates, starters and reference apps) and
turns it into a list of improvements for Keel. It is kept up to date: every time a new project is studied it is added
to the table and its ideas go into the matching section.

- **First pass:** December 16, 2026, 12 Kotlin Multiplatform repositories.
- **Second pass:** same day, 8 more repositories: the KotlinConf app and seven from other ecosystems (React
  Native, Flutter, web), for what they offer and how they organize it, not for their technology. Ideas M-79 onward.
- **How it was studied:** the code of each repository was read (not just the README) and nothing from them was run.
  Where something is only claimed by their documentation, it says so.
- **What was not done:** none of those apps was run, so anything visual (how a motion looks) is judged from the code,
  not from having seen it.

## How to read the labels

| Label | Means |
| --- | --- |
| **IMPLEMENT** | Keel lacks it and it clearly makes sense. |
| **REPLICATE** | That project's concrete solution is good and can be copied (the idea; the code only if the license allows). |
| **REVIEW** | Promising, but scope or cost has to be decided first. |
| **DROP** | They do it, and it does not suit Keel. It is noted so it is not discussed again. |
| **ALREADY THERE** | It was noted as an improvement and, on review, Keel already had it. The row stays so it is not proposed again. |
| **DONE** | Implemented in Keel; the last column says where it ended up. |
| **PARTIAL** | Partly implemented; the last column says what is done and what is not. |

Each idea has an identifier (`M-01`…) so it can be referred to, and says where it came from.

## The projects

| Project | ★ | License | What it is | Approach |
| --- | --- | --- | --- | --- |
| [android/nowinandroid](https://github.com/android/nowinandroid) | 22,210 | Apache-2.0 | Google's news app, Android only | Reference app |
| [touchlab/KaMPKit](https://github.com/touchlab/KaMPKit) | 2,452 | Apache-2.0 | Minimal kit with shared logic and native UI | Sample app |
| [Kotlin/KMP-App-Template](https://github.com/Kotlin/KMP-App-Template) | 700 | Apache-2.0 | Official template, one screen | Generate and let go |
| [DevAtrii/Kmp-Starter-Template](https://github.com/DevAtrii/Kmp-Starter-Template) | 169 | Own (KS-1.0) | Starter with purchases and a module generator | Generate and keep updating |
| [MultiplatformKickstarter/Adoptme](https://github.com/MultiplatformKickstarter/Adoptme) | 124 | Apache-2.0 | Complete sample app with its own server | Clone and empty out |
| [openMF/kmp-project-template](https://github.com/openMF/kmp-project-template) | 99 | MPL-2.0 | White-label template with sync | **Living base** (the closest to Keel) |
| [mirego/kmp-boilerplate](https://github.com/mirego/kmp-boilerplate) | 36 | BSD-3 | An agency's internal base; stalled since 2023 | Generate and let go |
| [aditrioka/nearyou-id](https://github.com/aditrioka/nearyou-id) | 0 | FSL-1.1 | Real social network built by one person with AI agents | Product (its processes are worth studying) |
| [solobitlab/Minha-Despensa](https://github.com/solobitlab/Minha-Despensa) | 0 | CC BY-NC 4.0 | Real pantry app, "local first" | Product |
| [mahdirzv/kmp-starter-project](https://github.com/mahdirzv/kmp-starter-project) | 0 | MIT | Minimal starter with a declarative manifest | Generate and let go |
| [benju69/Kmp-Starter-Template](https://github.com/benju69/Kmp-Starter-Template) | 0 | None | Old copy of DevAtrii, no contributions | — |
| [ali-saranj/DynamicUIKMP](https://github.com/ali-saranj/DynamicUIKMP) | 0 | None | Exercise: a form the server sends | Demo |
| [JetBrains/kotlinconf-app](https://github.com/JetBrains/kotlinconf-app) | 3,580 | Apache-2.0 | Real conference app, same technology as Keel | Reference app (design and finishing touches) |
| [infinitered/ignite](https://github.com/infinitered/ignite) | 19,961 | MIT | React Native CLI and base with generators | Generate and let go |
| [wasp-lang/open-saas](https://github.com/wasp-lang/open-saas) | 16,604 | MIT | Web SaaS template: payments and a dashboard | Generate and let go |
| [cookiecutter/cookiecutter-django](https://github.com/cookiecutter/cookiecutter-django) | 13,642 | BSD-3 | Generator with about twenty options | Generate and let go |
| [obytes/react-native-template-obytes](https://github.com/obytes/react-native-template-obytes) | 4,393 | MIT | Agency template; strong on workflows | Generate and let go |
| [laravel/jetstream](https://github.com/laravel/jetstream) | 4,053 | MIT | Account, teams and roles for Laravel | Copies code into the project |
| [VeryGoodOpenSource/very_good_cli](https://github.com/VeryGoodOpenSource/very_good_cli) | 2,436 | MIT | Flutter CLI with eight templates | Generate and let go |
| [VeryGoodOpenSource/very_good_core](https://github.com/VeryGoodOpenSource/very_good_core) | 131 | MIT (in `brick/`) | The app that CLI generates; unchanged since 2024 | — |

**Watch the licenses.** From DevAtrii, nearyou-id and Minha-Despensa we take **ideas, not code**: DevAtrii's license
expressly forbids repackaging its code as another template, and the other two do not allow commercial use. The two
with no license cannot be copied either. Code from the Apache, MIT, BSD and MPL ones can be taken, respecting their
terms.

## What you learn from looking at them together

1. **Almost nobody builds a living base.** Of the twelve, only openMF and DevAtrii let a project receive improvements
   after it is born. The rest are copied once and let go. It is Keel's bet and it is where there is least competition.
2. **The tag `git merge` that Keel uses is safer than what openMF does.** openMF copies folders over the project with
   its own 1,829-line bash engine, and its own comments record silent losses: for a while every sync overwrote what it
   should have merged, and one run deleted 153 files from a project. A git merge loses nothing silently: it gives a
   conflict. From openMF it is worth taking the **migration registry** and the **ownership convention**, not the
   engine.
3. **None has roles, permissions by scope or tested server rules.** Nor server-built screens in earnest (the only one
   that tries has three form fields). Keel is alone here.
4. **None has real sign-in except the product apps.** The templates stop at a button or at nothing.
5. **What everyone has and Keel does not:** continuous integration. It is the most visible gap.
6. **In motion and design Keel is already ahead.** It has motion levels that respect the system setting, navigation
   transitions, shared elements, loading skeletons, haptics and a side rail. Only openMF has anything comparable. There
   is little to take from the others here.
7. **The most mature processes are not in the templates but in nearyou-id**, a product made by a single person with
   agents: test matrix, definition of done, invariants turned into lint rules.
8. **Even the big templates do not update an already-created project.** Ignite, obytes, open-saas, cookiecutter and
   Very Good generate and let go; open-saas advises against it in its own guide and Jetstream hands over manual changes
   as a diff in an `UPGRADE.md`. The second pass confirms that the living base is what sets Keel apart.
9. **Mature templates test what they generate, not just their own code.** Very Good requires the generated project to
   pass analysis and tests; cookiecutter keeps a list of supported combinations; Ignite creates an app, uses its
   generators and verifies again. Keel did it once by hand.
10. **In roles, Keel is more complete than Jetstream** (hierarchical scope, roles that expire, who can grant and
    revoke each one, a single source that generates app and rules), but it lacks everyday flows: choosing which
    organization you are in, seeing and canceling invitations, changing someone's role, and **an organization never
    being left without an owner**.
11. **Well-made payments do not trust the provider's notification.** On every notification, open-saas asks again for
    the subscription state and overwrites it; only what is given once (credits) is recorded by event id.
12. **KotlinConf has no more motion than Keel, it has better platform finishing touches**: tapping the iPhone status
    bar to scroll up, re-tapping the tab, hiding the keyboard on drag, loads that do not flicker.

## Improvements by topic

### 1. Continuous integration and automation

Keel already has `tools/verify.sh` (rules, detekt, tests, smoke, builds the three platforms). What is missing is that it
runs by itself.

| Id | Idea | Label | Where from |
| --- | --- | --- | --- |
| M-01 | A workflow that runs `tools/verify.sh` on every PR and every push to `main`. | DONE | `.github/workflows/verify.yml` runs `tools/doctor.sh` and `tools/verify.sh` on Linux (it passed on macOS; iOS is checked on the Mac before pushing). **Not tested on Linux on GitHub yet.** |
| M-02 | A `changes` job that skips the heavy work if only documentation changed, and **one** required check (`merge-gate`) so skipped jobs do not block the PR. | DONE | `verify.yml`: the `changes` job skips the verification when only documentation changed (Markdown, `docs/assets`, license, issue templates) and `merge-gate` is the one check to mark as required. **Not tested on GitHub yet.** |
| M-03 | That the base's workflow does not run as-is in child projects (a per-repository guard), or that the child gets its own. | DONE | Every workflow works the same in a project (none names the base). What only makes sense in the base checks for `project.toml`: the `new-project` job in `weekly.yml` and the `CHANGELOG.md` notes in `release.yml`. **Not tested on GitHub yet.** |
| M-04 | A "generated files are up to date" job: regenerate roles, rules and brand, and fail if there are differences. Keel already checks this in step 1 of verify; it only needs to be a separate job so the error reads clearly. | DONE | It is inside `tools/verify.sh` (step 1), which the workflow runs: roles, rules, brand, texts and migrations. |
| M-05 | **Template gate**: on every PR, create a project with `tools/new_project.py` and build it. It was done by hand once. | DONE | `tools/test_setup.py`: creates a project and upgrades it to a version with a migration, in temporary folders (17 checks); `verify.sh` runs it. It does not build the generated project: that is left for CI (M-79, M-80). |
| M-06 | Run the shared tests on iOS too, and use `paths-ignore` so a macOS machine is not spent when only Android or documentation changed. | PARTIAL | Done: the shared tests run on iOS in `weekly.yml`, only by hand, and on the Mac before tagging; they pass on a local simulator. Every push is verified on Linux, without iOS, because of what a macOS machine costs. Documentation-only changes skip it (M-02). **Not tested on GitHub yet.** |
| M-07 | Automatic dependency updates (Renovate or Dependabot, grouped) and a weekly vulnerability check. | DONE | `.github/dependabot.yml`: monthly and grouped (Gradle, the workflows' actions, the Cloud Functions). `audit.yml`: on the 1st of every month sends GitHub the full Gradle dependency list for its alerts and runs `pip-audit` on the functions. "Dependabot alerts" has to be turned on in the repository's settings. **Not tested on GitHub yet.** |
| M-08 | Third-party actions pinned by SHA, not by tag. | DONE | Every third-party action is pinned by commit with its version in a comment; Dependabot raises both. |
| M-09 | A GitHub release for every `v*` tag, with notes generated from the changes. | DONE | `release.yml`: a `vX.Y.Z` tag becomes a GitHub release with generated notes; in the base, that version's section of `CHANGELOG.md` goes first and it fails without one. **Not tested on GitHub yet.** |
| M-10 | Snapshots regenerated by CI, never from a personal machine (so they do not change because of machine differences). | REVIEW | nowinandroid `Build.yaml`, `AGENTS.md` |
| M-11 | Tests on real cloud devices (Firebase Test Lab), once per PR. | REVIEW | nearyou-id `device-run.yml` |
| M-12 | Automatic weekly or monthly tags. | DROP | openMF. In Keel a person decides the tag: each one obliges the child projects. |
| M-79 | **Supported combinations** in one file (`config/combinations.toml`): which sets of `extras/` are tested and which are incompatible. Two levels in CI: cheap for all (configure Gradle and validate the graph) and expensive for two or three (build and test the generated project). Needs M-05. | DONE | `config/combinations.toml` + `tools/combinations.py`: `--check` (complete, requirements, incompatibles, and the project's set) and `--test` (all of them configure; the `thorough` ones are wired into the app, build the graph and run its tests). In `verify.sh`. The CI side is missing (M-05) |
| M-80 | The template gate **asserts** things about the generated project: that the base's name or id does not remain where it should not, and that `verify.sh` passes inside it. | DONE | `test_setup.py` asserts that neither the base's id nor its name remains in what the project builds or shows (it found, and we fixed, the store link in `AppUpdates`), and with `--thorough` it runs `verify.sh` inside the freshly created project with optional modules and a feature wired in (it passed). `--thorough` is not in `verify.sh`: it is for before tagging |
| M-81 | A sample project stored as **differences against the base**; CI fails if they stop applying. It warns when a change in the base would break a child project. | REVIEW | open-saas `tools/dope.sh`, `opensaas-sh/app_diff/` |
| M-82 | A three-step version chain: a button bumps the version and pushes the tag; the tag creates the release with notes; the release triggers the test build. Production is always manual. Extends M-09. | DONE | `new-version.yml` (a button: writes `app.version`, commits, tags and pushes) → `release.yml` (the release with its notes) → its `test-build` job (the Android debug app attached to the release). Production stays by hand. **Not tested on GitHub yet.** |
| M-83 | Expensive tests (Maestro on an emulator) only when the PR carries a label that requests them. | DONE | `e2e.yml` runs `.maestro/` on an Android emulator only by hand (the label was dropped: before a version they run on the Mac with `tools/e2e.sh`). The flows pass on a local emulator with `tools/e2e.sh`. **Not tested on GitHub yet.** |
| M-84 | Repeated steps (JDK 21, Gradle cache) as a composite action inside the repo itself. | DONE | `.github/actions/setup`: JDK 21, Python, the Gradle cache and, on request, Node with the Firebase CLI. |
| M-85 | **Check dependency licenses** against an allowed list, and have CI fail if a forbidden one comes in. | DONE | Licensee (list only) in `apps/app-shared` and `apps/app-android`; `config/licenses.toml` + `tools/licenses.py --check` in `verify.sh`, with every optional module wired in: 659 dependencies, all allowed. Verified that it fails when a license is removed from the list. Still to run in CI |
| M-86 | A task that checks the version is the same on Android, iOS and desktop, and fails if not. In Keel it is currently written in two places (`gradle.properties` and `iosApp/Identity.xcconfig`). | ALREADY THERE | The version has a single source (`app.version` in `identity.properties`); `iosApp/Identity.xcconfig` is generated and is not in git. The earlier note ("it is in two places") was a mistake. |
| M-87 | A per-module coverage floor that cannot go down. | REVIEW | Very Good (100%, but its app is a counter); openMF `.kover-floor.yml` |

### 2. Project setup and updating from the base

This is the heart of Keel. Today: `tools/new_project.py` creates the project and `tools/update_base.sh <version>` merges
a tag.

| Id | Idea | Label | Where from |
| --- | --- | --- | --- |
| M-13 | **Registry of structural migrations**: an append-only file with one row for every change in the base that moves or renames something (`id`, why, how to detect that a project does not have it, how to migrate, whether it blocks). `update_base.sh` reads it before the merge and applies the mechanical renames. It is exactly what a git merge does not resolve on its own. | DONE | `config/migrations.toml`, `tools/migrations.py`; applied by `tools/update_base.sh`. Idea from openMF `template-migrations.yaml`. |
| M-14 | A project state file (`keel.json` or similar): which version of the base it comes from and which optional modules it chose. Today that can only be known by looking at the git history. | DONE | `project.toml` (the base's version and commit, applied migrations). The chosen optional modules are not recorded yet: today they go in `gradle.properties`. |
| M-15 | A naming and placement convention that says who owns each thing, and **seams in separate files** for what the project adds (its dependencies, its registered screens), so the merge almost never conflicts. In Keel `AppScreens.kt` and `identity.properties` already exist; what is left is to check that everything a project touches is in files the base does not edit. | DONE | Seams: `project.properties` (`extras`, `app.modules`), `ProjectScreens.kt`, `gradle/project.versions.toml`; `KeelPlans.kt`, `plans.json` and the snapshots are among what `update_base.sh` does not let conflict. Table in `docs/ownership.md`, which also says what still has no seam (`AppGraph.kt`, `Actions.kt`, `SideNav.kt`, `keel.target.*`). The `projectLibs` catalog was not tested with a real library |
| M-16 | A short ownership file (base / project / generated) used only to **warn**: before updating, say which base files the project edited and may therefore conflict. No sync engine. | REVIEW | openMF `customization-surface.yaml`; DevAtrii `upgrade` (skips what was modified) |
| M-17 | A declarative manifest of what project setup does (what it replaces, what it removes, which modules are optional and what note each leaves), read by `new_project.py`, instead of having it written inside the script. | DONE | `config/setup.toml`: fields, fixed values, texts, optional modules (`--extras`), what gets moved, templates, what is generated and what comes next. `new_project.py` only executes it |
| M-18 | `// keel:module <id> begin/end` markers to fence an optional module's code, so project setup removes it cleanly. | REVIEW | DevAtrii `generator/data/.../markers/ModuleMarkers.kt`. In Keel modules are contributed with `@IntoSet`, so it may hardly be needed. |
| M-19 | A README of its own for the freshly created project (goals, how to start, how to publish, common problems), instead of inheriting the base's. | DONE | `tools/templates/README-project.md` → project setup leaves that README with the project's name and id and moves the base's to `BASE.md`; `update_base.sh` keeps the project's and refreshes `BASE.md`. Tested in `test_setup.py` with a change on both sides |
| M-20 | A weekly workflow in the child project that opens a PR when there is a new version of the base. | REVIEW | openMF `.github/workflows/sync-dirs.yaml` |
| M-21 | A new-feature generator (`tools/new_feature.py`): creates `feature/<x>/{api,impl}` with its route, screen, ViewModel and test. | DONE | `tools/new_feature.py`: route, screen, ViewModel, texts and test; checked by `tools/test_setup.py`. It does not wire the feature into the app: it prints the three lines. |
| M-22 | Its own sync engine by copying folders with special merges per file type. | DROP | openMF `sync-dirs.sh`: its comments document silent losses. Keel's tag merge is safer. |
| M-23 | The generator as a separate program published on npm, Maven and the web. | DROP | DevAtrii `generator/`: about 6,000 lines and four publishing channels. A script is enough. |
| M-24 | Two branches of the base, "light" and "full". | DROP | mirego: they drift out of sync. `extras/` solves it better. |
| M-88 | The feature generator's templates live **inside the project** (`tools/templates/feature/`), editable by each project, and record what was generated by **anchors** in comments (in `settings.gradle.kts` and `AppScreens.kt`). With `--dry-run`. Needs M-21. | DONE | `tools/templates/feature/` (one `.tmpl` per file; the project puts its own in `tools/templates/project/feature/`) and `--dry-run`. **No anchors**: wiring the feature in is still manual, because editing `KeelApp.kt` and `AppScreens.kt` in every project would make updates conflict (M-15). Idea from Ignite `boilerplate/ignite/templates/` |
| M-89 | `tools/doctor.sh`: checks the environment (JDK 21, Xcode, Android SDK, complete `local.properties`) and says what is missing. The bug report template asks for its output. | DONE | `tools/doctor.sh`. The bug report template (`.github/ISSUE_TEMPLATE/bug.md`) asks for its output. |
| M-90 | Project setup validates before creating (name, id, module combination) and starts from the **latest tag**, not from the branch. | DONE | Setup already validated id, colors and zone before creating (now with a test). Starting from the latest tag is left for when one exists. |
| M-91 | `tools/brand.py` warns if the project still has the factory logo and colors. | DONE | `tools/brand.py` (also with `--check`) warns that the project still has the factory logo or the factory colors, by the fingerprint of the sample logo; in the base it does not warn. Tested in `test_setup.py` |
| M-92 | A per-version upgrade guide with the manual changes written as a diff. It is the concrete form of M-13 and M-72. | DONE | Covered by `CHANGELOG.md` and the `manual` field of each migration. Idea from Jetstream `UPGRADE.md`. |
| M-93 | A complete marker convention for removing optional code (file, line, block, replacement) and a mode that keeps the code and removes only the markers. Needs M-18. | REVIEW | Ignite `src/tools/markup.ts` (124 markers in its base) |
| M-94 | Options at generation time resolved with conditionals inside the files. | DROP | cookiecutter-django (about 40 deletion functions). It is what prevents updating afterwards; Keel chooses whole modules. |
| M-95 | Copy code from the base into the project so it can be edited. | DROP | Jetstream `stubs/`. In Keel it would break the merge; seams are better (M-15). |

### 3. Architecture and code quality

| Id | Idea | Label | Where from |
| --- | --- | --- | --- |
| M-25 | **Own detekt rules for Keel's invariants**: no direct Material components outside the design system; no hardcoded text in screens (once there are translations); no provider SDK outside its module. | DONE | `tools/detekt-rules` (`MaterialOutsideDesignSystem`, `ProviderSdkOutsideItsModule`, with tests) and `config/detekt/detekt.yml` › `keel`. Hardcoded texts are already checked by `tools/texts.py --check`. Ideas from nowinandroid `lint/.../DesignSystemDetector.kt` and nearyou-id `lint/detekt-rules/` |
| M-26 | One module per external provider, with its own interface and a version that does nothing when the credential is missing. Keel already does this with Firebase and the fake backend; it is worth writing down as a rule for everything that comes (payments, ads, error reporting). | DONE | Written as a rule: `docs/decisions/008-one-module-per-provider.md`, the README and `CLAUDE.md`. detekt already enforced it (`ProviderSdkOutsideItsModule`) |
| M-27 | Each module's dependency graph drawn in its README and verified in CI. | REVIEW | nowinandroid `build-logic/.../Graph.kt` |
| M-28 | A dependency guard: a file with the list of libraries that reach the app, to notice when it changes by accident. And the same for the APK's permissions. | REVIEW | nowinandroid `app/dependencies/`, `Badging.kt` (Android only) |
| M-29 | Automatic formatting with a license header in every file. | REVIEW | nowinandroid `Spotless.kt`. It depends on which license is chosen (M-63). |
| M-30 | More shared test doubles in `foundation/testing` (today: fake Firestore, session and storage). | DONE | `foundation/testing`: `FakeAuth`, `FakeRoles`, `FakeFeatureFlags` (plus the ones that already existed and `TestClock`), with its test (`FakesTest`). Every `feature/*/impl` has it in `commonTest` by convention. Table in `docs/testing.md`. Some hand-made doubles remain in `foundation/data` tests that were not migrated |
| M-31 | Test the injection graph at runtime. | DROP | KaMPKit `KoinTest.kt`: Metro already validates it at compile time. |
| M-32 | Features in a single module without separating `api` from `impl`. | DROP | openMF, DevAtrii, Adoptme. None prevents one feature from depending on another; Keel does, and the build verifies it. |
| M-96 | **Configuration validated at build time**: if a `local.properties` key the app needs is missing, the release build fails with a clear message instead of coming out without a server. Today a build without those keys compiles and the app starts empty. | ALREADY THERE | `apps/app-android/build.gradle.kts` already stopped the release without Firebase, without a signature, against the test environment or with network logging. Added: with the base's sample id. The same is still missing for iOS. |
| M-97 | Every feature of the base comes in with **one test per flow**, which the child project inherits and keeps running. Keel already does it in roles; what is missing is saying it as a rule. | DONE | Rule in `docs/testing.md` and `CLAUDE.md`; `tools/flows.py --check` (in `verify.sh`) fails if a feature has no tests. Home and startup had none: `HomeLayoutsTest`, `StartupViewModelTest`. 65 flows in 7 features |
| M-98 | Versioned migrations for what is stored on the phone (preferences), with their test: if a piece of data changes shape, already-installed versions do not break. | DONE | `StoreMigration` and `StoreMigrator` (`foundation/domain`), run when the preferences are created (`DataBindings`). Idea from kotlinconf-app. |
| M-99 | A fake, accelerable clock to test what depends on the date. | DONE | `TestClock` in `foundation/testing` (`advance`); the classes receive `now: () -> Instant`. Used in `LocalDatabaseTest` |
| M-100 | Next-generation navigation (Navigation 3) with one stack per tab. | DONE | Navigation 3 stable (`navigation3-ui` 1.2.0): `Navigator` and `NavScreens` in `foundation:navigation`, `NavDisplay` and the transitions in `AppShell.kt`. A single stack; the stack per tab is left for when a project has tabs with their own history. |

### 4. Data, offline and sync

Today Keel stores in preferences and cache; it has no local database.

| Id | Idea | Label | Where from |
| --- | --- | --- | --- |
| M-33 | A local database as an optional module (`extras/`), with exported schemas and tested migrations. | DONE | `extras/database` with SQLDelight 2.4.1: `LocalDatabase` (opened on request), `CachedItems` ("what is stored is the source" example), stored schemas (`databases/N.db`) and migrations verified by the build and by `LocalDatabaseTest`. Android, iOS, desktop and web (in web, in memory). Not yet opened on a device: the base does not use it |
| M-34 | A minimal cache pattern: read from the local database as a flow and refresh from the network only after a certain time has passed. | DONE | `CachedItems.refreshIfStale(kind, maxAge, fetch)` in `extras/database`: reads from the local database as a flow and goes to the server only if what is stored is old; offline, what is stored stays. Table `cached_refresh` (schema 3, `2.sqm`) |
| M-35 | A sync contract based on a versioned change list (ask for what changed since last time). It is pure Kotlin, works on all three platforms. | REVIEW | nowinandroid `foundation/data/.../SyncUtilities.kt` |
| M-36 | An outbox: what the person does offline is queued and sent later. | REVIEW | Minha-Despensa `data/.../sync/OutboxEnqueuer.kt` |
| M-37 | A database migration ledger split between the base and the project, so version numbers do not collide. | REVIEW | openMF `app-profile/migration-ledger.yaml`. It only matters if M-33 comes in. |

### 5. Features a shell can offer

What each one has, to see the gap:

| Feature | Keel | Who else has it |
| --- | --- | --- |
| Sign-in and sign-up by email | Yes | Adoptme, nearyou-id, Minha-Despensa |
| Sign-in with Google / Apple | Yes | nearyou-id, open-saas (turned off) |
| Roles and permissions | Yes (by scope) | nearyou-id (only in its dashboard) |
| Onboarding | Yes | DevAtrii, openMF, Adoptme |
| Payments / subscription | No | DevAtrii, nearyou-id |
| Admin dashboard | No | nearyou-id |
| Settings (language, theme) | Partial (in Profile) | openMF |
| PIN or fingerprint lock | No | openMF |
| Notifications | Yes | DevAtrii, nearyou-id |
| Analytics with consent | Yes | openMF, nearyou-id |
| Remote configuration | No | DevAtrii, nearyou-id |
| Moderation and reports | Yes | nearyou-id |
| Delete the account | Yes | Jetstream |
| Choose a theme (light, dark, system) | No | kotlinconf-app, obytes, DevAtrii |
| Invite by email, see invitations | No (codes) | Jetstream |
| Two-step verification | No | Jetstream, cookiecutter-django |
| Sessions on other devices | No | Jetstream |
| Export my data | No | nearyou-id (from its dashboard) |
| Debug menu | No | Adoptme |
| Translations | No | openMF (20 languages), DevAtrii (4), Adoptme (5) |
| Server-built screens | Yes | — |

| Id | Idea | Label | Where from |
| --- | --- | --- | --- |
| M-38 | **Translatable texts**: move the texts out of the code into Compose resources, with Spanish as the base. It is the biggest change on this list because it touches every screen; it is best done before there are child projects. | DONE | `config/texts/*.toml` → `Texts` with `tools/texts.py` (English fallback and Spanish; 528 texts). Compose's `stringResource` was not used: `Texts` is pure Kotlin, works outside screens and lets a project change or add texts and languages in `config/texts/project` without conflicts when updating. |
| M-39 | **Payments and subscriptions**: its own interface in `core` (observable state, products, buy, restore, "does it have access?"), a fake implementation by default and the real provider in `extras/`. | DONE | `extras/purchases` (interface `Purchases`, `StorePurchases`, `FakePurchases`) and `extras/revenuecat` (the provider, behind `Checkout`). App and server complete; only a real charge in sandbox is missing, which needs the store and RevenueCat accounts |
| M-40 | A checkout screen whose content and version come from the server, to change it or test variants without releasing. In Keel it fits with the server-built screens. | REVIEW | DevAtrii `models/PaywallMetadata.kt` |
| M-41 | A **debug menu**, only in test builds: choose environment, fake or real backend, simulated session, and scenarios for the server screens (including "unknown section" and "error"). Keel already has the fake backend and the `keel.debug.*` arguments; the screen is missing. | PARTIAL | Profile › Debug: switches (with what the server decides), simulate offline and no news, component catalog and **demo backend or server** (`DebugBackend`; takes effect on reopening and signs you out; a store build does not read it). Not done, by decision: choosing the environment on the fly, a simulated session and server-screen scenarios |
| M-42 | Sign-in with Google and Apple. | ALREADY THERE | Keel `foundation/auth` (`signInWithGoogle`, `signInWithApple`). Only each project publishing its own Apple return page is missing. |
| M-43 | A complete settings screen (language, theme, motion, third-party licenses, notices). No template has it whole. | REVIEW | openMF `feature/settings` |
| M-44 | App lock with PIN or fingerprint, as an optional module. | REVIEW | openMF `feature/applock` |
| M-45 | Remote configuration behind its own interface (feature flags). | DONE | `RemoteFlags` + `FirestoreRemoteFlags`: document `config/flags`, read on startup without a session and stored on the device; order debug › server › code. Rules `50-settings.rules` (12 tests on the emulator). The debug menu says which ones the server decides. **Not tested against a real Firebase** |
| M-46 | Ask for a review and announce a new version inside the app. | REVIEW | DevAtrii `starter/ui/utils/.../store/`; Minha-Despensa `CheckForAppUpdateUseCase` |
| M-47 | Error reporting (Sentry or similar) as an optional module, and "report a problem" from the app. | DONE | The slot for the provider: M-141. "Report a problem" stays in Profile › Help (contact email); a form of its own was not built |
| M-48 | **Admin dashboard**. The only example is served by its own server (HTML pages), with dashboard roles, an audit log, a report queue, switches and data export or deletion. In Keel the shape would have to be decided: a separate web page on Firebase, or screens inside the app for whoever has the role. | REVIEW | nearyou-id `backend/ktor/.../admin/` |
| M-49 | Server-built forms: fields with rules (required, minimum, maximum) and a per-field error. Today Keel's server screens only show content. | REVIEW | DynamicUIKMP `domain/model/UiComponent.kt` |
| M-50 | In test builds, show the server section that was skipped instead of staying silent. | REVIEW | DynamicUIKMP `ui/components/UnknownComponent.kt` |
| M-51 | Chat and favorites as optional modules. | REVIEW | Adoptme `feature/inbox/`, `feature/favorites/` |
| M-52 | Web target. | REVIEW | KMP-App-Template `webApp/`; openMF `cmp-web` |
| M-53 | Onboarding with the question "how did you hear about us?". | REVIEW | DevAtrii `OnboardingV1Screen.kt` |
| M-54 | Ads. | DROP | nearyou-id. It is not for a shell; if a project wants them, they go in its own module. |
| M-55 | Demo features inside the base (finances, pets). | DROP | openMF, Adoptme. They force you to delete before starting. Keel stays neutral. |

**Roles and organizations** (what "My roles" lacks):

| Id | Idea | Label | Where from |
| --- | --- | --- | --- |
| M-101 | **An organization never being left without an owner**: the last owner cannot leave their role without first handing it to someone else (transfer ownership). Today `config/roles.toml` lets the owner remove it from themselves and no rule prevents it. | DONE | `handover = true` in `config/roles.toml`; rules (`leaving` in `30-roles.rules`), app and tests. An owner can grant "owner". Exception: deleting the account. |
| M-102 | **Active place**: someone with roles in several organizations or branches chooses which one they are in, and the app remembers it. | DONE | `ActiveRole` (`foundation/domain`, stored with `SettingsActiveRole`): with more than one role, in My roles you tap which one you are in ("You are here"); if you lose it, it falls back to the first. Seen on Android with demo mode. **Nothing in the base consumes it yet**: it is for project features that show "what is in my place" (`activeRole.of(roles)`). Idea from Jetstream `src/HasTeams.php:41` |
| M-103 | See the pending codes you gave out and cancel them; optionally tie a code to an email. | PARTIAL | Done: "Codes not yet redeemed" in My roles, with when it expires and "Cancel" (`RoleGrants.pending` and `cancel`; the rules already allowed listing and deleting your own). Tested against the rules on the emulator and seen on Android. Not done: tying a code to an email (the code is handed over in person; tying it would require storing third parties' emails). Idea from Jetstream `InviteTeamMember.php` |
| M-104 | Change someone's role without removing it and granting again. | DONE | Decided: only whoever can grant the new one and revoke the old one, to someone who already has a role in that same place, in one commit (`grantedVia: change`, `replaces`). `RoleGrants.changes/change`, "Change" in My roles, demo with a sample customer. 17 new rules tests and the app against the rules on the emulator. **Not seen on a device** |
| M-142 | Request a role from the app, and answer whoever requests one. | DONE | My roles: "Request a role" (with a note, its state, withdrawing it and when it can be requested again) and "Requests to answer" (approve grants the role in the same commit). `RoleGrants.request/toReview/approve…`, in `RolesDesign` too, demo with a sample request, rules tests for listing them and the whole walk against the rules on the emulator |
| M-105 | Delete an organization with everything that depends on it (today only whoever operates the app). | REVIEW | Jetstream `DeleteUserWithTeams.php` |

**Payments** (need M-39):

| Id | Idea | Label | Where from |
| --- | --- | --- | --- |
| M-106 | Plans in a file (`config/plans.toml`), each with its effect (subscription or credits), separate from the provider's ids; generated like the roles. | DONE | `config/plans.toml` → `python3 -I tools/plans.py` → `KeelPlans.kt` and `functions/plans.json`. Empty by default: with no plans, nothing about payments is published |
| M-107 | Subscription states: active, trial, past due, paused, canceled, plus period end and "cancels at the end". Only active and trial grant access. | DONE | `SubscriptionStatus` and `Subscription` in `extras/purchases` (period end and "cancels at the end" included), with tests |
| M-108 | The server **does not trust the provider's notification**: on every notification it asks for the state again and overwrites it. What is given only once is recorded by event id (Keel already has that pattern in its functions). And it also syncs when coming back from paying, because the person often arrives before the notification. | DONE | `functions/purchases.py` and `purchases_ledger.py`: on every notification the provider is asked for the current state; credits are given once per purchase id (`purchases/{uid}/credited`), in a transaction |
| M-109 | Test payments on the emulator with a fake provider: repeated and out-of-order notifications must not change the result or duplicate credits. | DONE | `functions/test_purchases_functions.py` (fake Firestore and RevenueCat: repeated, out-of-order, secretless notifications, provider down) and `tests/purchases_test.py` on the emulator (32 rules tests, with `hasPlan`). The functions published on Firebase have not been run |

**Account, security and administration:**

| Id | Idea | Label | Where from |
| --- | --- | --- | --- |
| M-110 | **Export my data**. No template has it for the person; it is a legal obligation in several countries and Keel already has deletion. | DONE | Profile › Download my data: `AccountRepository.exportData()` gathers into a readable JSON the same things deletion removes (profile, saved items, activity, devices, reactions, roles, requests and reports) and hands it over through the share menu. What could not be read is stated in `incomplete`. Seen on the iPhone simulator with server-less mode; not seen on Android and not tested against the real rules |
| M-111 | "Sign out of my other devices". | REVIEW | Jetstream `LogoutOtherBrowserSessionsForm.php`. On Firebase it is revoking tokens; listing devices requires storing one per installation. |
| M-112 | Two-step verification with recovery codes, as an optional module. | REVIEW | Jetstream `TwoFactorAuthenticationForm.php`. With Google and Apple the provider already covers it. |
| M-113 | Terms and policy as project files, with acceptance on sign-up. Keel already shows the privacy notice; what is missing is for the text to be a file each project changes. | REVIEW | Jetstream `stubs/resources/markdown/` |
| M-114 | **Recommended shape for the admin dashboard** (decides M-48): inside the app, visible only to whoever operates it, built with the server screens. Useful minimum: users (search, see roles, grant or revoke) and daily metrics that a scheduled function writes into one document per day. A separate web page only if the web target comes in. | REVIEW | open-saas `admin/`, `analytics/stats.ts`; kotlinconf-app `app/adminApp/` |
| M-115 | Feature flags editable from the debug menu, with a visible mark when they differ from production. Complements M-41 and M-45. | DONE | `FeatureFlag` and `FeatureFlags` (`foundation/domain`), stored with `SettingsFeatureFlags`; contributed with `@Provides @IntoSet` and show up on their own in Debug, with the mark "Changed · in the store it is…". A store build ignores what was changed. It ships with one example (`Flags.ThemeCurtain`). Idea from kotlinconf-app `flags/Flags.kt` |
| M-116 | A general error screen: if something blows up, the app shows a screen with "retry" instead of closing; configurable by environment. | REVIEW | Ignite `app/screens/ErrorScreen/`, `config.base.ts` |
| M-117 | A self-generated third-party licenses screen. Part of M-43. | REVIEW | kotlinconf-app `screens/licenses/` |
| M-118 | API tokens with permissions. | DROP | Jetstream. It is for products with a public API. |
| M-119 | Flag the admin from a list of emails on sign-up. | DROP | open-saas. Keel's hand-created `admins/{uid}` document is safer. |

### 6. Design, motion and effects

Keel already has motion levels, navigation transitions, shared elements, skeletons, haptics, a side rail, sheets, and
more than 60 components. What follows is the little that others have and Keel does not.

| Id | Idea | Label | Where from |
| --- | --- | --- | --- |
| M-56 | **Snapshot tests** of the components in light, dark and several sizes, to notice unintended visual changes. It is the most valuable item in this section: the base changes and child projects inherit whatever breaks. | DONE | `CatalogSnapshotTest` compares each `KeelCatalog` sample in light and dark with `foundation/designsystem/src/jvmTest/snapshots`; re-record with `KEEL_SNAPSHOTS_RECORD=1`. A single size (390 wide); it runs on the computer (Skia), not on a phone |
| M-57 | A catalog app: one screen that shows all the design system's components. It helps whoever starts a project see what there is. | DONE | `KeelCatalogScreen` shows `KeelCatalog`; opened from the debug menu. It is not a separate app |
| M-58 | A single container for screen states (loading, empty, error, offline) so all of them behave the same. Keel has the loose pieces (`KeelSkeleton`, `KeelUnavailable`). | REVIEW | openMF `core-base/ui/.../screen/ScreenContent.kt` |
| M-59 | Dynamic color (from the person's wallpaper) as a theme option. | REVIEW | nowinandroid `theme/Theme.kt`; DevAtrii `theme/Theme.kt` |
| M-60 | Brief typed messages (success, error, warning). | REVIEW | Adoptme `ui/components/ColoredSnackBar.kt` |
| M-61 | Bounce at the end of a list, as on iPhone, and an iOS-style sliding transition. | REVIEW | DevAtrii `CupertinoOverscrollEffect.kt`, `Nav3Transitions.kt` (the idea; not the code, because of the license) |
| M-62 | Measurable reference mockups: a script that measures spacing and tokens in a mockup to compare with the app. | REVIEW | nearyou-id `dev/scripts/mockup-measure.sh` |
| M-120 | **Choose a theme** (system, light, dark) stored on the phone, with an animated change: the screen is captured and pulled away like a curtain. Today Keel only follows the system. | DONE | `ThemePreference`, `ThemeSettings`, `ThemeStep` (Profile › Appearance) and `AppAppearance` (the system bars and, on iOS, the keyboard follow the choice). The change drops like a curtain (`rememberThemeCurtain` and `Modifier.themeCurtain`, in `AppShell`), only with full motion; the system bars change at once. Seen on Android. Idea from kotlinconf-app `ThemeChangeAnimation.kt` |
| M-121 | **Loads that do not flicker**: the indicator appears only if the response takes more than 100 ms, enters with a slow fade and leaves fast. Makes M-58 concrete. | DONE | `KeelSkeleton` (the base piece of every skeleton) does not show during the first 100 ms and enters with a fade; it reserves its space so nothing jumps. Idea from kotlinconf-app `utils/ErrorLoadingContent.kt` |
| M-122 | A loading indicator that does not cut off abruptly: when it finishes it completes its turn, slowing down. | DONE | `KeelSpinner` + `rememberSpinner(loading)`: when done it closes its turn braking (`settleAngle`); with reduced motion it goes away at once. Used by `KeelButton`, the Google and Apple buttons and onboarding. Test `KeelSpinnerUiTest`. **Not seen on a device**: the closing of the turn |
| M-123 | **Platform finishing touches**: tapping the iPhone status bar scrolls to the top; re-tapping the active tab returns to its root and then scrolls up; dragging the list hides the keyboard. Keel has a scroll-up button, not these gestures. | PARTIAL | Done: dragging the list dismisses the keyboard (`Modifier.hideKeyboardOnDrag`) and scrolling to the top (`ScrollToTopRequests` and `ScrollToTopEffect`, in home, "All", the screens with a search field and the ones with a header), which is requested when re-tapping the active section of the side rail. **Not confirmed: tapping the iPhone status bar** (`installStatusBarTap` in `MainViewController.kt`): in the simulator, with a simulated tap, it did not scroll; it needs testing with a finger on an iPhone to know whether it is the simulator or the code. Nor was the keyboard or the re-tap seen (the side rail only appears on large screens). Ideas from kotlinconf-app `ScrollToTopHandler.kt`, `HideKeyboardOnDragHandler.kt` |
| M-124 | **Component previews** with an annotation of its own that shows them in light and dark, and state providers. Keel has no previews at all. It is the cheap step before M-56 and M-57. | DONE | `KeelPreview` (light or dark) and the previews by group in `foundation/designsystem/.../catalog/CatalogPreviews.kt`. There is no multi-annotation: Compose Multiplatform's is not repeatable, so there is one function per topic |
| M-125 | A theme per section: a part of the app enters with its own palette derived from the base. | REVIEW | kotlinconf-app `NavHost.kt:80-84` |
| M-126 | Images with a dark version follow the theme chosen in the app and not the system's. Goes with M-120. | DONE | `ResourceTheme` inside `KeelTheme` and `KeelDarkTheme`: the "system theme" the resource library reads is the app's (Android: copy of `LocalConfiguration`; the rest: `LocalSystemTheme`). Test `ResourceThemeUiTest`. The base ships no images with a dark version: tested on the JVM, not seen on a device |
| M-127 | A side rail that goes from compact to expanded moving icon and text as shared elements. | REVIEW | kotlinconf-app `ui/components/MainNavigationRail.kt` |
| M-128 | A list with dates: a day selector that follows the scroll and a "Now" button. | REVIEW | kotlinconf-app `ScheduleScreen.kt`, `ui/components/NowButton.kt` |
| M-129 | Pointer and focus states (hover, keyboard) in the components. It only matters if desktop or web carry weight. | REVIEW | kotlinconf-app `ui/theme/Ripple.kt` |
| M-130 | Screen reader semantics in the base components: headings, each control's role and announcements of changes (results, errors). | REVIEW | kotlinconf-app `ErrorLoading.kt:75,98`, `ScheduleScreen.kt:403` |
| M-131 | A theme of its own without Material. | DROP | kotlinconf-app. Keel already exposes its tokens and Material gives it components and accessibility. |

### 7. Standards, documentation and working with agents

| Id | Idea | Label | Where from |
| --- | --- | --- | --- |
| M-63 | **Choose a license.** Keel has no license file; without one nobody else can legally use it. If it will be private, saying so is enough; if it is opened, Apache-2.0 or MIT are the usual ones. | DONE | Apache-2.0 confirmed (`LICENSE`, official text; `NOTICE`). Project setup leaves the base's in `LICENSE-BASE` and does not put a license on the project. The repo is still private |
| M-64 | PR and bug report templates, `CONTRIBUTING.md`, `SECURITY.md`, and a file with tool versions (`.tool-versions`). | DONE | `CONTRIBUTING.md`, `SECURITY.md`, `.github/pull_request_template.md`, `.github/ISSUE_TEMPLATE/`, `.tool-versions` (for mise). |
| M-65 | **Test matrix**: a table with each kind of test, the command that runs it, where it runs and when. It is reconciled with the workflows. | DONE | `docs/testing.md`: the matrix, with what is not covered stated as it is. It does not reconcile itself with the CI workflow: CI runs `tools/verify.sh`, which is what rules |
| M-66 | **Definition of done** and **pattern registry**: a screen change is not considered done without evidence on a device; a second way of doing something that already has a pattern requires updating the document. | DONE | `docs/testing.md`: "When something is done" and the patterns table |
| M-67 | Before implementing, list what only a person can do (credentials, consoles, a physical phone), so it is not discovered halfway. | DONE | `docs/testing.md`: "Before you start: what only a person can do" |
| M-68 | Guides for common problems and for debugging Kotlin from Xcode, for whoever starts a project. | DONE | `docs/troubleshooting.md`: breakpoints in `.kt` with LLDB, no plugin. Tested in the simulator from the terminal (it stopped at `LoginViewModel.kt:49` with the Kotlin stack). From the Xcode window and on a real iPhone, not tested; variables show up as pointers without `xcode-kotlin` |
| M-69 | A short `AGENTS.md` besides `CLAUDE.md`, so other coding assistants also have the rules; and Keel skills for project setup, a feature and a version. | DONE | A short `AGENTS.md` that points to `CLAUDE.md` and to `.agents/skills/` (M-134 asked for it) |
| M-70 | A proposal and a task list for every big change, kept in the repository. | REVIEW | nearyou-id `openspec/changes/` |
| M-71 | A documentation site generated from the repository and published on every change. | REVIEW | Minha-Despensa `pages.yml`; openMF `docs-refresh.yml`; DevAtrii `docs/` |
| M-72 | A changelog (`CHANGELOG.md`) per version of the base, saying what each child project must do when upgrading. Goes hand in hand with M-13. | DONE | `CHANGELOG.md`: per version, what is new, what changes and what has to be done. |
| M-73 | nearyou-id's complete specification method (150 specifications, 204 archived changes). | DROP | Too heavy for a base. Only M-70 is taken. |
| M-132 | **Documentation with the same tree as the code**: one page per component (what it is, example, each parameter, how to extend it) and one per decision. | DONE | `docs/components/` (56 pages, one per file in `component/`, generated from the KDoc and the signature by `tools/components.py`; `--check` in `verify.sh`) and `docs/decisions/` (10). "How to extend it" is a general section of the index, not per component |
| M-133 | Recipes: "how to add an optional module", "how to connect a provider", also written for coding assistants. | DONE | `docs/recipes.md` (feature, profile option, flag, component, optional module, provider, role, person's data, simulation), linked from `CLAUDE.md` |
| M-134 | A guided walkthrough skill for a freshly created project, and a single skills folder linked for several tools. Needs M-69. | DONE | `.agents/skills/walkthrough/SKILL.md` (10 steps, each with how to check it) and `.claude/skills` as a link to that folder. It has not been run with a person |
| M-135 | With translations (M-38): a test that fails if a key that does not exist is used, and a lint that requires the same keys in all languages. | DONE | `tools/texts.py --check`: a key that does not exist does not compile (`Texts` is code), and it requires the base's languages to be complete and to have the same gaps. |
| M-136 | A changelog assembled automatically from PR labels. Feeds M-72. | REVIEW | cookiecutter-django `scripts/update_changelog.py` |
| M-137 | Git hooks: a `pre-push` that runs the fast step of `verify.sh`. | REVIEW | obytes `.husky/`; nowinandroid `tools/pre-push` |
| M-138 | A header in every Maestro flow saying which flow it is and what it intends. | DONE | `.maestro/`: three flows (sign in by hand, give a role with a code, and the shared entry), each starting with `# Flow:` and `# Intent:`; `tools/flows.py --check` fails without the header. |
| M-139 | An MCP server with the base's tools (create project, create feature, verify). | REVIEW | Very Good `lib/src/mcp/` |

### 8. Publishing, signing and secrets

Keel has none of this today.

| Id | Idea | Label | Where from |
| --- | --- | --- | --- |
| M-74 | Publish to the Android store from a workflow, with the release notes in the repository. | REVIEW | DevAtrii `release-to-playstore.yml`, `publish/` |
| M-75 | Publish to TestFlight and the App Store with managed signing. | REVIEW | openMF `fastlane/`, `deployment/` |
| M-76 | A secrets contract: a file that says which secrets exist and where each one goes, without values, and a script that uploads them to the repository. | REVIEW | openMF `secrets/LAYOUT.yaml`, `scripts/secrets/` |
| M-77 | Build iOS in CI without signing, just to know it compiles. | DONE | `weekly.yml` runs `tools/ios.sh build` (Xcode, signed only for the simulator, with no certificate) by hand; `tools/verify.sh` on a Mac compiles the shared code for iOS. **Not tested on GitHub yet.** |
| M-78 | Eighteen publishing targets and workflows that live in another repository. | DROP | openMF. Android and iOS are enough, and everything living in the repo itself. |
| M-140 | Environments with a visibly different name besides the id: the test app is recognizable on the phone. Keel already adds the `.dev` suffix to the id on Android; the name is missing, and the same on iOS. | REVIEW | Very Good `android/app/build.gradle:81-95`; obytes `env.ts` |
| M-141 | Error reporting as an interface with slots ready for whichever provider the project chooses. Needs M-47. | DONE | `CrashReporter` was already the interface; now a project adds destinations with `@Provides @IntoSet` (`AnalyticsBindings.extraCrashReporters`, distributed by `CrashReporters`: if one fails, the others still receive). No new provider in the base. Recipe "Another destination for errors". Test `CrashReportersTest` |

## What is not worth copying even if they do it

- Storing passwords with HMAC-SHA1 and the session token in unencrypted preferences (Adoptme, `backend/.../auth/Auth.kt`).
- Deciding "simulated or real" with an `if` inside each repository (Adoptme). Keel resolves it when the dependencies are
  assembled.
- Putting the screens inside the design module (Minha-Despensa).
- Promising in the README what the code does not do: Adoptme's "adaptive rail" is defined and not used; DynamicUIKMP's
  "production ready" has the server address hardcoded to a local IP.

## Suggested order

Grouped by when it makes sense, not by size.

**Before the first tag** (they define how child projects are updated; changing them later costs everyone):

Done (December 16, 2026): M-13 and M-72 (migrations and changelog), M-14 (project state), M-101 (an organization is
not left without an owner), M-98 (migrations for stored data), M-05 (test of setup and update) and part of M-15 (the
app's version no longer conflicts when updating) and M-38 (translatable texts, English and Spanish). M-86 turned out
to be there already.

Still missing from this group:

1. From M-38 (done, with server notices per language and Profile › Language) what is left is for someone who speaks
   English natively to review the English (especially the privacy notice).
2. M-15: finish checking that what a project touches lives in files the base does not edit.
3. M-17: setup manifest. It was postponed on purpose: it only pays off when setup lets you choose or remove modules,
   and removing base files in a project makes every update conflict; it has to be designed together with M-18.
4. M-100 (done): the back gesture was seen on the iPhone simulator (going back, and changing your mind halfway
   through the gesture).

**As soon as the repo is uploaded** (they need GitHub):

Already written and untested on GitHub: the M-01 and M-04 workflow. Also done, "by value": M-21 (feature generator) and
M-89 (`doctor`); M-96 was already there on Android.

9. M-01, M-02, M-04, M-05, M-79, M-80: continuous integration with the template gate and combinations.
10. M-07, M-08, M-82, M-85: dependencies, pinned actions, version chain and dependency licenses.
11. M-64 and M-89: templates, contribution guides and `doctor`.

**Afterwards, by value:**

12. M-96: configuration validated at build time.
13. M-25 (done): own detekt rules.
14. M-124, then M-56 and M-57: previews, snapshots and catalog app.
15. M-21 with M-88: feature generator with templates in the project.
16. M-123: of the platform finishing touches, what is missing is scrolling up when tapping the iPhone status bar and
    re-tapping the active section (M-120 and M-121 are already in; M-120 is missing the animated change).
17. M-41 with M-115: debug menu with feature flags.
18. M-102 to M-104: active place, pending codes and changing a role.
19. M-39 with M-106 to M-109, and M-33: payments and a local database, as optional modules.
20. M-110: export my data.
21. M-65 to M-68, M-132, M-133: test matrix, definition of done, preflight, guides and documentation per component.

**To decide with you** (they change Keel's scope): M-48 admin dashboard (with the shape proposed in M-114), M-52 web,
M-74 and M-75 publishing to the stores, M-112 two-step verification.

## Still to study

The second pass covered what had been noted. What would be worth looking at next, if you want to keep going:

- The Polar, Lemon Squeezy and Paddle implementations in open-saas (only Stripe and the common interface were read).
- Very Good's UI package (`very_good_app_ui`), which was not read in depth.
- Mirego's article on why they maintain their own base (their README points to it).
- Mobile payment projects with the stores (in-app purchases), because none of the reusable ones studied solves them
  end to end in Kotlin Multiplatform.
- Templates with an admin dashboard on Firebase, to contrast with M-114.
