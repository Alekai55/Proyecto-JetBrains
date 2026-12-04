package com.circulo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.base64EncodedStringWithOptions
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.math.max
import kotlin.math.min

/** iOS: selector de fotos del sistema (`PHPickerViewController`), sin pedir permisos. */
@Composable
actual fun rememberPhotoPicker(onPicked: (String) -> Unit): PhotoPicker {
    val callback = rememberUpdatedState(onPicked)
    // El picker guarda su delegado como referencia débil: lo mantenemos vivo aquí.
    val delegate = remember { PickerDelegate { callback.value(it) } }
    return remember(delegate) {
        object : PhotoPicker {
            override val isAvailable = true

            override fun launch() {
                val configuration = PHPickerConfiguration().apply {
                    filter = PHPickerFilter.imagesFilter
                    selectionLimit = 1
                }
                val picker = PHPickerViewController(configuration = configuration)
                picker.delegate = delegate
                topViewController()?.presentViewController(picker, animated = true, completion = null)
            }
        }
    }
}

private class PickerDelegate(private val onPicked: (String) -> Unit) :
    NSObject(),
    PHPickerViewControllerDelegateProtocol {

    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val result = didFinishPicking.firstOrNull() as? PHPickerResult ?: return
        result.itemProvider.loadDataRepresentationForTypeIdentifier(IMAGE_TYPE_IDENTIFIER) { data, _ ->
            val encoded = data?.let(::encodePhoto) ?: return@loadDataRepresentationForTypeIdentifier
            dispatch_async(dispatch_get_main_queue()) { onPicked(encoded) }
        }
    }
}

/** Identificador de tipo uniforme de cualquier imagen. */
private const val IMAGE_TYPE_IDENTIFIER = "public.image"

/** Ajusta la imagen a [PHOTO_MAX_SIDE] px y la devuelve como JPEG en Base64. */
@OptIn(ExperimentalForeignApi::class)
private fun encodePhoto(data: NSData): String? {
    val image = UIImage(data = data)
    val (width, height) = image.size.useContents { width to height }
    if (width <= 0.0 || height <= 0.0) return null
    val scale = min(1.0, PHOTO_MAX_SIDE / max(width, height))
    val targetWidth = width * scale
    val targetHeight = height * scale
    val renderer = UIGraphicsImageRenderer(size = CGSizeMake(targetWidth, targetHeight))
    val resized = renderer.imageWithActions { _ ->
        image.drawInRect(CGRectMake(0.0, 0.0, targetWidth, targetHeight))
    }
    val jpeg = UIImageJPEGRepresentation(resized, PHOTO_JPEG_QUALITY / 100.0) ?: return null
    return jpeg.base64EncodedStringWithOptions(0u)
}

private fun topViewController(): UIViewController? {
    var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (controller?.presentedViewController != null) controller = controller.presentedViewController
    return controller
}
