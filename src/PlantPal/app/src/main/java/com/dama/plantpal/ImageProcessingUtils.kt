package com.dama.plantpal


import LoadingHelper
import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun calculateHealthIndex(contentResolver: ContentResolver, uri: Uri): String {
    lateinit var averageVARI: String
    val bitmap = loadBitmapFromUri(contentResolver, uri)
    bitmap?.let {
        val contrastedBitmap = applyContrastStretch(it)
        val finalPixelData = extractPixelData(contrastedBitmap)
        averageVARI = calculateVARI(finalPixelData).toString()
    }
    return averageVARI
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

fun applyContrastStretch(bitmap: Bitmap): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

    val hist = IntArray(256)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel = bitmap.getPixel(x, y)
            val r = (pixel shr 16) and 0xFF
            hist[r]++
        }
    }

    val totalPixels = width * height
    var low = findPercentile(hist, totalPixels, 0.05)
    var high = findPercentile(hist, totalPixels, 0.95)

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

//suspend fun handleReassessment(activity: AppCompatActivity, imageUri: Uri) {
//    val intent = activity.intent
//    val userId = intent.getStringExtra("userId") ?: run {
//        LoadingHelper.showLoading(false)
//        showToast(activity, "User ID missing")
//        activity.finish()
//        return
//    }
//
//    val plantName = intent.getStringExtra("plantName") ?: run {
//        showLoading(false)
//        showToast(activity, "Plant name missing")
//        activity.finish()
//        return
//    }
//
//    val currentDate = SimpleDateFormat("dd-MM-yyyy-HH:mm", Locale.ROOT).format(Date())
//
//
//    val vari = withContext(Dispatchers.Default) {
//        calculateHealthIndex(activity.contentResolver, imageUri)
//    }
//    val updates = hashMapOf<String, Any>(
//        "healthIndexesWithTimestamp/$currentDate" to vari,
//        "latestHealthIndex" to mapOf(
//            "value" to vari,
//            "timestamp" to currentDate,
//            "image" to imageUri
//        )
//    )
//
//    showLoading(true, "Updating health data...")
//
//    FirebaseDatabase.getInstance().reference
//        .child("users")
//        .child(userId)
//        .child("plants")
//        .child(plantName)
//        .updateChildren(updates)
//        .addOnCompleteListener { task ->
//            showLoading(false)
//            if (task.isSuccessful) {
//                showToast(activity, "Health data updated!")
//                activity.setResult(AppCompatActivity.RESULT_OK)
//            } else {
//                showToast(
//                    activity,
//                    "Update failed: ${task.exception?.message}")
//                activity.setResult(AppCompatActivity.RESULT_CANCELED)
//            }
//            activity.finish()
//        }
//}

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

//data class Pixel(val red: Int, val green: Int, val blue: Int)

