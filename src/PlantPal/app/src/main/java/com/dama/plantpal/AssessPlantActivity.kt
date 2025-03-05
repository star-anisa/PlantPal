package com.dama.plantpal

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.util.Base64
import android.util.Log
import android.view.ViewGroup
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.amazonaws.auth.BasicAWSCredentials
import com.amazonaws.regions.Regions
import com.amazonaws.services.s3.AmazonS3Client
import com.amazonaws.services.s3.model.PutObjectRequest
import com.google.firebase.database.FirebaseDatabase
import com.dama.plantpal.PlantApiService.callPlantIdentificationAPI
import com.dama.plantpal.PlantApiService.callPlantBookAPI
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
import java.net.URLEncoder
import com.bumptech.glide.Glide
import com.google.gson.Gson

class AssessPlantActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var captureImageURL: Uri
    private lateinit var identificationResults: TextView
    private lateinit var plantNames: TextView
    private lateinit var nickname: String
    private lateinit var userId: String
    private lateinit var plantName: String

    private val cameraContract = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            captureImage.setImageURI(captureImageURL)
            CoroutineScope(Dispatchers.IO).launch {
                analyzeImage(captureImageURL)
            }
        }
    }

    private val galleryContract = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            captureImage.setImageURI(it)
            CoroutineScope(Dispatchers.IO).launch {
                analyzeImage(it)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_check_identification)

        nickname = intent.getStringExtra("nickname") ?: ""
        userId = intent.getStringExtra("userId") ?: ""
        plantName = nickname  // You can adjust this if plantName should be different

        captureImage = findViewById(R.id.checkIdentificationImage)
        identificationResults = findViewById(R.id.IdentificationResults)
        plantNames = findViewById(R.id.plantNames)

        captureImageURL = createImageUri()
        cameraContract.launch(captureImageURL)
    }

    private fun initialiseHorizontalScrollView(imageUrls: List<String>) {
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

        val root: LinearLayout = findViewById(R.id.horizontal_gallery)
        root.addView(horizontalScrollView)
    }

    private fun uploadImageToS3(contentResolver: ContentResolver, uri: Uri): String? {
        val accessKey = BuildConfig.S3_ACCESS_KEY
        val secretKey = BuildConfig.S3_SECRET_KEY
        val credentials = BasicAWSCredentials(accessKey, secretKey)

        val s3Client = AmazonS3Client(credentials).apply {
            setRegion(com.amazonaws.regions.Region.getRegion(Regions.EU_NORTH_1))
        }

        val bucketName = "plantpal-2"
        val key = "DEVELOPMENT/$userId/$nickname/${System.currentTimeMillis()}.jpg"

        try {
            contentResolver.openInputStream(uri)?.let { inputStream ->
                val tempFile = File.createTempFile("temp_image", ".jpg")
                tempFile.outputStream().use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
                Log.d("S3Upload", "Temp file created: ${tempFile.absolutePath}")
                Log.d("S3Upload", "File size: ${tempFile.length()} bytes")

                val request = PutObjectRequest(bucketName, key, tempFile)
                s3Client.putObject(request)
                Log.d("S3Upload", "Image uploaded successfully to S3: $bucketName/$key")

                val imageUrl = s3Client.getUrl(bucketName, key).toString()
                Log.d("S3Upload", "Image URL: $imageUrl")

                tempFile.delete()
                Log.d("S3Upload", "Temp file deleted")
                return imageUrl
            } ?: run {
                Log.e("S3Upload", "Failed to open input stream from URI")
                return null
            }
        } catch (e: Exception) {
            Log.e("S3Upload", "Upload failed: ${e.message}", e)
            return null
        }
    }

    private fun createImageUri(): Uri {
        val image = File(filesDir, "identification_check_photo.png")
        return FileProvider.getUriForFile(this, "com.dama.plantpal.FileProvider", image)
    }

    private fun analyzeImage(imageUri: Uri) {
        val imageBase64 = imageUriToBase64(contentResolver, imageUri)
        val imageUrl = uploadImageToS3(contentResolver, imageUri)
        if (imageUrl == null) {
            Log.e("AnalyzeImage", "Image upload failed; aborting analysis.")
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            val ndviData = processImage(imageUri) // Process the image (e.g., NDVI)
            val apiResponse = callPlantIdentificationAPI(imageBase64) ?: ""
            var plantBookResponse: String? = null

            if (apiResponse.isNotEmpty()) {
                plantBookResponse = callPlantBookAPI(apiResponse)
                Log.d("PlantBookResponse", plantBookResponse ?: "No response")
            } else {
                Log.d("Error", "Couldn't identify plant")
            }

            updatePlantImageInFirebase(
                userId, nickname, imageUrl, ndviData,
                imageHistory = "",
                healthHistory = "",
                plantIdData = apiResponse,
                plantBookData = plantBookResponse,
                context = this@AssessPlantActivity
            )

            withContext(Dispatchers.Main) {
                val intent = Intent(this@AssessPlantActivity, HomePageActivity::class.java)
//                startActivity(intent)
            }
        }
    }

    // Stub: Converts image Uri to a Base64 string.
    private fun imageUriToBase64(contentResolver: ContentResolver, uri: Uri): String {
        return try {
            val inputStream = contentResolver.openInputStream(uri)
            val bytes = inputStream?.readBytes() ?: ByteArray(0)
            Base64.encodeToString(bytes, Base64.DEFAULT)
        } catch (e: Exception) {
            Log.e("ImageBase64", "Failed to convert image to Base64: ${e.message}", e)
            ""
        }
    }

    private fun processImage(uri: Uri): String? {
        var healthIndex: String? = null
        val bitmap = loadBitmapFromUri(contentResolver, uri)
        bitmap?.let {
            val contrastedBitmap = applyContrastStretch(it)
            val finalPixelData = extractPixelData(contrastedBitmap)
            val averageVARI = calculateVARI(finalPixelData)

            healthIndex = JSONObject().apply {
                put("averageVARI", averageVARI)
            }.toString()

            Log.d("VARI_DEBUG", "Calculated VARI: $healthIndex")
        }
        return healthIndex
    }


    private fun updatePlantImageInFirebase(
        userId: String,
        nickname: String,
        imageUrl: String,
        ndviData: String?,
        imageHistory: String?,
        healthHistory: String?,
        plantIdData: String?,
        plantBookData: String?,
        context: Context
    ) {
        val database = FirebaseDatabase.getInstance().reference
        val plantRef = database.child("users").child(userId).child("plants").child(nickname)

        val updates = mutableMapOf<String, Any>(
            "image" to imageUrl,
            "healthIndex" to (ndviData ?: ""),
            "plantId" to (plantIdData ?: ""),
            "plantBook" to (plantBookData ?: "")
        )
        val timestamp = System.currentTimeMillis()
        imageHistory?.let { history ->
            updates["imageHistory/$timestamp"] = history
        }
        healthHistory?.let { history ->
            updates["healthIndexHistory/$timestamp"] = history
        }
        plantRef.updateChildren(updates)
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

    private suspend fun parsePlantResponse(jsonString: String) {
        val gson = Gson()
        val plantResponse = gson.fromJson(jsonString, PlantResponse::class.java)

        val firstSuggestion = plantResponse.result.classification.suggestions.firstOrNull()

        if (firstSuggestion != null) {
            val plantName = firstSuggestion.name
            val probability = firstSuggestion.probability
            val similarImages = firstSuggestion.similar_images.map { it.url }
            val description = firstSuggestion.details.description.value
            val synonyms = firstSuggestion.details.synonyms


            withContext(Dispatchers.Main) {

                plantNames.text = "Plant Name: $plantName\n\nCommon Names: $synonyms"
                identificationResults.text =
                    "Probability: $probability\n\nDescription: $description"
                initialiseHorizontalScrollView(similarImages)
            }

        } else {
            println("No suggestions found.")
        }
    }
}

//TODO cycle through the list of suggestions, add loading screen, create data class for plantbook api response, store only necessary data in firebase
