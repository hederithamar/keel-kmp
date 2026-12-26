package dev.keel.foundation.onboarding.tips

import dev.keel.foundation.common.attempt
import dev.keel.foundation.content.HostedAppUpdates
import dev.keel.foundation.content.HostedContent
import dev.keel.foundation.content.cachedPieces
import dev.keel.foundation.content.pieces
import dev.keel.foundation.content.contentPlatform
import dev.keel.foundation.common.AppVersion
import dev.keel.foundation.domain.NothingRetired
import dev.keel.foundation.domain.RetiredContent
import dev.keel.foundation.domain.AnalyticsEvents
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.domain.SessionRepository
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update

/**
 * The welcome walkthrough and the what's-new items ([TipsCatalog]). What has been seen is saved only on the phone, per account
 * ([SeenTips]).
 *
 * Rules:
 * - The walkthrough appears once, for new accounts ([startTour] asks for it when passing through onboarding's welcome).
 * - When the app opens no what's-new item appears on top: the ones you have not seen are gathered in the home's «Lo nuevo» notice
 *   ([notice]) and in a dot on your avatar; [showNews] opens one when you tap it.
 * - Only an `important` what's-new item can open by itself ([forHome] with `returning`): when returning to home, never on opening
 *   the app, and at most one per week.
 * - When the walkthrough ends, the what's-new items that already existed count as seen: they are not "new" to a new account.
 */
interface Tips {
    /**
     * What is due to show only on home; null = nothing. [returning]: they already did something in the app and returned to home (only
     * then can an important what's-new item appear). The walkthrough appears the first time they arrive.
     */
    suspend fun forHome(returning: Boolean = false): HomeTip?

    /** Home's «Lo nuevo» notice: the new features they have not seen or dismissed with ✕; null = no notice. */
    suspend fun notice(): NewsNotice? = null

    /** They tapped ✕ on the notice: it goes away (and the avatar dot) until a new what's-new item arrives. */
    suspend fun dismissNotice() {}

    /** They tapped the what's-new item in the notice: [requested] shows it on home (its mark or its sheet). */
    suspend fun showNews(id: String) {}

    /** The what's-new item they asked to see ([showNews]); [TipsHost] shows it and clears it with [clearRequest]. */
    val requested: StateFlow<HomeTip?> get() = NoRequest

    fun clearRequest() {}

    /** Changes every time something new is seen, opened or closed: the notice and the dot are requested again. */
    val changes: Flow<Unit> get() = emptyFlow()

    /** The account is new (it went through the welcome): the walkthrough appears the next time it reaches home. */
    fun startTour()

    /** The walkthrough finished or was skipped ([shown] marks it managed to see). */
    suspend fun tourFinished(skipped: Boolean, shown: Int)

    /** A what's-new item was shown and closed; [opened] = they tapped "Verlo". */
    fun newsClosed(id: String, opened: Boolean)

    /** Profile › Lo nuevo en Keel: the current new features and content, from newest to oldest. */
    suspend fun whatsNew(): List<WhatsNewItem>

    /** They saw them in Lo nuevo en Keel: they no longer carry a dot or appear on home. */
    fun markSeen(ids: Collection<String>)

    /** What is new, grouped by when ([groupWhatsNew]), for the list. */
    suspend fun whatsNewGroups(): List<WhatsNewGroup> = groupWhatsNew(whatsNew(), today())

    /** Today in the app's time zone (days since 1970). */
    fun today(): Long = HostedAppUpdates.appDay(kotlin.time.Clock.System.now().toEpochMilliseconds())
}

private val NoRequest: StateFlow<HomeTip?> = MutableStateFlow(null)

/**
 * The «Lo nuevo» notice: with a single what's-new item, [first] is that one and tapping it opens it; with several,
 * [count] and it leads to Lo nuevo en Keel.
 */
data class NewsNotice(val first: News, val count: Int)

/**
 * Which roles the person has, for the what's-new items aimed at just one ("owner", "staff"). Whoever knows the
 * roles contributes it; an app without them only receives the items for "all".
 */
interface TipsAudience {
    suspend fun audiences(): Set<String>
}

/** Declares the Set so that an app without roles also compiles. */
@ContributesTo(AppScope::class)
interface TipsBindings {
    @Multibinds(allowEmpty = true)
    val tipsAudiences: Set<TipsAudience>
}

/**
 * What has been seen, on the phone and per account: `tips.seen.{uid}` (comma-separated ids), `tips.tour.{uid}`, `tips.notice.{uid}`
 * (what there was when the notice was closed) and `tips.important.{uid}` (the day of the last important one that opened by itself).
 */
internal class SeenTips(private val settings: Settings) {
    fun seen(uid: String): Set<String> =
        settings.getStringOrNull(seenKey(uid))?.split(',')?.filter { it.isNotBlank() }?.toSet().orEmpty()

    fun add(uid: String, ids: Collection<String>) {
        val all = seen(uid) + ids
        if (all.isNotEmpty()) settings.putString(seenKey(uid), all.joinToString(","))
    }

    /** Removes what is no longer in the catalog: the list never grows beyond the current what's-new items. */
    fun prune(uid: String, keep: Set<String>) {
        val current = seen(uid)
        val kept = current.intersect(keep)
        if (kept.size != current.size) settings.putString(seenKey(uid), kept.joinToString(","))
    }

    /** The unseen ones there were when they closed the notice with ✕: the notice returns by itself with one that is not here. */
    fun dismissed(uid: String): Set<String> =
        settings.getStringOrNull(noticeKey(uid))?.split(',')?.filter { it.isNotBlank() }?.toSet().orEmpty()

    fun dismiss(uid: String, ids: Collection<String>) {
        settings.putString(noticeKey(uid), (dismissed(uid) + ids).joinToString(","))
    }

    /** The day (since 1970) when the last important what's-new item opened by itself; null if never. */
    fun lastImportant(uid: String): Long? = settings.getLongOrNull(importantKey(uid))

    fun setLastImportant(uid: String, day: Long) = settings.putLong(importantKey(uid), day)

    fun tourPending(uid: String): Boolean = settings.getBoolean(tourKey(uid), false)

    fun setTourPending(uid: String, pending: Boolean) {
        if (pending) settings.putBoolean(tourKey(uid), true) else settings.remove(tourKey(uid))
    }

    private fun seenKey(uid: String) = "tips.seen.$uid"
    private fun tourKey(uid: String) = "tips.tour.$uid"
    private fun noticeKey(uid: String) = "tips.notice.$uid"
    private fun importantKey(uid: String) = "tips.important.$uid"
}

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<Tips>())
class HostedTips(
    private val content: HostedContent,
    settings: Settings,
    private val session: SessionRepository,
    private val audiences: Set<TipsAudience>,
    private val analytics: AnalyticsTracker,
    /** What was retired from the review board (`news~{id}`): it is not announced or shown in Lo nuevo. */
    private val retired: RetiredContent = NothingRetired,
    /** News about something hidden is not announced either; when it is shown again, it appears if it is still current. */
    private val sectionLocks: SectionLocks = SectionLocks(),
) : Tips {
    private val seen = SeenTips(settings)

    /** Tests set another version, platform and date. */
    internal var appVersion: String = AppVersion.name
    internal var platform: String = contentPlatform
    internal var now: () -> Long = { kotlin.time.Clock.System.now().toEpochMilliseconds() }

    /** Something was already shown on home in this opening of the app. */
    private var shownThisLaunch = false

    /** The notice was already counted in analytics in this opening of the app (it is counted once, not on every recomposition). */
    private var noticeTracked = false

    private val revision = MutableStateFlow(0)
    override val changes: Flow<Unit> = merge(revision, sectionLocks.locks.drop(1)).map { }

    private val _requested = MutableStateFlow<HomeTip?>(null)
    override val requested: StateFlow<HomeTip?> = _requested.asStateFlow()

    override suspend fun forHome(returning: Boolean): HomeTip? {
        if (shownThisLaunch) return null
        val uid = session.currentUser.value?.id ?: return null
        val catalog = catalog() ?: return null
        if (seen.tourPending(uid)) {
            val steps = TipsPlanner.tour(catalog)
            if (steps.isNotEmpty()) {
                shownThisLaunch = true
                return HomeTip.Tour(steps)
            }
            tourFinished(skipped = false, shown = 0)
        }
        seen.prune(uid, (catalog.news.map { it.id } + contentNow().map { it.id }).toSet())
        if (!returning) return null
        val today = HostedAppUpdates.appDay(now())
        if (seen.lastImportant(uid)?.let { today - it < IMPORTANT_EVERY_DAYS } == true) return null
        val next = TipsPlanner.next(eligible(catalog).filter { it.important }, seen.seen(uid)) ?: return null
        shownThisLaunch = true
        seen.setLastImportant(uid, today)
        analytics.track(AnalyticsEvents.NEWS, mapOf("id" to next.id, "result" to "shown"))
        return HomeTip.Novelty(TipsPlanner.news(next))
    }

    override suspend fun notice(): NewsNotice? {
        val uid = session.currentUser.value?.id ?: return null
        if (seen.tourPending(uid)) return null
        val catalog = catalog() ?: return null
        val seenIds = seen.seen(uid)
        val unseen = eligible(catalog).filter { it.id !in seenIds }
        if (unseen.isEmpty() || unseen.all { it.id in seen.dismissed(uid) }) return null
        // The newest first: it is the one the notice says ("Tus citas y 2 más").
        val first = unseen.maxBy { it.from?.let(HostedAppUpdates::epochDay) ?: Long.MIN_VALUE }
        if (!noticeTracked) {
            noticeTracked = true
            analytics.track(AnalyticsEvents.NEWS, mapOf("id" to first.id, "result" to "notice_shown", "count" to unseen.size.toString()))
        }
        return NewsNotice(TipsPlanner.news(first), unseen.size)
    }

    override suspend fun dismissNotice() {
        val uid = session.currentUser.value?.id ?: return
        val catalog = catalog() ?: return
        val seenIds = seen.seen(uid)
        seen.dismiss(uid, eligible(catalog).map { it.id }.filter { it !in seenIds })
        analytics.track(AnalyticsEvents.NEWS, mapOf("result" to "notice_closed"))
        revision.update { it + 1 }
    }

    override suspend fun showNews(id: String) {
        val catalog = catalog() ?: return
        val dto = eligible(catalog).firstOrNull { it.id == id } ?: return
        analytics.track(AnalyticsEvents.NEWS, mapOf("id" to id, "result" to "notice_opened"))
        _requested.value = HomeTip.Novelty(TipsPlanner.news(dto))
    }

    override fun clearRequest() {
        _requested.value = null
    }

    override fun startTour() {
        session.currentUser.value?.id?.let { seen.setTourPending(it, true) }
    }

    override suspend fun tourFinished(skipped: Boolean, shown: Int) {
        val uid = session.currentUser.value?.id ?: return
        seen.setTourPending(uid, false)
        catalog()?.let { c -> seen.add(uid, eligible(c).map { it.id } + contentNow().map { it.id }) }
        revision.update { it + 1 }
        if (shown > 0) analytics.track(AnalyticsEvents.TOUR, mapOf("result" to if (skipped) "skipped" else "done", "steps" to shown.toString()))
    }

    override fun newsClosed(id: String, opened: Boolean) {
        session.currentUser.value?.id?.let { seen.add(it, listOf(id)) }
        analytics.track(AnalyticsEvents.NEWS, mapOf("id" to id, "result" to if (opened) "opened" else "closed"))
        revision.update { it + 1 }
    }

    override suspend fun whatsNew(): List<WhatsNewItem> {
        val uid = session.currentUser.value?.id ?: return emptyList()
        val catalog = catalog() ?: return emptyList()
        val seenIds = seen.seen(uid)
        val features = eligible(catalog).map(TipsPlanner::news)
        val news = (features + contentNow().map(TipsPlanner::news)).sortedByDescending { it.date.orEmpty() }
        return news.map { WhatsNewItem(it, unseen = it.id !in seenIds) }
    }

    override fun today(): Long = HostedAppUpdates.appDay(now())

    override fun markSeen(ids: Collection<String>) {
        session.currentUser.value?.id?.let { seen.add(it, ids) }
        revision.update { it + 1 }
    }

    private suspend fun eligible(catalog: TipsCatalog): List<NewsDto> {
        val gone = retired.retired()
        return TipsPlanner.eligible(catalog, platform, appVersion, HostedAppUpdates.appDay(now()), roles())
            .filterNot { RetiredContent.key(RetiredContent.NEWS, it.id) in gone || sectionLocks.isHidden(it.action) }
    }

    private suspend fun roles(): Set<String> = audiences.flatMap {
        try {
            it.audiences()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptySet()
        }
    }.toSet()

    private suspend fun contentNow(): List<ContentDto> {
        val raw = attempt { content.pieces(ContentCatalog.PIECES, ContentCatalog.PATH) }.getOrNull()
            ?: content.cachedPieces(ContentCatalog.PIECES, ContentCatalog.PATH)
        val gone = retired.retired()
        return TipsPlanner.content(ContentCatalog(contenido = raw.mapNotNull(ContentCatalog::parse).flatMap { it.contenido }), HostedAppUpdates.appDay(now()))
            .filterNot { RetiredContent.key(RetiredContent.NEWS, it.id) in gone || sectionLocks.isHidden(it.action) }
    }

    private companion object {
        /** An important what's-new item opens by itself at most once in this number of days. */
        const val IMPORTANT_EVERY_DAYS = 7
    }

    private suspend fun catalog(): TipsCatalog? =
        TipsCatalog.parse(attempt { content.get(TipsCatalog.PATH) }.getOrNull() ?: content.cached(TipsCatalog.PATH))
}
