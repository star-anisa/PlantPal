package com.dama.plantpal


import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.InputStream

//class ImageProcessingUtils {
//
//    companion object {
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

fun imageUriToBase64(contentResolver: ContentResolver, uri: Uri): String? {
    return try {
        val inputStream: InputStream? = contentResolver.openInputStream(uri)
        val bitmap = BitmapFactory.decodeStream(inputStream)
        inputStream?.close()

        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
        val byteArray = outputStream.toByteArray()
        "data:image/jpg;base64," + Base64.encodeToString(byteArray, Base64.NO_WRAP)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun applyContrastStretch(bitmap: Bitmap): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

    // Calculate histogram for the red channel
    val hist = IntArray(256)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel = bitmap.getPixel(x, y)
            val r = (pixel shr 16) and 0xFF
            hist[r]++
        }
    }

    // Find 5th and 95th percentiles
    val totalPixels = width * height
    var low = findPercentile(hist, totalPixels, 0.05)
    var high = findPercentile(hist, totalPixels, 0.95)

    // Apply contrast stretch to all channels
    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel = bitmap.getPixel(x, y)
            val r = stretchComponent((pixel shr 16) and 0xFF, low, high)
            val g = stretchComponent((pixel shr 8) and 0xFF, low, high)
            val b = stretchComponent(pixel and 0xFF, low, high)
            val stretchedPixel = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            output.setPixel(x, y, stretchedPixel)
        }
    }
    return output
}

private fun findPercentile(hist: IntArray, total: Int, percentile: Double): Int {
    var sum = 0
    for (i in hist.indices) {
        sum += hist[i]
        if (sum >= total * percentile) return i
    }
    return 0
}

private fun stretchComponent(value: Int, inLow: Int, inHigh: Int): Int {
    return when {
        inHigh <= inLow -> value // Avoid division by zero
        else -> ((value - inLow).toFloat() / (inHigh - inLow) * 255).coerceIn(0f, 255f).toInt()
    }
}

data class PixelData(val r: Int, val g: Int, val b: Int)

fun extractPixelData(bitmap: Bitmap): List<PixelData> {
    val pixels = mutableListOf<PixelData>()
    for (y in 0 until bitmap.height) {
        for (x in 0 until bitmap.width) {
            val pixel = bitmap.getPixel(x, y)
            pixels.add(
                PixelData(
                    r = (pixel shr 16) and 0xFF,
                    g = (pixel shr 8) and 0xFF,
                    b = pixel and 0xFF
                )
            )
        }
    }
    return pixels
}

fun calculateVARI(pixels: List<PixelData>): Float {
    var totalVARI = 0f
    for (pixel in pixels) {
        val r = pixel.r.toFloat()
        val g = pixel.g.toFloat()
        val b = pixel.b.toFloat()
        val denominator = g + r - b
        totalVARI += if (denominator != 0f) (g - r) / denominator else 0f
    }
    return totalVARI / pixels.size
}

//fun calculateVARIForPixel(pixel: Pixel): Float {
//    val red = pixel.red
//    val green = pixel.green
//    val blue = pixel.blue
//    val denominator = (green + red - blue)
//    return if (denominator != 0) (green - red).toFloat() / denominator else 0f
//}


//fun calculateVARI(pixelData: List<Pixel>): Float {
//    var totalVARI = 0f
//    var pixelCount = 0
//    for (pixel in pixelData) {
//        val vari = calculateVARIForPixel(pixel)
//        totalVARI += vari
//        pixelCount++
//    }
//    return if (pixelCount > 0) totalVARI / pixelCount else 0f
//}



data class Pixel(val red: Int, val green: Int, val blue: Int)

