package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.mistral.studentcompanion.ui.theme.ThemeOptions

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: AppViewModel) {
    val theme by viewModel.theme.collectAsState()
    val isCloud by viewModel.isCloud.collectAsState()
    var showCloudDialog by remember { mutableStateOf(false) }
    var backupStatus by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        HeroHeader(eyebrow = "ALTEGO", title = "Réglages")

        Text("Thème", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ThemeOptions.forEach { (key, label) ->
                FilterChip(
                    selected = theme == key,
                    onClick = { viewModel.setTheme(key) },
                    label = { Text(label) }
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        Card(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Cloud", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (isCloud) "Connecté — données synchronisées"
                        else "Mode local — données sur cet appareil",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    if (isCloud) Icons.Filled.Cloud else Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = if (isCloud) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        TextButton(onClick = { showCloudDialog = true }) {
            Text(if (isCloud) "Modifier la connexion" else "Connecter un projet Firebase")
        }

        Spacer(Modifier.height(28.dp))

        Text("Sauvegarde", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Sauvegarde complète au format zip : choisis Google Drive comme destination " +
                "pour la stocker dans ton Drive. Restaure-la ensuite sur n'importe quel appareil.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                backupStatus = "Préparation de la sauvegarde…"
                viewModel.createBackup { bytes ->
                    if (bytes == null) {
                        backupStatus = "Échec de la sauvegarde."
                    } else {
                        viewModel.backupSaver.saveBackup(bytes) { ok ->
                            backupStatus = if (ok) "Sauvegarde créée."
                            else "Sauvegarde annulée ou échouée."
                        }
                    }
                }
            }) { Text("Sauvegarder") }
            TextButton(onClick = {
                viewModel.files.pickFile { bytes, _ ->
                    backupStatus = "Restauration en cours…"
                    viewModel.restoreBackup(bytes) { restored ->
                        backupStatus = if (restored != null) "Restauré : $restored élément(s)."
                        else "Échec de la restauration — vérifie que c'est bien une sauvegarde ALTEGO (.zip)."
                    }
                }
            }) { Text("Restaurer une sauvegarde…") }
        }
        backupStatus?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(28.dp))
        Text(
            "ALTEGO v1.23",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (showCloudDialog) {
        CloudDialog(viewModel, onDismiss = { showCloudDialog = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CloudDialog(viewModel: AppViewModel, onDismiss: () -> Unit) {
    var projectId by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var bucket by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var connecting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cloud Firebase") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Console Firebase > Paramètres du projet > application Web.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = projectId,
                    onValueChange = { projectId = it },
                    label = { Text("ID du projet") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Clé API (Web)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = bucket,
                    onValueChange = { bucket = it },
                    label = { Text("Storage bucket (optionnel)") },
                    singleLine = true
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        projectId.isBlank() || apiKey.isBlank() -> error = "ID projet et clé API requis."
                        else -> {
                            connecting = true
                            error = null
                            viewModel.connectCloud(projectId, apiKey, bucket.ifBlank { null }) { ok, detail ->
                                connecting = false
                                if (ok) onDismiss()
                                else error = detail ?: "Connexion impossible."
                            }
                        }
                    }
                },
                enabled = !connecting
            ) {
                if (connecting) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.padding(4.dp))
                    Text("  Connexion…")
                } else Text("Connecter")
            }
        },
        dismissButton = {
            Row {
                if (viewModel.isCloud.value) {
                    TextButton(onClick = {
                        viewModel.disconnectCloud()
                        onDismiss()
                    }) { Text("Déconnecter") }
                }
                TextButton(onClick = onDismiss) { Text("Annuler") }
            }
        }
    )
}
