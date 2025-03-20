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
import com.dama.plantpal.PlantApiService.callPlantHealthAPI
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
