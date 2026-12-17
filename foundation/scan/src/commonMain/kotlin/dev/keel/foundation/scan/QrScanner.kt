package dev.keel.foundation.scan

import dev.keel.foundation.common.AppIdentity

import androidx.compose.runtime.Composable
import dev.keel.foundation.common.Texts

/** Reads a QR code with the phone's camera. */
interface QrScanner {
    /** Whether this phone can scan (desktop cannot): without this the button is not shown. */
    val available: Boolean

    /** Opens the camera; [onResult] is called once, on the main thread. */
    fun scan(onResult: (ScanResult) -> Unit)
}

/** What happened when scanning. */
sealed interface ScanResult {
    /** The QR text, as is (a link or a code). */
    data class Read(val text: String) : ScanResult

    /** The person closed the camera. */
    data object Cancelled : ScanResult

    /** Camera permission was not granted. */
    data object Denied : ScanResult

    /** There is no camera or the reader could not be opened (no Play Services, for example). */
    data object Unavailable : ScanResult
}

/** The notice for the person when nothing was read; null if they only closed the camera. */
val ScanResult.problem: String?
    get() = when (this) {
        ScanResult.Denied -> Texts.Scan.cameraDenied(AppIdentity.NAME)
        ScanResult.Unavailable -> Texts.Scan.cameraUnavailable
        is ScanResult.Read, ScanResult.Cancelled -> null
    }

@Composable
expect fun rememberQrScanner(): QrScanner
