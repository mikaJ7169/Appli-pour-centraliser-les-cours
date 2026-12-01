package com.mistral.studentcompanion

import java.io.File
import java.util.Properties

class AppSettings(private val file: File) {

    private val props = Properties()

    init {
        file.parentFile?.mkdirs()
        if (file.exists()) {
            runCatching { file.inputStream().use { props.load(it) } }
        }
    }

    fun get(key: String): String? = props.getProperty(key)?.takeIf { it.isNotBlank() }

    fun set(key: String, value: String?) {
        if (value == null) props.remove(key) else props.setProperty(key, value)
        save()
    }

    private fun save() {
        runCatching { file.outputStream().use { props.store(it, "ALTEGO settings") } }
    }
}
