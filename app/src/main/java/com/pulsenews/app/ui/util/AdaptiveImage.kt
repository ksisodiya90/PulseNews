package com.pulsenews.app.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.request.ImageRequest
import coil3.request.crossfade

/**
 * Builds an adaptive Coil [ImageRequest] that downsamples images cleanly under Data-Saver mode
 * for fast low-bandwidth commutes while keeping crisp full-res thumbnails on normal networks.
 */
@Composable
fun rememberAdaptiveImageModel(
    url: String?,
    dataSaverMode: Boolean,
    isHero: Boolean = false
): Any? {
    if (url.isNullOrBlank()) return null
    val context = LocalContext.current
    return remember(url, dataSaverMode, isHero) {
        val builder = ImageRequest.Builder(context)
            .data(url)
            .crossfade(!dataSaverMode)
        if (dataSaverMode) {
            if (isHero) builder.size(640, 400) else builder.size(360, 240)
        }
        builder.build()
    }
}
