package com.dama.plantpal

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.StyleSpan
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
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
import kotlin.math.roundToInt

class AssessPlantActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var captureImageURL: Uri
    private lateinit var identificationResults: TextView
    private lateinit var loadingScreen: View
    private lateinit var loadingSpinner: ImageView
    private lateinit var loadingText: TextView
    private lateinit var plantNames: TextView
    private lateinit var currentSuggestionDisplay: TextView
    private lateinit var nickname: String
    private lateinit var userId: String
    private lateinit var IotId: String
    private lateinit var type: String
    private lateinit var database: DatabaseReference
    private var currentSuggestionIndex = 0

//    private val cameraContract = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
//        if (success) {
//            loadingScreen.visibility = View.VISIBLE
//            loadingText.text = "Retrieving Plant Identification Results"
//
//            captureImage.setImageURI(captureImageURL)
//            CoroutineScope(Dispatchers.IO).launch {
//                analyzeImage(captureImageURL)
//            }
//        }
//    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_check_identification)

        nickname = intent.getStringExtra("nickname") ?: ""
        userId = intent.getStringExtra("userId") ?: ""
        IotId = intent.getStringExtra("IotId")?: ""
        type = intent.getStringExtra("type")?: ""
        val imageUriString = intent.getStringExtra("IMAGE_URI")
        val imageUri = Uri.parse(imageUriString)

        loadingScreen = findViewById(R.id.loadingScreen)
        loadingSpinner = findViewById(R.id.loadingSpinner)
        Glide.with(this)
            .asGif()
            .load(R.drawable.loading_spinner)
            .into(loadingSpinner)
        loadingText = findViewById(R.id.loadingScreenPlaceHolder)

        captureImage = findViewById(R.id.checkIdentificationImage)
        identificationResults = findViewById(R.id.IdentificationResults)
        plantNames = findViewById(R.id.plantNames)
        currentSuggestionDisplay = findViewById(R.id.textView5)
        captureImage.setImageURI(imageUri)
        analyzeImage(imageUri)
        database = FirebaseDatabase.getInstance().reference
    }

    private fun initialiseHorizontalScrollView(imageUrls: List<String>) {
        val root: LinearLayout = findViewById(R.id.horizontal_gallery)
        root.removeAllViews()

        val horizontalScrollView = HorizontalScrollView(this)
        val layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        horizontalScrollView.layoutParams = layoutParams

        val linearLayout = LinearLayout(this)
        val linearParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        linearLayout.orientation = LinearLayout.HORIZONTAL
        linearLayout.layoutParams = linearParams
        linearLayout.setPadding(0, 0, 0, 0)

        horizontalScrollView.addView(linearLayout)

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 0)

        for (imageUrl in imageUrls) {
            Log.d("ScrollViewDebug", "Loading image: $imageUrl")
            val imageView = ImageView(this)
            imageView.layoutParams = params
            imageView.scaleType = ImageView.ScaleType.FIT_CENTER
            imageView.setPadding(0, 0, 0, 0)

            Glide.with(this)
                .load(imageUrl)
                .override(500, 500)
                .into(imageView)

            linearLayout.addView(imageView)
        }
        root.addView(horizontalScrollView)
    }

    private fun analyzeImage(imageUri: Uri) {
        lifecycleScope.launch {
            try {
                loadingScreen.visibility = View.VISIBLE
                loadingText.text = "Retrieving Plant Identification Results"
                lateinit var vari: String
                var plantBookResponse: String?
                val imageBase64 = imageUriToBase64(contentResolver, imageUri)
                val imageUrl = withContext(Dispatchers.IO) {
                    uploadImageToS3(contentResolver, imageUri, userId, nickname)
                }
                if (imageUrl == null) {
                    loadingScreen.visibility = View.GONE

                    Log.e("AnalyzeImage", "Image upload failed; aborting analysis.")
                    return@launch
                }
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
                        loadingScreen.visibility = View.VISIBLE
                        loadingText.text = "Calculating Plant Health Index\n\nRetrieving Ideal Sensor Values"

                        plantBookResponse = withContext(Dispatchers.IO) {
                            callPlantBookAPI(plantResponse.result.classification.suggestions[currentSuggestionIndex % plantResponse.result.classification.suggestions.size].name)
                        }
                        val gson = Gson()
                        val plantSensorDetails = plantBookResponse?.let {
                            gson.fromJson(it, PlantSensorDetails::class.java)
                        } ?: PlantSensorDetails()

                        Log.d("plantbookrepsonse", plantBookResponse.toString())

                        vari = withContext(Dispatchers.Default) {// TODO this is taking a loooong time, find a fix
                            processImage(imageUri)
                        }
                        Log.d("vari", vari)

                        registerPlantInFirebase(
                            userId, nickname, IotId, type, imageUrl, vari,
                            imageHistory = "",
                            healthHistory = "",
                            plantIdResponse = plantResponse,
                            suggestionIndex = currentSuggestionIndex,
                            plantBookData = plantSensorDetails,
                            context = this@AssessPlantActivity
                        )

                        val intent = Intent(this@AssessPlantActivity, HomePageActivity::class.java)
                        startActivity(intent)
                        loadingScreen.visibility = View.GONE
                        finish()
                    }
                }
            } catch (e: Exception) {
                Log.e("AnalyzeImage", "Error analyzing image: ${e.message}", e)
                Toast.makeText(
                    this@AssessPlantActivity,
                    "Failed to analyze image: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
                loadingScreen.visibility = View.GONE
            }
        }
    }

    private fun processImage(uri: Uri): String {
        lateinit var averageVARI: String
        val bitmap = loadBitmapFromUri(contentResolver, uri)
        bitmap?.let {
            val contrastedBitmap = applyContrastStretch(it)
            val finalPixelData = extractPixelData(contrastedBitmap)
            averageVARI = calculateVARI(finalPixelData).toString()
        }
        return averageVARI
    }

    private fun registerPlantInFirebase(
        userId: String,
        nickname: String,
        IotId: String,
        type: String,
        imageUrl: String,
        vari: String?,
        imageHistory: String?,
        healthHistory: String?,
        plantIdResponse: PlantResponse,
        suggestionIndex: Int,
        plantBookData: PlantSensorDetails,
        context: Context
    ) {
        val updates = hashMapOf<String, Any>()

        Log.d("hbyjj",  intent.getStringExtra("pendingIotUserId")
        + intent.getStringExtra("pendingIotPlant"))
        intent.getStringExtra("pendingIotUserId")?.let { existingUserId ->
            intent.getStringExtra("pendingIotPlant")?.let { existingPlantName ->
                updates["users/$existingUserId/plants/$existingPlantName/IotId"] = "None"
            }
        }

        if (IotId != "None") {
            updates["users/$userId/plants/$nickname/IotId"] = IotId
        }

        updates.putAll(hashMapOf(
            "users/$userId/plants/$nickname/favorite" to "no",
            "users/$userId/plants/$nickname/type" to type,
            "users/$userId/plants/$nickname/image" to imageUrl,
            "users/$userId/plants/$nickname/healthIndex" to (vari ?: "")
        ))

        plantIdResponse.result.classification.suggestions
            .getOrNull(suggestionIndex)
            ?.let { suggestion ->
                updates.apply {
                    put("users/$userId/plants/$nickname/plantName", suggestion.name ?: "Unknown Plant")
                    put("users/$userId/plants/$nickname/probability", suggestion.probability ?: 0.0)
                }
            }

        updates.apply {
            plantBookData?.let {
                put("users/$userId/plants/$nickname/max_env_humid", it.max_env_humid ?: 0)
                put("users/$userId/plants/$nickname/min_env_humid", it.min_env_humid ?: 0)
            }
        }

        database.updateChildren(updates).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                handleSuccess()
            } else {
                handleFailure(task.exception)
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
        Toast.makeText(this, "Failed to save plant: ${exception?.message}", Toast.LENGTH_LONG).show()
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
    private fun String.capitalizeEachWord(): String {
        return this.split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }
    private suspend fun displayPlantResponse(plantResponse: PlantResponse, i: Int) {
        val Suggestion = plantResponse.result.classification.suggestions.getOrNull(i % plantResponse.result.classification.suggestions.size)

        if (Suggestion == null) {
            withContext(Dispatchers.Main) {
                plantNames.text = "Plant identification not available"
                identificationResults.text = "Could not retrieve plant details"
                loadingScreen.visibility = View.GONE
            }
            return
        }

        val plantName = Suggestion.name ?: "Unknown plant"
        val probability = Suggestion.probability?.toString() ?: "N/A"
        val similarImages = Suggestion.similar_images?.mapNotNull { it.url } ?: emptyList()
        val description = Suggestion.details?.description?.value ?: "Description not available"
        val common_names = Suggestion.details?.common_names?.joinToString(", ") ?: "No common names available"

        withContext(Dispatchers.Main) {
            plantNames.text = formatTextWithBoldLabels(
                "PLANT NAME: ${plantName.capitalizeEachWord()}\n\n" +
                        "COMMON NAMES: ${common_names.capitalizeEachWord()}"
            )

            identificationResults.text = formatTextWithBoldLabels(
                "PROBABILITY: $probability\n\n" +
                        "DESCRIPTION: $description"
            )

            if (similarImages.isNotEmpty()) {
                initialiseHorizontalScrollView(similarImages)
            } else {
                findViewById<LinearLayout>(R.id.horizontal_gallery).visibility = View.GONE
            }

            loadingScreen.visibility = View.GONE
        }
    }
    fun formatTextWithBoldLabels(text: String): SpannableString {
        val spannable = SpannableString(text)
        val labels = listOf("PLANT NAME:", "COMMON NAMES:", "PROBABILITY:", "DESCRIPTION:")

        labels.forEach { label ->
            val startIndex = text.indexOf(label)
            if (startIndex != -1) {
                spannable.setSpan(
                    StyleSpan(Typeface.BOLD),
                    startIndex,
                    startIndex + label.length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        return spannable
    }
}

//TODO allow for image selection from gallery
