package dev.keel.feature.profile.impl.dashboard

import dev.keel.foundation.common.Texts
import dev.keel.foundation.content.HostedContent
import dev.keel.foundation.dashboard.ProfileBadge
import dev.keel.foundation.dashboard.ScreenSlot
import dev.keel.foundation.designsystem.model.NoticeStripModel
import dev.keel.foundation.onboarding.tips.NewsNotice
import dev.keel.foundation.onboarding.tips.Tips
import dev.keel.foundation.sdui.home.HomeSection
import dev.keel.foundation.sdui.home.NoticeStripSection
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch

/**
 * The home `profile.news` slot: the "What's new" notice, a strip with the new
 * features you have not seen. On opening the app no window appears: the news waits here and on your avatar's dot.
 *
 * - Just one: it says which one it is and tapping it opens it on home ([Tips.showNews]: its mark or its sheet).
 * - Several: "3 new things · Your catalog and 2 more", and it leads to Profile › What's new.
 * - ✕ removes it, with the dot, until a new item arrives ([Tips.dismissNotice]).
 *
 * ```json
 * {"type": "slot", "id": "whats-new", "slot": "profile.news"}
 * ```
 */
internal class NewsNoticeSlot(private val tips: Tips, content: HostedContent) : ScreenSlot, ProfileBadge {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val notice = MutableStateFlow<NewsNotice?>(null)

    init {
        refresh()
        scope.launch { tips.changes.collect { refresh() } }
        // Another version of the news arrived (a deploy): the notice is recomputed.
        scope.launch { content.changes.filter { NOVEDADES in it }.collect { refresh() } }
    }

    private fun refresh() {
        scope.launch { notice.value = tips.notice() }
    }

    override val slot = SLOT

    override val changes: Flow<Unit> = notice.map { }

    override val shown: StateFlow<Boolean> = notice.map { it != null }.stateIn(scope, SharingStarted.Eagerly, false)

    override fun sections(sectionId: String): List<HomeSection> =
        notice.value?.let { listOf(NoticeStripSection(id = sectionId, strip = strip(it))) }.orEmpty()

    override fun onAction(action: String): Boolean = when {
        action == DISMISS -> {
            notice.value = null
            scope.launch { tips.dismissNotice() }
            true
        }
        action.startsWith(SHOW) -> {
            scope.launch { tips.showNews(action.removePrefix(SHOW)) }
            true
        }
        else -> false
    }

    companion object {
        const val SLOT = "profile.news"
        const val SHOW = "news/show/"
        const val DISMISS = "news/dismiss"

        /** Profile › What's new (the same action as the "What's new" tile). */
        const val ALL = dev.keel.foundation.model.ActionUri.WHATS_NEW
        private const val NOVEDADES = "config/whats-new.json"

        /** The strip: one item by its name; several, how many and which is the newest. */
        internal fun strip(notice: NewsNotice): NoticeStripModel = if (notice.count == 1) {
            NoticeStripModel(
                eyebrow = "",
                title = Texts.Profile.News.stripOne(notice.first.title.replaceFirstChar { it.lowercase() }),
                subtitle = notice.first.text,
                icon = notice.first.icon,
                action = SHOW + notice.first.id,
                dismissAction = DISMISS,
            )
        } else {
            val others = notice.count - 1
            NoticeStripModel(
                eyebrow = "",
                title = Texts.Profile.News.stripMany(notice.count),
                subtitle = Texts.Profile.News.stripMore(others, notice.first.title),
                icon = "gift",
                action = ALL,
                dismissAction = DISMISS,
            )
        }
    }
}

@ContributesTo(AppScope::class)
@BindingContainer
object NewsNoticeBindings {
    // One per app: on creation it listens for the news (if one were created per screen, they would pile up).
    @Provides
    @SingleIn(AppScope::class)
    internal fun provideNewsNoticeSlot(tips: Tips, content: HostedContent): NewsNoticeSlot = NewsNoticeSlot(tips, content)

    @Provides
    @IntoSet
    internal fun provideNewsNoticeScreenSlot(slot: NewsNoticeSlot): ScreenSlot = slot

    @Provides
    @IntoSet
    internal fun provideNewsBadge(slot: NewsNoticeSlot): ProfileBadge = slot
}
