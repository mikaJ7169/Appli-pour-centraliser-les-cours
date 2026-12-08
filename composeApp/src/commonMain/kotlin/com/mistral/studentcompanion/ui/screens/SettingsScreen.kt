package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    val isDrive by viewModel.isDrive.collectAsState()
    var showCloudDialog by remember { mutableStateOf(false) }
    var showDriveDialog by remember { mutableStateOf(false) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var showCrashLog by remember { mutableStateOf(false) }
    val crashLog by viewModel.crashLog.collectAsState()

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
            Text(if (isCloud && !isDrive) "Modifier la connexion Firebase" else "Connecter Firebase (alternative)")
        }

        Spacer(Modifier.height(16.dp))

        Card(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Google Drive", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (isDrive) "Connecté — tout est rangé dans le dossier ALTEGO de ton Drive"
                        else "Stocke tout (données + fichiers) dans le dossier ALTEGO de ton Google Drive — gratuit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    if (isDrive) Icons.Filled.Cloud else Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = if (isDrive) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row {
            if (isDrive) {
                TextButton(onClick = { viewModel.disconnectCloud() }) { Text("Déconnecter") }
            } else {
                TextButton(onClick = { showDriveDialog = true }) { Text("Connecter Google Drive") }
            }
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

        Text("Diagnostic", style = MaterialTheme.typography.titleMedium)
        Text(
            "En cas de plantage, le rapport technique est enregistré : il sert à corriger le bug.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row {
            TextButton(onClick = { viewModel.loadCrashLog(); showCrashLog = true }) {
                Text(if (crashLog == null) "Voir le rapport de plantage" else "Rapport de plantage")
            }
            if (crashLog != null) {
                TextButton(onClick = { viewModel.clearCrashLog() }) { Text("Effacer") }
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            "ALTEGO v2.2.2",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (showCloudDialog) {
        CloudDialog(viewModel, onDismiss = { showCloudDialog = false })
    }

    if (showDriveDialog) {
        DriveDialog(viewModel, onDismiss = { showDriveDialog = false })
    }

    if (showCrashLog) {
        AlertDialog(
            onDismissRequest = { showCrashLog = false },
            title = { Text("Rapport de plantage") },
            text = {
                Text(
                    crashLog ?: "Aucun plantage enregistré.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = { TextButton(onClick = { showCrashLog = false }) { Text("Fermer") } }
        )
    }
}

@Composable
private fun DriveDialog(viewModel: AppViewModel, onDismiss: () -> Unit) {
    var clientId by remember { mutableStateOf("") }
    var clientSecret by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var connecting by remember { mutableStateOf(false) }
    val driveStatus by viewModel.driveStatus.collectAsState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Google Drive") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Dans Google Cloud Console (API Google Drive activée), crée un identifiant OAuth de type " +
                        "\"Application de bureau\" — le même fonctionne sur ton téléphone et ton PC. " +
                        "Colle ici l'ID client et le code secret. " +
                        "Ton navigateur s'ouvrira pour autoriser l'accès à ton Drive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = clientId,
                    onValueChange = { clientId = it },
                    label = { Text("ID client OAuth") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = clientSecret,
                    onValueChange = { clientSecret = it },
                    label = { Text("Code secret client") },
                    singleLine = true
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (connecting) {
                    var pasted by remember { mutableStateOf("") }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Si la page blanche ne s'affiche pas dans le navigateur : " +
                            "copie l'adresse complète de la page bloquée (menu ⋮ → Copier le lien) " +
                            "et colle-la ci-dessous.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pasted,
                        onValueChange = { pasted = it },
                        label = { Text("Coller le lien de la page bloquée") },
                        singleLine = true
                    )
                    TextButton(
                        onClick = {
                            if (viewModel.provideDriveCode(pasted)) {
                                pasted = ""
                            } else {
                                error = "Aucun code trouvé dans ce lien."
                            }
                        },
                        enabled = pasted.isNotBlank()
                    ) { Text("Utiliser ce lien") }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        clientId.isBlank() || clientSecret.isBlank() ->
                            error = "ID client et secret requis."
                        else -> {
                            connecting = true
                            error = null
                            viewModel.connectDrive(clientId, clientSecret) { ok, detail ->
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
                    Text("  " + (driveStatus ?: "Connexion…"))
                } else Text("Connecter")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                connecting = false
                onDismiss()
            }) { Text("Annuler") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CloudDialog(viewModel: AppViewModel, onDismiss: () -> Unit) {
    var projectId by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var bucket by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var connecting by remember { mutableStateOf(false) }
    val driveStatus by viewModel.driveStatus.collectAsState()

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
