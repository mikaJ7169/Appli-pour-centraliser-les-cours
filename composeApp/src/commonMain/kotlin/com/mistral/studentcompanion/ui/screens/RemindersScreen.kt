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
import com.mistral.studentcompanion.data.Reminder
import com.mistral.studentcompanion.formatTimestamp
import com.mistral.studentcompanion.parseTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(viewModel: AppViewModel) {
    val reminders by viewModel.reminders.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Ajouter un rappel")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (reminders.isEmpty()) {
                Text("Aucun rappel à venir. Ajoute-en un avec le bouton +.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(reminders.filter { it.timestamp >= now }.sortedBy { it.timestamp }, key = { it.id }) { reminder ->
                        ReminderRow(reminder) { viewModel.deleteReminder(reminder) }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddReminderDialog(
            onDismiss = { showAdd = false },
            onConfirm = { reminder ->
                viewModel.addReminder(reminder)
                showAdd = false
            }
        )
    }
}

@Composable
private fun ReminderRow(reminder: Reminder, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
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
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
            }
        }
    }
}

@Composable
private fun AddReminderDialog(onDismiss: () -> Unit, onConfirm: (Reminder) -> Unit) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouveau rappel") },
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
                    ts <= System.currentTimeMillis() -> error = "La date doit être dans le futur."
                    else -> onConfirm(
                        Reminder(title = title.trim(), message = message.trim(), timestamp = ts)
                    )
                }
            }) { Text("Ajouter") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
