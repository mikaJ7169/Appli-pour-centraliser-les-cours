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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
fun CourseDetailScreen(viewModel: AppViewModel, courseId: Long) {
    val courses by viewModel.courses.collectAsState()
    val documents by viewModel.documentsFor(courseId).collectAsState()
    val scanning by viewModel.scanning.collectAsState()
    val course = courses.firstOrNull { it.id == courseId }
    val courseDocs = documents.filter { it.courseId == courseId }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        course?.let {
            Text(it.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                if (it.teacher.isNotBlank()) "Enseignant : ${it.teacher}" else "",
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = {
                viewModel.files.pickImage { viewModel.scanCourse(course, it) }
            }) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null)
                Text("  Scanner un document", style = MaterialTheme.typography.labelLarge)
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
        Text("Documents scannés", style = MaterialTheme.typography.titleMedium)
        if (courseDocs.isEmpty()) {
            Text(
                "Aucun document. Scanne un polycopié avec le bouton ci-dessus.",
                style = MaterialTheme.typography.bodySmall
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(courseDocs, key = { it.id }) { doc ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Description, contentDescription = null)
                            Column(Modifier.padding(start = 8.dp)) {
                                Text(doc.title, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    formatDateShort(doc.createdAt) +
                                        if (doc.ocrText.isNotBlank()) " · ${doc.ocrText.length} caractères reconnus" else "",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { viewModel.openFile(doc.fileUrl) }) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = "Ouvrir le fichier")
                            }
                            IconButton(onClick = { viewModel.deleteDocument(doc) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
                            }
                        }
                    }
                }
            }
        }
    }
}
