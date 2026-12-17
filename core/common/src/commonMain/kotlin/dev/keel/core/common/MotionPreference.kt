package dev.keel.core.common

/**
 * What the person chose in Profile › Your experience › Animations. The design system combines it with what the
 * system asks for and with the device to decide how much the app moves (`MotionLevel` in `core:designsystem`).
 */
enum class MotionPreference {
    Auto,
    Reduced,
    Off,
    ;

    /** What the option is called, in the current language. */
    val label: String
        get() = when (this) {
            Auto -> Texts.Design.Motion.auto
            Reduced -> Texts.Design.Motion.reduced
            Off -> Texts.Design.Motion.off
        }

    /** What it does, in one line. */
    val detail: String
        get() = when (this) {
            Auto -> Texts.Design.Motion.autoDetail
            Reduced -> Texts.Design.Motion.reducedDetail
            Off -> Texts.Design.Motion.offDetail
        }
}
