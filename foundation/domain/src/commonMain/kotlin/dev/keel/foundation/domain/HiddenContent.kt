package dev.keel.foundation.domain

import dev.keel.foundation.model.Hidden
import dev.keel.foundation.model.HiddenAuthor
import dev.keel.foundation.model.HiddenItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * What the person hid: what they reported and what whoever they hid publishes. Each feature that shows content published
 * by people filters it with [Hidden.hides]. Today it lives only on the phone, per account; if one day it is synced, whoever
 * implements it changes and not the screens.
 */
interface HiddenContent {
    val hidden: StateFlow<Hidden>

    fun hide(item: HiddenItem)
    fun hide(author: HiddenAuthor)

    /** See again something they reported. */
    fun showItem(path: String)

    /** See a person's content again. */
    fun showAuthor(uid: String)
}

/** Nothing hidden (tests and previews). */
object NothingHidden : HiddenContent {
    override val hidden: StateFlow<Hidden> = MutableStateFlow(Hidden())
    override fun hide(item: HiddenItem) = Unit
    override fun hide(author: HiddenAuthor) = Unit
    override fun showItem(path: String) = Unit
    override fun showAuthor(uid: String) = Unit
}
