package com.dama.plantpal

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.util.Base64
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

class AssessPlantActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var captureImageURL: Uri
    private lateinit var identificationResults: TextView
    private val resultIntent = Intent()


    private val cameraContract = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            captureImage.setImageURI(captureImageURL)
            analyzeImage(captureImageURL)
        }
    }

    private val galleryContract = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            captureImage.setImageURI(it)
            analyzeImage(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_check_identification)

        captureImage = findViewById(R.id.checkIdentificationImage)
        identificationResults = findViewById(R.id.IdentificationResults)
        identificationResults.movementMethod = ScrollingMovementMethod()


        val buttonTakePicture = findViewById<Button>(R.id.IdentificationCheckCamera)
        val buttonChooseFromGallery = findViewById<Button>(R.id.IdentificationCheckGallery)

        captureImageURL = createImageUri()

        buttonTakePicture.setOnClickListener {
            cameraContract.launch(captureImageURL)
        }

        buttonChooseFromGallery.setOnClickListener {
            galleryContract.launch("image/*")
        }
    }

    private fun createImageUri(): Uri {
        val image = File(filesDir, "identification_check_photo.png")
        return FileProvider.getUriForFile(this, "com.dama.plantpal.FileProvider", image)
    }

    private fun analyzeImage(imageUri: Uri) {
        val imageBase64 = imageUriToBase64(imageUri)

        CoroutineScope(Dispatchers.IO).launch {
            processImage(imageUri) // ndvi

            withContext(Dispatchers.Main) {
                setResult(Activity.RESULT_OK, resultIntent)
                finish()
            }

            val apiResponse = callPlantIdentificationAPI(imageBase64) // identify plant


            if (apiResponse != null) {
                val plantBookResponse = callPlantBookAPI(apiResponse) // get sensor data for plant
                withContext(Dispatchers.Main) {
                    if (plantBookResponse != null) {
                        displayResults(apiResponse, plantBookResponse)
                        resultIntent.putExtra("Plant_Info", apiResponse)
                    } else {
                        identificationResults.text = "Unable to find plant details."
                    }
                }
            }
            else {
                identificationResults.text = "Unable to analyze the image. Please try again."
            }
        }
    }

    private fun imageUriToBase64(uri: Uri): String? {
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

    private fun callPlantIdentificationAPI(imageBase64: String?): String? {
        if (imageBase64 == null) return null
        val apiKey = "";
        val url = URL("https://plant.id/api/v3/identification?details=common_names,url,description,taxonomy,rank,gbif_id,inaturalist_id,image,synonyms,edible_parts,watering,best_light_condition,best_soil_type,common_uses,cultural_significance,toxicity,best_watering&language=en")

        val jsonPayload = JSONObject().apply {
            put("images", JSONArray().apply {
                put(imageBase64)
            })
            put("latitude", 49.207)
            put("longitude", 16.608)
            put("similar_images", true)
        }.toString()

        return try {
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Api-Key", apiKey)
            connection.setRequestProperty("Content-Type", "application/json")
            connection.doOutput = true

               Log.d("API_DEBUG", "Payload: $jsonPayload")

            connection.outputStream.use { outputStream ->
                outputStream.write(jsonPayload.toByteArray())
                outputStream.flush()
            }

            // Check the response code
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
                val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                     Log.d("API_SUCCESS", "Response Body: $responseBody")
                responseBody
            } else {
                val errorResponse = connection.errorStream?.bufferedReader()?.use { it.readText() }
                     Log.e("API_ERROR", "Response Code: $responseCode\nError: $errorResponse")
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
                   Log.e("API_ERROR", "Exception occurred: ${e.message}")
            null
        }
    }

    private fun callPlantBookAPI(apiResponse: String): String? {
        val apiKey = "";
        val jsonResponse = JSONObject(apiResponse)
        val firstPlantName = jsonResponse.getJSONObject("result")
            .getJSONObject("classification")
            .getJSONArray("suggestions")
            .getJSONObject(0)
            .getString("name").lowercase().replace("-", " ") // plantID has a "-" in some plant names, where plant book always uses spaces
        Log.d("first plant name", firstPlantName)

        val url = URL("https://open.plantbook.io/api/v1/plant/detail/$firstPlantName/")

        return try {
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Authorization", "Token $apiKey")

            // Check the response code
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
                val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                    Log.d("API_SUCCESS", "Response Body: $responseBody")
                responseBody
            } else {
                val errorResponse = connection.errorStream?.bufferedReader()?.use { it.readText() }
                     Log.e("API_ERROR", "Response Code: $responseCode\nError: $errorResponse")
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
                   Log.e("API_ERROR", "Exception occurred: ${e.message}")
            null
        }
    }

    private suspend fun processImage(uri: Uri) {
        val bitmap = loadBitmapFromUri(uri)
        bitmap?.let {
            val contrastedBitmap = applyContrastStretch(it)

            // Update the UI on the main thread
            withContext(Dispatchers.Main) {
                captureImage.setImageBitmap(contrastedBitmap)
            }

            val pixelData = extractPixelData(contrastedBitmap)
            val finalBitmap = applyVARIThresholding(contrastedBitmap, pixelData)

            // Continue processing, and if you need to update the UI again, switch back to Main dispatcher.
            val finalPixelData = extractPixelData(finalBitmap)
            val averageVARI = calculateVARI(finalPixelData)
            val averageMPRI = calculateMPRI(finalPixelData)
            val averageGLI = calculateGLI(finalPixelData)
            val averageTGI = calculateTGI(finalPixelData)

            val jsonObject = JSONObject().apply {
                put("averageVARI", averageVARI)
                put("averageMPRI", averageMPRI)
                put("averageGLI", averageGLI)
                put("averageTGI", averageTGI)
            }
            resultIntent.putExtra("NDVI_Data", jsonObject.toString())

            Log.d( "MEOW", jsonObject.toString())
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

    private fun applyContrastStretch(bitmap: Bitmap): Bitmap {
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

    private fun List<Int>.percentile(percentile: Int): Int {
        val sorted = this.sorted()
        val index = (percentile / 100.0 * sorted.size).toInt().coerceIn(0, sorted.size - 1)
        return sorted[index]
    }

    private fun stretch(value: Int, inMin: Int, inMax: Int, outMin: Int, outMax: Int): Int {
        return ((value - inMin).toFloat() / (inMax - inMin) * (outMax - outMin) + outMin).toInt()
            .coerceIn(outMin, outMax)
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

    private fun applyVARIThresholding(bitmap: Bitmap, pixelData: List<Pixel>): Bitmap {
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
    private fun calculateMPRI(pixelData: List<Pixel>): Float {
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

    private fun calculateGLI(pixelData: List<Pixel>): Float {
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

    private fun calculateTGI(pixelData: List<Pixel>): Float {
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
        return if (pixelCount > 0) totalTGI / pixelCount else 0f
    }


    private fun applyWhiteBalance(bitmap: Bitmap): Bitmap {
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


    private fun applyNoiseReduction(bitmap: Bitmap): Bitmap {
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

    private fun displayResults(apiResponse: String, plantBookResponse: String) {
        try {


            val jsonResponse = JSONObject(apiResponse)
            val result = jsonResponse.getJSONObject("result")
            val identificationSuggestions = result.getJSONObject("classification").getJSONArray("suggestions")
            val identificationDetails = StringBuilder()
//            for (i in 0 until identificationSuggestions.length()) {
            val plantID = identificationSuggestions.getJSONObject(0) // for now just take the first suggestion
            val name = plantID.getString("name")
            val probability = plantID.getDouble("probability") * 100

            identificationDetails.append("$name - Probability: ${"%.2f".format(probability)}%\n")

            val similarImages = plantID.getJSONArray("similar_images")
            for (j in 0 until similarImages.length()) {
                val image = similarImages.getJSONObject(j)
                val imageUrl = image.getString("url_small") // Small thumbnail URL
                identificationDetails.append("  Similar Image: $imageUrl\n")
            }

            val details = plantID.getJSONObject("details")
            val description = details.getJSONObject("description")
            val value = description.getString("value")
            val bestLightCondition = details.getString("best_light_condition")
            identificationDetails.append("Description: $value\n$bestLightCondition\n\n")

            val plantBookJSONObject = JSONObject(plantBookResponse)
            identificationDetails.append("Environmental Needs: $plantBookJSONObject")
            identificationResults.text = "Plant Identification:\n$identificationDetails"
            val intent = Intent(this, PlantFormActivity::class.java)
            intent.putExtra("plantIdentificationResults", identificationDetails.toString())
            startActivity(intent)
            resultIntent.putExtra("Plant_Info", identificationDetails.toString())
            setResult(Activity.RESULT_OK, resultIntent)

        } catch (e: Exception) {
            e.printStackTrace()
            identificationResults.text = "Failed to parse the response. Please try again."
        }
    }

}
