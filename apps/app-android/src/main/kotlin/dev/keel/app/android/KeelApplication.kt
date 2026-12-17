package dev.keel.app.android

import android.app.Application
import dev.keel.app.AppGraph
import dev.keel.app.createAppGraph
import dev.keel.app.installThisApp
import dev.keel.foundation.audio.AndroidAudio
import dev.keel.foundation.notifications.AndroidNotifications

class KeelApplication : Application() {
    /** The app's single graph, it lives as long as the process. */
    val graph: AppGraph by lazy { createAppGraph(context = this) }

    override fun onCreate() {
        super.onCreate()
        // Before anything else: the name, the id and the colors are this app's (AppIdentity).
        installThisApp()
        AndroidNotifications.init(this, smallIcon = R.drawable.ic_stat_keel)
        // After starting Firebase (AndroidNotifications.init does it).
        installAppCheck(this)
        // Audio: the player needs the app context (foundation:audio).
        AndroidAudio.init(this)
    }
}
