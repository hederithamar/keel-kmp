package dev.keel.foundation.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.keel.foundation.common.Texts
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import kotlinx.cinterop.useContents
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureMetadataOutput
import platform.AVFoundation.AVCaptureMetadataOutputObjectsDelegateProtocol
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataMachineReadableCodeObject
import platform.AVFoundation.AVMetadataObjectTypeQRCode
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSSelectorFromString
import platform.QuartzCore.CALayer
import platform.UIKit.NSTextAlignmentCenter
import platform.UIKit.UIApplication
import platform.UIKit.UIButton
import platform.UIKit.UIButtonTypeSystem
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventTouchUpInside
import platform.UIKit.UIControlStateNormal
import platform.UIKit.UIFont
import platform.UIKit.UIFontWeightRegular
import platform.UIKit.UIFontWeightSemibold
import platform.UIKit.UILabel
import platform.UIKit.UIModalPresentationFullScreen
import platform.UIKit.UIViewController
import platform.darwin.DISPATCH_QUEUE_PRIORITY_DEFAULT
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_global_queue
import platform.darwin.dispatch_get_main_queue

/**
 * On iPhone, its own screen with the camera: it asks for permission the first time (the text is in
 * `NSCameraUsageDescription`, in the Xcode project), reads only QR codes and closes after reading one. Without a camera (the simulator), the
 * button does not appear.
 */
@Composable
actual fun rememberQrScanner(): QrScanner = remember { IosQrScanner() }

private class IosQrScanner : QrScanner {
    override val available: Boolean
        get() = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo) != null

    override fun scan(onResult: (ScanResult) -> Unit) {
        when (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) {
            AVAuthorizationStatusAuthorized -> present(onResult)
            AVAuthorizationStatusNotDetermined -> AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                dispatch_async(dispatch_get_main_queue()) { if (granted) present(onResult) else onResult(ScanResult.Denied) }
            }
            else -> onResult(ScanResult.Denied)
        }
    }

    private fun present(onResult: (ScanResult) -> Unit) {
        var top = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        if (top == null) return onResult(ScanResult.Unavailable)
        val scanner = ScanController(onResult)
        scanner.modalPresentationStyle = UIModalPresentationFullScreen
        top.presentViewController(scanner, animated = true, completion = null)
    }
}

/** The full-screen camera, the white frame, "Point at the QR code" and "Cancel" (G3d). */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class ScanController(private val onResult: (ScanResult) -> Unit) :
    UIViewController(nibName = null, bundle = null), AVCaptureMetadataOutputObjectsDelegateProtocol {
    private val session = AVCaptureSession()
    private var preview: AVCaptureVideoPreviewLayer? = null
    private val frame = CALayer()
    private val heading = label(Texts.Scan.title, 20.0, UIFontWeightSemibold)
    private val hint = label(Texts.Scan.hint, 17.0, UIFontWeightSemibold)
    private val note = label(Texts.Scan.note, 13.0, UIFontWeightRegular).apply { alpha = 0.72 }
    private val cancel = UIButton.buttonWithType(UIButtonTypeSystem)
    private var ready = false
    private var done = false

    override fun viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor.blackColor
        val device = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo)
        val input = device?.let { AVCaptureDeviceInput.deviceInputWithDevice(it, error = null) }
        val output = AVCaptureMetadataOutput()
        if (input != null && session.canAddInput(input) && session.canAddOutput(output)) {
            session.addInput(input)
            session.addOutput(output)
            output.setMetadataObjectsDelegate(this, queue = dispatch_get_main_queue())
            output.metadataObjectTypes = listOf(AVMetadataObjectTypeQRCode)
            preview = AVCaptureVideoPreviewLayer(session = session).also {
                it.videoGravity = AVLayerVideoGravityResizeAspectFill
                view.layer.addSublayer(it)
            }
            ready = true
        }
        frame.borderColor = UIColor.whiteColor.CGColor
        frame.borderWidth = 3.0
        frame.cornerRadius = 28.0
        view.layer.addSublayer(frame)
        listOf(heading, hint, note).forEach { view.addSubview(it) }
        cancel.setTitle(Texts.Common.cancel, forState = UIControlStateNormal)
        cancel.setTintColor(UIColor.whiteColor)
        cancel.titleLabel?.font = UIFont.systemFontOfSize(15.0, UIFontWeightSemibold)
        cancel.backgroundColor = UIColor.whiteColor.colorWithAlphaComponent(0.16)
        cancel.layer.cornerRadius = 26.0
        cancel.addTarget(this, NSSelectorFromString("onCancel"), UIControlEventTouchUpInside)
        view.addSubview(cancel)
    }

    override fun viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        val (w, h) = view.bounds.useContents { size.width to size.height }
        val top = view.safeAreaInsets.useContents { this.top }
        val bottom = view.safeAreaInsets.useContents { this.bottom }
        preview?.frame = view.bounds
        val side = minOf(w - 2 * SIDE_MARGIN, MAX_FRAME)
        val frameTop = (h - side) / 2 - FRAME_LIFT
        frame.frame = CGRectMake((w - side) / 2, frameTop, side, side)
        heading.setFrame(CGRectMake(MARGIN, top + MARGIN, w - 2 * MARGIN, LINE))
        hint.setFrame(CGRectMake(MARGIN, frameTop + side + 2 * MARGIN, w - 2 * MARGIN, LINE))
        note.setFrame(CGRectMake(MARGIN, frameTop + side + 2 * MARGIN + LINE, w - 2 * MARGIN, LINE))
        cancel.setFrame(CGRectMake(MARGIN, h - bottom - MARGIN - BUTTON, w - 2 * MARGIN, BUTTON))
    }

    override fun viewDidAppear(animated: Boolean) {
        super.viewDidAppear(animated)
        if (!ready) return finish(ScanResult.Unavailable)
        // startRunning is slow: off the main thread so the screen does not freeze.
        dispatch_async(dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT.toLong(), 0u)) { session.startRunning() }
    }

    override fun captureOutput(output: AVCaptureOutput, didOutputMetadataObjects: List<*>, fromConnection: AVCaptureConnection) {
        val text = didOutputMetadataObjects.filterIsInstance<AVMetadataMachineReadableCodeObject>().firstNotNullOfOrNull { it.stringValue } ?: return
        finish(ScanResult.Read(text))
    }

    @ObjCAction
    fun onCancel() = finish(ScanResult.Cancelled)

    private fun finish(result: ScanResult) {
        if (done) return
        done = true
        session.stopRunning()
        dismissViewControllerAnimated(true) { onResult(result) }
    }

}

// G3d measurements, outside the class: a UIKit controller written in Kotlin cannot have fields in its companion.
private const val MARGIN = 16.0
private const val SIDE_MARGIN = 70.0
private const val MAX_FRAME = 280.0
private const val FRAME_LIFT = 40.0
private const val LINE = 28.0
private const val BUTTON = 52.0

private fun label(text: String, size: Double, weight: Double) = UILabel().apply {
    this.text = text
    textColor = UIColor.whiteColor
    textAlignment = NSTextAlignmentCenter
    font = UIFont.systemFontOfSize(size, weight)
}
