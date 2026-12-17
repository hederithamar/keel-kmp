package dev.keel.foundation.activity

/**
 * When a visit counts, for a kind of activity ([kind]): the person has to stay at least [minSeconds] (opening
 * something in passing does not count, nor does its time), a single visit adds at most [maxSeconds] (a phone left
 * with the screen on does not inflate the time) and, with [oncePerDay], returning to the same thing on the same day
 * does not count again (its time does).
 *
 * If the rule changes, bump [version]: the new data is stored separately ([key]) and is not mixed with what was
 * counted under the previous rule.
 */
data class ActivityRule(
    val kind: String,
    val minSeconds: Int,
    val maxSeconds: Int,
    val oncePerDay: Boolean = false,
    val version: Int = 1,
) {
    /** As it is stored: the kind and, from the second version of its rule on, "@version". */
    val key: String get() = if (version == 1) kind else "$kind@$version"
}

/**
 * The rules catalog: the only place that decides what counts. A kind is the name of the screen that shows the content
 * (the one each app gives it in its `ScreenNames`) or [SCREEN] for a visit to a section. A kind that is not here uses
 * [DEFAULT]; to give it its own rule, the project registers it with [register].
 */
object ActivityRules {
    /** A visit to any screen; the content is its name ("home", "all"). */
    const val SCREEN = "screen"

    private const val MINUTE = 60

    private val DEFAULT = ActivityRule("", minSeconds = 5, maxSeconds = 30 * MINUTE)

    private val rules = mutableMapOf(SCREEN to ActivityRule(SCREEN, minSeconds = 3, maxSeconds = 30 * MINUTE))

    /** The rule for a project kind (e.g. "a quote counts from the first minute"). Registered when the app starts. */
    fun register(rule: ActivityRule) {
        rules[rule.kind] = rule
    }

    fun of(kind: String): ActivityRule = rules[kind] ?: DEFAULT.copy(kind = kind)
}
