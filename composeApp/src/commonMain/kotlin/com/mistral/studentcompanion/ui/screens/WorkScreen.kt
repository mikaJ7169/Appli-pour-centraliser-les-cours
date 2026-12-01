package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.mistral.studentcompanion.data.WorkPeriod
import com.mistral.studentcompanion.formatDateShort
import com.mistral.studentcompanion.parseDateOnly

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
fun WorkScreen(viewModel: AppViewModel) {
    val periods by viewModel.workPeriods.collectAsState()
    var showAddPeriod by remember { mutableStateOf(false) }
    var openPeriod by remember { mutableStateOf<WorkPeriod?>(null) }
    var showAddNote by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddPeriod = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Ajouter une période")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (periods.isEmpty()) {
                Text("Aucune période en entreprise. Ajoute ta période d'alternance avec le bouton +.")
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(periods, key = { it.id }) { period ->
                    val open = openPeriod?.id == period.id
                    Card(Modifier.fillMaxWidth(), onClick = { openPeriod = if (open) null else period }) {
                        Column(Modifier.padding(16.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Work, contentDescription = null)
                                    Text(
                                        period.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteWorkPeriod(period) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
                                }
                            }
                            Text(
                                "${period.company} · du ${formatDateShort(period.startDate)} au ${formatDateShort(period.endDate)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (open) {
                                PeriodContent(viewModel, period, onAddNote = { showAddNote = true })
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        viewModel.files.pickMedia { bytes, isVideo, _ ->
                                            viewModel.attachWorkMedia(period, bytes, isVideo)
                                        }
                                    }) { Text("📷 Photo/Vidéo") }
                                    TextButton(onClick = {
                                        viewModel.files.pickFile { bytes, name ->
                                            viewModel.attachWorkFile(period, bytes, name)
                                        }
                                    }) { Text("📎 Fichier") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPeriod) {
        AddPeriodDialog(
            onDismiss = { showAddPeriod = false },
            onConfirm = { period ->
                viewModel.addWorkPeriod(period)
                showAddPeriod = false
            }
        )
    }

    if (showAddNote) {
        AddNoteDialog(
            onDismiss = { showAddNote = false },
            onConfirm = { title, text ->
                val period = openPeriod
                if (period != null) {
                    viewModel.addWorkItem(
                        WorkItem(periodId = period.id, kind = "note", title = title, text = text)
                    )
                }
                showAddNote = false
            }
        )
    }
}

@Composable
private fun PeriodContent(
    viewModel: AppViewModel,
    period: WorkPeriod,
    onAddNote: () -> Unit
) {
    val items by viewModel.workItemsFor(period.id).collectAsState()
    Text(
        "Photos, vidéos, fichiers et notes pour ton compte rendu :",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 8.dp)
    )
    if (items.isEmpty()) {
        Text("Rien pour le moment.", style = MaterialTheme.typography.bodySmall)
    }
    items.forEach { item ->
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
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
            IconButton(onClick = { viewModel.deleteWorkItem(item) }) {
                Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
            }
        }
    }
    TextButton(onClick = onAddNote) { Text("📝 Nouvelle note") }
}

@Composable
private fun AddPeriodDialog(onDismiss: () -> Unit, onConfirm: (WorkPeriod) -> Unit) {
    var title by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("") }
    var end by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle période en entreprise") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Intitulé (ex: Alternance 2025-2026)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Entreprise") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = start,
                    onValueChange = { start = it },
                    label = { Text("Début (jj/mm/aaaa)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = end,
                    onValueChange = { end = it },
                    label = { Text("Fin (jj/mm/aaaa)") },
                    singleLine = true
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val s = parseDateOnly(start)
                val e = parseDateOnly(end)
                when {
                    title.isBlank() -> error = "L'intitulé est obligatoire."
                    s == null || e == null -> error = "Format attendu : jj/mm/aaaa"
                    else -> onConfirm(
                        WorkPeriod(
                            title = title.trim(),
                            company = company.trim(),
                            startDate = s,
                            endDate = e
                        )
                    )
                }
            }) { Text("Ajouter") }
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
