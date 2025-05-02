package com.dama.plantpal

import Config
import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import android.util.Log
import kotlin.math.max
import kotlin.math.min

fun calculateHealthIndex(contentResolver: ContentResolver, uri: Uri): String {
    return try {
        contentResolver.openInputStream(uri)?.use { inputStream ->
            val bitmap = BitmapFactory.decodeStream(inputStream) ?: return "Error decoding image"

            val width = bitmap.width
            val height = bitmap.height
            val totalPixels = width * height
            if (totalPixels == 0) return "0.0"

            var totalPixelsUsed = 0
            var totalPixelsInVari = 0.0

            val pixels = IntArray(totalPixels)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

            for (pixel in pixels) {
                val green = Color.green(pixel).toDouble()
                val red = Color.red(pixel).toDouble()
                val blue = Color.blue(pixel).toDouble()

                val variDenominator = green + red - blue
                if (variDenominator != 0.0) {
                    val variNumerator = green - red
                    val vari = variNumerator / variDenominator
                    if (vari > 0) {
                        totalPixelsUsed++
                        totalPixelsInVari += vari
                    }
                }
            }

            if (totalPixelsUsed == 0) {
                return "0.0"
            }

            var healthIndex = totalPixelsInVari / totalPixelsUsed
            healthIndex *= 2
            healthIndex = max(0.00, min(healthIndex, 1.00))
            "%.1f".format(healthIndex)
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
