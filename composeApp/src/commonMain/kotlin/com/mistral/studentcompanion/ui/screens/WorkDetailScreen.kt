package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.DriveFolderUpload
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mistral.studentcompanion.AppViewModel
import com.mistral.studentcompanion.data.WorkItem
import com.mistral.studentcompanion.formatDateShort
import com.mistral.studentcompanion.parseDateOnly

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkDetailScreen(viewModel: AppViewModel, periodId: Long, onBack: () -> Unit) {
    val periods by viewModel.workPeriods.collectAsState()
    val workItems by viewModel.workItemsFor(periodId).collectAsState()
    val allTasks by viewModel.workTasks.collectAsState()
    val uploadError by viewModel.uploadError.collectAsState()
    val period = periods.firstOrNull { it.id == periodId }
    val items = workItems.filter { it.periodId == periodId }
    val tasks = allTasks.filter { it.periodId == periodId }

    var selectedFolder by remember { mutableStateOf("Général") }
    var showAddNote by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }
    var showEditProject by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<com.mistral.studentcompanion.data.WorkItem?>(null) }
    var viewerItem by remember { mutableStateOf<UiItem?>(null) }
    var taskToDelete by remember { mutableStateOf<com.mistral.studentcompanion.data.WorkTask?>(null) }

    val folders = items.map { it.folder }.distinct()

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        if (period == null) {
            androidx.compose.material3.FilledTonalIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
            }
        }
        period?.let { p -> Box(Modifier.fillMaxWidth().height(220.dp)) {
            if (p.coverUrl.isNotBlank()) {
                RemoteImage(
                    url = p.coverUrl,
                    contentDescription = "Photo de couverture",
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            1.0f to MaterialTheme.colorScheme.background
                        )
                    )
                )
            }
            Column(Modifier.align(Alignment.BottomStart)) {
                Text("PROJET", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(p.title, style = MaterialTheme.typography.displaySmall)
                Text(
                    listOfNotNull(
                        p.company.ifBlank { null },
                        if (p.startDate > 0) "du ${formatDateShort(p.startDate)}" +
                            if (p.endDate > 0) " au ${formatDateShort(p.endDate)}" else "" else null
                    ).joinToString(" · ").ifBlank { " " },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.FilledTonalIconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
            }
            androidx.compose.material3.FilledTonalIconButton(
                onClick = { showEditProject = true },
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "Modifier le projet")
            }
        } }
        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilledTonalButton(onClick = {
                viewModel.files.pickImage { bytes ->
                    if (period != null) viewModel.attachWorkScan(period, selectedFolder, bytes)
                }
            }) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null)
                Text("  Scanner", style = MaterialTheme.typography.labelLarge)
            }
            FilledTonalButton(onClick = {
                viewModel.files.pickMedia { bytes, isVideo, _ ->
                    if (period != null) viewModel.attachWorkMedia(period, selectedFolder, bytes, isVideo)
                }
            }) {
                Icon(Icons.Filled.Videocam, contentDescription = null)
                Text("  Photo/Vidéo", style = MaterialTheme.typography.labelLarge)
            }
            FilledTonalButton(onClick = {
                viewModel.files.pickFile { bytes, name ->
                    if (period != null) viewModel.attachWorkFile(period, selectedFolder, bytes, name)
                }
            }) {
                Icon(Icons.Filled.UploadFile, contentDescription = null)
                Text("  Fichier", style = MaterialTheme.typography.labelLarge)
            }
            FilledTonalButton(onClick = {
                viewModel.files.pickMultipleFiles { files ->
                    if (period != null && files.isNotEmpty()) {
                        viewModel.attachWorkFiles(period, selectedFolder, files)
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

        Spacer(Modifier.height(12.dp))

        Spacer(Modifier.height(16.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tâches (${tasks.count { it.done }}/${tasks.size})", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { showAddTask = true }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(" Ajouter")
            }
        }
        tasks.forEach { task ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(
                        checked = task.done,
                        onCheckedChange = { viewModel.toggleTask(task) }
                    )
                    Text(
                        task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(onClick = { taskToDelete = task }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
                }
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
                viewModel.mergeWorkFolder(periodId, folder)
                selectedFolder = "Général"
            },
            items = items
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
                items.firstOrNull { it.id == item.id }?.let { itemToDelete = it }
            },
            onMoveItem = { item, folder ->
                items.firstOrNull { it.id == item.id }?.let { viewModel.moveWorkItem(it, folder) }
            },
            onCopyItem = { item, folder ->
                items.firstOrNull { it.id == item.id }?.let { viewModel.copyWorkItem(it, folder) }
            },
            onRenameItem = { item, name ->
                items.firstOrNull { it.id == item.id }?.let { viewModel.renameWorkItem(it, name) }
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
    itemToDelete?.let { item ->
        ConfirmDialog(
            message = "Supprimer \"${item.title}\" ?",
            onConfirm = { viewModel.deleteWorkItem(item); itemToDelete = null },
            onDismiss = { itemToDelete = null }
        )
    }

    taskToDelete?.let { task ->
        ConfirmDialog(
            message = "Supprimer la tâche \"${task.title}\" ?",
            onConfirm = { viewModel.deleteTask(task); taskToDelete = null },
            onDismiss = { taskToDelete = null }
        )
    }

    if (showEditProject && period != null) {
        EditProjectDialog(
            period = period,
            onDismiss = { showEditProject = false },
            onSave = { updated ->
                viewModel.updatePeriod(updated)
                showEditProject = false
            },
            onPickCoverRequest = {
                viewModel.files.pickMedia { bytes, _, _ -> viewModel.setPeriodCover(period, bytes) }
            }
        )
    }

    if (showAddTask) {
        AddTaskDialog(
            onDismiss = { showAddTask = false },
            onConfirm = { title ->
                viewModel.addTask(periodId, title)
                showAddTask = false
            }
        )
    }

    if (showAddNote) {
        AddNoteDialog(
            onDismiss = { showAddNote = false },
            onConfirm = { title, text ->
                viewModel.addWorkItem(
                    WorkItem(
                        periodId = periodId,
                        kind = "note",
                        folder = selectedFolder,
                        title = title,
                        text = text
                    )
                )
                showAddNote = false
            }
        )
    }
}

private fun WorkItem.toUi() = UiItem(
    id = id,
    kind = kind,
    title = title,
    subtitle = formatDateShort(createdAt),
    text = text,
    url = fileUrl
)

@Composable
private fun EditProjectDialog(
    period: com.mistral.studentcompanion.data.WorkPeriod,
    onDismiss: () -> Unit,
    onSave: (com.mistral.studentcompanion.data.WorkPeriod) -> Unit,
    onPickCoverRequest: () -> Unit
) {
    var title by remember { mutableStateOf(period.title) }
    var company by remember { mutableStateOf(period.company) }
    var start by remember { mutableStateOf(if (period.startDate > 0) formatDateShort(period.startDate) else "") }
    var end by remember { mutableStateOf(if (period.endDate > 0) formatDateShort(period.endDate) else "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modifier le projet") },
        text = {
            androidx.compose.foundation.layout.Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Intitulé") },
                    singleLine = true
                )
                androidx.compose.material3.OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Entreprise (optionnel)") },
                    singleLine = true
                )
                androidx.compose.material3.OutlinedTextField(
                    value = start,
                    onValueChange = { start = it },
                    label = { Text("Début (jj/mm/aaaa, optionnel)") },
                    singleLine = true
                )
                androidx.compose.material3.OutlinedTextField(
                    value = end,
                    onValueChange = { end = it },
                    label = { Text("Fin (jj/mm/aaaa, optionnel)") },
                    singleLine = true
                )
                androidx.compose.material3.TextButton(onClick = {
                    onDismiss()
                    onPickCoverRequest()
                }) { Text("Changer la photo de couverture") }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    title.isBlank() -> error = "L'intitulé est obligatoire."
                    start.isNotBlank() && parseDateOnly(start) == null -> error = "Format : jj/mm/aaaa"
                    end.isNotBlank() && parseDateOnly(end) == null -> error = "Format : jj/mm/aaaa"
                    else -> onSave(
                        period.copy(
                            title = title.trim(),
                            company = company.trim(),
                            startDate = parseDateOnly(start) ?: 0L,
                            endDate = parseDateOnly(end) ?: 0L
                        )
                    )
                }
            }) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
private fun AddTaskDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var title by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle tâche") },
        text = {
            androidx.compose.foundation.layout.Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Que reste-t-il à faire ?") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank()) onConfirm(title.trim()) },
                enabled = title.isNotBlank()
            ) { Text("Ajouter") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
private fun AddNoteDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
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
                    label = { Text("Contenu (travaux, observations, résultats…)") },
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
