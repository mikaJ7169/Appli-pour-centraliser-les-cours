package com.mistral.studentcompanion.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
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
fun HeroHeader(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    androidx.compose.foundation.layout.Column(modifier.fillMaxWidth().fadeIn(650)) {
        androidx.compose.material3.Text(
            eyebrow.uppercase(),
            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.primary
        )
        androidx.compose.foundation.layout.Spacer(Modifier.height(4.dp))
        androidx.compose.material3.Text(
            title,
            style = if (compact) androidx.compose.material3.MaterialTheme.typography.headlineLarge
            else androidx.compose.material3.MaterialTheme.typography.displaySmall
        )
        if (subtitle != null) {
            androidx.compose.foundation.layout.Spacer(Modifier.height(4.dp))
            androidx.compose.material3.Text(
                subtitle,
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        androidx.compose.foundation.layout.Spacer(Modifier.height(if (compact) 10.dp else 20.dp))
    }
}

@Composable
fun ConfirmDialog(
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { androidx.compose.material3.Text("Confirmer la suppression") },
        text = { androidx.compose.material3.Text(message) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onConfirm) {
                androidx.compose.material3.Text("Supprimer", color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { androidx.compose.material3.Text("Annuler") }
        }
    )
}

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
                val bytes = if (url.startsWith("file:")) {
                    File(URI(url)).readBytes()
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
