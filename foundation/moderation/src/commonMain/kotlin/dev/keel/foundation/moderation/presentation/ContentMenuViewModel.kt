package dev.keel.foundation.moderation.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.common.Texts
import dev.keel.foundation.domain.AnalyticsEvents
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.HiddenContent
import dev.keel.foundation.domain.NoAnalytics
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.HiddenAuthor
import dev.keel.foundation.model.HiddenItem
import dev.keel.foundation.moderation.ReportException
import dev.keel.foundation.moderation.ReportReason
import dev.keel.foundation.moderation.ReportTarget
import dev.keel.foundation.moderation.ReportsRemote
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContentMenuState(
    /** What is being reported (the sheet, open). */
    val reporting: ReportTarget? = null,
    val reason: ReportReason? = null,
    val note: String = "",
    val sending: Boolean = false,
    val sent: Boolean = false,
    val error: String? = null,
    /** Whose content is about to be hidden (the confirmation, open). */
    val hiding: ReportTarget? = null,
)

/** Report or hide from a content's "⋯" menu. */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class ContentMenuViewModel internal constructor(
    private val reports: ReportsRemote,
    private val hidden: HiddenContent,
    private val session: SessionRepository,
    private val analytics: AnalyticsTracker = NoAnalytics,
) : ViewModel() {
    private val _state = MutableStateFlow(ContentMenuState())
    val state: StateFlow<ContentMenuState> = _state.asStateFlow()

    /** Your own content is neither reported nor hidden, and without a session there is no one to answer to. */
    fun canReport(target: ReportTarget): Boolean = session.currentUser.value?.id.let { it != null && it != target.authorUid }

    fun startReport(target: ReportTarget) = _state.update { ContentMenuState(reporting = target) }
    fun startHide(target: ReportTarget) = _state.update { ContentMenuState(hiding = target) }
    fun onReason(reason: ReportReason) = _state.update { it.copy(reason = reason, error = null) }
    fun onNote(note: String) = _state.update { it.copy(note = note.take(ReportsRemote.NOTE_MAX), error = null) }

    /** Closes the sheet or the confirmation; returns true if that content ended up hidden (the screen closes). */
    fun close(): Boolean = _state.value.sent.also { _state.value = ContentMenuState() }

    fun send() {
        val s = _state.value
        val target = s.reporting ?: return
        val reason = s.reason ?: return
        if (s.sending || s.sent) return
        _state.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            try {
                reports.report(target, reason, s.note)
                hidden.hide(HiddenItem(target.path, target.kind, target.title))
                analytics.track(AnalyticsEvents.CONTENT_REPORT, mapOf("kind" to target.kind))
                _state.update { it.copy(sending = false, sent = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ReportException) {
                _state.update { it.copy(sending = false, error = e.message) }
            } catch (e: Exception) {
                _state.update { it.copy(sending = false, error = Texts.Moderation.Errors.sendFailed) }
            }
        }
    }

    fun hideAuthor() {
        val target = _state.value.hiding ?: return
        hidden.hide(HiddenAuthor(target.authorUid, target.author, target.title))
        analytics.track(AnalyticsEvents.AUTHOR_HIDE, mapOf("kind" to target.kind))
        _state.value = ContentMenuState()
    }
}
