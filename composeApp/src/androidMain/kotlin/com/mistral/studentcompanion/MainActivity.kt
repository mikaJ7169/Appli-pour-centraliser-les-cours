package com.mistral.studentcompanion

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.OnBackPressedCallback
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import com.mistral.studentcompanion.notifications.AndroidNotifier
import com.mistral.studentcompanion.ui.theme.StudentCompanionTheme
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNeededPermissions()

        val viewModel = AppViewModel(
            settings = AppSettings(File(filesDir, "settings.properties")),
            dataDir = filesDir,
            notifier = AndroidNotifier(this),
            files = AndroidFileGateway(this),
            ocr = MlKitOcr(),
            opener = AndroidUrlOpener(this),
            saver = AndroidFileSaver(this),
            backupSaver = AndroidBackupSaver(this),
            oauthBrowser = AndroidOAuthBrowser(this),
            oauthListener = AndroidOAuthListener()
        )

        window.statusBarColor = android.graphics.Color.parseColor("#0A0A0A")
        window.navigationBarColor = android.graphics.Color.parseColor("#0A0A0A")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (AppNavigation.pop?.invoke() != true) finish()
            }
        })

        setContent {
            StudentCompanionTheme {
                App(viewModel)
            }
        }
    }

    private fun requestNeededPermissions() {
        val wanted = mutableListOf(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            wanted.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = wanted.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            registerForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
            ) { }.launch(missing.toTypedArray())
        }
    }
}
