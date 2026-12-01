package com.mistral.studentcompanion

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.mistral.studentcompanion.data.LocalFileBackend
import com.mistral.studentcompanion.ui.theme.StudentCompanionTheme
import java.io.File

fun main() {
    val backend = RestFirebaseBackend.createOrNull()
        ?: LocalFileBackend(
            File(System.getProperty("user.home"), ".student-companion/data.json")
        )
    val viewModel = AppViewModel(
        backend = backend,
        notifier = DesktopNotifier(),
        files = DesktopFileGateway(),
        ocr = NoopOcr(),
        opener = DesktopUrlOpener()
    )

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Appli centralisation cours"
        ) {
            StudentCompanionTheme {
                App(viewModel)
            }
        }
    }
}
