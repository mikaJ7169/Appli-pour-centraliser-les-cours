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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import com.mistral.studentcompanion.data.Course
import com.mistral.studentcompanion.formatDateShort

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoursesScreen(viewModel: AppViewModel) {
    val courses by viewModel.courses.collectAsState()
    val scanning by viewModel.scanning.collectAsState()
    var showAddCourse by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddCourse = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Ajouter un cours")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (!viewModel.isCloud) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CloudOff, contentDescription = null)
                    Text(
                        " Mode local — configure Firebase pour synchroniser",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
            if (scanning) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Spacer(Modifier.padding(4.dp))
                    Text("Reconnaissance du texte…")
                }
                Spacer(Modifier.height(8.dp))
            }
            if (courses.isEmpty()) {
                Text("Aucun cours. Ajoute ton premier cours avec le bouton +.")
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(courses, key = { it.id }) { course ->
                    CourseCard(course = course, viewModel = viewModel)
                }
            }
        }
    }

    if (showAddCourse) {
        AddCourseDialog(
            onDismiss = { showAddCourse = false },
            onConfirm = { name ->
                viewModel.addCourse(Course(name = name))
                showAddCourse = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseCard(course: Course, viewModel: AppViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val documents by viewModel.documentsFor(course.id).collectAsState()
    val courseDocs = documents.filter { it.courseId == course.id }

    Card(Modifier.fillMaxWidth(), onClick = { expanded = !expanded }) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(course.name, style = MaterialTheme.typography.titleMedium)
                Row {
                    IconButton(onClick = { viewModel.files.pickImage { viewModel.scanCourse(course, it) } }) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "Scanner un document")
                    }
                    IconButton(onClick = { viewModel.deleteCourse(course) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
                    }
                }
            }
            if (expanded) {
                if (courseDocs.isEmpty()) {
                    Text("Aucun document scanné pour ce cours.")
                }
                courseDocs.forEach { doc ->
                    Text(
                        "• ${doc.title} (${formatDateShort(doc.createdAt)})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun AddCourseDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouveau cours") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nom du cours") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                enabled = name.isNotBlank()
            ) { Text("Ajouter") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
