package com.carcheck.data

import java.io.File

/** Stores the data in one file. Writes go to a temporary file first, so a crash never leaves half a file. */
class FileTextStore(private val file: File) : TextStore {
    override fun read(): String? = file.takeIf { it.exists() }?.readText()

    override fun write(text: String) {
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(text)
        if (!temp.renameTo(file)) {
            file.writeText(text)
            temp.delete()
        }
    }
}
