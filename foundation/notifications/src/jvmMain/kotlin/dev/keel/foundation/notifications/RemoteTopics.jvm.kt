package dev.keel.foundation.notifications

/** Desktop: no push notices. */
internal actual fun platformRemoteTopics(): RemoteTopics = NoRemoteTopics

internal actual val pushPlatform: String = "desktop"
