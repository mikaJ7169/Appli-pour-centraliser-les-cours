package com.mistral.studentcompanion.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import com.mistral.studentcompanion.decodeImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI

@Composable
fun Modifier.fadeIn(durationMs: Int = 420): Modifier {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing))
    }
    return graphicsLayer { this.alpha = alpha.value }
}

@Composable
fun RemoteImage(url: String, contentDescription: String?, modifier: Modifier = Modifier) {
    if (url.isBlank()) return

    val bitmap by produceState<ImageBitmap?>(initialValue = null, url) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                val bytes = if (url.startsWith("file://")) {
                    File(URI(url).path).readBytes()
                } else {
                    URI(url).toURL().openStream().use { it.readBytes() }
                }
                decodeImageBitmap(bytes)
            }.getOrNull()
        }
    }

    bitmap?.let {
        Image(
            bitmap = it,
            contentDescription = contentDescription,
            modifier = modifier
        )
    }
}
