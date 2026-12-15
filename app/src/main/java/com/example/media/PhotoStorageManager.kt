package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

data class ImageQualityReport(
    val acceptable: Boolean,
    val label: String,
    val suggestion: String
)

object PhotoStorageManager {

    private fun ensureDir(context: Context, folderName: String): File {
        val dir = File(context.filesDir, folderName)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun copyUriToPermanentStorage(
        context: Context,
        sourceUri: Uri,
        prefix: String = "plant"
    ): String = withContext(Dispatchers.IO) {
        val dir = ensureDir(context, "plant_photos")
        val destFile = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        val bitmap = decodeScaledBitmap(context, sourceUri, maxDimension = 1600)
            ?: throw IllegalArgumentException("Unable to read selected image.")
        FileOutputStream(destFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        destFile.absolutePath
    }

    suspend fun saveBitmapToPermanentStorage(
        context: Context,
        bitmap: Bitmap,
        folderName: String = "plant_photos",
        prefix: String = "capture"
    ): String = withContext(Dispatchers.IO) {
        val dir = ensureDir(context, folderName)
        val destFile = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(destFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        destFile.absolutePath
    }

    fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int = 1024): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBitmapFromPath(path: String, maxDimension: Int = 1024): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Exception) {
            null
        }
    }

    fun evaluateImageQuality(bitmap: Bitmap): ImageQualityReport {
        if (bitmap.width < 240 || bitmap.height < 240) {
            return ImageQualityReport(
                acceptable = false,
                label = "Low Resolution",
                suggestion = "Move closer or choose a sharper image."
            )
        }
        val scaled = Bitmap.createScaledBitmap(bitmap, 128, 128, true)
        var luminanceSum = 0.0
        var edgeEnergy = 0.0
        var count = 0
        val pixels = IntArray(128 * 128)
        scaled.getPixels(pixels, 0, 128, 0, 0, 128, 128)

        fun luma(px: Int): Double {
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            return 0.299 * r + 0.587 * g + 0.114 * b
        }

        for (y in 1 until 127) {
            for (x in 1 until 127) {
                val center = luma(pixels[y * 128 + x])
                val right = luma(pixels[y * 128 + x + 1])
                val down = luma(pixels[(y + 1) * 128 + x])
                luminanceSum += center
                edgeEnergy += abs(center - right) + abs(center - down)
                count++
            }
        }
        if (scaled != bitmap) scaled.recycle()

        val avgLuma = luminanceSum / count
        val avgEdge = edgeEnergy / count

        return when {
            avgLuma < 32.0 -> ImageQualityReport(
                acceptable = false,
                label = "Too Dark",
                suggestion = "Move toward a bright window or turn on indirect light."
            )
            avgLuma > 240.0 -> ImageQualityReport(
                acceptable = false,
                label = "Overexposed",
                suggestion = "Step out of harsh direct glare for clearer leaf details."
            )
            avgEdge < 5.0 -> ImageQualityReport(
                acceptable = false,
                label = "Soft Focus",
                suggestion = "Hold steady and tap to focus on the leaf before capturing."
            )
            else -> ImageQualityReport(
                acceptable = true,
                label = "Clear & Ready",
                suggestion = "Great lighting and crisp botanical detail."
            )
        }
    }

    suspend fun exportToGallery(context: Context, imagePath: String, displayName: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val file = File(imagePath)
                if (!file.exists()) return@withContext Result.failure(IllegalStateException("Photo file not found."))

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "${displayName.replace(" ", "_")}_${System.currentTimeMillis()}.jpg")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PlantVisionAI")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext Result.failure(IllegalStateException("Could not create gallery entry."))
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { input -> input.copyTo(out) }
                    }
                    Result.success("Saved to Pictures/PlantVisionAI")
                } else {
                    Result.success("Saved in PlantVision AI album (${file.name})")
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun createShareIntent(context: Context, imagePath: String, caption: String): Intent? {
        val file = File(imagePath)
        if (!file.exists()) return null
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_TEXT, caption.ifBlank { "Captured in PlantVision AI" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun rotateBitmapIfNeeded(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while (width / inSampleSize > maxDim * 2 || height / inSampleSize > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }
}
