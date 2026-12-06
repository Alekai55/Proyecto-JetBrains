package com.carcheck.ui.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

/**
 * Android: the share sheet with a real `.json` file (through a FileProvider declared by the app
 * with the authority `<applicationId>.backup`), the Storage Access Framework to open one, and the clipboard.
 */
@Composable
actual fun rememberPlatformActions(onFilePicked: (String) -> Unit): PlatformActions {
    val context = LocalContext.current
    val callback = rememberUpdatedState(onFilePicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use { stream -> callback.value(stream.bufferedReader().readText()) }
        }
    }
    return remember(context) {
        object : PlatformActions {
            override fun shareFile(fileName: String, content: String) {
                val file = File(context.cacheDir, "backups/$fileName").apply {
                    parentFile?.mkdirs()
                    writeText(content)
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.backup", file)
                val send = Intent(Intent.ACTION_SEND)
                    .setType("application/json")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, fileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }

            override fun copyText(text: String) {
                clipboard().setPrimaryClip(ClipData.newPlainText("Car Check", text))
            }

            override fun pasteText(): String? = clipboard().primaryClip?.takeIf {
                it.itemCount > 0
            }?.getItemAt(0)?.coerceToText(context)?.toString()

            override val pickFile: (() -> Unit) = { launcher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }

            private fun clipboard() = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        }
    }
}
