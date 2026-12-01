package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

data class UiItem(
    val id: Long,
    val kind: String,
    val title: String,
    val subtitle: String,
    val text: String,
    val url: String
)

fun defaultKindIcon(kind: String): ImageVector = when (kind) {
    "photo" -> Icons.Filled.PhotoCamera
    "video" -> Icons.Filled.Videocam
    "file" -> Icons.Filled.InsertDriveFile
    "note" -> Icons.AutoMirrored.Filled.Notes
    else -> Icons.Filled.Description
}

fun defaultKindLabel(kind: String) = when (kind) {
    "photo" -> "Photo"
    "video" -> "Vidéo"
    "file" -> "Fichier"
    "note" -> "Note"
    else -> "Document"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderBrowser(
    folders: List<String>,
    selectedFolder: String,
    onSelectFolder: (String) -> Unit,
    onAddFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    items: List<UiItem>,
    onOpenItem: (UiItem) -> Unit,
    onDeleteItem: (UiItem) -> Unit
) {
    var showAddFolder by remember { mutableStateOf(false) }
    val extraFolders = remember { mutableStateListOf<String>() }
    val uniqueFolders = (listOf("Général") + folders + extraFolders).distinct()

    Column {
        Text("Dossiers", style = MaterialTheme.typography.titleMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            uniqueFolders.forEach { folder ->
                FilterChip(
                    selected = selectedFolder == folder,
                    onClick = { onSelectFolder(folder) },
                    label = { Text(folder) },
                    leadingIcon = if (folder != "Général" && folder == selectedFolder) {
                        {
                            IconButton(onClick = {
                                onDeleteFolder(folder)
                                extraFolders.remove(folder)
                            }, modifier = Modifier.padding(0.dp)) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Supprimer le dossier",
                                    modifier = Modifier.padding(0.dp)
                                )
                            }
                        }
                    } else null
                )
            }
            FilterChip(
                selected = false,
                onClick = { showAddFolder = true },
                label = { Text("+ Dossier") },
                leadingIcon = {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = null)
                }
            )
        }

        if (items.isEmpty()) {
            Text("Dossier vide.", style = MaterialTheme.typography.bodySmall)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { item ->
                ItemRow(item, onOpen = { onOpenItem(item) }, onDelete = { onDeleteItem(item) })
            }
        }
    }

    if (showAddFolder) {
        NewFolderDialog(
            existing = uniqueFolders,
            onDismiss = { showAddFolder = false },
            onConfirm = { name ->
                extraFolders.add(name)
                onAddFolder(name)
                showAddFolder = false
            }
        )
    }
}

@Composable
private fun ItemRow(item: UiItem, onOpen: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().fadeIn()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(defaultKindIcon(item.kind), contentDescription = defaultKindLabel(item.kind))
                Column(Modifier.padding(start = 8.dp)) {
                    Text(
                        "${defaultKindLabel(item.kind)} · ${item.title}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (item.subtitle.isNotBlank()) {
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                    if (item.text.isNotBlank()) {
                        Text(item.text, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                    }
                }
            }
            Row {
                if (item.url.isNotBlank()) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewFolderDialog(existing: List<String>, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouveau dossier") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom du dossier (ex: Chapitre 3, CR avril…)") },
                    singleLine = true
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    name.isBlank() -> error = "Le nom est obligatoire."
                    name.trim() in existing -> error = "Ce dossier existe déjà."
                    else -> onConfirm(name.trim())
                }
            }) { Text("Créer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
