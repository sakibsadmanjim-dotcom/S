package com.example.data.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.example.core.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class StoredScreenshot(
    val fileName: String,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long
)

/**
 * Manages app-private persistent storage for trade chart screenshots.
 * Images are copied from Android Photo Picker URIs into internal storage so they remain
 * available across app restarts without requiring any broad storage permission.
 */
class ScreenshotStorage(private val context: Context) {

    val screenshotsDir: File
        get() = File(context.filesDir, "screenshots").apply {
            if (!exists()) mkdirs()
        }

    fun fileFor(fileName: String): File {
        val safe = File(fileName).name
        return File(screenshotsDir, safe)
    }

    fun exists(fileName: String): Boolean {
        val f = fileFor(fileName)
        return f.exists() && f.isFile && f.length() > 0L
    }

    suspend fun copyFromUri(uri: Uri): StoredScreenshot? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "image/jpeg"
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)?.ifBlank { "jpg" } ?: "jpg"
            val originalName = queryDisplayName(uri) ?: "chart.$ext"
            val uniqueName = "shot_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.${FormatUtils.sanitizeFileName(ext)}"
            val dest = fileFor(uniqueName)

            val input = resolver.openInputStream(uri) ?: return@withContext null
            input.use { inStream ->
                FileOutputStream(dest).use { outStream ->
                    inStream.copyTo(outStream)
                }
            }
            if (!dest.exists() || dest.length() == 0L) {
                dest.delete()
                return@withContext null
            }
            StoredScreenshot(
                fileName = uniqueName,
                originalName = originalName,
                mimeType = mimeType,
                sizeBytes = dest.length()
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteFile(fileName: String) = withContext(Dispatchers.IO) {
        runCatching {
            val f = fileFor(fileName)
            if (f.exists()) f.delete()
        }
    }

    suspend fun totalStorageBytes(): Long = withContext(Dispatchers.IO) {
        screenshotsDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        screenshotsDir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }
}
