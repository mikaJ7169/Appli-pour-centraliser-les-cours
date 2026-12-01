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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mistral.studentcompanion.AppViewModel
import com.mistral.studentcompanion.formatDateShort

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesScreen(viewModel: AppViewModel) {
    val courses by viewModel.courses.collectAsState()
    val periods by viewModel.workPeriods.collectAsState()
    val documents by viewModel.documents.collectAsState()
    val workItems by viewModel.workItems.collectAsState()

    val scanFiles = documents.filter { it.fileUrl.isNotBlank() }
    val workFiles = workItems.filter { it.fileUrl.isNotBlank() }
    val total = scanFiles.size + workFiles.size

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(
                "Tous les fichiers de l'application, accessibles depuis ton PC comme depuis ton téléphone.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                if (total == 0) "Aucun fichier pour le moment." else "$total fichier(s).",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
        }
        if (scanFiles.isNotEmpty()) {
            item { Text("Scans de cours", style = MaterialTheme.typography.titleMedium) }
            items(scanFiles, key = { "doc_${it.id}" }) { doc ->
                val course = courses.firstOrNull { it.id == doc.courseId }
                FileRow(
                    icon = Icons.Filled.Description,
                    title = doc.title,
                    subtitle = "${course?.name ?: "?"} · ${formatDateShort(doc.createdAt)}",
                    onOpen = { viewModel.openFile(doc.fileUrl) }
                )
            }
        }
        if (workFiles.isNotEmpty()) {
            item { Text("Travail (alternance)", style = MaterialTheme.typography.titleMedium) }
            items(workFiles, key = { "work_${it.id}" }) { item ->
                val period = periods.firstOrNull { it.id == item.periodId }
                FileRow(
                    icon = when (item.kind) {
                        "photo" -> Icons.Filled.PhotoCamera
                        "video" -> Icons.Filled.Videocam
                        else -> Icons.Filled.InsertDriveFile
                    },
                    title = item.title,
                    subtitle = "${period?.title ?: "?"} · ${kindOfItem(item)}",
                    onOpen = { viewModel.openFile(item.fileUrl) }
                )
            }
        }
    }
}

private fun kindOfItem(item: com.mistral.studentcompanion.data.WorkItem): String = when (item.kind) {
    "photo" -> "Photo"
    "video" -> "Vidéo"
    else -> "Fichier"
}

@Composable
private fun FileRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onOpen: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null)
                Column(Modifier.padding(start = 8.dp)) {
                    Text(title, style = MaterialTheme.typography.bodyMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall)
                }
            }
            IconButton(onClick = onOpen) {
                Icon(Icons.Filled.OpenInNew, contentDescription = "Ouvrir")
            }
        }
    }
}
