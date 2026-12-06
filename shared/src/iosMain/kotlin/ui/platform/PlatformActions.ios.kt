package com.carcheck.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIPasteboard
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

/**
 * iOS: the system share sheet with a real `.json` file ("Save to Files", AirDrop…) and the pasteboard.
 * Importing works by copying the file's text and pasting it.
 */
@Composable
actual fun rememberPlatformActions(onFilePicked: (String) -> Unit): PlatformActions = remember {
    object : PlatformActions {
        @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
        override fun shareFile(fileName: String, content: String) {
            val path = NSTemporaryDirectory() + fileName
            NSString.create(string = content).writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = null)
            val sheet = UIActivityViewController(activityItems = listOf(NSURL.fileURLWithPath(path)), applicationActivities = null)
            val presenter = topViewController() ?: return
            // On iPad the share sheet is a popover and needs an anchor.
            sheet.popoverPresentationController?.sourceView = presenter.view
            presenter.presentViewController(sheet, animated = true, completion = null)
        }

        override fun copyText(text: String) {
            UIPasteboard.generalPasteboard.string = text
        }

        override fun pasteText(): String? = UIPasteboard.generalPasteboard.string

        override val pickFile: (() -> Unit)? = null
    }
}

private fun topViewController(): UIViewController? {
    @Suppress("DEPRECATION")
    var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (controller?.presentedViewController != null) controller = controller.presentedViewController
    return controller
}
