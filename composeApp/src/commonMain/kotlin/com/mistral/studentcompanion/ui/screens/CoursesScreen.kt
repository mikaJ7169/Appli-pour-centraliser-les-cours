package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mistral.studentcompanion.AppViewModel
import com.mistral.studentcompanion.data.Course

@OptIn(ExperimentalMaterial3Api::class)
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CoursesScreen(viewModel: AppViewModel, onOpenCourse: (Long) -> Unit) {
    val courses by viewModel.courses.collectAsState()
    var showAddCourse by remember { mutableStateOf(false) }
    var courseActions by remember { mutableStateOf<Course?>(null) }
    var renamingCourse by remember { mutableStateOf<Course?>(null) }
    var deletingCourse by remember { mutableStateOf<Course?>(null) }
    val selectedCourseIds = remember { mutableStateListOf<Long>() }
    var confirmMultiDelete by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddCourse = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Ajouter un cours")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
            HeroHeader(
                eyebrow = "Études",
                title = "Mes cours"
            )
            val isCloud by viewModel.isCloud.collectAsState()
            if (!isCloud) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CloudOff, contentDescription = null)
                    Text(
                        " Mode local — configure Firebase pour synchroniser",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
            if (courses.isEmpty()) {
                Text("Aucune matière.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selectedCourseIds.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${selectedCourseIds.size} sélectionnée(s)", style = MaterialTheme.typography.bodyMedium)
                    Row {
                        TextButton(onClick = { confirmMultiDelete = true }) {
                            Text("Supprimer", color = MaterialTheme.colorScheme.error)
                        }
                        TextButton(onClick = { selectedCourseIds.clear() }) { Text("Annuler") }
                    }
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(courses, key = { it.id }) { course ->
                    CourseCard(
                        course = course,
                        selected = course.id in selectedCourseIds,
                        selectionMode = selectedCourseIds.isNotEmpty(),
                        modifier = Modifier.animateItemPlacement(),
                        onToggleSelect = {
                            if (course.id in selectedCourseIds) selectedCourseIds.remove(course.id)
                            else selectedCourseIds.add(course.id)
                        },
                        onLongPress = {
                            if (selectedCourseIds.isNotEmpty()) {
                                if (course.id in selectedCourseIds) selectedCourseIds.remove(course.id)
                                else selectedCourseIds.add(course.id)
                            } else {
                                courseActions = course
                            }
                        }
                    ) {
                        if (selectedCourseIds.isNotEmpty()) {
                            if (course.id in selectedCourseIds) selectedCourseIds.remove(course.id)
                            else selectedCourseIds.add(course.id)
                        } else {
                            onOpenCourse(course.id)
                        }
                    }
                }
            }
        }
    }

    courseActions?.let { course ->
        AlertDialog(
            onDismissRequest = { courseActions = null },
            title = { Text(course.name) },
            text = {
                Column {
                    TextButton(onClick = {
                        renamingCourse = course
                        courseActions = null
                    }) { Text("Renommer…") }
                    TextButton(onClick = {
                        deletingCourse = course
                        courseActions = null
                    }) { Text("Supprimer", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = {
                        selectedCourseIds.add(course.id)
                        courseActions = null
                    }) { Text("Sélectionner d'autres matières…") }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { courseActions = null }) { Text("Fermer") } }
        )
    }

    renamingCourse?.let { course ->
        var newName by remember(course.id) { mutableStateOf(course.name) }
        AlertDialog(
            onDismissRequest = { renamingCourse = null },
            title = { Text("Renommer") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nom de la matière") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank()) viewModel.renameCourse(course, newName.trim())
                        renamingCourse = null
                    },
                    enabled = newName.isNotBlank()
                ) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { renamingCourse = null }) { Text("Annuler") } }
        )
    }

    deletingCourse?.let { course ->
        ConfirmDialog(
            message = "Supprimer \"${course.name}\" et ses documents ?",
            onConfirm = {
                viewModel.deleteCourse(course)
                deletingCourse = null
            },
            onDismiss = { deletingCourse = null }
        )
    }

    if (confirmMultiDelete) {
        ConfirmDialog(
            message = "Supprimer les ${selectedCourseIds.size} matière(s) sélectionnée(s) (et leurs documents) ?",
            onConfirm = {
                courses.filter { it.id in selectedCourseIds }.forEach { viewModel.deleteCourse(it) }
                selectedCourseIds.clear()
                confirmMultiDelete = false
            },
            onDismiss = { confirmMultiDelete = false }
        )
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

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CourseCard(
    course: Course,
    selected: Boolean,
    selectionMode: Boolean,
    onToggleSelect: () -> Unit,
    onLongPress: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.Surface(
        modifier = modifier
            .fillMaxWidth()
            .fadeIn()
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onLongPress
            ),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        else MaterialTheme.colorScheme.surface
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(com.mistral.studentcompanion.shortCourseName(course.name), style = MaterialTheme.typography.titleMedium)
            Icon(Icons.Filled.ChevronRight, contentDescription = "Ouvrir")
        }
    }
}

@Composable
private fun CourseActionsDialog(
    course: Course,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit
) {
    var newName by remember { mutableStateOf(course.name) }
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        ConfirmDialog(
            message = "Supprimer \"${course.name}\" et ses documents ?",
            onConfirm = onDelete,
            onDismiss = { confirmDelete = false }
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(course.name) },
        text = {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("Nom de la matière") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (newName.isNotBlank()) onRename(newName.trim()) },
                enabled = newName.isNotBlank()
            ) { Text("Renommer") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { confirmDelete = true }) { Text("Supprimer", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("Fermer") }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseCardUnused(course: Course, onOpen: () -> Unit) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth().fadeIn()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(com.mistral.studentcompanion.shortCourseName(course.name), style = MaterialTheme.typography.titleMedium)
            Icon(Icons.Filled.ChevronRight, contentDescription = "Ouvrir")
        }
    }
}

@Composable
private fun AddCourseDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle matière") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nom de la matière") },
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
