package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageHelper {

    private const val TAG = "ImageHelper"
    private const val MAX_DIMENSION = 720
    private const val JPEG_QUALITY = 70

    fun getAnnouncementImagesDir(context: Context): File {
        val dir = File(context.filesDir, "announcement_images")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun calculateInSampleSize(rawWidth: Int, rawHeight: Int, reqSize: Int): Int {
        var inSampleSize = 1
        if (rawHeight > reqSize || rawWidth > reqSize) {
            var halfH = rawHeight / 2
            var halfW = rawWidth / 2
            while ((halfH / inSampleSize) >= reqSize && (halfW / inSampleSize) >= reqSize) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    /**
     * Reads an image Uri (.jpg, .jpeg, .png, .gif, .webp), subsamples before full decode
     * to stay safe on 2GB-4GB RAM phones, saves locally, and creates compact Base64 payload.
     */
    fun processAndSaveImage(context: Context, uri: Uri): Pair<String, String>? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }

            val sampleSize = if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
                calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, MAX_DIMENSION)
            } else 1

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }

            val originalBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val width = originalBitmap.width
            val height = originalBitmap.height
            val scale = if (width > MAX_DIMENSION || height > MAX_DIMENSION) {
                val maxDim = maxOf(width, height).toFloat()
                MAX_DIMENSION / maxDim
            } else 1.0f

            val scaledBitmap = if (scale < 1.0f) {
                Bitmap.createScaledBitmap(
                    originalBitmap,
                    (width * scale).toInt().coerceAtLeast(1),
                    (height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else originalBitmap

            // 1. Save locally to app storage
            val imagesDir = getAnnouncementImagesDir(context)
            val fileName = "ann_img_${UUID.randomUUID().toString().take(8)}.jpg"
            val localFile = File(imagesDir, fileName)

            val byteOut = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, byteOut)
            val imageBytes = byteOut.toByteArray()

            FileOutputStream(localFile).use { fileOut ->
                fileOut.write(imageBytes)
                fileOut.flush()
            }

            // 2. Generate Base64 string for cloud sync (single JPEG encode instead of compressing twice!)
            val base64String = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            val dataUri = "data:image/jpeg;base64,$base64String"

            if (scaledBitmap != originalBitmap) {
                scaledBitmap.recycle()
            }
            originalBitmap.recycle()

            UiPerformanceUtils.markFileExists(localFile.absolutePath, true)
            Pair(localFile.absolutePath, dataUri)
        } catch (e: Exception) {
            Log.e(TAG, "Error processing announcement image", e)
            null
        }
    }

    /**
     * Extracts byte array from Base64 data string if available
     */
    fun decodeBase64ToBytes(dataUri: String?): ByteArray? {
        if (dataUri.isNullOrBlank()) return null
        return try {
            val cleanBase64 = if (dataUri.contains(",")) {
                dataUri.substringAfter(",")
            } else {
                dataUri
            }
            Base64.decode(cleanBase64, Base64.DEFAULT)
        } catch (e: Exception) {
            null
        }
    }
}
