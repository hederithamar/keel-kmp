<p align="center">
  <img src="apps/app-desktop/icons/keel.png" alt="Keel logo" width="112"/>
</p>

<h1 align="center">Keel</h1>

<p align="center">
  <b>A Kotlin Multiplatform boilerplate that keeps updating after you start.</b><br/>
  One command creates an app for Android, iOS and desktop with sign-in, onboarding, profile,<br/>
  roles, a Firebase backend and its tests already connected.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Multiplatform"/>
  <img src="https://img.shields.io/badge/Compose-Multiplatform-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Compose Multiplatform"/>
  <img src="https://img.shields.io/badge/Android-7%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 7 or later"/>
  <img src="https://img.shields.io/badge/iOS-000000?style=for-the-badge&logo=apple&logoColor=white" alt="iOS"/>
  <img src="https://img.shields.io/badge/Desktop-JVM-5382A1?style=for-the-badge&logo=openjdk&logoColor=white" alt="Desktop"/>
  <img src="https://img.shields.io/badge/License-Apache--2.0-8AB4FF?style=for-the-badge" alt="Apache-2.0 license"/>
</p>

<p align="center">
  <a href="#get-started-in-three-steps">Get started</a> ·
  <a href="#whats-inside">What's inside</a> ·
  <a href="#how-its-built">Architecture</a> ·
  <a href="docs/recipes.md">Recipes</a> ·
  <a href="docs/components/README.md">Components</a> ·
  <a href="CHANGELOG.md">Changelog</a>
</p>

<p align="center">
  <img src="docs/assets/sign-in.png" alt="Sign-in screen" width="200"/>
  <img src="docs/assets/home.png" alt="Server-driven home" width="200"/>
  <img src="docs/assets/profile.png" alt="Profile" width="200"/>
  <img src="docs/assets/roles.png" alt="My roles" width="200"/>
</p>

<p align="center"><sub>Sign-in · Home · Profile · My roles. This is the base untouched: neutral on purpose, each project brings its own brand.</sub></p>

```bash
python3 -I tools/new_project.py ~/projects/my-app --name "My App" --id com.mycompany.myapp
```

**Why not just copy a template?** A template is a photo: from the first day, your project and the template drift apart.
A project created with Keel keeps it as a remote, so `tools/update_base.sh` brings each new version and the migrations
move or rename what changed. Your code stays in [its own files](docs/ownership.md).

> **Status: 0.2.0, an early version.** It builds for Android, iOS and desktop and opens against a fake backend with
> nothing to configure. **Already in use:** Keel was extracted from ID7, an app on Google Play that now runs on this
> base, with its own Firebase projects for development and production. The rules and functions Keel ships are tested in
> the emulator. What each version brings is in the [changelog](CHANGELOG.md); what is pending, under
> [What's missing](#whats-missing).

## Get started in three steps

**1. Check your setup** (JDK 21, Android SDK, Xcode, Python). It changes nothing; it only tells you what is missing:

```bash
tools/doctor.sh
```

**2. Try it as it is.** Without a `local.properties` file it runs against a fake backend: sign in with the demo
account shown on the sign-in screen.

| Platform | Command |
| --- | --- |
| 🤖 Android | `./gradlew :apps:app-android:installDebug` |
| 🍎 iOS (with a simulator booted) | `tools/ios.sh run` |
| 🖥️ Desktop | `./gradlew -Pkeel.target.desktop=true :apps:app-desktop:run` |

**3. Create your project.** It lands in its own folder, with your name, your id and the base as a remote to pull
new versions from:

```bash
python3 -I tools/new_project.py ~/projects/my-app --name "My App" --id com.mycompany.myapp
```

To connect your own backend, copy [`local.properties.example`](local.properties.example) to `local.properties` and
fill in the keys.

## What's inside

| | | |
| --- | --- | --- |
| 🔐 **Full access flow**<br/>Startup, sign-in, sign-up, onboarding, privacy notice and account deletion. | 👤 **Profile**<br/>Appearance, animations, language and a debug panel in test builds. | 🧩 **Server-driven home**<br/>Screens that change often arrive as data, without shipping a new app. |
| 🏢 **Layered roles**<br/>Organization → branch → group. Granted with a code; the server rules decide. | 🌎 **Several languages**<br/>English and Spanish out of the box. No user-facing text lives in the code. | 🎨 **Your brand in one file**<br/>Two colors and a logo: the icons for all three platforms come from there. |
| ☁️ **Backend included**<br/>Firestore rules and Cloud Functions, with their tests on the emulator. | 🔌 **Runs without a backend**<br/>Every provider has a do-nothing version: the app opens with no credentials. | 📦 **Optional modules, off**<br/>Branches, payments, local database and drawing: turned on only if you use them. |
| 🚦 **Feature flags**<br/>Turn features on or off from the code, the server or the debug panel. | ✅ **One command checks it all**<br/>`tools/verify.sh`: generators, backend, tests and all three builds. | 🔄 **It keeps up**<br/>Your project pulls each version of the base and migrations move what is yours. |

<details>
<summary><b>What lives in each folder</b></summary>

| Folder | What it holds |
| --- | --- |
| `apps/shell` | `AppShell`: navigation, session, startup, sign-in, sign-up, onboarding and profile, already wired. |
| `apps/app-*` | The app: the shell plus a home (`app-shared`) and its Android and desktop entry points. In a project this is **its** app: that is where it plugs in its features. |
| `iosApp` | The iOS entry point: the Xcode project is generated by `tools/ios.sh`. |
| `feature/*` | The features of the base: startup, sign-in, sign-up, access and onboarding, home, profile and **My roles** (`roles`). Each one split in `api` (its route and contracts) and `impl`. |
| `foundation/*` | Design system, network, data, authentication, server-driven screens (`sdui`, `dashboard`), notifications, analytics, moderation, audio, scanner and sharing. Roles and permissions live in `foundation/domain`. |
| `core/*` | Empty in the base: your project's shared modules go here ([decision 011](docs/decisions/011-the-base-lives-in-foundation.md)). |
| `extras/*` | Optional modules, off by default: branches (`branches`), drawing, payments (`purchases` and `revenuecat`) and a local database (`database`) ([how to turn them on](extras/README.md)). |
| `backend/firebase` | The backend: Firestore rules in parts, Cloud Functions and their tests ([its README](backend/firebase/README.md)). |
| `config/` | What is declared once and spread everywhere: roles (`roles.toml`), texts, plans, brand, project setup and migrations. |
| `identity.properties` | The identity of the project: name, id, version, brand colors, website (and, optionally, where the privacy policy lives in it and the site the content comes from), contact, data controller and time zone. |
| `build-logic` | The `keel.*` plugins that configure each kind of module and enforce the dependency rules. |
| `tools/` | Project setup, the generators and `verify.sh`. |

</details>

## How it's built

```mermaid
flowchart TD
    AND["apps/app-android"] --> SH
    IOS["iosApp"] --> SH
    DESK["apps/app-desktop"] --> SH
    SH["apps/app-shared<br/>your app: plug your features in here"] --> SHELL["apps/shell<br/>AppShell: navigation and session"]
    SH --> IMPL
    SH -. "if you turn them on" .-> EXT["extras/*<br/>branches · payments · database · drawing"]
    SHELL --> IMPL["feature/*/impl<br/>screens and ViewModels"]
    IMPL --> API["feature/*/api<br/>routes and contracts"]
    IMPL --> CORE["foundation/*<br/>design · network · data · auth · roles"]
    SHELL --> CORE
    EXT --> CORE
    CORE -. "rules and functions" .-> BACK[("backend/firebase")]
```

- `feature:*:impl` depends on `foundation:*` and on `api`, **never on another `impl`**. The build enforces it.
- A feature's exits are callbacks; each app decides where they lead (`apps/app-shared/.../Actions.kt`).
- Navigation is Navigation 3: the back stack is a list of routes moved by the `Navigator` (`foundation:navigation`). A
  route is a `@Serializable data object` (or `data class`) implementing `NavKey`; each feature registers its screen
  with `fun NavScreens.xScreen(...) { screen<XRoute> { … } }`, which also records how the route is saved, on iOS
  and desktop too. A feature never receives the `Navigator`.
- Dependency injection with Metro: whatever is missing fails at compile time. What a feature contributes to the app
  (onboarding steps, slots, initializers) comes in with `@IntoSet`, without editing the base.
- Modules are discovered by folder (`settings.gradle.kts`): adding `feature/<name>/{api,impl}` or
  `apps/<name>-{shared,android,desktop}` is enough for them to join the build.
- **One external provider, one module.** The Firebase SDK, RevenueCat's, or whichever comes next is imported in a
  single module, behind an interface of our own, with a do-nothing version for when its credential is missing: that
  is why the app runs without `local.properties`. Detekt enforces it (`ProviderSdkOutsideItsModule`).
- **Every feature ships with one test per flow**, and a project born from the base inherits them
  ([Tests](docs/testing.md)).

## Make it yours

A project **renames nothing**: what identifies it comes from its configuration, which is why pulling new versions of
the base does not conflict. Each topic, in detail:

<details>
<summary><b>🪪 Identity, in a single file</b></summary>

[`identity.properties`](identity.properties) says who the app is: name, id (Android package, iOS and Mac bundle,
scheme of its links), its version (`app.version`, one for all three platforms), the website, the contact email, who
is responsible for the data and the time zone. The build spreads it: Android and desktop read it when packaging and
the code receives it as `AppIdentity` (`foundation:common`). No text in the base has the name typed by hand. Credentials
do not go there: they go in `local.properties`.

On iOS it arrives through `./gradlew syncIosVersion` (run by `tools/ios.sh`), which writes
`iosApp/Identity.xcconfig`.

</details>

<details>
<summary><b>🎨 Each project brings its brand</b></summary>

Keel looks neutral on purpose: graphite, greys, a single accent, a sans-serif typeface and a logo made of blocks. It
is a shell; the design is defined by whoever uses it, in these places:

| What | Where | After changing it |
| --- | --- | --- |
| The two brand colors | `brand.color` and `brand.accent` in [`identity.properties`](identity.properties) | `python3 -I tools/brand.py` (for the desktop icon) |
| The logo | [`config/brand.toml`](config/brand.toml): its shapes, in SVG `path` syntax, and optionally a loading comet | `python3 -I tools/brand.py` |
| Every color by role, the shapes, the typefaces and the sign-in artwork | an `AppLook` in a feature of yours ([how](docs/recipes.md#the-look-of-your-app)) | nothing |
| A whole screen (sign-in, onboarding, profile…), drawn by you | its `…Design` in a feature of yours ([how](docs/recipes.md#a-screen-of-your-own)) | nothing |

`tools/brand.py` spreads the logo to the app (startup, sign-in and sidebar), to the five Android icons, to the iOS
icon and launch screen and to the desktop icon (the iOS and desktop images, on macOS only). The tests in
`foundation:designsystem` check that the colors have enough contrast.

</details>

<details>
<summary><b>🌎 Texts, in several languages</b></summary>

No user-facing text is written in the code: they come from [`config/texts`](config/texts), one file per section,
each text in its languages. The base ships in **English** (the fallback language) and **Spanish**.

```toml
# config/texts/login.toml
title = { en = "Good to see you", es = "Qué bueno verte" }
```

```bash
python3 -I tools/texts.py
```

That generates `Texts` (`foundation:common`), and in the code you write `Texts.Login.title`: a plain `String`, read in the
current language, that works the same in a screen, a ViewModel, a repository or a test. Placeholders (`{name}`)
become parameters and texts with a number (`one`/`other`) take the count. The same source produces what iOS says on
behalf of the app (`InfoPlist.strings`) and the Android language list, with which the person picks the app language
in the phone settings. The full format is described at the top of `tools/texts.py`.

The app follows the phone's language (`AppLanguage`); if it does not have it, it speaks English.
`python3 -I tools/texts.py --check` (part of `verify.sh`) fails if a translation is missing, if placeholders do
not match across languages or if a text was left written in the code.

**Yours go in [`config/texts/project`](config/texts/project/README.md)**, which the base does not touch: new
texts, a different wording for one of the base's, or another language. Role names are translated in
`config/roles.toml`.

The person can also choose it under **Profile › Language** (the phone's, or one of those the app ships with): it is
saved on the phone and the app redraws from the start in the new language. Each language states its own name in
`common.languageName`.

**Server notices** (Cloud Functions) come from `config/texts/push.toml`: the phone tells the server its language
when it registers for notifications and the server writes to each phone in its own.

What does not follow the language yet: server-driven screens arrive however the server writes them.

</details>

<details>
<summary><b>🏢 Roles: organization → branch → group</b></summary>

An **organization** has **branches** and a branch has **groups**. Each role is granted at one of those levels and
applies from there down: whoever owns the organization can do their part in all of its branches.

[`config/roles.toml`](config/roles.toml) is the single source: the permissions and the starter roles (owner, staff,
group lead and customer). To change them or add one, edit that file and run:

```bash
python3 -I tools/roles.py
```

That regenerates `Permissions.kt` and `RoleCatalog.kt` in `foundation/domain`, the server rules
(`backend/firebase/rules/31-catalog.rules`) and the Cloud Functions catalog; `python3 -I tools/roles.py --check`
warns if they are out of step. The code always asks about the permission, never about the role:
`roles.can(Permissions.NOTICE_PUBLISH, organization, branch, group)`.

**The server rules are the ones that decide**; the app only shows or hides. A role is granted with a code, on its
own (the ones the catalog allows) or by requesting it for approval: the details are in
[the backend README](backend/firebase/README.md). With Firebase connected, the app reads the person's roles
(`FirestoreRolesRepository`).

**Profile › My roles** (`feature/roles`) is the screen: what you have and what it allows, redeeming a code and, if
one of your roles lets you grant others, creating a code for someone (shared through the share sheet), changing
someone's role and removing whoever no longer belongs. The places it offers come from what exists: the branches of
your organization, the groups of your branch. It also works the other way around: whoever chose a branch requests there
the roles the catalog marks as `requestable` (today, staff), with a note, sees how it goes and can withdraw it; whoever can
give that role sees the request in the same screen and approves or rejects it. To request again there is a wait
(`[requests]` in `config/roles.toml`). Choosing a branch comes with the optional module
[`branches`](extras/branches/README.md). Everything goes through `RoleGrants` (`foundation/domain`):
`FirestoreRoleGrants` with a backend, and with the fake backend an in-memory demo (`DemoRoles`: the demo account owns
a sample organization) to try the screen without connecting anything. An app that does not grant roles removes
`rolesScreen` and `onOpenRoles` from `KeelApp.kt` and the row disappears from Profile.

**An organization is never left without an owner.** "Owner" comes with `handover = true`: whoever holds it can only
leave it if someone else is also an owner there. To hand it over, they grant "owner" to that person with a code
(who becomes a co-owner) and only then can leave. The rules enforce it; whoever operates the app can always remove
it. The exception is deleting the account, which is never conditioned: if the only owner deletes theirs, whoever
operates the app assigns a new owner.

</details>

<details>
<summary><b>🚀 Starting a project: what the setup does and who owns each file</b></summary>

```bash
python3 -I tools/new_project.py ~/projects/my-app --name "My App" --id com.mycompany.myapp
```

It copies the base to that folder with its history, leaves it as the `base` remote, writes your identity, gives you
your own `README.md` (the base's stays as `BASE.md`), spreads the logo and records in `project.toml` which version
of the base you were born from. It also takes `--tagline`, `--color`, `--accent`, `--site`, `--email`,
`--owner`, `--address`, `--utc` and `--extras` (the [optional modules](extras/README.md) it uses: they are
left turned on and wired to the app); whatever you do not pass keeps the sample value. What it asks, what it moves
and what it leaves behind is declared in [`config/setup.toml`](config/setup.toml): if your project is a base for
others, change it there. The sign-in tagline (`--tagline`) is saved in `config/texts/project/brand.toml`, where you
translate it later. When it finishes it tells you what comes next. It uploads nothing anywhere.

A project **renames nothing**: the modules are called `apps/app-*` and the base code lives in `dev.keel`; what
identifies your app (name, id, colors, logo) comes from your configuration. That way pulling new versions of the
base does not conflict.

| Yours: edit it | The base's: do not edit it |
| --- | --- |
| `identity.properties`, `config/roles.toml`, `config/plans.toml`, `config/brand.toml`, `local.properties` | `foundation/*`, `apps/shell`, `build-logic`, `tools/` |
| `project.properties` (your optional modules and the modules that join the app), `README.md` | `gradle.properties`, `gradle/libs.versions.toml`, `settings.gradle.kts` |
| `apps/app-shared/.../ProjectScreens.kt` (your screens), `gradle/project.versions.toml` (your libraries) | `KeelApp.kt`, `AppScreens.kt`, `AppGraph.kt` |
| `config/texts/project/*.toml` (your texts and languages), `project.toml` (written by the tools) | `config/migrations.toml`, `config/setup.toml`, `CHANGELOG.md`, `BASE.md` |
| `feature/<yours>/{api,impl}`, your rules in `backend/firebase/rules/90-project.rules` | the features of the base and everything generated (role catalog, assembled rules, icons) |

The full table, with what happens to each file on update: [Who owns each file](docs/ownership.md).

If you need to change something in the base, change it in the base and pull it: that way all your projects get it.

</details>

<details>
<summary><b>📱 Another app from the same code</b></summary>

```bash
python3 -I tools/new_app.py shop --name "Shop" --id com.example.shop --color "#3A2D6B"
```

Another app in the stores, with its own name, id, colors and features, that shares the accounts, the server and the
version. It copies the base's app to `apps/shop-*` (and an iOS target, `Shop`, in the same Xcode project); what sets
it apart goes in `apps/shop-shared/app.properties`. [The recipe](docs/recipes.md#another-app-from-the-same-code).

</details>

<details>
<summary><b>🧱 A new feature</b></summary>

```bash
python3 -I tools/new_feature.py orders --title "Orders" --title-es "Pedidos"
```

What it creates comes from templates you can change: copy `tools/templates/feature` to
`tools/templates/project/feature` and edit the copy ([how they are written](tools/templates/feature/README.md)).
With `--dry-run` it only says what it would create.

It creates `feature/orders/{api,impl}` ready to compile: its route, its screen, its ViewModel, its texts (among
your project's) and its test. It does not wire it to the app: when it finishes it tells you the three lines that
are missing, in files that are yours (`project.properties` and `ProjectScreens.kt`).

</details>

<details>
<summary><b>⬇️ Pulling new versions of the base</b></summary>

```bash
tools/update_base.sh v0.2.0
```

It fetches that tagged version from the `base` remote and merges it. Generated files are regenerated from your
configuration; if something of yours conflicts (`identity.properties`, `config/*.toml`, `apps/app-*`), it leaves it
for you to resolve.

What each version brings and what it asks of you is in [`CHANGELOG.md`](CHANGELOG.md). When the base moves or
renames something it declares it as a **migration** in [`config/migrations.toml`](config/migrations.toml): on
update, the tool moves what is yours the same way the base did before merging (so you do not lose what you had
changed there), tells you what must be done by hand and records in `project.toml` which version you are on and
which migrations you already have.

The version of **your app** is yours (`app.version` in `identity.properties`) and has nothing to do with the
base's.

</details>

<details>
<summary><b>💾 What is stored on the phone, across versions</b></summary>

If you change the shape of something the app stores on the phone (a key that is renamed, a value that changes
format), whoever updates still has the old one. That is solved with a `StoreMigration` (`foundation/domain`), contributed
to the graph with `@Provides @IntoSet`: they run once per phone, in order and before anyone reads what is stored.
The base uses slots 1 to 999 and your project 1000 and up, so they never clash.

</details>

## Verify

```bash
tools/verify.sh
```

It runs everything the base demands: the role catalog, the rules and the logo up to date, the backend tests (the
rules, on the Firebase emulator), the code limits (detekt), every test of the app and of the optional modules, and
the Android, iOS and desktop builds: the app and, on top of that, each module on its own.

GitHub runs it on Linux on every push and PR (`verify.yml`), without iOS and without comparing the catalog snapshots:
a macOS machine costs much more. So, **before pushing or tagging, run `tools/verify.sh` on a Mac**; for a version,
also `python3 -I tools/test_setup.py --thorough` and the end-to-end flows (`tools/e2e.sh`). The other workflows
(iOS, end-to-end, creating a project) only run by hand from Actions.

## More documentation

| | |
| --- | --- |
| 📖 [Recipes](docs/recipes.md) | How to add a feature, a profile option, a flag, a component, an optional module, a provider or a role. |
| 🧪 [Tests](docs/testing.md) | What is tested, how to run each thing and when something counts as done. |
| 🩺 [Troubleshooting](docs/troubleshooting.md) | What usually fails and how to debug Kotlin on iOS. |
| 🧩 [Components](docs/components/README.md) | One page per design-system component, built from the code. |
| 🧭 [Decisions](docs/decisions/README.md) | Why the base is the way it is. |
| 🗂️ [Who owns each file](docs/ownership.md) | What belongs to the project, what to the base and what is generated. |
| 💡 [Improvements](docs/improvements.md) | What was studied in other projects and where each idea stands. |

## What's missing

- **Roles, next**: opening organizations, branches and groups from the app (today they are created in the Firebase
  console) and renewing roles that expire.
- **Backend, next**: testing the rules and functions exactly as Keel ships them against a real Firebase project (ID7
  deploys its own version of them; these, emulator only), what Hosting publishes (screens, configuration, branch
  directory) and a guard for deploying per environment.
- **General features**: notices, search.
- **Continuous integration, next**: `verify.yml` passed in full on GitHub on December 17, 2026, before 0.2.0; the
  code added since has yet to run there. The version chain and the monthly audit have not completed a run yet.
- **End-to-end tests on iOS** (the flows in `.maestro/` run on Android).

## License

[Apache-2.0](LICENSE): you may use Keel, change it and publish apps built with it, commercial and closed ones
included, as long as you keep the license notice ([`NOTICE`](NOTICE)). It was chosen for that and because it comes
with an explicit patent grant; almost every dependency of the base uses the same one
(`python3 -I tools/licenses.py` lists them).

What you add in your project is yours and carries the license you choose: the setup leaves the base's in
`LICENSE-BASE` and gives you none.
