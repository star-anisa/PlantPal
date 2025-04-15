package com.dama.plantpal

import Config
import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import android.util.Log
fun calculateHealthIndex(contentResolver: ContentResolver, uri: Uri): String {
    return try {
        contentResolver.openInputStream(uri)?.use { inputStream ->
            val bitmap = BitmapFactory.decodeStream(inputStream) ?: return "Error decoding image"

            val width = bitmap.width
            val height = bitmap.height
            val totalPixels = width * height
            if (totalPixels == 0) return "0.0"

            val pixels = IntArray(totalPixels)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

            var sumGreen = 0L
            var sumRed = 0L
            var sumBlue = 0L

            for (pixel in pixels) {
                sumGreen += Color.green(pixel)
                sumRed += Color.red(pixel)
                sumBlue += Color.blue(pixel)
            }

            val avgGreen = sumGreen.toDouble() / totalPixels
            val avgRed = sumRed.toDouble() / totalPixels
            val avgBlue = sumBlue.toDouble() / totalPixels

            val denominator = avgGreen + avgRed - avgBlue
            if (denominator == 0.0) "0" else {
                var healthIndex = (avgGreen - avgRed) / denominator
                healthIndex = (healthIndex * 10).coerceAtMost(3.0)
                "%.1f".format(healthIndex)
            }
        } ?: "Error opening image"
    } catch (e: Exception) {
        "Error: ${e.localizedMessage}"
    }
}

fun imageUriToBase64(contentResolver: ContentResolver, uri: Uri): String {
    return try {
        val inputStream = contentResolver.openInputStream(uri)
        val bytes = inputStream?.readBytes() ?: ByteArray(0)
        Base64.encodeToString(bytes, Base64.DEFAULT)
    } catch (e: Exception) {
        Log.e("ImageBase64", "Failed to convert image to Base64: ${e.message}", e)
        ""
    }
}

fun loadBitmapFromUri(contentResolver: ContentResolver, uri: Uri): Bitmap? {
    return try {
        contentResolver.openInputStream(uri)?.use { inputStream ->
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeStream(inputStream, null,null)

            options.inJustDecodeBounds = false
            options.inScaled = false
            options.inPreferredConfig = Bitmap.Config.ARGB_8888

            contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, null)
            }
        }
    } catch (e: Exception) {
        Log.e("ImageLoad", "Error loading bitmap: ${e.message}")
        null
    }
}
