package dev.keel.foundation.scan

import androidx.compose.runtime.Composable

/** On desktop there is no camera to read from: the code is typed. */
@Composable
actual fun rememberQrScanner(): QrScanner = NoScanner

private object NoScanner : QrScanner {
    override val available = false

    override fun scan(onResult: (ScanResult) -> Unit) = onResult(ScanResult.Unavailable)
}
