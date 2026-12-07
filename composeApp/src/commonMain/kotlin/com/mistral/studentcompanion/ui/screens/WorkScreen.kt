package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.mistral.studentcompanion.AppViewModel
import com.mistral.studentcompanion.data.WorkPeriod
import com.mistral.studentcompanion.formatDateShort
import com.mistral.studentcompanion.parseDateOnly

@OptIn(ExperimentalMaterial3Api::class)
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun WorkScreen(viewModel: AppViewModel, onOpenPeriod: (Long) -> Unit) {
    val periods by viewModel.workPeriods.collectAsState()
    val workItems by viewModel.workItems.collectAsState()
    var showAddPeriod by remember { mutableStateOf(false) }
    var periodToDelete by remember { mutableStateOf<WorkPeriod?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddPeriod = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Ajouter une période")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
            HeroHeader(
                eyebrow = "Entreprise",
                title = "Projets"
            )
            if (periods.isEmpty()) {
                Text("Aucun projet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(periods, key = { it.id }) { period ->
                    PeriodCard(
                        period = period,
                        itemCount = workItems.count { it.periodId == period.id },
                        onOpen = { onOpenPeriod(period.id) },
                        onDelete = { periodToDelete = period },
                        modifier = Modifier.animateItemPlacement()
                    )
                }
            }
        }
    }

    periodToDelete?.let { period ->
        ConfirmDialog(
            message = "Supprimer le projet \"${period.title}\" et tout son contenu ?",
            onConfirm = { viewModel.deleteWorkPeriod(period); periodToDelete = null },
            onDismiss = { periodToDelete = null }
        )
    }

    if (showAddPeriod) {
        AddPeriodDialog(
            onDismiss = { showAddPeriod = false },
            onConfirm = { period ->
                viewModel.addWorkPeriod(period)
                showAddPeriod = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodCard(
    period: WorkPeriod,
    itemCount: Int,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surface = MaterialTheme.colorScheme.surface
    val cardShape = RoundedCornerShape(20.dp)

    Card(
        modifier = modifier.fillMaxWidth().fadeIn(),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = surface),
        onClick = onOpen
    ) {
        Box(Modifier.fillMaxWidth().height(150.dp)) {
            if (period.coverUrl.isNotBlank()) {
                RemoteImage(
                    url = period.coverUrl,
                    contentDescription = "Photo de couverture",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to surface.copy(alpha = 0.25f),
                                0.45f to surface.copy(alpha = 0.0f),
                                1.0f to surface.copy(alpha = 0.95f)
                            )
                        )
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to MaterialTheme.colorScheme.surfaceVariant,
                                1.0f to surface
                            )
                        )
                )
            }

            Row(
                Modifier.align(Alignment.TopEnd).padding(4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Supprimer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Work,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        period.title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Text(
                    listOfNotNull(
                        period.company.ifBlank { null },
                        if (period.startDate > 0) "du ${formatDateShort(period.startDate)}" +
                            if (period.endDate > 0) " au ${formatDateShort(period.endDate)}" else "" else null
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "$itemCount élément(s) · photos, vidéos, fichiers, notes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddPeriodDialog(onDismiss: () -> Unit, onConfirm: (WorkPeriod) -> Unit) {
    var title by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("") }
    var end by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouveau projet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Intitulé") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Entreprise (optionnel)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = start,
                    onValueChange = { start = it },
                    label = { Text("Début (jj/mm/aaaa, optionnel)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = end,
                    onValueChange = { end = it },
                    label = { Text("Fin (jj/mm/aaaa, optionnel)") },
                    singleLine = true
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    title.isBlank() -> error = "L'intitulé est obligatoire."
                    start.isNotBlank() && parseDateOnly(start) == null -> error = "Format : jj/mm/aaaa"
                    end.isNotBlank() && parseDateOnly(end) == null -> error = "Format : jj/mm/aaaa"
                    else -> onConfirm(
                        WorkPeriod(
                            title = title.trim(),
                            company = company.trim(),
                            startDate = parseDateOnly(start) ?: 0L,
                            endDate = parseDateOnly(end) ?: 0L
                        )
                    )
                }
            }) { Text("Ajouter") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
