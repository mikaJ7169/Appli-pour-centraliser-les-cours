package com.mistral.studentcompanion

import android.content.Intent
import android.net.Uri
import com.mistral.studentcompanion.data.OAuthCodes
import com.mistral.studentcompanion.platform.OAuthBrowser
import com.mistral.studentcompanion.platform.OAuthListener
import java.net.ServerSocket

class AndroidOAuthBrowser(private val activity: android.app.Activity) : OAuthBrowser {
    override fun open(url: String) {
        runCatching {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }
}

class AndroidOAuthListener : OAuthListener {

    private var thread: Thread? = null
    private var server: ServerSocket? = null

    override fun start(): String {
        stop()
        server = ServerSocket(8357, 1, java.net.InetAddress.getLoopbackAddress())
        thread = Thread {
            runCatching {
                server?.accept()?.use { socket ->
                    val request = socket.getInputStream().bufferedReader().readLine() ?: return@use
                    val code = java.net.URLDecoder.decode(
                        request.substringAfter("code=", "").substringBefore('&'),
                        Charsets.UTF_8
                    )
                    if (code.isNotBlank()) OAuthCodes.pending = code
                    socket.getOutputStream().use { out ->
                        val body = "Connexion Google reussie. Tu peux fermer cet onglet et revenir dans ALTEGO."
                        out.write(
                            ("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\n" +
                                "Content-Length: ${body.toByteArray().size}\r\nConnection: close\r\n\r\n" + body)
                                .toByteArray()
                        )
                        out.flush()
                    }
                }
            }
        }.also { it.isDaemon = true; it.start() }
        return "http://localhost:8357/callback"
    }

    override fun stop() {
        runCatching { server?.close() }
        server = null
        thread = null
    }
}

class OAuthCallbackActivity : android.app.Activity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        val data = intent?.data
        val code = data?.getQueryParameter("code")
        if (code != null) OAuthCodes.pending = code
        finish()
    }
}
