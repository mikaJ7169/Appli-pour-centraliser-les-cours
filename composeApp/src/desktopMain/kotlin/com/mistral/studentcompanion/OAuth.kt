package com.mistral.studentcompanion

import com.mistral.studentcompanion.data.OAuthCodes
import com.mistral.studentcompanion.platform.OAuthBrowser
import com.mistral.studentcompanion.platform.OAuthListener
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress

class DesktopOAuthBrowser : OAuthBrowser {
    override fun open(url: String) {
        runCatching { java.awt.Desktop.getDesktop().browse(java.net.URI(url)) }
    }
}

class DesktopOAuthListener : OAuthListener {

    private var server: HttpServer? = null

    override fun start(): String {
        stop()
        val s = HttpServer.create(InetSocketAddress(8357), 0)
        server = s
        s.createContext("/callback") { exchange ->
            val code = java.net.URLDecoder.decode(
                exchange.requestURI.toString().substringAfter("code=", "").substringBefore('&'),
                Charsets.UTF_8
            )
            if (code.isNotBlank()) OAuthCodes.pending = code
            val response = "Connexion Google reussie. Vous pouvez fermer cette fenetre et revenir dans ALTEGO."
            exchange.sendResponseHeaders(200, response.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        s.start()
        return "http://localhost:8357/callback"
    }

    override fun stop() {
        runCatching { server?.stop(0) }
        server = null
    }
}
