package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object KtpImageProcessor {
  private const val MAX_DIMENSION_PX = 720
  private const val MAX_BASE64_LENGTH = 360_000

  private val decodedCache = LruCache<String, ImageBitmap>(24)

  private fun cacheKey(base64: String): String = "${base64.length}_${base64.hashCode()}"

  fun getCachedBitmap(base64: String?): ImageBitmap? {
    if (base64.isNullOrBlank()) return null
    return decodedCache.get(cacheKey(base64))
  }

  suspend fun compressUriToBase64(context: Context, uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val resolver = context.applicationContext.contentResolver
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: error("Tidak dapat membaca foto KTP yang dipilih.")

        val sampleSize = calculateInSampleSize(boundsOptions.outWidth, boundsOptions.outHeight)
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded =
          resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
          } ?: error("Gagal memuat pratinjau foto KTP.")

        val scaled = scaleBitmap(decoded)
        if (scaled !== decoded) {
          decoded.recycle()
        }

        var quality = 72
        var bytes: ByteArray
        do {
          val out = ByteArrayOutputStream()
          scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
          bytes = out.toByteArray()
          quality -= 10
        } while (Base64.encodeToString(bytes, Base64.NO_WRAP).length > MAX_BASE64_LENGTH && quality >= 30)

        scaled.recycle()

        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        require(encoded.length <= 440_000) {
          "Ukuran gambar KTP terlalu besar. Silakan pilih foto dengan resolusi lebih kecil."
        }
        encoded
      }
    }

  fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
    if (base64.isNullOrBlank()) return null
    val key = cacheKey(base64)
    decodedCache.get(key)?.let { return it }
    return try {
      val bytes = Base64.decode(base64, Base64.DEFAULT)
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
      val options = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight)
        inPreferredConfig = Bitmap.Config.RGB_565
      }
      val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
      bitmap.prepareToDraw()
      bitmap.asImageBitmap().also { decodedCache.put(key, it) }
    } catch (_: Exception) {
      null
    }
  }

  private fun calculateInSampleSize(width: Int, height: Int): Int {
    var inSampleSize = 1
    if (height > MAX_DIMENSION_PX || width > MAX_DIMENSION_PX) {
      val halfHeight = height / 2
      val halfWidth = width / 2
      while (halfHeight / inSampleSize >= MAX_DIMENSION_PX && halfWidth / inSampleSize >= MAX_DIMENSION_PX) {
        inSampleSize *= 2
      }
    }
    return inSampleSize
  }

  private fun scaleBitmap(bitmap: Bitmap): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= MAX_DIMENSION_PX && height <= MAX_DIMENSION_PX) return bitmap
    val ratio = minOf(MAX_DIMENSION_PX.toFloat() / width, MAX_DIMENSION_PX.toFloat() / height)
    val newWidth = (width * ratio).toInt().coerceAtLeast(1)
    val newHeight = (height * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
  }
}
