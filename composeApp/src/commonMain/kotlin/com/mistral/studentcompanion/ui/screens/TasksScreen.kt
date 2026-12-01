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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import com.mistral.studentcompanion.data.WorkTask

@Composable
fun TasksScreen(viewModel: AppViewModel) {
    val tasks by viewModel.workTasks.collectAsState()
    val periods by viewModel.workPeriods.collectAsState()
    var editing by remember { mutableStateOf<WorkTask?>(null) }
    var deleting by remember { mutableStateOf<WorkTask?>(null) }

    val grouped = periods.mapNotNull { period ->
        val periodTasks = tasks.filter { it.periodId == period.id }.sortedBy { it.done }
        if (periodTasks.isEmpty()) null else period to periodTasks
    }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        HeroHeader(eyebrow = "Avancement", title = "Tâches")

        if (grouped.isEmpty()) {
            Text("Aucune tâche.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(grouped.size, key = { grouped[it].first.id }) { idx ->
                val (period, periodTasks) = grouped[idx]
                Column {
                    Text(
                        period.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "${periodTasks.count { it.done }}/${periodTasks.size} terminée(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    periodTasks.forEach { task ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = task.done,
                                        onCheckedChange = { viewModel.toggleTask(task) }
                                    )
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                                Row {
                                    IconButton(onClick = { editing = task }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Modifier")
                                    }
                                    IconButton(onClick = { deleting = task }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleting?.let { task ->
        ConfirmDialog(
            message = "Supprimer la tâche \"${task.title}\" ?",
            onConfirm = { viewModel.deleteTask(task); deleting = null },
            onDismiss = { deleting = null }
        )
    }

    if (editing != null) {
        val task = editing!!
        var title by remember(task.id) { mutableStateOf(task.title) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Modifier la tâche") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) viewModel.renameTask(task, title.trim())
                    editing = null
                }) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Annuler") } }
        )
    }
}
