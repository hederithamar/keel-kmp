# Who owns each file

A project born from the base pulls in what's new with a merge (`tools/update_base.sh`). So that this almost never
conflicts, every file has an owner. The rule: **what your project adds or chooses goes in a file the base doesn't
ship or doesn't touch again** ([decision 009](decisions/009-project-code-in-its-own-files.md)).

## Yours: the base doesn't ship it

They can't conflict: the base doesn't have these files (or created them once and doesn't edit them again).

| File | What it is for |
| --- | --- |
| `project.properties` | Your optional modules (`extras`) and the modules that go into the app (`app.modules`: your features and the optional modules that contribute to the graph) |
| `project.toml` | Which version of the base you come from and which migrations you already have. The tools write it |
| `README.md` | Your project's. The base's stays as `BASE.md` |
| `LICENSE` | Your project's license: you choose it. The base's stays as `LICENSE-BASE` |
| `apps/app-shared/.../ProjectScreens.kt` | Your screens (`projectScreens`) and their names for analytics (`projectScreenNames`) |
| `gradle/project.versions.toml` | Your libraries: used as `projectLibs.something` in the `build.gradle.kts` files |
| `feature/<yours>/` | Your features (`python3 -I tools/new_feature.py`) |
| `core/<yours>/` | Your shared modules: what several of your features use ([decision 011](decisions/011-the-base-lives-in-foundation.md)) |
| `apps/<yours>-*/`, `iosApp/<Yours>/` | Your other apps, with their `app.properties` (`python3 -I tools/new_app.py`, [decision 012](decisions/012-several-apps-from-the-same-code.md)) |
| `config/texts/project/` | Your texts, your languages and whatever you change about a base text |
| `backend/firebase/rules/90-project.rules` | The rules for your collections |
| `backend/cloudflare/content/` | The files that only some people get ([the content gate](../backend/cloudflare/README.md)) |
| `backend/firebase/rules/91-project-notices.rules` | Your own notice switches in `preferences.notices` (`projectNoticeKeys()`) |
| `config/architecture-debt.json` | Files of yours that already broke an architecture rule when it arrived (`python3 -I tools/architecture.py --start`) |
| `tools/templates/project/` | Your templates for new features |
| `local.properties` | Your keys. It doesn't go into the repository |

## Yours, but the base ships the example

You edit them. The base only changes them when it adds a new key or fixes the example; if it conflicts, you resolve it
and keep your content.

| File | What it is for |
| --- | --- |
| `identity.properties` | Who your app is: name, id, version, colors, site, owner |
| `config/roles.toml` | Your roles and permissions |
| `config/plans.toml` | What your app sells |
| `config/brand.toml` | Your logo |
| `config/combinations.toml` | If you use a set of optional modules that isn't there, add it at the end |
| `backend/cloudflare/wrangler.toml`, `content.toml` | Your content gate: its names, its environments and who gets each content by default |
| `feature/home/` | Home is an example: the normal thing is to replace its content |
| `iosApp/`, `apps/app-android/src/main/AndroidManifest.xml` | Your app's permissions, capabilities and schemes |

## From the base: don't edit it

If you need to change something here, change it in the base and pull it in; if you change it in your project, every
update that touches that file will ask you to resolve the conflict.

| File | What it is |
| --- | --- |
| `foundation/`, `apps/shell`, `extras/`, `build-logic/`, `tools/` | The base's code and tools |
| `feature/startup`, `login`, `register`, `access`, `profile`, `roles` | The base's features. To draw one of its screens your own way, its `…Design` in a feature of yours ([how](recipes.md#a-screen-of-your-own)) |
| `apps/app-shared/.../KeelApp.kt`, `AppScreens.kt`, `AppGraph.kt`, `Actions.kt`, `SideNav.kt` | How the app is put together. Yours comes in through `ProjectScreens.kt` and `project.properties` |
| `apps/app-shared/build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml` | The build. Your modules come in on their own by folder; your libraries, through your catalog |
| `config/texts/*.toml` | The base's texts. To change one, repeat it in `config/texts/project/` |
| `config/setup.toml`, `config/migrations.toml`, `config/detekt/` | What project setup does, the migrations and the code limits |
| `backend/firebase/rules/00…50-*.rules`, `backend/firebase/functions/` | The base's rules and functions |
| `backend/cloudflare/src/`, `publish.py`, `test/` | The content gate |
| `LICENSE-BASE`, `NOTICE` | The base's license and notice: they are kept (in `NOTICE` you add yours at the end) |
| `BASE.md`, `CHANGELOG.md`, `docs/` | The base's documentation. `BASE.md` updates itself on update |

## Generated: not edited or resolved by hand

It comes from your configuration. If it conflicts on update, the tool takes either one and generates it again.

| File | Comes from | With |
| --- | --- | --- |
| `Permissions.kt`, `RoleCatalog.kt`, `31-catalog.rules`, `catalog.json` | `config/roles.toml` | `tools/roles.py` |
| `backend/firebase/firestore.rules` | `backend/firebase/rules/*.rules` | `tools/rules.py` |
| `Texts.kt`, `texts.json`, `locales_config.xml`, `iosApp/Shared/*.lproj` | `config/texts/` | `tools/texts.py` |
| `BrandMarkShapes.kt`, the Android, iOS and desktop icons of every app | `config/brand.toml`, `identity.properties` and each `app.properties` | `tools/brand.py` |
| `KeelPlans.kt`, `plans.json` | `config/plans.toml` | `tools/plans.py` |
| `docs/components/` | Each component's KDoc and signature | `tools/components.py` |
| The catalog snapshots (`foundation/designsystem/src/jvmTest/snapshots`) | Your colors and the components | `KEEL_SNAPSHOTS_RECORD=1 ./gradlew :foundation:designsystem:jvmTest --tests "*CatalogSnapshotTest*"` |

## What doesn't have a seam yet

If your project needs to change any of these, today it means editing a base file (and resolving the conflict if the
base touches it later): a binding of its own in `AppGraph.kt`, a new action in `Actions.kt`, a sidebar entry in
`SideNav.kt`, or the platforms turned on in `gradle.properties` (`keel.target.*`). What a feature contributes to the
app (onboarding steps, slots, initializers, feature flags) doesn't need to touch any of that: it comes in with
`@IntoSet` from your feature.
