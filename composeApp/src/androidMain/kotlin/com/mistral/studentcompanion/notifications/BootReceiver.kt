package com.mistral.studentcompanion.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mistral.studentcompanion.FirebaseBackend
import com.mistral.studentcompanion.data.Kind
import com.mistral.studentcompanion.data.LocalFileBackend
import com.mistral.studentcompanion.data.reminderFromMap
import java.io.File

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        Thread {
            try {
                runCatching {
                    val backend = runCatching { FirebaseBackend() }
                        .getOrElse { LocalFileBackend(File(context.filesDir, "data.json")) }
                    val reminders = kotlinx.coroutines.runBlocking { backend.list(Kind.REMINDER) }
                    reminders.map { reminderFromMap(it) }
                        .filter { it.timestamp > System.currentTimeMillis() }
                        .forEach { ReminderScheduler.schedule(context, it) }
                }
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
