package dev.keel.foundation.activity

/** The total for a kind of activity over a period: times, seconds, on how many days and how many distinct items. */
data class ActivityTotal(val count: Int, val seconds: Long, val days: Int, val distinct: Int)

/** What the person did over a period, ready for their summary. */
class ActivitySummary internal constructor(
    private val byItem: Map<ActivityItem, ActivityTally>,
    private val daysByKind: Map<String, Int>,
) {
    /** The kinds that had activity. */
    val kinds: Set<String> get() = daysByKind.keys

    fun total(kind: String): ActivityTotal {
        val items = byItem.filterKeys { it.kind == kind }
        return ActivityTotal(
            count = items.values.sumOf { it.count },
            seconds = items.values.sumOf { it.seconds },
            days = daysByKind[kind] ?: 0,
            distinct = items.count { it.value.count > 0 },
        )
    }

    /** The most viewed of a kind: first by count and, on a tie, by time. */
    fun top(kind: String, limit: Int = 5): List<Pair<String, ActivityTally>> = byItem
        .filter { it.key.kind == kind && it.value.count > 0 }
        .map { it.key.content to it.value }
        .sortedWith(compareByDescending<Pair<String, ActivityTally>> { it.second.count }.thenByDescending { it.second.seconds })
        .take(limit)
}

/**
 * Merges the months of a period (a month, a year). Kinds stored under another version of their rule ("article@2")
 * stay separate, under that name: they are not added to what was counted differently.
 */
fun summarize(months: Collection<ActivityMonth>): ActivitySummary {
    val byItem = mutableMapOf<ActivityItem, ActivityTally>()
    val days = mutableMapOf<String, MutableSet<String>>()
    for (month in months) for ((day, entries) in month) for ((item, tally) in entries) {
        byItem[item] = (byItem[item] ?: ActivityTally(0, 0)) + tally
        if (tally.count > 0 || tally.seconds > 0) days.getOrPut(item.kind) { mutableSetOf() } += day
    }
    return ActivitySummary(byItem, days.mapValues { it.value.size })
}
