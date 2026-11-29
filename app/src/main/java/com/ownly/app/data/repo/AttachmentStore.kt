package com.ownly.app.data.repo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.ownly.app.data.model.Attachment
import com.ownly.app.data.model.Product
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Stores attachment bytes in Firestore instead of Firebase Storage, which
 * requires a billing account (Blaze plan) for new projects.
 *
 * Every page becomes its own document under `users/{uid}/files/{fileId}` so a
 * product document stays tiny and no single document gets near Firestore's
 * 1 MiB limit. Images are downscaled and re-compressed; PDFs are rendered to
 * page images, which also lets the app display them without a PDF viewer.
 */
class AttachmentStore(
    context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private val appContext: Context = context.applicationContext

    private fun filesCollection() =
        db.collection("users").document(uid()).collection("files")

    private fun uid(): String = auth.currentUser?.uid ?: error("Not signed in")

    /** Compresses/renders [file], stores every page and returns the attachment. */
    suspend fun save(file: LocalFile): Attachment = withContext(Dispatchers.IO) {
        val pages = if (file.mime == Product.MIME_PDF) renderPdf(file.uri) else listOf(compress(file.uri))
        val ids = pages.map { bytes -> writePage(bytes, file) }
        Attachment(
            id = UUID.randomUUID().toString(),
            name = file.name,
            url = "$SCHEME${ids.first()}",
            kind = file.kind,
            mime = file.mime,
            pageIds = ids,
        )
    }

    private suspend fun writePage(bytes: ByteArray, file: LocalFile): String {
        val id = UUID.randomUUID().toString()
        filesCollection().document(id).set(
            mapOf(
                "data" to Base64.encodeToString(bytes, Base64.NO_WRAP),
                "mime" to "image/jpeg",
                "name" to file.name,
                "kind" to file.kind,
                "size" to bytes.size,
                "createdAt" to System.currentTimeMillis(),
            ),
        ).await()
        return id
    }

    /** Decodes an `ownly-file://<id>` model. Returns null for anything else. */
    suspend fun loadBitmap(model: String): Bitmap? {
        if (!model.startsWith(SCHEME)) return null
        val id = model.removePrefix(SCHEME)
        val bytes = runCatching { load(id) }.getOrNull() ?: return null
        return withContext(Dispatchers.IO) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
    }

    private suspend fun load(fileId: String): ByteArray? {
        val doc = filesCollection().document(fileId).get().await()
        val encoded = doc.getString("data") ?: return null
        return Base64.decode(encoded, Base64.DEFAULT)
    }

    /** Best-effort delete of every page; never blocks a product save or delete. */
    suspend fun delete(attachment: Attachment) {
        val ids = attachment.pageIds.ifEmpty {
            listOf(attachment.url.takeIf { it.startsWith(SCHEME) }?.removePrefix(SCHEME).orEmpty())
        }
        ids.filter { it.isNotBlank() }.forEach { id ->
            runCatching { filesCollection().document(id).delete().await() }
        }
    }

    // ---- Image handling ----

    private fun compress(uri: Uri): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("That file is not an image")

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
        }
        val decoded = openStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: error("Could not read that image")
        return encode(rotate(uri, decoded))
    }

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        var longest = maxOf(width, height)
        while (longest / 2 >= MAX_EDGE) {
            longest /= 2
            sample *= 2
        }
        return sample
    }

    private fun rotate(uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            openStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun encode(bitmap: Bitmap): ByteArray {
        val scaled = downscale(bitmap)
        var quality = 85
        var bytes = toJpeg(scaled, quality)
        while (bytes.size > MAX_BYTES && quality > 50) {
            quality -= 10
            bytes = toJpeg(scaled, quality)
        }
        return bytes
    }

    private fun downscale(bitmap: Bitmap): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= MAX_EDGE) return bitmap
        val ratio = MAX_EDGE.toFloat() / longest
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    private fun toJpeg(bitmap: Bitmap, quality: Int): ByteArray =
        ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        }

    private fun openStream(uri: Uri) = appContext.contentResolver.openInputStream(uri)

    // ---- PDF handling ----

    private fun renderPdf(uri: Uri): List<ByteArray> {
        val descriptor = appContext.contentResolver.openFileDescriptor(uri, "r")
            ?: error("Could not open that PDF")
        try {
            PdfRenderer(descriptor).use { renderer ->
                val pageCount = minOf(renderer.pageCount, MAX_PDF_PAGES)
                if (pageCount == 0) error("That PDF has no pages")
                return (0 until pageCount).map { index ->
                    renderer.openPage(index).use { page ->
                        val width = PDF_WIDTH
                        val height = (page.height.toFloat() / page.width * width).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        Canvas(bitmap).drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        encode(bitmap)
                    }
                }
            }
        } finally {
            runCatching { descriptor.close() }
        }
    }

    companion object {
        /** Prefix used for attachment models, e.g. "ownly-file://<fileId>". */
        const val SCHEME = "ownly-file://"

        private const val MAX_EDGE = 1600
        private const val PDF_WIDTH = 1400
        private const val MAX_PDF_PAGES = 3

        /**
         * Raw bytes per page. Base64 inflates by a third, so ~420 KB stays well
         * under Firestore's 1 MiB per-document limit.
         */
        private const val MAX_BYTES = 420_000
    }
}
