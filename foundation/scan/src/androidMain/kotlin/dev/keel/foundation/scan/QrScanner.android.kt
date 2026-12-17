package dev.keel.foundation.scan

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/**
 * The Google Play Services reader: it opens its own camera screen, without the app asking for camera permission (the
 * image does not go through the app, only the text read). The first time, Play Services may download the reader; meanwhile,
 * it fails and the person is asked to type the code.
 */
@Composable
actual fun rememberQrScanner(): QrScanner {
    val context = LocalContext.current
    return remember(context) { AndroidQrScanner(context) }
}

private class AndroidQrScanner(private val context: Context) : QrScanner {
    override val available = true

    override fun scan(onResult: (ScanResult) -> Unit) {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { code -> onResult(code.rawValue?.let(ScanResult::Read) ?: ScanResult.Unavailable) }
            .addOnCanceledListener { onResult(ScanResult.Cancelled) }
            .addOnFailureListener { onResult(ScanResult.Unavailable) }
    }
}
