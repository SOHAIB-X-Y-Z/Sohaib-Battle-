package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PreparedAttachment(
  val type: ChatMessageType,
  val fileName: String,
  val mimeType: String,
  val fileSizeBytes: Long,
  val mediaData: String = "",
  val thumbnailData: String = "",
  val chunks: List<String> = emptyList(),
)

object ChatMediaHelper {
  private const val MAX_PHOTO_DIMENSION = 960
  private const val MAX_PHOTO_BYTES = 420_000
  private const val MAX_FILE_BYTES = 480_000
  private const val MAX_VIDEO_BYTES = 4_000_000 // ~4 MB raw, fits comfortably in <= 12 Firestore chunks
  private const val VIDEO_CHUNK_RAW_BYTES = 380_000 // ~507 KB Base64 per chunk (< 700 KB rule limit)
  private const val MAX_THUMB_DIMENSION = 420
  private const val MAX_THUMB_BYTES = 65_000

  suspend fun preparePhoto(context: Context, uri: Uri): Result<PreparedAttachment> =
    withContext(Dispatchers.IO) {
      runCatching {
        val resolver = context.contentResolver
        val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
          ?: throw IllegalStateException("Could not open selected photo.")
        val fileName = resolveFileName(context, uri, "photo_${System.currentTimeMillis()}.jpg")

        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
          ?: throw IllegalStateException("Unsupported image format.")
        val scaled = scaleBitmapDown(decoded, MAX_PHOTO_DIMENSION)
        val compressed = compressBitmapJpeg(scaled, MAX_PHOTO_BYTES)
        if (scaled !== decoded) decoded.recycle()
        scaled.recycle()

        val base64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
        PreparedAttachment(
          type = ChatMessageType.PHOTO,
          fileName = fileName.take(180),
          mimeType = "image/jpeg",
          fileSizeBytes = compressed.size.toLong(),
          mediaData = base64,
        )
      }
    }

  suspend fun prepareFile(context: Context, uri: Uri): Result<PreparedAttachment> =
    withContext(Dispatchers.IO) {
      runCatching {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri)?.take(120) ?: "text/plain"
        val fileName = resolveFileName(context, uri, "file_${System.currentTimeMillis()}.txt")
        val bytes = resolver.openInputStream(uri)?.use { stream ->
          val buffer = ByteArrayOutputStream()
          val chunk = ByteArray(16_384)
          var total = 0
          while (true) {
            val read = stream.read(chunk)
            if (read <= 0) break
            total += read
            if (total > MAX_FILE_BYTES) {
              throw IllegalArgumentException("File too large. Max file size is ${MAX_FILE_BYTES / 1024} KB.")
            }
            buffer.write(chunk, 0, read)
          }
          buffer.toByteArray()
        } ?: throw IllegalStateException("Could not read selected file.")

        if (bytes.isEmpty()) throw IllegalArgumentException("Selected file is empty.")

        PreparedAttachment(
          type = ChatMessageType.FILE,
          fileName = fileName.take(180),
          mimeType = mimeType,
          fileSizeBytes = bytes.size.toLong(),
          mediaData = Base64.encodeToString(bytes, Base64.NO_WRAP),
        )
      }
    }

  suspend fun prepareVideo(context: Context, uri: Uri): Result<PreparedAttachment> =
    withContext(Dispatchers.IO) {
      runCatching {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri)?.take(120) ?: "video/mp4"
        val fileName = resolveFileName(context, uri, "video_${System.currentTimeMillis()}.mp4")
        val bytes = resolver.openInputStream(uri)?.use { stream ->
          val buffer = ByteArrayOutputStream()
          val chunk = ByteArray(32_768)
          var total = 0
          while (true) {
            val read = stream.read(chunk)
            if (read <= 0) break
            total += read
            if (total > MAX_VIDEO_BYTES) {
              throw IllegalArgumentException("Video too large. Max video size is 4 MB.")
            }
            buffer.write(chunk, 0, read)
          }
          buffer.toByteArray()
        } ?: throw IllegalStateException("Could not read selected video.")

        if (bytes.isEmpty()) throw IllegalArgumentException("Selected video is empty.")

        val thumbnailBase64 = extractVideoThumbnailBase64(context, uri)
        val chunks = mutableListOf<String>()
        var offset = 0
        while (offset < bytes.size) {
          val end = (offset + VIDEO_CHUNK_RAW_BYTES).coerceAtMost(bytes.size)
          val slice = bytes.copyOfRange(offset, end)
          chunks.add(Base64.encodeToString(slice, Base64.NO_WRAP))
          offset = end
        }
        PreparedAttachment(
          type = ChatMessageType.VIDEO,
          fileName = fileName.take(180),
          mimeType = mimeType,
          fileSizeBytes = bytes.size.toLong(),
          thumbnailData = thumbnailBase64,
          chunks = chunks,
        )
      }
    }

  fun decodeBase64Bitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    return runCatching {
      val bytes = Base64.decode(base64, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
  }

  fun decodeBase64Bytes(base64: String): ByteArray? {
    if (base64.isBlank()) return null
    return runCatching { Base64.decode(base64, Base64.DEFAULT) }.getOrNull()
  }

  fun decodeBase64Utf8(base64: String): String {
    val bytes = decodeBase64Bytes(base64) ?: return ""
    return String(bytes, Charsets.UTF_8)
  }

  fun isTextMimeOrName(mimeType: String, fileName: String): Boolean {
    val lowerMime = mimeType.lowercase()
    val lowerName = fileName.lowercase()
    return lowerMime.startsWith("text/") ||
      lowerMime.contains("json") ||
      lowerMime.contains("xml") ||
      lowerMime.contains("csv") ||
      listOf(".txt", ".log", ".md", ".csv", ".json", ".xml", ".cfg", ".ini").any { lowerName.endsWith(it) }
  }

  private fun extractVideoThumbnailBase64(context: Context, uri: Uri): String =
    runCatching {
      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(context, uri)
        val frame = retriever.getFrameAtTime(0L) ?: return ""
        val scaled = scaleBitmapDown(frame, MAX_THUMB_DIMENSION)
        val compressed = compressBitmapJpeg(scaled, MAX_THUMB_BYTES)
        if (scaled !== frame) frame.recycle()
        scaled.recycle()
        Base64.encodeToString(compressed, Base64.NO_WRAP)
      } finally {
        retriever.release()
      }
    }.getOrDefault("")

  private fun scaleBitmapDown(src: Bitmap, maxDim: Int): Bitmap {
    val largest = max(src.width, src.height)
    if (largest <= maxDim) return src
    val ratio = maxDim.toFloat() / largest.toFloat()
    val targetW = (src.width * ratio).roundToInt().coerceAtLeast(1)
    val targetH = (src.height * ratio).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, targetW, targetH, true)
  }

  private fun compressBitmapJpeg(bitmap: Bitmap, maxBytes: Int): ByteArray {
    var quality = 82
    var bytes = ByteArray(0)
    while (quality >= 25) {
      val out = ByteArrayOutputStream()
      bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
      bytes = out.toByteArray()
      if (bytes.size <= maxBytes) return bytes
      quality -= 12
    }
    return bytes
  }

  private fun resolveFileName(context: Context, uri: Uri, fallback: String): String {
    return runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
        } else {
          null
        }
      }
    }.getOrNull() ?: fallback
  }
}
