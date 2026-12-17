package dev.keel.foundation.common

/**
 * Startup configuration. It enters the Metro graph from AppGraph.Factory
 * and any module can inject it.
 *
 * The default values come from `local.properties` (see foundation/common/build.gradle.kts):
 * without `keel.firebase.apiKey` the app uses the fake backend, and without `keel.layouts.baseUrl`
 * the screens use their bundled layout.
 *
 * @property firebaseApiKey web key of the Firebase project (sign-in with Firebase Auth over REST).
 * @property firebaseProjectId project id: the user profile lives in Firestore, `users/{uid}`.
 *   Without it (or without Firebase) the profile is built from what sign-in gave and never leaves the device.
 * @property layoutsBaseUrl where layouts are downloaded from: `{layoutsBaseUrl}screens/{id}.json`.
 * @property googleWebClientId the project's OAuth "Web" client ID: Google's ID token is issued for it.
 *   Without it (or without Firebase) "Continue with Google" is not shown.
 * @property appleSignIn whether "Continue with Apple" is shown (`keel.apple.enabled`, with the Apple provider enabled in
 *   Firebase). On iPhone it is the system sheet; on Android and desktop, the site's `auth/apple/` page.
 * @property baseUrl own REST backend (`POST auth/login`), only if there is no Firebase and no fake backend.
 */
data class AppConfig(
    val firebaseApiKey: String? = KeelBuildConfig.FIREBASE_API_KEY.ifBlank { null },
    val firebaseProjectId: String? = KeelBuildConfig.FIREBASE_PROJECT_ID.ifBlank { null }?.takeIf { firebaseApiKey != null },
    val layoutsBaseUrl: String? = KeelBuildConfig.LAYOUTS_BASE_URL.ifBlank { null },
    val googleWebClientId: String? = KeelBuildConfig.GOOGLE_WEB_CLIENT_ID.ifBlank { null }?.takeIf { firebaseApiKey != null },
    val appleSignIn: Boolean = KeelBuildConfig.APPLE_ENABLED && firebaseApiKey != null,
    val baseUrl: String = "https://api.example.com/",
    val useFakeBackend: Boolean = firebaseApiKey == null,
    /** Log network calls (URLs): only with `keel.logNetwork=true` in local.properties (not in release). */
    val logNetwork: Boolean = KeelBuildConfig.LOG_NETWORK,
)

/**
 * Google's "Desktop" OAuth client for "Continue with Google" in the desktop app (sign-in happens in the
 * system browser). Empty = no button on desktop. It is configured in local.properties
 * (`keel.google.desktopClientId`, `keel.google.desktopClientSecret`); see foundation/common/build.gradle.kts.
 */
object DesktopGoogleOAuth {
    val clientId: String? = KeelBuildConfig.GOOGLE_DESKTOP_CLIENT_ID.ifBlank { null }
    val clientSecret: String? = KeelBuildConfig.GOOGLE_DESKTOP_CLIENT_SECRET.ifBlank { null }
}

/**
 * The Android app registered in Firebase, for push notifications (FCM). It is started by hand with this data instead of
 * google-services.json, like the rest of the configuration (local.properties). null = no push notifications.
 */
object FirebaseAndroidApp {
    val appId: String? = KeelBuildConfig.FIREBASE_ANDROID_APP_ID.ifBlank { null }
    val apiKey: String? = KeelBuildConfig.FIREBASE_ANDROID_API_KEY.ifBlank { null }
    val senderId: String? = KeelBuildConfig.FIREBASE_SENDER_ID.ifBlank { null }
    val projectId: String? = KeelBuildConfig.FIREBASE_PROJECT_ID.ifBlank { null }
}

/**
 * This app's version: [name] in SemVer (identity.properties › app.version) and [build], the build number (commits).
 * It is used to display it and, later, so that server content knows what it can show (`minApp`).
 */
object AppVersion {
    const val name: String = KeelBuildConfig.APP_VERSION
    const val build: Int = KeelBuildConfig.BUILD_NUMBER

    /** true if this app was built against the test environment (another Firebase project). */
    const val isTestEnvironment: Boolean = KeelBuildConfig.ENVIRONMENT == "dev"

    /**
     * true if [current] is equal to or newer than [required] ("1.2" ≥ "1.1.9"; what is missing counts as 0). A minimum
     * version that cannot be parsed does not pass: better the saved copy than something that may not be displayable.
     */
    fun isAtLeast(current: String, required: String): Boolean {
        fun parts(v: String) = v.trim().split('.').map { it.toIntOrNull() }
        val have = parts(current)
        val need = parts(required)
        if (need.any { it == null } || have.any { it == null }) return false
        for (i in 0 until maxOf(have.size, need.size)) {
            val a = have.getOrNull(i) ?: 0
            val b = need.getOrNull(i) ?: 0
            if (a != b) return a > b
        }
        return true
    }

    /** "0.1.0 (62)", or "0.1.0 (62) · test server" in the test environment (so it is not confused with the real one). */
    val label: String get() = "$name ($build)".let { if (isTestEnvironment) Texts.Design.versionOnTestServer(it) else it }
}

/**
 * Where the desktop app keeps its data, separated by environment: the test one does not mix its session or its content
 * with the real one (on Android and iOS they are already different apps).
 */
object DesktopData {
    private val slug = AppIdentity.ID.replace('.', '/')

    /** Folder in the person's home directory: the app id with a leading dot, and `-dev` in test. */
    val dirName: String = "." + AppIdentity.ID + if (AppVersion.isTestEnvironment) "-dev" else ""

    /** Preferences node for the encrypted session. */
    val secureNode: String = if (AppVersion.isTestEnvironment) "$slug/secure-dev" else "$slug/secure"
}

/** The public privacy policy (on the app's site): the one the stores ask for and the app links to. */
object PrivacyPolicy {
    const val URL: String = "${AppIdentity.SITE_URL}${AppIdentity.PRIVACY_PATH}"

    /** To ask for the account to be deleted without having the app (Play Console › Delete account). */
    const val DELETE_ACCOUNT_URL: String = "${URL}#delete-account"
}

/** The app's email (Profile › Help and contact, the Contact screen, the privacy policy and the stores). */
object AppContact {
    const val EMAIL: String = AppIdentity.CONTACT_EMAIL
}
