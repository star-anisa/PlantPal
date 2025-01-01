package com.dama.plantpal

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File

class NDVICameraActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var processedImage: ImageView
    private lateinit var captureImageURL: Uri
    private lateinit var VARIView: TextView

    private val cameraContract = registerForActivityResult(ActivityResultContracts.TakePicture()) {
        if (it) {
            processImage(captureImageURL)
        }
    }

    private val galleryContract = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            processImage(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ndvicamera)

        captureImageURL = createImageUri()
        captureImage = findViewById(R.id.cameraView)
        processedImage = findViewById(R.id.processedView)
        VARIView = findViewById(R.id.VARIView)

        val buttonTakePicture = findViewById<Button>(R.id.takePicture)
        val buttonChooseFromGallery = findViewById<Button>(R.id.galleryImage)

        buttonTakePicture.setOnClickListener {
            cameraContract.launch(captureImageURL)
        }

        buttonChooseFromGallery.setOnClickListener {
            galleryContract.launch("image/*")
        }
    }

    private fun createImageUri(): Uri {
        val image = File(filesDir, "camera_photos.png")
        return FileProvider.getUriForFile(this, "com.dama.plantpal.FileProvider", image)
    }

    private fun processImage(uri: Uri) {
        val bitmap = loadBitmapFromUri(uri)
        bitmap?.let {
            // Display the original image
            captureImage.setImageBitmap(it)

            // Process the image to apply the VARI effect
            val pixelData = extractPixelData(it)
            val newBitmap = applyVARIPigmentation(it, pixelData)

            // Display the processed image
            processedImage.setImageBitmap(newBitmap)

            // Calculate and display the average VARI value
            val averageVARI = calculateVARI(pixelData)
            VARIView.text = String.format("VARI: %.2f", averageVARI)


        }
    }


    private fun loadBitmapFromUri(uri: Uri): Bitmap? {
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

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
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

    private fun extractPixelData(bitmap: Bitmap): List<Pixel> {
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

    private fun applyVARIPigmentation(bitmap: Bitmap, pixelData: List<Pixel>): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val newBitmap = Bitmap.createBitmap(width, height, bitmap.config)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = pixelData[y * width + x]
                val vari = calculateVARIForPixel(pixel)
                val color = when {
                    vari > 0.1 -> Color.rgb(0, 255, 0)
                    vari < 0 -> Color.rgb(139, 69, 19)
                    else -> Color.rgb(255, 255, 0)
                }
                newBitmap.setPixel(x, y, color)
            }
        }

        return newBitmap
    }

    private fun calculateVARIForPixel(pixel: Pixel): Float {
        val red = pixel.red
        val green = pixel.green
        val blue = pixel.blue

        val denominator = (green + red - blue)
        return if (denominator != 0) {
            (green - red).toFloat() / denominator
        } else {
            0f
        }
    }

    private fun calculateVARI(pixelData: List<Pixel>): Float {
        var totalVARI = 0f
        var pixelCount = 0

        for (pixel in pixelData) {
            val vari = calculateVARIForPixel(pixel)
            totalVARI += vari
            pixelCount++
        }

        return if (pixelCount > 0) totalVARI / pixelCount else 0f
    }

    data class Pixel(val red: Int, val green: Int, val blue: Int)
}
