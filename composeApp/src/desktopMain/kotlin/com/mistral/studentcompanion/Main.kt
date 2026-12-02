package com.mistral.studentcompanion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.mistral.studentcompanion.data.LocalFileBackend
import com.mistral.studentcompanion.ui.theme.StudentCompanionTheme
import java.io.File

fun main() {
    val home = File(System.getProperty("user.home"), ".student-companion")
    val viewModel = AppViewModel(
        settings = AppSettings(File(home, "settings.properties")),
        dataDir = home,
        notifier = DesktopNotifier(),
        files = DesktopFileGateway(),
        ocr = NoopOcr(),
        opener = DesktopUrlOpener(),
        saver = DesktopFileSaver(),
        backupSaver = DesktopBackupSaver(),
        oauthBrowser = DesktopOAuthBrowser(),
        oauthListener = DesktopOAuthListener()
    )

    application {
        val state = rememberWindowState()
        Window(
            onCloseRequest = ::exitApplication,
            title = "ALTEGO",
            undecorated = true,
            state = state
        ) {
            StudentCompanionTheme {
                Column {
                    TitleBar(state, onClose = ::exitApplication)
                    Box(Modifier.weight(1f)) {
                        App(viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowScope.TitleBar(state: WindowState, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WindowDraggableArea(Modifier.weight(1f)) {
            Text(
                "ALTEGO",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 20.dp)
            )
        }
        IconButton(onClick = { state.isMinimized = true }) {
            Icon(Icons.Filled.Minimize, contentDescription = "Réduire", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = {
            state.placement = if (state.placement == WindowPlacement.Maximized) {
                WindowPlacement.Floating
            } else WindowPlacement.Maximized
        }) {
            Icon(Icons.Filled.CropSquare, contentDescription = "Plein écran", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "Fermer", tint = Color(0xFFD9D9D9))
        }
    }
}
