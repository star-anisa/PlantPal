package com.dama.plantpal

import android.content.ContentResolver
import android.content.Context
import android.content.Intent

import android.net.Uri
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import com.google.firebase.database.*
import com.amazonaws.auth.BasicAWSCredentials
import com.amazonaws.regions.Regions
import com.amazonaws.services.s3.AmazonS3Client
import com.amazonaws.services.s3.model.PutObjectRequest

class AssessPlantActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var captureImageURL: Uri
    private lateinit var identificationResults: TextView
    private lateinit var nickname: String
    private lateinit var userId: String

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

        nickname = intent.getStringExtra("nickname")!!
        userId = intent.getStringExtra("userId")!!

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
    private fun uploadImageToS3(contentResolver: ContentResolver, uri: Uri): String? {
        val accessKey = "AKIATNVEV3J4MVTOWV2L"
        val secretKey = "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"
        val credentials = BasicAWSCredentials(accessKey, secretKey)


        val s3Client = AmazonS3Client(credentials).apply {
            setRegion(com.amazonaws.regions.Region.getRegion(Regions.EU_NORTH_1))
        }

        val bucketName = "plantpal-2"
        val key = "DEVELOPMENT/${userId}/${nickname}/${System.currentTimeMillis()}.jpg"

        try {
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            if (inputStream != null) {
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
            } else {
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
        val imageUrl = uploadImageToS3(contentResolver, imageUri)!! // TODO what to do if image url is null, !! just assumes not null for now

        CoroutineScope(Dispatchers.IO).launch {
            val ndviData = processImage(imageUri) // ndvi
            val apiResponse = callPlantIdentificationAPI(imageBase64) // identify plant

            var plantBookResponse: String? = null
            if (apiResponse != null) {
                plantBookResponse = callPlantBookAPI(apiResponse)// get sensor data for plant
            } else {
               Log.d("Error", "Couldn't identify plant")
            }
            updatePlantImageInFirebase(userId, nickname, imageUrl, ndviData, "","",apiResponse, plantBookResponse, this@AssessPlantActivity)

            withContext(Dispatchers.Main) { // IMPORTANT do not remove this!! if you want to send data back to previous activity you have to switch to the main thread
                val intent = Intent(this@AssessPlantActivity, HomePageActivity::class.java)
                startActivity(intent)
            }
        }
    }

    private fun processImage(uri: Uri): String? {
        var healthIndex: String? = null
        val bitmap = loadBitmapFromUri(contentResolver, uri)
        bitmap?.let {
            // Apply contrast stretch using the same algorithm as Java version
            val contrastedBitmap = applyContrastStretch(it)


            // Calculate VARI using the same logic as Java version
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
        userId: String, nickname: String, imageUrl: String, ndviData: String?, imageHistory: String?, healthHistory: String?, plantIdData: String?, plantBookData: String?, context: Context
    ) {
        val database = FirebaseDatabase.getInstance().reference
        val plantRef = database.child("users").child(userId).child("plants").child(nickname)

        // Base updates for current data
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
    // TODO keep here for doing ui later
//    private fun displayResults(apiResponse: String, plantBookResponse: String) {
//        try {
//            val jsonResponse = JSONObject(apiResponse)
//            val result = jsonResponse.getJSONObject("result")
//            val identificationSuggestions = result.getJSONObject("classification").getJSONArray("suggestions")
//            val identificationDetails = StringBuilder()
////            for (i in 0 until identificationSuggestions.length()) {
//            val plantID = identificationSuggestions.getJSONObject(0) // for now just take the first suggestion
//            val name = plantID.getString("name")
//            val probability = plantID.getDouble("probability") * 100
//
//            identificationDetails.append("$name - Probability: ${"%.2f".format(probability)}%\n")
//
//            val similarImages = plantID.getJSONArray("similar_images")
//            for (j in 0 until similarImages.length()) {
//                val image = similarImages.getJSONObject(j)
//                val imageUrl = image.getString("url_small") // Small thumbnail URL
//                identificationDetails.append("  Similar Image: $imageUrl\n")
//            }
//
//            val details = plantID.getJSONObject("details")
//            val description = details.getJSONObject("description")
//            val value = description.getString("value")
//            val bestLightCondition = details.getString("best_light_condition")
//            identificationDetails.append("Description: $value\n$bestLightCondition\n\n")
//
//            val plantBookJSONObject = JSONObject(plantBookResponse)
//            identificationDetails.append("Environmental Needs: $plantBookJSONObject")
//            identificationResults.text = "Plant Identification:\n$identificationDetails"
//            val intent = Intent(this, PlantFormActivity::class.java)
//            intent.putExtra("plantIdentificationResults", identificationDetails.toString())
//            startActivity(intent)
//            resultIntent.putExtra("Plant_Info", identificationDetails.toString())
//            setResult(Activity.RESULT_OK, resultIntent)
//
//        } catch (e: Exception) {
//            e.printStackTrace()
//            identificationResults.text = "Failed to parse the response. Please try again."
//        }
//    }
}
