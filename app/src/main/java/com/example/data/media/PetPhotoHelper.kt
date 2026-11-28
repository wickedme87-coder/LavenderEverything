package com.example.data.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

data class ProcessedPetPhoto(
    val localUri: String,
    val base64Data: String
)

object PetPhotoHelper {
    private const val MAX_DIMENSION_PX = 480
    private const val MAX_BASE64_LENGTH = 115_000

    fun createCameraOutputUri(context: Context): Uri {
        val cacheDir = File(context.cacheDir, "camera_cache").apply { mkdirs() }
        val tempFile = File(cacheDir, "pet_capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    suspend fun processAndPersistPetPhoto(
        context: Context,
        sourceUri: Uri,
        userId: String
    ): ProcessedPetPhoto? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: return@withContext null

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX, MAX_DIMENSION_PX)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = resolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        } ?: return@withContext null

        val orientation = resolver.openInputStream(sourceUri)?.use { input ->
            runCatching {
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val oriented = applyExifOrientation(rawBitmap, orientation)
        if (oriented !== rawBitmap) {
            rawBitmap.recycle()
        }

        val scaled = scaleDownKeepingAspect(oriented, MAX_DIMENSION_PX)
        if (scaled !== oriented) {
            oriented.recycle()
        }

        // Compress to JPEG, ensuring Base64 stays comfortably below Firestore document field limits
        var quality = 80
        var jpegBytes: ByteArray
        var encoded: String
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            jpegBytes = out.toByteArray()
            encoded = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
            quality -= 15
        } while (encoded.length > MAX_BASE64_LENGTH && quality >= 30)

        scaled.recycle()

        val safeUid = userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)
        val photosDir = File(appContext.filesDir, "pet_photos").apply { mkdirs() }
        // Clean old captures for this user to prevent unbounded local disk growth
        photosDir.listFiles()?.filter { it.name.startsWith("pet_${safeUid}_") }?.forEach {
            runCatching { it.delete() }
        }
        val destFile = File(photosDir, "pet_${safeUid}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(destFile).use { fos ->
            fos.write(jpegBytes)
            fos.flush()
        }

        ProcessedPetPhoto(
            localUri = Uri.fromFile(destFile).toString(),
            base64Data = encoded
        )
    }

    fun decodeBase64Bitmap(base64Data: String?): Bitmap? {
        if (base64Data.isNullOrBlank()) return null
        return runCatching {
            val clean = base64Data.substringAfter("base64,", base64Data)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun resolveDocumentDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val resolved = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
        return resolved?.trim()?.takeIf { it.isNotEmpty() }?.take(120) ?: "Vaccination_Record.pdf"
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return max(1, inSampleSize)
    }

    private fun scaleDownKeepingAspect(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = min(maxDim.toFloat() / w.toFloat(), maxDim.toFloat() / h.toFloat())
        val targetW = max(1, (w * ratio).toInt())
        val targetH = max(1, (h * ratio).toInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }
}
