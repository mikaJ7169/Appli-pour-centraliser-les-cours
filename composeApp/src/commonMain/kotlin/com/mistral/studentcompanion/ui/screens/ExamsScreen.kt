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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
import com.mistral.studentcompanion.data.Exam
import com.mistral.studentcompanion.formatTimestamp
import com.mistral.studentcompanion.parseTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamsScreen(viewModel: AppViewModel) {
    val exams by viewModel.exams.collectAsState()
    val courses by viewModel.courses.collectAsState()
    var showAdd by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val upcoming = exams.filter { it.timestamp >= now }.sortedBy { it.timestamp }
    val past = exams.filter { it.timestamp < now }.sortedBy { it.timestamp }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Ajouter une évaluation")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (upcoming.isEmpty()) {
                Text("Aucune évaluation à venir. Ajoute-en une avec le bouton +.")
            } else {
                Text("À venir", style = MaterialTheme.typography.titleMedium)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(upcoming, key = { it.id }) { exam ->
                        val course = courses.firstOrNull { it.id == exam.courseId }
                        ExamRow(exam, course?.name ?: "?") { viewModel.deleteExam(exam) }
                    }
                }
            }
            if (past.isNotEmpty()) {
                Text(
                    "Passées",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp)
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(past, key = { it.id }) { exam ->
                        val course = courses.firstOrNull { it.id == exam.courseId }
                        ExamRow(exam, course?.name ?: "?") { viewModel.deleteExam(exam) }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddExamDialog(
            courseNames = courses.map { it.id to it.name },
            onDismiss = { showAdd = false },
            onConfirm = { courseId, title, timestamp ->
                val courseName = courses.firstOrNull { it.id == courseId }?.name ?: ""
                viewModel.addExam(
                    Exam(courseId = courseId, title = title, timestamp = timestamp),
                    courseName
                )
                showAdd = false
            }
        )
    }
}

@Composable
private fun ExamRow(exam: Exam, courseName: String, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(exam.title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "$courseName · ${formatTimestamp(exam.timestamp)}" +
                        if (exam.room.isNotBlank()) " · ${exam.room}" else "",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
            }
        }
    }
}

@Composable
private fun AddExamDialog(
    courseNames: List<Pair<Long, String>>,
    onDismiss: () -> Unit,
    onConfirm: (courseId: Long, title: String, timestamp: Long) -> Unit
) {
    if (courseNames.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Aucun cours") },
            text = { Text("Crée d'abord un cours dans l'onglet Cours.") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } }
        )
        return
    }
    var courseId by remember { mutableStateOf(courseNames.first().first) }
    var title by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle évaluation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cours : ${courseNames.first { it.first == courseId }.second}")
                Row {
                    TextButton(onClick = {
                        val idx = courseNames.indexOfFirst { it.first == courseId }
                        if (idx > 0) courseId = courseNames[idx - 1].first
                    }) { Text("◀ Précédent") }
                    TextButton(onClick = {
                        val idx = courseNames.indexOfFirst { it.first == courseId }
                        if (idx < courseNames.size - 1) courseId = courseNames[idx + 1].first
                    }) { Text("Suivant ▶") }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Intitulé (ex: DS Chapitre 3)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Date et heure (jj/mm/aaaa hh:mm)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Salle (optionnel)") },
                    singleLine = true
                )
                Text(
                    "Des rappels de révision seront créés automatiquement (7 j, 3 j, la veille et 2 h avant).",
                    style = MaterialTheme.typography.bodySmall
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val ts = parseTimestamp(dateText)
                when {
                    title.isBlank() -> error = "L'intitulé est obligatoire."
                    ts == null -> error = "Format attendu : jj/mm/aaaa hh:mm"
                    ts <= System.currentTimeMillis() -> error = "La date doit être dans le futur."
                    else -> onConfirm(courseId, title.trim(), ts)
                }
            }) { Text("Ajouter") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
