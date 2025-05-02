package com.dama.plantpal.activity

import DiseaseResponse
import DiseaseSuggestion
import com.dama.plantpal.utils.LoadingHelper
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.dama.plantpal.utils.NavigationHelper
import com.dama.plantpal.api.PlantApiServicesInterface
import com.dama.plantpal.R
import com.dama.plantpal.utils.imageUriToBase64
import com.dama.plantpal.utils.Config
import com.dama.plantpal.utils.capitalizeEachWord
import com.dama.plantpal.utils.formatTextWithBoldLabels
import com.dama.plantpal.utils.initialiseHorizontalScrollView
import com.dama.plantpal.utils.sanitizePlantName
import com.dama.plantpal.utils.showToast
import com.google.firebase.database.FirebaseDatabase
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DiseaseAssessmentActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var identificationResults: TextView
    private lateinit var loadingScreen: View
    private lateinit var loadingSpinner: ImageView
    private lateinit var loadingText: TextView
    private lateinit var diseaseNames: TextView
    private var currentSuggestionIndex = Config.CURRENT_SUGEGSTION_INDEX
    private lateinit var nickname: String
    private lateinit var userId: String
    private lateinit var loadingHelper: LoadingHelper
    private val plantApiService: PlantApiServicesInterface by inject()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plant_or_disease_identification)

        nickname = sanitizePlantName(intent.getStringExtra("nickname") ?: "")
        userId = intent.getStringExtra("userId") ?: ""
        val imageUriString = intent.getStringExtra("IMAGE_URI")
        val imageUri = Uri.parse(imageUriString)

        loadingHelper = LoadingHelper(this).apply {
            init(R.id.loadingScreen, R.id.loadingSpinner, R.id.loadingScreenPlaceHolder)
        }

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
                loadingHelper.showLoading("Analyzing plant health")
                val imageBase64 = withContext(Dispatchers.IO) {
                    imageUriToBase64(contentResolver, imageUri)
                        ?: throw IOException("Failed to convert image to base64")
                }

                val imageUrl = withContext(Dispatchers.IO) {
                    plantApiService.uploadImageToS3(
                        contentResolver = contentResolver,
                        uri = imageUri,
                        userId = userId,
                        nickname = nickname
                    )
                }
                val apiResponse = withContext(Dispatchers.IO) {
                    plantApiService.callPlantHealthAPI(imageBase64)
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
                loadingHelper.hideLoading()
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
                            "SUGGESTION: ${currentSuggestion.capitalizeEachWord()}\n\n" +
                            "PROBABILITY: ${"%.1f".format(suggestion.probability * Config.PROBABILITY_NORMALISATION_VALUE)}%\n\n" +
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
                    loadingHelper.showLoading("Saving diagnosis")

                    response.result.disease.suggestions.getOrNull(currentSuggestionIndex)?.let { suggestion ->
                        saveDiagnosisToFirebase(suggestion, imageUrl)
                        NavigationHelper.navigateToPlantProfile(
                            this@DiseaseAssessmentActivity,
                            nickname
                        )
                    }

                } catch (e: Exception) {
                    handleError(e)
                } finally {
                    loadingHelper.hideLoading()
                }
            }
        }
    }

    private fun saveDiagnosisToFirebase(suggestion: DiseaseSuggestion, imageUrl: String?) {
        val database = FirebaseDatabase.getInstance().reference
        val plantRef = database.child("users").child(userId).child("plants").child(nickname)

        val timestamp = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(Date())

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
                "timestamp" to timestamp
            )
        )

        val galleryUpdate = hashMapOf<String, Any>(
            "imageGallery/$timestamp" to mapOf(
                "url" to imageUrl,
                "timestamp" to timestamp,
                "type" to "disease"
            )
        )

        val updates = hashMapOf<String, Any>().apply {
            putAll(diagnosisData)
            putAll(galleryUpdate)
        }

        plantRef.updateChildren(updates).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                showToast(this, "Diagnosis saved successfully")
                NavigationHelper.navigateToPlantProfile(this, nickname)
            } else {
                Log.e("Firebase", "Save failed", task.exception)
                showError("Save failed: ${task.exception?.message}")
            }
        }
    }

    private fun handleError(e: Exception) {
        Log.e("DiseaseAssessment", "Error: ${e.message}", e)
        showError(e.message ?: "An unexpected error occurred")
    }

    private fun showError(message: String) {
        runOnUiThread {
            showToast(this, message)
            loadingHelper.hideLoading()
        }
    }
}