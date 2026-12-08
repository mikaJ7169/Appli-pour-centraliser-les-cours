package com.mistral.studentcompanion.platform

import com.mistral.studentcompanion.data.Reminder

interface Ocr {
    suspend fun recognize(bytes: ByteArray): String
}

interface FileGateway {
    fun pickImage(onResult: (bytes: ByteArray?) -> Unit)
    fun pickMedia(onResult: (bytes: ByteArray?, isVideo: Boolean, fileName: String) -> Unit)
    fun pickFile(onResult: (bytes: ByteArray?, fileName: String?) -> Unit)
    fun pickMultipleFiles(onResult: (files: List<Pair<ByteArray, String>>) -> Unit)
}

interface Notifier {
    fun schedule(reminder: Reminder)
    fun cancel(reminder: Reminder)
    fun rescheduleAll(reminders: List<Reminder>)
}

interface UrlOpener {
    fun open(url: String)
}

interface FileSaver {
    fun save(bytes: ByteArray, fileName: String): Boolean
}

interface BackupSaver {
    fun saveBackup(bytes: ByteArray, onDone: (Boolean) -> Unit)
}

interface OAuthBrowser {
    fun open(url: String)
}

interface OAuthListener {
    fun start(): String
    fun stop()
}
