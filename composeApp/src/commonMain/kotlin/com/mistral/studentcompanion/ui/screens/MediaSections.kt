package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Surface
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
    onDeleteItem: (UiItem) -> Unit,
    onMoveItem: (UiItem, String) -> Unit,
    onCopyItem: (UiItem, String) -> Unit,
    onRenameItem: (UiItem, String) -> Unit
) {
    var showAddFolder by remember { mutableStateOf(false) }
    var folderToDelete by remember { mutableStateOf<String?>(null) }
    var actionItem by remember { mutableStateOf<UiItem?>(null) }
    var pendingFolderAction by remember { mutableStateOf<String?>(null) }
    var renameItem by remember { mutableStateOf<UiItem?>(null) }
    val extraFolders = remember { mutableStateListOf<String>() }
    val uniqueFolders = (listOf("Général") + folders + extraFolders).distinct()

    var currentFolder by remember { mutableStateOf(selectedFolder) }
    androidx.compose.runtime.LaunchedEffect(selectedFolder) { currentFolder = selectedFolder }

    fun childFolders(parent: String): List<String> {
        val prefix = if (parent == "Général") "" else "$parent/"
        return uniqueFolders.filter { f ->
            if (f == "Général") return@filter false
            if (prefix.isEmpty()) !f.contains('/')
            else f.startsWith(prefix) && f.removePrefix(prefix).isNotEmpty() &&
                !f.removePrefix(prefix).contains('/')
        }
    }

    fun navigate(folder: String) {
        currentFolder = folder
        onSelectFolder(folder)
    }

    Column {
        Text("Dossiers", style = MaterialTheme.typography.titleMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp)
        ) {
            FolderChip(
                label = "Général",
                selected = currentFolder == "Général",
                onClick = { navigate("Général") },
                onLongClick = null
            )
            if (currentFolder != "Général") {
                var acc = ""
                currentFolder.split('/').forEach { segment ->
                    acc = if (acc.isEmpty()) segment else "$acc/$segment"
                    val target = acc
                    FolderChip(
                        label = segment,
                        selected = true,
                        onClick = { navigate(target) },
                        onLongClick = null
                    )
                }
            }
            FolderChip(
                label = "+ Dossier",
                selected = false,
                onClick = { showAddFolder = true },
                onLongClick = null
            )
        }
        val children = childFolders(currentFolder)
        if (children.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 4.dp)
            ) {
                children.forEach { folder ->
                    FolderChip(
                        label = if (currentFolder == "Général") folder else folder.removePrefix("$currentFolder/"),
                        selected = false,
                        onClick = { navigate(folder) },
                        onLongClick = { folderToDelete = folder }
                    )
                }
            }
        }

        if (items.isEmpty()) {
            Text("Dossier vide.", style = MaterialTheme.typography.bodySmall)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { item ->
                ItemRow(
                    item,
                    onOpen = { onOpenItem(item) },
                    onDelete = { actionItem = item }
                )
            }
        }
    }

    actionItem?.let { item ->
        AlertDialog(
            onDismissRequest = { actionItem = null },
            title = { Text(item.title) },
            text = {
                Column {
                    TextButton(onClick = {
                        pendingFolderAction = "move"
                    }) { Text("Déplacer vers un dossier…") }
                    TextButton(onClick = {
                        pendingFolderAction = "copy"
                    }) { Text("Copier vers un dossier…") }
                    TextButton(onClick = {
                        renameItem = item
                        actionItem = null
                    }) { Text("Renommer…") }
                    TextButton(onClick = {
                        actionItem = null
                        onDeleteItem(item)
                    }) { Text("Supprimer", color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { actionItem = null }) { Text("Annuler") } }
        )
    }

    if (pendingFolderAction != null && actionItem != null) {
        val item = actionItem!!
        val action = pendingFolderAction!!
        AlertDialog(
            onDismissRequest = { pendingFolderAction = null },
            title = { Text(if (action == "move") "Déplacer « ${item.title} »" else "Copier « ${item.title} »") },
            text = {
                Column {
                    uniqueFolders.filter { it != selectedFolder }.forEach { folder ->
                        TextButton(onClick = {
                            if (action == "move") onMoveItem(item, folder) else onCopyItem(item, folder)
                            pendingFolderAction = null
                            actionItem = null
                            onSelectFolder(folder)
                        }) { Text(folder) }
                    }
                    if (uniqueFolders.size <= 1) {
                        Text(
                            "Crée d'abord un autre dossier.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pendingFolderAction = null }) { Text("Annuler") } }
        )
    }

    renameItem?.let { item ->
        var newName by remember(item.id) { mutableStateOf(item.title) }
        AlertDialog(
            onDismissRequest = { renameItem = null },
            title = { Text("Renommer") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nouveau nom") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) onRenameItem(item, newName.trim())
                    renameItem = null
                }) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { renameItem = null }) { Text("Annuler") } }
        )
    }

    folderToDelete?.let { folder ->
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            title = { Text("Supprimer le dossier \"$folder\" ?") },
            text = {
                Text(
                    "Les fichiers qu'il contient seront déplacés dans le dossier Général. " +
                        "Aucun fichier ne sera supprimé."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    // Supprime le sous-arbre : les dossiers descendants en premier
                    // pour que leurs fichiers remontent progressivement vers le parent.
                    val subtree = uniqueFolders
                        .filter { it == folder || it.startsWith("$folder/") }
                        .sortedByDescending { it.count { c -> c == '/' } }
                    subtree.forEach { onDeleteFolder(it) }
                    extraFolders.removeAll(subtree.toSet())
                    if (currentFolder == folder || currentFolder.startsWith("$folder/")) {
                        val parent = folder.substringBeforeLast('/').ifBlank { "Général" }
                        navigate(parent)
                    }
                    folderToDelete = null
                }) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { folderToDelete = null }) { Text("Annuler") }
            }
        )
    }

    if (showAddFolder) {
        NewFolderDialog(
            existing = uniqueFolders,
            onDismiss = { showAddFolder = false },
            onConfirm = { name ->
                val child = if (currentFolder == "Général") name else "$currentFolder/$name"
                extraFolders.add(child)
                onAddFolder(child)
                showAddFolder = false
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemRow(item: UiItem, onOpen: () -> Unit, onDelete: () -> Unit) {
    Card(
        Modifier
            .fillMaxWidth()
            .fadeIn()
            .combinedClickable(onClick = onOpen, onLongClick = onDelete)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(defaultKindIcon(item.kind), contentDescription = defaultKindLabel(item.kind))
            Column(Modifier.padding(start = 12.dp)) {
                Text(
                    "${defaultKindLabel(item.kind)} · ${item.title}",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (item.subtitle.isNotBlank()) {
                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall)
                }
                if (item.text.isNotBlank()) {
                    Text(item.text, style = MaterialTheme.typography.bodySmall, maxLines = 2)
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

fun isImageUrl(url: String): Boolean {
    val ext = url.substringBefore('?').substringAfterLast('.', "").lowercase()
    return ext in setOf("jpg", "jpeg", "png", "webp", "bmp", "gif", "heic")
}

@Composable
fun MediaViewer(item: UiItem, onDismiss: () -> Unit, onDownload: (() -> Unit)? = null) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 6f)
        if (scale > 1f) offset += panChange else offset = Offset.Zero
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xE6000000))
            .transformable(transformState)
            .clickable { if (scale <= 1f) onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        if (item.kind == "photo" || isImageUrl(item.url)) {
            RemoteImage(
                url = item.url,
                contentDescription = item.title,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
        } else if (item.text.isNotBlank()) {
            Column(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
                Text(item.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                Spacer(Modifier.padding(8.dp))
                Text(item.text, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFDDDDDD))
            }
        } else {
            Text(
                "Aucun aperçu intégré pour ce type de fichier.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
        }
        Row(modifier = Modifier.align(Alignment.BottomEnd)) {
            if (onDownload != null && item.url.isNotBlank()) {
                TextButton(onClick = onDownload) { Text("Télécharger", color = Color.White) }
            }
            TextButton(onClick = onDismiss) { Text("Fermer", color = Color.White) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick ?: {}
        )
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}
