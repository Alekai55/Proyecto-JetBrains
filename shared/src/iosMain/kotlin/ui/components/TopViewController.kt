package com.circulo.ui.components

import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

/** Controlador visible ahora mismo, desde el que presentar hojas del sistema. */
internal fun topViewController(): UIViewController? {
    var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (controller?.presentedViewController != null) controller = controller.presentedViewController
    return controller
}
