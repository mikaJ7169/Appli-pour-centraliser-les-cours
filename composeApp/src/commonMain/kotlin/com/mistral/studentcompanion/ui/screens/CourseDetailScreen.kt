package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.DriveFolderUpload
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mistral.studentcompanion.AppViewModel
import com.mistral.studentcompanion.data.CourseDocument
import com.mistral.studentcompanion.formatDateShort
import com.mistral.studentcompanion.shortCourseName

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CourseDetailScreen(viewModel: AppViewModel, courseId: Long, onBack: () -> Unit) {
    val courses by viewModel.courses.collectAsState()
    val documents by viewModel.documentsFor(courseId).collectAsState()
    val scanning by viewModel.scanning.collectAsState()
    val uploadError by viewModel.uploadError.collectAsState()
    val course = courses.firstOrNull { it.id == courseId }
    val courseDocs = documents.filter { it.courseId == courseId }

    var selectedFolder by remember { mutableStateOf("Général") }
    var showAddNote by remember { mutableStateOf(false) }
    var docToDelete by remember { mutableStateOf<com.mistral.studentcompanion.data.CourseDocument?>(null) }
    var viewerItem by remember { mutableStateOf<UiItem?>(null) }

    val folders = courseDocs.map { it.folder }.distinct()

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        course?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text("MATIÈRE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(shortCourseName(it.name), style = MaterialTheme.typography.displaySmall)
                    if (it.teacher.isNotBlank()) {
                        Text("Enseignant : ${it.teacher}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilledTonalButton(onClick = {
                if (course != null) {
                    viewModel.files.pickImage { viewModel.scanCourse(course, selectedFolder, it) }
                }
            }) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null)
                Text("  Scanner", style = MaterialTheme.typography.labelLarge)
            }
            FilledTonalButton(onClick = {
                viewModel.files.pickMedia { bytes, isVideo, _ ->
                    if (course != null) viewModel.attachCourseMedia(course, selectedFolder, bytes, isVideo)
                }
            }) {
                Icon(Icons.Filled.Videocam, contentDescription = null)
                Text("  Photo/Vidéo", style = MaterialTheme.typography.labelLarge)
            }
            FilledTonalButton(onClick = {
                viewModel.files.pickFile { bytes, name ->
                    if (course != null) viewModel.attachCourseFile(course, selectedFolder, bytes, name)
                }
            }) {
                Icon(Icons.Filled.UploadFile, contentDescription = null)
                Text("  Fichier", style = MaterialTheme.typography.labelLarge)
            }
            FilledTonalButton(onClick = {
                viewModel.files.pickMultipleFiles { files ->
                    if (course != null && files.isNotEmpty()) {
                        viewModel.attachCourseFiles(course, selectedFolder, files)
                    }
                }
            }) {
                Icon(Icons.Filled.DriveFolderUpload, contentDescription = null)
                Text("  Fichiers (multi)", style = MaterialTheme.typography.labelLarge)
            }
            FilledTonalButton(onClick = { showAddNote = true }) {
                Icon(Icons.Filled.PostAdd, contentDescription = null)
                Text("  Note", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (scanning) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator()
                Spacer(Modifier.padding(4.dp))
                Text("Reconnaissance du texte…")
            }
        }

        Spacer(Modifier.height(16.dp))
        uploadError?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(8.dp))

        FolderBrowser(
            folders = folders,
            selectedFolder = selectedFolder,
            onSelectFolder = { selectedFolder = it },
            onAddFolder = { selectedFolder = it },
            onDeleteFolder = { folder ->
                viewModel.mergeCourseFolder(courseId, folder)
                selectedFolder = "Général"
            },
            items = courseDocs
                .filter { it.folder == selectedFolder }
                .map { it.toUi() },
            onOpenItem = { item ->
                when {
                    item.kind == "photo" || isImageUrl(item.url) -> viewerItem = item
                    item.url.isBlank() && item.text.isNotBlank() -> viewerItem = item
                    else -> viewModel.openFile(item.url)
                }
            },
            onDeleteItem = { item ->
                courseDocs.firstOrNull { it.id == item.id }?.let { docToDelete = it }
            },
            onMoveItem = { item, folder ->
                courseDocs.firstOrNull { it.id == item.id }?.let { viewModel.moveCourseDocument(it, folder) }
            },
            onCopyItem = { item, folder ->
                courseDocs.firstOrNull { it.id == item.id }?.let { viewModel.copyCourseDocument(it, folder) }
            },
            onRenameItem = { item, name ->
                courseDocs.firstOrNull { it.id == item.id }?.let { viewModel.renameCourseDocument(it, name) }
            }
        )
    }

    viewerItem?.let { item ->
        MediaViewer(
            item,
            onDismiss = { viewerItem = null },
            onDownload = { viewModel.downloadFile(item.url, item.title.ifBlank { "fichier" }) }
        )
    }
    }
    docToDelete?.let { doc ->
        ConfirmDialog(
            message = "Supprimer \"${doc.title}\" ?",
            onConfirm = { viewModel.deleteCourseDocument(doc); docToDelete = null },
            onDismiss = { docToDelete = null }
        )
    }

    if (showAddNote) {
        AddCourseNoteDialog(
            onDismiss = { showAddNote = false },
            onConfirm = { title, text ->
                if (course != null) {
                    viewModel.addCourseItem(course, "note", selectedFolder, title, "", text)
                }
                showAddNote = false
            }
        )
    }
}

private fun CourseDocument.toUi() = UiItem(
    id = id,
    kind = kind,
    title = title,
    subtitle = formatDateShort(createdAt),
    text = ocrText,
    url = fileUrl
)

@Composable
private fun AddCourseNoteDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Contenu") },
                    minLines = 3
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank()) error = "Le titre est obligatoire."
                else onConfirm(title.trim(), text.trim())
            }) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
