# Recipes

How to do each thing in the base, step by step. They work the same for a person as for a coding assistant: each one
says which files you touch and how to know it worked. When you finish any of them, run `tools/verify.sh`.

## A new feature

1. `python3 -I tools/new_feature.py orders --title "Orders" --title-es "Pedidos"` (with `--dry-run` it only says what
   it would create). It comes from the templates in `tools/templates/feature/`; your project's own go in
   `tools/templates/project/feature/`.
2. Wire it up with the three lines it prints when it finishes, in files that belong to your project: its modules in
   `app.modules` of `project.properties`, and `ordersScreen(...)` and its name in
   `apps/app-shared/.../ProjectScreens.kt`. (In the base itself: `build.gradle.kts`, `KeelApp.kt` and `AppScreens.kt`.)
3. It worked if `./gradlew :feature:orders:impl:jvmTest` passes and the screen opens in the app.

A feature never depends on another feature's `impl`: you navigate to the route in its `api`, and what comes out are
callbacks.

## A profile option

1. A class that implements `OnboardingStep` with `@ContributesIntoSet(AppScope::class, binding = binding<OnboardingStep>())`.
   Full example: `feature/profile/impl/.../theme/ThemeStep.kt`.
2. `profileShortcut()` gives its title and current value; `order` places it; `isDone` is `true` if it does not belong in
   the welcome flow.
3. It worked if it shows up in Profile and, when you change it, its value updates when you come back.

## A feature flag

1. Declare the `FeatureFlag` where the thing it turns on lives: `val Orders = FeatureFlag("orders.new", "New orders", default = false)`.
2. Contribute it to the graph: `@Provides @IntoSet fun ordersFlag(): FeatureFlag = Orders` in an
   `@ContributesTo(AppScope::class)` interface (example: `FlagBindings` in `foundation/data/.../SettingsFeatureFlags.kt`).
3. Read it with `featureFlags.isOn(Orders)`; in Compose, observe `featureFlags.overrides` so it is read again.
4. It worked if it shows up in Profile › Debug and changing it there changes the app. In a store build its `default`
   applies.

**Turning it off or on for everyone without releasing a version:** in the Firebase console, document `config/flags`,
a field named with the flag's id and `true` or `false` (`orders.new: true`). The app reads it on startup and stores it;
it takes effect from the next read, and also offline. Removing the field puts it back to its `default`. Only whoever
operates the app can write it (`admins/{uid}`). Profile › Debug shows which flags the server decides.

Order of precedence: what was changed in Debug (test builds only) › the server › the `default` in the code. To read
them from another service (Remote Config, LaunchDarkly): another implementation of `RemoteFlags` in the graph, in its
own module.

## Only for some people

To show something to a team before opening it to everyone, without releasing a version:

1. **The list:** a document `viewerLists/team` (`name`), and one per person, `viewers/{uid}` (`uid`, `name`, `lists: ["team"]`).
2. **What it is for:** `sections/{key with ~}` with `openTo: ["team"]`. The key is the action (`screen/gifts` goes in
   `sections/screen~gifts`); `hidden` says whether everyone else does not see it or sees it with a lock.
3. Every document also says who wrote it and when (`by`, `at` with the server's time; `byName` in the first two). Only whoever
   operates the app can write them (`backend/firebase/rules/60-sections.rules`), from the Firebase console or from a screen of
   your project; after saving there, `AppLocksSync.refresh()` shows it right away. The base does not bring that screen.
4. It worked if whoever is on the list sees it when opening the app (or within 10 minutes) and everyone else does not.
   `ReservedSectionTest` goes through it.

Each person only reads which lists they are on. Whoever operates the app has to be on the list too to see it. Removing a list
does not open anything: everyone sees its things as `hidden` says. An item for a list has no end date, because it would open
to everyone. And **it does not protect data**: it is what the app shows; what is published on Hosting stays public.

## A design system component

1. Create it in `foundation/designsystem/.../component/` as `KeelSomething`, with the theme's colors and sizes (`KeelTheme`, `Spacing`).
2. Add its sample to `KeelCatalog` (`foundation/designsystem/.../catalog/KeelCatalog.kt`).
3. Record its snapshot: `KEEL_SNAPSHOTS_RECORD=1 ./gradlew :foundation:designsystem:jvmTest --tests "*CatalogSnapshotTest*"`,
   and **look at the images** in `foundation/designsystem/src/jvmTest/snapshots` before saving them to git.
4. If it replaces a Material one, add it to `MaterialOutsideDesignSystem` in `config/detekt/detekt.yml`.

## A section type of your own (server-built screens)

The server arranges screens with the base's sections (`foundation:sdui`). When you need one the base doesn't have:

1. Write its class in one of your modules: `@Serializable @SerialName("my_type") data class MySection(override val id: String, ...) : HomeSection`.
   The `@SerialName` is the `"type"` the server sends; once published, don't change it.
2. Next to it, a `SectionKind<MySection>` that draws it (`Content`) and, if you want, its loading shape (`Skeleton`),
   contributed with `@ContributesIntoSet(AppScope::class, binding = binding<SectionKind<*>>())`.
3. In the same class, `without(section, hidden)`: your section without what opens something hidden, piece by piece, or null if
   nothing is left (`section.takeUnless { hidden.covers(it.action) }` when it is a single thing; `hidden.keep(items, …)` for a list).
4. A test that reads your JSON with `SduiParsing.parseSections` after `SectionKinds.install(listOf(MySectionKind))`.

Apps that don't have it installed skip that section, like any type they don't know. A name the base already uses is
ignored: the base's wins.

To draw one of the **base's** types your own way (the same JSON, your pieces), write a
`SectionStyle<ArticleCarouselSection>` instead and contribute it with `binding<SectionStyle<*>>()`: its `Content`
gets `base`, the base's drawing, for whatever you don't change (`if (section.layout != "mine") return base(modifier)`).

## The look of your app

Contribute an `AppLook` from a feature of yours (one per app) and every screen follows it, the base's too: startup, sign-in,
sign-up, onboarding and profile. What it doesn't say stays as the base has it.

```kotlin
@Provides @IntoSet
fun look(): AppLook = ShopLook

internal object ShopLook : AppLook {
    override val theme = KeelThemeSpec(
        light = KeelColors.Light.copy(actionPrimary = ColorValue(0xFF1E6B43)),
        dark = KeelColors.Dark.copy(actionPrimary = ColorValue(0xFF8FD0A8)),
        shapes = ShapeTokens(medium = 20),
    )

    @Composable
    override fun type(): KeelType {
        val titles = rememberShopSerif() // your fonts, in your feature's composeResources/font
        val text = rememberShopSans()
        return remember(titles, text) { keelType(titles, text, reading = titles) }
    }

    override val backdrop = ShopBackdrop // an AppBackdrop: your drawing behind the sign-in message
}
```

1. Leave `brand` as `brand.color` of `identity.properties`: the system paints that color before the app opens, and the startup
   screen goes on from it.
2. For other sizes, copy what `keelType` returns: `type.copy(scale = type.scale.copy(bodyLarge = …))`.
3. Check the contrast of your colors in light and in dark (4.5:1 for text), as `ThemeTokensTest` does with the base's.

## A screen of your own

When colors and typefaces are not enough, draw the whole screen. What a base screen does (the session, the checks, the server,
Google and Apple) stays in the base; you get what there is to show (`…State`) and what the person can do (`…Actions`), and draw it
with your own pieces. Contribute its design from a feature of yours and it takes the place of the base's:

```kotlin
@Provides @IntoSet
fun login(): ScreenDesign = LoginDesign { state, actions -> ShopLogin(state, actions) }

@Composable
internal fun ShopLogin(state: LoginState, actions: LoginActions) {
    ShopPage {
        ShopField(state.email, actions.onEmail, Modifier.testTag(LoginTags.EMAIL), wrong = state.emailInvalid)
        ShopField(state.password, actions.onPassword, Modifier.testTag(LoginTags.PASSWORD), wrong = state.passwordEmpty, hidden = true)
        ShopButton(Texts.Login.submit, actions.onSubmit, Modifier.testTag(LoginTags.ENTER), busy = state.signingInWith != null)
        actions.onGoogle?.let { GoogleSignInButton(onClick = it) }
        actions.onApple?.let { AppleSignInButton(onClick = it) }
        state.message?.let { ShopNotice(it, onClose = actions.onMessageShown) }
    }
}
```

The function returns **`ScreenDesign`**, not `LoginDesign`: that is what the shell collects (`tools/architecture.py` says so if
you forget). One per screen, and each is separate: replace only the ones you want.

| Design | What it draws | Module |
| --- | --- | --- |
| `StartupDesign` | Startup, and the waits with the brand (preparing onboarding, deleting the account) | `feature.startup.api` |
| `LoginDesign`, `RegisterDesign` | Sign-in and sign-up | `feature.login.api`, `feature.register.api` |
| `OnboardingDesign` | What goes around every onboarding step: progress, back, skip | `feature.access.api` |
| `WelcomeDesign`, `PrivacyDesign`, `VerifyEmailDesign`, `OnboardingSummaryDesign` | The base's steps and "All set" | `feature.access.api` |
| `AccessCodeDesign`, `VerifyToPublishDesign` | The code of a closed app, and "Confirm your email to publish" | `feature.access.api` |
| `ProfileDesign`, `GuestProfileDesign`, `ProfilePromptDesign` | Profile with a session, without one, and what it asks on top (name, deleting the account) | `feature.profile.api` |
| `ChoiceDesign` | Choosing appearance, animations or language | `feature.profile.api` |
| `SavedDesign`, `WhatsNewDesign`, `HiddenContentDesign` | Those Profile screens | `feature.profile.api` |
| `RolesDesign` | My roles | `feature.roles.api` |
| `NoticesDesign` | Choosing which notices to receive | `foundation.notifications` |
| `BranchDesign` | Picking their branch, if you turned that module on | `extras.branches` |

1. An action that is null is not offered: don't draw its button.
2. Keep the ids (`LoginTags`, `RegisterTags`, `RolesTags`, `ProfileOption.id`): the tests find things through them, in your project
   too.
3. Google and Apple have rules for their buttons: use the ones in `foundation:auth` (`GoogleSignInButton`,
   `AppleSignInButton`). Keep the link to the privacy notice in view too (`PrivacyLink`, or yours to `PrivacyPolicy.URL`).
4. A screen takes the whole window, behind the system bars and the keyboard: leave them room (`safeDrawingPadding()`), and
   `LightStatusBarIcons` if the top is dark. A step goes inside what `OnboardingDesign` draws: call `step(modifier)` once.
5. What cannot be undone happens when you call its action: in My roles, leaving, removing, cancelling, withdrawing a request and
   rejecting someone's ask first in the base's screen, and yours has to do it too.
6. With a `ProfileDesign`, Profile is no longer assembled by the server (`screens/perfil.json`): the order is yours, and the options
   are the same ones. The sign-in campaigns (`config/auth.json`) are drawn by the base's sign-in only.
7. A step of yours that wants the progress and "skip" inside its own page reads them from `LocalStepControls`.

`OwnScreensTest` (`apps/app-desktop/src/test`) goes through the whole app with other screens: it is a complete example. Home and the
server's screens are not replaced like this: home is already yours, and the sections have their `SectionStyle`
([decision 014](decisions/014-screens-can-be-replaced.md)).

## Color families of your own

The base's rows, tiles, buttons and covers take a `ColorFamily` (its colors, its tile, its cover band). To give your
sections their own:

1. Define them with `ColorFamily(key, deep, bright, glow, …)`, or implement `ColorFamily` to draw your own tile
   (`Tile`) and cover band (`hasBand`, `drawBand`).
2. An `Initializer` of yours calls `ColorFamilies.install { key, format -> … }` when the app opens: return yours by
   key (a course id, "orders"), or `null` to leave it to the base. Returning one for a base key ("slate", "teal"…)
   dresses the base's pieces that use it.
3. In tests, `ColorFamilies.reset()` after each one.

Group badges work the same way: a `GroupBadge` (`has`, `Badge`, optionally a smaller `Mark`) installed with
`GroupBadges.install(...)` from an initializer; a tile whose `badge` it has shows it in `circles` and `apps` instead of
its logo or icon. In tests, `GroupBadges.install(null)` after each one.

## An optional module (`extras/`)

1. Folder `extras/<name>/` with `build.gradle.kts` (plugin `keel.kmp.library` or `keel.kmp.compose`) and package
   `dev.keel.extras.<name>`. It depends only on `foundation/` and other optional modules.
2. Its `README.md`, its tests, its row in the table in [`extras/README.md`](../extras/README.md) and its
   `[optional.<name>]` in `config/combinations.toml`, with a set that tests it.
3. It worked if `./gradlew -Pkeel.extras=<name> :extras:<name>:jvmTest` passes and the base still builds without it.

What goes in `extras/` is general-purpose code the shell does not need; in `foundation/`, what sign-in, profile, home or
roles need.

## Connect a provider (analytics, payments, maps, whatever)

1. The **own interface** in `foundation/domain` (or in the topic's `foundation` module), in the app's words, not the provider's.
2. A **fake or empty** implementation in `foundation/data` (or next to the interface), which is the one used when nothing is
   configured: the app has to open and be testable without anyone's accounts.
3. The real implementation in its own module, and the provider's SDK **only there**: add it to
   `ProviderSdkOutsideItsModule` in `config/detekt/detekt.yml` so the build guards it.
4. One or the other is chosen in a `@Provides` depending on the configuration (like `provideRoleGrants` in `DataBindings.kt`).
5. Its keys go in `local.properties` (never in git) and its example name in `local.properties.example`.

## A new role

1. Add it in `config/roles.toml`: scope, who grants it, who revokes it, permissions and what the app says it allows.
   A role for the whole app, not for a place (a moderator, a reviewer of all the content), has `scope = "app"`: it
   lives in `app/all/roles` and counts everywhere.
2. `python3 -I tools/roles.py` regenerates the app's catalog, the rules' catalog and the server functions' catalog.
3. In code, ask about the **permission** (`roles.can("notice.publish", branch = id)`), never about the role's name.
4. It worked if `backend/firebase/tests/run.sh roles` passes and it shows up in My roles › Grant a role for whoever
   grants it.

## Something else the app stores about a person

What is stored about someone has to be **deletable** and **exportable**: add it to `deleteAccount()` and
`exportData()` in `foundation/data/.../FirestoreAccess.kt` (the `SUBCOLLECTIONS` and `OWNED` lists), and in the rules, so the
person can read and delete it. If it lives only on the phone, its key carries the account id (`something.{uid}`): that
way `forgetAccount` deletes it and the export includes it.

## Another destination for errors (Sentry, Bugsnag, your own)

The app reports through `CrashReporter` (`foundation/domain`): breadcrumbs (`log`), caught errors (`record`) and context data
(`setKey`). The base sends it to Crashlytics on Android and iOS if there is Firebase, and to the log if not. To add
another destination:

1. A module of yours (an optional module in `extras/` or a module of your project) with the provider's SDK and a class
   that implements `CrashReporter`. Without its key, it does nothing.
2. Contribute it to the graph: `@Provides @IntoSet fun sentry(): CrashReporter = SentryReporter()` in an
   `@ContributesTo(AppScope::class)` interface, and name the module in `app.modules` of `project.properties`.
3. Register the SDK in `ProviderSdkOutsideItsModule` (`config/detekt/detekt.yml`).

The app sends it the same as the platform one; if your destination fails, the others still receive it. Never send the
person's data (email, uid, what they typed). Unexpected crashes are captured by each provider's SDK when it starts.

For the person to **report a problem**, the base has Profile › Help, which opens the contact email from
`identity.properties`; a form of your own goes in as a feature of your project.

## Simulate something in a test build

To test **without a server** a build that does have keys: Profile › Debug › "Demo backend". It takes effect when you
close and reopen the app (the whole graph is built at startup) and it signs you out, because the server's session does
not work in the demo one, nor the other way around. A store build never reads it.

A field in `DebugOverrides` (`foundation/common`), whoever reads it in its repository, and its row in `Simulations()` of
`feature/profile/impl/.../debug/DebugStep.kt`. If the automated tests want it too, a `keel.debug.*` argument in
`DebugLogin.request`.

## Suggest where to start at the end of onboarding

"All set" shows "How it turned out" (what each step chose). To suggest where to start instead, contribute a
`StartSuggestions` (`foundation:onboarding`) with `@ContributesIntoSet(AppScope::class, binding = binding<StartSuggestions>())`:

- `lines(vars, exploring)` builds the rows from the screen variables (`ScreenVariables`, the same ones home uses); it
  is called again as they load, and what has not loaded yet is simply left out.
- `title(exploring)` names the list; `welcome` and `exploringNote` are for someone just looking around (no branch).
- A tapped row enters the app and then opens its `action` (`accessScreen(onOpenAction = …)`, wired in `AppShell`).

## Another app from the same code

For an app with its own name, id, colors and features that shares the accounts, the server and the version:

1. `python3 -I tools/new_app.py shop --name "Shop" --id com.example.shop` (`--color` and `--accent` for its colors).
   It copies the base's app to `apps/shop-*` and `iosApp/Shop`, and paints its icons.
2. What it carries: `app.modules` in `apps/shop-shared/app.properties` (your features), and its home and screens in
   `apps/shop-shared` (`KeelApp.kt`, `AppScreens.kt`): the copy is yours, change it.
3. Register it as another app: in Firebase (an Android app and an iOS app with `com.example.shop`; its
   `GoogleService-Info.plist` goes in `iosApp/Shop/`, and on Android `keel.firebase.androidAppId.shop` and
   `keel.firebase.androidApiKey.shop` in local.properties) and in the stores.
4. Try it: `./gradlew :apps:shop-android:installDebug` and `tools/ios.sh run shop`.

The version is the same for every app ([decision 012](decisions/012-several-apps-from-the-same-code.md)).
`python3 -I tools/apps.py` lists them.

## Cut a version

1. In the base only: give `CHANGELOG.md` a `## X.Y.Z` section (rename "Unreleased"). A project skips this.
2. On GitHub: Actions › New version › Run workflow, with `X.Y.Z`. It writes `app.version` in `identity.properties`
   (not in the base: that number is each project's, and on updating it would change theirs), commits, tags `vX.Y.Z` and
   pushes.
3. Release starts on its own: it makes the GitHub release with its notes and attaches the test build (the Android
   debug app).

By hand it is the same three steps: change `app.version` (not in the base), commit, `git tag vX.Y.Z` and push the tag;
Release starts when the tag arrives. Publishing to the stores is not part of this: it is always done by hand.

If `main` is protected, New version needs permission to push to it.

## An end-to-end flow

1. A file in `.maestro/`, starting with its header: `# Flow: …` (which one it is) and `# Intent: …` (what it proves,
   in the person's words). `tools/flows.py --check` fails without it.
2. Enter with `- runFlow: shared/enter.yaml` (the demo account, already on home) and find things by their `testTag`
   (`id:`) or by the app's English text.
3. Run it: `tools/e2e.sh my-flow.yaml`, with one Android device in English connected.

