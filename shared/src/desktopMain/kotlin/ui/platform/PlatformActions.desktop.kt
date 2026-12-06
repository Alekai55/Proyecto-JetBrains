package com.carcheck.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.io.File

/** Desktop: save and open dialogs from AWT, and the system clipboard. */
@Composable
actual fun rememberPlatformActions(onFilePicked: (String) -> Unit): PlatformActions {
    val callback = rememberUpdatedState(onFilePicked)
    return remember {
        object : PlatformActions {
            override fun shareFile(fileName: String, content: String) {
                val dialog = FileDialog(null as Frame?, fileName, FileDialog.SAVE).apply {
                    file = fileName
                    isVisible = true
                }
                val name = dialog.file ?: return
                File(dialog.directory, name).writeText(content)
            }

            override fun copyText(text: String) {
                Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
            }

            override fun pasteText(): String? = runCatching {
                Toolkit.getDefaultToolkit().systemClipboard.getData(DataFlavor.stringFlavor) as? String
            }.getOrNull()

            override val pickFile: (() -> Unit) = {
                val dialog = FileDialog(null as Frame?, "Car Check", FileDialog.LOAD).apply { isVisible = true }
                dialog.file?.let { callback.value(File(dialog.directory, it).readText()) }
            }
        }
    }
}
