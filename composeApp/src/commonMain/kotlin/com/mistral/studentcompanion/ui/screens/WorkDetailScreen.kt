package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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

private fun kindLabel(kind: String) = when (kind) {
    "photo" -> "Photo"
    "video" -> "Vidéo"
    "file" -> "Fichier"
    else -> "Note"
}

private fun kindIcon(kind: String) = when (kind) {
    "photo" -> Icons.Filled.PhotoCamera
    "video" -> Icons.Filled.Videocam
    "file" -> Icons.Filled.InsertDriveFile
    else -> Icons.AutoMirrored.Filled.Notes
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkDetailScreen(viewModel: AppViewModel, periodId: Long) {
    val periods by viewModel.workPeriods.collectAsState()
    val workItems by viewModel.workItemsFor(periodId).collectAsState()
    val period = periods.firstOrNull { it.id == periodId }
    val items = workItems.filter { it.periodId == periodId }

    var filter by remember { mutableStateOf("all") }
    var showAddNote by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        period?.let {
            Text(it.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${it.company} · du ${formatDateShort(it.startDate)} au ${formatDateShort(it.endDate)}",
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = {
                viewModel.files.pickMedia { bytes, isVideo, _ ->
                    viewModel.attachWorkMedia(period, bytes, isVideo)
                }
            }) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                Text("  Photo/Vidéo", style = MaterialTheme.typography.labelLarge)
            }
            FilledTonalButton(onClick = {
                viewModel.files.pickFile { bytes, name ->
                    viewModel.attachWorkFile(period, bytes, name)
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

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "all" to "Tout", "photo" to "Photos", "video" to "Vidéos",
                "file" to "Fichiers", "note" to "Notes"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
                    label = { Text(label) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            Text(
                "Rien pour le moment. Ajoute photos, vidéos, fichiers et notes pour ton compte rendu.",
                style = MaterialTheme.typography.bodySmall
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(
                items.filter { filter == "all" || it.kind == filter },
                key = { it.id }
            ) { item ->
                WorkItemRow(item, onOpen = { viewModel.openFile(item.fileUrl) }) {
                    viewModel.deleteWorkItem(item)
                }
            }
        }
    }

    if (showAddNote) {
        AddNoteDialog(
            onDismiss = { showAddNote = false },
            onConfirm = { title, text ->
                viewModel.addWorkItem(
                    WorkItem(periodId = periodId, kind = "note", title = title, text = text)
                )
                showAddNote = false
            }
        )
    }
}

@Composable
private fun WorkItemRow(item: WorkItem, onOpen: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(kindIcon(item.kind), contentDescription = kindLabel(item.kind))
                Column(Modifier.padding(start = 8.dp)) {
                    Text("${kindLabel(item.kind)} · ${item.title}", style = MaterialTheme.typography.bodyMedium)
                    if (item.text.isNotBlank()) {
                        Text(item.text, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                    }
                }
            }
            Row {
                if (item.fileUrl.isNotBlank()) {
                    IconButton(onClick = onOpen) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = "Ouvrir")
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
                }
            }
        }
    }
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
                if (title.isBlank()) {
                    error = "Le titre est obligatoire."
                } else {
                    onConfirm(title.trim(), text.trim())
                }
            }) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
