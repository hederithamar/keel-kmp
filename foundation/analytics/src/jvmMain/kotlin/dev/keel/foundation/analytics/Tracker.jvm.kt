package dev.keel.foundation.analytics

import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.CrashReporter

internal actual fun platformTracker(): AnalyticsTracker = LogAnalyticsTracker()

internal actual fun platformCrashReporter(): CrashReporter = LogCrashReporter()
