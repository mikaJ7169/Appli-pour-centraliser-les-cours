package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.mistral.studentcompanion.ui.screens.GridDay
import com.mistral.studentcompanion.ui.screens.TimetableGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.mistral.studentcompanion.data.OneOffEvent
import com.mistral.studentcompanion.data.ScheduleSlot
import com.mistral.studentcompanion.formatMinutes
import com.mistral.studentcompanion.formatTimestamp
import com.mistral.studentcompanion.parseMinutes
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val dayNames = listOf("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche")
private val weekDayFormat = SimpleDateFormat("EEEE d MMMM", Locale.FRENCH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(viewModel: AppViewModel) {
    val slots by viewModel.schedule.collectAsState()
    val courses by viewModel.courses.collectAsState()
    val oneOff by viewModel.oneOffEvents.collectAsState()
    val exams by viewModel.exams.collectAsState()
    val allReminders by viewModel.reminders.collectAsState()
    val importError by viewModel.importError.collectAsState()
    val clearing by viewModel.clearing.collectAsState()
    val edtProgress by viewModel.edtProgress.collectAsState()
    var section by remember { mutableStateOf("creneaux") }
    var importStatus by remember { mutableStateOf<String?>(null) }
    var showAddSlot by remember { mutableStateOf(false) }
    var showFabMenu by remember { mutableStateOf(false) }
    var showReplaceConfirm by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (section == "creneaux") {
                FloatingActionButton(onClick = { showFabMenu = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Ajouter")
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp, vertical = 8.dp)) {
            HeroHeader(
                eyebrow = "Organisation",
                title = "Emploi du temps",
                compact = true
            )

            edtProgress?.let { progress ->
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
            }
            importStatus?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            importError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    "creneaux" to "Créneaux",
                    "evaluations" to "Évaluations",
                    "rappels" to "Rappels"
                ).forEach { (key, label) ->
                    val selected = section == key
                    Surface(
                        onClick = { section = key },
                        modifier = Modifier.weight(1f),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Text(
                            label,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            androidx.compose.animation.Crossfade(
                targetState = section,
                animationSpec = androidx.compose.animation.core.tween(300)
            ) { current ->
                when (current) {
                    "creneaux" -> SlotsSection(viewModel, slots, courses, oneOff, exams)
                    "evaluations" -> ExamsSection(viewModel)
                    "rappels" -> RemindersSection(viewModel)
                }
            }
        }
    }

    if (showFabMenu) {
        AlertDialog(
            onDismissRequest = { showFabMenu = false },
            title = { Text("Ajouter") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        showFabMenu = false
                        showAddSlot = true
                    }) { Text("Créer un créneau") }
                    TextButton(onClick = {
                        showFabMenu = false
                        viewModel.files.pickFile { bytes, _ ->
                            viewModel.importIcs(bytes) { s, e, ie, rdv ->
                                importStatus = "Import : $s créneaux, $e événements, " +
                                    "$ie évaluation(s), $rdv rendez-vous."
                            }
                        }
                    }) { Text("Importer un fichier .ics") }
                    TextButton(onClick = {
                        showFabMenu = false
                        showReplaceConfirm = true
                    }) { Text("Remplacer l'EDT existant…") }
                    TextButton(onClick = {
                        showFabMenu = false
                        showClearConfirm = true
                    }) { Text("Vider tout l'EDT (repartir de zéro)…", color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showFabMenu = false }) { Text("Annuler") } }
        )
    }

    if (showReplaceConfirm) {
        AlertDialog(
            onDismissRequest = { showReplaceConfirm = false },
            title = { Text("Remplacer l'EDT ?") },
            text = {
                Text(
                    "Tous les créneaux, évaluations et événements importés seront supprimés " +
                        "(ainsi que les rappels de révision associés). Tes matières, rappels " +
                        "personnels, projets et fichiers ne sont pas touchés. " +
                        "Choisis ensuite le nouveau fichier .ics."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showReplaceConfirm = false
                    viewModel.files.pickFile { bytes, _ ->
                        if (bytes != null) {
                            viewModel.clearImportedSchedule {
                                viewModel.importIcs(bytes) { s, e, ie, rdv ->
                                    importStatus = "Import : $s créneaux, $e événements, " +
                                        "$ie évaluation(s), $rdv rendez-vous."
                                }
                            }
                        }
                    }
                }) { Text("Remplacer") }
            },
            dismissButton = {
                TextButton(onClick = { showReplaceConfirm = false }) { Text("Annuler") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Vider tout l'EDT ?") },
            text = {
                Text(
                    "Tous les créneaux, évaluations, événements (RDV, visio) et rappels " +
                        "générés par les imports seront définitivement supprimés, " +
                        "aussi bien dans l'appareil que dans le cloud. " +
                        "Tes matières, projets, fichiers et rappels personnels ne sont pas touchés."
                )
            },
            confirmButton = {
                if (clearing) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.padding(4.dp))
                    Text("  Suppression en cours…")
                } else {
                    TextButton(onClick = {
                        showClearConfirm = false
                        importStatus = "Suppression de l'ancien EDT…"
                        viewModel.clearImportedSchedule {
                            importStatus = "EDT vidé."
                        }
                    }) { Text("Tout supprimer", color = MaterialTheme.colorScheme.error) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Annuler") }
            }
        )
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
    courses: List<com.mistral.studentcompanion.data.Course>,
    events: List<com.mistral.studentcompanion.data.OneOffEvent>,
    exams: List<com.mistral.studentcompanion.data.Exam>
) {
    var weekOffset by remember { mutableStateOf(0) }
    var selectedDay by remember { mutableStateOf(-1) }
    var pendingDelete by remember { mutableStateOf<(() -> Unit)?>(null) }

    val cal = java.util.Calendar.getInstance()
    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
    cal.set(java.util.Calendar.MINUTE, 0)
    cal.set(java.util.Calendar.SECOND, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    cal.set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY)
    cal.add(java.util.Calendar.WEEK_OF_YEAR, weekOffset)
    val weekStart = cal.timeInMillis
    val weekStartTime = weekStart

    fun slotEntry(slot: ScheduleSlot): GridEntry {
        val course = courses.firstOrNull { it.id == slot.courseId }
        return GridEntry(
            id = slot.id,
            title = com.mistral.studentcompanion.displayCourseLabel(course?.name ?: "Cours"),
            startMin = slot.startMinutes,
            endMin = slot.endMinutes,
            room = slot.room,
            isExam = false,
            isVisio = false
        )
    }

    val weekDays = (0..6).map { dayIdx ->
        val dayCal = java.util.Calendar.getInstance().apply {
            timeInMillis = weekStartTime
            add(java.util.Calendar.DAY_OF_YEAR, dayIdx)
        }
        val dayStart = dayCal.timeInMillis
        val dayEnd = dayStart + 24L * 3600 * 1000
        val dayEvents = events.filter { it.timestamp >= dayStart && it.timestamp < dayEnd }
        val dayExams = exams.filter { it.timestamp >= dayStart && it.timestamp < dayEnd }
        val entries = mutableListOf<GridEntry>()
        entries.addAll(slots.filter { it.dayOfWeek == dayIdx }.map { slotEntry(it) })
        dayEvents.forEach { ev ->
            val isVisio = listOf("visio", "teams", "zoom", "meet", "discord", "bbb").any {
                ev.title.lowercase().contains(it)
            }
            entries.add(
                GridEntry(
                    id = ev.id,
                    title = com.mistral.studentcompanion.displayCourseLabel(ev.title),
                    startMin = com.mistral.studentcompanion.minutesOfDay(ev.timestamp),
                    endMin = com.mistral.studentcompanion.minutesOfDay(ev.timestamp) +
                        (((ev.endTimestamp - ev.timestamp) / 60000L).toInt().coerceIn(30, 480)),
                    room = ev.room,
                    isExam = false,
                    isVisio = isVisio
                )
            )
        }
        dayExams.forEach { ex ->
            entries.add(
                GridEntry(
                    id = ex.id,
                    title = com.mistral.studentcompanion.displayCourseLabel(ex.title),
                    startMin = com.mistral.studentcompanion.minutesOfDay(ex.timestamp),
                    endMin = com.mistral.studentcompanion.minutesOfDay(ex.timestamp) +
                        (if (ex.endTimestamp > ex.timestamp) {
                            ((ex.endTimestamp - ex.timestamp) / 60000L).toInt().coerceIn(30, 480)
                        } else 90),
                    room = ex.room,
                    isExam = true,
                    isVisio = false
                )
            )
        }
        GridDay(
            label = dayNames[dayIdx],
            dateLabel = SimpleDateFormat("d/MM", Locale.FRENCH).format(java.util.Date(dayStart)),
            entries = entries.sortedBy { it.startMin }
        )
    }

    Column {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { weekOffset-- }) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Semaine précédente")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Semaine du " + SimpleDateFormat("d MMMM", Locale.FRENCH).format(java.util.Date(weekStartTime)),
                    style = MaterialTheme.typography.titleMedium
                )
                if (weekOffset != 0) {
                    TextButton(onClick = { weekOffset = 0 }) { Text("Aujourd'hui") }
                }
            }
            IconButton(onClick = { weekOffset++ }) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Semaine suivante")
            }
        }

        androidx.compose.foundation.layout.BoxWithConstraints {
            val weekMode = maxWidth >= 840.dp
            if (weekMode) {
                TimetableGrid(days = weekDays, weekMode = true)
            } else {
                if (selectedDay == -1) {
                    selectedDay = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK).let {
                        when (it) {
                            java.util.Calendar.MONDAY -> 0
                            java.util.Calendar.TUESDAY -> 1
                            java.util.Calendar.WEDNESDAY -> 2
                            java.util.Calendar.THURSDAY -> 3
                            java.util.Calendar.FRIDAY -> 4
                            java.util.Calendar.SATURDAY -> 5
                            else -> 6
                        }
                    }
                }
                Column {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        weekDays.forEachIndexed { idx, day ->
                            FilterChip(
                                selected = selectedDay == idx,
                                onClick = { selectedDay = idx },
                                label = { Text(day.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TimetableGrid(days = listOf(weekDays[selectedDay]), weekMode = false)
                }
            }
        }
    }

    pendingDelete?.let { action ->
        ConfirmDialog(
            message = "Supprimer cet élément de l'emploi du temps ?",
            onConfirm = { action(); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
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
