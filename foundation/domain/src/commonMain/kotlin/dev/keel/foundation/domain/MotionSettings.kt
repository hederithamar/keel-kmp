package dev.keel.foundation.domain

import dev.keel.foundation.common.MotionPreference
import kotlinx.coroutines.flow.StateFlow

/** Profile › Your experience › Animations: what the person chose, saved on the phone. The shell passes it to the theme. */
interface MotionSettings {
    val preference: StateFlow<MotionPreference>
    fun set(preference: MotionPreference)
}
