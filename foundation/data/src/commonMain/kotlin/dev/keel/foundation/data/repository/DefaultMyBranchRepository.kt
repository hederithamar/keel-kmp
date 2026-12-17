package dev.keel.foundation.data.repository

import dev.keel.foundation.common.attempt
import dev.keel.foundation.model.UserProfile
import dev.keel.foundation.common.AppError
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CoroutineScope
import dev.keel.foundation.domain.NoAnalytics
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.AnalyticsEvents
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.BranchRef
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.serialization.json.Json

/**
 * With a session, only the profile's. Without a session, the one chosen on this phone (it is not sensitive data: it is a branch
 * from the public directory). With a session the phone's is never used: another account may have chosen it, and a new account
 * used to skip "What is your branch?" with the branch of whoever signed in before.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DefaultMyBranchRepository(
    private val profiles: UserProfileRepository,
    private val session: SessionRepository,
    private val settings: Settings,
    analytics: AnalyticsTracker = NoAnalytics,
) : MyBranchRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val guest = MutableStateFlow(readGuest())

    override val selected: Flow<BranchRef?> =
        combine(session.currentUser, profiles.profile, guest) { user, profile, local ->
            if (user != null) profile?.branch else local
        }.distinctUntilChanged()

    init {
        // Anonymous user property: whether they chose a branch (never which), to compare those who did and did not.
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            selected.map { it != null }.distinctUntilChanged().collect { analytics.setUserProperty(AnalyticsEvents.HAS_BRANCH, it.toString()) }
        }
    }

    override fun current(): BranchRef? =
        if (session.currentUser.value != null) profiles.current()?.branch else guest.value

    override suspend fun select(branch: BranchRef?): Outcome<Unit> {
        if (session.currentUser.value == null) {
            writeGuest(branch)
            return Outcome.Success(Unit)
        }
        return profiles.setBranch(branch)
    }

    private fun readGuest(): BranchRef? = settings.getStringOrNull(KEY)
        ?.let { attempt { json.decodeFromString(BranchRef.serializer(), it) }.getOrNull() }

    private fun writeGuest(branch: BranchRef?) {
        if (branch == null) settings.remove(KEY) else settings.putString(KEY, json.encodeToString(BranchRef.serializer(), branch))
        guest.value = branch
    }

    // Without the principal: when it changes, for a moment (or if the network drops halfway) it may also end up in the list.
    override val otherBranches: Flow<List<BranchRef>> =
        combine(session.currentUser, profiles.profile) { user, profile -> if (user != null) othersOf(profile) else emptyList() }
            .distinctUntilChanged()

    override fun otherBranchesNow(): List<BranchRef> =
        if (session.currentUser.value != null) othersOf(profiles.current()) else emptyList()

    private fun othersOf(profile: UserProfile?): List<BranchRef> =
        profile?.otherBranches.orEmpty().filter { it.id != profile?.branch?.id }

    // The one being viewed, per account and only on this phone ("branch.viewing.{uid}").
    private val viewId = MutableStateFlow(settings.getStringOrNull(viewKey()))

    override val viewing: Flow<BranchRef?> =
        // viewId and the session only signal that it changed; the key is read with the current account.
        combine(selected, otherBranches, viewId, session.currentUser) { principal, others, _, _ ->
            others.firstOrNull { it.id == settings.getStringOrNull(viewKey()) } ?: principal
        }.distinctUntilChanged()

    override fun viewingNow(): BranchRef? =
        otherBranchesNow().firstOrNull { it.id == settings.getStringOrNull(viewKey()) } ?: current()

    override fun view(id: String) {
        // Viewing the principal means having no other chosen.
        if (id == current()?.id) settings.remove(viewKey()) else settings.putString(viewKey(), id)
        viewId.value = settings.getStringOrNull(viewKey())
    }

    override suspend fun addOther(branch: BranchRef): Outcome<Unit> {
        val principal = current() ?: return select(branch)
        val others = otherBranchesNow()
        if (branch.id == principal.id || others.any { it.id == branch.id }) return Outcome.Success(Unit)
        if (others.size >= UserProfile.MAX_OTHER_BRANCHES) return Outcome.Failure(AppError.Unknown(IllegalStateException("You already have 3")))
        return profiles.setOtherBranches(others + branch)
    }

    override suspend fun removeOther(id: String): Outcome<Unit> {
        if (settings.getStringOrNull(viewKey()) == id) view(current()?.id.orEmpty())
        return profiles.setOtherBranches(otherBranchesNow().filterNot { it.id == id })
    }

    override suspend fun makePrincipal(id: String): Outcome<Unit> {
        val others = otherBranchesNow()
        val next = others.firstOrNull { it.id == id } ?: return Outcome.Success(Unit)
        val before = current()
        // First the list (without the new principal and with the previous one, which while it is still the principal is not shown twice:
        // the list that is read does not include it) and then the principal. If the principal is not saved, the list goes back to
        // how it was, so the new one is not lost. The rules accept up to 3 in the list: both do not fit at once.
        val result = profiles.setOtherBranches(others.filterNot { it.id == id } + listOfNotNull(before))
        if (result is Outcome.Failure) return result
        val swapped = select(next)
        if (swapped is Outcome.Failure) profiles.setOtherBranches(others)
        return swapped
    }

    private fun viewKey() = "$VIEW_KEY.${session.currentUser.value?.id ?: "guest"}"

    private companion object {
        const val KEY = "branch.selected"
        const val VIEW_KEY = "branch.viewing"
    }
}
