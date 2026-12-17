package dev.keel.foundation.domain

import dev.keel.foundation.common.AppTime
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/**
 * Today in the app's time zone ([AppTime]), as a day number since 1970, and a notice when it changes: at
 * midnight with the app open and on returning to the app if it changed while in the background.
 *
 * What is chosen by date (today's content, the sign-in campaign, the update deadline) is recalculated
 * when [day] changes, instead of waiting for something else to wake it up.
 */
object AppDay {
    private val _day = MutableStateFlow(compute())

    /** Today, in days since 1970 (app time zone). It changes by itself; listen with `collect`. */
    val day: StateFlow<Long>
        get() {
            start()
            return _day.asStateFlow()
        }

    private var started = false

    private fun compute(): Long = AppTime.day(Clock.System.now().epochSeconds)

    /** Checks the date again (on returning to the app, or in tests). */
    fun check() {
        _day.value = compute()
    }

    private fun start() {
        if (started) return
        started = true
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope.launch {
            while (true) {
                val untilMidnight = AppTime.DAY_SECONDS - AppTime.secondOfDay(Clock.System.now().epochSeconds)
                delay((untilMidnight + 1) * 1000)
                check()
            }
        }
        // In the background the phone's clock may put the wait to sleep: on return, it is checked.
        scope.launch { AppVisibility.foreground.filter { it }.collect { check() } }
    }
}
