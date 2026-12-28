package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.provider.OpenableColumns
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter

sealed interface QrDecodeResult {
  data class Success(val payload: String, val previewBitmap: Bitmap) : QrDecodeResult

  data class Error(val message: String) : QrDecodeResult
}

/**
 * Safely decodes QR code images selected via Android Photo Picker (zero storage permission)
 * and live CameraX preview frames. Validates MIME type, file size (<= 5 MB), and handles
 * malformed/non-QR images gracefully.
 */
object QrCodeHelper {
  private const val MAX_FILE_BYTES = 5L * 1024L * 1024L // 5 MB safety limit
  private const val MAX_DIMENSION_PX = 1280

  private val ALLOWED_MIME_TYPES = setOf("image/png", "image/jpeg", "image/jpg", "image/webp")

  private val QR_HINTS =
    mapOf(
      DecodeHintType.TRY_HARDER to true,
      DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
    )

  fun decodeFromUri(context: Context, uri: Uri): QrDecodeResult {
    return try {
      val mimeType = context.contentResolver.getType(uri)?.lowercase().orEmpty()
      if (mimeType.isNotEmpty() && mimeType !in ALLOWED_MIME_TYPES) {
        return QrDecodeResult.Error(
          "Unsupported file type ($mimeType). Please choose a PNG, JPG, or WebP QR code image."
        )
      }

      val fileSize = queryFileSize(context, uri)
      if (fileSize > MAX_FILE_BYTES) {
        return QrDecodeResult.Error(
          "Image exceeds the 5 MB safety limit. Please pick a smaller QR code image."
        )
      }

      val bitmap =
        decodeSampledBitmap(context, uri)
          ?: return QrDecodeResult.Error("Unable to read image data. The file may be corrupted.")

      val decoded = decodeBitmap(bitmap)
      if (decoded.isNullOrBlank()) {
        QrDecodeResult.Error(
          "No valid QR code found in this image. Ensure the QR code is clear, uncropped, and well-lit."
        )
      } else {
        QrDecodeResult.Success(payload = decoded.trim(), previewBitmap = bitmap)
      }
    } catch (_: SecurityException) {
      QrDecodeResult.Error("Permission to read the selected image was denied.")
    } catch (_: OutOfMemoryError) {
      QrDecodeResult.Error("Image is too large to decode safely in memory.")
    } catch (_: Exception) {
      QrDecodeResult.Error("Could not safely decode this QR code image.")
    }
  }

  /**
   * Decodes a QR code directly from a CameraX YUV_420_888 ImageProxy frame offline.
   * Respects rowStride and pixelStride and always expects caller to close the ImageProxy.
   */
  fun decodeImageProxy(imageProxy: ImageProxy): String? {
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val width = imageProxy.width
    val height = imageProxy.height
    if (width <= 0 || height <= 0) return null

    val buffer = plane.buffer
    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    val yData = ByteArray(width * height)

    val rowBuffer = ByteArray(rowStride)
    buffer.rewind()
    for (row in 0 until height) {
      val remaining = buffer.remaining()
      val length = if (remaining < rowStride) remaining else rowStride
      if (length <= 0) break
      buffer.get(rowBuffer, 0, length)
      val outOffset = row * width
      if (pixelStride == 1) {
        System.arraycopy(rowBuffer, 0, yData, outOffset, minOf(width, length))
      } else {
        for (col in 0 until width) {
          val srcIdx = col * pixelStride
          if (srcIdx < length) {
            yData[outOffset + col] = rowBuffer[srcIdx]
          }
        }
      }
    }

    val source = PlanarYUVLuminanceSource(yData, width, height, 0, 0, width, height, false)
    val reader = MultiFormatReader()
    return try {
      reader.decode(BinaryBitmap(HybridBinarizer(source)), QR_HINTS).text?.trim()
    } catch (_: NotFoundException) {
      // Fallback: check 90-degree rotated Y plane for portrait handheld orientation
      try {
        val rotated = rotateYPlane90(yData, width, height)
        val rotSource = PlanarYUVLuminanceSource(rotated, height, width, 0, 0, height, width, false)
        reader.decode(BinaryBitmap(HybridBinarizer(rotSource)), QR_HINTS).text?.trim()
      } catch (_: Exception) {
        null
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun rotateYPlane90(src: ByteArray, width: Int, height: Int): ByteArray {
    val dst = ByteArray(src.size)
    for (y in 0 until height) {
      for (x in 0 until width) {
        dst[x * height + (height - 1 - y)] = src[y * width + x]
      }
    }
    return dst
  }

  fun decodeBitmap(bitmap: Bitmap): String? {
    val width = bitmap.width
    val height = bitmap.height
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val source = RGBLuminanceSource(width, height, pixels)
    val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
    return try {
      MultiFormatReader().decode(binaryBitmap, QR_HINTS).text
    } catch (_: NotFoundException) {
      null
    }
  }

  /** Generates a crisp offline QR code Bitmap for controlled Project Expo demos. */
  fun generateDemoQrBitmap(content: String, sizePx: Int = 360): Bitmap? {
    return try {
      val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
      val pixels = IntArray(sizePx * sizePx)
      for (y in 0 until sizePx) {
        val offset = y * sizePx
        for (x in 0 until sizePx) {
          pixels[offset + x] = if (matrix.get(x, y)) Color.parseColor("#070D1B") else Color.WHITE
        }
      }
      Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun queryFileSize(context: Context, uri: Uri): Long {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
      val idx = c.getColumnIndex(OpenableColumns.SIZE)
      if (idx != -1 && c.moveToFirst() && !c.isNull(idx)) {
        return c.getLong(idx)
      }
    }
    return 0L
  }

  private fun decodeSampledBitmap(context: Context, uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, bounds)
    } ?: return null

    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (
      bounds.outWidth / sampleSize > MAX_DIMENSION_PX ||
        bounds.outHeight / sampleSize > MAX_DIMENSION_PX
    ) {
      sampleSize *= 2
    }

    val decodeOpts =
      BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
    return context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, decodeOpts)
    }
  }
}
