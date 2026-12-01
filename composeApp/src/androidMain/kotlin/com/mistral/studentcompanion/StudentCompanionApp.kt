package com.mistral.studentcompanion

import android.app.Application
import java.io.File
import java.util.Date

class StudentCompanionApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val dir = getExternalFilesDir(null)
                if (dir != null) {
                    File(dir, "crash.txt").appendText(
                        "\n==== ${Date()}\n${throwable.stackTraceToString()}\n"
                    )
                }
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}
