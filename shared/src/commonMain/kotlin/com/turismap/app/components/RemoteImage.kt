package com.turismap.app.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale

/**
 * Valida y normaliza una URL remota de imagen, aceptando únicamente el esquema `https://`
 * sin espacios en blanco para evitar tráfico en texto claro (`http://`) o esquemas locales.
 */
internal fun normalizarUrlImagenHttps(url: String): String? {
    val urlLimpia = url.trim()
    if (urlLimpia.isBlank()) return null
    if (urlLimpia.any(Char::isWhitespace)) return null
    if (!urlLimpia.startsWith("https://", ignoreCase = true)) return null
    return urlLimpia
}

@Composable
expect fun RemoteImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
)
