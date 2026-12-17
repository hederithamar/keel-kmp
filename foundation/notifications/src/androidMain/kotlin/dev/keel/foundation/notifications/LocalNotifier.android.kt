package dev.keel.foundation.notifications

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.CivilDate
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.provider.Settings
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.Calendar

/**
 * What notifications need from the Android app. The app calls it in `Application.onCreate` with its notification icon
 * (white on transparent, in the app's resources).
 */
object AndroidNotifications {
    internal var context: Context? = null
    internal var smallIcon: Int = android.R.drawable.ic_popup_reminder

    fun init(context: Context, smallIcon: Int) {
        this.context = context.applicationContext
        this.smallIcon = smallIcon
        ensureChannels(context.applicationContext)
        initFirebase(context.applicationContext)
    }

    /**
     * If the app was opened by tapping a push that the system displayed (app in the background), it passes its link to
     * [NotificationLinks] (onCreate and onNewIntent of the main activity).
     *
     * The main activity is exported: any app can open it with whatever extras it wants, and that intent is built by
     * Firebase, so there is no way to know who sent it. That is why only the destinations that the server's notices
     * send ([PushLinks]) are accepted here; the notices the app displays arrive through [NotificationOpenActivity],
     * which no other app can open.
     */
    fun handle(intent: Intent?) {
        val pushId = intent?.getStringExtra(EXTRA_PUSH_ID)
        if (pushId != null) {
            NotificationLinks.open(intent.getStringExtra(EXTRA_PUSH_LINK)?.takeIf(PushLinks::allowed))
            NotificationLinks.openedFrom("notice")
        }
        intent?.removeExtra(EXTRA_PUSH_LINK)
        intent?.removeExtra(EXTRA_PUSH_ID)
    }
}

/**
 * Where the tap on a notification displayed by the app enters (local notices and push with the app open). It is not
 * exported (app manifest), so only a `PendingIntent` from the app itself opens it: the link it carries is trusted. It
 * hands the link to [NotificationLinks], brings the app to the front and closes without drawing anything.
 */
class NotificationOpenActivity : android.app.Activity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationLinks.open(intent?.getStringExtra(EXTRA_LINK))
        NotificationLinks.openedFrom(intent?.getStringExtra(EXTRA_TYPE))
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            // SINGLE_TOP: with the app already open it reaches the same activity (onNewIntent) instead of another one on top.
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(it)
        }
        finish()
    }
}

internal actual fun platformNotifier(): LocalNotifier = AndroidNotifier()

/**
 * Each notice is an Android alarm ([LocalAlarms]): it fires at its time even if the phone is idle, and it is
 * rescheduled when the phone reboots or the app updates. They used to be WorkManager jobs, which Android 14+ delays
 * at its discretion (the 7:00 one arrived minutes late).
 */
private class AndroidNotifier : LocalNotifier {
    override val supported get() = AndroidNotifications.context != null

    override val exact get() = AndroidNotifications.context?.let(LocalAlarms::canBeExact) ?: true

    override fun now(): WallTime {
        val c = Calendar.getInstance()
        return WallTime(
            CivilDate.epochDay(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)),
            c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE),
        )
    }

    override fun replace(group: String, notifications: List<LocalNotification>) {
        val context = AndroidNotifications.context ?: return
        // The ones left scheduled with WorkManager in earlier versions.
        WorkManager.getInstance(context).cancelAllWorkByTag(tag(group))
        val nowMs = System.currentTimeMillis()
        val alarms = notifications.take(LocalNotifier.MAX_PER_GROUP).mapNotNull { n ->
            millisOf(n.at).takeIf { it > nowMs }?.let { LocalAlarm(group, n.title, n.body, n.link, it) }
        }
        LocalAlarms.replace(context, group, alarms)
    }

    override fun showNow(group: String, title: String, body: String) {
        val context = AndroidNotifications.context ?: return
        val request = OneTimeWorkRequestBuilder<LocalNotificationWorker>()
            .setInputData(workDataOf(KEY_TITLE to title, KEY_BODY to body, KEY_GROUP to group))
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    /** The instant of that date and time in the phone's current zone. */
    private fun millisOf(at: WallTime): Long {
        val (y, m, d) = CivilDate.date(at.epochDay)
        return Calendar.getInstance().apply {
            clear()
            set(y, m - 1, d, at.minuteOfDay / 60, at.minuteOfDay % 60, 0)
        }.timeInMillis
    }
}

/** Shows a notice right away ([AndroidNotifier.showNow]). Tapping it opens the app. */
class LocalNotificationWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        postNotification(
            applicationContext,
            group = inputData.getString(KEY_GROUP).orEmpty(),
            title = inputData.getString(KEY_TITLE).orEmpty(),
            body = inputData.getString(KEY_BODY).orEmpty(),
            channel = channelOf(inputData.getString(KEY_GROUP).orEmpty()),
            link = inputData.getString(KEY_LINK),
        )
        return Result.success()
    }
}

internal fun channelOf(group: String) = if (NotificationGroups.isNotice(group)) CHANNEL_NOTICES else CHANNEL_REMINDERS

/** Shows a notice (if the person allows notifications). Tapping it opens the app. One visible per group. */
internal fun postNotification(context: Context, group: String, title: String, body: String, channel: String, link: String? = null) {
    val manager = NotificationManagerCompat.from(context)
    if (!manager.areNotificationsEnabled()) return
    ensureChannels(context)
    // Through the non-exported activity: that way the link can only come from one of the app's notifications.
    val open = Intent(context, NotificationOpenActivity::class.java).let {
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        link?.let { l -> it.putExtra(EXTRA_LINK, l) }
        it.putExtra(EXTRA_TYPE, NotificationGroups.analyticsType(group))
        PendingIntent.getActivity(context, (link ?: group).hashCode(), it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
    val notification = NotificationCompat.Builder(context, channel)
        .setSmallIcon(AndroidNotifications.smallIcon)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setContentIntent(open)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()
    @Suppress("MissingPermission")
    runCatching { manager.notify(group.hashCode(), notification) }
}

/** Two channels, so the person can turn one off without the other in the phone's settings. */
internal fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val system = context.getSystemService(NotificationManager::class.java)
    listOf(
        NotificationChannel(CHANNEL_REMINDERS, Texts.Notifications.Channels.reminders, NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = Texts.Notifications.Channels.remindersDetail
        },
        NotificationChannel(CHANNEL_NOTICES, Texts.Notifications.title, NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = Texts.Notifications.Channels.noticesDetail
        },
    // Creating a channel that already exists only updates its name and description (so they follow the language); what
    // the person has adjusted in it is not touched.
    ).forEach(system::createNotificationChannel)
}

@Composable
actual fun rememberNotificationPermission(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val callback = rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        callback.value(granted && NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    return {
        val needsAsk = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsAsk) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            callback.value(NotificationManagerCompat.from(context).areNotificationsEnabled())
        }
    }
}

private fun tag(group: String) = "keel-notification-$group"
internal const val CHANNEL_REMINDERS = "reminders"

/** It is also FCM's default channel (meta-data in the app's manifest). */
internal const val CHANNEL_NOTICES = "notices"
private const val KEY_TITLE = "title"
private const val KEY_BODY = "body"
private const val KEY_GROUP = "group"
private const val KEY_LINK = "link"
private const val EXTRA_TYPE = "keel.notification"

private const val EXTRA_LINK = "keel.link"

/** The link of a push the system displayed (its data arrives as intent extras). */
private const val EXTRA_PUSH_LINK = "link"

/** Every push the system displayed carries it. */
private const val EXTRA_PUSH_ID = "google.message_id"

@Composable
actual fun rememberOpenNotificationSettings(): () -> Unit {
    val context = LocalContext.current
    return {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}

@Composable
actual fun rememberExactAlarms(): ExactAlarms {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(LocalAlarms.canBeExact(context)) }
    // It is checked again when returning from the phone's settings.
    LifecycleResumeEffect(Unit) {
        allowed = LocalAlarms.canBeExact(context)
        onPauseOrDispose { }
    }
    return ExactAlarms(allowed) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }
}
