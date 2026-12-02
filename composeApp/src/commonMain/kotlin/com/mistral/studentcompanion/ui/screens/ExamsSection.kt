package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.mistral.studentcompanion.data.Exam
import com.mistral.studentcompanion.formatTimestamp
import com.mistral.studentcompanion.parseTimestamp

@Composable
fun ExamsSection(viewModel: AppViewModel) {
    val exams by viewModel.exams.collectAsState()
    val courses by viewModel.courses.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Exam?>(null) }
    var deleting by remember { mutableStateOf<Exam?>(null) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var confirmMultiDelete by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val upcoming = exams.filter { it.timestamp >= now }.sortedBy { it.timestamp }
    val past = exams.filter { it.timestamp < now }.sortedBy { it.timestamp }

    Column {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Évaluations", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(" Ajouter")
            }
        }

        if (selectedIds.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${selectedIds.size} sélectionnée(s)", style = MaterialTheme.typography.bodyMedium)
                Row {
                    TextButton(onClick = { confirmMultiDelete = true }) {
                        Text("Supprimer", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { selectedIds.clear() }) { Text("Annuler") }
                }
            }
        }

        if (upcoming.isEmpty()) {
            Text("Aucune évaluation à venir.", style = MaterialTheme.typography.bodySmall)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(upcoming, key = { it.id }) { exam ->
                val course = courses.firstOrNull { it.id == exam.courseId }
                ExamRow(
                    exam = exam,
                    courseName = course?.name ?: "?",
                    selected = exam.id in selectedIds,
                    selectionMode = selectedIds.isNotEmpty(),
                    onToggleSelect = {
                        if (exam.id in selectedIds) selectedIds.remove(exam.id) else selectedIds.add(exam.id)
                    },
                    onEdit = { editing = exam },
                    onDelete = { deleting = exam }
                )
            }
            if (past.isNotEmpty()) {
                item { Text("Passées", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp)) }
                items(past, key = { it.id }) { exam ->
                    val course = courses.firstOrNull { it.id == exam.courseId }
                    ExamRow(
                        exam = exam,
                        courseName = course?.name ?: "?",
                        selected = exam.id in selectedIds,
                        selectionMode = selectedIds.isNotEmpty(),
                        onToggleSelect = {
                            if (exam.id in selectedIds) selectedIds.remove(exam.id) else selectedIds.add(exam.id)
                        },
                        onEdit = { editing = exam },
                        onDelete = { deleting = exam }
                    )
                }
            }
        }
    }

    deleting?.let { exam ->
        ConfirmDialog(
            message = "Supprimer l'évaluation \"${exam.title}\" ?",
            onConfirm = { viewModel.deleteExam(exam); deleting = null },
            onDismiss = { deleting = null }
        )
    }

    if (confirmMultiDelete) {
        ConfirmDialog(
            message = "Supprimer les ${selectedIds.size} évaluation(s) sélectionnée(s) (et leurs rappels) ?",
            onConfirm = {
                exams.filter { it.id in selectedIds }.forEach { viewModel.deleteExam(it) }
                selectedIds.clear()
                confirmMultiDelete = false
            },
            onDismiss = { confirmMultiDelete = false }
        )
    }

    if (showAdd || editing != null) {
        AddExamDialog(
            courseNames = courses.map { it.id to it.name },
            initial = editing,
            onDismiss = { showAdd = false; editing = null },
            onConfirm = { courseId, title, timestamp ->
                val courseName = courses.firstOrNull { it.id == courseId }?.name ?: ""
                if (editing != null) {
                    viewModel.updateExam(editing!!.copy(courseId = courseId, title = title, timestamp = timestamp))
                } else {
                    viewModel.addExam(
                        Exam(courseId = courseId, title = title, timestamp = timestamp),
                        courseName
                    )
                }
                showAdd = false
                editing = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExamRow(
    exam: Exam,
    courseName: String,
    selected: Boolean,
    selectionMode: Boolean,
    onToggleSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .combinedClickable(
                onClick = { if (selectionMode) onToggleSelect() else onEdit() },
                onLongClick = onToggleSelect
            ),
        colors = if (selected) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
        else CardDefaults.cardColors()
    ) {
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
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Modifier")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
                }
            }
        }
    }
}

@Composable
private fun AddExamDialog(
    courseNames: List<Pair<Long, String>>,
    initial: Exam?,
    onDismiss: () -> Unit,
    onConfirm: (courseId: Long, title: String, timestamp: Long) -> Unit
) {
    if (courseNames.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Aucune matière") },
            text = { Text("Crée d'abord une matière dans l'onglet Cours.") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } }
        )
        return
    }
    var courseId by remember { mutableStateOf(initial?.courseId ?: courseNames.first().first) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var dateText by remember { mutableStateOf(if (initial != null) formatTimestamp(initial.timestamp) else "") }
    var room by remember { mutableStateOf(initial?.room ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nouvelle évaluation" else "Modifier l'évaluation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Matière : ${courseNames.first { it.first == courseId }.second}")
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
                    "Des rappels de révision sont créés automatiquement (7 j, 3 j, veille, 2 h avant).",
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
                    else -> onConfirm(courseId, title.trim(), ts)
                }
            }) { Text(if (initial == null) "Ajouter" else "Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
