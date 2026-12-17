package dev.keel.foundation.designsystem.model

import kotlinx.serialization.Serializable

/**
 * How the first image of something to share is drawn in [dev.keel.foundation.designsystem.component.KeelShareCard]: the
 * phrase stands alone and, below it, its footer ([footer]: where it comes from, "Getting started · 1/3") and the
 * signature ([signature]: the app name).
 */
@Serializable
data class CardArtModel(
    val footer: String = "",
    val signature: String = "",
)
