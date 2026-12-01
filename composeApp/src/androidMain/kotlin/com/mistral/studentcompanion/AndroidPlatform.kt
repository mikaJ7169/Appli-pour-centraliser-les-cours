package com.mistral.studentcompanion

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.mistral.studentcompanion.platform.FileGateway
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
            val name = uri.lastPathSegment ?: "fichier"
            cb?.invoke(uriBytes(uri), name)
        } else {
            cb?.invoke(null, null)
        }
    }

    private fun pictureBytes(): ByteArray? = runCatching {
        val file = File(activity.getFileStreamPath("scans"), CAPTURE_NAME)
        if (file.exists()) file.readBytes() else null
    }.getOrNull()

    private fun uriBytes(uri: Uri): ByteArray? = runCatching {
        activity.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    }.getOrNull()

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
        runCatching {
            val intent = if (url.startsWith("file://")) {
                val file = File(android.net.Uri.parse(url).path ?: return)
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    activity, activity.packageName + ".fileprovider", file
                )
                android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mimeFor(file.name))
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).apply {
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            activity.startActivity(intent)
        }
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
            "glb", "gltf" -> "model/gltf-binary"
            "obj" -> "text/plain"
            "stl" -> "application/sla"
            "step", "stp" -> "application/step"
            "md" -> "text/markdown"
            else -> "*/*"
        }
    }
}
