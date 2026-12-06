package com.carcheck.ui.platform

import androidx.compose.runtime.Composable

/** What the shared UI needs from each operating system to move backup files in and out. */
interface PlatformActions {
    /** Hands a file to the system: share sheet on Android and iOS, save dialog on desktop. */
    fun shareFile(fileName: String, content: String)

    fun copyText(text: String)

    fun pasteText(): String?

    /** Opens a file chooser and reports the file's text through `onFilePicked`; `null` if the platform has none. */
    val pickFile: (() -> Unit)?
}

/** Each platform implements this with its own APIs: `androidMain`, `iosMain` and `desktopMain`. */
@Composable
expect fun rememberPlatformActions(onFilePicked: (String) -> Unit): PlatformActions
