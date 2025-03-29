package com.dama.plantpal

import LoadingHelper
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.bumptech.glide.Glide
import com.dama.plantpal.PlantApiService.callPlantBookAPI
import com.dama.plantpal.PlantApiService.callPlantIdentificationAPI
import com.dama.plantpal.PlantApiService.uploadImageToS3
import com.google.gson.Gson
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AssessPlantActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var identificationResults: TextView
//    private lateinit var loadingScreen: View
//    private lateinit var loadingSpinner: ImageView
//    private lateinit var loadingText: TextView
    private lateinit var plantNames: TextView
    private lateinit var nickname: String
    private lateinit var userId: String
    private lateinit var IotId: String
    private lateinit var type: String
    private lateinit var database: DatabaseReference
    private var currentSuggestionIndex = 0
    private lateinit var loadingHelper: LoadingHelper


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plant_or_disease_identification)

        nickname = intent.getStringExtra("nickname") ?: ""
        userId = intent.getStringExtra("userId") ?: ""
        IotId = intent.getStringExtra("IotId")?: ""
        type = intent.getStringExtra("type")?: ""
        val imageUriString = intent.getStringExtra("IMAGE_URI")
        val imageUri = Uri.parse(imageUriString)

//        loadingScreen = findViewById(R.id.loadingScreen)
//        loadingSpinner = findViewById(R.id.loadingSpinner)
//        Glide.with(this)
//            .asGif()
//            .load(R.drawable.loading_spinner)
//            .into(loadingSpinner)
//        loadingText = findViewById(R.id.loadingScreenPlaceHolder)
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
                    callPlantIdentificationAPI(imageBase64)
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
                            callPlantBookAPI(plantResponse.result.classification.suggestions[currentSuggestionIndex % plantResponse.result.classification.suggestions.size].name)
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
                            uploadImageToS3(contentResolver, imageUri, userId, nickname)
                        }
                        if (imageUrl == null) {
                            loadingHelper.cleanup()

                            Log.e("AnalyzeImage", "Image upload failed; aborting analysis.")
                            return@launch
                        }

                        registerPlantInFirebase(
                            userId, nickname, IotId, type, imageUrl, vari,
                            plantIdResponse = plantResponse,
                            suggestionIndex = currentSuggestionIndex,
                            plantBookData = plantSensorDetails,
                        )

                        val intent = Intent(this@AssessPlantActivity, HomePageActivity::class.java)
                        startActivity(intent)
                        loadingHelper.cleanup()
                        finish()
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
            "healthIndex" to vari
        ))

        plantIdResponse.let { response ->
            response.result.classification.suggestions.getOrNull(suggestionIndex)?.let { suggestion ->
                updates.putAll(suggestion.toMap())
            }
        }

        updates.putAll(plantBookData.toMap())

        plantRef.updateChildren(updates).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val timestamp = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault()).format(
                    Date()
                )
                val galleryUpdate = hashMapOf<String, Any>(
                    "imageGallery/$timestamp" to mapOf(
                        "url" to imageUrl,
                        "timestamp" to timestamp
                    )
                )

                plantRef.updateChildren(galleryUpdate).addOnCompleteListener { galleryTask ->
                    if (galleryTask.isSuccessful) {
                        handleSuccess()
                    } else {
                        Log.e("Registration", "Gallery update failed", galleryTask.exception)
                        handleSuccess()
                    }
                }
            } else {
                handleFailure(task.exception)
            }
        }
    }

//    private suspend fun handleReassessment(imageUri: Uri) {
//        val userId = intent.getStringExtra("userId") ?: run {
////            loadingHelper.cleanup()
//            showToast(this, "User ID missing")
//            finish()
//            return
//        }
//
//        val nickname = intent.getStringExtra("nickname") ?: run {
////            loadingHelper.cleanup()
//            showToast(this, "Plant nickname missing")
//            finish()
//            return
//        }
//
//        withContext(Dispatchers.Main) {
//            if (!isDestroyed) loadingHelper.showLoading("Calculating Health Index")
//        }
//
//        val currentDate = SimpleDateFormat("dd-MM-yyyy-HH:mm", Locale.ROOT).format(Date())
//        val vari = withContext(Dispatchers.IO) {
//            calculateHealthIndex(contentResolver, imageUri)
//        }
//        val updates = hashMapOf<String, Any>(
//            "healthIndexesWithTimestamp/$currentDate" to vari,
//            "latestHealthIndex" to mapOf(
//                "value" to vari,
//                "timestamp" to currentDate,
//                "image" to imageUri
//            )
//        )
//
////        loadingHelper.showLoading("Updating health data...")
//
//        FirebaseDatabase.getInstance().reference
//            .child("users")
//            .child(userId)
//            .child("plants")
//            .child(nickname)
//            .updateChildren(updates)
//            .addOnCompleteListener { task ->
////                loadingHelper.cleanup()
//                if (task.isSuccessful) {
//                    showToast(this, "Health data updated!")
//                    setResult(RESULT_OK)
//                } else {
//                    showToast(
//                        this,
//                        "Update failed: ${task.exception?.message}")
//                    setResult(RESULT_CANCELED)
//                }
////                loadingHelper.cleanup()
//                finish()
//            }
//    }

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

            val currentDate = SimpleDateFormat("dd-MM-yyyy-HH:mm", Locale.ROOT).format(Date())

            // Ensure heavy computation runs on IO thread
            val vari = withContext(Dispatchers.IO) {
                calculateHealthIndex(contentResolver, imageUri)
            }

            val imageUrl = withContext(Dispatchers.IO) {
                uploadImageToS3(contentResolver, imageUri, userId, nickname)
            }

            val updates = hashMapOf<String, Any>(
                "healthIndexesWithTimestamp/$currentDate" to vari,
                "latestHealthIndex" to mapOf(
                    "value" to vari,
                    "timestamp" to currentDate,
                    "image" to imageUri.toString() // Convert URI to string
                )
            )

            // Firebase operations should also be off the main thread
            withContext(Dispatchers.IO) {
                FirebaseDatabase.getInstance().reference
                    .child("users")
                    .child(userId)
                    .child("plants")
                    .child(nickname)
                    .updateChildren(updates)
                    .await() // Use await() instead of callback for coroutines
            }

            withContext(Dispatchers.Main) {
                showToast(this@AssessPlantActivity, "Health data updated!")
                setResult(RESULT_OK)
                finish()
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                loadingHelper.hideLoading()
                showToast(this@AssessPlantActivity, "Update failed: ${e.message}")
                setResult(RESULT_CANCELED)
                finish()
            }
        }
    }

    private fun handleSuccess() {
        clearPendingIotUpdates()
        val intent = Intent(this, HomePageActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun handleFailure(exception: Exception?) {
        Log.e("Registration", "Save failed", exception)
        showToast(this, "Failed to save plant: ${exception?.message}")
        finish()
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
        val probability = suggestion.probability?.times(100)?.let {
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
