package com.dama.plantpal

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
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

class CheckDiseaseActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var captureImageURL: Uri
    private lateinit var diseaseResults: TextView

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
        setContentView(R.layout.activity_check_disease)

        captureImage = findViewById(R.id.checkDiseaseImage)
        diseaseResults = findViewById(R.id.diseaseResults)

        val buttonTakePicture = findViewById<Button>(R.id.diseaseCheckCamera)
        val buttonChooseFromGallery = findViewById<Button>(R.id.diseaseCheckGallery)

        captureImageURL = createImageUri()

        buttonTakePicture.setOnClickListener {
            cameraContract.launch(captureImageURL)
        }

        buttonChooseFromGallery.setOnClickListener {
            galleryContract.launch("image/*")
        }
    }

    private fun createImageUri(): Uri {
        val image = File(filesDir, "disease_check_photo.png")
        return FileProvider.getUriForFile(this, "com.dama.plantpal.FileProvider", image)
    }

    private fun analyzeImage(imageUri: Uri) {
        val imageBase64 = imageUriToBase64(imageUri)

        CoroutineScope(Dispatchers.IO).launch {
            val apiResponse = callPlantHealthAPI(imageBase64)
            withContext(Dispatchers.Main) {
                if (apiResponse != null) {
                    displayResults(apiResponse)
                } else {
                    diseaseResults.text = "Unable to analyze the image. Please try again."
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

    private fun callPlantHealthAPI(imageBase64: String?): String? {
        if (imageBase64 == null) return null

        val apiKey = "bmB2Qt48Jz1XES7oZGw1LJZMGSjYK0anYuxPGChqLSVDPTcdKc"
        val url = URL("https://plant.id/api/v3/health_assessment?details=local_name,description,url,treatment,classification,common_names,cause")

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

    private fun displayResults(apiResponse: String) {
        try {
            val jsonResponse = JSONObject(apiResponse)
            val result = jsonResponse.getJSONObject("result")
            val isHealthy = result.getJSONObject("is_healthy").getBoolean("binary")
            val healthStatus = if (isHealthy) {
                "The plant is healthy."
            } else {
                "The plant might have some issues."
            }

            val diseaseSuggestions = result.getJSONObject("disease").getJSONArray("suggestions")
            val diseaseDetails = StringBuilder()
            for (i in 0 until diseaseSuggestions.length()) {
                val disease = diseaseSuggestions.getJSONObject(i)
                val name = disease.getString("name")
                val probability = disease.getDouble("probability") * 100

                diseaseDetails.append("$name - Probability: ${"%.2f".format(probability)}%\n")

                val similarImages = disease.getJSONArray("similar_images")
                for (j in 0 until similarImages.length()) {
                    val image = similarImages.getJSONObject(j)
                    val imageUrl = image.getString("url_small") // Small thumbnail URL
                    diseaseDetails.append("  Similar Image: $imageUrl\n")
                }

                val details = disease.getJSONObject("details")
                val description = details.getString("description")
                val treatment = details.optJSONObject("treatment")
                val treatmentInfo = treatment?.let {
                    "Treatment: ${it.toString()}"
                } ?: "No treatment info available."

                diseaseDetails.append("Description: $description\n$treatmentInfo\n\n")
            }

            val resultsText = "$healthStatus\n\nDiseases Detected:\n$diseaseDetails"
            diseaseResults.text = resultsText

        } catch (e: Exception) {
            e.printStackTrace()
            diseaseResults.text = "Failed to parse the response. Please try again."
        }
    }

}
