package com.dama.plantpal


import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.InputStream

//class ImageProcessingUtils {
//
//    companion object {

fun loadBitmapFromUri(contentResolver: ContentResolver, uri: Uri): Bitmap? {
    return try {
        contentResolver.openInputStream(uri)?.use { inputStream ->
            val options = BitmapFactory.Options()
            options.inJustDecodeBounds = true
            BitmapFactory.decodeStream(inputStream, null, options)
            options.inSampleSize = calculateInSampleSize(options, 800, 800)
            options.inJustDecodeBounds = false
            inputStream.close()
            contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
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
    val contrastedBitmap = Bitmap.createBitmap(width, height, bitmap.config)
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val intensities = pixels.map { Color.red(it) }
    val inMin = intensities.percentile(5)
    val inMax = intensities.percentile(95)
    val outMin = 0
    val outMax = 255
    val stretchedPixels = pixels.map { pixel ->
        val r = stretch(Color.red(pixel), inMin, inMax, outMin, outMax)
        val g = stretch(Color.green(pixel), inMin, inMax, outMin, outMax)
        val b = stretch(Color.blue(pixel), inMin, inMax, outMin, outMax)
        Color.rgb(r, g, b)
    }
    contrastedBitmap.setPixels(stretchedPixels.toIntArray(), 0, width, 0, 0, width, height)
    return contrastedBitmap
}

private fun stretch(value: Int, inMin: Int, inMax: Int, outMin: Int, outMax: Int): Int {
    return ((value - inMin).toFloat() / (inMax - inMin) * (outMax - outMin) + outMin).toInt()
        .coerceIn(outMin, outMax)
}

private fun List<Int>.percentile(percentile: Int): Int {
    val sorted = this.sorted()
    val index = (percentile / 100.0 * sorted.size).toInt().coerceIn(0, sorted.size - 1)
    return sorted[index]
}

fun extractPixelData(bitmap: Bitmap): List<Pixel> {
    val width = bitmap.width
    val height = bitmap.height
    val pixelData = mutableListOf<Pixel>()
    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel = bitmap.getPixel(x, y)
            val red = Color.red(pixel)
            val green = Color.green(pixel)
            val blue = Color.blue(pixel)
            pixelData.add(Pixel(red, green, blue))
        }
    }
    return pixelData
}

fun applyVARIThresholding(bitmap: Bitmap, pixelData: List<Pixel>): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    val newBitmap = Bitmap.createBitmap(width, height, bitmap.config)

    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel = pixelData[y * width + x]
            val vari = calculateVARIForPixel(pixel)
            val color = if (vari < 0.1) {
                Color.BLACK
            } else {
                bitmap.getPixel(x, y)
            }
            newBitmap.setPixel(x, y, color)
        }
    }

    return newBitmap
}

fun calculateVARIForPixel(pixel: Pixel): Float {
    val red = pixel.red
    val green = pixel.green
    val blue = pixel.blue
    val denominator = (green + red - blue)
    return if (denominator != 0) (green - red).toFloat() / denominator else 0f
}

fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
    val height = options.outHeight
    val width = options.outWidth
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while ((halfHeight / inSampleSize) > reqHeight && (halfWidth / inSampleSize) > reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}

fun calculateVARI(pixelData: List<Pixel>): Float {
    var totalVARI = 0f
    var pixelCount = 0
    for (pixel in pixelData) {
        val vari = calculateVARIForPixel(pixel)
        totalVARI += vari
        pixelCount++
    }
    return if (pixelCount > 0) totalVARI / pixelCount else 0f
}

fun calculateMPRI(pixelData: List<Pixel>): Float {
    var totalMPRI = 0f
    var pixelCount = 0
    for (pixel in pixelData) {
        val green = pixel.green.toFloat()
        val red = pixel.red.toFloat()
        val denominator = green + red
        val mpri = if (denominator != 0f) {
            (green - red) / denominator
        } else {
            0f
        }
        totalMPRI += mpri
        pixelCount++
    }
    return if (pixelCount > 0) totalMPRI / pixelCount else 0f
}

fun calculateGLI(pixelData: List<Pixel>): Float {
    var totalGLI = 0f
    var pixelCount = 0
    for (pixel in pixelData) {
        val green = pixel.green.toFloat()
        val red = pixel.red.toFloat()
        val blue = pixel.blue.toFloat()
        val numerator = (2 * green) - (red - blue)
        val denominator = (2 * green) + (red + blue)
        val gli = if (denominator != 0f) {
            numerator / denominator
        } else {
            0f
        }
        totalGLI += gli
        pixelCount++
    }
    return if (pixelCount > 0) totalGLI / pixelCount else 0f
}

fun calculateTGI(pixelData: List<Pixel>): Float {
    var totalTGI = 0f
    var pixelCount = 0
    for (pixel in pixelData) {
        val green = pixel.green.toFloat()
        val red = pixel.red.toFloat()
        val blue = pixel.blue.toFloat()
        val tgi = ((green - 0.39f) * (red - 0.61f))* blue // Use `f` for literals
        totalTGI += tgi
        pixelCount++
    }
    return if (pixelCount > 0) totalTGI / pixelCount else 0f        }

fun applyWhiteBalance(bitmap: Bitmap): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    val balancedBitmap = Bitmap.createBitmap(width, height, bitmap.config)

    val redBalance = 1.2f
    val greenBalance = 1.0f
    val blueBalance = 0.9f

    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel = bitmap.getPixel(x, y)
            var r = Color.red(pixel)
            var g = Color.green(pixel)
            var b = Color.blue(pixel)

            r = (r * redBalance).toInt().coerceIn(0, 255)
            g = (g * greenBalance).toInt().coerceIn(0, 255)
            b = (b * blueBalance).toInt().coerceIn(0, 255)

            balancedBitmap.setPixel(x, y, Color.rgb(r, g, b))
        }
    }

    return balancedBitmap
}

fun applyNoiseReduction(bitmap: Bitmap): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    val reducedBitmap = Bitmap.createBitmap(width, height, bitmap.config)


    val kernelSize = 3
    val offset = kernelSize / 2

    for (y in offset until height - offset) {
        for (x in offset until width - offset) {
            var r = 0
            var g = 0
            var b = 0

            for (ky in -offset..offset) {
                for (kx in -offset..offset) {
                    val pixel = bitmap.getPixel(x + kx, y + ky)
                    r += Color.red(pixel)
                    g += Color.green(pixel)
                    b += Color.blue(pixel)
                }
            }

            val numPixels = kernelSize * kernelSize
            r /= numPixels
            g /= numPixels
            b /= numPixels

            reducedBitmap.setPixel(x, y, Color.rgb(r, g, b))
        }
    }

    return reducedBitmap
}

data class Pixel(val red: Int, val green: Int, val blue: Int)

