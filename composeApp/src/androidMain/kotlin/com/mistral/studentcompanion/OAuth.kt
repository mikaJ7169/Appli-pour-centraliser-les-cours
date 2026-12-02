package com.mistral.studentcompanion

import android.content.Intent
import android.net.Uri
import com.mistral.studentcompanion.data.OAuthCodes
import com.mistral.studentcompanion.platform.OAuthBrowser
import com.mistral.studentcompanion.platform.OAuthListener

class AndroidOAuthBrowser(private val activity: android.app.Activity) : OAuthBrowser {
    override fun open(url: String) {
        runCatching {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }
}

class AndroidOAuthListener : OAuthListener {
    override fun start(): String = "altego://oauth"
    override fun stop() {}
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
