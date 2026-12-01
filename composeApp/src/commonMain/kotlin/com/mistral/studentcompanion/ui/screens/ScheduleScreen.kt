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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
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
import com.mistral.studentcompanion.data.ScheduleSlot
import com.mistral.studentcompanion.formatMinutes
import com.mistral.studentcompanion.formatTimestamp
import com.mistral.studentcompanion.parseMinutes

private val dayNames = listOf("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(viewModel: AppViewModel) {
    val slots by viewModel.schedule.collectAsState()
    val courses by viewModel.courses.collectAsState()
    val oneOff by viewModel.oneOffEvents.collectAsState()
    val importError by viewModel.importError.collectAsState()
    var section by remember { mutableStateOf("creneaux") }
    var importStatus by remember { mutableStateOf<String?>(null) }
    var showAddSlot by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (section == "creneaux") {
                FloatingActionButton(onClick = { showAddSlot = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Ajouter un créneau")
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
            HeroHeader(
                eyebrow = "Organisation",
                title = "Emploi du temps",
                subtitle = "Créneaux, événements, évaluations et rappels"
            )
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = {
                    viewModel.files.pickFile { bytes, _ ->
                        viewModel.importIcs(bytes) { s, e, ie, rdv ->
                            importStatus = "Import : $s créneaux, $e événements, " +
                                "$ie évaluation(s) IE, $rdv rendez-vous détecté(s)."
                        }
                    }
                }) { Text("📥 Importer .ics") }
            }
            importStatus?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            importError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "creneaux" to "Créneaux",
                    "evenements" to "Événements",
                    "evaluations" to "Évaluations",
                    "rappels" to "Rappels"
                ).forEach { (key, label) ->
                    FilterChip(selected = section == key, onClick = { section = key }, label = { Text(label) })
                }
            }
            Spacer(Modifier.height(12.dp))

            androidx.compose.animation.Crossfade(
                targetState = section,
                animationSpec = androidx.compose.animation.core.tween(300)
            ) { current ->
                when (current) {
                    "creneaux" -> SlotsSection(viewModel, slots, courses)
                    "evenements" -> EventsSection(viewModel, oneOff)
                    "evaluations" -> ExamsSection(viewModel)
                    "rappels" -> RemindersSection(viewModel)
                }
            }
        }
    }

    if (showAddSlot) {
        AddSlotDialog(
            courseNames = courses.map { it.id to it.name },
            onDismiss = { showAddSlot = false },
            onConfirm = { slot ->
                viewModel.addScheduleSlot(slot)
                showAddSlot = false
            }
        )
    }
}

@Composable
private fun SlotsSection(
    viewModel: AppViewModel,
    slots: List<ScheduleSlot>,
    courses: List<com.mistral.studentcompanion.data.Course>
) {
    if (slots.isEmpty()) {
        Text("Aucun créneau. Ajoute tes heures de cours avec le bouton + ou importe ton EDT en .ics depuis ton ENT/IUT.")
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(dayNames.size, key = { it }) { dayIndex ->
            val dayName = dayNames[dayIndex]
            val daySlots = slots.filter { it.dayOfWeek == dayIndex }.sortedBy { it.startMinutes }
            if (daySlots.isNotEmpty()) {
                Column {
                    Text(dayName, style = MaterialTheme.typography.titleMedium)
                    daySlots.forEach { slot ->
                        val course = courses.firstOrNull { it.id == slot.courseId }
                        SlotRow(slot, course?.name ?: "?") { viewModel.deleteScheduleSlot(slot) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventsSection(
    viewModel: AppViewModel,
    events: List<com.mistral.studentcompanion.data.OneOffEvent>
) {
    val now = System.currentTimeMillis()
    val upcoming = events.filter { it.timestamp >= now }.sortedBy { it.timestamp }
    if (upcoming.isEmpty()) {
        Text("Aucun événement ponctuel. Ceux de ton .ics apparaissent ici (hors IE et rendez-vous).")
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(upcoming, key = { it.id }) { event ->
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(event.title, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            formatTimestamp(event.timestamp) +
                                if (event.room.isNotBlank()) " · ${event.room}" else "",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    IconButton(onClick = { viewModel.deleteEvent(event) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Supprimer")
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotRow(slot: ScheduleSlot, courseName: String, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(courseName, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${formatMinutes(slot.startMinutes)} – ${formatMinutes(slot.endMinutes)}" +
                        if (slot.room.isNotBlank()) " · ${slot.room}" else "",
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
private fun AddSlotDialog(
    courseNames: List<Pair<Long, String>>,
    onDismiss: () -> Unit,
    onConfirm: (ScheduleSlot) -> Unit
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
    var courseId by remember { mutableStateOf(courseNames.first().first) }
    var day by remember { mutableStateOf("Lundi") }
    var start by remember { mutableStateOf("08:00") }
    var end by remember { mutableStateOf("10:00") }
    var room by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouveau créneau") },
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
                    value = day,
                    onValueChange = { day = it },
                    label = { Text("Jour (ex: Lundi)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = start,
                    onValueChange = { start = it },
                    label = { Text("Début (HH:MM)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = end,
                    onValueChange = { end = it },
                    label = { Text("Fin (HH:MM)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Salle (optionnel)") },
                    singleLine = true
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val dayIdx = dayNames.indexOfFirst { it.equals(day.trim(), ignoreCase = true) }
                val s = parseMinutes(start)
                val e = parseMinutes(end)
                if (dayIdx < 0 || s == null || e == null || e <= s) {
                    error = "Vérifie le jour et les horaires (HH:MM, fin > début)."
                } else {
                    onConfirm(
                        ScheduleSlot(
                            courseId = courseId,
                            dayOfWeek = dayIdx,
                            startMinutes = s,
                            endMinutes = e,
                            room = room.trim()
                        )
                    )
                }
            }) { Text("Ajouter") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
