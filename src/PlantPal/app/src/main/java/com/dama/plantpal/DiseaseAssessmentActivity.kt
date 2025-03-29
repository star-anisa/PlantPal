package com.dama.plantpal

import DiseaseResponse
import DiseaseSuggestion
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.dama.plantpal.PlantApiService.callPlantHealthAPI
import com.dama.plantpal.PlantApiService.uploadImageToS3
import com.google.firebase.database.FirebaseDatabase
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class DiseaseAssessmentActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var identificationResults: TextView
    private lateinit var loadingScreen: View
    private lateinit var loadingSpinner: ImageView
    private lateinit var loadingText: TextView
    private lateinit var diseaseNames: TextView
    private var currentSuggestionIndex = 0
    private lateinit var nickname: String
    private lateinit var userId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plant_or_disease_identification)

        nickname = sanitizePlantName(intent.getStringExtra("nickname") ?: "")
        userId = intent.getStringExtra("userId") ?: ""
        val imageUriString = intent.getStringExtra("IMAGE_URI")
        val imageUri = Uri.parse(imageUriString)

        initializeViews()
        setupImage(imageUri)
        analyzeImage(imageUri)
    }

    private fun initializeViews() {
        loadingScreen = findViewById(R.id.loadingScreen)
        loadingSpinner = findViewById(R.id.loadingSpinner)
        Glide.with(this)
            .asGif()
            .load(R.drawable.loading_spinner)
            .into(loadingSpinner)
        loadingText = findViewById(R.id.loadingScreenPlaceHolder)

        captureImage = findViewById(R.id.userPlantImage)
        identificationResults = findViewById(R.id.results)
        diseaseNames = findViewById(R.id.suggestedNames)
    }

    private fun setupImage(imageUri: Uri) {
        Glide.with(this)
            .load(imageUri)
            .placeholder(R.drawable.login_page_image)
            .error(R.drawable.login_page_image)
            .into(captureImage)
    }

    private fun analyzeImage(imageUri: Uri) {
        lifecycleScope.launch {
            try {
                showLoading("Analyzing plant health")
                val imageBase64 = withContext(Dispatchers.IO) {
                    imageUriToBase64(contentResolver, imageUri)
                        ?: throw IOException("Failed to convert image to base64")
                }

                val imageUrl = withContext(Dispatchers.IO) {
                    uploadImageToS3(
                        contentResolver = contentResolver,
                        uri = imageUri,
                        userId = userId,
                        nickname = nickname
                    )
                }

                val apiResponse = withContext(Dispatchers.IO) {
                    callPlantHealthAPI(imageBase64)
                        ?: throw IOException("Empty response from API")
                }
                Log.d("HVRTHV", apiResponse)

                val diseaseResponse = parseDiseaseResponse(apiResponse)
                diseaseResponse?.let {
                    displayDiseaseResults(it, currentSuggestionIndex)
                    setupActionButtons(it, imageUrl)
                } ?: showError("Invalid server response")

            } catch (e: Exception) {
                handleError(e)
            } finally {
                hideLoading()
            }
        }
    }

    private fun parseDiseaseResponse(jsonString: String?): DiseaseResponse? {
        return try {
            Gson().fromJson(jsonString, DiseaseResponse::class.java)
        } catch (e: JsonSyntaxException) {
            Log.e("DiseaseAssessment", "JSON parsing error", e)
            null
        }
    }

    private suspend fun displayDiseaseResults(response: DiseaseResponse, index: Int) {
        withContext(Dispatchers.Main) {
            try {
                val suggestion = response.result.disease.suggestions[index]

                val treatmentText = buildString {
                    append("\nCHEMICAL:\n")
                    val chemical = suggestion.details.treatment.chemical
                    if (!chemical.isNullOrEmpty()) {
                        append(chemical.joinToString("\n"))
                    } else {
                        append("Not available")
                    }
                    append("\n\n")

                    append("BIOLOGICAL:\n")
                    val biological = suggestion.details.treatment.biological
                    if (!biological.isNullOrEmpty()) {
                        append(biological.joinToString("\n"))
                    } else {
                        append("Not available")
                    }
                    append("\n\n")

                    append("PREVENTION:\n")
                    val prevention = suggestion.details.treatment.prevention
                    if (!prevention.isNullOrEmpty()) {
                        append(prevention.joinToString("\n"))
                    } else {
                        append("Not available")
                    }
                }

                val currentSuggestion = ((index % response.result.disease.suggestions.size) + 1).toString() + " / " + (response.result.disease.suggestions.size).toString()

                identificationResults.text = formatTextWithBoldLabels(
                    "DISEASE NAME: ${suggestion.name.capitalizeEachWord()}\n\n" +
                            "SUGESSTION: ${currentSuggestion.capitalizeEachWord()}\n\n" +
                            "PROBABILITY: ${"%.1f".format(suggestion.probability * 100)}%\n\n" +
                            "DESCRIPTION: ${suggestion.details.description}\n\n" +
                            "TREATMENT:\n$treatmentText"
                )

                initialiseHorizontalScrollView(this@DiseaseAssessmentActivity, suggestion.similar_images.map { it.url })

            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    private fun setupActionButtons(response: DiseaseResponse, imageUrl: String?) {
        findViewById<TextView>(R.id.noButton).setOnClickListener {
            currentSuggestionIndex = (currentSuggestionIndex + 1) % response.result.disease.suggestions.size
            lifecycleScope.launch {
                displayDiseaseResults(response, currentSuggestionIndex)
            }
        }

        findViewById<TextView>(R.id.yesButton).setOnClickListener {
            lifecycleScope.launch {
                try {
                    showLoading("Saving diagnosis")

                    response.result.disease.suggestions.getOrNull(currentSuggestionIndex)?.let { suggestion ->
                        saveDiagnosisToFirebase(suggestion, imageUrl)
                        navigateToHome()
                    } ?: showError("Invalid suggestion index")

                } catch (e: Exception) {
                    handleError(e)
                } finally {
                    hideLoading()
                }
            }
        }
    }
    private fun saveDiagnosisToFirebase(suggestion: DiseaseSuggestion, imageUrl: String?) {
        val database = FirebaseDatabase.getInstance().reference
        val plantRef = database.child("users").child(userId).child("plants").child(nickname)

        val diagnosisData = mapOf(
            "diagnosis" to mapOf(
                "name" to suggestion.name,
                "probability" to suggestion.probability,
                "image" to imageUrl,
                "local_name" to suggestion.details.local_name,
                "description" to suggestion.details.description,
                "url" to suggestion.details.url,
                "treatment" to mapOf(
                    "chemical" to suggestion.details.treatment.chemical,
                    "biological" to suggestion.details.treatment.biological,
                    "prevention" to suggestion.details.treatment.prevention
                ),
                "similar_images" to suggestion.similar_images.map { similarImage ->
                    mapOf(
                        "url" to similarImage.url,
                        "url_small" to similarImage.url_small,
                        "similarity" to similarImage.similarity
                    )
                },
                "timestamp" to System.currentTimeMillis()
            )
        )

        plantRef.updateChildren(diagnosisData).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                showToast(this, "Diagnosis saved")
            } else {
                Log.e("Firebase", "Save failed", task.exception)
                showError("Save failed: ${task.exception?.message}")
            }
        }
    }

    private fun navigateToHome() {
        startActivity(
            Intent(this, HomePageActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        )
        finish()
    }

    private fun showLoading(message: String) {
        runOnUiThread {
            loadingScreen.visibility = View.VISIBLE
            loadingText.text = message
        }
    }

    private fun hideLoading() {
        runOnUiThread {
            loadingScreen.visibility = View.GONE
        }
    }

    private fun handleError(e: Exception) {
        Log.e("DiseaseAssessment", "Error: ${e.message}", e)
        showError(e.message ?: "An unexpected error occurred")
    }

    private fun showError(message: String) {
        runOnUiThread {
            showToast(this, message)
            hideLoading()
        }
    }
}