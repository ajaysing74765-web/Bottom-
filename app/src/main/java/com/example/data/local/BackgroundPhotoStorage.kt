package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class SavedBackgroundPhoto(
    val fileName: String,
    val filePath: String
)

class BackgroundPhotoStorage(
    private val appContext: Context
) {
    private val bgDir: File
        get() = File(appContext.filesDir, "backgrounds").apply {
            if (!exists()) mkdirs()
        }

    suspend fun listSavedPhotos(): List<SavedBackgroundPhoto> = withContext(Dispatchers.IO) {
        bgDir.listFiles()
            ?.filter { it.isFile && it.length() > 0L }
            ?.sortedByDescending { it.lastModified() }
            ?.map { SavedBackgroundPhoto(fileName = it.name, filePath = it.absolutePath) }
            ?: emptyList()
    }

    fun resolvePhotoPath(fileName: String): String? {
        val safeName = File(fileName).name
        if (safeName.isBlank() || safeName != fileName) return null
        val file = File(bgDir, safeName)
        return if (file.isFile && file.length() > 0L) file.absolutePath else null
    }

    suspend fun savePickedPhoto(uri: Uri): Result<SavedBackgroundPhoto> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "bg_${System.currentTimeMillis()}.jpg"
            val destFile = File(bgDir, fileName)

            val savedViaBitmap = decodeAndCompress(uri, destFile)
            if (!savedViaBitmap) {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Cannot read selected image")
            }

            if (!destFile.isFile || destFile.length() == 0L) {
                destFile.delete()
                error("Saved image is empty")
            }
            SavedBackgroundPhoto(fileName = destFile.name, filePath = destFile.absolutePath)
        }
    }

    suspend fun deletePhoto(fileName: String): Boolean = withContext(Dispatchers.IO) {
        val safeName = File(fileName).name
        if (safeName.isBlank() || safeName != fileName) return@withContext false
        val target = File(bgDir, safeName)
        if (target.exists()) target.delete() else false
    }

    private fun decodeAndCompress(uri: Uri, destFile: File): Boolean {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

            var sampleSize = 1
            val maxDim = 1600
            while ((bounds.outWidth / sampleSize) > maxDim || (bounds.outHeight / sampleSize) > maxDim) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = appContext.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return false

            try {
                FileOutputStream(destFile).use { output ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 86, output)
                }
            } finally {
                bitmap.recycle()
            }
            true
        }.getOrDefault(false)
    }
}
