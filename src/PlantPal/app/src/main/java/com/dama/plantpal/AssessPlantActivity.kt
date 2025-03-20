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
        val database = FirebaseDatabase.getInstance().reference
        val plantRef = database.child("users").child(userId).child("plants")

        val updates = mutableMapOf<String, Any>(
            "favorite" to "no",
            "IotId" to IotId,
            "type" to type,
            "image" to imageUrl,
            "healthIndex" to (vari ?: "Unable to calculate VARI"),
        )

        plantIdResponse.let { response ->
            val classification = response.result.classification
            val suggestions = classification.suggestions

            if (suggestions.isNotEmpty()) {
                val suggestion = suggestions[suggestionIndex % suggestions.size]

                updates.putAll(suggestion.toMap())
            }
        }

        updates.putAll(plantBookData.toMap())
        Log.d("about to upload to firebase", updates.toString())

        val timestamp = System.currentTimeMillis()
        imageHistory?.let { history ->
            updates["imageHistory_$timestamp"] = history
        }
        healthHistory?.let { history ->
            updates["healthIndexHistory_$timestamp"] = history
        }
        plantRef.child(nickname).setValue(updates)
            .addOnSuccessListener {
                Toast.makeText(
                    context,
                    "Plant image and history updated successfully!",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    context,
                    "Failed to update plant data: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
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
        val suggestion = plantResponse.result.classification.suggestions[i % plantResponse.result.classification.suggestions.size]

        val plantName = suggestion.name
        val probability = (suggestion.probability * 100).roundToInt().toString() + "%"
        val similarImages = suggestion.similar_images?.map { it.url } ?: emptyList() // don't remove these safe calls! android studio says they are unnecessary but they are very necessary!!
        Log.d("Similar images", similarImages.toString())
        val description = suggestion.details.description?.value ?: "No description available"
        val commonNames = suggestion.details.common_names.orEmpty().joinToString(", ")

        withContext(Dispatchers.Main) {
            currentSuggestionDisplay.text = ((i % plantResponse.result.classification.suggestions.size) + 1).toString() + " / " + (plantResponse.result.classification.suggestions.size).toString()
            plantNames.text = formatTextWithBoldLabels("PLANT NAME: ${plantName.capitalizeEachWord()}\n\nCOMMON NAMES: ${common_names.capitalizeEachWord()}")
            identificationResults.text = formatTextWithBoldLabels("PROBABILITY: $probability\n\nDESCRIPTION: $description")
            initialiseHorizontalScrollView(similarImages)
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
