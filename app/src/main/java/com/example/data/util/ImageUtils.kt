package com.example.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Compresses selected gallery images to small JPEGs (~60-120KB) so uploads succeed
 * reliably on weak rural mobile internet and consume minimal storage on budget phones.
 */
object ImageUtils {
    private const val MAX_DIMENSION = 900
    private const val JPEG_QUALITY = 72

    suspend fun compressAndSavePublicImage(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            val bytes = compressUriToJpegBytes(context, uri) ?: return@withContext null
            val dir = File(context.filesDir, "public_media").apply { mkdirs() }
            val file = File(dir, "img_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { it.write(bytes) }
            file.absolutePath
        }

    /**
     * Reads and compresses a private document (e.g. driver's license) into Base64
     * strictly in memory for HTTPS upload — never saved into public media folders.
     */
    suspend fun compressPrivateDocumentToBase64(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            val bytes = compressUriToJpegBytes(context, uri) ?: return@withContext null
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }

    suspend fun fileToBase64(path: String?): String? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists()) return@withContext null
        Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
    }

    private fun compressUriToJpegBytes(context: Context, uri: Uri): ByteArray? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sampleSize = 1
            val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxSide / sampleSize > MAX_DIMENSION) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            try {
                val out = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                out.toByteArray()
            } finally {
                bitmap.recycle()
            }
        } catch (_: Exception) {
            null
        }
    }
}
