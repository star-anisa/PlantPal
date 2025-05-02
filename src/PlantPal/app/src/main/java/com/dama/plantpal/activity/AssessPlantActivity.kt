package com.dama.plantpal.activity

import com.dama.plantpal.utils.Config
import com.dama.plantpal.utils.LoadingHelper
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.dama.plantpal.utils.NavigationHelper
import com.dama.plantpal.api.PlantResponse
import com.dama.plantpal.api.PlantSensorDetails
import com.dama.plantpal.R
import com.dama.plantpal.api.PlantApiServicesInterface
import com.dama.plantpal.api.toMap
import com.dama.plantpal.utils.calculateHealthIndex
import com.dama.plantpal.utils.capitalizeEachWord
import com.dama.plantpal.utils.formatTextWithBoldLabels
import com.dama.plantpal.utils.imageUriToBase64
import com.dama.plantpal.utils.initialiseHorizontalScrollView
import com.dama.plantpal.utils.showToast
import com.google.firebase.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.google.gson.Gson
import kotlinx.coroutines.tasks.await
import org.koin.android.ext.android.inject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AssessPlantActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var identificationResults: TextView
    private lateinit var plantNames: TextView
    private lateinit var nickname: String
    private lateinit var userId: String
    private lateinit var IotId: String
    private lateinit var type: String
    private lateinit var database: DatabaseReference
    private var currentSuggestionIndex = Config.CURRENT_SUGEGSTION_INDEX
    private lateinit var loadingHelper: LoadingHelper
    private val plantApiService: PlantApiServicesInterface by inject()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plant_or_disease_identification)

        nickname = intent.getStringExtra("nickname") ?: ""
        userId = intent.getStringExtra("userId") ?: ""
        IotId = intent.getStringExtra("IotId")?: ""
        type = intent.getStringExtra("type")?: ""
        val imageUriString = intent.getStringExtra("IMAGE_URI")
        val imageUri = Uri.parse(imageUriString)
        loadingHelper = LoadingHelper(this).apply {
            init(R.id.loadingScreen, R.id.loadingSpinner, R.id.loadingScreenPlaceHolder)
        }

        captureImage = findViewById(R.id.userPlantImage)
        identificationResults = findViewById(R.id.results)
        plantNames = findViewById(R.id.suggestedNames)
        captureImage.setImageURI(imageUri)
        database = FirebaseDatabase.getInstance().reference
        if (intent.getStringExtra("assessmentType") == "reassess"){
            lifecycleScope.launch { handleReassessment(imageUri)}
        }
        else{
            analyzeImage(imageUri)
        }

    }

    private fun analyzeImage(imageUri: Uri) {
        lifecycleScope.launch {
            try {
                loadingHelper.showLoading("Retrieving Plant Identification Results")
                lateinit var vari: String
                var plantBookResponse: String?
                val imageBase64 = imageUriToBase64(contentResolver, imageUri)
                val apiResponse = withContext(Dispatchers.IO) {
                    plantApiService.callPlantIdentificationAPI(imageBase64)
                }

                val plantResponse = apiResponse?.let { parsePlantResponse(it) }!!
                displayPlantResponse(plantResponse, currentSuggestionIndex)

                findViewById<TextView>(R.id.noButton).setOnClickListener {
                    currentSuggestionIndex++

                    lifecycleScope.launch {
                        displayPlantResponse(plantResponse, currentSuggestionIndex)
                    }
                }

                findViewById<TextView>(R.id.yesButton).setOnClickListener {
                    lifecycleScope.launch {
                        loadingHelper.showLoading("Calculating Plant Health Index\n\nRetrieving Ideal Sensor Values")

                        plantBookResponse = withContext(Dispatchers.IO) {
                            plantApiService.callPlantBookAPI(plantResponse.result.classification.suggestions[currentSuggestionIndex % plantResponse.result.classification.suggestions.size].name)
                        }
                        val gson = Gson()
                        val plantSensorDetails = plantBookResponse?.let {
                            gson.fromJson(it, PlantSensorDetails::class.java)
                        } ?: PlantSensorDetails()

                        Log.d("plantbookrepsonse", plantBookResponse.toString())

                        vari = withContext(Dispatchers.IO) {
                            calculateHealthIndex(contentResolver, imageUri)
                        }

                        val imageUrl = withContext(Dispatchers.IO) {
                            plantApiService.uploadImageToS3(contentResolver, imageUri, userId, nickname)
                        }
                        if (imageUrl == null) {
                            loadingHelper.cleanup()

                            Log.e("AnalyzeImage", "Image upload failed; aborting analysis.")
                            return@launch
                        }

                        registerPlantInFirebase(
                            userId, nickname, IotId, type, imageUrl, vari,
                            plantIdResponse = plantResponse,
                            suggestionIndex = currentSuggestionIndex % plantResponse.result.classification.suggestions.size,
                            plantBookData = plantSensorDetails,
                        )

                    }
                }
            } catch (e: Exception) {
                Log.e("AnalyzeImage", "Error analyzing image: ${e.message}", e)
                showToast(
                    this@AssessPlantActivity,
                    "Failed to analyze image: ${e.message}")
                loadingHelper.cleanup()
            }
        }
    }

    private fun registerPlantInFirebase(
        userId: String,
        nickname: String,
        IotId: String,
        type: String,
        imageUrl: String,
        vari: String,
        plantIdResponse: PlantResponse,
        suggestionIndex: Int,
        plantBookData: PlantSensorDetails,
    ) {
        val updates = hashMapOf<String, Any>()
        val plantRef = database.child("users").child(userId).child("plants").child(nickname)

        intent.getStringExtra("pendingIotUserId")?.let { existingUserId ->
            intent.getStringExtra("pendingIotPlant")?.let { existingPlantName ->
                val pendingPlantRef = database.child("users").child(existingUserId)
                    .child("plants").child(existingPlantName)
                pendingPlantRef.child("IotId").setValue("None")
            }
        }

        if (IotId != "None") {
            updates["IotId"] = IotId
        }

        updates.putAll(hashMapOf(
            "favorite" to "no",
            "type" to type,
            "image" to imageUrl,
        ))

        plantIdResponse.let { response ->
            response.result.classification.suggestions.getOrNull(suggestionIndex)?.let { suggestion ->
                updates.putAll(suggestion.toMap())
            }
        }

        updates.putAll(plantBookData.toMap())

        val timestamp = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(
            Date()
        )
        val healthUpdates = hashMapOf<String, Any>(
            "healthIndexesWithTimestamp/$timestamp" to vari,
            "latestHealthIndex" to mapOf(
                "value" to vari,
                "timestamp" to timestamp,
                "image" to imageUrl
            )
        )

        updates.putAll(healthUpdates)

        val galleryUpdate = hashMapOf<String, Any>(
            "imageGallery/$timestamp" to mapOf(
                "url" to imageUrl,
                "timestamp" to timestamp
            )
        )

        updates.putAll(galleryUpdate)

        plantRef.updateChildren(updates).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                NavigationHelper.navigateToPlantProfile(this, nickname)
            } else {
                NavigationHelper.handleFailure(this, task.exception)
            }
        }
    }

    private suspend fun handleReassessment(imageUri: Uri) {
        val userId = intent.getStringExtra("userId") ?: run {
            withContext(Dispatchers.Main) {
                showToast(this@AssessPlantActivity, "User ID missing")
            }
            return
        }

        val nickname = intent.getStringExtra("nickname") ?: run {
            withContext(Dispatchers.Main) {
                showToast(this@AssessPlantActivity, "Plant nickname missing")
            }
            return
        }

        try {
            withContext(Dispatchers.Main) {
                loadingHelper.showLoading("Calculating Health Index")
            }

            val timestamp = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.ROOT).format(Date())

            val vari = withContext(Dispatchers.IO) {
                calculateHealthIndex(contentResolver, imageUri)
            }

            val imageUrl = withContext(Dispatchers.IO) {
                plantApiService.uploadImageToS3(contentResolver, imageUri, userId, nickname)
            }

            val updates = hashMapOf<String, Any>(
                "healthIndexesWithTimestamp/$timestamp" to vari,
                "latestHealthIndex" to mapOf(
                    "value" to vari,
                    "timestamp" to timestamp,
                    "image" to imageUrl
                )
            )

            val galleryUpdate = hashMapOf<String, Any>(
                "imageGallery/$timestamp" to mapOf(
                    "url" to imageUrl,
                    "timestamp" to timestamp
                )
            )

            updates.putAll(galleryUpdate)

            withContext(Dispatchers.IO) {
                FirebaseDatabase.getInstance().reference
                    .child("users")
                    .child(userId)
                    .child("plants")
                    .child(nickname)
                    .updateChildren(updates)
                    .await()
            }

            withContext(Dispatchers.Main) {
                showToast(this@AssessPlantActivity, "Health data updated!")
                setResult(RESULT_OK)
                clearPendingIotUpdates()
                NavigationHelper.navigateToPlantProfile(this@AssessPlantActivity, nickname)
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                loadingHelper.hideLoading()
                setResult(RESULT_CANCELED)
                NavigationHelper.handleFailure(this@AssessPlantActivity, e)
            }
        }
    }


    private fun clearPendingIotUpdates() {
        intent.removeExtra("pendingIotUserId")
        intent.removeExtra("pendingIotPlant")
    }
    private fun parsePlantResponse(jsonString: String): PlantResponse {
        val gson = Gson()
        return gson.fromJson(jsonString, PlantResponse::class.java)
    }

    private suspend fun displayPlantResponse(plantResponse: PlantResponse, i: Int) {
        val suggestion = plantResponse.result.classification.suggestions.getOrNull(i % plantResponse.result.classification.suggestions.size)

        if (suggestion == null) {
            withContext(Dispatchers.Main) {
                plantNames.text = "Plant identification not available"
                identificationResults.text = "Could not retrieve plant details"
                loadingHelper.hideLoading()
            }
            return
        }

        val plantName = suggestion.name ?: "Unknown plant"
        val probability = suggestion.probability?.times(Config.PROBABILITY_NORMALISATION_VALUE)?.let {
        "%.1f%%".format(it)
        }
        val similarImages = suggestion.similar_images?.mapNotNull { it.url } ?: emptyList()
        val description = suggestion.details?.description?.value ?: "Description not available"
        val common_names = suggestion.details?.common_names?.joinToString(", ") ?: "No common names available"
        val currentSuggestion = ((i % plantResponse.result.classification.suggestions.size) + 1).toString() + " / " + (plantResponse.result.classification.suggestions.size).toString()

        withContext(Dispatchers.Main) {
            plantNames.text = formatTextWithBoldLabels(
                "PLANT NAME: ${plantName.capitalizeEachWord()}\n\n" +
                        "COMMON NAMES: ${common_names.capitalizeEachWord()}\n\n" +
                        "SUGGESTION: ${currentSuggestion.capitalizeEachWord()}"
            )

            identificationResults.text = formatTextWithBoldLabels(
                "PROBABILITY: $probability\n\n" +
                        "DESCRIPTION: $description"
            )

            initialiseHorizontalScrollView(this@AssessPlantActivity, similarImages)
            loadingHelper.hideLoading()
        }
    }
}
