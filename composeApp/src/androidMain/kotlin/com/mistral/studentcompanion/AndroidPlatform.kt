package com.mistral.studentcompanion

import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.mistral.studentcompanion.platform.BackupSaver
import com.mistral.studentcompanion.platform.FileGateway
import com.mistral.studentcompanion.platform.FileSaver
import com.mistral.studentcompanion.platform.Ocr
import com.mistral.studentcompanion.platform.UrlOpener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

class MlKitOcr : Ocr {
    override suspend fun recognize(bytes: ByteArray): String =
        withContext(Dispatchers.Default) {
            suspendCancellableCoroutine { cont ->
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                val image = InputImage.fromBitmap(bitmap, 0)
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    .process(image)
                    .addOnSuccessListener { text -> cont.resume(text.text) }
                    .addOnFailureListener { cont.resume("") }
            }
        }
}

class AndroidFileGateway(private val activity: ComponentActivity) : FileGateway {

    companion object {
        var pendingImage: ((ByteArray?) -> Unit)? = null
        var pendingMedia: ((ByteArray?, Boolean, String) -> Unit)? = null
        var pendingFile: ((ByteArray?, String?) -> Unit)? = null
        var pendingMultiple: ((List<Pair<ByteArray, String>>) -> Unit)? = null
        private const val CAPTURE_NAME = "pending_capture.jpg"
    }

    private val takePicture: ActivityResultLauncher<Uri> =
        activity.registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            val cb = pendingImage
            pendingImage = null
            if (success) cb?.invoke(pictureBytes()) else cb?.invoke(null)
        }

    private val pickMedia = activity.registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val cb = pendingMedia
        pendingMedia = null
        if (uri != null) {
            val isVideo = activity.contentResolver.getType(uri)?.startsWith("video") == true
            val ext = if (isVideo) "mp4" else "jpg"
            cb?.invoke(uriBytes(uri), isVideo, "media.$ext")
        } else {
            cb?.invoke(null, false, "")
        }
    }

    private val openDocument = activity.registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val cb = pendingFile
        pendingFile = null
        if (uri != null) {
            cb?.invoke(uriBytes(uri), displayNameOf(uri))
        } else {
            cb?.invoke(null, null)
        }
    }

    private val openMultiple = activity.registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val cb = pendingMultiple
        pendingMultiple = null
        val files = uris.mapNotNull { uri ->
            val bytes = uriBytes(uri) ?: return@mapNotNull null
            val name = displayNameOf(uri) ?: "fichier"
            bytes to name
        }
        cb?.invoke(files)
    }

    override fun pickMultipleFiles(onResult: (List<Pair<ByteArray, String>>) -> Unit) {
        pendingMultiple = onResult
        activity.runOnUiThread { openMultiple.launch(arrayOf("*/*")) }
    }

    private fun pictureBytes(): ByteArray? = runCatching {
        val file = File(activity.getFileStreamPath("scans"), CAPTURE_NAME)
        if (file.exists()) file.readBytes() else null
    }.getOrNull()

    private fun uriBytes(uri: Uri): ByteArray? = runCatching {
        activity.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    }.getOrNull()

    private fun displayNameOf(uri: Uri): String = runCatching {
        activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            } ?: uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
    }.getOrNull() ?: "fichier"

    override fun pickImage(onResult: (ByteArray?) -> Unit) {
        val dir = activity.getFileStreamPath("scans").apply { mkdirs() }
        val file = File(dir, CAPTURE_NAME)
        val uri = androidx.core.content.FileProvider.getUriForFile(
            activity, activity.packageName + ".fileprovider", file
        )
        pendingImage = onResult
        takePicture.launch(uri)
    }

    override fun pickMedia(onResult: (ByteArray?, isVideo: Boolean, fileName: String) -> Unit) {
        pendingMedia = onResult
        pickMedia.launch(
            androidx.activity.result.PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                .build()
        )
    }

    override fun pickFile(onResult: (ByteArray?, fileName: String?) -> Unit) {
        pendingFile = onResult
        openDocument.launch(arrayOf("*/*"))
    }

}

class AndroidUrlOpener(private val activity: ComponentActivity) : UrlOpener {

    override fun open(url: String) {
        when {
            url.startsWith("file:") -> openLocal(url)
            url.startsWith("http") -> Thread { runCatching { downloadAndOpen(url) } }.start()
            else -> runCatching {
                activity.startActivity(
                    android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse(url)
                    ).apply { addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                )
            }
        }
    }

    private fun openLocal(url: String) {
        val file = File(java.net.URI(url))
        openCached(file.name, file.readBytes())
    }

    private fun downloadAndOpen(url: String) {
        val bytes = java.net.URL(url).openStream().use { it.readBytes() }
        val name = url.substringAfterLast('/').substringBefore('?').ifBlank { "fichier" }
        openCached(name, bytes)
    }

    private fun openCached(name: String, bytes: ByteArray) {
        val ext = name.substringAfterLast('.', "").lowercase()
        val safe = "open_${System.currentTimeMillis()}${if (ext.isNotBlank()) ".$ext" else ""}"
        val file = File(activity.cacheDir, safe)
        file.writeBytes(bytes)
        val uri = androidx.core.content.FileProvider.getUriForFile(
            activity, activity.packageName + ".fileprovider", file
        )
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeFor(file.name))
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(android.content.Intent.createChooser(intent, "Ouvrir avec"))
    }

    private fun mimeFor(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        val system = android.webkit.MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(ext)
        if (system != null) return system
        return when (ext) {
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "glb" -> "model/gltf-binary"
            "gltf" -> "model/gltf+json"
            "obj", "ply", "dae" -> "model/vnd.collada+xml"
            "stl" -> "application/sla"
            "step", "stp" -> "application/step"
            "3mf" -> "model/3mf"
            "blend", "fbx", "skp" -> "application/octet-stream"
            "pdf" -> "application/pdf"
            "md" -> "text/markdown"
            else -> "*/*"
        }
    }
}

class AndroidFileSaver(private val activity: ComponentActivity) : FileSaver {

    override fun save(bytes: ByteArray, fileName: String): Boolean = runCatching {
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                put(android.provider.MediaStore.Downloads.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = activity.contentResolver.insert(
                android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
            ) ?: return@runCatching false
            activity.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return@runCatching false
        } else {
            @Suppress("DEPRECATION")
            val dir = android.os.Environment.getExternalStoragePublicDirectory(
                android.os.Environment.DIRECTORY_DOWNLOADS
            )
            dir.mkdirs()
            java.io.File(dir, fileName).writeBytes(bytes)
        }
        true
    }.getOrDefault(false)
}

class AndroidBackupSaver(private val activity: ComponentActivity) : BackupSaver {

    companion object {
        var pendingSave: ((ByteArray?) -> Unit)? = null
        var pendingBytes: ByteArray? = null
    }

    private val createDocument = activity.registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val cb = pendingSave
        val bytes = pendingBytes
        pendingSave = null
        pendingBytes = null
        if (uri == null) {
            cb?.invoke(null)
            return@registerForActivityResult
        }
        val ok = runCatching {
            activity.contentResolver.openOutputStream(uri)?.use { out -> out.write(bytes ?: ByteArray(0)) }
            true
        }.getOrDefault(false)
        cb?.invoke(if (ok) bytes else null)
    }

    override fun saveBackup(bytes: ByteArray, onDone: (Boolean) -> Unit) {
        pendingSave = { saved -> onDone(saved != null) }
        pendingBytes = bytes
        activity.runOnUiThread {
            createDocument.launch("ALTEGO-sauvegarde.zip")
        }
    }
}
