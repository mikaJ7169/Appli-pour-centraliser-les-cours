package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PostAdd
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mistral.studentcompanion.AppViewModel
import com.mistral.studentcompanion.data.WorkItem
import com.mistral.studentcompanion.formatDateShort

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkDetailScreen(viewModel: AppViewModel, periodId: Long) {
    val periods by viewModel.workPeriods.collectAsState()
    val workItems by viewModel.workItemsFor(periodId).collectAsState()
    val allTasks by viewModel.workTasks.collectAsState()
    val period = periods.firstOrNull { it.id == periodId }
    val items = workItems.filter { it.periodId == periodId }
    val tasks = allTasks.filter { it.periodId == periodId }

    var selectedFolder by remember { mutableStateOf("Général") }
    var showAddNote by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }

    val folders = items.map { it.folder }.distinct()

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        period?.let {
            Text("PROJET", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(it.title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 4.dp))
            Text(
                "${it.company} · du ${formatDateShort(it.startDate)} au ${formatDateShort(it.endDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            FilledTonalButton(onClick = { showAddNote = true }) {
                Icon(Icons.Filled.PostAdd, contentDescription = null)
                Text("  Note", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (period != null) {
            TextButton(onClick = {
                viewModel.files.pickMedia { bytes, _, _ -> viewModel.setPeriodCover(period, bytes) }
            }) { Text("🖼 Choisir la photo de couverture") }
        }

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
                IconButton(onClick = { viewModel.deleteTask(task) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
                }
            }
        }

        Spacer(Modifier.height(16.dp))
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
            onOpenItem = { viewModel.openFile(it.url) },
            onDeleteItem = { item ->
                items.firstOrNull { it.id == item.id }?.let { viewModel.deleteWorkItem(it) }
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
