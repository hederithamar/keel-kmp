package dev.keel.foundation.notifications

import dev.keel.foundation.common.CivilDate
import androidx.compose.runtime.Composable
import java.util.Calendar

internal actual fun platformNotifier(): LocalNotifier = DesktopNotifier

/** Desktop: no scheduled notices (the app does not run in the background). Screens hide it. */
private object DesktopNotifier : LocalNotifier {
    override val supported = false

    override fun now(): WallTime {
        val c = Calendar.getInstance()
        return WallTime(
            CivilDate.epochDay(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)),
            c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE),
        )
    }

    override fun replace(group: String, notifications: List<LocalNotification>) = Unit

    override fun showNow(group: String, title: String, body: String) = Unit
}

@Composable
actual fun rememberNotificationPermission(onResult: (granted: Boolean) -> Unit): () -> Unit = { onResult(false) }

@Composable
actual fun rememberOpenNotificationSettings(): () -> Unit = {}

@Composable
actual fun rememberExactAlarms(): ExactAlarms = ExactAlarms(allowed = true) {}
