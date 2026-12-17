package dev.keel.core.analytics

import dev.keel.core.domain.AnalyticsTracker
import dev.keel.core.domain.CrashReporter

internal actual fun platformTracker(): AnalyticsTracker = LogAnalyticsTracker()

internal actual fun platformCrashReporter(): CrashReporter = LogCrashReporter()
