package com.example.data.media

import android.content.Context
import android.net.Uri
import android.util.Base64
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStorageHelper(context: Context) {
  private val mediaDir: File = File(context.applicationContext.filesDir, "inkora_media").apply {
    if (!exists()) mkdirs()
  }
  private val contentResolver = context.applicationContext.contentResolver

  suspend fun saveImageFromUri(uri: Uri): String? =
    withContext(Dispatchers.IO) {
      try {
        val targetFile = File(mediaDir, "${UUID.randomUUID()}.jpg")
        contentResolver.openInputStream(uri)?.use { input ->
          targetFile.outputStream().use { output -> input.copyTo(output) }
        } ?: return@withContext null
        if (targetFile.length() > 0L) targetFile.absolutePath else null
      } catch (_: Exception) {
        null
      }
    }

  suspend fun copyExistingMedia(existingPath: String?): String? =
    withContext(Dispatchers.IO) {
      if (existingPath.isNullOrBlank()) return@withContext null
      try {
        val src = File(existingPath)
        if (!src.exists()) return@withContext null
        val dst = File(mediaDir, "${UUID.randomUUID()}.jpg")
        src.copyTo(dst, overwrite = true)
        dst.absolutePath
      } catch (_: Exception) {
        null
      }
    }

  suspend fun encodeFileToBase64(path: String?): String? =
    withContext(Dispatchers.IO) {
      if (path.isNullOrBlank()) return@withContext null
      try {
        val file = File(path)
        if (!file.exists()) return@withContext null
        Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
      } catch (_: Exception) {
        null
      }
    }

  suspend fun decodeBase64ToFile(base64: String?): String? =
    withContext(Dispatchers.IO) {
      if (base64.isNullOrBlank()) return@withContext null
      try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val file = File(mediaDir, "${UUID.randomUUID()}.jpg")
        file.writeBytes(bytes)
        file.absolutePath
      } catch (_: Exception) {
        null
      }
    }

  fun deleteFileQuietly(path: String?) {
    if (path.isNullOrBlank()) return
    try {
      File(path).delete()
    } catch (_: Exception) {}
  }
}
