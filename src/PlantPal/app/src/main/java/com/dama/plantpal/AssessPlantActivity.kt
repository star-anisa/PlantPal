package com.dama.plantpal

import android.app.Activity
import android.content.ContentResolver
import android.content.ContentValues.TAG
import android.content.Context
import android.content.Intent

import android.net.Uri
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.google.firebase.Firebase
//import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream


//import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider
//import software.amazon.awssdk.core.sync.RequestBody
//import software.amazon.awssdk.regions.Region
//import software.amazon.awssdk.services.s3.S3Client
//import software.amazon.awssdk.services.s3.model.PutObjectRequest
//import java.nio.file.Paths

import com.amazonaws.auth.BasicAWSCredentials
import com.amazonaws.regions.Regions
import com.amazonaws.services.s3.AmazonS3Client
import com.amazonaws.services.s3.model.PutObjectRequest
//import java.io.File

class AssessPlantActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var captureImageURL: Uri
    private lateinit var identificationResults: TextView
    private val resultIntent = Intent()

//    val firebaseDB = Firebase.firestore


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
    private fun uploadImageToS3(contentResolver: ContentResolver, uri: Uri) {
        val accessKey = ""
        val secretKey = ""
        val credentials = BasicAWSCredentials(accessKey, secretKey)


        val s3Client = AmazonS3Client(credentials).apply {
            setRegion(com.amazonaws.regions.Region.getRegion(Regions.EU_NORTH_1))
        }

        val bucketName = "plantpal-2"
        val key = "DEVELOPMENT/${System.currentTimeMillis()}.jpg"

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

                tempFile.delete()
                Log.d("S3Upload", "Temp file deleted")
            } else {
                Log.e("S3Upload", "Failed to open input stream from URI")
            }
        } catch (e: Exception) {
            Log.e("S3Upload", "Upload failed: ${e.message}", e)
            throw e
        }
    }
    private fun createImageUri(): Uri {
        val image = File(filesDir, "identification_check_photo.png")
        return FileProvider.getUriForFile(this, "com.dama.plantpal.FileProvider", image)
    }

    private fun analyzeImage(imageUri: Uri) {
        resultIntent.putExtra("Selected_Image_Uri", imageUri.toString())

        val imageBase64 = imageUriToBase64(contentResolver, imageUri)
        uploadImageToS3(contentResolver, imageUri)

        CoroutineScope(Dispatchers.IO).launch {
            processImage(imageUri) // ndvi
//                        val apiResponse = callPlantIdentificationAPI(imageBase64) // identify plant
//                        resultIntent.putExtra("Plant_Identity_Info", apiResponse.toString())
//
//                        if (apiResponse != null) {
//                            val plantBookResponse = callPlantBookAPI(apiResponse) // get sensor data for plant
//                            resultIntent.putExtra("Plant_Sensor_Info", plantBookResponse.toString())
//                        } else {
//                            resultIntent.putExtra("Plant_Sensor_Info", "Could not identify plant")
//                        }

            withContext(Dispatchers.Main) { // IMPORTANT do not remove this!! if you want to send data back to previous activity you have to switch to the main thread
                setResult(Activity.RESULT_OK, resultIntent)
                finish()
            }
        }
    }

    private fun processImage(uri: Uri) {
        val bitmap = loadBitmapFromUri(contentResolver, uri)
        bitmap?.let {
            val contrastedBitmap = applyContrastStretch(it)

            // Update the UI on the main thread
//            withContext(Dispatchers.Main) {
            captureImage.setImageBitmap(contrastedBitmap)
//            }

            val pixelData = extractPixelData(contrastedBitmap)
            val finalBitmap = applyVARIThresholding(contrastedBitmap, pixelData)

            // Continue processing, and if you need to update the UI again, switch back to Main dispatcher.
            val finalPixelData = extractPixelData(finalBitmap)
            val averageVARI = calculateVARI(finalPixelData)
            val averageMPRI = calculateMPRI(finalPixelData)
            val averageGLI = calculateGLI(finalPixelData)
            val averageTGI = calculateTGI(finalPixelData)

            val jsonObject = JSONObject().apply {
                put("averageVARI", averageVARI)
                put("averageMPRI", averageMPRI)
                put("averageGLI", averageGLI)
                put("averageTGI", averageTGI)
            }
            resultIntent.putExtra("NDVI_Data", jsonObject.toString())

            Log.d( "MEOW", jsonObject.toString())
        }
    }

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
