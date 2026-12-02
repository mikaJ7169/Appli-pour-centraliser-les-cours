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
import com.mistral.studentcompanion.data.Reminder
import com.mistral.studentcompanion.formatTimestamp
import com.mistral.studentcompanion.parseTimestamp

@Composable
fun RemindersSection(viewModel: AppViewModel) {
    val reminders by viewModel.reminders.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var deleting by remember { mutableStateOf<Reminder?>(null) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var confirmMultiDelete by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()

    Column {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Rappels", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(" Ajouter")
            }
        }

        val upcoming = reminders.filter { it.timestamp >= now }.sortedBy { it.timestamp }
        if (selectedIds.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${selectedIds.size} sélectionné(s)", style = MaterialTheme.typography.bodyMedium)
                Row {
                    TextButton(onClick = { confirmMultiDelete = true }) {
                        Text("Supprimer", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { selectedIds.clear() }) { Text("Annuler") }
                }
            }
        }
        if (upcoming.isEmpty()) {
            Text("Aucun rappel à venir.", style = MaterialTheme.typography.bodySmall)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(upcoming, key = { it.id }) { reminder ->
                ReminderRow(
                    reminder,
                    selected = reminder.id in selectedIds,
                    selectionMode = selectedIds.isNotEmpty(),
                    onToggleSelect = {
                        if (reminder.id in selectedIds) selectedIds.remove(reminder.id) else selectedIds.add(reminder.id)
                    },
                    onEdit = { editing = reminder },
                    onDelete = { deleting = reminder }
                )
            }
        }
    }

    deleting?.let { reminder ->
        ConfirmDialog(
            message = "Supprimer le rappel \"${reminder.title}\" ?",
            onConfirm = { viewModel.deleteReminder(reminder); deleting = null },
            onDismiss = { deleting = null }
        )
    }

    if (confirmMultiDelete) {
        ConfirmDialog(
            message = "Supprimer les ${selectedIds.size} rappel(s) sélectionné(s) ?",
            onConfirm = {
                reminders.filter { it.id in selectedIds }.forEach { viewModel.deleteReminder(it) }
                selectedIds.clear()
                confirmMultiDelete = false
            },
            onDismiss = { confirmMultiDelete = false }
        )
    }

    if (showAdd || editing != null) {
        ReminderDialog(
            initial = editing,
            onDismiss = { showAdd = false; editing = null },
            onConfirm = { reminder ->
                if (editing != null) {
                    viewModel.updateReminder(reminder.copy(id = editing!!.id))
                } else {
                    viewModel.addReminder(reminder)
                }
                showAdd = false
                editing = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReminderRow(
    reminder: Reminder,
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
                Text(reminder.title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    formatTimestamp(reminder.timestamp) +
                        if (reminder.message.isNotBlank()) "\n${reminder.message}" else "",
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
private fun ReminderDialog(
    initial: Reminder?,
    onDismiss: () -> Unit,
    onConfirm: (Reminder) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var message by remember { mutableStateOf(initial?.message ?: "") }
    var dateText by remember { mutableStateOf(if (initial != null) formatTimestamp(initial.timestamp) else "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nouveau rappel" else "Modifier le rappel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre (ex: Rendre le DM de maths)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message (optionnel)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Date et heure (jj/mm/aaaa hh:mm)") },
                    singleLine = true
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val ts = parseTimestamp(dateText)
                when {
                    title.isBlank() -> error = "Le titre est obligatoire."
                    ts == null -> error = "Format attendu : jj/mm/aaaa hh:mm"
                    else -> onConfirm(
                        Reminder(title = title.trim(), message = message.trim(), timestamp = ts)
                    )
                }
            }) { Text(if (initial == null) "Ajouter" else "Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
