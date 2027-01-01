# Sign-in screens (`:foundation:auth`)

What sign-in and sign-up share: the screen frame (`AuthScaffold`), its appearance from the server
(`config/auth.json`) and "Continue with Google" and "Continue with Apple" on each platform. It doesn't store sessions
or talk to Firebase Auth: it only hands the screen the Google ID token or the Apple credential (`AppleCredential`, from
`foundation:model`); turning them into a session is the job of `foundation:data`'s repository.

## Code map

Package `dev.keel.foundation.auth`.

| File | What is in it |
|---|---|
| `commonMain/.../AuthAppearance.kt` | `AuthAppearance` (with `campaign` and the already resolved `message`), `AuthCampaign`, `AuthMessage`, the `AuthTodaySource` port and its empty `NoAuthToday`, `resolveMessage`, `AuthAppearanceParser` (`internal`), `AuthAppearanceProvider`, `AuthAppearanceRepository` and `AuthAppearanceInitializer`. |
| `commonMain/.../AuthScaffold.kt` | `AuthScaffold`: at the top, over the brand color (or the campaign's), the dot background and the message; below, the form on a white sheet. With `windowSize().twoPane`, the message on the left and the form on a card on the right |
| `commonMain/.../GoogleSignIn.kt` | `GoogleSignInResult`, `GoogleSignInLauncher` and the `expect fun rememberGoogleSignInLauncher` |
| `commonMain/.../GoogleSignInButton.kt` | `GoogleSignInButton`, `AuthDivider` and `GoogleSignInSection` |
| `commonMain/.../AppleSignIn.kt` | `AppleSignInResult`, `AppleSignInPurpose`, `AppleSignInLauncher`, the `expect fun rememberAppleSignInLauncher` and `AppleRelay` (the path through the site's page) |
| `commonMain/.../AppleSignInButton.kt` | `AppleSignInButton` and `ProviderSignInSection` (Google and Apple with a single divider) |
| `commonMain/.../PrivacyLink.kt` | `PrivacyLink`: "… privacy notice." with a link to `PrivacyPolicy.URL` |
| `androidMain/.../GoogleSignIn.android.kt` | Credential Manager with "Sign in with Google" |
| `iosMain/.../GoogleSignIn.ios.kt` | `ASWebAuthenticationSession` with OAuth 2.0 and PKCE, without the Google SDK |
| `jvmMain/.../GoogleSignIn.jvm.kt` | The system browser and a local port (`127.0.0.1`), with PKCE |
| `iosMain/.../AppleSignIn.ios.kt` | The system sheet (`ASAuthorizationController`), with a nonce |
| `androidMain/.../AppleSignIn.android.kt` | The site's page in the browser and `AppleSignInReturnActivity`, which receives the return |
| `jvmMain/.../AppleSignIn.jvm.kt` | The site's page in the browser and a local port |

## How to use it

In your sign-in screen, take the appearance from `AuthAppearanceProvider` and build the frame:

```kotlin
AuthScaffold(appearance = appearance, snackbar = snackbar, revealForm = false) {
    ProviderSignInSection(
        googleWebClientId = config.googleWebClientId,
        appleEnabled = config.appleSignIn,
        siteBaseUrl = siteBaseUrl,
        dividerText = "or with your email",
        // …loading states and the callbacks with the result
    )
    // your form
    PrivacyLink(before = "By continuing you accept the ")
}
```

`revealForm = true` (long forms, like sign-up) slides the screen down to the bottom when the background finishes
coming out. If a launcher is `null` (missing configuration or the platform doesn't support it), its button isn't
drawn; with none, neither is the divider.

## How it flows

**Appearance:**

1. `AuthAppearanceRepository` starts with what is stored (`HostedContent.cached("config/auth.json")`) or with
   `AuthAppearance.Default`.
2. `AuthAppearanceInitializer` (phase `AppLaunch`, 3 seconds) calls `refresh()`. The repository also listens to
   `HostedContent.observe`: if you publish another appearance while the app is open, it is picked up on its own.
3. What isn't understood (invalid JSON or a `schemaVersion` greater than `SUPPORTED_SCHEMA`) is ignored and what was
   there stays.
4. `appearance` combines the configuration with today's content (`AuthTodaySource`) and with the day change
   (`AppDay`), and resolves `message` with `resolveMessage`: the campaign if today falls within its dates (the app's
   time zone, `AppTime`); if not, today's content; if there is none, `AuthMessage.Default`, which is the app's name
   (`identity.properties`) and its tagline (`Texts.Brand.tagline`, from `config/texts`).

A campaign is published like this, without releasing a version:

```json
{ "schemaVersion": 1,
  "campaign": { "eyebrow": "This week", "title": "We are opening the North branch", "from": "2026-03-01", "until": "2026-03-15" } }
```

**Google:**

```mermaid
flowchart LR
    Screen[RegisterScreen] --> Section[ProviderSignInSection / GoogleSignInSection]
    Section --> L{rememberGoogleSignInLauncher}
    Login[LoginScreen] --> L
    L -->|Android| CM[Credential Manager]
    L -->|iOS| AS[ASWebAuthenticationSession + PKCE]
    L -->|Desktop| BR[Browser + local port + PKCE]
    CM & AS & BR --> R[GoogleSignInResult]
    R --> Screen & Login
```

**Apple:**

Apple doesn't allow using its sign-in outside the iPhone without a web page that receives the response. On Android and
desktop that page is `auth/apple/` on your site (`siteBaseUrl`). **Keel doesn't ship it: your project publishes it.**
What the app expects from it is in `AppleRelay`:

```mermaid
flowchart LR
    S[ProviderSignInSection / LoginScreen] --> L{rememberAppleSignInLauncher}
    L -->|iPhone| H[System sheet] --> T[Apple ID token + nonce]
    L -->|Android| B1[Browser] --> P[the site's auth/apple/]
    L -->|Desktop| B2[Browser] --> P
    P -->|encrypted session| R1[app scheme › AppleSignInReturnActivity]
    P -->|encrypted session| R2[port 127.0.0.1]
    R1 & R2 --> F[AppleCredential.FirebaseSession]
```

- The app opens the page with `#r=<return>&s=<state>&k=<key>&m=<entrar|borrar>`; what comes after `#` doesn't leave
  the browser. `r` is `loopback:<port>` (desktop) or `app:<app id>` (Android). The values of `m` are the literals
  `AppleSignInPurpose` sends (`entrar` signs in, `borrar` deletes the account).
- The page signs in to Firebase with Apple and returns (to `http://127.0.0.1:<port>` or to `<app id>://auth/apple`)
  with `s` (the same state), and `c` + `iv` (the session encrypted with AES-GCM and the `k` key) or `e` (`cancelado`
  or another error). The decrypted session is a JSON with `s`, `idToken`, `refreshToken`, `expiresIn` and `name`.
- The page must return only to a local port or to the app ids you authorize: a new app id is added to that list, or
  its "Continue with Apple" doesn't come back.
- Since the session comes back encrypted with a one-use key, whoever receives a return they didn't open can't read it.
- When deleting the account (`AppleSignInPurpose.DeleteAccount`) Apple requires revoking access: on iPhone the
  credential carries the authorization code so the repository can revoke it; on Android and desktop the page does it
  (`m=delete`).
- It only shows with `keel.apple.enabled=true` in `local.properties` (`AppConfig.appleSignIn`).

## Extension points

- **A message of the day on sign-in** (a phrase, a promotion, the fact of the day): implement `AuthTodaySource` in your
  feature and contribute it with `@ContributesBinding`. Without it `NoAuthToday` is used and `AuthMessage.Default`
  shows.
- **A campaign without releasing a version:** publish `config/auth.json` with `campaign` (see above). Without `from`
  or `until` the campaign is ignored.
- **A new field in `config/auth.json`:** add it with a default value in `AuthAppearance` or `AuthCampaign`, use it in
  `AuthScaffold` and cover the parsing in `AuthAppearanceTest`. If the change isn't compatible, raise
  `SUPPORTED_SCHEMA`: old versions will ignore the file.
- **Another provider:** like Apple: an `expect` for the launcher, one `actual` per platform, its button in
  `ProviderSignInSection` and its handling in sign-in, sign-up and the Profile confirmation.
- **Android:** each app declares `AppleSignInReturnActivity` in its manifest with the `${applicationId}` scheme (see
  `apps/app-android`).

## To the graph

- `AuthAppearanceRepository` with `@ContributesBinding` as `AuthAppearanceProvider` (`@SingleIn(AppScope::class)`).
- `AuthAppearanceInitializer` with `@ContributesIntoSet` as `Initializer`.

## Dependencies

- `:foundation:content` (`HostedContent`), `:foundation:domain` (`AppDay`), `:foundation:startup` (`Initializer`), `:foundation:designsystem`
  (`KeelBrandSheet`, `KeelBackdrop`, motion and theme), `:foundation:common` (`AppIdentity`, `AppTime`, `PrivacyPolicy`,
  `DesktopGoogleOAuth`) and `:foundation:model` as `api` (`AppleCredential`).
- Android: `androidx.credentials` and `googleid`.
- Depended on by: `feature/login/impl`, `feature/register/impl`, `feature/profile/impl` (confirming before deleting
  the account) and `apps/shell` (which exposes it as `api`).

## Tests

`./gradlew :foundation:auth:jvmTest`:

- `AuthAppearanceTest`: parses the JSON tolerating unknown fields, ignores a newer schema or invalid JSON, and
  `refresh()` leaves the copy for the next launch.
- `AuthMessageTest`: the campaign only between its dates, without dates it is ignored, and the usual text.
- `MessageScaleTest`: how the message shrinks when the sheet rises.
- `AppleRelayTest`: the page's URL, reading the encrypted session, another state or another key don't work,
  cancelling.

No test: `AuthScaffold`, each platform's launchers and the buttons. They are checked in the app.

## Known gotchas

- **`webClientId` doesn't mean the same on each platform.** Android uses it as `serverClientId`. iOS only uses it to
  decide whether there is a button: the real client comes from `GoogleService-Info.plist` (`CLIENT_ID`,
  `REVERSED_CLIENT_ID`). Desktop ignores it and uses `DesktopGoogleOAuth.clientId`; without it, there is no button.
- **Android's custom scheme isn't verified.** Another app that registered the same scheme and opened the page with
  **its** key would take the session if the person goes ahead. That's why the page must say which app it will return
  to before going to Apple. Closing it completely requires returning through a verified App Link.
- **Desktop waits up to 5 minutes** for the browser's return; after that it counts as cancelled.
- **Apple on Android, if the person returns without finishing:** there is no response to wait for. When the app comes
  back to the foreground it waits 1.5 s in case one is on its way and then counts as cancelled.
- **The Google and Apple buttons** follow each one's brand guidelines (colors, logo, text, same size): don't move them
  to the design system.
- **Apple gives the name only the first time:** whoever receives the credential stores it in the account.
- **On iOS** the app needs the "Sign in with Apple" capability in its Xcode project and in its signing.
