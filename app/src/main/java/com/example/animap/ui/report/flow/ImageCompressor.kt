package com.example.animap.ui.report.flow

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min

object ImageCompressor {
    private const val MAX_EDGE = 1280
    private const val TARGET_BYTES = 400_000L

    suspend fun compress(context: Context, source: Uri, out: File): Long = withContext(Dispatchers.IO) {
        val baseBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            decodeWithImageDecoder(context, source)
        } else {
            decodeWithBitmapFactory(context, source)
        }

        var scaleFactor = min(1f, MAX_EDGE / max(baseBitmap.width, baseBitmap.height).toFloat())
        out.parentFile?.mkdirs()

        while (true) {
            val targetW = max(1, (baseBitmap.width * scaleFactor).toInt())
            val targetH = max(1, (baseBitmap.height * scaleFactor).toInt())
            val scaled = if (targetW == baseBitmap.width && targetH == baseBitmap.height) {
                baseBitmap
            } else {
                baseBitmap.scale(targetW, targetH)
            }

            var quality = 85
            do {
                FileOutputStream(out).use { scaled.compress(Bitmap.CompressFormat.JPEG, quality, it) }
                quality -= 10
            } while (out.length() > TARGET_BYTES && quality >= 45)

            if (scaled !== baseBitmap) scaled.recycle()
            if (out.length() <= TARGET_BYTES || scaleFactor <= 0.4f) break
            scaleFactor *= 0.75f
        }

        baseBitmap.recycle()
        require(out.exists() && out.length() > 0L) { "Empty compressed image" }
        out.length()
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoder(context: Context, source: Uri): Bitmap {
        val imgSource = ImageDecoder.createSource(context.contentResolver, source)
        return ImageDecoder.decodeBitmap(imgSource) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val maxDim = max(info.size.width, info.size.height)
            if (maxDim > MAX_EDGE) {
                val ratio = MAX_EDGE.toFloat() / maxDim.toFloat()
                decoder.setTargetSize(
                    max(1, (info.size.width * ratio).toInt()),
                    max(1, (info.size.height * ratio).toInt())
                )
            }
        }
    }

    private fun decodeWithBitmapFactory(context: Context, source: Uri): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unreadable image" }

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_EDGE * 2) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(source)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: error("Unreadable image")

        val rotation = resolver.openInputStream(source)?.use { exifRotation(it) } ?: 0
        if (rotation == 0) return decoded

        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    private fun exifRotation(input: InputStream): Int = try {
        when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    } catch (_: Exception) {
        0
    }
}