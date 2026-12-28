package dev.keel.app.android

import dev.keel.foundation.designsystem.component.restoreBarIcons
import dev.keel.foundation.notifications.AndroidNotifications
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.runtime.withFrameNanos
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dev.keel.app.DebugLogin
import dev.keel.app.ExternalLinks
import dev.keel.app.KeelApp

@OptIn(ExperimentalComposeUiApi::class)
class MainActivity : ComponentActivity() {
    /** The app already painted its first frame (the Compose splash, identical to the system one). */
    @Volatile
    private var contentReady = false

    /** The app draws behind the bars (the hub banner reaches the top); transparent navigation. */
    private fun edgeToEdge() =
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))

    override fun onCreate(savedInstanceState: Bundle?) {
        // System startup shows the logo over brand and stays until the app painted its splash, which is
        // identical. Then it is removed instantly: if it faded earlier, the window's light background would be seen.
        installSplashScreen().apply {
            setKeepOnScreenCondition { !contentReady }
            setOnExitAnimationListener { provider ->
                provider.remove()
                // On Android 12+ the splash library applies the theme's bars again when removed (gray status bar
                // and the app under it): it is drawn edge to edge again, with the icons the first screen asked for.
                edgeToEdge()
                window.restoreBarIcons()
            }
        }
        edgeToEdge()
        super.onCreate(savedInstanceState)
        // Opened from a push that the system showed or from a group's or a game's QR: the app opens it. This activity
        // is exported, so only known links get through here (PushLinks, ExternalLinks); the app's notifications
        // arrive through NotificationOpenActivity, which is not exported.
        AndroidNotifications.handle(intent)
        ExternalLinks.open(intent?.dataString)
        // Debug only: automated tests sign in or out with an account on opening (DebugLogin).
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            DebugLogin.request(
                intent?.getStringExtra("keel.debug.email"),
                intent?.getStringExtra("keel.debug.password"),
                intent?.getStringExtra("keel.debug.signOut") == "yes",
                intent?.getStringExtra("keel.debug.date"),
                intent?.getStringExtra("keel.debug.minVersion"),
                intent?.getStringExtra("keel.debug.offline") == "yes",
                intent?.getStringExtra("keel.debug.emulator"),
                intent?.getStringExtra("keel.debug.noTips") == "yes",
                intent?.getStringExtra("keel.debug.noticeReminder"),
            )
            intent?.removeExtra("keel.debug.password")
        }
        val graph = (application as KeelApplication).graph
        setContent {
            // The app's testTags show up as ids (resource-id) for end-to-end tests: flows tap by id and
            // not by text. On iOS, Compose already gives them as accessibilityIdentifier.
            Box(Modifier.semantics { testTagsAsResourceId = true }) { KeelApp(graph) }
            LaunchedEffect(Unit) {
                // Two frames: the first composes, the second is already on screen.
                withFrameNanos { }
                withFrameNanos { }
                contentReady = true
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        AndroidNotifications.handle(intent)
        ExternalLinks.open(intent.dataString)
    }
}
