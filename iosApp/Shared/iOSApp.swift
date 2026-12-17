import SwiftUI
import UIKit
import FirebaseCore
import FirebaseMessaging
import FirebaseAnalytics
import FirebaseCrashlytics
import FirebaseAppCheck
import KeelApp

@main
struct iOSApp: App {
    // To receive the APNs token (push notices): SwiftUI has no AppDelegate of its own.
    @UIApplicationDelegateAdaptor(PushDelegate.self) private var push

    init() {
        Self.startFirebase()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                // The app's own links (its id as the scheme): Kotlin decides whether it knows them.
                .onOpenURL { url in ExternalLinks.shared.open(url: url.absoluteString) }
        }
    }

    /// Firebase only if the app carries GoogleService-Info.plist (it does not go in the repository: it is downloaded from the Firebase
    /// console and placed in iosApp/App/, or iosApp/<Target>/ for another app of the project). Without it, the app runs with the fake backend and analytics go to the log.
    private static func startFirebase() {
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return }
        // App Check: the provider goes before configure().
        AppCheck.setAppCheckProviderFactory(AppCheckFactory())
        FirebaseApp.configure()
        FirebaseKt.installFirebase(
            logEvent: { name, params in Analytics.logEvent(name, parameters: params) },
            log: { message in Crashlytics.crashlytics().log(message) },
            recordError: { name, reason, frames in
                let model = ExceptionModel(name: name, reason: reason)
                // Kotlin's stack as is: each line already carries the function, the file and the line.
                model.stackTrace = frames.map { StackFrame(symbol: $0, file: "", line: 0) }
                Crashlytics.crashlytics().record(exceptionModel: model)
            },
            setKey: { key, value in Crashlytics.crashlytics().setCustomValue(value, forKey: key) }
        )
        // Push notices by topic: Kotlin decides which; Firebase Messaging keeps them until it has the APNs token.
        PushKt.installPush(
            subscribe: { topic in Messaging.messaging().subscribe(toTopic: topic) },
            unsubscribe: { topic in Messaging.messaging().unsubscribe(fromTopic: topic) }
        )
        // The personal channel: this iPhone's FCM token is saved in the profile; on sign-out it is deleted.
        Messaging.messaging().delegate = PushTokenDelegate.shared
        PushKt.installPushToken(
            fetch: { callback in Messaging.messaging().token { token, _ in _ = callback(token) } },
            forget: { done in Messaging.messaging().deleteToken { _ in _ = done() } }
        )
        // The App Check token for requests to Firestore and login; without it (error, no network) they go out without a token.
        AppCheckKt.installAppCheck(getToken: { callback in
            AppCheck.appCheck().token(forcingRefresh: false) { token, _ in _ = callback(token?.token) }
        })
    }
}

/// Registers the iPhone with APNs and gives the token to Firebase Messaging. The permission to show notices is asked for by the app at
/// its moment; registering does not ask for it. Tapping a notice is handled by Kotlin's notification delegate.
final class PushDelegate: NSObject, UIApplicationDelegate {
    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        // Before startup finishes: if the app was opened by tapping a notification, iOS delivers the tap here.
        PushKt.installNotificationTaps()
        if Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil {
            application.registerForRemoteNotifications()
        }
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        Messaging.messaging().apnsToken = deviceToken
    }

    /// Silent push (`content-available`): Kotlin decides whether it knows it (e.g. "check the published content").
    func application(_ application: UIApplication, didReceiveRemoteNotification userInfo: [AnyHashable: Any],
                     fetchCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void) {
        guard PushKt.receivePushData(userInfo: userInfo) else {
            completionHandler(.noData)
            return
        }
        // A few seconds so the check goes out before iOS suspends the app again.
        DispatchQueue.main.asyncAfter(deadline: .now() + 5) { completionHandler(.newData) }
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        // Without APNs (simulator without permission, no network) there are no push notices; everything else stays the same.
        print("Sin token de APNs: \(error.localizedDescription)")
    }
}

/// Passes Kotlin the FCM token when it arrives (after the APNs one) or changes.
final class PushTokenDelegate: NSObject, MessagingDelegate {
    static let shared = PushTokenDelegate()

    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        PushKt.pushTokenChanged(token: fcmToken)
    }
}

/// App Attest on an iPhone; on the simulator (it has no App Attest), the test provider: the first time it writes to
/// the Xcode console a token that must be registered in Firebase (App Check › Manage debug tokens).
final class AppCheckFactory: NSObject, AppCheckProviderFactory {
    func createProvider(with app: FirebaseApp) -> AppCheckProvider? {
        #if targetEnvironment(simulator)
        return AppCheckDebugProvider(app: app)
        #else
        return AppAttestProvider(app: app)
        #endif
    }
}
