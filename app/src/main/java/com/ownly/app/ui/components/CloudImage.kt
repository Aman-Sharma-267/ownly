package com.ownly.app.ui.components

import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import com.ownly.app.OwnlyApplication
import com.ownly.app.data.repo.AttachmentStore

/**
 * Draws an attachment stored in Firestore (`ownly-file://<id>`) or a regular
 * image URL. Decoded pages are kept in a small memory cache so scrolling and
 * recomposition never hit Firestore twice for the same file.
 */
@Composable
fun CloudImage(
    model: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (model.isNullOrBlank()) {
        ImagePlaceholder(modifier)
        return
    }

    // Anything that is not one of our stored files is a plain URL.
    if (!model.startsWith(AttachmentStore.SCHEME)) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
        return
    }

    val app = LocalContext.current.applicationContext as? OwnlyApplication
    val bitmap by produceState<ImageBitmap?>(initialValue = CloudImageCache.get(model), model, app) {
        if (value == null) {
            value = app?.attachmentStore?.loadBitmap(model)
                ?.asImageBitmap()
                ?.also { CloudImageCache.put(model, it) }
        }
    }

    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        ImagePlaceholder(modifier)
    }
}

@Composable
private fun ImagePlaceholder(modifier: Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
}

private object CloudImageCache {
    private val maxBytes = (Runtime.getRuntime().maxMemory() / 8).toInt()

    private val cache = object : LruCache<String, ImageBitmap>(maxBytes) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, value: ImageBitmap) {
        cache.put(key, value)
    }
}
