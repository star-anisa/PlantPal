package com.dama.plantpal

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import io.github.cdimascio.dotenv.dotenv

public val dotenv = dotenv{
    directory = "./assets"
    filename = "env"}

class IdentifyPlantActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var captureImageURL: Uri
    private lateinit var identificationResults: TextView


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
            val apiResponse = callPlantIdentificationAPI(imageBase64)
            val plantBookResponse = callPlantBookAPI()
            withContext(Dispatchers.Main) {
                if (apiResponse != null && plantBookResponse != null) {
                    displayResults(apiResponse, plantBookResponse)
                } else {
                    identificationResults.text = "Unable to analyze the image. Please try again."
                }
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
        val apiKey = dotenv["PLANT_ID_API_KEY"]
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

            //   Log.d("API_DEBUG", "Payload: $jsonPayload")

            connection.outputStream.use { outputStream ->
                outputStream.write(jsonPayload.toByteArray())
                outputStream.flush()
            }

            // Check the response code
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
                val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                //     Log.d("API_SUCCESS", "Response Body: $responseBody")
                responseBody
            } else {
                val errorResponse = connection.errorStream?.bufferedReader()?.use { it.readText() }
                //     Log.e("API_ERROR", "Response Code: $responseCode\nError: $errorResponse")
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            //       Log.e("API_ERROR", "Exception occurred: ${e.message}")
            null
        }
    }

    private fun callPlantBookAPI(): String? {
//        if (imageBase64 == null) return null
        val apiKey = dotenv["PLANT_BOOK_API_KEY"]
        val url = URL("https://open.plantbook.io/api/v1/plant/search?limit=1000&alias=lilium") // hardcoding alias name for now

//        val jsonPayload = JSONObject().apply {
//            put("images", JSONArray().apply {
//                put(imageBase64)
//            })
//            put("latitude", 49.207)
//            put("longitude", 16.608)
//            put("similar_images", true)
//        }.toString()

        return try {
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Authorization", "Token $apiKey")
//            connection.setRequestProperty("Content-Type", "application/json")
//            connection.doOutput = true

            //   Log.d("API_DEBUG", "Payload: $jsonPayload")

//            connection.outputStream.use { outputStream ->
//                outputStream.write(jsonPayload.toByteArray())
//                outputStream.flush()
//            }

            // Check the response code
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
                val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                //     Log.d("API_SUCCESS", "Response Body: $responseBody")
                responseBody
            } else {
                val errorResponse = connection.errorStream?.bufferedReader()?.use { it.readText() }
                //     Log.e("API_ERROR", "Response Code: $responseCode\nError: $errorResponse")
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            //       Log.e("API_ERROR", "Exception occurred: ${e.message}")
            null
        }
    }

    private fun displayResults(apiResponse: String, plantBookResponse: String) {
        try {
            val jsonResponse = JSONObject(apiResponse)
            val result = jsonResponse.getJSONObject("result")

            val identificationSuggestions = result.getJSONObject("classification").getJSONArray("suggestions")
            val identificationDetails = StringBuilder()
            for (i in 0 until identificationSuggestions.length()) {
                val plantID = identificationSuggestions.getJSONObject(i)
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
            }

            val resultsText = "Plant Identification:\n$identificationDetails"
            identificationResults.text = resultsText

        } catch (e: Exception) {
            e.printStackTrace()
            identificationResults.text = "Failed to parse the response. Please try again."
        }
    }

}
