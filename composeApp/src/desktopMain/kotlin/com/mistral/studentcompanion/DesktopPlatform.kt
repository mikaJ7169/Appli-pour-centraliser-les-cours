package com.mistral.studentcompanion

import com.mistral.studentcompanion.data.Reminder
import com.mistral.studentcompanion.platform.BackupSaver
import com.mistral.studentcompanion.platform.FileGateway
import com.mistral.studentcompanion.platform.FileSaver
import com.mistral.studentcompanion.platform.Ocr
import com.mistral.studentcompanion.platform.UrlOpener
import java.awt.SystemTray
import java.awt.TrayIcon
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

class NoopOcr : Ocr {
    override suspend fun recognize(bytes: ByteArray): String = ""
}

class DesktopFileGateway : FileGateway {

    private fun choose(
        filter: FileNameExtensionFilter?,
        onResult: (File?) -> Unit
    ) {
        SwingUtilities.invokeLater {
            val chooser = JFileChooser()
            if (filter != null) chooser.fileFilter = filter
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                onResult(chooser.selectedFile)
            } else {
                onResult(null)
            }
        }
    }

    override fun pickImage(onResult: (ByteArray?) -> Unit) {
        choose(FileNameExtensionFilter("Images (jpg, png)", "jpg", "jpeg", "png")) { file ->
            onResult(file?.let { runCatching { it.readBytes() }.getOrNull() })
        }
    }

    override fun pickMedia(onResult: (ByteArray?, isVideo: Boolean, fileName: String) -> Unit) {
        choose(FileNameExtensionFilter("Photos et vidéos", "jpg", "jpeg", "png", "mp4", "mov", "avi")) { file ->
            if (file == null) {
                onResult(null, false, "")
            } else {
                val isVideo = file.extension.lowercase() in listOf("mp4", "mov", "avi")
                val bytes = runCatching { file.readBytes() }.getOrNull()
                onResult(bytes, isVideo, file.name)
            }
        }
    }

    override fun pickFile(onResult: (ByteArray?, fileName: String?) -> Unit) {
        choose(null) { file ->
            onResult(file?.let { runCatching { it.readBytes() }.getOrNull() }, file?.name)
        }
    }

    override fun pickMultipleFiles(onResult: (List<Pair<ByteArray, String>>) -> Unit) {
        SwingUtilities.invokeLater {
            val chooser = JFileChooser()
            chooser.isMultiSelectionEnabled = true
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                onResult(chooser.selectedFiles.mapNotNull { f ->
                    runCatching { f.readBytes() to f.name }.getOrNull()
                })
            } else {
                onResult(emptyList())
            }
        }
    }
}

class DesktopNotifier : com.mistral.studentcompanion.platform.Notifier {

    private val scheduler = Executors.newScheduledThreadPool(1)
    private val tasks = ConcurrentHashMap<Long, ScheduledFuture<*>>()

    private fun show(title: String, message: String) {
        runCatching {
            val tray = SystemTray.getSystemTray()
            val image = ImageIO.read(DesktopNotifier::class.java.getResourceAsStream("/tray.png"))
                ?: return
            val icon = TrayIcon(image, title)
            icon.isImageAutoSize = true
            tray.add(icon)
            icon.displayMessage(title, message, TrayIcon.MessageType.INFO)
            scheduler.schedule({ runCatching { tray.remove(icon) } }, 30, TimeUnit.SECONDS)
        }
    }

    override fun schedule(reminder: Reminder) {
        val delay = reminder.timestamp - System.currentTimeMillis()
        if (delay <= 0) return
        tasks[reminder.id] = scheduler.schedule({
            tasks.remove(reminder.id)
            show(reminder.title, reminder.message)
        }, delay, TimeUnit.MILLISECONDS)
    }

    override fun cancel(reminder: Reminder) {
        tasks.remove(reminder.id)?.cancel(false)
    }

    override fun rescheduleAll(reminders: List<Reminder>) {
        tasks.values.forEach { it.cancel(false) }
        tasks.clear()
        reminders.forEach { schedule(it) }
    }
}

class DesktopUrlOpener : UrlOpener {
    override fun open(url: String) {
        runCatching {
            if (java.awt.Desktop.isDesktopSupported()) {
                val desktop = java.awt.Desktop.getDesktop()
                if (url.startsWith("file")) {
                    desktop.open(File(java.net.URI(url)))
                } else {
                    desktop.browse(java.net.URI(url))
                }
            }
        }
    }
}

class DesktopFileSaver : FileSaver {

    override fun save(bytes: ByteArray, fileName: String): Boolean = runCatching {
        val dir = File(System.getProperty("user.home"), "Downloads")
        dir.mkdirs()
        var target = File(dir, fileName)
        var n = 1
        val base = fileName.substringBeforeLast('.', fileName)
        val ext = if (fileName.contains('.')) "." + fileName.substringAfterLast('.') else ""
        while (target.exists()) {
            target = File(dir, "$base ($n)$ext")
            n++
        }
        target.writeBytes(bytes)
        true
    }.getOrDefault(false)
}

class DesktopBackupSaver : BackupSaver {

    override fun saveBackup(bytes: ByteArray, onDone: (Boolean) -> Unit) {
        javax.swing.SwingUtilities.invokeLater {
            val chooser = JFileChooser()
            chooser.selectedFile = File("ALTEGO-sauvegarde.zip")
            val result = chooser.showSaveDialog(null)
            if (result == JFileChooser.APPROVE_OPTION) {
                val ok = runCatching {
                    chooser.selectedFile.writeBytes(bytes)
                    true
                }.getOrDefault(false)
                onDone(ok)
            } else {
                onDone(false)
            }
        }
    }
}
